package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.AdminLog
import com.example.data.CommunityEvent
import com.example.data.ContentFlag
import com.example.data.LostItem
import com.example.data.LostPet
import com.example.data.NeighborReport
import com.example.data.ServiceAlert
import com.example.data.SocialSubmission
import com.example.ui.components.VerificationBadge

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminPanelScreen(
    reports: List<NeighborReport>,
    events: List<CommunityEvent>,
    lostItems: List<LostItem>,
    lostPets: List<LostPet>,
    alerts: List<ServiceAlert>,
    flags: List<ContentFlag>,
    socialSubmissions: List<SocialSubmission>,
    adminLogs: List<AdminLog>,
    onBack: () -> Unit,
    onModerateReport: (NeighborReport, Boolean) -> Unit,
    onModerateEvent: (CommunityEvent, Boolean, Boolean) -> Unit,
    onModerateItem: (LostItem, Boolean) -> Unit,
    onModeratePet: (LostPet, Boolean) -> Unit,
    onDelete: (collection: String, id: String, label: String) -> Unit,
    onResolveFlag: (ContentFlag) -> Unit,
    onOpenCreateAlert: () -> Unit,
    onOpenAddSocial: () -> Unit,
    onUpdateSocialStatus: (SocialSubmission, Boolean) -> Unit
) {
    BackHandler(onBack = onBack)
    var tab by remember { mutableIntStateOf(0) }
    val pendingReports = reports.filter { it.moderationStatus == "PENDING_REVIEW" }
    val pendingEvents = events.filter { it.moderationStatus == "PENDING_REVIEW" }
    val pendingItems = lostItems.filter { it.moderationStatus == "PENDING_REVIEW" }
    val pendingPets = lostPets.filter { it.moderationStatus == "PENDING_REVIEW" }
    val openFlags = flags.filter { it.status == "OPEN" }

    val totalPending = pendingReports.size + pendingEvents.size + pendingItems.size + pendingPets.size

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Panel de administración") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Volver")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Stats Summary Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatChip("Pendientes", "$totalPending", Modifier.weight(1f))
                StatChip("Alertas", "${alerts.count { !it.resolved }}", Modifier.weight(1f))
                StatChip("Denuncias", "${openFlags.size}", Modifier.weight(1f))
                StatChip("Logs", "${adminLogs.size}", Modifier.weight(1f))
            }

            // Admin Sub-Tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Moderación", "Alertas", "Denuncias", "Redes", "Auditoría").forEachIndexed { idx, label ->
                    FilterChip(selected = tab == idx, onClick = { tab = idx }, label = { Text(label) })
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (tab) {
                    0 -> {
                        if (totalPending == 0) {
                            item {
                                Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
                                    Text("No hay publicaciones pendientes de revisión humana.", modifier = Modifier.padding(16.dp))
                                }
                            }
                        }
                        items(pendingReports, key = { "pr_${it.id}" }) { r ->
                            AdminReviewCard(
                                badge = "Reporte · Riesgo ${r.moderationRisk}",
                                title = r.title,
                                body = "${r.description}\nBarrIA: ${r.moderationReason}",
                                onApprove = { onModerateReport(r, true) },
                                onReject = { onModerateReport(r, false) },
                                onDelete = { onDelete("reports", r.id, r.title) }
                            )
                        }
                        items(pendingEvents, key = { "pe_${it.id}" }) { e ->
                            AdminReviewCard(
                                badge = "Evento · ${e.dateLabel}",
                                title = e.title,
                                body = "${e.description}\nUbicación: ${e.locationName}\nBarrIA: ${e.moderationReason}",
                                onApprove = { onModerateEvent(e, true, false) },
                                onApproveOfficial = { onModerateEvent(e, true, true) },
                                onReject = { onModerateEvent(e, false, false) },
                                onDelete = { onDelete("events", e.id, e.title) }
                            )
                        }
                        items(pendingItems, key = { "pi_${it.id}" }) { itm ->
                            AdminReviewCard(
                                badge = "Objeto ${itm.postKind}",
                                title = itm.title,
                                body = "${itm.description}\nBarrIA: ${itm.moderationReason}",
                                onApprove = { onModerateItem(itm, true) },
                                onReject = { onModerateItem(itm, false) },
                                onDelete = { onDelete("lost_items", itm.id, itm.title) }
                            )
                        }
                        items(pendingPets, key = { "pp_${it.id}" }) { p ->
                            AdminReviewCard(
                                badge = "Mascota ${p.postKind}",
                                title = p.petName,
                                body = "${p.description}\nBarrIA: ${p.moderationReason}",
                                onApprove = { onModeratePet(p, true) },
                                onReject = { onModeratePet(p, false) },
                                onDelete = { onDelete("lost_pets", p.id, p.petName) }
                            )
                        }
                    }

                    1 -> {
                        item {
                            Button(onClick = onOpenCreateAlert, modifier = Modifier.fillMaxWidth()) {
                                Icon(Icons.Rounded.Add, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Publicar alerta oficial")
                            }
                        }
                        items(alerts, key = { it.id }) { a ->
                            Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        VerificationBadge(a.sourceType, a.sourceType)
                                        Spacer(Modifier.height(4.dp))
                                        Text(a.title, style = MaterialTheme.typography.titleMedium)
                                        Text("${a.zone} · ${a.sourceName}", style = MaterialTheme.typography.bodySmall)
                                    }
                                    IconButton(onClick = { onDelete("alerts", a.id, a.title) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Eliminar alerta")
                                    }
                                }
                            }
                        }
                    }

                    2 -> {
                        if (openFlags.isEmpty()) {
                            item {
                                Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
                                    Text("No hay denuncias abiertas.", modifier = Modifier.padding(16.dp))
                                }
                            }
                        } else {
                            items(openFlags, key = { it.id }) { f ->
                                Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        VerificationBadge("Colección: ${f.targetCollection}", "DANGER")
                                        Text("ID: ${f.targetId}", style = MaterialTheme.typography.labelSmall)
                                        Text("Motivo: ${f.reason}", style = MaterialTheme.typography.bodyMedium)
                                        OutlinedButton(onClick = { onResolveFlag(f) }) { Text("Marcar revisada") }
                                    }
                                }
                            }
                        }
                    }

                    3 -> {
                        item {
                            Button(onClick = onOpenAddSocial, modifier = Modifier.fillMaxWidth()) {
                                Icon(Icons.Rounded.Add, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Agregar enlace oficial (Instagram/Facebook)")
                            }
                        }
                        items(socialSubmissions, key = { it.id }) { s ->
                            Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        VerificationBadge(s.platform, "OFFICIAL")
                                        VerificationBadge(s.status, if (s.status == "APPROVED") "APPROVED" else "UNVERIFIED")
                                    }
                                    Text(s.accountName, style = MaterialTheme.typography.titleMedium)
                                    Text(s.aiSummary.ifBlank { s.excerpt }, style = MaterialTheme.typography.bodySmall)
                                    Text(s.postUrl, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    if (s.status == "PENDING") {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(onClick = { onUpdateSocialStatus(s, true) }) { Text("Aprobar") }
                                            OutlinedButton(onClick = { onUpdateSocialStatus(s, false) }) { Text("Rechazar") }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    4 -> {
                        if (adminLogs.isEmpty()) {
                            item {
                                Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
                                    Text("Sin acciones administrativas registradas aún.", modifier = Modifier.padding(16.dp))
                                }
                            }
                        } else {
                            items(adminLogs, key = { it.id }) { log ->
                                Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(log.action, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                        Text("${log.targetCollection} / ${log.targetId}: ${log.note}", style = MaterialTheme.typography.bodySmall)
                                        Text(log.adminEmail, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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

@Composable
private fun StatChip(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun AdminReviewCard(
    badge: String,
    title: String,
    body: String,
    onApprove: () -> Unit,
    onApproveOfficial: (() -> Unit)? = null,
    onReject: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                VerificationBadge(badge, "UNVERIFIED")
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Eliminar")
                }
            }
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onApprove) { Text("Aprobar") }
                if (onApproveOfficial != null) {
                    OutlinedButton(onClick = onApproveOfficial) { Text("Oficial") }
                }
                OutlinedButton(onClick = onReject) { Text("Rechazar") }
            }
        }
    }
}
