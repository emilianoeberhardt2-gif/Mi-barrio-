package com.example.viewmodel

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.PreferencesStore
import com.example.core.userFriendlyFirestoreMessage
import com.example.data.AdminLog
import com.example.data.ArgentinaCities
import com.example.data.BarrIaService
import com.example.data.ChatMessage
import com.example.data.CityConfig
import com.example.data.CommunityEvent
import com.example.data.ContactRequest
import com.example.data.ContentFlag
import com.example.data.LostItem
import com.example.data.LostPet
import com.example.data.MiBarrioRepository
import com.example.data.ModerationResult
import com.example.data.NeighborReport
import com.example.data.OfficialSources
import com.example.data.ServiceAlert
import com.example.data.SocialSubmission
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.VERIFIED_SNAPSHOT_DATE
import com.example.data.VerifiedDirectory
import com.example.data.WeatherRepository
import com.example.data.WeatherSnapshot
import com.example.data.isVerifiedAdmin
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.content
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

private const val TAG = "MiBarrioViewModel"

class MiBarrioViewModel(
    val currentUserId: String,
    val userEmail: String?,
    val isEmailVerified: Boolean,
    private val initialDisplayName: String,
    private val repository: MiBarrioRepository,
    private val weatherRepository: WeatherRepository,
    private val barrIaService: BarrIaService,
    private val preferencesStore: PreferencesStore
) : ViewModel() {

    val isAdmin: Boolean = isVerifiedAdmin(userEmail, isEmailVerified)

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastMessages: SharedFlow<String> = _events.asSharedFlow()

    private fun <T> kotlinx.coroutines.flow.Flow<T>.toUiState(initial: UiState<T> = UiState.Loading): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                emit(UiState.Error(userFriendlyFirestoreMessage(fsError ?: error)))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), initial)

    val userProfileState: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId).toUiState()

    val alertsState: StateFlow<UiState<List<ServiceAlert>>> =
        repository.observeAlerts(isAdmin, currentUserId).toUiState()

    val reportsState: StateFlow<UiState<List<NeighborReport>>> =
        repository.observeApprovedReports(isAdmin, currentUserId).toUiState()

    val myReportsState: StateFlow<UiState<List<NeighborReport>>> =
        repository.observeMyReports(currentUserId).toUiState()

    val eventsState: StateFlow<UiState<List<CommunityEvent>>> =
        repository.observeEvents(isAdmin, currentUserId).toUiState()

    val myEventsState: StateFlow<UiState<List<CommunityEvent>>> =
        repository.observeMyEvents(currentUserId).toUiState()

    val lostItemsState: StateFlow<UiState<List<LostItem>>> =
        repository.observeLostItems(isAdmin, currentUserId).toUiState()

    val lostPetsState: StateFlow<UiState<List<LostPet>>> =
        repository.observeLostPets(isAdmin, currentUserId).toUiState()

    val inboxState: StateFlow<UiState<List<ContactRequest>>> =
        repository.observeInbox(currentUserId).toUiState()

    val sentMessagesState: StateFlow<UiState<List<ContactRequest>>> =
        repository.observeSentMessages(currentUserId).toUiState()

    val flagsState: StateFlow<UiState<List<ContentFlag>>> =
        repository.observeFlags(isAdmin, currentUserId).toUiState()

    val socialState: StateFlow<UiState<List<SocialSubmission>>> =
        repository.observeSocialSubmissions(isAdmin, currentUserId).toUiState()

    val adminLogsState: StateFlow<UiState<List<AdminLog>>> =
        repository.observeAdminLogs(isAdmin, currentUserId).toUiState()

    // Weather
    private val _weatherState = MutableStateFlow<UiState<WeatherSnapshot>>(UiState.Loading)
    val weatherState: StateFlow<UiState<WeatherSnapshot>> = _weatherState.asStateFlow()

    private var lastWeatherCityId: String? = null

    // BarrIA Chat
    private val chatHistory = mutableListOf<Content>()
    private val _chatMessages = MutableStateFlow(
        listOf(
            ChatMessage(
                id = "welcome",
                fromUser = false,
                text = "¡Hola! Soy BarrIA, el asistente de Mi Barrio. Preguntame sobre alertas de servicios, reportes vecinales, clima actual, eventos aprobados o servicios cercanos verificados en tu ciudad. Si no tengo datos reales suficientes, te lo voy a decir."
            )
        )
    )
    val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages.asStateFlow()

    private val _chatBusy = MutableStateFlow(false)
    val chatBusy: StateFlow<Boolean> = _chatBusy.asStateFlow()

    private val _chatError = MutableStateFlow<String?>(null)
    val chatError: StateFlow<String?> = _chatError.asStateFlow()

    // Moderation busy flag
    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

    private val _lastModerationAlert = MutableStateFlow<ModerationResult?>(null)
    val lastModerationAlert: StateFlow<ModerationResult?> = _lastModerationAlert.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(initialDisplayName)
        }
        refreshWeather(ArgentinaCities.findById("cordoba_capital"), force = true)
    }

    fun currentCity(profile: UserProfile?): CityConfig =
        ArgentinaCities.findById(profile?.cityId ?: "cordoba_capital")

    fun ensureWeatherForCity(city: CityConfig) {
        if (lastWeatherCityId != city.id) {
            refreshWeather(city, force = true)
        }
    }

    fun refreshWeather(city: CityConfig, force: Boolean = false) {
        if (!force && lastWeatherCityId == city.id && _weatherState.value is UiState.Success) return
        lastWeatherCityId = city.id
        viewModelScope.launch {
            _weatherState.value = UiState.Loading
            weatherRepository.fetchWeather(city)
                .onSuccess { _weatherState.value = UiState.Success(it) }
                .onFailure { e ->
                    Log.e(TAG, "Weather fetch failed", e)
                    _weatherState.value = UiState.Error(
                        e.localizedMessage ?: "No se pudo consultar el clima en Open-Meteo."
                    )
                }
        }
    }

    fun dismissModerationAlert() {
        _lastModerationAlert.value = null
    }

    // ---------- PREFERENCES ----------

    fun savePreferences(
        profile: UserProfile?,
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
    ) {
        viewModelScope.launch {
            preferencesStore.setDarkMode(darkMode)
            repository.updateUserPreferences(
                displayName = displayName,
                city = city,
                neighborhood = neighborhood,
                radiusKm = radiusKm,
                alertElectricity = alertElectricity,
                alertWater = alertWater,
                alertGas = alertGas,
                alertInternet = alertInternet,
                alertPhone = alertPhone,
                alertRestored = alertRestored,
                darkMode = darkMode
            ).onSuccess {
                refreshWeather(city, force = true)
                _events.tryEmit("Preferencias actualizadas para ${city.name}.")
            }.onFailure {
                _events.tryEmit(userFriendlyFirestoreMessage(it))
            }
        }
    }

    fun setThemeQuick(profile: UserProfile?, darkMode: String) {
        val city = currentCity(profile)
        savePreferences(
            profile = profile,
            displayName = profile?.displayName ?: initialDisplayName,
            city = city,
            neighborhood = profile?.neighborhood ?: city.neighborhoods.first(),
            radiusKm = profile?.radiusKm ?: 5L,
            alertElectricity = profile?.alertElectricity ?: true,
            alertWater = profile?.alertWater ?: true,
            alertGas = profile?.alertGas ?: true,
            alertInternet = profile?.alertInternet ?: false,
            alertPhone = profile?.alertPhone ?: false,
            alertRestored = profile?.alertRestored ?: true,
            darkMode = darkMode
        )
    }

    // ---------- REPORTS WITH BARRIA MODERATION ----------

    fun submitNeighborReport(
        profile: UserProfile?,
        category: String,
        title: String,
        description: String,
        approxLocation: String,
        neighborhood: String,
        photoBitmap: Bitmap?,
        photoBase64: String?,
        forceHumanReview: Boolean = false,
        onComplete: () -> Unit
    ) {
        if (title.trim().length < 3 || description.trim().length < 5 || approxLocation.trim().length < 2) {
            _events.tryEmit("Completá título, ubicación aproximada y descripción.")
            return
        }
        val city = currentCity(profile)
        viewModelScope.launch {
            _isSubmitting.value = true
            try {
                val modResult = if (forceHumanReview) {
                    ModerationResult("MANUAL_ESCALATION", "Enviado a revisión humana por solicitud del usuario.", "MEDIUM", "Revisar manualmente", "NEEDS_REVIEW")
                } else {
                    barrIaService.moderateContent(
                        contentType = "Reporte vecinal ($category)",
                        title = title,
                        description = description,
                        location = "$approxLocation, $neighborhood, ${city.name}",
                        photo = photoBitmap
                    ).getOrElse { err ->
                        Log.e(TAG, "BarrIA moderation unavailable", err)
                        _events.tryEmit("BarrIA no pudo analizar el reporte (${err.localizedMessage ?: "error de IA"}). Se guardó para revisión humana.")
                        ModerationResult("AI_UNAVAILABLE", "Enviado a revisión humana porque BarrIA no estuvo disponible.", "MEDIUM", "Revisión humana", "NEEDS_REVIEW")
                    }
                }

                if (modResult.decision == "BLOCKED" && !forceHumanReview) {
                    _lastModerationAlert.value = modResult
                    return@launch
                }

                val fsStatus = if (modResult.decision == "APPROVABLE") "APPROVED" else "PENDING_REVIEW"
                repository.createReport(
                    authorName = profile?.displayName ?: initialDisplayName,
                    city = city,
                    neighborhood = neighborhood,
                    category = category,
                    title = title,
                    description = description,
                    approxLocation = approxLocation,
                    photoBase64 = photoBase64,
                    moderation = modResult,
                    moderationStatus = fsStatus
                ).onSuccess {
                    val msg = if (fsStatus == "APPROVED") {
                        "Reporte publicado tras verificación de BarrIA."
                    } else {
                        "Reporte enviado a revisión humana antes de publicarse."
                    }
                    _events.tryEmit(msg)
                    onComplete()
                }.onFailure {
                    _events.tryEmit(userFriendlyFirestoreMessage(it))
                }
            } finally {
                _isSubmitting.value = false
            }
        }
    }

    fun voteReport(report: NeighborReport, confirm: Boolean) {
        viewModelScope.launch {
            repository.voteReport(report, confirm)
                .onFailure { _events.tryEmit(userFriendlyFirestoreMessage(it)) }
        }
    }

    // ---------- ALERTS ----------

    fun submitAlert(
        profile: UserProfile?,
        serviceType: String,
        title: String,
        zone: String,
        description: String,
        estimatedDuration: String,
        isOfficial: Boolean,
        sourceName: String,
        onComplete: () -> Unit
    ) {
        if (title.trim().length < 3 || zone.trim().length < 2 || description.trim().length < 5) {
            _events.tryEmit("Completá título, zona afectada y descripción.")
            return
        }
        val city = currentCity(profile)
        val finalSourceType = when {
            serviceType == "RESTORED" -> "RESOLVED"
            isOfficial && isAdmin -> "OFFICIAL"
            else -> "NEIGHBOR_REPORT"
        }
        val finalSourceName = if (sourceName.isBlank()) {
            if (finalSourceType == "OFFICIAL") "Fuente oficial verificada" else "Reporte vecinal"
        } else sourceName

        viewModelScope.launch {
            _isSubmitting.value = true
            try {
                repository.createAlert(
                    city = city,
                    serviceType = serviceType,
                    title = title,
                    zone = zone,
                    description = description,
                    estimatedDuration = estimatedDuration,
                    sourceType = finalSourceType,
                    sourceName = finalSourceName,
                    moderationStatus = "APPROVED"
                ).onSuccess { id ->
                    if (isAdmin) {
                        repository.logAdminAction(userEmail.orEmpty(), "CREATE_ALERT", "alerts", id, "$finalSourceType: $title")
                    }
                    _events.tryEmit("Alerta registrada en ${city.name}.")
                    onComplete()
                }.onFailure {
                    _events.tryEmit(userFriendlyFirestoreMessage(it))
                }
            } finally {
                _isSubmitting.value = false
            }
        }
    }

    fun toggleAlertResolved(alert: ServiceAlert) {
        viewModelScope.launch {
            repository.resolveAlert(alert.id, !alert.resolved)
                .onSuccess {
                    if (isAdmin) {
                        repository.logAdminAction(
                            userEmail.orEmpty(),
                            if (!alert.resolved) "RESOLVE_ALERT" else "REOPEN_ALERT",
                            "alerts",
                            alert.id,
                            alert.title
                        )
                    }
                    _events.tryEmit(if (!alert.resolved) "Alerta marcada como restablecida." else "Alerta reabierta.")
                }
                .onFailure { _events.tryEmit(userFriendlyFirestoreMessage(it)) }
        }
    }

    // ---------- EVENTS ----------

    fun submitEvent(
        profile: UserProfile?,
        category: String,
        title: String,
        description: String,
        dateLabel: String,
        timeLabel: String,
        locationName: String,
        organizer: String,
        sourceName: String,
        sourceUrl: String,
        onComplete: () -> Unit
    ) {
        if (title.trim().length < 3 || description.trim().length < 5 || locationName.trim().length < 2) {
            _events.tryEmit("Completá título, ubicación y descripción del evento.")
            return
        }
        val city = currentCity(profile)
        viewModelScope.launch {
            _isSubmitting.value = true
            try {
                val mod = barrIaService.moderateContent(
                    contentType = "Evento comunitario ($category)",
                    title = title,
                    description = description,
                    location = "$locationName, ${city.name}"
                ).getOrElse {
                    ModerationResult("AI_UNAVAILABLE", "Enviado a moderación humana.", "LOW", "Revisar manualmente", "NEEDS_REVIEW")
                }
                if (mod.decision == "BLOCKED") {
                    _lastModerationAlert.value = mod
                    return@launch
                }
                repository.createEvent(
                    authorName = profile?.displayName ?: initialDisplayName,
                    city = city,
                    title = title,
                    description = description,
                    category = category,
                    dateLabel = dateLabel.ifBlank { "Por confirmar" },
                    timeLabel = timeLabel.ifBlank { "Horario a confirmar" },
                    locationName = locationName,
                    organizer = organizer.ifBlank { profile?.displayName ?: "Comunidad" },
                    sourceName = sourceName.ifBlank { if (isAdmin) "Oficial" else "Sugerencia vecinal" },
                    sourceUrl = sourceUrl,
                    isAdmin = isAdmin,
                    moderation = mod
                ).onSuccess {
                    _events.tryEmit(
                        if (isAdmin && mod.decision == "APPROVABLE") "Evento publicado."
                        else "Evento enviado a moderación antes de publicarse."
                    )
                    onComplete()
                }.onFailure {
                    _events.tryEmit(userFriendlyFirestoreMessage(it))
                }
            } finally {
                _isSubmitting.value = false
            }
        }
    }

    // ---------- LOST ITEMS & PETS ----------

    fun submitLostItem(
        profile: UserProfile?,
        postKind: String,
        category: String,
        title: String,
        description: String,
        approxLocation: String,
        neighborhood: String,
        photoBitmap: Bitmap?,
        photoBase64: String?,
        onComplete: () -> Unit
    ) {
        if (title.trim().length < 3 || description.trim().length < 5) {
            _events.tryEmit("Completá título y descripción del objeto.")
            return
        }
        val city = currentCity(profile)
        viewModelScope.launch {
            _isSubmitting.value = true
            try {
                val mod = barrIaService.moderateContent(
                    contentType = "Objeto $postKind ($category)",
                    title = title,
                    description = description,
                    location = "$approxLocation, $neighborhood, ${city.name}",
                    photo = photoBitmap
                ).getOrElse {
                    ModerationResult("AI_UNAVAILABLE", "Enviado a revisión humana.", "MEDIUM", "Revisar manualmente", "NEEDS_REVIEW")
                }
                if (mod.decision == "BLOCKED") {
                    _lastModerationAlert.value = mod
                    return@launch
                }
                val fsStatus = if (mod.decision == "APPROVABLE") "APPROVED" else "PENDING_REVIEW"
                repository.createLostItem(
                    authorName = profile?.displayName ?: initialDisplayName,
                    city = city,
                    neighborhood = neighborhood,
                    postKind = postKind,
                    category = category,
                    title = title,
                    description = description,
                    approxLocation = approxLocation,
                    photoBase64 = photoBase64,
                    moderation = mod,
                    moderationStatus = fsStatus
                ).onSuccess {
                    _events.tryEmit(
                        if (fsStatus == "APPROVED") "Publicación creada con contacto privado."
                        else "Enviada a revisión humana para proteger datos personales."
                    )
                    onComplete()
                }.onFailure {
                    _events.tryEmit(userFriendlyFirestoreMessage(it))
                }
            } finally {
                _isSubmitting.value = false
            }
        }
    }

    fun submitLostPet(
        profile: UserProfile?,
        postKind: String,
        petType: String,
        petName: String,
        description: String,
        approxLocation: String,
        neighborhood: String,
        photoBitmap: Bitmap?,
        photoBase64: String?,
        onComplete: () -> Unit
    ) {
        if (description.trim().length < 5 || approxLocation.trim().length < 2) {
            _events.tryEmit("Completá zona aproximada y descripción de la mascota.")
            return
        }
        val city = currentCity(profile)
        viewModelScope.launch {
            _isSubmitting.value = true
            try {
                val mod = barrIaService.moderateContent(
                    contentType = "Mascota $postKind ($petType)",
                    title = petName.ifBlank { "Mascota $postKind" },
                    description = description,
                    location = "$approxLocation, $neighborhood, ${city.name}",
                    photo = photoBitmap
                ).getOrElse {
                    ModerationResult("AI_UNAVAILABLE", "Enviado a revisión humana.", "LOW", "Revisar manualmente", "NEEDS_REVIEW")
                }
                if (mod.decision == "BLOCKED") {
                    _lastModerationAlert.value = mod
                    return@launch
                }
                val fsStatus = if (mod.decision == "APPROVABLE") "APPROVED" else "PENDING_REVIEW"
                repository.createLostPet(
                    authorName = profile?.displayName ?: initialDisplayName,
                    city = city,
                    neighborhood = neighborhood,
                    postKind = postKind,
                    petType = petType,
                    petName = petName.ifBlank { "Sin nombre" },
                    description = description,
                    approxLocation = approxLocation,
                    photoBase64 = photoBase64,
                    moderation = mod,
                    moderationStatus = fsStatus
                ).onSuccess {
                    _events.tryEmit(
                        if (fsStatus == "APPROVED") "Aviso de mascota publicado."
                        else "Enviado a revisión humana."
                    )
                    onComplete()
                }.onFailure {
                    _events.tryEmit(userFriendlyFirestoreMessage(it))
                }
            } finally {
                _isSubmitting.value = false
            }
        }
    }

    fun markLostItemResolved(item: LostItem) {
        viewModelScope.launch {
            repository.updateLostItemStatus(item.id, "RESOLVED")
                .onSuccess { _events.tryEmit("Objeto marcado como resuelto.") }
                .onFailure { _events.tryEmit(userFriendlyFirestoreMessage(it)) }
        }
    }

    fun markLostPetResolved(pet: LostPet) {
        viewModelScope.launch {
            repository.updateLostPetStatus(pet.id, "RESOLVED")
                .onSuccess { _events.tryEmit("Publicación de mascota marcada como resuelta.") }
                .onFailure { _events.tryEmit(userFriendlyFirestoreMessage(it)) }
        }
    }

    // ---------- PRIVATE CONTACT & FLAGS ----------

    fun sendPrivateMessage(
        profile: UserProfile?,
        recipientId: String,
        targetType: String,
        targetId: String,
        targetTitle: String,
        message: String,
        onComplete: () -> Unit
    ) {
        if (message.trim().length < 3) {
            _events.tryEmit("Escribí un mensaje breve antes de enviar.")
            return
        }
        viewModelScope.launch {
            _isSubmitting.value = true
            try {
                repository.sendContactRequest(
                    senderName = profile?.displayName ?: initialDisplayName,
                    recipientId = recipientId,
                    targetType = targetType,
                    targetId = targetId,
                    targetTitle = targetTitle,
                    message = message
                ).onSuccess {
                    _events.tryEmit("Mensaje privado enviado.")
                    onComplete()
                }.onFailure {
                    _events.tryEmit(userFriendlyFirestoreMessage(it))
                }
            } finally {
                _isSubmitting.value = false
            }
        }
    }

    fun flagContent(collection: String, id: String, reason: String, onComplete: () -> Unit) {
        if (reason.trim().length < 3) {
            _events.tryEmit("Indicá el motivo de la denuncia.")
            return
        }
        viewModelScope.launch {
            repository.flagContent(collection, id, reason)
                .onSuccess {
                    _events.tryEmit("Denuncia enviada al equipo de moderación.")
                    onComplete()
                }
                .onFailure { _events.tryEmit(userFriendlyFirestoreMessage(it)) }
        }
    }

    // ---------- ADMIN ACTIONS ----------

    fun adminModerateReport(report: NeighborReport, approve: Boolean) {
        viewModelScope.launch {
            val newMod = if (approve) "APPROVED" else "REJECTED"
            val newStatus = if (approve) "VERIFIED" else report.status
            repository.adminUpdateReport(report.id, newMod, newStatus)
                .onSuccess {
                    repository.logAdminAction(userEmail.orEmpty(), if (approve) "APPROVE_REPORT" else "REJECT_REPORT", "reports", report.id, report.title)
                    _events.tryEmit(if (approve) "Reporte aprobado." else "Reporte rechazado.")
                }
                .onFailure { _events.tryEmit(userFriendlyFirestoreMessage(it)) }
        }
    }

    fun adminModerateEvent(event: CommunityEvent, approve: Boolean, official: Boolean = false) {
        viewModelScope.launch {
            val newMod = if (approve) "APPROVED" else "REJECTED"
            val newVer = if (approve) (if (official) "OFFICIAL" else "COMMUNITY") else "PENDING"
            repository.adminUpdateEvent(event.id, newMod, newVer)
                .onSuccess {
                    repository.logAdminAction(userEmail.orEmpty(), if (approve) "APPROVE_EVENT" else "REJECT_EVENT", "events", event.id, event.title)
                    _events.tryEmit(if (approve) "Evento aprobado." else "Evento rechazado.")
                }
                .onFailure { _events.tryEmit(userFriendlyFirestoreMessage(it)) }
        }
    }

    fun adminModerateLostItem(item: LostItem, approve: Boolean) {
        viewModelScope.launch {
            repository.updateLostItemStatus(item.id, item.status, if (approve) "APPROVED" else "REJECTED")
                .onSuccess {
                    repository.logAdminAction(userEmail.orEmpty(), if (approve) "APPROVE_ITEM" else "REJECT_ITEM", "lost_items", item.id, item.title)
                    _events.tryEmit(if (approve) "Objeto aprobado." else "Objeto rechazado.")
                }
                .onFailure { _events.tryEmit(userFriendlyFirestoreMessage(it)) }
        }
    }

    fun adminModerateLostPet(pet: LostPet, approve: Boolean) {
        viewModelScope.launch {
            repository.updateLostPetStatus(pet.id, pet.status, if (approve) "APPROVED" else "REJECTED")
                .onSuccess {
                    repository.logAdminAction(userEmail.orEmpty(), if (approve) "APPROVE_PET" else "REJECT_PET", "lost_pets", pet.id, pet.petName)
                    _events.tryEmit(if (approve) "Aviso aprobado." else "Aviso rechazado.")
                }
                .onFailure { _events.tryEmit(userFriendlyFirestoreMessage(it)) }
        }
    }

    fun adminDeleteContent(collection: String, id: String, label: String) {
        viewModelScope.launch {
            repository.deleteDocument(collection, id)
                .onSuccess {
                    repository.logAdminAction(userEmail.orEmpty(), "DELETE", collection, id, label)
                    _events.tryEmit("Publicación eliminada.")
                }
                .onFailure { _events.tryEmit(userFriendlyFirestoreMessage(it)) }
        }
    }

    fun adminResolveFlag(flag: ContentFlag) {
        viewModelScope.launch {
            repository.resolveFlag(flag.id)
                .onSuccess {
                    repository.logAdminAction(userEmail.orEmpty(), "RESOLVE_FLAG", "content_flags", flag.id, flag.targetId)
                    _events.tryEmit("Denuncia marcada como revisada.")
                }
                .onFailure { _events.tryEmit(userFriendlyFirestoreMessage(it)) }
        }
    }

    fun submitManualSocialPost(
        profile: UserProfile?,
        platform: String,
        accountName: String,
        postUrl: String,
        excerpt: String,
        onComplete: () -> Unit
    ) {
        if (!isAdmin) return
        if (accountName.trim().length < 2 || postUrl.trim().length < 8 || excerpt.trim().length < 5) {
            _events.tryEmit("Completá cuenta, enlace oficial y extracto.")
            return
        }
        val city = currentCity(profile)
        viewModelScope.launch {
            _isSubmitting.value = true
            try {
                val ai = barrIaService.classifySocialPost(platform, accountName, excerpt).getOrElse {
                    com.example.data.SocialClassification("COMUNIDAD", "Publicación pendiente de revisión manual.")
                }
                repository.createSocialSubmission(
                    cityId = city.id,
                    platform = platform,
                    accountName = accountName,
                    postUrl = postUrl,
                    excerpt = excerpt,
                    aiCategory = ai.category,
                    aiSummary = ai.summary
                ).onSuccess { id ->
                    repository.logAdminAction(userEmail.orEmpty(), "ADD_SOCIAL_LINK", "social_submissions", id, "$platform: $accountName")
                    _events.tryEmit("Enlace analizado por BarrIA y agregado para revisión.")
                    onComplete()
                }.onFailure {
                    _events.tryEmit(userFriendlyFirestoreMessage(it))
                }
            } finally {
                _isSubmitting.value = false
            }
        }
    }

    fun adminUpdateSocialStatus(sub: SocialSubmission, approve: Boolean) {
        viewModelScope.launch {
            val status = if (approve) "APPROVED" else "REJECTED"
            repository.updateSocialSubmissionStatus(sub.id, status)
                .onSuccess {
                    repository.logAdminAction(userEmail.orEmpty(), "SOCIAL_$status", "social_submissions", sub.id, sub.accountName)
                    _events.tryEmit(if (approve) "Publicación oficial aprobada." else "Publicación rechazada.")
                }
                .onFailure { _events.tryEmit(userFriendlyFirestoreMessage(it)) }
        }
    }

    // ---------- BARRIA STREAMING CHAT ----------

    fun sendChatMessage(userText: String, profile: UserProfile?) {
        val trimmed = userText.trim()
        if (trimmed.isEmpty() || _chatBusy.value) return

        val city = currentCity(profile)
        val weather = (_weatherState.value as? UiState.Success)?.data
        val alerts = (alertsState.value as? UiState.Success)?.data.orEmpty().filter { it.cityId == city.id }
        val reports = (reportsState.value as? UiState.Success)?.data.orEmpty()
            .filter { it.cityId == city.id && it.moderationStatus == "APPROVED" }
        val events = (eventsState.value as? UiState.Success)?.data.orEmpty()
            .filter { it.cityId == city.id && it.moderationStatus == "APPROVED" }
        val directory = VerifiedDirectory.forCity(city.id)

        val liveContext = buildString {
            appendLine("Ciudad: ${city.name} (${city.province}) | Barrio del usuario: ${profile?.neighborhood ?: city.neighborhoods.first()}")
            if (weather != null) {
                appendLine("Clima real (Open-Meteo, act. ${weather.updatedAtLabel}): ${weather.tempC}°C, ${weather.conditionText}, viento ${weather.windKmh} km/h, humedad ${weather.humidityPct}%, alerta: ${weather.alertBanner ?: "ninguna"}.")
            } else {
                appendLine("Clima: no disponible actualmente.")
            }
            appendLine("Alertas de servicios registradas (${alerts.size}):")
            if (alerts.isEmpty()) appendLine("- Ninguna alerta registrada en la base de datos para esta ciudad.")
            else alerts.take(8).forEach {
                appendLine("- [${it.sourceType}] ${it.serviceType} en ${it.zone}: ${it.title} (${if (it.resolved) "RESUELTO" else "ACTIVA"}). Fuente: ${it.sourceName}.")
            }
            appendLine("Reportes vecinales aprobados (${reports.size}):")
            if (reports.isEmpty()) appendLine("- Ningún reporte aprobado actualmente.")
            else reports.take(8).forEach {
                appendLine("- ${it.category} en ${it.neighborhood} (${it.approxLocation}): ${it.title} — ${it.confirmationsCount} confirmaciones.")
            }
            appendLine("Eventos aprobados (${events.size}):")
            if (events.isEmpty()) appendLine("- Ningún evento aprobado cargado aún.")
            else events.take(6).forEach {
                appendLine("- ${it.title} (${it.dateLabel} ${it.timeLabel}) en ${it.locationName}. Organiza: ${it.organizer}.")
            }
            appendLine("Directorio verificado:")
            VerifiedDirectory.emergencyNumbers.forEach { (n, p, d) -> appendLine("- $n: $p ($d)") }
            directory.take(10).forEach { appendLine("- ${it.name} (${it.category}): ${it.address}, ${it.hours}${it.phone?.let { ph -> ", Tel: $ph" } ?: ""}") }

            val bulletins = OfficialSources.bulletinsForCity(city)
            appendLine("Boletines oficiales verificados al $VERIFIED_SNAPSHOT_DATE:")
            if (bulletins.isEmpty()) appendLine("- Sin boletines específicos precargados para esta provincia; consultar portales oficiales.")
            else bulletins.forEach { b ->
                appendLine("- [${b.statusLabel}] ${b.serviceLabel}: ${b.title}. Horario/fecha: ${b.schedule}. Zona: ${b.zone}. Detalle: ${b.description}. Fuente: ${b.sourceName} (${b.sourceUrl}).")
            }

            appendLine("Canales oficiales de servicios públicos (luz, agua, gas, clima) para ${city.province} y Nacional:")
            OfficialSources.utilitiesForCity(city, showAllCountry = false).forEach { u ->
                appendLine("- ${u.name} (${OfficialSources.serviceCategoryLabel(u.serviceCategory)}): ${u.websiteUrl}${u.phone24h?.let { ", Tel 24h: $it" } ?: ""}${u.whatsappDisplay?.let { ", WA: $it" } ?: ""}${u.smsNote?.let { ", $it" } ?: ""}")
            }

            appendLine("Portal municipal oficial:")
            OfficialSources.municipalitiesForCity(city, showAllCountry = false).forEach { m ->
                appendLine("- ${m.name} (${m.province}): ${m.websiteUrl}")
            }

            appendLine("Nota de transparencia: No se accede ni extrae contenido de Instagram o Facebook sin tokens OAuth autorizados de Meta Graph API.")
        }

        val userMsgId = UUID.randomUUID().toString()
        val botMsgId = UUID.randomUUID().toString()
        _chatError.value = null
        _chatBusy.value = true
        _chatMessages.value = _chatMessages.value +
            ChatMessage(userMsgId, fromUser = true, text = trimmed) +
            ChatMessage(botMsgId, fromUser = false, text = "", isStreaming = true)

        viewModelScope.launch {
            try {
                val res = barrIaService.streamChatReply(
                    history = chatHistory.toList(),
                    userMessage = trimmed,
                    liveContext = liveContext,
                    onChunk = { accumulated ->
                        _chatMessages.value = _chatMessages.value.map { msg ->
                            if (msg.id == botMsgId) msg.copy(text = accumulated, isStreaming = true) else msg
                        }
                    }
                )
                res.onSuccess { finalReply ->
                    chatHistory.add(content("user") { text(trimmed) })
                    chatHistory.add(content("model") { text(finalReply) })
                    _chatMessages.value = _chatMessages.value.map { msg ->
                        if (msg.id == botMsgId) msg.copy(text = finalReply, isStreaming = false) else msg
                    }
                }.onFailure { err ->
                    _chatMessages.value = _chatMessages.value.filterNot { it.id == botMsgId }
                    _chatError.value = err.localizedMessage ?: "No se pudo consultar a BarrIA."
                }
            } finally {
                _chatBusy.value = false
            }
        }
    }
}
