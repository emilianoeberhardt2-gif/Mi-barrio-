package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.CityConfig
import com.example.data.ContactRequest
import com.example.data.UserProfile
import com.example.ui.components.VerificationBadge

@Composable
fun ProfileScreen(
    profile: UserProfile?,
    city: CityConfig,
    userEmail: String?,
    isAdmin: Boolean,
    inbox: List<ContactRequest>,
    sentMessages: List<ContactRequest>,
    darkModeSetting: String,
    onOpenCityPicker: () -> Unit,
    onSavePreferences: (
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
    ) -> Unit,
    onThemeChanged: (String) -> Unit,
    onOpenAdminPanel: () -> Unit,
    onSignOut: () -> Unit
) {
    var radius by remember(profile?.radiusKm) { mutableStateOf((profile?.radiusKm ?: 5L).toFloat()) }
    var elec by remember(profile?.alertElectricity) { mutableStateOf(profile?.alertElectricity ?: true) }
    var water by remember(profile?.alertWater) { mutableStateOf(profile?.alertWater ?: true) }
    var gas by remember(profile?.alertGas) { mutableStateOf(profile?.alertGas ?: true) }
    var internet by remember(profile?.alertInternet) { mutableStateOf(profile?.alertInternet ?: false) }
    var phone by remember(profile?.alertPhone) { mutableStateOf(profile?.alertPhone ?: false) }
    var restored by remember(profile?.alertRestored) { mutableStateOf(profile?.alertRestored ?: true) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // User Header Card
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(profile?.displayName ?: "Vecino", style = MaterialTheme.typography.titleLarge)
                        Text(userEmail.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(4.dp))
                        if (isAdmin) {
                            VerificationBadge("Administrador verificado", "OFFICIAL")
                        } else {
                            VerificationBadge("Vecino verificado", "COMMUNITY")
                        }
                    }
                }
            }
        }

        // Admin Panel Entry
        if (isAdmin) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.large)
                        .clickable(onClick = onOpenAdminPanel)
                        .testTag("open_admin_panel_button")
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column {
                                Text("Panel de administración", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                Text("Moderación, alertas oficiales, redes y auditoría", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f))
                            }
                        }
                        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }

        // Location & Geographic Scalability
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenCityPicker)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Column {
                            Text("Localidad y barrio", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${city.name} (${city.province}) · ${profile?.neighborhood ?: city.neighborhoods.first()}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Icon(Icons.Rounded.ChevronRight, contentDescription = "Cambiar localidad")
                }
            }
        }

        // Theme Mode Switcher
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Apariencia", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("SYSTEM" to "Sistema", "LIGHT" to "Claro", "DARK" to "Oscuro").forEach { (key, label) ->
                            FilterChip(
                                selected = darkModeSetting == key,
                                onClick = { onThemeChanged(key) },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            }
        }

        // Notification Preferences (ready for FCM backend)
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("Preferencias de alertas", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        "Radio geográfico: ${radius.toInt()} km alrededor de ${profile?.neighborhood ?: city.neighborhoods.first()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Slider(
                        value = radius,
                        onValueChange = { radius = it },
                        valueRange = 1f..30f,
                        steps = 28
                    )
                    ToggleRow("Cortes de electricidad", elec) { elec = it }
                    ToggleRow("Cortes de agua", water) { water = it }
                    ToggleRow("Cortes de gas", gas) { gas = it }
                    ToggleRow("Internet / fibra", internet) { internet = it }
                    ToggleRow("Telefonía", phone) { phone = it }
                    ToggleRow("Avisos de restablecimiento", restored) { restored = it }

                    Text(
                        "Nota: Tus preferencias se guardan en Firestore. Las notificaciones push automáticas (Firebase Cloud Messaging) requieren configurar Cloud Functions y el servidor de envíos desde Firebase Console.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = {
                            onSavePreferences(
                                profile?.displayName ?: "Vecino",
                                city,
                                profile?.neighborhood ?: city.neighborhoods.first(),
                                radius.toLong(),
                                elec, water, gas, internet, phone, restored, darkModeSetting
                            )
                        },
                        modifier = Modifier.fillMaxWidth().testTag("save_notification_prefs_button")
                    ) {
                        Text("Guardar preferencias")
                    }
                }
            }
        }

        // Private Contact Inbox
        item {
            Text("Mensajes privados (${inbox.size + sentMessages.size})", style = MaterialTheme.typography.titleLarge)
        }
        if (inbox.isEmpty() && sentMessages.isEmpty()) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "No tenés mensajes privados aún. Cuando contactes por una mascota u objeto perdido aparecerán acá sin exponer correos ni teléfonos.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        } else {
            items(inbox, key = { "in_${it.id}" }) { msg ->
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        VerificationBadge("Recibido · ${msg.targetTitle}", "OFFICIAL")
                        Text("De: ${msg.senderName}", style = MaterialTheme.typography.labelMedium)
                        Text(msg.message, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            items(sentMessages, key = { "out_${it.id}" }) { msg ->
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        VerificationBadge("Enviado · ${msg.targetTitle}", "COMMUNITY")
                        Text(msg.message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        // Sign Out
        item {
            OutlinedButton(
                onClick = onSignOut,
                modifier = Modifier.fillMaxWidth().testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Cerrar sesión")
            }
        }
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
