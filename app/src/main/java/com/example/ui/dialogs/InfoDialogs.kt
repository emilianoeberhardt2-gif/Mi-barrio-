package com.example.ui.dialogs

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ArgentinaCities
import com.example.data.CityConfig
import com.example.data.ModerationResult
import com.example.data.SMN_OFFICIAL_URL
import com.example.data.WeatherSnapshot

@Composable
fun CityPickerDialog(
    currentCity: CityConfig,
    currentNeighborhood: String,
    onDismiss: () -> Unit,
    onSelected: (CityConfig, String) -> Unit
) {
    var selectedCity by remember { mutableStateOf(currentCity) }
    var selectedHood by remember { mutableStateOf(currentNeighborhood) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Elegí tu localidad y barrio") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Ciudades disponibles", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                ArgentinaCities.all.forEach { city ->
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = if (selectedCity.id == city.id) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                selectedCity = city
                                selectedHood = city.neighborhoods.first()
                            }
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(city.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(city.province, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                Text("Barrio en ${selectedCity.name}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    selectedCity.neighborhoods.forEach { hood ->
                        FilterChip(selected = selectedHood == hood, onClick = { selectedHood = hood }, label = { Text(hood) })
                    }
                }
            }
        },
        confirmButton = { Button(onClick = { onSelected(selectedCity, selectedHood) }) { Text("Guardar") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
fun WeatherDetailDialog(
    city: CityConfig,
    weather: WeatherSnapshot,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Clima en ${city.name}") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("${weather.tempC}°C · ${weather.conditionText}", style = MaterialTheme.typography.titleLarge)
                Text("Sensación ${weather.feelsLikeC}°C · Humedad ${weather.humidityPct}% · Viento ${weather.windKmh} km/h · Precipitación ${weather.precipitationMm} mm", style = MaterialTheme.typography.bodySmall)
                Text("Próximas horas", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    weather.hourly.forEach { h ->
                        Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.surfaceVariant) {
                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                                Text(h.hourLabel, style = MaterialTheme.typography.labelSmall)
                                Text("${h.tempC}°", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("${h.precipProb}%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
                Text("Pronóstico semanal", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                weather.daily.forEach { d ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(d.dayLabel, style = MaterialTheme.typography.bodySmall)
                        Text("${d.minC}° / ${d.maxC}° · ${d.precipProb}% lluvia", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                    }
                }
                OutlinedButton(
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(SMN_OFFICIAL_URL)))
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Ver alertas oficiales en SMN Argentina")
                }
                Text(
                    "Telemetría en vivo: ${weather.sourceName} (${weather.updatedAtLabel}). El SMN no ofrece API pública con SLA; usá el enlace superior para alertas tempranas oficiales.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = { Button(onClick = onDismiss) { Text("Cerrar") } }
    )
}

@Composable
fun PrivateContactDialog(
    targetTitle: String,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSend: (String) -> Unit
) {
    var msg by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Contacto privado: $targetTitle") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Tu correo no se comparte. Este mensaje llega de forma privada a la bandeja de Mi Barrio.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(value = msg, onValueChange = { msg = it }, label = { Text("Mensaje") }, minLines = 3, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = { Button(onClick = { onSend(msg) }, enabled = !isSubmitting && msg.trim().length >= 3) { Text("Enviar") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
fun FlagContentDialog(
    onDismiss: () -> Unit,
    onSubmit: (String) -> Unit
) {
    var reason by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Denunciar publicación") },
        text = {
            OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text("Motivo (spam, agresión, dato falso, etc.)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
        },
        confirmButton = { Button(onClick = { onSubmit(reason) }, enabled = reason.trim().length >= 3) { Text("Enviar") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
fun ModerationBlockedDialog(
    result: ModerationResult,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Publicación detenida por BarrIA") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Categoría detectada: ${result.categoryDetected}", style = MaterialTheme.typography.labelLarge)
                Text("Riesgo: ${result.riskLevel}", style = MaterialTheme.typography.labelMedium)
                Text(result.reason, style = MaterialTheme.typography.bodyMedium)
                Text("Sugerencia: ${result.recommendedAction}. BarrIA nunca suspende cuentas automáticamente.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = { Button(onClick = onDismiss) { Text("Entendido") } }
    )
}

@Composable
fun AddSocialLinkDialog(
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (platform: String, accountName: String, url: String, excerpt: String) -> Unit
) {
    var platform by remember { mutableStateOf("INSTAGRAM") }
    var account by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var excerpt by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        title = { Text("Cargar publicación oficial") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("BarrIA clasificará y resumirá el texto antes de pasarlo a aprobación.", style = MaterialTheme.typography.bodySmall)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("INSTAGRAM", "FACEBOOK", "OFFICIAL_WEB").forEach { p ->
                        FilterChip(selected = platform == p, onClick = { platform = p }, label = { Text(p) })
                    }
                }
                OutlinedTextField(value = account, onValueChange = { account = it }, label = { Text("Cuenta oficial") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("URL original") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = excerpt, onValueChange = { excerpt = it }, label = { Text("Extracto del comunicado") }, minLines = 3, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = { Button(onClick = { onSubmit(platform, account, url, excerpt) }, enabled = !isSubmitting) { Text(if (isSubmitting) "Analizando..." else "Analizar y agregar") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}
