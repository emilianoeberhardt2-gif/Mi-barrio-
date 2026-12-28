package com.example.ui.dialogs

import android.graphics.Bitmap
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.CategoryLabels
import com.example.data.CityConfig
import com.example.ui.components.PhotoPickerField

@Composable
fun CreateReportDialog(
    city: CityConfig,
    defaultNeighborhood: String,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (
        category: String,
        title: String,
        description: String,
        approxLocation: String,
        neighborhood: String,
        photoBitmap: Bitmap?,
        photoBase64: String?
    ) -> Unit
) {
    var category by remember { mutableStateOf("LIGHTING") }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var approxLocation by remember { mutableStateOf("") }
    var neighborhood by remember { mutableStateOf(defaultNeighborhood) }
    var photoBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var photoBase64 by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        title = { Text("Nuevo reporte vecinal") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("BarrIA analizará tu reporte (texto y foto) antes de publicarlo.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CategoryLabels.reportCategories.forEach { (key, label) ->
                        FilterChip(selected = category == key, onClick = { category = key }, label = { Text(label) })
                    }
                }
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Título breve") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("report_title_input"))
                OutlinedTextField(value = neighborhood, onValueChange = { neighborhood = it }, label = { Text("Barrio") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = approxLocation, onValueChange = { approxLocation = it }, label = { Text("Ubicación aproximada") }, placeholder = { Text("Ej. Av. Colón y General Paz") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Descripción") }, minLines = 2, maxLines = 4, modifier = Modifier.fillMaxWidth().testTag("report_desc_input"))
                PhotoPickerField(selectedBitmap = photoBitmap, onImageSelected = { b, s -> photoBitmap = b; photoBase64 = s })
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(category, title, description, approxLocation, neighborhood, photoBitmap, photoBase64) },
                enabled = !isSubmitting,
                modifier = Modifier.testTag("submit_report_button")
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                    Spacer(Modifier.width(8.dp))
                    Text("Analizando...")
                } else Text("Enviar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSubmitting) { Text("Cancelar") }
        }
    )
}

@Composable
fun CreateAlertDialog(
    isAdmin: Boolean,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (serviceType: String, title: String, zone: String, desc: String, duration: String, isOfficial: Boolean, sourceName: String) -> Unit
) {
    var serviceType by remember { mutableStateOf("ELECTRICITY") }
    var title by remember { mutableStateOf("") }
    var zone by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var duration by remember { mutableStateOf("") }
    var sourceName by remember { mutableStateOf("") }
    var official by remember { mutableStateOf(isAdmin) }

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        title = { Text(if (isAdmin) "Registrar alerta" else "Informar corte vecinal") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CategoryLabels.serviceType.forEach { (key, label) ->
                        FilterChip(selected = serviceType == key, onClick = { serviceType = key }, label = { Text(label) })
                    }
                }
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Título") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = zone, onValueChange = { zone = it }, label = { Text("Zona / Barrios afectados") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = duration, onValueChange = { duration = it }, label = { Text("Duración estimada (opcional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = sourceName, onValueChange = { sourceName = it }, label = { Text("Fuente (ej. EPEC, Aguas Cordobesas)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Descripción") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                if (isAdmin) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Marcar como Información oficial", style = MaterialTheme.typography.bodySmall)
                        Switch(checked = official, onCheckedChange = { official = it })
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSubmit(serviceType, title, zone, description, duration, official, sourceName) }, enabled = !isSubmitting) {
                Text(if (isSubmitting) "Guardando..." else "Publicar")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
fun CreateEventDialog(
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (category: String, title: String, desc: String, date: String, time: String, location: String, organizer: String, source: String, url: String) -> Unit
) {
    var category by remember { mutableStateOf("FAIR") }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var date by remember { mutableStateOf("") }
    var time by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var organizer by remember { mutableStateOf("") }
    var source by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        title = { Text("Sugerir evento") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Todos los eventos pasan por moderación antes de publicarse.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CategoryLabels.eventCategories.forEach { (key, label) ->
                        FilterChip(selected = category == key, onClick = { category = key }, label = { Text(label) })
                    }
                }
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Nombre del evento") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Fecha (ej. Sábado 10)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = time, onValueChange = { time = it }, label = { Text("Horario (ej. 16:00 a 20:00)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text("Ubicación") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = organizer, onValueChange = { organizer = it }, label = { Text("Organizador") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = source, onValueChange = { source = it }, label = { Text("Fuente") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("Enlace original (opcional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Descripción") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(onClick = { onSubmit(category, title, description, date, time, location, organizer, source, url) }, enabled = !isSubmitting) {
                Text(if (isSubmitting) "Enviando..." else "Enviar")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
fun CreateLostItemDialog(
    defaultNeighborhood: String,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (postKind: String, category: String, title: String, desc: String, location: String, hood: String, bmp: Bitmap?, b64: String?) -> Unit
) {
    var postKind by remember { mutableStateOf("LOST") }
    var category by remember { mutableStateOf("KEYS") }
    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var hood by remember { mutableStateOf(defaultNeighborhood) }
    var bmp by remember { mutableStateOf<Bitmap?>(null) }
    var b64 by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        title = { Text("Objeto perdido o encontrado") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("No publiques DNI completos ni teléfonos. El contacto es privado.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = postKind == "LOST", onClick = { postKind = "LOST" }, label = { Text("Perdido") })
                    FilterChip(selected = postKind == "FOUND", onClick = { postKind = "FOUND" }, label = { Text("Encontrado") })
                }
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CategoryLabels.lostItemCategories.forEach { (key, label) ->
                        FilterChip(selected = category == key, onClick = { category = key }, label = { Text(label) })
                    }
                }
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("¿Qué objeto es?") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = hood, onValueChange = { hood = it }, label = { Text("Barrio") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text("Zona aproximada") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Descripción sin datos sensibles") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                PhotoPickerField(selectedBitmap = bmp, onImageSelected = { b, s -> bmp = b; b64 = s })
            }
        },
        confirmButton = {
            Button(onClick = { onSubmit(postKind, category, title, desc, location, hood, bmp, b64) }, enabled = !isSubmitting) {
                Text(if (isSubmitting) "Analizando..." else "Publicar")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
fun CreateLostPetDialog(
    defaultNeighborhood: String,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (postKind: String, petType: String, petName: String, desc: String, location: String, hood: String, bmp: Bitmap?, b64: String?) -> Unit
) {
    var postKind by remember { mutableStateOf("LOST") }
    var petType by remember { mutableStateOf("DOG") }
    var petName by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var hood by remember { mutableStateOf(defaultNeighborhood) }
    var bmp by remember { mutableStateOf<Bitmap?>(null) }
    var b64 by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        title = { Text("Mascota perdida o encontrada") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("No incluyas tu teléfono público: los vecinos te contactan en privado.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = postKind == "LOST", onClick = { postKind = "LOST" }, label = { Text("Perdida") })
                    FilterChip(selected = postKind == "FOUND", onClick = { postKind = "FOUND" }, label = { Text("Encontrada") })
                }
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CategoryLabels.petTypes.forEach { (key, label) ->
                        FilterChip(selected = petType == key, onClick = { petType = key }, label = { Text(label) })
                    }
                }
                OutlinedTextField(value = petName, onValueChange = { petName = it }, label = { Text("Nombre (opcional si fue encontrada)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = hood, onValueChange = { hood = it }, label = { Text("Barrio") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text("Zona aproximada") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Características, collar, color") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                PhotoPickerField(selectedBitmap = bmp, onImageSelected = { b, s -> bmp = b; b64 = s })
            }
        },
        confirmButton = {
            Button(onClick = { onSubmit(postKind, petType, petName, desc, location, hood, bmp, b64) }, enabled = !isSubmitting) {
                Text(if (isSubmitting) "Analizando..." else "Publicar")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}
