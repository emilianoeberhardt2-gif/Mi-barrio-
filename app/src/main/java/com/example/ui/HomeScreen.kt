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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.CategoryLabels
import com.example.data.CityConfig
import com.example.data.CommunityEvent
import com.example.data.NeighborReport
import com.example.data.OfficialSources
import com.example.data.ServiceAlert
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.VERIFIED_SNAPSHOT_DATE
import com.example.data.WeatherSnapshot
import com.example.ui.components.EmptyCommunityCard
import com.example.ui.components.QuickActionTile
import com.example.ui.components.SectionHeader
import com.example.ui.components.VerificationBadge
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusDangerBg
import com.example.ui.theme.StatusResolved
import com.example.ui.theme.StatusResolvedBg

@Composable
fun HomeScreen(
    profile: UserProfile?,
    city: CityConfig,
    weatherState: UiState<WeatherSnapshot>,
    alerts: List<ServiceAlert>,
    reports: List<NeighborReport>,
    events: List<CommunityEvent>,
    onRefreshWeather: () -> Unit,
    onOpenCityPicker: () -> Unit,
    onOpenWeatherDetail: () -> Unit,
    onOpenReportDialog: () -> Unit,
    onNavigateToTab: (String) -> Unit,
    onOpenCommunitySection: (Int) -> Unit
) {
    val cityAlerts = alerts.filter { it.cityId == city.id }
    val activeAlerts = cityAlerts.filter { !it.resolved }
    val officialBulletins = OfficialSources.bulletinsForCity(city)
    val scheduledCount = officialBulletins.count { it.statusKind == "SCHEDULED" }
    val cityReports = reports.filter { it.cityId == city.id && it.moderationStatus == "APPROVED" }
    val cityEvents = events.filter { it.cityId == city.id && it.moderationStatus == "APPROVED" }

    val previewHero = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_hero_cordoba)
    } else null

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Editorial Hero Header with User Greeting & City Selector
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .clip(MaterialTheme.shapes.extraLarge)
            ) {
                AsyncImage(
                    model = R.drawable.img_hero_cordoba,
                    contentDescription = city.name,
                    placeholder = previewHero,
                    error = previewHero,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color(0x80093835),
                                    Color(0xC9093835)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.White.copy(alpha = 0.2f),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable(onClick = onOpenCityPicker)
                                .testTag("home_city_selector")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.LocationOn, contentDescription = "Cambiar ciudad", tint = Color.White, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "${city.name} · ${profile?.neighborhood ?: city.neighborhoods.first()}",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Hola, ${(profile?.displayName ?: "Vecino").substringBefore(" ")}",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White
                        )
                        Text(
                            text = "Todo lo importante de tu barrio en un solo lugar.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.88f)
                        )
                    }
                }
            }
        }

        // Live Weather Card (Open-Meteo)
        item {
            WeatherCard(
                weatherState = weatherState,
                onRefresh = onRefreshWeather,
                onOpenDetail = onOpenWeatherDetail
            )
        }

        // Public Services Status Card
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.large)
                    .clickable { onOpenCommunitySection(1) }
                    .testTag("home_service_status_card")
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val hasIssues = activeAlerts.isNotEmpty()
                    val hasAnyNotice = hasIssues || scheduledCount > 0
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    hasIssues -> StatusDangerBg
                                    scheduledCount > 0 -> MaterialTheme.colorScheme.secondaryContainer
                                    else -> StatusResolvedBg
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            if (hasAnyNotice) Icons.Rounded.NotificationsActive else Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = when {
                                hasIssues -> StatusDanger
                                scheduledCount > 0 -> MaterialTheme.colorScheme.secondary
                                else -> StatusResolved
                            },
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Estado de servicios públicos",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = when {
                                activeAlerts.isNotEmpty() && scheduledCount > 0 ->
                                    "${activeAlerts.size} alerta(s) activa(s) y $scheduledCount corte(s) programado(s) verificados ($VERIFIED_SNAPSHOT_DATE)."
                                activeAlerts.isNotEmpty() ->
                                    "${activeAlerts.size} alerta(s) activa(s) en ${city.name}. Tocá para ver fuentes y zonas."
                                scheduledCount > 0 ->
                                    "$scheduledCount corte(s) programado(s) verificado(s) para el 29/12 ($VERIFIED_SNAPSHOT_DATE). Tocá para ver detalle."
                                else ->
                                    "Sin cortes confirmados registrados en ${city.name}."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        Icons.Rounded.ChevronRight,
                        contentDescription = "Ver alertas",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Quick Actions (2 rows x 4)
        item {
            SectionHeader(title = "Accesos rápidos")
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickActionTile("Reportar", Icons.Rounded.Campaign, MaterialTheme.colorScheme.secondary, MaterialTheme.colorScheme.secondaryContainer, onOpenReportDialog, Modifier.weight(1f))
                    QuickActionTile("Alertas", Icons.Rounded.NotificationsActive, StatusDanger, StatusDangerBg, { onOpenCommunitySection(1) }, Modifier.weight(1f))
                    QuickActionTile("Servicios", Icons.Rounded.LocalHospital, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer, { onOpenCommunitySection(5) }, Modifier.weight(1f))
                    QuickActionTile("Eventos", Icons.Rounded.Event, MaterialTheme.colorScheme.tertiary, MaterialTheme.colorScheme.tertiaryContainer, { onOpenCommunitySection(2) }, Modifier.weight(1f))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickActionTile("Objetos", Icons.Rounded.Inventory2, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.surfaceVariant, { onOpenCommunitySection(3) }, Modifier.weight(1f))
                    QuickActionTile("Mascotas", Icons.Rounded.Pets, MaterialTheme.colorScheme.secondary, MaterialTheme.colorScheme.surfaceVariant, { onOpenCommunitySection(4) }, Modifier.weight(1f))
                    QuickActionTile("Tránsito", Icons.Rounded.DirectionsBus, MaterialTheme.colorScheme.tertiary, MaterialTheme.colorScheme.surfaceVariant, { onOpenCommunitySection(5) }, Modifier.weight(1f))
                    QuickActionTile("BarrIA", Icons.Rounded.AutoAwesome, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer, { onNavigateToTab("barria") }, Modifier.weight(1f))
                }
            }
        }

        // Important Alerts
        item {
            SectionHeader(
                title = "Alertas importantes",
                actionLabel = "Ver todas",
                onAction = { onOpenCommunitySection(1) }
            )
        }
        if (activeAlerts.isEmpty() && officialBulletins.isEmpty()) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No hay alertas activas verificadas en ${city.name}. Si detectás un corte, podés avisar a tus vecinos desde Comunidad.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        } else {
            items(activeAlerts.take(2), key = { it.id }) { alert ->
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenCommunitySection(1) }
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            VerificationBadge(
                                label = CategoryLabels.alertSource[alert.sourceType] ?: alert.sourceType,
                                kind = alert.sourceType
                            )
                            Text(
                                text = CategoryLabels.serviceType[alert.serviceType] ?: alert.serviceType,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(alert.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        Text("${alert.zone} · ${alert.sourceName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            items(officialBulletins.take(2), key = { it.id }) { bulletin ->
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenCommunitySection(1) }
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            VerificationBadge(
                                label = bulletin.statusLabel,
                                kind = when (bulletin.statusKind) {
                                    "SCHEDULED" -> "UNVERIFIED"
                                    "WEATHER_NOTICE" -> "DANGER"
                                    else -> "OFFICIAL"
                                }
                            )
                            Text(
                                text = bulletin.serviceLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(bulletin.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        Text("${bulletin.schedule} · Verif. ${bulletin.verifiedDate}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        // Nearby Reports
        item {
            SectionHeader(
                title = "Novedades cercanas",
                actionLabel = "Reportar",
                onAction = onOpenReportDialog
            )
        }
        if (cityReports.isEmpty()) {
            item {
                EmptyCommunityCard(
                    title = "Tu barrio está tranquilo",
                    subtitle = "Todavía no hay reportes vecinales aprobados en ${city.name}. Sé el primero en informar alumbrado, agua o calles.",
                    actionLabel = "Crear primer reporte",
                    onAction = onOpenReportDialog
                )
            }
        } else {
            items(cityReports.take(3), key = { it.id }) { report ->
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenCommunitySection(0) }
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            VerificationBadge(
                                label = CategoryLabels.reportStatus[report.status] ?: report.status,
                                kind = if (report.status == "RESOLVED") "RESOLVED" else "NEIGHBOR_REPORT"
                            )
                            Text(
                                text = "${report.confirmationsCount} conf.",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(report.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        Text(
                            "${report.neighborhood} · ${report.approxLocation}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Upcoming Events
        item {
            SectionHeader(
                title = "Eventos próximos",
                actionLabel = "Agenda",
                onAction = { onOpenCommunitySection(2) }
            )
        }
        if (cityEvents.isEmpty()) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Aún no hay eventos aprobados en ${city.name}. Podés sugerir ferias, talleres o actividades desde la pestaña Comunidad.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        } else {
            items(cityEvents.take(3), key = { it.id }) { event ->
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenCommunitySection(2) }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(MaterialTheme.shapes.small)
                                .background(MaterialTheme.colorScheme.tertiaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Event, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(event.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${event.dateLabel} · ${event.timeLabel}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(event.locationName, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WeatherCard(
    weatherState: UiState<WeatherSnapshot>,
    onRefresh: () -> Unit,
    onOpenDetail: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(enabled = weatherState is UiState.Success, onClick = onOpenDetail)
            .testTag("home_weather_card")
    ) {
        when (weatherState) {
            UiState.Loading -> {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                    Text("Consultando clima real en Open-Meteo...", style = MaterialTheme.typography.bodyMedium)
                }
            }
            is UiState.Error -> {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Clima no disponible", style = MaterialTheme.typography.titleMedium)
                        Text(weatherState.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Reintentar clima")
                    }
                }
            }
            is UiState.Success -> {
                val w = weatherState.data
                val icon = when {
                    w.weatherCode >= 95 -> Icons.Rounded.Thunderstorm
                    w.weatherCode >= 51 -> Icons.Rounded.WaterDrop
                    w.weatherCode in 1..3 || w.weatherCode in listOf(45, 48) -> Icons.Rounded.Cloud
                    else -> Icons.Rounded.WbSunny
                }
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.secondaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(icon, contentDescription = w.conditionText, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(26.dp))
                            }
                            Column {
                                Text(
                                    text = "${w.tempC}°C",
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${w.conditionText} · Sens. ${w.feelsLikeC}°C",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "Open-Meteo",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Act. ${w.updatedAtLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(2.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Air, contentDescription = null, modifier = Modifier.size(13.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("${w.windKmh} km/h", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Icon(Icons.Rounded.WaterDrop, contentDescription = null, modifier = Modifier.size(13.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("${w.humidityPct}%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    if (w.alertBanner != null) {
                        Surface(color = StatusDangerBg, shape = MaterialTheme.shapes.small, modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = w.alertBanner,
                                style = MaterialTheme.typography.bodySmall,
                                color = StatusDanger,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
