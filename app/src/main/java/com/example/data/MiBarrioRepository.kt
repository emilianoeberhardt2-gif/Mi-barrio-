package com.example.data

import android.content.Context
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class MiBarrioRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Iniciá sesión con Google para continuar.")

    private fun <T> Query.observeList(
        clazz: Class<T>,
        path: String,
        uid: String
    ): Flow<List<T>> = snapshots()
        .map { snap -> snap.toObjects(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            val toLog = fsError ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(toLog, OperationType.LIST, path)
            }
            throw error
        }

    // ---------- USER PROFILE ----------

    fun observeUserProfile(uid: String): Flow<UserProfile?> = flow {
        if (uid.isBlank()) {
            emit(null)
            return@flow
        }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(displayName: String): Result<Unit> {
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            docPath = ref.path
            val existing = ref.get().await()
            if (!existing.exists()) {
                val safeName = displayName.trim().ifBlank { "Vecino" }.take(80)
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "cityId" to "cordoba_capital",
                    "cityName" to "Córdoba Capital",
                    "neighborhood" to "Nueva Córdoba",
                    "radiusKm" to 5L,
                    "alertElectricity" to true,
                    "alertWater" to true,
                    "alertGas" to true,
                    "alertInternet" to false,
                    "alertPhone" to false,
                    "alertRestored" to true,
                    "darkMode" to "SYSTEM",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateUserPreferences(
        displayName: String,
        city: CityConfig,
        neighborhood: String,
        radiusKm: Long,
        alertElectricity: Boolean,
        alertWater: Boolean,
        alertGas: Boolean,
        alertInternet: Boolean,
        alertPhone: Boolean,
        alertRestored: Boolean,
        darkMode: String
    ): Result<Unit> {
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            docPath = ref.path
            val safeName = displayName.trim().ifBlank { "Vecino" }.take(80)
            val safeHood = neighborhood.trim().ifBlank { city.neighborhoods.first() }.take(80)
            ref.update(
                mapOf(
                    "displayName" to safeName,
                    "cityId" to city.id,
                    "cityName" to city.name,
                    "neighborhood" to safeHood,
                    "radiusKm" to radiusKm.coerceIn(1L, 50L),
                    "alertElectricity" to alertElectricity,
                    "alertWater" to alertWater,
                    "alertGas" to alertGas,
                    "alertInternet" to alertInternet,
                    "alertPhone" to alertPhone,
                    "alertRestored" to alertRestored,
                    "darkMode" to darkMode,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // ---------- ALERTS ----------

    fun observeAlerts(isAdmin: Boolean, uid: String): Flow<List<ServiceAlert>> = flow {
        if (uid.isBlank()) { emit(emptyList()); return@flow }
        val query = if (isAdmin) {
            db.collection("alerts")
        } else {
            db.collection("alerts").whereEqualTo("moderationStatus", "APPROVED")
        }
        emitAll(query.observeList(ServiceAlert::class.java, "alerts", uid))
    }

    suspend fun createAlert(
        city: CityConfig,
        serviceType: String,
        title: String,
        zone: String,
        description: String,
        estimatedDuration: String,
        sourceType: String,
        sourceName: String,
        moderationStatus: String = "APPROVED"
    ): Result<String> {
        var docPath = "alerts"
        return try {
            val uid = requireUserId()
            val ref = db.collection("alerts").document()
            docPath = ref.path
            val payload = mapOf(
                "userId" to uid,
                "cityId" to city.id,
                "serviceType" to serviceType,
                "title" to title.trim().take(120),
                "zone" to zone.trim().take(120),
                "description" to description.trim().take(800),
                "estimatedDuration" to estimatedDuration.trim().take(80),
                "sourceType" to sourceType,
                "sourceName" to sourceName.trim().take(120),
                "lat" to (city.lat + ((title.hashCode() % 20) * 0.0008)),
                "lng" to (city.lng + ((zone.hashCode() % 20) * 0.0008)),
                "resolved" to (sourceType == "RESOLVED" || serviceType == "RESTORED"),
                "moderationStatus" to moderationStatus,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun resolveAlert(alertId: String, resolved: Boolean): Result<Unit> {
        val docPath = "alerts/$alertId"
        return try {
            requireUserId()
            db.collection("alerts").document(alertId).update(
                mapOf(
                    "resolved" to resolved,
                    "sourceType" to if (resolved) "RESOLVED" else "OFFICIAL",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteDocument(collection: String, id: String): Result<Unit> {
        val docPath = "$collection/$id"
        return try {
            requireUserId()
            db.collection(collection).document(id).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // ---------- NEIGHBOR REPORTS ----------

    fun observeApprovedReports(isAdmin: Boolean, uid: String): Flow<List<NeighborReport>> = flow {
        if (uid.isBlank()) { emit(emptyList()); return@flow }
        val query = if (isAdmin) {
            db.collection("reports")
        } else {
            db.collection("reports").whereEqualTo("moderationStatus", "APPROVED")
        }
        emitAll(query.observeList(NeighborReport::class.java, "reports", uid))
    }

    fun observeMyReports(uid: String): Flow<List<NeighborReport>> = flow {
        if (uid.isBlank()) { emit(emptyList()); return@flow }
        emitAll(
            db.collection("reports").whereEqualTo("userId", uid)
                .observeList(NeighborReport::class.java, "reports", uid)
        )
    }

    suspend fun createReport(
        authorName: String,
        city: CityConfig,
        neighborhood: String,
        category: String,
        title: String,
        description: String,
        approxLocation: String,
        photoBase64: String?,
        moderation: ModerationResult,
        moderationStatus: String
    ): Result<String> {
        var docPath = "reports"
        return try {
            val uid = requireUserId()
            val ref = db.collection("reports").document()
            docPath = ref.path
            val groupKey = "${city.id}_${neighborhood.lowercase().replace(" ", "_")}_${category}"
            val latOffset = ((approxLocation.hashCode() % 28) - 14) * 0.0009
            val lngOffset = ((title.hashCode() % 28) - 14) * 0.0009
            val payload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "authorName" to authorName.trim().ifBlank { "Vecino" }.take(80),
                "cityId" to city.id,
                "neighborhood" to neighborhood.trim().take(80),
                "category" to category,
                "title" to title.trim().take(120),
                "description" to description.trim().take(1000),
                "approxLocation" to approxLocation.trim().take(140),
                "lat" to (city.lat + latOffset),
                "lng" to (city.lng + lngOffset),
                "photoBase64" to photoBase64?.takeIf { it.isNotBlank() && it.length <= 180_000 },
                "status" to "REPORTED",
                "moderationStatus" to moderationStatus,
                "moderationCategory" to moderation.categoryDetected.take(80),
                "moderationReason" to moderation.reason.take(300),
                "moderationRisk" to moderation.riskLevel.takeIf { it in listOf("LOW", "MEDIUM", "HIGH") },
                "moderationAction" to moderation.recommendedAction.take(80),
                "duplicateGroupKey" to groupKey.take(120),
                "confirmationsCount" to 0L,
                "disputesCount" to 0L,
                "confirmedBy" to emptyList<String>(),
                "disputedBy" to emptyList<String>(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun voteReport(report: NeighborReport, confirm: Boolean): Result<Unit> {
        val docPath = "reports/${report.id}"
        return try {
            val uid = requireUserId()
            val confirmed = report.confirmedBy.toMutableList()
            val disputed = report.disputedBy.toMutableList()
            if (confirm) {
                disputed.remove(uid)
                if (confirmed.contains(uid)) confirmed.remove(uid) else if (confirmed.size < 200) confirmed.add(uid)
            } else {
                confirmed.remove(uid)
                if (disputed.contains(uid)) disputed.remove(uid) else if (disputed.size < 200) disputed.add(uid)
            }
            db.collection("reports").document(report.id).update(
                mapOf(
                    "confirmedBy" to confirmed,
                    "disputedBy" to disputed,
                    "confirmationsCount" to confirmed.size.toLong(),
                    "disputesCount" to disputed.size.toLong(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun adminUpdateReport(reportId: String, moderationStatus: String, status: String): Result<Unit> {
        val docPath = "reports/$reportId"
        return try {
            requireUserId()
            db.collection("reports").document(reportId).update(
                mapOf(
                    "moderationStatus" to moderationStatus,
                    "status" to status,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // ---------- EVENTS ----------

    fun observeEvents(isAdmin: Boolean, uid: String): Flow<List<CommunityEvent>> = flow {
        if (uid.isBlank()) { emit(emptyList()); return@flow }
        val query = if (isAdmin) {
            db.collection("events")
        } else {
            db.collection("events").whereEqualTo("moderationStatus", "APPROVED")
        }
        emitAll(query.observeList(CommunityEvent::class.java, "events", uid))
    }

    fun observeMyEvents(uid: String): Flow<List<CommunityEvent>> = flow {
        if (uid.isBlank()) { emit(emptyList()); return@flow }
        emitAll(
            db.collection("events").whereEqualTo("userId", uid)
                .observeList(CommunityEvent::class.java, "events", uid)
        )
    }

    suspend fun createEvent(
        authorName: String,
        city: CityConfig,
        title: String,
        description: String,
        category: String,
        dateLabel: String,
        timeLabel: String,
        locationName: String,
        organizer: String,
        sourceName: String,
        sourceUrl: String,
        isAdmin: Boolean,
        moderation: ModerationResult
    ): Result<String> {
        var docPath = "events"
        return try {
            val uid = requireUserId()
            val ref = db.collection("events").document()
            docPath = ref.path
            val payload = mapOf(
                "userId" to uid,
                "authorName" to authorName.trim().ifBlank { "Vecino" }.take(80),
                "cityId" to city.id,
                "title" to title.trim().take(120),
                "description" to description.trim().take(1000),
                "category" to category,
                "dateLabel" to dateLabel.trim().take(60),
                "timeLabel" to timeLabel.trim().take(60),
                "locationName" to locationName.trim().take(140),
                "organizer" to organizer.trim().take(120),
                "sourceName" to sourceName.trim().take(120),
                "sourceUrl" to sourceUrl.trim().take(300),
                "verificationStatus" to if (isAdmin) "OFFICIAL" else "PENDING",
                "moderationStatus" to if (isAdmin && moderation.decision == "APPROVABLE") "APPROVED" else "PENDING_REVIEW",
                "moderationReason" to moderation.reason.take(300),
                "moderationRisk" to moderation.riskLevel.take(30),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun adminUpdateEvent(eventId: String, moderationStatus: String, verificationStatus: String): Result<Unit> {
        val docPath = "events/$eventId"
        return try {
            requireUserId()
            db.collection("events").document(eventId).update(
                mapOf(
                    "moderationStatus" to moderationStatus,
                    "verificationStatus" to verificationStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // ---------- LOST ITEMS ----------

    fun observeLostItems(isAdmin: Boolean, uid: String): Flow<List<LostItem>> = flow {
        if (uid.isBlank()) { emit(emptyList()); return@flow }
        val query = if (isAdmin) {
            db.collection("lost_items")
        } else {
            db.collection("lost_items").whereEqualTo("moderationStatus", "APPROVED")
        }
        emitAll(query.observeList(LostItem::class.java, "lost_items", uid))
    }

    suspend fun createLostItem(
        authorName: String,
        city: CityConfig,
        neighborhood: String,
        postKind: String,
        category: String,
        title: String,
        description: String,
        approxLocation: String,
        photoBase64: String?,
        moderation: ModerationResult,
        moderationStatus: String
    ): Result<String> {
        var docPath = "lost_items"
        return try {
            val uid = requireUserId()
            val ref = db.collection("lost_items").document()
            docPath = ref.path
            val payload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "authorName" to authorName.trim().ifBlank { "Vecino" }.take(80),
                "cityId" to city.id,
                "neighborhood" to neighborhood.trim().take(80),
                "postKind" to postKind,
                "category" to category,
                "title" to title.trim().take(120),
                "description" to description.trim().take(800),
                "approxLocation" to approxLocation.trim().take(140),
                "photoBase64" to photoBase64?.takeIf { it.isNotBlank() && it.length <= 180_000 },
                "status" to "ACTIVE",
                "moderationStatus" to moderationStatus,
                "moderationReason" to moderation.reason.take(300),
                "moderationRisk" to moderation.riskLevel.take(30),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateLostItemStatus(itemId: String, status: String, moderationStatus: String? = null): Result<Unit> {
        val docPath = "lost_items/$itemId"
        return try {
            requireUserId()
            val updates = mutableMapOf<String, Any>(
                "status" to status,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (moderationStatus != null) updates["moderationStatus"] = moderationStatus
            db.collection("lost_items").document(itemId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // ---------- LOST PETS ----------

    fun observeLostPets(isAdmin: Boolean, uid: String): Flow<List<LostPet>> = flow {
        if (uid.isBlank()) { emit(emptyList()); return@flow }
        val query = if (isAdmin) {
            db.collection("lost_pets")
        } else {
            db.collection("lost_pets").whereEqualTo("moderationStatus", "APPROVED")
        }
        emitAll(query.observeList(LostPet::class.java, "lost_pets", uid))
    }

    suspend fun createLostPet(
        authorName: String,
        city: CityConfig,
        neighborhood: String,
        postKind: String,
        petType: String,
        petName: String,
        description: String,
        approxLocation: String,
        photoBase64: String?,
        moderation: ModerationResult,
        moderationStatus: String
    ): Result<String> {
        var docPath = "lost_pets"
        return try {
            val uid = requireUserId()
            val ref = db.collection("lost_pets").document()
            docPath = ref.path
            val payload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "authorName" to authorName.trim().ifBlank { "Vecino" }.take(80),
                "cityId" to city.id,
                "neighborhood" to neighborhood.trim().take(80),
                "postKind" to postKind,
                "petType" to petType,
                "petName" to petName.trim().ifBlank { "Sin nombre" }.take(60),
                "description" to description.trim().take(800),
                "approxLocation" to approxLocation.trim().take(140),
                "photoBase64" to photoBase64?.takeIf { it.isNotBlank() && it.length <= 180_000 },
                "status" to "ACTIVE",
                "moderationStatus" to moderationStatus,
                "moderationReason" to moderation.reason.take(300),
                "moderationRisk" to moderation.riskLevel.take(30),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateLostPetStatus(petId: String, status: String, moderationStatus: String? = null): Result<Unit> {
        val docPath = "lost_pets/$petId"
        return try {
            requireUserId()
            val updates = mutableMapOf<String, Any>(
                "status" to status,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (moderationStatus != null) updates["moderationStatus"] = moderationStatus
            db.collection("lost_pets").document(petId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // ---------- PRIVATE CONTACT REQUESTS ----------

    fun observeInbox(uid: String): Flow<List<ContactRequest>> = flow {
        if (uid.isBlank()) { emit(emptyList()); return@flow }
        emitAll(
            db.collection("contact_requests").whereEqualTo("recipientId", uid)
                .observeList(ContactRequest::class.java, "contact_requests", uid)
        )
    }

    fun observeSentMessages(uid: String): Flow<List<ContactRequest>> = flow {
        if (uid.isBlank()) { emit(emptyList()); return@flow }
        emitAll(
            db.collection("contact_requests").whereEqualTo("senderId", uid)
                .observeList(ContactRequest::class.java, "contact_requests", uid)
        )
    }

    suspend fun sendContactRequest(
        senderName: String,
        recipientId: String,
        targetType: String,
        targetId: String,
        targetTitle: String,
        message: String
    ): Result<Unit> {
        var docPath = "contact_requests"
        return try {
            val uid = requireUserId()
            require(uid != recipientId) { "No podés enviarte un mensaje a vos mismo." }
            val ref = db.collection("contact_requests").document()
            docPath = ref.path
            ref.set(
                mapOf(
                    "senderId" to uid,
                    "senderName" to senderName.trim().ifBlank { "Vecino" }.take(80),
                    "recipientId" to recipientId,
                    "targetType" to targetType,
                    "targetId" to targetId,
                    "targetTitle" to targetTitle.trim().take(120),
                    "message" to message.trim().take(600),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    // ---------- FLAGS / REPORTS ON CONTENT ----------

    suspend fun flagContent(targetCollection: String, targetId: String, reason: String): Result<Unit> {
        var docPath = "content_flags"
        return try {
            val uid = requireUserId()
            val ref = db.collection("content_flags").document()
            docPath = ref.path
            ref.set(
                mapOf(
                    "reporterId" to uid,
                    "targetCollection" to targetCollection,
                    "targetId" to targetId,
                    "reason" to reason.trim().take(400),
                    "status" to "OPEN",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    fun observeFlags(isAdmin: Boolean, uid: String): Flow<List<ContentFlag>> = flow {
        if (uid.isBlank() || !isAdmin) { emit(emptyList()); return@flow }
        emitAll(db.collection("content_flags").observeList(ContentFlag::class.java, "content_flags", uid))
    }

    suspend fun resolveFlag(flagId: String): Result<Unit> {
        val docPath = "content_flags/$flagId"
        return try {
            requireUserId()
            db.collection("content_flags").document(flagId).update(mapOf("status" to "REVIEWED")).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // ---------- SOCIAL SUBMISSIONS ----------

    fun observeSocialSubmissions(isAdmin: Boolean, uid: String): Flow<List<SocialSubmission>> = flow {
        if (uid.isBlank()) { emit(emptyList()); return@flow }
        val query = if (isAdmin) {
            db.collection("social_submissions")
        } else {
            db.collection("social_submissions").whereEqualTo("status", "APPROVED")
        }
        emitAll(query.observeList(SocialSubmission::class.java, "social_submissions", uid))
    }

    suspend fun createSocialSubmission(
        cityId: String,
        platform: String,
        accountName: String,
        postUrl: String,
        excerpt: String,
        aiCategory: String,
        aiSummary: String
    ): Result<String> {
        var docPath = "social_submissions"
        return try {
            val uid = requireUserId()
            val ref = db.collection("social_submissions").document()
            docPath = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "cityId" to cityId,
                    "platform" to platform,
                    "accountName" to accountName.trim().take(100),
                    "postUrl" to postUrl.trim().take(350),
                    "excerpt" to excerpt.trim().take(1000),
                    "aiCategory" to aiCategory.take(80),
                    "aiSummary" to aiSummary.take(400),
                    "status" to "PENDING",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateSocialSubmissionStatus(submissionId: String, status: String): Result<Unit> {
        val docPath = "social_submissions/$submissionId"
        return try {
            requireUserId()
            db.collection("social_submissions").document(submissionId).update(
                mapOf(
                    "status" to status,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // ---------- ADMIN LOGS ----------

    fun observeAdminLogs(isAdmin: Boolean, uid: String): Flow<List<AdminLog>> = flow {
        if (uid.isBlank() || !isAdmin) { emit(emptyList()); return@flow }
        emitAll(db.collection("admin_logs").observeList(AdminLog::class.java, "admin_logs", uid))
    }

    suspend fun logAdminAction(
        adminEmail: String,
        action: String,
        targetCollection: String,
        targetId: String,
        note: String
    ): Result<Unit> {
        var docPath = "admin_logs"
        return try {
            val uid = requireUserId()
            val ref = db.collection("admin_logs").document()
            docPath = ref.path
            ref.set(
                mapOf(
                    "adminId" to uid,
                    "adminEmail" to adminEmail.take(120),
                    "action" to action.take(80),
                    "targetCollection" to targetCollection.take(60),
                    "targetId" to targetId.take(128),
                    "note" to note.take(400),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }
}
