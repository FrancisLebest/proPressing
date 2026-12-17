package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.FirebaseAuthInitializer
import com.example.core.NetworkConnectivityObserver
import com.example.core.PressingNotificationManager
import com.example.core.configureAppCheck
import com.example.data.AiRepository
import com.example.data.AuthSessionState
import com.example.data.AuthUserProfile
import com.example.data.PlatformSuperAdminConfig
import com.example.data.PressingRepository
import com.example.data.local.OfflineSyncRepository
import com.example.data.local.PressingLocalDatabase
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BrandSplashScreen
import com.example.ui.screens.MainWorkspace
import com.example.ui.screens.OnboardingCarouselScreen
import com.example.ui.screens.OnboardingPrefs
import com.example.ui.screens.SetupWizardScreen
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.PressingProTheme
import com.example.ui.viewmodel.AdminViewModel
import com.example.ui.viewmodel.AuthUiState
import com.example.ui.viewmodel.AuthViewModel
import com.example.ui.viewmodel.PressingViewModel
import com.example.ui.viewmodel.UiState
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check & FirebaseAuth (Email/Password + Google readiness) BEFORE any UI or ViewModels
        configureAppCheck(this, intent)
        FirebaseAuthInitializer.initializeAuth(this)
        PressingNotificationManager.ensureChannels(this)

        enableEdgeToEdge()

        setContent {
            val savedMode = remember { AppThemeMode.fromRaw(OnboardingPrefs.getSavedThemeMode(this)) }
            var themeMode by remember { mutableStateOf(savedMode) }
            val isDarkExplicit = themeMode == AppThemeMode.DARK

            PressingProTheme(themeMode = themeMode) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppRoot(
                        themeMode = themeMode,
                        isDarkTheme = isDarkExplicit,
                        onSelectThemeMode = { next ->
                            themeMode = next
                            OnboardingPrefs.saveThemeMode(this, next.name)
                        },
                        onToggleDarkTheme = { dark ->
                            val next = if (dark) AppThemeMode.DARK else AppThemeMode.LIGHT
                            themeMode = next
                            OnboardingPrefs.saveThemeMode(this, next.name)
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun AppRoot(
    themeMode: AppThemeMode,
    isDarkTheme: Boolean,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onToggleDarkTheme: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val authViewModel: AuthViewModel = viewModel()
    val adminViewModel: AdminViewModel = viewModel()
    val sessionState by authViewModel.sessionState.collectAsStateWithLifecycle()
    val authUiState by authViewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        adminViewModel.ensureAdminExists(context.applicationContext)
    }

    var splashCompleted by remember { mutableStateOf(false) }
    var onboardingCompleted by remember {
        mutableStateOf(OnboardingPrefs.isOnboardingCompleted(context))
    }

    val stageKey = when {
        !splashCompleted -> "splash"
        sessionState !is AuthSessionState.Authenticated && !onboardingCompleted -> "onboarding"
        sessionState !is AuthSessionState.Authenticated -> "auth"
        else -> "app"
    }

    AnimatedContent(
        targetState = stageKey,
        transitionSpec = {
            fadeIn(tween(320)) togetherWith fadeOut(tween(240))
        },
        label = "app_launch_flow"
    ) { stage ->
        when (stage) {
            "splash" -> BrandSplashScreen(onFinished = { splashCompleted = true })
            "onboarding" -> OnboardingCarouselScreen(onComplete = { onboardingCompleted = true })
            "auth" -> AuthScreen(authViewModel = authViewModel)
            else -> {
                val userProfile = (sessionState as? AuthSessionState.Authenticated)?.user
                if (userProfile != null) {
                    key(userProfile.uid) {
                        AuthenticatedPressingApp(
                            userProfile = userProfile,
                            authUiState = authUiState,
                            authViewModel = authViewModel,
                            adminViewModel = adminViewModel,
                            themeMode = themeMode,
                            isDarkTheme = isDarkTheme,
                            onSelectThemeMode = onSelectThemeMode,
                            onToggleDarkTheme = onToggleDarkTheme
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedPressingApp(
    userProfile: AuthUserProfile,
    authUiState: AuthUiState,
    authViewModel: AuthViewModel,
    adminViewModel: AdminViewModel,
    themeMode: AppThemeMode,
    isDarkTheme: Boolean,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onToggleDarkTheme: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: PressingViewModel = viewModel(
        key = userProfile.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) { "APPLICATION_KEY missing" }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                val remoteRepo = PressingRepository(db)
                val localDb = PressingLocalDatabase.getInstance(app)
                val offlineSyncRepo = OfflineSyncRepository(localDb.offlineOrderDao(), remoteRepo)
                val connectivityObserver = NetworkConnectivityObserver(app)
                PressingViewModel(
                    repository = remoteRepo,
                    aiRepository = AiRepository(),
                    currentUserId = userProfile.uid,
                    currentUserEmail = userProfile.email,
                    currentUserPhone = userProfile.phoneNumber,
                    currentUserName = userProfile.displayLabel,
                    appContext = app.applicationContext,
                    offlineSyncRepository = offlineSyncRepo,
                    connectivityObserver = connectivityObserver
                )
            }
        }
    )

    val companyState by viewModel.companyState.collectAsStateWithLifecycle()
    val servicesState by viewModel.servicesState.collectAsStateWithLifecycle()
    val employeesState by viewModel.employeesState.collectAsStateWithLifecycle()
    val activeRoleSession by viewModel.activeRoleSession.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    var forceSetupWizard by remember { mutableStateOf(false) }

    LaunchedEffect(userProfile.uid, userProfile.email, activeRoleSession) {
        adminViewModel.syncAuthorizationState(userProfile, activeRoleSession)
    }

    LaunchedEffect(userProfile.uid, userProfile.email) {
        if (PlatformSuperAdminConfig.isPlatformSuperAdminEmail(userProfile.email)) {
            adminViewModel.ensureAdminExists(context.applicationContext, forceRecheck = true)
            viewModel.ensureAdminExistsIfSuperAdmin()
        }
    }

    when (val state = companyState) {
        UiState.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator()
                    Text("Chargement de votre espace Pressing Pro...", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        is UiState.Error -> {
            Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "Erreur de synchronisation cloud",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        state.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = { authViewModel.signOut(credentialManager) }) {
                        Text("Se reconnecter")
                    }
                }
            }
        }

        is UiState.Success -> {
            val config = state.data
            if (config == null || !config.setupCompleted || forceSetupWizard) {
                SetupWizardScreen(
                    existingConfig = config,
                    services = (servicesState as? UiState.Success)?.data.orEmpty(),
                    employees = (employeesState as? UiState.Success)?.data.orEmpty(),
                    isBusy = isBusy,
                    onSaveStep = { updated, silent -> viewModel.saveCompanyConfig(updated, silent) },
                    onSeedStarterServices = { viewModel.seedStarterServices() },
                    onAddService = { viewModel.saveService(it) },
                    onAddEmployee = { viewModel.saveEmployee(it) },
                    onCompleteSetup = { completedConfig ->
                        viewModel.saveCompanyConfig(completedConfig, silent = false) {
                            forceSetupWizard = false
                        }
                    }
                )
            } else {
                MainWorkspace(
                    company = config,
                    userProfile = userProfile,
                    authUiState = authUiState,
                    viewModel = viewModel,
                    themeMode = themeMode,
                    isDarkTheme = isDarkTheme,
                    onSelectThemeMode = onSelectThemeMode,
                    onToggleDarkTheme = onToggleDarkTheme,
                    onReopenSetupWizard = { forceSetupWizard = true },
                    onUpdateDisplayName = { authViewModel.updateDisplayName(it) },
                    onRefreshSession = { authViewModel.refreshSession() },
                    onClearAuthMessages = { authViewModel.clearMessages() },
                    onSignOut = { authViewModel.signOut(credentialManager) }
                )
            }
        }
    }
}
