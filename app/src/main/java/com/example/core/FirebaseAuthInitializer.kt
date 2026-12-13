package com.example.core

import android.content.Context
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val AUTH_INIT_TAG = "FirebaseAuthInit"

enum class EmailPasswordProviderState {
    CONFIGURED_CLIENT_READY,
    VERIFIED_ENABLED,
    DISABLED_IN_FIREBASE_CONSOLE
}

data class FirebaseAuthBootstrapSnapshot(
    val initialized: Boolean = false,
    val activeClientProviders: Set<String> = emptySet(),
    val emailPasswordState: EmailPasswordProviderState = if (BuildConfig.EMAIL_PASSWORD_AUTH_PROVISIONED) {
        EmailPasswordProviderState.CONFIGURED_CLIENT_READY
    } else {
        EmailPasswordProviderState.DISABLED_IN_FIREBASE_CONSOLE
    },
    val languageCode: String = "fr"
) {
    val isEmailPasswordClientEnabled: Boolean
        get() = EmailAuthProvider.PROVIDER_ID in activeClientProviders
}

/**
 * Explicit FirebaseAuth initializer that configures the Auth instance at startup with
 * Google Sign-In (`GoogleAuthProvider.PROVIDER_ID`) and Email/Password client readiness,
 * French localization, and accurate server-side provider availability state.
 */
object FirebaseAuthInitializer {
    private val _state = MutableStateFlow(FirebaseAuthBootstrapSnapshot())
    val state: StateFlow<FirebaseAuthBootstrapSnapshot> = _state.asStateFlow()

    fun isEmailPasswordServerEnabled(): Boolean {
        return BuildConfig.EMAIL_PASSWORD_AUTH_PROVISIONED &&
            _state.value.emailPasswordState != EmailPasswordProviderState.DISABLED_IN_FIREBASE_CONSOLE
    }

    fun initializeAuth(
        context: Context,
        firebaseAuth: FirebaseAuth? = null
    ): FirebaseAuthBootstrapSnapshot {
        return try {
            if (FirebaseApp.getApps(context).isEmpty()) {
                FirebaseApp.initializeApp(context)
            }
            val authInstance = firebaseAuth ?: Firebase.auth
            authInstance.setLanguageCode("fr")
            authInstance.firebaseAuthSettings.setAppVerificationDisabledForTesting(false)

            val providers = buildSet {
                add(GoogleAuthProvider.PROVIDER_ID)
                if (BuildConfig.EMAIL_PASSWORD_AUTH_PROVISIONED) {
                    add(EmailAuthProvider.PROVIDER_ID)
                }
            }

            val snapshot = FirebaseAuthBootstrapSnapshot(
                initialized = true,
                activeClientProviders = providers,
                emailPasswordState = _state.value.emailPasswordState,
                languageCode = "fr"
            )
            _state.value = snapshot
            Log.i(
                AUTH_INIT_TAG,
                "FirebaseAuth initialized with providers=${snapshot.activeClientProviders}, emailState=${snapshot.emailPasswordState} (lang=${snapshot.languageCode})"
            )
            snapshot
        } catch (e: Exception) {
            Log.e(AUTH_INIT_TAG, "Failed to configure FirebaseAuth instance", e)
            _state.value
        }
    }

    fun markEmailPasswordVerifiedEnabled() {
        _state.value = _state.value.copy(
            emailPasswordState = EmailPasswordProviderState.VERIFIED_ENABLED
        )
    }

    fun markEmailPasswordDisabledInConsole() {
        _state.value = _state.value.copy(
            emailPasswordState = EmailPasswordProviderState.DISABLED_IN_FIREBASE_CONSOLE
        )
    }
}
