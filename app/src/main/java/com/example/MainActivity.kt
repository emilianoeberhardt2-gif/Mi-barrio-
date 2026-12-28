package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.PreferencesStore
import com.example.core.configureAppCheck
import com.example.core.signOutUser
import com.example.data.BarrIaService
import com.example.data.MiBarrioRepository
import com.example.data.UiState
import com.example.data.WeatherRepository
import com.example.ui.AdminPanelScreen
import com.example.ui.AuthScreen
import com.example.ui.BarrIaScreen
import com.example.ui.CommunityScreen
import com.example.ui.HomeScreen
import com.example.ui.MapScreen
import com.example.ui.ProfileScreen
import com.example.ui.dialogs.AddSocialLinkDialog
import com.example.ui.dialogs.CityPickerDialog
import com.example.ui.dialogs.CreateAlertDialog
import com.example.ui.dialogs.CreateEventDialog
import com.example.ui.dialogs.CreateLostItemDialog
import com.example.ui.dialogs.CreateLostPetDialog
import com.example.ui.dialogs.CreateReportDialog
import com.example.ui.dialogs.FlagContentDialog
import com.example.ui.dialogs.ModerationBlockedDialog
import com.example.ui.dialogs.PrivateContactDialog
import com.example.ui.dialogs.WeatherDetailDialog
import com.example.ui.theme.MiBarrioTheme
import com.example.viewmodel.MiBarrioViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Configure App Check with launch intent BEFORE Compose UI, ViewModels, or Firebase ops
        configureAppCheck(this, intent)
        enableEdgeToEdge()

        val preferencesStore = PreferencesStore(applicationContext)

        setContent {
            val storedTheme by preferencesStore.darkMode.collectAsStateWithLifecycle(initialValue = "SYSTEM")
            MiBarrioTheme(darkModeSetting = storedTheme) {
                MiBarrioAppRoot(
                    preferencesStore = preferencesStore,
                    darkModeSetting = storedTheme
                )
            }
        }
    }
}

@Composable
private fun MiBarrioAppRoot(
    preferencesStore: PreferencesStore,
    darkModeSetting: String
) {
    var currentUser by remember { mutableStateOf<FirebaseUser?>(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            AuthenticatedMiBarrioShell(
                user = user,
                preferencesStore = preferencesStore,
                darkModeSetting = darkModeSetting,
                onSignedOut = { currentUser = null }
            )
        }
    }
}

private data class ContactTarget(val recipientId: String, val type: String, val id: String, val title: String)
private data class FlagTarget(val collection: String, val id: String)

@Composable
private fun AuthenticatedMiBarrioShell(
    user: FirebaseUser,
    preferencesStore: PreferencesStore,
    darkModeSetting: String,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val vm: MiBarrioViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                MiBarrioViewModel(
                    currentUserId = user.uid,
                    userEmail = user.email,
                    isEmailVerified = user.isEmailVerified,
                    initialDisplayName = user.displayName ?: user.email?.substringBefore("@") ?: "Vecino",
                    repository = MiBarrioRepository(context.applicationContext),
                    weatherRepository = WeatherRepository(),
                    barrIaService = BarrIaService(),
                    preferencesStore = preferencesStore
                )
            }
        }
    )

    val profileState by vm.userProfileState.collectAsStateWithLifecycle()
    val alertsState by vm.alertsState.collectAsStateWithLifecycle()
    val reportsState by vm.reportsState.collectAsStateWithLifecycle()
    val eventsState by vm.eventsState.collectAsStateWithLifecycle()
    val lostItemsState by vm.lostItemsState.collectAsStateWithLifecycle()
    val lostPetsState by vm.lostPetsState.collectAsStateWithLifecycle()
    val inboxState by vm.inboxState.collectAsStateWithLifecycle()
    val sentState by vm.sentMessagesState.collectAsStateWithLifecycle()
    val flagsState by vm.flagsState.collectAsStateWithLifecycle()
    val socialState by vm.socialState.collectAsStateWithLifecycle()
    val adminLogsState by vm.adminLogsState.collectAsStateWithLifecycle()
    val weatherState by vm.weatherState.collectAsStateWithLifecycle()
    val chatMessages by vm.chatMessages.collectAsStateWithLifecycle()
    val chatBusy by vm.chatBusy.collectAsStateWithLifecycle()
    val chatError by vm.chatError.collectAsStateWithLifecycle()
    val isSubmitting by vm.isSubmitting.collectAsStateWithLifecycle()
    val moderationAlert by vm.lastModerationAlert.collectAsStateWithLifecycle()

    val profile = (profileState as? UiState.Success)?.data
    val city = vm.currentCity(profile)
    val neighborhood = profile?.neighborhood ?: city.neighborhoods.first()

    LaunchedEffect(city.id) {
        vm.ensureWeatherForCity(city)
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        vm.toastMessages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val alerts = (alertsState as? UiState.Success)?.data.orEmpty()
    val reports = (reportsState as? UiState.Success)?.data.orEmpty()
    val events = (eventsState as? UiState.Success)?.data.orEmpty()
    val lostItems = (lostItemsState as? UiState.Success)?.data.orEmpty()
    val lostPets = (lostPetsState as? UiState.Success)?.data.orEmpty()
    val inbox = (inboxState as? UiState.Success)?.data.orEmpty()
    val sent = (sentState as? UiState.Success)?.data.orEmpty()
    val flags = (flagsState as? UiState.Success)?.data.orEmpty()
    val social = (socialState as? UiState.Success)?.data.orEmpty()
    val logs = (adminLogsState as? UiState.Success)?.data.orEmpty()

    var currentTab by remember { mutableStateOf("home") }
    var communityTab by remember { mutableIntStateOf(0) }
    var showAdminPanel by remember { mutableStateOf(false) }

    // Dialog states
    var showCityPicker by remember { mutableStateOf(false) }
    var showWeatherDetail by remember { mutableStateOf(false) }
    var showCreateReport by remember { mutableStateOf(false) }
    var showCreateAlert by remember { mutableStateOf(false) }
    var showCreateEvent by remember { mutableStateOf(false) }
    var showCreateLostItem by remember { mutableStateOf(false) }
    var showCreateLostPet by remember { mutableStateOf(false) }
    var showAddSocial by remember { mutableStateOf(false) }
    var contactTarget by remember { mutableStateOf<ContactTarget?>(null) }
    var flagTarget by remember { mutableStateOf<FlagTarget?>(null) }

    if (showAdminPanel && vm.isAdmin) {
        AdminPanelScreen(
            reports = reports,
            events = events,
            lostItems = lostItems,
            lostPets = lostPets,
            alerts = alerts,
            flags = flags,
            socialSubmissions = social,
            adminLogs = logs,
            onBack = { showAdminPanel = false },
            onModerateReport = { r, ok -> vm.adminModerateReport(r, ok) },
            onModerateEvent = { e, ok, off -> vm.adminModerateEvent(e, ok, off) },
            onModerateItem = { i, ok -> vm.adminModerateLostItem(i, ok) },
            onModeratePet = { p, ok -> vm.adminModerateLostPet(p, ok) },
            onDelete = { c, id, lbl -> vm.adminDeleteContent(c, id, lbl) },
            onResolveFlag = { f -> vm.adminResolveFlag(f) },
            onOpenCreateAlert = { showCreateAlert = true },
            onOpenAddSocial = { showAddSocial = true },
            onUpdateSocialStatus = { s, ok -> vm.adminUpdateSocialStatus(s, ok) }
        )
    } else {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState, modifier = Modifier.padding(bottom = 84.dp)) },
            bottomBar = {
                NavigationBar {
                    NavigationBarItem(
                        selected = currentTab == "home",
                        onClick = { currentTab = "home" },
                        icon = { Icon(if (currentTab == "home") Icons.Rounded.Home else Icons.Outlined.Home, contentDescription = null) },
                        label = { Text(stringResource(R.string.nav_home)) }
                    )
                    NavigationBarItem(
                        selected = currentTab == "map",
                        onClick = { currentTab = "map" },
                        icon = { Icon(if (currentTab == "map") Icons.Rounded.Map else Icons.Outlined.Map, contentDescription = null) },
                        label = { Text(stringResource(R.string.nav_map)) }
                    )
                    NavigationBarItem(
                        selected = currentTab == "barria",
                        onClick = { currentTab = "barria" },
                        icon = { Icon(if (currentTab == "barria") Icons.Rounded.AutoAwesome else Icons.Outlined.AutoAwesome, contentDescription = null) },
                        label = { Text(stringResource(R.string.nav_barria)) }
                    )
                    NavigationBarItem(
                        selected = currentTab == "community",
                        onClick = { currentTab = "community" },
                        icon = { Icon(if (currentTab == "community") Icons.Rounded.Groups else Icons.Outlined.Groups, contentDescription = null) },
                        label = { Text(stringResource(R.string.nav_community)) }
                    )
                    NavigationBarItem(
                        selected = currentTab == "profile",
                        onClick = { currentTab = "profile" },
                        icon = { Icon(if (currentTab == "profile") Icons.Rounded.Person else Icons.Outlined.Person, contentDescription = null) },
                        label = { Text(stringResource(R.string.nav_profile)) }
                    )
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = innerPadding.calculateTopPadding())
            ) {
                when (currentTab) {
                    "home" -> HomeScreen(
                        profile = profile,
                        city = city,
                        weatherState = weatherState,
                        alerts = alerts,
                        reports = reports,
                        events = events,
                        onRefreshWeather = { vm.refreshWeather(city, force = true) },
                        onOpenCityPicker = { showCityPicker = true },
                        onOpenWeatherDetail = { showWeatherDetail = true },
                        onOpenReportDialog = { showCreateReport = true },
                        onNavigateToTab = { currentTab = it },
                        onOpenCommunitySection = { sec ->
                            communityTab = sec
                            currentTab = "community"
                        }
                    )
                    "map" -> MapScreen(
                        city = city,
                        alerts = alerts,
                        reports = reports,
                        onOpenReportDialog = { showCreateReport = true }
                    )
                    "barria" -> BarrIaScreen(
                        city = city,
                        neighborhood = neighborhood,
                        messages = chatMessages,
                        busy = chatBusy,
                        errorText = chatError,
                        onSendMessage = { vm.sendChatMessage(it, profile) }
                    )
                    "community" -> CommunityScreen(
                        selectedTab = communityTab,
                        onSelectTab = { communityTab = it },
                        currentUserId = user.uid,
                        isAdmin = vm.isAdmin,
                        city = city,
                        reports = reports,
                        alerts = alerts,
                        events = events,
                        lostItems = lostItems,
                        lostPets = lostPets,
                        socialPosts = social,
                        onOpenCreateReport = { showCreateReport = true },
                        onOpenCreateAlert = { showCreateAlert = true },
                        onOpenCreateEvent = { showCreateEvent = true },
                        onOpenCreateLostItem = { showCreateLostItem = true },
                        onOpenCreateLostPet = { showCreateLostPet = true },
                        onVoteReport = { r, conf -> vm.voteReport(r, conf) },
                        onToggleAlertResolved = { vm.toggleAlertResolved(it) },
                        onResolveLostItem = { vm.markLostItemResolved(it) },
                        onResolveLostPet = { vm.markLostPetResolved(it) },
                        onOpenContact = { rid, t, id, title -> contactTarget = ContactTarget(rid, t, id, title) },
                        onOpenFlag = { c, id -> flagTarget = FlagTarget(c, id) }
                    )
                    "profile" -> ProfileScreen(
                        profile = profile,
                        city = city,
                        userEmail = user.email,
                        isAdmin = vm.isAdmin,
                        inbox = inbox,
                        sentMessages = sent,
                        darkModeSetting = darkModeSetting,
                        onOpenCityPicker = { showCityPicker = true },
                        onSavePreferences = { name, c, h, rad, e, w, g, inet, ph, res, dm ->
                            vm.savePreferences(profile, name, c, h, rad, e, w, g, inet, ph, res, dm)
                        },
                        onThemeChanged = { vm.setThemeQuick(profile, it) },
                        onOpenAdminPanel = { showAdminPanel = true },
                        onSignOut = {
                            signOutUser(credentialManager, scope, onSignOutComplete = onSignedOut)
                        }
                    )
                }
            }
        }
    }

    // Active Modals
    if (showCityPicker) {
        CityPickerDialog(
            currentCity = city,
            currentNeighborhood = neighborhood,
            onDismiss = { showCityPicker = false },
            onSelected = { newCity, newHood ->
                showCityPicker = false
                vm.savePreferences(
                    profile = profile,
                    displayName = profile?.displayName ?: user.displayName ?: "Vecino",
                    city = newCity,
                    neighborhood = newHood,
                    radiusKm = profile?.radiusKm ?: 5L,
                    alertElectricity = profile?.alertElectricity ?: true,
                    alertWater = profile?.alertWater ?: true,
                    alertGas = profile?.alertGas ?: true,
                    alertInternet = profile?.alertInternet ?: false,
                    alertPhone = profile?.alertPhone ?: false,
                    alertRestored = profile?.alertRestored ?: true,
                    darkMode = darkModeSetting
                )
            }
        )
    }

    val currentWeather = (weatherState as? UiState.Success)?.data
    if (showWeatherDetail && currentWeather != null) {
        WeatherDetailDialog(city = city, weather = currentWeather, onDismiss = { showWeatherDetail = false })
    }

    if (showCreateReport) {
        CreateReportDialog(
            city = city,
            defaultNeighborhood = neighborhood,
            isSubmitting = isSubmitting,
            onDismiss = { showCreateReport = false },
            onSubmit = { cat, title, desc, loc, hood, bmp, b64 ->
                vm.submitNeighborReport(profile, cat, title, desc, loc, hood, bmp, b64) {
                    showCreateReport = false
                }
            }
        )
    }

    if (showCreateAlert) {
        CreateAlertDialog(
            isAdmin = vm.isAdmin,
            isSubmitting = isSubmitting,
            onDismiss = { showCreateAlert = false },
            onSubmit = { svc, title, zone, desc, dur, off, src ->
                vm.submitAlert(profile, svc, title, zone, desc, dur, off, src) {
                    showCreateAlert = false
                }
            }
        )
    }

    if (showCreateEvent) {
        CreateEventDialog(
            isSubmitting = isSubmitting,
            onDismiss = { showCreateEvent = false },
            onSubmit = { cat, title, desc, date, time, loc, org, src, url ->
                vm.submitEvent(profile, cat, title, desc, date, time, loc, org, src, url) {
                    showCreateEvent = false
                }
            }
        )
    }

    if (showCreateLostItem) {
        CreateLostItemDialog(
            defaultNeighborhood = neighborhood,
            isSubmitting = isSubmitting,
            onDismiss = { showCreateLostItem = false },
            onSubmit = { kind, cat, title, desc, loc, hood, bmp, b64 ->
                vm.submitLostItem(profile, kind, cat, title, desc, loc, hood, bmp, b64) {
                    showCreateLostItem = false
                }
            }
        )
    }

    if (showCreateLostPet) {
        CreateLostPetDialog(
            defaultNeighborhood = neighborhood,
            isSubmitting = isSubmitting,
            onDismiss = { showCreateLostPet = false },
            onSubmit = { kind, type, name, desc, loc, hood, bmp, b64 ->
                vm.submitLostPet(profile, kind, type, name, desc, loc, hood, bmp, b64) {
                    showCreateLostPet = false
                }
            }
        )
    }

    if (showAddSocial) {
        AddSocialLinkDialog(
            isSubmitting = isSubmitting,
            onDismiss = { showAddSocial = false },
            onSubmit = { plat, acc, url, exc ->
                vm.submitManualSocialPost(profile, plat, acc, url, exc) {
                    showAddSocial = false
                }
            }
        )
    }

    contactTarget?.let { target ->
        PrivateContactDialog(
            targetTitle = target.title,
            isSubmitting = isSubmitting,
            onDismiss = { contactTarget = null },
            onSend = { msg ->
                vm.sendPrivateMessage(profile, target.recipientId, target.type, target.id, target.title, msg) {
                    contactTarget = null
                }
            }
        )
    }

    flagTarget?.let { target ->
        FlagContentDialog(
            onDismiss = { flagTarget = null },
            onSubmit = { reason ->
                vm.flagContent(target.collection, target.id, reason) {
                    flagTarget = null
                }
            }
        )
    }

    moderationAlert?.let { mod ->
        ModerationBlockedDialog(result = mod, onDismiss = { vm.dismissModerationAlert() })
    }
}
