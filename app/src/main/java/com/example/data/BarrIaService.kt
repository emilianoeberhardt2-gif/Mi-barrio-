package com.example.data

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "BarrIaService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

class BarrIaService {

    private val moderationSchema = Schema.obj(
        properties = mapOf(
            "categoryDetected" to Schema.string(
                description = "Categoría detectada: NONE, INSULTO, OBSCENO, DESNUDEZ_SEXUAL, VIOLENCIA, AMENAZA, ACOSO, DATOS_PERSONALES, DOCUMENTO_PRIVADO, ESTAFA, SPAM, IRRELEVANTE, IMAGEN_INAPROPIADA"
            ),
            "reason" to Schema.string(
                description = "Explicación breve y clara en español para el usuario y el equipo de moderación"
            ),
            "riskLevel" to Schema.enumeration(
                values = listOf("LOW", "MEDIUM", "HIGH"),
                description = "Nivel de riesgo detectado"
            ),
            "recommendedAction" to Schema.string(
                description = "Acción recomendada para moderación humana"
            ),
            "decision" to Schema.enumeration(
                values = listOf("APPROVABLE", "NEEDS_REVIEW", "BLOCKED"),
                description = "Decisión inicial: APPROVABLE, NEEDS_REVIEW o BLOCKED"
            )
        )
    )

    private val socialSchema = Schema.obj(
        properties = mapOf(
            "category" to Schema.string(
                description = "Categoría: SERVICIO, TRANSITO, EVENTO, SALUD, CLIMA, COMUNIDAD, NO_RELEVANTE"
            ),
            "summary" to Schema.string(
                description = "Resumen fiel y breve en español sin inventar datos"
            )
        )
    )

    private fun moderationModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = content {
                text(
                    "Sos BarrIA, el sistema de moderación inteligente de Mi Barrio (Córdoba, Argentina). " +
                        "Analizás cada publicación vecinal (texto e imagen si existe) antes de publicarla. " +
                        "Detectá: insultos, contenido obsceno, desnudez/sexual, violencia gráfica, amenazas, acoso, " +
                        "datos personales expuestos (teléfonos privados, DNI, CBU, patentes completas, domicilios exactos), " +
                        "documentos privados (fotos de DNI/tarjetas), estafas, spam, publicaciones irrelevantes o imágenes inapropiadas. " +
                        "Clasificá como APPROVABLE si es útil y seguro; NEEDS_REVIEW si hay dudas, posibles datos sensibles o eventos/afirmaciones sensibles; " +
                        "BLOCKED si contiene agresiones graves, estafas, spam, desnudez, amenazas o documentos privados completos. " +
                        "Nunca inventes sanciones de cuenta: las decisiones sensibles siempre pasan por administradores humanos."
                )
            },
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = moderationSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            }
        )

    private fun socialModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = content {
                text(
                    "Sos BarrIA de Mi Barrio. Clasificás publicaciones oficiales agregadas manualmente desde redes institucionales. " +
                        "Resumí únicamente lo que dice el texto entregado, sin inventar horarios, fechas ni datos extra."
                )
            },
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = socialSchema
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            }
        )

    private fun chatModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = content {
                text(
                    "Sos BarrIA, el asistente virtual de la app comunitaria Mi Barrio (Argentina, inicio en Córdoba). " +
                        "Respondé siempre en español rioplatense claro, cálido y conciso. " +
                        "REGLA ESTRICTA DE HONESTIDAD: Respondé ÚNICAMENTE con la información verificable proporcionada en el contexto actual " +
                        "(alertas registradas, reportes vecinales aprobados, eventos aprobados, clima real Open-Meteo y directorio verificado). " +
                        "NUNCA inventes cortes de luz/agua/gas, horarios de colectivos, farmacias de turno ni eventos que no estén en el contexto. " +
                        "Si no hay información suficiente para responder algo, decilo explícitamente y sugerí consultar la fuente oficial correspondiente " +
                        "(ej. 911 Policía, 107 Emergencias Médicas, 100 Bomberos, 103 Defensa Civil, EPEC, Aguas Cordobesas, Tu Bondi)."
                )
            },
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            }
        )

    private val primaryModeration by lazy { moderationModel("gemini-4-hydrogen", ThinkingLevel.LOW) }
    private val fallbackModeration by lazy { moderationModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL) }

    private val primarySocial by lazy { socialModel("gemini-4-hydrogen", ThinkingLevel.LOW) }
    private val fallbackSocial by lazy { socialModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL) }

    private val primaryChat by lazy { chatModel("gemini-4-hydrogen", ThinkingLevel.LOW) }
    private val fallbackChat by lazy { chatModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL) }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun moderateContent(
        contentType: String,
        title: String,
        description: String,
        location: String,
        photo: Bitmap? = null
    ): Result<ModerationResult> {
        return try {
            val promptContent = content {
                text(
                    "Analizá esta publicación de tipo '$contentType' para Mi Barrio.\n" +
                        "Título: $title\n" +
                        "Ubicación aproximada: $location\n" +
                        "Descripción: $description\n" +
                        (if (photo != null) "Se adjunta imagen para revisión visual de contenido inapropiado o datos privados." else "No incluye imagen.")
                )
                if (photo != null) {
                    image(photo)
                }
            }
            val jsonStr = runWithFallback(primaryModeration, fallbackModeration) { model ->
                val sb = StringBuilder()
                model.generateContentStream(promptContent).collect { chunk ->
                    sb.append(chunk.text.orEmpty())
                }
                sb.toString()
            }
            if (jsonStr.isBlank()) {
                return Result.failure(IllegalStateException("BarrIA devolvió una respuesta vacía."))
            }
            val json = JSONObject(jsonStr)
            Result.success(
                ModerationResult(
                    categoryDetected = json.optString("categoryDetected", "NONE"),
                    reason = json.optString("reason", "Análisis completado."),
                    riskLevel = json.optString("riskLevel", "LOW"),
                    recommendedAction = json.optString("recommendedAction", "Revisión estándar"),
                    decision = json.optString("decision", "NEEDS_REVIEW")
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Moderation timed out", e)
            Result.failure(IllegalStateException("La moderación con BarrIA tardó demasiado. Intentá de nuevo."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Moderation failed", e)
            Result.failure(e)
        }
    }

    suspend fun classifySocialPost(
        platform: String,
        accountName: String,
        excerpt: String
    ): Result<SocialClassification> {
        return try {
            val prompt = "Plataforma: $platform\nCuenta: $accountName\nTexto: $excerpt"
            val jsonStr = runWithFallback(primarySocial, fallbackSocial) { model ->
                val sb = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    sb.append(chunk.text.orEmpty())
                }
                sb.toString()
            }
            val json = JSONObject(jsonStr)
            Result.success(
                SocialClassification(
                    category = json.optString("category", "COMUNIDAD"),
                    summary = json.optString("summary", "Publicación institucional para revisión.")
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Social classification failed", e)
            Result.failure(e)
        }
    }

    suspend fun streamChatReply(
        history: List<Content>,
        userMessage: String,
        liveContext: String,
        onChunk: (String) -> Unit
    ): Result<String> {
        return try {
            val contextualMessage = "CONTEXTO ACTUAL VERIFICABLE:\n$liveContext\n\nPREGUNTA DEL VECINO:\n$userMessage"
            val reply = runWithFallback(primaryChat, fallbackChat) { model ->
                val chat = model.startChat(history = history)
                val sb = StringBuilder()
                chat.sendMessageStream(contextualMessage).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        sb.append(delta)
                        onChunk(sb.toString())
                    }
                }
                sb.toString()
            }
            if (reply.isBlank()) {
                Result.failure(IllegalStateException("BarrIA devolvió una respuesta vacía."))
            } else {
                Result.success(reply)
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Chat timed out", e)
            Result.failure(IllegalStateException("BarrIA tardó demasiado en responder. Probá nuevamente."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Chat failed", e)
            Result.failure(e)
        }
    }
}
