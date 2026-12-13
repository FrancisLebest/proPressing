package com.example.ui.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.AccessPermission
import com.example.data.ActiveRoleSession
import com.example.data.AdminBootstrap
import com.example.data.AdminBootstrapCredentialSource
import com.example.data.AdminRecordBootstrapResult
import com.example.data.AuthUserProfile
import com.example.data.BuildConfigAdminCredentialSource
import com.example.data.PlatformSuperAdminConfig
import com.example.data.SystemRoleTier
import com.example.data.WorkspaceRole
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val ADMIN_VM_TAG = "AdminViewModel"

data class AdminAuthorizationUiState(
    val isCheckingStartup: Boolean = false,
    val isAuthenticated: Boolean = false,
    val userUid: String = "",
    val userEmail: String = "",
    val roleTier: SystemRoleTier = SystemRoleTier.PRESSING_MANAGER,
    val workspaceRole: WorkspaceRole = WorkspaceRole.CAISSIER,
    val isSuperAdmin: Boolean = false,
    val isDirector: Boolean = false,
    val canDelegateRoles: Boolean = false,
    val canConfigureDeliverySlots: Boolean = false,
    val canManageBilling: Boolean = false,
    val allowClientAdminBootstrap: Boolean = BuildConfig.ALLOW_CLIENT_ADMIN_BOOTSTRAP,
    val bootstrapResult: AdminRecordBootstrapResult? = null,
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

/**
 * ViewModel centralisant :
 * 1. La gouvernance des états d'autorisation RBAC/ABAC de l'utilisateur courant.
 * 2. L'exécution sécurisée au démarrage de [AdminBootstrap.ensureAdminExists] pour
 *    `lebest2london@gmail.com`, strictement restreinte aux builds debug via
 *    [BuildConfig.ALLOW_CLIENT_ADMIN_BOOTSTRAP].
 */
class AdminViewModel : ViewModel() {

    private val _authzState = MutableStateFlow(AdminAuthorizationUiState())
    val authzState: StateFlow<AdminAuthorizationUiState> = _authzState.asStateFlow()

    @Volatile
    private var startupBootstrapAttempted: Boolean = false

    fun syncAuthorizationState(
        userProfile: AuthUserProfile?,
        activeRoleSession: ActiveRoleSession?
    ) {
        if (userProfile == null) {
            _authzState.update {
                it.copy(
                    isAuthenticated = false,
                    userUid = "",
                    userEmail = "",
                    roleTier = SystemRoleTier.CLIENT_PORTAL,
                    workspaceRole = WorkspaceRole.CAISSIER,
                    isSuperAdmin = false,
                    isDirector = false,
                    canDelegateRoles = false,
                    canConfigureDeliverySlots = false,
                    canManageBilling = false
                )
            }
            return
        }

        val isSuper = PlatformSuperAdminConfig.isPlatformSuperAdminEmail(userProfile.email)
        val effectiveRole = activeRoleSession?.role
            ?: if (isSuper) WorkspaceRole.DIRECTEUR else WorkspaceRole.CAISSIER
        val isDirector = isSuper || effectiveRole == WorkspaceRole.DIRECTEUR
        val tier = when {
            isSuper -> SystemRoleTier.SUPER_ADMIN
            activeRoleSession != null -> SystemRoleTier.fromSession(activeRoleSession)
            else -> SystemRoleTier.PRESSING_ADMIN
        }
        val canDelegate = isSuper ||
            effectiveRole == WorkspaceRole.DIRECTEUR ||
            activeRoleSession?.has(AccessPermission.EDIT_PRIVILEGE_MATRIX) == true ||
            activeRoleSession?.has(AccessPermission.MANAGE_USERS_AND_ROLES) == true
        val canConfigureSlots = isSuper ||
            effectiveRole == WorkspaceRole.DIRECTEUR ||
            activeRoleSession?.has(AccessPermission.MANAGE_DELIVERY_RUNS) == true

        _authzState.update {
            it.copy(
                isAuthenticated = true,
                userUid = userProfile.uid,
                userEmail = userProfile.email,
                roleTier = tier,
                workspaceRole = effectiveRole,
                isSuperAdmin = isSuper,
                isDirector = isDirector,
                canDelegateRoles = canDelegate,
                canConfigureDeliverySlots = canConfigureSlots,
                canManageBilling = isDirector || activeRoleSession?.has(AccessPermission.CONFIGURE_PRINTER_AND_AGENCY) == true,
                errorMessage = null
            )
        }
    }

    /**
     * Triggers `AdminBootstrap.ensureAdminExists` during app startup cleanly.
     * In production builds (`allowClientBootstrap == false`), immediately returns
     * [AdminRecordBootstrapResult.SkippedInProductionBuild] without issuing writes.
     */
    fun ensureAdminExists(
        context: Context,
        forceRecheck: Boolean = false,
        allowClientBootstrap: Boolean = BuildConfig.ALLOW_CLIENT_ADMIN_BOOTSTRAP,
        credentialSource: AdminBootstrapCredentialSource = BuildConfigAdminCredentialSource
    ) {
        if (!allowClientBootstrap) {
            _authzState.update {
                it.copy(
                    isCheckingStartup = false,
                    allowClientAdminBootstrap = false,
                    bootstrapResult = AdminRecordBootstrapResult.SkippedInProductionBuild
                )
            }
            return
        }

        if (startupBootstrapAttempted && !forceRecheck) return
        startupBootstrapAttempted = true

        viewModelScope.launch {
            _authzState.update { it.copy(isCheckingStartup = true, errorMessage = null) }
            try {
                val result = AdminBootstrap.ensureAdminExists(
                    context = context.applicationContext,
                    allowClientBootstrap = allowClientBootstrap,
                    credentialSource = credentialSource
                )
                val statusMsg = when (result) {
                    is AdminRecordBootstrapResult.Created ->
                        "Compte Super-Admin ${result.email} initialisé dans Firestore (${result.documentId})."
                    is AdminRecordBootstrapResult.AlreadyExists ->
                        "Super-Admin ${result.email} vérifié dans Firestore."
                    AdminRecordBootstrapResult.SkippedInProductionBuild ->
                        "Initialisation client désactivée en mode production."
                    AdminRecordBootstrapResult.SkippedUnauthorizedSession ->
                        null
                    AdminRecordBootstrapResult.SkippedMissingDebugCredentials ->
                        null
                    is AdminRecordBootstrapResult.ProviderDisabledInConsole ->
                        result.detail
                    is AdminRecordBootstrapResult.Error ->
                        result.message
                }
                _authzState.update {
                    it.copy(
                        isCheckingStartup = false,
                        bootstrapResult = result,
                        statusMessage = statusMsg,
                        errorMessage = (result as? AdminRecordBootstrapResult.Error)?.message
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(ADMIN_VM_TAG, "ensureAdminExists failed on startup", e)
                _authzState.update {
                    it.copy(
                        isCheckingStartup = false,
                        bootstrapResult = AdminRecordBootstrapResult.Error(
                            e.localizedMessage ?: "Échec de la vérification Super-Admin au démarrage."
                        ),
                        errorMessage = e.localizedMessage
                    )
                }
            }
        }
    }

    /**
     * Pure helper for unit tests validating startup/authorization capability resolution.
     */
    fun evaluateBootstrapPolicy(
        allowClientBootstrap: Boolean = BuildConfig.ALLOW_CLIENT_ADMIN_BOOTSTRAP,
        email: String?,
        uid: String?
    ): AdminRecordBootstrapResult? = AdminBootstrap.evaluatePreFlightGuard(
        allowClientBootstrap = allowClientBootstrap,
        currentUserUid = uid,
        currentUserEmail = email
    )
}
