package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.SwitchAccount
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.AfricanDialCodes
import com.example.data.AuthInputValidator
import com.example.data.AuthMethod
import com.example.data.PasswordStrengthLevel
import com.example.ui.components.GestionProOfficialLogoCard
import com.example.ui.theme.AfricaGold
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonDanger
import com.example.ui.theme.DeepNavySurface
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.RoyalBlueDark
import com.example.ui.viewmodel.AuthUiState
import com.example.ui.viewmodel.AuthViewModel
import kotlinx.coroutines.launch

@Composable
fun AuthScreen(
    authViewModel: AuthViewModel
) {
    val context = LocalContext.current
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val uiState by authViewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        authViewModel.attemptAutoSignInOnce(context, credentialManager)
    }

    var showForgotPasswordDialog by rememberSaveable { mutableStateOf(false) }
    var forgotPasswordEmail by rememberSaveable { mutableStateOf("") }
    var showTermsDialog by rememberSaveable { mutableStateOf(false) }
    var showPrivacyDialog by rememberSaveable { mutableStateOf(false) }
    var showSupportDialog by rememberSaveable { mutableStateOf(false) }

    // Entrée animée fluide (logo + carte)
    val logoAlpha = remember { Animatable(0f) }
    val logoScale = remember { Animatable(0.84f) }
    val cardAlpha = remember { Animatable(0f) }
    val cardOffsetY = remember { Animatable(24f) }

    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(90L)
        launch { logoAlpha.animateTo(1f, tween(360, easing = FastOutSlowInEasing)) }
        launch { logoScale.animateTo(1f, spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMediumLow)) }
        launch { cardAlpha.animateTo(1f, tween(360, delayMillis = 90, easing = FastOutSlowInEasing)) }
        launch { cardOffsetY.animateTo(0f, tween(380, delayMillis = 90, easing = FastOutSlowInEasing)) }
    }

    val bgBrush = Brush.verticalGradient(
        listOf(MidnightNavy, DeepNavySurface, Color(0xFF0A2463))
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBrush)
    ) {
        val isWideScreen = maxWidth >= 820.dp
        val compactPhone = maxWidth < 360.dp || maxHeight < 640.dp

        if (isWideScreen) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .systemBarsPadding()
                    .imePadding()
                    .padding(horizontal = 28.dp, vertical = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(28.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AuthBrandShowcasePane(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .alpha(logoAlpha.value)
                        .scale(logoScale.value)
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    contentAlignment = Alignment.Center
                ) {
                    AuthActionCard(
                        uiState = uiState,
                        compact = false,
                        onSelectMethod = { authViewModel.selectMethod(it) },
                        onToggleRegistration = { authViewModel.setRegistrationMode(it) },
                        onGoogleSignIn = { switchAccount ->
                            authViewModel.signInWithGoogle(context, credentialManager, switchAccount)
                        },
                        onEmailSignIn = { email, password ->
                            authViewModel.signInWithEmail(email, password)
                        },
                        onEmailRegister = { name, email, password, confirm, accepted ->
                            authViewModel.registerWithEmail(name, email, password, confirm, accepted)
                        },
                        onPhoneSignIn = { dial, phone, password ->
                            authViewModel.signInWithPhone(dial, phone, password)
                        },
                        onPhoneRegister = { name, dial, phone, password, confirm, accepted ->
                            authViewModel.registerWithPhone(name, dial, phone, password, confirm, accepted)
                        },
                        onUsernameSignIn = { username, password ->
                            authViewModel.signInWithUsername(username, password)
                        },
                        onUsernameRegister = { name, username, password, confirm, accepted ->
                            authViewModel.registerWithUsername(name, username, password, confirm, accepted)
                        },
                        onForgotPassword = { prefill ->
                            forgotPasswordEmail = prefill
                            showForgotPasswordDialog = true
                        },
                        onOpenTerms = { showTermsDialog = true },
                        onOpenPrivacy = { showPrivacyDialog = true },
                        onOpenSupport = { showSupportDialog = true },
                        onClearMessages = { authViewModel.clearMessages() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 480.dp)
                            .graphicsLayer {
                                alpha = cardAlpha.value
                                translationY = cardOffsetY.value
                            }
                    )
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .systemBarsPadding()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = if (compactPhone) 14.dp else 18.dp, vertical = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 480.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(if (compactPhone) 12.dp else 16.dp)
                ) {
                    GestionProOfficialLogoCard(
                        maxHeight = if (compactPhone) 86.dp else 102.dp,
                        showGoldBorder = true,
                        animated = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .alpha(logoAlpha.value)
                            .scale(logoScale.value)
                            .testTag("auth_official_logo")
                    )

                    AuthActionCard(
                        uiState = uiState,
                        compact = compactPhone,
                        onSelectMethod = { authViewModel.selectMethod(it) },
                        onToggleRegistration = { authViewModel.setRegistrationMode(it) },
                        onGoogleSignIn = { switchAccount ->
                            authViewModel.signInWithGoogle(context, credentialManager, switchAccount)
                        },
                        onEmailSignIn = { email, password ->
                            authViewModel.signInWithEmail(email, password)
                        },
                        onEmailRegister = { name, email, password, confirm, accepted ->
                            authViewModel.registerWithEmail(name, email, password, confirm, accepted)
                        },
                        onPhoneSignIn = { dial, phone, password ->
                            authViewModel.signInWithPhone(dial, phone, password)
                        },
                        onPhoneRegister = { name, dial, phone, password, confirm, accepted ->
                            authViewModel.registerWithPhone(name, dial, phone, password, confirm, accepted)
                        },
                        onUsernameSignIn = { username, password ->
                            authViewModel.signInWithUsername(username, password)
                        },
                        onUsernameRegister = { name, username, password, confirm, accepted ->
                            authViewModel.registerWithUsername(name, username, password, confirm, accepted)
                        },
                        onForgotPassword = { prefill ->
                            forgotPasswordEmail = prefill
                            showForgotPasswordDialog = true
                        },
                        onOpenTerms = { showTermsDialog = true },
                        onOpenPrivacy = { showPrivacyDialog = true },
                        onOpenSupport = { showSupportDialog = true },
                        onClearMessages = { authViewModel.clearMessages() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                alpha = cardAlpha.value
                                translationY = cardOffsetY.value
                            }
                    )
                }
            }
        }
    }

    if (showForgotPasswordDialog) {
        ForgotPasswordDialog(
            initialEmail = forgotPasswordEmail,
            isLoading = uiState.isLoading,
            onDismiss = { showForgotPasswordDialog = false },
            onSendReset = { email ->
                authViewModel.sendPasswordReset(email)
                showForgotPasswordDialog = false
            }
        )
    }

    if (showTermsDialog) {
        LegalConsentDialog(isPrivacyPolicy = false, onDismiss = { showTermsDialog = false })
    }
    if (showPrivacyDialog) {
        LegalConsentDialog(isPrivacyPolicy = true, onDismiss = { showPrivacyDialog = false })
    }
    if (showSupportDialog) {
        AuthSupportDialog(onDismiss = { showSupportDialog = false })
    }
}

@Composable
private fun AuthBrandShowcasePane(
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 440.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            GestionProOfficialLogoCard(
                maxHeight = 122.dp,
                showGoldBorder = true,
                animated = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("auth_official_logo")
            )

            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                border = BorderStroke(1.5.dp, AfricaGold.copy(alpha = 0.75f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_onboarding_employee),
                        contentDescription = "Gestionnaire Pressing Pro",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, MidnightNavy.copy(alpha = 0.78f))
                                )
                            )
                    )
                    Text(
                        text = "La gestion professionnelle, simplement.",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = AfricaGold,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AuthActionCard(
    uiState: AuthUiState,
    compact: Boolean,
    onSelectMethod: (AuthMethod) -> Unit,
    onToggleRegistration: (Boolean) -> Unit,
    onGoogleSignIn: (switchAccount: Boolean) -> Unit,
    onEmailSignIn: (String, String) -> Unit,
    onEmailRegister: (String, String, String, String, Boolean) -> Unit,
    onPhoneSignIn: (String, String, String) -> Unit,
    onPhoneRegister: (String, String, String, String, String, Boolean) -> Unit,
    onUsernameSignIn: (String, String) -> Unit,
    onUsernameRegister: (String, String, String, String, Boolean) -> Unit,
    onForgotPassword: (String) -> Unit,
    onOpenTerms: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenSupport: () -> Unit,
    onClearMessages: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current

    var fullName by rememberSaveable { mutableStateOf("") }
    var emailInput by rememberSaveable { mutableStateOf("") }
    var usernameInput by rememberSaveable { mutableStateOf("") }
    var selectedCountryIso by rememberSaveable { mutableStateOf(AfricanDialCodes.defaultCountry.isoCode) }
    val selectedCountry = remember(selectedCountryIso) {
        AfricanDialCodes.supported.firstOrNull { it.isoCode == selectedCountryIso }
            ?: AfricanDialCodes.defaultCountry
    }
    var phoneInput by rememberSaveable { mutableStateOf("") }
    var passwordInput by rememberSaveable { mutableStateOf("") }
    var confirmPasswordInput by rememberSaveable { mutableStateOf("") }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    var confirmPasswordVisible by rememberSaveable { mutableStateOf(false) }
    var acceptedTerms by rememberSaveable { mutableStateOf(true) }
    var dialDropdownExpanded by remember { mutableStateOf(false) }

    val passwordStrength = remember(passwordInput) {
        AuthInputValidator.evaluatePassword(passwordInput)
    }

    Card(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 10.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (compact) 16.dp else 20.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Titre épuré avec transition animée
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                AnimatedContent(
                    targetState = uiState.isRegistrationMode && uiState.selectedMethod != AuthMethod.GOOGLE,
                    transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(150)) },
                    label = "auth_title"
                ) { registering ->
                    Text(
                        text = if (registering) "Créer un compte" else "Connexion",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MidnightNavy,
                        textAlign = TextAlign.Center
                    )
                }
                Text(
                    text = "Espace Pressing Pro",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF64748B),
                    textAlign = TextAlign.Center
                )
            }

            // Sélecteur de méthode épuré (4 onglets tactiles >= 48.dp)
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val compactTabs = maxWidth < 360.dp
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFF1F5F9),
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        AuthMethodTab(
                            label = "Google",
                            icon = Icons.Rounded.AccountCircle,
                            selected = uiState.selectedMethod == AuthMethod.GOOGLE,
                            compact = compactTabs,
                            onClick = { onSelectMethod(AuthMethod.GOOGLE) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("auth_tab_google")
                        )
                        AuthMethodTab(
                            label = "E-mail",
                            icon = Icons.Rounded.Email,
                            selected = uiState.selectedMethod == AuthMethod.EMAIL_PASSWORD,
                            compact = compactTabs,
                            onClick = { onSelectMethod(AuthMethod.EMAIL_PASSWORD) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("auth_tab_email")
                        )
                        AuthMethodTab(
                            label = "Tél.",
                            icon = Icons.Rounded.Phone,
                            selected = uiState.selectedMethod == AuthMethod.PHONE_PASSWORD,
                            compact = compactTabs,
                            onClick = { onSelectMethod(AuthMethod.PHONE_PASSWORD) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("auth_tab_phone")
                        )
                        AuthMethodTab(
                            label = "Login",
                            icon = Icons.Rounded.Badge,
                            selected = uiState.selectedMethod == AuthMethod.USERNAME_LOGIN,
                            compact = compactTabs,
                            onClick = { onSelectMethod(AuthMethod.USERNAME_LOGIN) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("auth_tab_username")
                        )
                    }
                }
            }

            // Messages d'erreur / information uniquement si présents
            AnimatedVisibility(visible = uiState.errorMessage != null) {
                uiState.errorMessage?.let { err ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = CrimsonContainer,
                        border = BorderStroke(1.dp, CrimsonDanger.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_error_banner")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = CrimsonDanger,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = err,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF991B1B),
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (uiState.isEmailProviderDisabled) {
                                Button(
                                    onClick = {
                                        onSelectMethod(AuthMethod.GOOGLE)
                                        onGoogleSignIn(false)
                                    },
                                    enabled = !uiState.isLoading,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = RoyalBlue,
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("auth_error_google_fallback_button")
                                ) {
                                    Icon(Icons.Rounded.AccountCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Continuer avec Google", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(visible = uiState.infoMessage != null) {
                uiState.infoMessage?.let { info ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = EmeraldContainer,
                        border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_info_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = EmeraldSuccess,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = info,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF065F46),
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Formulaire animé selon la méthode active
            AnimatedContent(
                targetState = uiState.selectedMethod,
                transitionSpec = {
                    (fadeIn(tween(240)) + slideInVertically(tween(240)) { it / 16 }) togetherWith
                        fadeOut(tween(150))
                },
                label = "auth_method_content"
            ) { method ->
                when (method) {
                    AuthMethod.GOOGLE -> {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { onGoogleSignIn(false) },
                                enabled = !uiState.isLoading,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .testTag("google_sign_in_button"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = RoyalBlue,
                                    contentColor = Color.White
                                )
                            ) {
                                if (uiState.isLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        color = Color.White,
                                        strokeWidth = 2.5.dp
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(stringResource(R.string.auth_connecting_label), fontWeight = FontWeight.Bold)
                                } else {
                                    Icon(Icons.Rounded.AccountCircle, contentDescription = null, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = stringResource(R.string.auth_google_button),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            OutlinedButton(
                                onClick = { onGoogleSignIn(true) },
                                enabled = !uiState.isLoading,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("switch_google_account_button"),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, RoyalBlue.copy(alpha = 0.4f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = RoyalBlue)
                            ) {
                                Icon(Icons.Rounded.SwitchAccount, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.auth_switch_google_account),
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    AuthMethod.EMAIL_PASSWORD -> {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AnimatedVisibility(visible = uiState.isRegistrationMode) {
                                AuthTextField(
                                    value = fullName,
                                    onValueChange = { fullName = it; onClearMessages() },
                                    label = "Nom complet",
                                    placeholder = "Ex. : Kouassi Yao",
                                    leadingIcon = Icons.Rounded.Person,
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.Words,
                                        imeAction = ImeAction.Next
                                    ),
                                    testTag = "auth_fullname_input"
                                )
                            }

                            AuthTextField(
                                value = emailInput,
                                onValueChange = { emailInput = it; onClearMessages() },
                                label = "E-mail",
                                placeholder = "contact@monpressing.ci",
                                leadingIcon = Icons.Rounded.Email,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Email,
                                    imeAction = ImeAction.Next
                                ),
                                testTag = "auth_email_input"
                            )

                            AuthPasswordField(
                                value = passwordInput,
                                onValueChange = { passwordInput = it; onClearMessages() },
                                label = "Mot de passe",
                                placeholder = "••••••••",
                                visible = passwordVisible,
                                onToggleVisibility = { passwordVisible = !passwordVisible },
                                imeAction = if (uiState.isRegistrationMode) ImeAction.Next else ImeAction.Done,
                                onDone = {
                                    focusManager.clearFocus()
                                    if (!uiState.isLoading && !uiState.isRegistrationMode) {
                                        onEmailSignIn(emailInput, passwordInput)
                                    }
                                },
                                testTag = "auth_password_input"
                            )

                            if (uiState.isRegistrationMode) {
                                PasswordStrengthBar(password = passwordInput, level = passwordStrength.level)

                                AuthPasswordField(
                                    value = confirmPasswordInput,
                                    onValueChange = { confirmPasswordInput = it; onClearMessages() },
                                    label = "Confirmer le mot de passe",
                                    placeholder = "••••••••",
                                    visible = confirmPasswordVisible,
                                    onToggleVisibility = { confirmPasswordVisible = !confirmPasswordVisible },
                                    imeAction = ImeAction.Done,
                                    onDone = {
                                        focusManager.clearFocus()
                                        if (!uiState.isLoading) {
                                            onEmailRegister(fullName, emailInput, passwordInput, confirmPasswordInput, acceptedTerms)
                                        }
                                    },
                                    testTag = "auth_confirm_password_input"
                                )

                                AuthTermsCheckbox(
                                    checked = acceptedTerms,
                                    onCheckedChange = { acceptedTerms = it }
                                )
                            } else {
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    TextButton(
                                        onClick = { onForgotPassword(emailInput) },
                                        modifier = Modifier
                                            .align(Alignment.CenterEnd)
                                            .heightIn(min = 48.dp)
                                            .testTag("auth_forgot_password_button")
                                    ) {
                                        Text(
                                            text = "Mot de passe oublié ?",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = RoyalBlue,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            AuthPrimarySubmitButton(
                                isLoading = uiState.isLoading,
                                text = if (uiState.isRegistrationMode) "Créer mon compte" else "Se connecter",
                                testTag = "auth_email_submit_button",
                                onClick = {
                                    focusManager.clearFocus()
                                    if (uiState.isRegistrationMode) {
                                        onEmailRegister(fullName, emailInput, passwordInput, confirmPasswordInput, acceptedTerms)
                                    } else {
                                        onEmailSignIn(emailInput, passwordInput)
                                    }
                                }
                            )

                            AuthModeToggleRow(
                                isRegistrationMode = uiState.isRegistrationMode,
                                onToggle = { onToggleRegistration(!uiState.isRegistrationMode) }
                            )
                        }
                    }

                    AuthMethod.PHONE_PASSWORD -> {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AnimatedVisibility(visible = uiState.isRegistrationMode) {
                                AuthTextField(
                                    value = fullName,
                                    onValueChange = { fullName = it; onClearMessages() },
                                    label = "Nom complet",
                                    placeholder = "Ex. : Aminata Koné",
                                    leadingIcon = Icons.Rounded.Person,
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.Words,
                                        imeAction = ImeAction.Next
                                    ),
                                    testTag = "auth_phone_fullname_input"
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box {
                                    Surface(
                                        onClick = { dialDropdownExpanded = true },
                                        shape = RoundedCornerShape(14.dp),
                                        color = Color(0xFFF8FAFC),
                                        border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
                                        modifier = Modifier
                                            .heightIn(min = 56.dp)
                                            .testTag("auth_dial_code_selector")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = "${selectedCountry.flagEmoji} ${selectedCountry.dialCode}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MidnightNavy
                                            )
                                            Icon(
                                                imageVector = Icons.Rounded.ArrowDropDown,
                                                contentDescription = "Indicatif pays",
                                                tint = RoyalBlue,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }

                                    DropdownMenu(
                                        expanded = dialDropdownExpanded,
                                        onDismissRequest = { dialDropdownExpanded = false }
                                    ) {
                                        AfricanDialCodes.supported.forEach { country ->
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        text = "${country.flagEmoji} ${country.countryName} (${country.dialCode})",
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = if (country.isoCode == selectedCountry.isoCode) {
                                                            FontWeight.Bold
                                                        } else {
                                                            FontWeight.Normal
                                                        }
                                                    )
                                                },
                                                onClick = {
                                                    selectedCountryIso = country.isoCode
                                                    dialDropdownExpanded = false
                                                    onClearMessages()
                                                }
                                            )
                                        }
                                    }
                                }

                                OutlinedTextField(
                                    value = phoneInput,
                                    onValueChange = { raw ->
                                        phoneInput = raw.filter { it.isDigit() || it == ' ' || it == '-' || it == '+' }
                                        onClearMessages()
                                    },
                                    label = { Text("Téléphone") },
                                    placeholder = {
                                        Text(
                                            text = selectedCountry.placeholder,
                                            color = Color(0xFF94A3B8),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Phone,
                                        imeAction = ImeAction.Next
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = authTextFieldColors(),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 56.dp)
                                        .testTag("auth_phone_input")
                                )
                            }

                            AuthPasswordField(
                                value = passwordInput,
                                onValueChange = { passwordInput = it; onClearMessages() },
                                label = "Mot de passe",
                                placeholder = "••••••••",
                                visible = passwordVisible,
                                onToggleVisibility = { passwordVisible = !passwordVisible },
                                imeAction = if (uiState.isRegistrationMode) ImeAction.Next else ImeAction.Done,
                                onDone = {
                                    focusManager.clearFocus()
                                    if (!uiState.isLoading && !uiState.isRegistrationMode) {
                                        onPhoneSignIn(selectedCountry.dialCode, phoneInput, passwordInput)
                                    }
                                },
                                testTag = "auth_phone_password_input"
                            )

                            if (uiState.isRegistrationMode) {
                                PasswordStrengthBar(password = passwordInput, level = passwordStrength.level)

                                AuthPasswordField(
                                    value = confirmPasswordInput,
                                    onValueChange = { confirmPasswordInput = it; onClearMessages() },
                                    label = "Confirmer le mot de passe",
                                    placeholder = "••••••••",
                                    visible = confirmPasswordVisible,
                                    onToggleVisibility = { confirmPasswordVisible = !confirmPasswordVisible },
                                    imeAction = ImeAction.Done,
                                    onDone = {
                                        focusManager.clearFocus()
                                        if (!uiState.isLoading) {
                                            onPhoneRegister(
                                                fullName,
                                                selectedCountry.dialCode,
                                                phoneInput,
                                                passwordInput,
                                                confirmPasswordInput,
                                                acceptedTerms
                                            )
                                        }
                                    },
                                    testTag = "auth_phone_confirm_password_input"
                                )

                                AuthTermsCheckbox(
                                    checked = acceptedTerms,
                                    onCheckedChange = { acceptedTerms = it }
                                )
                            } else {
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    TextButton(
                                        onClick = { onForgotPassword(emailInput) },
                                        modifier = Modifier
                                            .align(Alignment.CenterEnd)
                                            .heightIn(min = 48.dp)
                                            .testTag("auth_phone_forgot_password_button")
                                    ) {
                                        Text(
                                            text = "Mot de passe oublié ?",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = RoyalBlue,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            AuthPrimarySubmitButton(
                                isLoading = uiState.isLoading,
                                text = if (uiState.isRegistrationMode) "Créer mon compte" else "Se connecter",
                                testTag = "auth_phone_submit_button",
                                onClick = {
                                    focusManager.clearFocus()
                                    if (uiState.isRegistrationMode) {
                                        onPhoneRegister(
                                            fullName,
                                            selectedCountry.dialCode,
                                            phoneInput,
                                            passwordInput,
                                            confirmPasswordInput,
                                            acceptedTerms
                                        )
                                    } else {
                                        onPhoneSignIn(selectedCountry.dialCode, phoneInput, passwordInput)
                                    }
                                }
                            )

                            AuthModeToggleRow(
                                isRegistrationMode = uiState.isRegistrationMode,
                                onToggle = { onToggleRegistration(!uiState.isRegistrationMode) }
                            )
                        }
                    }

                    AuthMethod.USERNAME_LOGIN -> {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AnimatedVisibility(visible = uiState.isRegistrationMode) {
                                AuthTextField(
                                    value = fullName,
                                    onValueChange = { fullName = it; onClearMessages() },
                                    label = "Nom complet",
                                    placeholder = "Ex. : Kouassi Yao",
                                    leadingIcon = Icons.Rounded.Person,
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.Words,
                                        imeAction = ImeAction.Next
                                    ),
                                    testTag = "auth_username_fullname_input"
                                )
                            }

                            AuthTextField(
                                value = usernameInput,
                                onValueChange = { usernameInput = it.filter { c -> !c.isWhitespace() }.take(32); onClearMessages() },
                                label = "Identifiant",
                                placeholder = "ex. pressing.cocody",
                                leadingIcon = Icons.Rounded.Badge,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Ascii,
                                    imeAction = ImeAction.Next
                                ),
                                testTag = "auth_username_input"
                            )

                            AuthPasswordField(
                                value = passwordInput,
                                onValueChange = { passwordInput = it; onClearMessages() },
                                label = "Mot de passe",
                                placeholder = "••••••••",
                                visible = passwordVisible,
                                onToggleVisibility = { passwordVisible = !passwordVisible },
                                imeAction = if (uiState.isRegistrationMode) ImeAction.Next else ImeAction.Done,
                                onDone = {
                                    focusManager.clearFocus()
                                    if (!uiState.isLoading && !uiState.isRegistrationMode) {
                                        onUsernameSignIn(usernameInput, passwordInput)
                                    }
                                },
                                testTag = "auth_username_password_input"
                            )

                            if (uiState.isRegistrationMode) {
                                PasswordStrengthBar(password = passwordInput, level = passwordStrength.level)

                                AuthPasswordField(
                                    value = confirmPasswordInput,
                                    onValueChange = { confirmPasswordInput = it; onClearMessages() },
                                    label = "Confirmer le mot de passe",
                                    placeholder = "••••••••",
                                    visible = confirmPasswordVisible,
                                    onToggleVisibility = { confirmPasswordVisible = !confirmPasswordVisible },
                                    imeAction = ImeAction.Done,
                                    onDone = {
                                        focusManager.clearFocus()
                                        if (!uiState.isLoading) {
                                            onUsernameRegister(fullName, usernameInput, passwordInput, confirmPasswordInput, acceptedTerms)
                                        }
                                    },
                                    testTag = "auth_username_confirm_input"
                                )

                                AuthTermsCheckbox(
                                    checked = acceptedTerms,
                                    onCheckedChange = { acceptedTerms = it }
                                )
                            }

                            AuthPrimarySubmitButton(
                                isLoading = uiState.isLoading,
                                text = if (uiState.isRegistrationMode) "Créer mon compte" else "Se connecter",
                                testTag = "auth_username_submit_button",
                                onClick = {
                                    focusManager.clearFocus()
                                    if (uiState.isRegistrationMode) {
                                        onUsernameRegister(fullName, usernameInput, passwordInput, confirmPasswordInput, acceptedTerms)
                                    } else {
                                        onUsernameSignIn(usernameInput, passwordInput)
                                    }
                                }
                            )

                            AuthModeToggleRow(
                                isRegistrationMode = uiState.isRegistrationMode,
                                onToggle = { onToggleRegistration(!uiState.isRegistrationMode) }
                            )
                        }
                    }
                }
            }

            // Liens légaux et assistance discrets
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onOpenTerms,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("CGU", style = MaterialTheme.typography.labelSmall, color = Color(0xFF64748B), fontWeight = FontWeight.SemiBold)
                }
                Text("·", color = Color(0xFFCBD5E1))
                TextButton(
                    onClick = onOpenPrivacy,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Confidentialité", style = MaterialTheme.typography.labelSmall, color = Color(0xFF64748B), fontWeight = FontWeight.SemiBold)
                }
                Text("·", color = Color(0xFFCBD5E1))
                TextButton(
                    onClick = onOpenSupport,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("auth_contact_support_button")
                ) {
                    Text("Aide", style = MaterialTheme.typography.labelSmall, color = RoyalBlue, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun AuthPrimarySubmitButton(
    isLoading: Boolean,
    text: String,
    testTag: String,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        enabled = !isLoading,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .testTag(testTag),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = RoyalBlue,
            contentColor = Color.White
        )
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = Color.White,
                strokeWidth = 2.5.dp
            )
            Spacer(Modifier.width(10.dp))
            Text(stringResource(R.string.auth_connecting_label), fontWeight = FontWeight.Bold)
        } else {
            Text(
                text = text,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.width(8.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun AuthMethodTab(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    compact: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) RoyalBlue else Color.Transparent,
        animationSpec = tween(200),
        label = "tab_bg_$label"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) Color.White else MidnightNavy,
        animationSpec = tween(200),
        label = "tab_fg_$label"
    )

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = bgColor,
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        if (compact) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (selected) Color.White else RoyalBlueDark,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = contentColor,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) Color.White else RoyalBlueDark,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = contentColor,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun authTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = RoyalBlue,
    unfocusedBorderColor = Color(0xFFCBD5E1),
    focusedTextColor = MidnightNavy,
    unfocusedTextColor = MidnightNavy,
    focusedLabelColor = RoyalBlue,
    unfocusedLabelColor = Color(0xFF475569),
    focusedContainerColor = Color(0xFFF8FAFC),
    unfocusedContainerColor = Color(0xFFF8FAFC)
)

@Composable
private fun AuthTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    leadingIcon: ImageVector,
    keyboardOptions: KeyboardOptions,
    testTag: String
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = { Text(placeholder, color = Color(0xFF94A3B8)) },
        leadingIcon = { Icon(leadingIcon, contentDescription = null, tint = RoyalBlue) },
        singleLine = true,
        keyboardOptions = keyboardOptions,
        shape = RoundedCornerShape(14.dp),
        colors = authTextFieldColors(),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .testTag(testTag)
    )
}

@Composable
private fun AuthPasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    visible: Boolean,
    onToggleVisibility: () -> Unit,
    imeAction: ImeAction,
    onDone: () -> Unit,
    testTag: String
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = { Text(placeholder, color = Color(0xFF94A3B8)) },
        leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null, tint = RoyalBlue) },
        trailingIcon = {
            IconButton(
                onClick = onToggleVisibility,
                modifier = Modifier.testTag("${testTag}_toggle_visibility")
            ) {
                Icon(
                    imageVector = if (visible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                    contentDescription = if (visible) "Masquer" else "Afficher",
                    tint = Color(0xFF475569)
                )
            }
        },
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Password,
            imeAction = imeAction
        ),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        shape = RoundedCornerShape(14.dp),
        colors = authTextFieldColors(),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .testTag(testTag)
    )
}

@Composable
private fun PasswordStrengthBar(
    password: String,
    level: PasswordStrengthLevel
) {
    if (password.isEmpty()) return
    val activeSegments = when (level) {
        PasswordStrengthLevel.WEAK -> 1
        PasswordStrengthLevel.MEDIUM -> 2
        PasswordStrengthLevel.STRONG, PasswordStrengthLevel.VERY_STRONG -> 3
    }
    val color = when (level) {
        PasswordStrengthLevel.WEAK -> CrimsonDanger
        PasswordStrengthLevel.MEDIUM -> AmberWarning
        PasswordStrengthLevel.STRONG, PasswordStrengthLevel.VERY_STRONG -> EmeraldSuccess
    }
    val strengthLabelFr = when (level) {
        PasswordStrengthLevel.WEAK -> "Faible"
        PasswordStrengthLevel.MEDIUM -> "Moyen"
        PasswordStrengthLevel.STRONG -> "Fort"
        PasswordStrengthLevel.VERY_STRONG -> "Très fort"
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            repeat(3) { idx ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(if (idx < activeSegments) color else Color(0xFFE2E8F0))
                )
            }
        }
        Text(
            text = strengthLabelFr,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun AuthTermsCheckbox(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable { onCheckedChange(!checked) },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = CheckboxDefaults.colors(checkedColor = RoyalBlue)
        )
        Text(
            text = "J'accepte les CGU et la Politique de confidentialité",
            style = MaterialTheme.typography.bodySmall,
            color = Color(0xFF334155),
            softWrap = true
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AuthModeToggleRow(
    isRegistrationMode: Boolean,
    onToggle: () -> Unit
) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = if (isRegistrationMode) "Déjà un compte ?" else "Pas encore de compte ?",
            style = MaterialTheme.typography.bodySmall,
            color = Color(0xFF475569),
            modifier = Modifier.align(Alignment.CenterVertically)
        )
        TextButton(
            onClick = onToggle,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("auth_toggle_mode_button")
        ) {
            Text(
                text = if (isRegistrationMode) "Se connecter" else "Créer un compte",
                style = MaterialTheme.typography.labelLarge,
                color = RoyalBlue,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun ForgotPasswordDialog(
    initialEmail: String,
    isLoading: Boolean,
    onDismiss: () -> Unit,
    onSendReset: (String) -> Unit
) {
    var resetEmail by rememberSaveable(initialEmail) { mutableStateOf(initialEmail) }
    var localError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Mot de passe oublié",
                fontWeight = FontWeight.Bold,
                color = MidnightNavy
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Entrez votre e-mail pour recevoir un lien de réinitialisation.",
                    style = MaterialTheme.typography.bodyMedium,
                    softWrap = true
                )
                OutlinedTextField(
                    value = resetEmail,
                    onValueChange = {
                        resetEmail = it
                        localError = null
                    },
                    label = { Text("E-mail") },
                    placeholder = { Text("contact@monpressing.ci") },
                    singleLine = true,
                    isError = localError != null,
                    supportingText = localError?.let { msg -> { Text(msg) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .testTag("forgot_password_email_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val err = AuthInputValidator.validateEmail(resetEmail)
                    if (err != null) {
                        localError = err
                    } else {
                        onSendReset(resetEmail)
                    }
                },
                enabled = !isLoading,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("forgot_password_confirm_button")
            ) {
                Text("Envoyer", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Annuler")
            }
        }
    )
}
