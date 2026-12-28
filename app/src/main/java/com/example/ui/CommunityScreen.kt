package com.example.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Message
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.ThumbDown
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.CategoryLabels
import com.example.data.CityConfig
import com.example.data.CommunityEvent
import com.example.data.LostItem
import com.example.data.LostPet
import com.example.data.NeighborReport
import com.example.data.OfficialSources
import com.example.data.ServiceAlert
import com.example.data.SocialSubmission
import com.example.data.VERIFIED_SNAPSHOT_DATE
import com.example.data.VerifiedDirectory
import com.example.ui.components.Base64Thumbnail
import com.example.ui.components.EmptyCommunityCard
import com.example.ui.components.OfficialBulletinCard
import com.example.ui.components.OfficialMunicipalityCard
import com.example.ui.components.OfficialUtilityCard
import com.example.ui.components.VerificationBadge
import com.example.ui.theme.StatusDanger

@Composable
fun CommunityScreen(
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    currentUserId: String,
    isAdmin: Boolean,
    city: CityConfig,
    reports: List<NeighborReport>,
    alerts: List<ServiceAlert>,
    events: List<CommunityEvent>,
    lostItems: List<LostItem>,
    lostPets: List<LostPet>,
    socialPosts: List<SocialSubmission>,
    onOpenCreateReport: () -> Unit,
    onOpenCreateAlert: () -> Unit,
    onOpenCreateEvent: () -> Unit,
    onOpenCreateLostItem: () -> Unit,
    onOpenCreateLostPet: () -> Unit,
    onVoteReport: (NeighborReport, Boolean) -> Unit,
    onToggleAlertResolved: (ServiceAlert) -> Unit,
    onResolveLostItem: (LostItem) -> Unit,
    onResolveLostPet: (LostPet) -> Unit,
    onOpenContact: (recipientId: String, targetType: String, targetId: String, targetTitle: String) -> Unit,
    onOpenFlag: (collection: String, id: String) -> Unit
) {
    val context = LocalContext.current
    val tabs = listOf("Reportes", "Alertas", "Eventos", "Objetos", "Mascotas", "Servicios", "Redes")

    val cityReports = reports.filter { it.cityId == city.id && (it.moderationStatus == "APPROVED" || it.userId == currentUserId || isAdmin) }
    val cityAlerts = alerts.filter { it.cityId == city.id }
    val cityEvents = events.filter { it.cityId == city.id && (it.moderationStatus == "APPROVED" || it.userId == currentUserId || isAdmin) }
    val cityItems = lostItems.filter { it.cityId == city.id && (it.moderationStatus == "APPROVED" || it.userId == currentUserId || isAdmin) }
    val cityPets = lostPets.filter { it.cityId == city.id && (it.moderationStatus == "APPROVED" || it.userId == currentUserId || isAdmin) }
    val citySocial = socialPosts.filter { it.cityId == city.id && it.status == "APPROVED" }
    val officialBulletins = OfficialSources.bulletinsForCity(city)
    var showAllCountryUtilities by remember { mutableStateOf(false) }
    var showAllCountryMunicipalities by remember { mutableStateOf(false) }
    val utilityChannels = OfficialSources.utilitiesForCity(city, showAllCountryUtilities)
    val municipalityChannels = OfficialSources.municipalitiesForCity(city, showAllCountryMunicipalities)

    // Group duplicate report counts by category + neighborhood
    val duplicateCounts = cityReports.groupingBy { it.duplicateGroupKey }.eachCount()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (selectedTab in 0..4) {
                FloatingActionButton(
                    onClick = {
                        when (selectedTab) {
                            0 -> onOpenCreateReport()
                            1 -> onOpenCreateAlert()
                            2 -> onOpenCreateEvent()
                            3 -> onOpenCreateLostItem()
                            4 -> onOpenCreateLostPet()
                        }
                    },
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary,
                    modifier = Modifier
                        .padding(bottom = 78.dp)
                        .testTag("community_fab_create")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Nueva publicación")
                }
            }
        }
    ) { _ ->
        Column(modifier = Modifier.fillMaxSize()) {
            // Section Selector Tabs
            Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    tabs.forEachIndexed { idx, label ->
                        FilterChip(
                            selected = selectedTab == idx,
                            onClick = { onSelectTab(idx) },
                            label = { Text(label) },
                            modifier = Modifier.testTag("community_tab_$idx")
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 164.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (selectedTab) {
                    // 0. REPORTES VECINALES
                    0 -> {
                        if (cityReports.isEmpty()) {
                            item {
                                EmptyCommunityCard(
                                    title = "Sin reportes vecinales en ${city.name}",
                                    subtitle = "Informá alumbrado roto, pérdidas de agua, semáforos averiados o calles dañadas. BarrIA revisará tu publicación.",
                                    actionLabel = "Crear reporte",
                                    onAction = onOpenCreateReport
                                )
                            }
                        } else {
                            items(cityReports, key = { it.id }) { report ->
                                val groupSize = duplicateCounts[report.duplicateGroupKey] ?: 1
                                val iConfirmed = report.confirmedBy.contains(currentUserId)
                                val iDisputed = report.disputedBy.contains(currentUserId)
                                Surface(
                                    shape = MaterialTheme.shapes.large,
                                    color = MaterialTheme.colorScheme.surface,
                                    tonalElevation = 1.dp,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                                VerificationBadge(
                                                    label = CategoryLabels.labelOf(CategoryLabels.reportCategories, report.category),
                                                    kind = if (report.status == "RESOLVED") "RESOLVED" else "NEIGHBOR_REPORT"
                                                )
                                                if (report.moderationStatus == "PENDING_REVIEW") {
                                                    VerificationBadge("En revisión", "UNVERIFIED")
                                                } else if (groupSize > 1) {
                                                    VerificationBadge("$groupSize similares", "UNVERIFIED")
                                                }
                                            }
                                            IconButton(onClick = { onOpenFlag("reports", report.id) }) {
                                                Icon(Icons.Rounded.Flag, contentDescription = "Denunciar", modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                        Text(report.title, style = MaterialTheme.typography.titleMedium)
                                        Text(report.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Base64Thumbnail(
                                            base64 = report.photoBase64,
                                            contentDescription = report.title,
                                            modifier = Modifier.fillMaxWidth().height(150.dp)
                                        )
                                        Text(
                                            "${report.neighborhood} · ${report.approxLocation} · Por ${report.authorName}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (report.moderationStatus == "APPROVED") {
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                if (iConfirmed) {
                                                    Button(onClick = { onVoteReport(report, true) }, modifier = Modifier.weight(1f)) {
                                                        Icon(Icons.Rounded.ThumbUp, contentDescription = null, modifier = Modifier.size(16.dp))
                                                        Spacer(Modifier.width(6.dp))
                                                        Text("Confirmar (${report.confirmationsCount})")
                                                    }
                                                } else {
                                                    OutlinedButton(onClick = { onVoteReport(report, true) }, modifier = Modifier.weight(1f)) {
                                                        Icon(Icons.Rounded.ThumbUp, contentDescription = null, modifier = Modifier.size(16.dp))
                                                        Spacer(Modifier.width(6.dp))
                                                        Text("Confirmar (${report.confirmationsCount})")
                                                    }
                                                }
                                                if (iDisputed) {
                                                    Button(onClick = { onVoteReport(report, false) }, modifier = Modifier.weight(1f)) {
                                                        Icon(Icons.Rounded.ThumbDown, contentDescription = null, modifier = Modifier.size(16.dp))
                                                        Spacer(Modifier.width(6.dp))
                                                        Text("Cuestionar (${report.disputesCount})")
                                                    }
                                                } else {
                                                    OutlinedButton(onClick = { onVoteReport(report, false) }, modifier = Modifier.weight(1f)) {
                                                        Icon(Icons.Rounded.ThumbDown, contentDescription = null, modifier = Modifier.size(16.dp))
                                                        Spacer(Modifier.width(6.dp))
                                                        Text("Cuestionar (${report.disputesCount})")
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 1. ALERTAS DE SERVICIOS
                    1 -> {
                        if (officialBulletins.isNotEmpty()) {
                            item {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        "Boletines oficiales verificados ($VERIFIED_SNAPSHOT_DATE)",
                                        style = MaterialTheme.typography.titleLarge
                                    )
                                    Text(
                                        "Cortes programados y avisos oficiales verificados en fuentes públicas. No incluye fallas no confirmadas.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            items(officialBulletins, key = { it.id }) { bulletin ->
                                OfficialBulletinCard(bulletin = bulletin)
                            }
                        }

                        item {
                            Text(
                                "Alertas en vivo de la comunidad · ${city.name}",
                                style = MaterialTheme.typography.titleLarge
                            )
                        }
                        if (cityAlerts.isEmpty()) {
                            item {
                                EmptyCommunityCard(
                                    title = "Sin alertas comunitarias activas en ${city.name}",
                                    subtitle = "No inventamos cortes ni interrupciones. Solo mostramos fuentes oficiales verificadas y reportes vecinales.",
                                    actionLabel = "Informar corte vecinal",
                                    onAction = onOpenCreateAlert
                                )
                            }
                        } else {
                            items(cityAlerts, key = { it.id }) { alert ->
                                Surface(
                                    shape = MaterialTheme.shapes.large,
                                    color = MaterialTheme.colorScheme.surface,
                                    tonalElevation = 1.dp,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            VerificationBadge(
                                                label = if (alert.resolved) "Solucionado" else (CategoryLabels.alertSource[alert.sourceType] ?: alert.sourceType),
                                                kind = if (alert.resolved) "RESOLVED" else alert.sourceType
                                            )
                                            Text(
                                                CategoryLabels.serviceType[alert.serviceType] ?: alert.serviceType,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        Text(alert.title, style = MaterialTheme.typography.titleMedium)
                                        Text(alert.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(
                                            "Zona: ${alert.zone} · Fuente: ${alert.sourceName}" +
                                                (if (alert.estimatedDuration.isNotBlank()) " · Duración est.: ${alert.estimatedDuration}" else ""),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (isAdmin || alert.userId == currentUserId) {
                                            OutlinedButton(onClick = { onToggleAlertResolved(alert) }) {
                                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text(if (alert.resolved) "Reabrir alerta" else "Marcar restablecido")
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    "Canales oficiales de luz, agua, gas y clima",
                                    style = MaterialTheme.typography.titleLarge
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(
                                        selected = !showAllCountryUtilities,
                                        onClick = { showAllCountryUtilities = false },
                                        label = { Text("Mi provincia + SMN") },
                                        modifier = Modifier.testTag("utilities_filter_local")
                                    )
                                    FilterChip(
                                        selected = showAllCountryUtilities,
                                        onClick = { showAllCountryUtilities = true },
                                        label = { Text("Todo el país") },
                                        modifier = Modifier.testTag("utilities_filter_all")
                                    )
                                }
                            }
                        }
                        items(utilityChannels, key = { it.id }) { channel ->
                            OfficialUtilityCard(channel = channel)
                        }
                    }

                    // 2. EVENTOS
                    2 -> {
                        if (cityEvents.isEmpty()) {
                            item {
                                EmptyCommunityCard(
                                    title = "No hay eventos publicados",
                                    subtitle = "Sugerí ferias, talleres, campañas de salud o actividades culturales. Se moderan antes de publicarse.",
                                    actionLabel = "Sugerir evento",
                                    onAction = onOpenCreateEvent
                                )
                            }
                        } else {
                            items(cityEvents, key = { it.id }) { event ->
                                Surface(
                                    shape = MaterialTheme.shapes.large,
                                    color = MaterialTheme.colorScheme.surface,
                                    tonalElevation = 1.dp,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            VerificationBadge(
                                                label = if (event.verificationStatus == "OFFICIAL") "Oficial" else if (event.moderationStatus == "PENDING_REVIEW") "Pendiente" else "Comunitario",
                                                kind = if (event.verificationStatus == "OFFICIAL") "OFFICIAL" else if (event.moderationStatus == "PENDING_REVIEW") "UNVERIFIED" else "COMMUNITY"
                                            )
                                            VerificationBadge(
                                                label = CategoryLabels.labelOf(CategoryLabels.eventCategories, event.category),
                                                kind = "NEIGHBOR_REPORT"
                                            )
                                        }
                                        Text(event.title, style = MaterialTheme.typography.titleMedium)
                                        Text(event.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text("${event.dateLabel} · ${event.timeLabel} · ${event.locationName}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                        Text("Organiza: ${event.organizer} · Fuente: ${event.sourceName}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }

                    // 3. OBJETOS PERDIDOS
                    3 -> {
                        if (cityItems.isEmpty()) {
                            item {
                                EmptyCommunityCard(
                                    title = "Sin objetos perdidos o encontrados",
                                    subtitle = "No publiques números de DNI ni domicilios exactos. BarrIA protege tus datos personales y el contacto es privado.",
                                    actionLabel = "Publicar objeto",
                                    onAction = onOpenCreateLostItem
                                )
                            }
                        } else {
                            items(cityItems, key = { it.id }) { item ->
                                Surface(
                                    shape = MaterialTheme.shapes.large,
                                    color = MaterialTheme.colorScheme.surface,
                                    tonalElevation = 1.dp,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            VerificationBadge(
                                                label = if (item.status == "RESOLVED") "Entregado" else if (item.postKind == "LOST") "Perdido" else "Encontrado",
                                                kind = if (item.status == "RESOLVED") "RESOLVED" else if (item.postKind == "LOST") "DANGER" else "OFFICIAL"
                                            )
                                            Text(CategoryLabels.labelOf(CategoryLabels.lostItemCategories, item.category), style = MaterialTheme.typography.labelSmall)
                                        }
                                        Text(item.title, style = MaterialTheme.typography.titleMedium)
                                        Text(item.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Base64Thumbnail(item.photoBase64, item.title, Modifier.fillMaxWidth().height(140.dp))
                                        Text("${item.neighborhood} · ${item.approxLocation}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        if (item.userId != currentUserId && item.status == "ACTIVE") {
                                            Button(onClick = { onOpenContact(item.userId, "LOST_ITEM", item.id, item.title) }) {
                                                Icon(Icons.Rounded.Message, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("Contactar en privado")
                                            }
                                        } else if (item.userId == currentUserId && item.status == "ACTIVE") {
                                            OutlinedButton(onClick = { onResolveLostItem(item) }) {
                                                Text("Marcar como devuelto")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 4. MASCOTAS PERDIDAS
                    4 -> {
                        if (cityPets.isEmpty()) {
                            item {
                                EmptyCommunityCard(
                                    title = "Sin avisos de mascotas en ${city.name}",
                                    subtitle = "Publicá mascotas perdidas o encontradas con foto y zona aproximada. Contacto privado sin exponer tu teléfono.",
                                    actionLabel = "Publicar mascota",
                                    onAction = onOpenCreateLostPet
                                )
                            }
                        } else {
                            items(cityPets, key = { it.id }) { pet ->
                                Surface(
                                    shape = MaterialTheme.shapes.large,
                                    color = MaterialTheme.colorScheme.surface,
                                    tonalElevation = 1.dp,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            VerificationBadge(
                                                label = if (pet.status == "RESOLVED") "Reencontrada" else if (pet.postKind == "LOST") "Perdida" else "Encontrada",
                                                kind = if (pet.status == "RESOLVED") "RESOLVED" else if (pet.postKind == "LOST") "DANGER" else "OFFICIAL"
                                            )
                                            Text(CategoryLabels.labelOf(CategoryLabels.petTypes, pet.petType), style = MaterialTheme.typography.labelSmall)
                                        }
                                        Text(pet.petName, style = MaterialTheme.typography.titleMedium)
                                        Text(pet.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Base64Thumbnail(pet.photoBase64, pet.petName, Modifier.fillMaxWidth().height(160.dp))
                                        Text("${pet.neighborhood} · ${pet.approxLocation}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        if (pet.userId != currentUserId && pet.status == "ACTIVE") {
                                            Button(onClick = { onOpenContact(pet.userId, "LOST_PET", pet.id, pet.petName) }) {
                                                Icon(Icons.Rounded.Message, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("Enviar aviso privado")
                                            }
                                        } else if (pet.userId == currentUserId && pet.status == "ACTIVE") {
                                            OutlinedButton(onClick = { onResolveLostPet(pet) }) {
                                                Text("Marcar como reencontrada")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 5. SERVICIOS CERCANOS & TRÁNSITO
                    5 -> {
                        item {
                            Text("Emergencias", style = MaterialTheme.typography.titleLarge)
                            Spacer(Modifier.height(6.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                VerifiedDirectory.emergencyNumbers.forEach { (name, number, desc) ->
                                    Surface(
                                        shape = MaterialTheme.shapes.medium,
                                        color = MaterialTheme.colorScheme.surface,
                                        tonalElevation = 1.dp,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                runCatching {
                                                    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number")))
                                                }
                                            }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(name, style = MaterialTheme.typography.titleMedium)
                                                Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(50)) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(Icons.Rounded.Call, contentDescription = null, tint = StatusDanger, modifier = Modifier.size(15.dp))
                                                    Text(number, fontWeight = FontWeight.Bold, color = StatusDanger)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item { Text("Directorio verificado · ${city.name}", style = MaterialTheme.typography.titleLarge) }
                        items(VerifiedDirectory.forCity(city.id), key = { it.id }) { place ->
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surface,
                                tonalElevation = 1.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(place.name, style = MaterialTheme.typography.titleMedium)
                                        Text(place.address, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text("${CategoryLabels.placeCategories[place.category] ?: place.category} · ${place.hours}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                        if (place.note.isNotBlank()) {
                                            Text(place.note, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                    if (!place.phone.isNullOrBlank()) {
                                        IconButton(onClick = {
                                            runCatching {
                                                context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${place.phone}")))
                                            }
                                        }) {
                                            Icon(Icons.Rounded.Call, contentDescription = "Llamar a ${place.name}", tint = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                }
                            }
                        }

                        item { Text("Transporte y movilidad", style = MaterialTheme.typography.titleLarge) }
                        items(VerifiedDirectory.transportNotes) { t ->
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Rounded.DirectionsBus, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(t.title, style = MaterialTheme.typography.titleMedium)
                                        Text(t.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text("Fuente: ${t.sourceName}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }
                    }

                    // 6. REDES Y FUENTES OFICIALES (Transparent integration status)
                    6 -> {
                        item {
                            Surface(
                                shape = MaterialTheme.shapes.large,
                                color = MaterialTheme.colorScheme.surface,
                                tonalElevation = 1.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.Link, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        Text("Integraciones sociales", style = MaterialTheme.typography.titleMedium)
                                    }
                                    VerificationBadge("Sin token OAuth de Meta", "UNVERIFIED")
                                    Text(
                                        "No es posible iniciar sesión ni extraer publicaciones de Instagram o Facebook sin tokens autorizados de Meta Graph API. No simulamos conexiones ni accedemos a cuentas privadas. Los administradores pueden cargar comunicados oficiales para que BarrIA los analice y clasifique.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    "Portales oficiales de municipalidades",
                                    style = MaterialTheme.typography.titleLarge
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(
                                        selected = !showAllCountryMunicipalities,
                                        onClick = { showAllCountryMunicipalities = false },
                                        label = { Text("Mi provincia") },
                                        modifier = Modifier.testTag("municipalities_filter_local")
                                    )
                                    FilterChip(
                                        selected = showAllCountryMunicipalities,
                                        onClick = { showAllCountryMunicipalities = true },
                                        label = { Text("Todo el país") },
                                        modifier = Modifier.testTag("municipalities_filter_all")
                                    )
                                }
                            }
                        }
                        items(municipalityChannels, key = { it.id }) { muni ->
                            OfficialMunicipalityCard(municipality = muni)
                        }
                        item {
                            Text(
                                "Publicaciones sociales aprobadas",
                                style = MaterialTheme.typography.titleLarge
                            )
                        }
                        if (citySocial.isEmpty()) {
                            item {
                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        "Todavía no hay publicaciones oficiales aprobadas para ${city.name}.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(14.dp)
                                    )
                                }
                            }
                        } else {
                            items(citySocial, key = { it.id }) { sub ->
                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.surface,
                                    tonalElevation = 1.dp,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            VerificationBadge(sub.platform, "OFFICIAL")
                                            if (sub.aiCategory.isNotBlank()) VerificationBadge(sub.aiCategory, "NEIGHBOR_REPORT")
                                        }
                                        Text(sub.accountName, style = MaterialTheme.typography.titleMedium)
                                        Text(sub.aiSummary.ifBlank { sub.excerpt }, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        OutlinedButton(onClick = {
                                            runCatching {
                                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(sub.postUrl)))
                                            }
                                        }) {
                                            Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Ver publicación original")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
