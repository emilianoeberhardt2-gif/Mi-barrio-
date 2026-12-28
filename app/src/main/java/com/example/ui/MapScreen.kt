package com.example.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Park
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Recycling
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.data.CategoryLabels
import com.example.data.CityConfig
import com.example.data.NeighborReport
import com.example.data.ServiceAlert
import com.example.data.VerifiedDirectory
import com.example.ui.components.VerificationBadge
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusNeighbor
import com.example.ui.theme.StatusOfficial
import com.example.ui.theme.StatusPending
import com.example.ui.theme.StatusResolved
import kotlin.math.roundToInt

private data class MapPin(
    val id: String,
    val title: String,
    val subtitle: String,
    val layer: String,
    val badgeLabel: String,
    val badgeKind: String,
    val lat: Double,
    val lng: Double,
    val phone: String? = null,
    val updatedNote: String = "",
    val color: Color
)

@Composable
fun MapScreen(
    city: CityConfig,
    alerts: List<ServiceAlert>,
    reports: List<NeighborReport>,
    onOpenReportDialog: () -> Unit
) {
    val context = LocalContext.current
    var activeLayer by remember { mutableStateOf("ALL") }
    var selectedPin by remember { mutableStateOf<MapPin?>(null) }
    var scale by remember { mutableFloatStateOf(1f) }
    var panX by remember { mutableFloatStateOf(0f) }
    var panY by remember { mutableFloatStateOf(0f) }

    val layerOptions = listOf(
        "ALL" to "Todas",
        "ALERTS" to "Cortes",
        "REPORTS" to "Reportes",
        "HEALTH" to "Salud",
        "SERVICES" to "Servicios",
        "PLAZA" to "Plazas"
    )

    val allPins = remember(city.id, alerts, reports) {
        val list = mutableListOf<MapPin>()
        alerts.filter { it.cityId == city.id && !it.resolved }.forEach { a ->
            list.add(
                MapPin(
                    id = "alert_${a.id}",
                    title = a.title,
                    subtitle = "${a.zone} · ${a.description}",
                    layer = "ALERTS",
                    badgeLabel = CategoryLabels.alertSource[a.sourceType] ?: a.sourceType,
                    badgeKind = a.sourceType,
                    lat = a.lat,
                    lng = a.lng,
                    updatedNote = "Fuente: ${a.sourceName}",
                    color = StatusDanger
                )
            )
        }
        reports.filter { it.cityId == city.id && it.moderationStatus == "APPROVED" }.forEach { r ->
            list.add(
                MapPin(
                    id = "rep_${r.id}",
                    title = r.title,
                    subtitle = "${r.neighborhood} · ${r.approxLocation}\n${r.description}",
                    layer = "REPORTS",
                    badgeLabel = CategoryLabels.labelOf(CategoryLabels.reportCategories, r.category),
                    badgeKind = if (r.status == "RESOLVED") "RESOLVED" else "NEIGHBOR_REPORT",
                    lat = r.lat,
                    lng = r.lng,
                    updatedNote = "${r.confirmationsCount} confirmaciones vecinales",
                    color = StatusPending
                )
            )
        }
        VerifiedDirectory.forCity(city.id).forEach { p ->
            val (layer, color) = when (p.category) {
                "HOSPITAL", "HEALTH_CENTER", "PHARMACY" -> "HEALTH" to StatusOfficial
                "PLAZA" -> "PLAZA" to StatusResolved
                else -> "SERVICES" to StatusNeighbor
            }
            list.add(
                MapPin(
                    id = "place_${p.id}",
                    title = p.name,
                    subtitle = "${p.address}\n${p.hours}${if (p.note.isNotBlank()) "\n${p.note}" else ""}",
                    layer = layer,
                    badgeLabel = CategoryLabels.placeCategories[p.category] ?: p.category,
                    badgeKind = "OFFICIAL",
                    lat = p.lat,
                    lng = p.lng,
                    phone = p.phone,
                    updatedNote = "Directorio verificado · ${city.name}",
                    color = color
                )
            )
        }
        list
    }

    val visiblePins = remember(allPins, activeLayer) {
        if (activeLayer == "ALL") allPins else allPins.filter { it.layer == activeLayer }
    }

    val bgCanvas = MaterialTheme.colorScheme.surfaceVariant
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
    val parkColor = StatusResolved.copy(alpha = 0.14f)
    val riverColor = StatusNeighbor.copy(alpha = 0.25f)
    val centerRingColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)

    Box(modifier = Modifier.fillMaxSize().background(bgCanvas)) {
        // Interactive Zoomable & Pannable Layered Neighborhood Map
        androidx.compose.foundation.layout.BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        scale = (scale * zoom).coerceIn(0.75f, 3.5f)
                        panX = (panX + pan.x).coerceIn(-600f, 600f)
                        panY = (panY + pan.y).coerceIn(-600f, 600f)
                    }
                }
        ) {
            val density = LocalDensity.current
            val widthPx = with(density) { maxWidth.toPx() }
            val heightPx = with(density) { maxHeight.toPx() }
            val latSpan = 0.055
            val lngSpan = 0.068

            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f + panX
                val cy = size.height / 2f + panY
                val step = 56f * scale

                // Urban street grid
                var x = (cx % step)
                while (x < size.width) {
                    drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1.5f)
                    x += step
                }
                var y = (cy % step)
                while (y < size.height) {
                    drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.5f)
                    y += step
                }

                // Stylized river / La Cañada corridor
                val riverPath = Path().apply {
                    moveTo(cx - 180f * scale, cy - 280f * scale)
                    cubicTo(cx - 60f * scale, cy - 90f * scale, cx + 40f * scale, cy + 40f * scale, cx + 220f * scale, cy + 200f * scale)
                }
                drawPath(riverPath, riverColor, style = Stroke(width = 16f * scale))

                // Green plaza block hints
                drawCircle(parkColor, radius = 48f * scale, center = Offset(cx + 85f * scale, cy + 70f * scale))
                drawCircle(parkColor, radius = 34f * scale, center = Offset(cx - 65f * scale, cy - 80f * scale))

                // City coverage radius rings
                drawCircle(
                    color = centerRingColor,
                    radius = 120f * scale,
                    center = Offset(cx, cy),
                    style = Stroke(width = 2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f)))
                )
                drawCircle(
                    color = centerRingColor,
                    radius = 220f * scale,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 12f)))
                )
                drawCircle(color = StatusOfficial, radius = 6.dp.toPx(), center = Offset(cx, cy))
            }

            // Interactive Pins mapped by real Lat/Lng coordinates
            visiblePins.forEach { pin ->
                val normX = ((pin.lng - city.lng) / lngSpan).toFloat()
                val normY = (-(pin.lat - city.lat) / latSpan).toFloat()
                val px = (widthPx / 2f) + (normX * widthPx * 0.72f * scale) + panX
                val py = (heightPx / 2f) + (normY * heightPx * 0.62f * scale) + panY

                if (px in -40f..(widthPx + 40f) && py in -40f..(heightPx + 40f)) {
                    val isSelected = selectedPin?.id == pin.id
                    val icon = when (pin.layer) {
                        "ALERTS" -> Icons.Rounded.NotificationsActive
                        "REPORTS" -> Icons.Rounded.ReportProblem
                        "HEALTH" -> Icons.Rounded.LocalHospital
                        "PLAZA" -> Icons.Rounded.Park
                        else -> if (pin.badgeLabel.contains("WiFi")) Icons.Rounded.Wifi
                        else if (pin.badgeLabel.contains("Reciclaje")) Icons.Rounded.Recycling
                        else Icons.Rounded.Place
                    }
                    Box(
                        modifier = Modifier
                            .offset { IntOffset((px - 24.dp.toPx()).roundToInt(), (py - 24.dp.toPx()).roundToInt()) }
                            .size(48.dp)
                            .clickable { selectedPin = pin },
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else pin.color,
                            shadowElevation = if (isSelected) 6.dp else 3.dp,
                            modifier = Modifier.size(if (isSelected) 38.dp else 30.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(icon, contentDescription = pin.title, tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }

        // Top Filter Header
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(top = 10.dp)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                shape = MaterialTheme.shapes.large,
                shadowElevation = 3.dp,
                modifier = Modifier
                    .padding(horizontal = 14.dp)
                    .fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(vertical = 10.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Mapa de ${city.name}", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${visiblePins.size} punto(s) · Datos verificados y comunitarios",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable(onClick = onOpenReportDialog)
                                .testTag("map_report_button")
                        ) {
                            Text(
                                "+ Reportar",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        layerOptions.forEach { (key, label) ->
                            FilterChip(
                                selected = activeLayer == key,
                                onClick = { activeLayer = key },
                                label = { Text(label, style = MaterialTheme.typography.labelMedium) }
                            )
                        }
                    }
                }
            }
        }

        // Map Zoom Controls
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surface, shadowElevation = 3.dp) {
                IconButton(onClick = { scale = (scale * 1.25f).coerceAtMost(3.5f) }) {
                    Icon(Icons.Rounded.Add, contentDescription = "Acercar mapa")
                }
            }
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surface, shadowElevation = 3.dp) {
                IconButton(onClick = { scale = (scale * 0.8f).coerceAtLeast(0.75f) }) {
                    Icon(Icons.Rounded.Remove, contentDescription = "Alejar mapa")
                }
            }
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surface, shadowElevation = 3.dp) {
                IconButton(onClick = { scale = 1f; panX = 0f; panY = 0f }) {
                    Icon(Icons.Rounded.MyLocation, contentDescription = "Centrar mapa")
                }
            }
        }

        // Bottom Pin Inspector Sheet
        AnimatedVisibility(
            visible = selectedPin != null,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(start = 14.dp, end = 14.dp, bottom = 92.dp)
        ) {
            val pin = selectedPin
            if (pin != null) {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 8.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            VerificationBadge(label = pin.badgeLabel, kind = pin.badgeKind)
                            IconButton(onClick = { selectedPin = null }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Cerrar detalle")
                            }
                        }
                        Text(pin.title, style = MaterialTheme.typography.titleLarge)
                        Text(pin.subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(pin.updatedNote, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    val geo = Uri.parse("geo:${pin.lat},${pin.lng}?q=${pin.lat},${pin.lng}(${Uri.encode(pin.title)})")
                                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, geo)) }
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Directions, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Cómo llegar")
                            }
                            if (!pin.phone.isNullOrBlank()) {
                                OutlinedButton(
                                    onClick = {
                                        val tel = Uri.parse("tel:${pin.phone}")
                                        runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, tel)) }
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Llamar")
                                }
                            }
                        }
                    }
                }
            }
        }

        // Map Source Note when no pin is selected
        if (selectedPin == null) {
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 96.dp)
            ) {
                Text(
                    text = "Tocá cualquier pin · Arrastrá o pellizcá para navegar",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                )
            }
        }
    }
}
