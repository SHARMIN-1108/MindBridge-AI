package com.example.mindbridge

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.example.mindbridge.data.local.MindBridgePrefs
import com.example.mindbridge.data.local.UserAccountDataStore
import com.example.mindbridge.data.repository.AuthAccountRepository
import com.example.mindbridge.data.repository.NotificationRepository
import com.example.mindbridge.service.AlarmNotificationSyncManager
import com.example.mindbridge.utils.NotificationHelper
import kotlinx.coroutines.launch
import com.example.mindbridge.ui.about.AboutScreen
import com.example.mindbridge.ui.about.AboutViewModel
import com.example.mindbridge.ui.addmemory.AddMemoryScreen
import com.example.mindbridge.ui.addmemory.AddMemoryViewModel
import com.example.mindbridge.ui.album.AlbumScreen
import com.example.mindbridge.ui.album.AlbumViewModel
import com.example.mindbridge.ui.caregiver.CaregiverScreen
import com.example.mindbridge.ui.caregiver.CaregiverViewModel
import com.example.mindbridge.ui.companion.CompanionScreen
import com.example.mindbridge.ui.companion.CompanionViewModel
import com.example.mindbridge.ui.family.FamilyConnectionScreen
import com.example.mindbridge.ui.family.FamilyConnectionViewModel
import com.example.mindbridge.ui.gameplay.GamePlayScreen
import com.example.mindbridge.ui.gameplay.GamePlayViewModel
import com.example.mindbridge.ui.games.GamesScreen
import com.example.mindbridge.ui.games.GamesViewModel
import com.example.mindbridge.ui.home.HomeScreen
import com.example.mindbridge.ui.home.HomeViewModel
import com.example.mindbridge.ui.login.LoginScreen
import com.example.mindbridge.ui.login.LoginViewModel
import com.example.mindbridge.ui.memory.MemoryScreen
import com.example.mindbridge.ui.memory.MemoryViewModel
import com.example.mindbridge.ui.notifications.NotificationsScreen
import com.example.mindbridge.ui.notifications.NotificationsViewModel
import com.example.mindbridge.ui.places.PlacesScreen
import com.example.mindbridge.ui.places.PlacesViewModel
import com.example.mindbridge.ui.privacy.PrivacyScreen
import com.example.mindbridge.ui.privacy.PrivacyViewModel
import com.example.mindbridge.ui.profile.ProfileScreen
import com.example.mindbridge.ui.profile.ProfileViewModel
import com.example.mindbridge.ui.progress.ProgressScreen
import com.example.mindbridge.ui.progress.ProgressViewModel
import com.example.mindbridge.ui.register.RegisterScreen
import com.example.mindbridge.ui.register.RegisterViewModel
import com.example.mindbridge.ui.reminders.RemindersScreen
import com.example.mindbridge.ui.reminders.RemindersViewModel
import com.example.mindbridge.ui.schedule.ScheduleScreen
import com.example.mindbridge.ui.schedule.ScheduleViewModel
import com.example.mindbridge.ui.settings.SettingsScreen
import com.example.mindbridge.ui.settings.SettingsViewModel
import com.example.mindbridge.ui.splash.SplashScreen
import com.example.mindbridge.ui.splash.SplashUiState
import com.example.mindbridge.ui.splash.SplashViewModel
import com.example.mindbridge.ui.support.SupportScreen
import com.example.mindbridge.ui.support.SupportViewModel
import com.example.mindbridge.ui.theme.MindbridgeTheme
import com.example.mindbridge.ui.theme.ThemeManager
import com.example.mindbridge.ui.voice.VoiceScreen
import com.example.mindbridge.ui.voice.VoiceViewModel
import com.example.mindbridge.ui.welcome.WelcomeScreen
import com.example.mindbridge.ui.aiconversations.AiConversationsScreen
import com.example.mindbridge.ui.aiconversations.AiConversationsViewModel
import com.example.mindbridge.ui.dailycheckin.DailyCheckInScreen
import com.example.mindbridge.ui.dailycheckin.DailyCheckInViewModel
import com.example.mindbridge.ui.familyupdates.FamilyUpdatesScreen
import com.example.mindbridge.ui.familyupdates.FamilyUpdatesViewModel
import com.example.mindbridge.ui.helpfulinformation.HelpfulInformationScreen
import com.example.mindbridge.ui.helpfulinformation.HelpfulInformationViewModel
import com.example.mindbridge.ui.importantpeople.ImportantPeopleScreen
import com.example.mindbridge.ui.importantpeople.ImportantPeopleViewModel
import com.example.mindbridge.ui.memorydetails.MemoryDetailsScreen
import com.example.mindbridge.ui.memorydetails.MemoryDetailsViewModel
import com.example.mindbridge.ui.preferences.PreferencesScreen
import com.example.mindbridge.ui.preferences.PreferencesViewModel
import com.example.mindbridge.ui.welcome.WelcomeUiState
import com.example.mindbridge.ui.welcome.WelcomeViewModel

enum class Screen {
    SPLASH, WELCOME, LOGIN, REGISTER, HOME, SCHEDULE, COMPANION, GAMES, MEMORY, ALBUM, VOICE, REMINDERS, PLACES, PROGRESS, CAREGIVER, SUPPORT, MY_PROFILE, SETTINGS, ADD_MEMORY, NOTIFICATIONS, PRIVACY, ABOUT, GAME_PLAY, FAMILY_CONNECTION,
    MEMORY_DETAILS, AI_CONVERSATIONS, PREFERENCES, IMPORTANT_PEOPLE, HELPFUL_INFO, DAILY_CHECK_IN, FAMILY_UPDATES, SWITCH_ACCOUNT
}

class MainActivity : ComponentActivity() {

    private val splashViewModel: SplashViewModel by viewModels()
    private val welcomeViewModel: WelcomeViewModel by viewModels()
    private val loginViewModel: LoginViewModel by viewModels()
    private val registerViewModel: RegisterViewModel by viewModels()
    private val homeViewModel: HomeViewModel by viewModels()
    private val scheduleViewModel: ScheduleViewModel by viewModels()
    private val companionViewModel: CompanionViewModel by viewModels()
    private val gamesViewModel: GamesViewModel by viewModels()
    private val memoryViewModel: MemoryViewModel by viewModels()
    private val albumViewModel: AlbumViewModel by viewModels()
    private val voiceViewModel: VoiceViewModel by viewModels()
    private val remindersViewModel: RemindersViewModel by viewModels()
    private val placesViewModel: PlacesViewModel by viewModels()
    private val progressViewModel: ProgressViewModel by viewModels()
    private val caregiverViewModel: CaregiverViewModel by viewModels()
    private val supportViewModel: SupportViewModel by viewModels()
    private val profileViewModel: ProfileViewModel by viewModels()
    private val settingsViewModel: SettingsViewModel by viewModels()
    private val addMemoryViewModel: AddMemoryViewModel by viewModels()
    private val notificationsViewModel: NotificationsViewModel by viewModels()
    private val privacyViewModel: PrivacyViewModel by viewModels()
    private val aboutViewModel: AboutViewModel by viewModels()
    private val gamePlayViewModel: GamePlayViewModel by viewModels()
    private val familyConnectionViewModel: FamilyConnectionViewModel by viewModels()
    private val memoryDetailsViewModel: MemoryDetailsViewModel by viewModels()
    private val aiConversationsViewModel: AiConversationsViewModel by viewModels()
    private val preferencesViewModel: PreferencesViewModel by viewModels()
    private val importantPeopleViewModel: ImportantPeopleViewModel by viewModels()
    private val helpfulInformationViewModel: HelpfulInformationViewModel by viewModels()
    private val dailyCheckInViewModel: DailyCheckInViewModel by viewModels()
    private val familyUpdatesViewModel: FamilyUpdatesViewModel by viewModels()

    private var pendingNotificationTargetScreen by mutableStateOf<String?>(null)

    private val requestNotificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted && MindBridgePrefs.isLoggedIn()) {
            lifecycleScope.launch {
                NotificationRepository.registerCurrentDeviceToken(applicationContext)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val target = intent.getStringExtra(NotificationHelper.EXTRA_TARGET_SCREEN)
        if (!target.isNullOrBlank()) {
            pendingNotificationTargetScreen = target
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        NotificationHelper.createChannels(this)
        MindBridgePrefs.init(applicationContext)
        AuthAccountRepository.init(applicationContext)
        UserAccountDataStore.init(applicationContext)

        // Cancel any lingering test notification
        try {
            androidx.core.app.NotificationManagerCompat.from(applicationContext).cancel(1001)
        } catch (_: Throwable) {}

        val initialTarget = intent.getStringExtra(NotificationHelper.EXTRA_TARGET_SCREEN)
        if (!initialTarget.isNullOrBlank()) {
            pendingNotificationTargetScreen = initialTarget
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                requestNotificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        if (MindBridgePrefs.isLoggedIn()) {
            lifecycleScope.launch {
                NotificationRepository.registerCurrentDeviceToken(applicationContext)
            }
        }
        AlarmNotificationSyncManager.startForegroundSync(applicationContext, lifecycleScope)
        com.example.mindbridge.utils.AlarmScheduler.syncAllTaskAlarms(applicationContext)

        enableEdgeToEdge()
        setContent {
            MindbridgeTheme {
                val splashState by splashViewModel.uiState.collectAsStateWithLifecycle()
                val welcomeState by welcomeViewModel.uiState.collectAsStateWithLifecycle()
                val loginState by loginViewModel.uiState.collectAsStateWithLifecycle()
                val registerState by registerViewModel.uiState.collectAsStateWithLifecycle()

                val screenStack = remember { mutableStateListOf(Screen.SPLASH) }
                val currentScreen = screenStack.lastOrNull() ?: Screen.SPLASH
                var currentProfilePatientId by remember { mutableStateOf<Int?>(null) }

                fun isUserCaregiver(): Boolean {
                    val rawRole = MindBridgePrefs.getUserRole().lowercase().trim()
                    return rawRole == "caregiver" || rawRole == "family_caregiver"
                }

                fun navigateTo(screen: Screen) {
                    val isCaregiver = isUserCaregiver()

                    // Role destination mapping and security guards
                    val targetScreen = when {
                        isCaregiver && screen == Screen.HOME -> Screen.CAREGIVER
                        !isCaregiver && screen == Screen.CAREGIVER -> return
                        else -> screen
                    }

                    // If navigating to Caregiver Overview as caregiver
                    if (isCaregiver && targetScreen == Screen.CAREGIVER) {
                        if (screenStack.lastOrNull() == Screen.CAREGIVER) {
                            caregiverViewModel.loadOverviewData()
                            return
                        }
                        val caregiverIndex = screenStack.indexOf(Screen.CAREGIVER)
                        if (caregiverIndex != -1) {
                            while (screenStack.size > caregiverIndex + 1) {
                                screenStack.removeAt(screenStack.size - 1)
                            }
                            caregiverViewModel.loadOverviewData()
                            return
                        }
                    }

                    // If navigating to Patient Home as patient
                    if (!isCaregiver && targetScreen == Screen.HOME) {
                        if (screenStack.lastOrNull() == Screen.HOME) {
                            homeViewModel.loadDashboardData()
                            return
                        }
                        val homeIndex = screenStack.indexOf(Screen.HOME)
                        if (homeIndex != -1) {
                            while (screenStack.size > homeIndex + 1) {
                                screenStack.removeAt(screenStack.size - 1)
                            }
                            homeViewModel.loadDashboardData()
                            return
                        }
                    }

                    // For main dashboard tabs (Memories, Activities, Profile), pop back if already in stack
                    if (targetScreen == Screen.MEMORY || targetScreen == Screen.GAMES || targetScreen == Screen.MY_PROFILE) {
                        val existingIndex = screenStack.indexOf(targetScreen)
                        if (existingIndex != -1) {
                            while (screenStack.size > existingIndex + 1) {
                                screenStack.removeAt(screenStack.size - 1)
                            }
                            return
                        }
                    }

                    if (screenStack.lastOrNull() != targetScreen) {
                        screenStack.add(targetScreen)
                    }
                }

                fun goBack() {
                    if (screenStack.size > 1) {
                        screenStack.removeAt(screenStack.size - 1)
                    }
                }

                fun resetAllViewModels(isNewRegistration: Boolean = false) {
                    currentProfilePatientId = null
                    val email = MindBridgePrefs.getUserEmail()
                    if (isNewRegistration && email.isNotBlank()) {
                        UserAccountDataStore.clearForNewUser(email)
                    }
                    com.example.mindbridge.data.repository.ScheduleRepository.resetState()
                    com.example.mindbridge.data.repository.MemoryRepository.resetState()
                    com.example.mindbridge.data.repository.AlbumRepository.resetState()
                    com.example.mindbridge.data.repository.VoiceRepository.resetState()
                    com.example.mindbridge.data.repository.PlacesRepository.resetState()
                    com.example.mindbridge.data.repository.DailyCheckInRepository.resetState()
                    com.example.mindbridge.data.repository.HelpfulInfoRepository.resetState()
                    com.example.mindbridge.data.repository.ImportantPeopleRepository.resetState()
                    com.example.mindbridge.data.repository.CaregiverRepository.resetState()
                    com.example.mindbridge.data.repository.SupportRepository.resetState()
                    com.example.mindbridge.data.repository.ProgressRepository.resetState()
                    com.example.mindbridge.data.repository.PreferencesRepository.resetState()

                    welcomeViewModel.resetState()
                    loginViewModel.resetState()
                    registerViewModel.resetState()
                    homeViewModel.resetState()
                    profileViewModel.resetState()
                    remindersViewModel.resetState()
                    familyUpdatesViewModel.resetState()
                    scheduleViewModel.resetState()
                    memoryViewModel.resetState()
                    caregiverViewModel.resetState()
                    companionViewModel.resetState()
                    dailyCheckInViewModel.resetState()
                    albumViewModel.resetState()
                    voiceViewModel.resetState()
                    notificationsViewModel.resetState()
                    importantPeopleViewModel.resetState()
                    helpfulInformationViewModel.resetState()
                    preferencesViewModel.resetState()
                    familyConnectionViewModel.resetState()
                    settingsViewModel.resetState()
                    placesViewModel.resetState()
                    privacyViewModel.resetState()
                    supportViewModel.resetState()
                    progressViewModel.resetState()
                    gamesViewModel.resetState()
                    aboutViewModel.resetState()
                    aiConversationsViewModel.resetState()
                    addMemoryViewModel.resetState()
                    memoryDetailsViewModel.resetState()
                    gamePlayViewModel.resetState()
                }

                // Handle system back press navigation
                BackHandler(enabled = screenStack.size > 1) {
                    goBack()
                }

                // Handle initial splash transition
                LaunchedEffect(splashState) {
                    if (splashState is SplashUiState.Completed && screenStack.lastOrNull() == Screen.SPLASH) {
                        screenStack.clear()
                        if (MindBridgePrefs.isLoggedIn()) {
                            val dest = if (isUserCaregiver()) Screen.CAREGIVER else Screen.HOME
                            screenStack.add(dest)
                        } else {
                            screenStack.add(Screen.WELCOME)
                        }
                    }
                }

                // Handle welcome screen navigation actions
                LaunchedEffect(welcomeState) {
                    when (welcomeState) {
                        is WelcomeUiState.NavigateToGetStarted -> {
                            welcomeViewModel.resetState()
                            navigateTo(Screen.REGISTER)
                        }
                        is WelcomeUiState.NavigateToLogin -> {
                            welcomeViewModel.resetState()
                            navigateTo(Screen.LOGIN)
                        }
                        else -> {}
                    }
                }

                // Handle notification tap deep navigation
                LaunchedEffect(pendingNotificationTargetScreen, currentScreen) {
                    val target = pendingNotificationTargetScreen
                    if (!target.isNullOrBlank() && MindBridgePrefs.isLoggedIn() && currentScreen != Screen.SPLASH) {
                        val dest = when (target.uppercase()) {
                            "SCHEDULE" -> Screen.SCHEDULE
                            "REMINDERS" -> Screen.REMINDERS
                            "DAILY_CHECK_IN", "DAILY_CHECKIN" -> Screen.DAILY_CHECK_IN
                            "ALBUM" -> Screen.ALBUM
                            "MEMORY" -> Screen.MEMORY
                            "FAMILY_UPDATES" -> Screen.FAMILY_UPDATES
                            "FAMILY_CONNECTION", "CAREGIVER" -> Screen.FAMILY_CONNECTION
                            "SUPPORT", "EMERGENCY" -> Screen.SUPPORT
                            "PROGRESS" -> Screen.PROGRESS
                            "PRIVACY" -> Screen.PRIVACY
                            "MY_PROFILE" -> Screen.MY_PROFILE
                            "NOTIFICATIONS" -> Screen.NOTIFICATIONS
                            else -> Screen.NOTIFICATIONS
                        }
                        navigateTo(dest)
                        pendingNotificationTargetScreen = null
                    }
                }

                // Handle login success or navigation to register
                LaunchedEffect(loginState) {
                    if (loginState.isLoginSuccess) {
                        resetAllViewModels(isNewRegistration = false)
                        lifecycleScope.launch {
                            NotificationRepository.registerCurrentDeviceToken(applicationContext)
                        }
                        screenStack.clear()
                        val dest = if (isUserCaregiver()) Screen.CAREGIVER else Screen.HOME
                        screenStack.add(dest)
                    } else if (loginState.navigateToRegister) {
                        loginViewModel.resetState()
                        navigateTo(Screen.REGISTER)
                    }
                }

                // Handle register success or navigation to login
                LaunchedEffect(registerState) {
                    if (registerState.isRegisterSuccess) {
                        resetAllViewModels(isNewRegistration = true)
                        lifecycleScope.launch {
                            NotificationRepository.registerCurrentDeviceToken(applicationContext)
                        }
                        screenStack.clear()
                        val dest = if (isUserCaregiver()) Screen.CAREGIVER else Screen.HOME
                        screenStack.add(dest)
                    } else if (registerState.navigateToLogin) {
                        registerViewModel.resetState()
                        navigateTo(Screen.LOGIN)
                    }
                }

                val sessionExpiredMsg by com.example.mindbridge.data.network.ApiClient.sessionExpiredEvent.collectAsStateWithLifecycle()
                if (sessionExpiredMsg != null && MindBridgePrefs.isLoggedIn()) {
                    androidx.compose.material3.AlertDialog(
                        onDismissRequest = {},
                        title = { androidx.compose.material3.Text("Session Expired") },
                        text = { androidx.compose.material3.Text(sessionExpiredMsg ?: "Please log in again.") },
                        confirmButton = {
                            androidx.compose.material3.Button(onClick = {
                                com.example.mindbridge.data.network.ApiClient.clearSessionExpiredEvent()
                                MindBridgePrefs.clear()
                                resetAllViewModels(isNewRegistration = false)
                                loginViewModel.resetState()
                                screenStack.clear()
                                screenStack.add(Screen.LOGIN)
                            }) {
                                androidx.compose.material3.Text("Log In Again")
                            }
                        }
                    )
                }

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = when {
                        ThemeManager.isMidnightBlue -> com.example.mindbridge.ui.theme.MidnightBluePalette.Background
                        ThemeManager.isRichDarkTeal -> Color(0xFF003D42)
                        else -> ThemeManager.appBackground
                    }
                ) {
                    com.example.mindbridge.ui.common.MindBridgeBackground {
                        when (currentScreen) {
                        Screen.SPLASH -> {
                            SplashScreen()
                        }
                        Screen.WELCOME -> {
                            WelcomeScreen(
                                onGetStartedClick = {
                                    welcomeViewModel.resetState()
                                    navigateTo(Screen.REGISTER)
                                },
                                onLoginClick = {
                                    welcomeViewModel.resetState()
                                    navigateTo(Screen.LOGIN)
                                }
                            )
                        }
                        Screen.LOGIN -> {
                            LoginScreen(
                                viewModel = loginViewModel,
                                onBackClick = {
                                    loginViewModel.resetState()
                                    welcomeViewModel.resetState()
                                    goBack()
                                },
                                onLoginSuccess = {
                                    resetAllViewModels(isNewRegistration = false)
                                    screenStack.clear()
                                    val dest = if (isUserCaregiver()) Screen.CAREGIVER else Screen.HOME
                                    screenStack.add(dest)
                                },
                                onCreateAccountClick = {
                                    loginViewModel.resetState()
                                    navigateTo(Screen.REGISTER)
                                }
                            )
                        }
                        Screen.REGISTER -> {
                            RegisterScreen(
                                viewModel = registerViewModel,
                                onBackClick = {
                                    registerViewModel.resetState()
                                    welcomeViewModel.resetState()
                                    goBack()
                                },
                                onRegisterSuccess = {
                                    resetAllViewModels(isNewRegistration = true)
                                    screenStack.clear()
                                    val dest = if (isUserCaregiver()) Screen.CAREGIVER else Screen.HOME
                                    screenStack.add(dest)
                                },
                                onLoginClick = {
                                    registerViewModel.resetState()
                                    navigateTo(Screen.LOGIN)
                                }
                            )
                        }
                        Screen.HOME -> {
                            HomeScreen(
                                viewModel = homeViewModel,
                                onScheduleClick = { navigateTo(Screen.SCHEDULE) },
                                onCompanionClick = { navigateTo(Screen.COMPANION) },
                                onGamesClick = { navigateTo(Screen.GAMES) },
                                onMemoryClick = { navigateTo(Screen.MEMORY) },
                                onRemindersClick = { navigateTo(Screen.REMINDERS) },
                                onProfileClick = {
                                    currentProfilePatientId = null
                                    profileViewModel.loadProfile(null)
                                    navigateTo(Screen.MY_PROFILE)
                                },
                                onDailyCheckInClick = { navigateTo(Screen.DAILY_CHECK_IN) },
                                onFamilyUpdatesClick = { navigateTo(Screen.FAMILY_UPDATES) }
                            )
                        }
                        Screen.SCHEDULE -> {
                            ScheduleScreen(
                                viewModel = scheduleViewModel,
                                onBackClick = {
                                    scheduleViewModel.resetState()
                                    goBack()
                                },
                                onRemindersClick = {
                                    navigateTo(Screen.REMINDERS)
                                },
                                onHomeClick = { navigateTo(if (isUserCaregiver()) Screen.CAREGIVER else Screen.HOME) },
                                onMemoriesClick = { navigateTo(Screen.MEMORY) },
                                onActivitiesClick = { navigateTo(Screen.GAMES) },
                                onProfileClick = {
                                    currentProfilePatientId = null
                                    profileViewModel.loadProfile(null)
                                    navigateTo(Screen.MY_PROFILE)
                                }
                            )
                        }
                        Screen.COMPANION -> {
                            CompanionScreen(
                                viewModel = companionViewModel,
                                onBackClick = {
                                    companionViewModel.resetState()
                                    goBack()
                                },
                                onConversationsClick = {
                                    navigateTo(Screen.AI_CONVERSATIONS)
                                },
                                onNavigateToSchedule = { navigateTo(Screen.SCHEDULE) },
                                onNavigateToReminders = {
                                    remindersViewModel.setMedicationFilter(false)
                                    navigateTo(Screen.REMINDERS)
                                },
                                onNavigateToMedications = {
                                    if (MindBridgePrefs.isCaregiverRole()) {
                                        caregiverViewModel.openMedicationDialog()
                                        navigateTo(Screen.CAREGIVER)
                                    } else {
                                        remindersViewModel.setMedicationFilter(true)
                                        navigateTo(Screen.REMINDERS)
                                    }
                                },
                                onNavigateToMemory = { navigateTo(Screen.MEMORY) },
                                onNavigateToAlbum = { navigateTo(Screen.ALBUM) },
                                onNavigateToSupport = { navigateTo(Screen.SUPPORT) },
                                onNavigateToGames = { navigateTo(Screen.GAMES) }
                            )
                        }
                        Screen.GAMES -> {
                            GamesScreen(
                                viewModel = gamesViewModel,
                                onBackClick = {
                                    gamesViewModel.resetState()
                                    goBack()
                                },
                                onProgressClick = { navigateTo(Screen.PROGRESS) },
                                onPlayClick = { gameId ->
                                    gamePlayViewModel.loadGame(gameId)
                                    navigateTo(Screen.GAME_PLAY)
                                },
                                onHomeClick = { navigateTo(if (isUserCaregiver()) Screen.CAREGIVER else Screen.HOME) },
                                onMemoriesClick = { navigateTo(Screen.MEMORY) },
                                onActivitiesClick = { /* Already on Games */ },
                                onProfileClick = {
                                    currentProfilePatientId = null
                                    profileViewModel.loadProfile(null)
                                    navigateTo(Screen.MY_PROFILE)
                                }
                            )
                        }
                        Screen.MEMORY -> {
                            MemoryScreen(
                                viewModel = memoryViewModel,
                                onBackClick = {
                                    memoryViewModel.resetState()
                                    goBack()
                                },
                                onAlbumClick = { navigateTo(Screen.ALBUM) },
                                onAddMemoryClick = { navigateTo(Screen.ADD_MEMORY) },
                                onMemoryDetailsClick = {
                                    navigateTo(Screen.MEMORY_DETAILS)
                                },
                                onHomeClick = { navigateTo(if (isUserCaregiver()) Screen.CAREGIVER else Screen.HOME) },
                                onMemoriesClick = { /* Already on Memory */ },
                                onActivitiesClick = { navigateTo(Screen.GAMES) },
                                onProfileClick = {
                                    currentProfilePatientId = null
                                    profileViewModel.loadProfile(null)
                                    navigateTo(Screen.MY_PROFILE)
                                }
                            )
                        }
                        Screen.ALBUM -> {
                            AlbumScreen(
                                viewModel = albumViewModel,
                                onBackClick = {
                                    albumViewModel.resetState()
                                    goBack()
                                },
                                onVoiceClick = { navigateTo(Screen.VOICE) },
                                onPlacesClick = { navigateTo(Screen.PLACES) },
                                onHomeClick = { navigateTo(if (isUserCaregiver()) Screen.CAREGIVER else Screen.HOME) },
                                onMemoriesClick = { navigateTo(Screen.MEMORY) },
                                onActivitiesClick = { navigateTo(Screen.GAMES) },
                                onProfileClick = {
                                    currentProfilePatientId = null
                                    profileViewModel.loadProfile(null)
                                    navigateTo(Screen.MY_PROFILE)
                                }
                            )
                        }
                        Screen.VOICE -> {
                            VoiceScreen(
                                viewModel = voiceViewModel,
                                onBackClick = {
                                    voiceViewModel.resetState()
                                    goBack()
                                }
                            )
                        }
                        Screen.REMINDERS -> {
                            RemindersScreen(
                                viewModel = remindersViewModel,
                                onBackClick = {
                                    remindersViewModel.resetState()
                                    goBack()
                                },
                                onHomeClick = { navigateTo(if (isUserCaregiver()) Screen.CAREGIVER else Screen.HOME) },
                                onMemoriesClick = { navigateTo(Screen.MEMORY) },
                                onActivitiesClick = { navigateTo(Screen.GAMES) },
                                onProfileClick = {
                                    currentProfilePatientId = null
                                    profileViewModel.loadProfile(null)
                                    navigateTo(Screen.MY_PROFILE)
                                }
                            )
                        }
                        Screen.PLACES -> {
                            PlacesScreen(
                                viewModel = placesViewModel,
                                onBackClick = {
                                    placesViewModel.resetState()
                                    goBack()
                                }
                            )
                        }
                        Screen.PROGRESS -> {
                            ProgressScreen(
                                viewModel = progressViewModel,
                                onBackClick = {
                                    progressViewModel.resetState()
                                    goBack()
                                },
                                onHomeClick = { navigateTo(if (isUserCaregiver()) Screen.CAREGIVER else Screen.HOME) },
                                onMemoriesClick = { navigateTo(Screen.MEMORY) },
                                onActivitiesClick = { navigateTo(Screen.GAMES) },
                                onProfileClick = {
                                    currentProfilePatientId = null
                                    profileViewModel.loadProfile(null)
                                    navigateTo(Screen.MY_PROFILE)
                                }
                            )
                        }
                        Screen.CAREGIVER -> {
                            CaregiverScreen(
                                viewModel = caregiverViewModel,
                                onBackClick = {
                                    caregiverViewModel.resetState()
                                    goBack()
                                },
                                onHomeClick = {
                                    caregiverViewModel.loadOverviewData()
                                },
                                onViewMemoriesClick = {
                                    memoryViewModel.refreshMemories()
                                    navigateTo(Screen.MEMORY)
                                },
                                onAlbumClick = {
                                    albumViewModel.refreshPhotos()
                                    navigateTo(Screen.ALBUM)
                                },
                                onManageRemindersClick = { navigateTo(Screen.REMINDERS) },
                                onProgressClick = {
                                    progressViewModel.refreshProgress()
                                    navigateTo(Screen.PROGRESS)
                                },
                                onNotificationsClick = { navigateTo(Screen.NOTIFICATIONS) },
                                onSupportClick = {
                                    supportViewModel.loadSupport()
                                    navigateTo(Screen.SUPPORT)
                                },
                                onContactsClick = {
                                    importantPeopleViewModel.loadPeople()
                                    navigateTo(Screen.IMPORTANT_PEOPLE)
                                },
                                onProfileClick = {
                                    currentProfilePatientId = null
                                    profileViewModel.loadProfile(null)
                                    navigateTo(Screen.MY_PROFILE)
                                },
                                onPatientProfileClick = { patientId ->
                                    currentProfilePatientId = patientId
                                    profileViewModel.loadProfile(patientId)
                                    navigateTo(Screen.MY_PROFILE)
                                },
                                onGamesClick = { navigateTo(Screen.GAMES) },
                                onScheduleClick = { navigateTo(Screen.SCHEDULE) },
                                onLinkedPatientsClick = { navigateTo(Screen.FAMILY_CONNECTION) }
                            )
                        }
                        Screen.SUPPORT -> {
                            SupportScreen(
                                viewModel = supportViewModel,
                                onBackClick = {
                                    supportViewModel.resetState()
                                    goBack()
                                },
                                onViewContactsClick = {
                                    navigateTo(Screen.IMPORTANT_PEOPLE)
                                },
                                onHelpfulInfoClick = {
                                    navigateTo(Screen.HELPFUL_INFO)
                                },
                                onHomeClick = { navigateTo(if (isUserCaregiver()) Screen.CAREGIVER else Screen.HOME) },
                                onMemoriesClick = { navigateTo(Screen.MEMORY) },
                                onActivitiesClick = { navigateTo(Screen.GAMES) },
                                onProfileClick = {
                                    currentProfilePatientId = null
                                    profileViewModel.loadProfile(null)
                                    navigateTo(Screen.MY_PROFILE)
                                }
                            )
                        }
                        Screen.MY_PROFILE -> {
                            ProfileScreen(
                                viewModel = profileViewModel,
                                onBackClick = {
                                    currentProfilePatientId = null
                                    profileViewModel.resetState()
                                    goBack()
                                },
                                onSettingsClick = { navigateTo(Screen.SETTINGS) },
                                onPreferencesClick = { navigateTo(Screen.PREFERENCES) },
                                onImportantPeopleClick = { navigateTo(Screen.IMPORTANT_PEOPLE) },
                                onFamilyConnectionClick = { navigateTo(Screen.FAMILY_CONNECTION) },
                                onTabClick = { tab ->
                                    when (tab) {
                                        0 -> navigateTo(if (isUserCaregiver()) Screen.CAREGIVER else Screen.HOME)
                                        1 -> navigateTo(Screen.MEMORY)
                                        2 -> navigateTo(Screen.GAMES)
                                        3 -> {
                                            if (currentProfilePatientId != null) {
                                                currentProfilePatientId = null
                                                profileViewModel.loadProfile(null)
                                            }
                                        }
                                    }
                                }
                            )
                        }
                        Screen.SETTINGS -> {
                            SettingsScreen(
                                viewModel = settingsViewModel,
                                onBackClick = {
                                    settingsViewModel.resetState()
                                    goBack()
                                },
                                onHomeClick = {
                                    resetAllViewModels(isNewRegistration = false)
                                    screenStack.clear()
                                    screenStack.add(if (isUserCaregiver()) Screen.CAREGIVER else Screen.HOME)
                                },
                                onLogoutClick = {
                                    settingsViewModel.logout()
                                    com.example.mindbridge.data.local.UserSessionManager.clearSession()
                                    resetAllViewModels(isNewRegistration = false)
                                    screenStack.clear()
                                    screenStack.add(Screen.WELCOME)
                                },
                                onNotificationsClick = { navigateTo(Screen.NOTIFICATIONS) },
                                onPrivacyClick = { navigateTo(Screen.PRIVACY) },
                                onAboutClick = { navigateTo(Screen.ABOUT) },
                                onMemoriesClick = { navigateTo(Screen.MEMORY) },
                                onActivitiesClick = { navigateTo(Screen.GAMES) },
                                onProfileClick = {
                                    currentProfilePatientId = null
                                    profileViewModel.loadProfile(null)
                                    navigateTo(Screen.MY_PROFILE)
                                },
                                onSwitchAccountClick = {
                                    settingsViewModel.refreshState()
                                    navigateTo(Screen.SWITCH_ACCOUNT)
                                }
                            )
                        }
                        Screen.SWITCH_ACCOUNT -> {
                            com.example.mindbridge.ui.settings.SwitchAccountScreen(
                                viewModel = settingsViewModel,
                                onBackClick = {
                                    settingsViewModel.refreshState()
                                    goBack()
                                },
                                onSwitchSuccess = {
                                    resetAllViewModels(isNewRegistration = false)
                                    screenStack.clear()
                                    screenStack.add(if (isUserCaregiver()) Screen.CAREGIVER else Screen.HOME)
                                },
                                onAddAccountClick = {
                                    navigateTo(Screen.LOGIN)
                                },
                                onActiveAccountRemoved = {
                                    resetAllViewModels(isNewRegistration = false)
                                    screenStack.clear()
                                    screenStack.add(Screen.WELCOME)
                                }
                            )
                        }
                        Screen.ADD_MEMORY -> {
                            AddMemoryScreen(
                                viewModel = addMemoryViewModel,
                                onBackClick = {
                                    addMemoryViewModel.resetState()
                                    goBack()
                                },
                                onSaveSuccess = {
                                    addMemoryViewModel.resetState()
                                    goBack()
                                }
                            )
                        }
                        Screen.NOTIFICATIONS -> {
                            NotificationsScreen(
                                viewModel = notificationsViewModel,
                                onBackClick = {
                                    notificationsViewModel.resetState()
                                    goBack()
                                },
                                onNotificationClick = { item ->
                                    val dest = when (item.type.uppercase()) {
                                        "ROUTINE_REMINDER", "OVERDUE_TASK" -> Screen.SCHEDULE
                                        "MEDICATION_REMINDER", "APPOINTMENT_REMINDER", "MISSED_MEDICATION" -> Screen.REMINDERS
                                        "DAILY_CHECKIN" -> Screen.DAILY_CHECK_IN
                                        "FAMILY_PHOTO" -> Screen.ALBUM
                                        "MEMORY_ADDED", "VOICE_MEMORY" -> Screen.MEMORY
                                        "FAMILY_UPDATE" -> Screen.FAMILY_UPDATES
                                        "CAREGIVER_REQUEST", "CAREGIVER_REQUEST_STATUS" -> Screen.FAMILY_CONNECTION
                                        "EMERGENCY" -> Screen.SUPPORT
                                        else -> null
                                    }
                                    if (dest != null) {
                                        navigateTo(dest)
                                    }
                                }
                            )
                        }
                        Screen.PRIVACY -> {
                            PrivacyScreen(
                                viewModel = privacyViewModel,
                                onBackClick = {
                                    privacyViewModel.resetState()
                                    goBack()
                                }
                            )
                        }
                        Screen.ABOUT -> {
                            AboutScreen(
                                viewModel = aboutViewModel,
                                onBackClick = {
                                    aboutViewModel.resetState()
                                    goBack()
                                },
                                onHomeClick = {
                                    aboutViewModel.resetState()
                                    navigateTo(Screen.HOME)
                                },
                                onMemoriesClick = { navigateTo(Screen.MEMORY) },
                                onActivitiesClick = { navigateTo(Screen.GAMES) },
                                onProfileClick = {
                                    currentProfilePatientId = null
                                    profileViewModel.loadProfile(null)
                                    navigateTo(Screen.MY_PROFILE)
                                },
                                onSupportClick = { navigateTo(Screen.SUPPORT) }
                            )
                        }
                        Screen.GAME_PLAY -> {
                            GamePlayScreen(
                                viewModel = gamePlayViewModel,
                                onBackClick = {
                                    gamePlayViewModel.resetState()
                                    goBack()
                                }
                            )
                        }
                        Screen.FAMILY_CONNECTION -> {
                            FamilyConnectionScreen(
                                viewModel = familyConnectionViewModel,
                                onBackClick = {
                                    familyConnectionViewModel.resetState()
                                    goBack()
                                },
                                onPatientProfileClick = { patientId ->
                                    currentProfilePatientId = patientId
                                    profileViewModel.loadProfile(patientId)
                                    navigateTo(Screen.MY_PROFILE)
                                },
                                onHomeClick = { navigateTo(if (isUserCaregiver()) Screen.CAREGIVER else Screen.HOME) },
                                onMemoriesClick = { navigateTo(Screen.MEMORY) },
                                onActivitiesClick = { navigateTo(Screen.GAMES) },
                                onProfileClick = {
                                    currentProfilePatientId = null
                                    profileViewModel.loadProfile(null)
                                    navigateTo(Screen.MY_PROFILE)
                                }
                            )
                        }
                        Screen.MEMORY_DETAILS -> {
                            MemoryDetailsScreen(
                                viewModel = memoryDetailsViewModel,
                                onBackClick = {
                                    memoryDetailsViewModel.resetState()
                                    goBack()
                                }
                            )
                        }
                        Screen.AI_CONVERSATIONS -> {
                            AiConversationsScreen(
                                viewModel = aiConversationsViewModel,
                                onBackClick = {
                                    aiConversationsViewModel.resetState()
                                    goBack()
                                }
                            )
                        }
                        Screen.PREFERENCES -> {
                            PreferencesScreen(
                                viewModel = preferencesViewModel,
                                onBackClick = {
                                    preferencesViewModel.resetState()
                                    goBack()
                                },
                                onHomeClick = { navigateTo(if (isUserCaregiver()) Screen.CAREGIVER else Screen.HOME) },
                                onMemoriesClick = { navigateTo(Screen.MEMORY) },
                                onActivitiesClick = { navigateTo(Screen.GAMES) },
                                onProfileClick = {
                                    currentProfilePatientId = null
                                    profileViewModel.loadProfile(null)
                                    navigateTo(Screen.MY_PROFILE)
                                }
                            )
                        }
                        Screen.IMPORTANT_PEOPLE -> {
                            ImportantPeopleScreen(
                                viewModel = importantPeopleViewModel,
                                onBackClick = {
                                    importantPeopleViewModel.resetState()
                                    goBack()
                                },
                                onHomeClick = { navigateTo(if (isUserCaregiver()) Screen.CAREGIVER else Screen.HOME) },
                                onMemoriesClick = { navigateTo(Screen.MEMORY) },
                                onActivitiesClick = { navigateTo(Screen.GAMES) },
                                onProfileClick = {
                                    currentProfilePatientId = null
                                    profileViewModel.loadProfile(null)
                                    navigateTo(Screen.MY_PROFILE)
                                }
                            )
                        }
                        Screen.HELPFUL_INFO -> {
                            HelpfulInformationScreen(
                                viewModel = helpfulInformationViewModel,
                                onBackClick = {
                                    helpfulInformationViewModel.resetState()
                                    goBack()
                                }
                            )
                        }
                        Screen.DAILY_CHECK_IN -> {
                            DailyCheckInScreen(
                                viewModel = dailyCheckInViewModel,
                                onBackClick = {
                                    dailyCheckInViewModel.resetState()
                                    goBack()
                                }
                            )
                        }
                        Screen.FAMILY_UPDATES -> {
                            FamilyUpdatesScreen(
                                viewModel = familyUpdatesViewModel,
                                onBackClick = {
                                    familyUpdatesViewModel.resetState()
                                    goBack()
                                }
                            )
                        }
                    }
                }
            }
        }
        }
    }

    override fun onResume() {
        super.onResume()
        homeViewModel.refreshDateAndGreeting()
        AlarmNotificationSyncManager.startForegroundSync(applicationContext, lifecycleScope)
        com.example.mindbridge.utils.AlarmScheduler.syncAllTaskAlarms(applicationContext)
    }

    override fun onStop() {
        super.onStop()
        AlarmNotificationSyncManager.stopForegroundSync()
        AlarmNotificationSyncManager.scheduleNextCheck(applicationContext)
    }
}
