package com.example.ui.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import java.util.Calendar
import com.example.core.CashCloseSummary
import com.example.core.NetworkConnectivityObserver
import com.example.core.PressingNotificationManager
import com.example.core.formatMoney
import com.example.core.nowFormatted
import com.example.data.AccessPermission
import com.example.data.AccountingEntry
import com.example.data.ActiveRoleSession
import com.example.data.AdminBootstrap
import com.example.data.AdminProvisioningManager
import com.example.data.AiRepository
import com.example.data.AuditLogRecord
import com.example.data.ClaimRecord
import com.example.data.ClientRecord
import com.example.data.CompanyConfig
import com.example.data.DefaultCatalogTemplates
import com.example.data.EmployeeRecord
import com.example.data.PlatformSuperAdminConfig
import com.example.data.FcmTokenRecord
import com.example.data.GarmentAiAnalysis
import com.example.data.GarmentWorkshopStatus
import com.example.data.OrderGarmentItem
import com.example.data.OrderPriority
import com.example.data.OrderStatus
import com.example.data.PaymentMethod
import com.example.data.PressingOrder
import com.example.data.PressingRepository
import com.example.data.PushNotificationRecord
import com.example.data.RoleAuditEvent
import com.example.data.RolePermissionMatrix
import com.example.data.RoleSessionResolver
import com.example.data.ServiceItem
import com.example.data.StockItem
import com.example.data.AgentDelegation
import com.example.data.ApprovalRequestRecord
import com.example.data.ApprovalStatus
import com.example.data.AuthorizationDecision
import com.example.data.AuthorizationEngine
import com.example.data.DelegationPolicyValidator
import com.example.data.DeliveryBooking
import com.example.data.DeliveryBookingStatus
import com.example.data.DeliverySlot
import com.example.data.DeliverySlotAvailability
import com.example.data.GeniusPayCheckoutSession
import com.example.data.GeniusPayRepository
import com.example.data.GeniusPayRuntimeConfig
import com.example.data.ManagerAccessPolicy
import com.example.data.SensitiveOperationType
import com.example.data.SubscriptionPaymentRecord
import com.example.data.SubscriptionPaymentStatus
import com.example.data.SubscriptionPlan
import com.example.data.SupportAccessSession
import com.example.data.TenantDataScoper
import com.example.data.TrackingTokenGenerator
import com.example.data.WorkspaceRole
import com.example.data.local.OfflineOrderEntity
import com.example.data.local.OfflineSyncRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val VM_TAG = "PressingViewModel"
private const val STOP_TIMEOUT_MS = 5_000L

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface AiStreamState {
    data object Idle : AiStreamState
    data object Loading : AiStreamState
    data class Streaming(val text: String) : AiStreamState
    data class Success(val text: String) : AiStreamState
    data class Error(val message: String) : AiStreamState
}

sealed interface GarmentVisionState {
    data object Idle : GarmentVisionState
    data object Loading : GarmentVisionState
    data class Success(val analysis: GarmentAiAnalysis) : GarmentVisionState
    data class Error(val message: String) : GarmentVisionState
}

sealed interface GeniusPayUiState {
    data object Idle : GeniusPayUiState
    data object CreatingCheckout : GeniusPayUiState
    data class CheckoutReady(val session: GeniusPayCheckoutSession) : GeniusPayUiState
    data class Verifying(val reference: String) : GeniusPayUiState
    data class Paid(
        val reference: String,
        val plan: SubscriptionPlan,
        val billingCycle: String,
        val amountFcfa: Long
    ) : GeniusPayUiState
    data class Error(val message: String) : GeniusPayUiState
}

class PressingViewModel(
    private val repository: PressingRepository,
    private val aiRepository: AiRepository,
    val currentUserId: String,
    val currentUserEmail: String = "",
    val currentUserPhone: String = "",
    val currentUserName: String = "",
    private val appContext: Context? = null,
    private val offlineSyncRepository: OfflineSyncRepository? = null,
    private val connectivityObserver: NetworkConnectivityObserver? = null,
    private val geniusPayRepository: GeniusPayRepository = GeniusPayRepository()
) : ViewModel() {

    private val safeUserDisplayName: String = sanitizeOperatorName(currentUserName, fallback = "")

    private fun sanitizeOperatorName(raw: String, fallback: String = "Utilisateur"): String {
        val cleaned = raw.trim()
        if (cleaned.isBlank()) return fallback
        if (cleaned == currentUserId) return fallback
        if (cleaned.startsWith("tel.", ignoreCase = true) && cleaned.endsWith("@pressingpro.africa", ignoreCase = true)) {
            return fallback
        }
        return cleaned.take(80)
    }

    private fun sanitizeErrorMessage(error: Throwable, fallback: String): String {
        val raw = error.localizedMessage?.trim().orEmpty()
        if (raw.isBlank()) return fallback
        val containsTechnicalLeak = raw.contains(currentUserId, ignoreCase = true) ||
            raw.contains("users/", ignoreCase = true) ||
            raw.contains("PERMISSION_DENIED", ignoreCase = true) ||
            raw.contains("UNAVAILABLE", ignoreCase = true) ||
            raw.contains("Firebase", ignoreCase = true) ||
            raw.contains("pressingpro.africa", ignoreCase = true)
        return if (containsTechnicalLeak) fallback else raw
    }

    private fun <T> Flow<T>.toUiState(label: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                val rootError = fsError ?: error
                Log.w(VM_TAG, "Error observing $label", rootError)
                emit(
                    UiState.Error(
                        sanitizeErrorMessage(
                            rootError,
                            "Erreur de synchronisation ($label). Vérifiez votre connexion."
                        )
                    )
                )
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    val companyState: StateFlow<UiState<CompanyConfig?>> =
        repository.observeCompanyConfig(currentUserId).toUiState("entreprise")

    val servicesState: StateFlow<UiState<List<ServiceItem>>> =
        repository.observeServices(currentUserId).toUiState("services")

    val clientsState: StateFlow<UiState<List<ClientRecord>>> =
        repository.observeClients(currentUserId).toUiState("clients")

    // --- ROOM OFFLINE CACHE & NETWORK CONNECTIVITY ---
    val isOnline: StateFlow<Boolean> =
        (connectivityObserver?.observeOnlineStatus() ?: flowOf(true))
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = connectivityObserver?.isCurrentlyOnline() ?: true
            )

    val pendingOfflineOrders: StateFlow<List<OfflineOrderEntity>> =
        (offlineSyncRepository?.observePendingOrders(currentUserId) ?: flowOf(emptyList()))
            .catch { emit(emptyList()) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = emptyList()
            )

    private val _isSyncingOffline = MutableStateFlow(false)
    val isSyncingOffline: StateFlow<Boolean> = _isSyncingOffline.asStateFlow()

    // --- FCM PUSH NOTIFICATIONS STATE ---
    private val _fcmTopics = MutableStateFlow<List<String>>(emptyList())
    val fcmTopics: StateFlow<List<String>> = _fcmTopics.asStateFlow()

    val pushNotificationsState: StateFlow<List<PushNotificationRecord>> =
        repository.observePushNotifications(currentUserId)
            .catch { emit(emptyList()) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = emptyList()
            )

    private val remoteOrdersState: StateFlow<UiState<List<PressingOrder>>> =
        repository.observeOrders(currentUserId).toUiState("commandes")

    /** Merges cloud Firestore orders with locally cached Room pending orders so cashiers see them immediately offline. */
    val ordersState: StateFlow<UiState<List<PressingOrder>>> =
        combine(remoteOrdersState, pendingOfflineOrders) { remoteUi, localPending ->
            val localAsOrders = localPending.map { it.toPressingOrder() }
            when (remoteUi) {
                is UiState.Success -> {
                    val remoteNumbers = remoteUi.data.map { it.orderNumber }.toSet()
                    val uniqueLocal = localAsOrders.filter { it.orderNumber !in remoteNumbers }
                    UiState.Success(uniqueLocal + remoteUi.data)
                }
                is UiState.Error -> {
                    if (localAsOrders.isNotEmpty()) UiState.Success(localAsOrders) else remoteUi
                }
                UiState.Loading -> {
                    if (localAsOrders.isNotEmpty()) UiState.Success(localAsOrders) else UiState.Loading
                }
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    val transactionsState: StateFlow<UiState<List<AccountingEntry>>> =
        repository.observeTransactions(currentUserId).toUiState("comptabilité")

    val stocksState: StateFlow<UiState<List<StockItem>>> =
        repository.observeStocks(currentUserId).toUiState("stocks")

    val employeesState: StateFlow<UiState<List<EmployeeRecord>>> =
        repository.observeEmployees(currentUserId).toUiState("personnel")

    val claimsState: StateFlow<UiState<List<ClaimRecord>>> =
        repository.observeClaims(currentUserId).toUiState("réclamations")

    val managerPoliciesState: StateFlow<List<ManagerAccessPolicy>> =
        repository.observeManagerPolicies(currentUserId)
            .catch { emit(emptyList()) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = emptyList()
            )

    val approvalRequestsState: StateFlow<List<ApprovalRequestRecord>> =
        repository.observeApprovalRequests(currentUserId)
            .catch { emit(emptyList()) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = emptyList()
            )

    val deliverySlotsState: StateFlow<List<DeliverySlot>> =
        repository.observeDeliverySlots(currentUserId)
            .catch { emit(emptyList()) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = emptyList()
            )

    val deliveryBookingsState: StateFlow<List<DeliveryBooking>> =
        repository.observeDeliveryBookings(currentUserId)
            .catch { emit(emptyList()) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = emptyList()
            )

    val agentDelegationsState: StateFlow<List<AgentDelegation>> =
        repository.observeAgentDelegations(currentUserId)
            .catch { emit(emptyList()) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = emptyList()
            )

    private val _supportSession = MutableStateFlow<SupportAccessSession?>(null)
    val supportSession: StateFlow<SupportAccessSession?> = _supportSession.asStateFlow()

    val subscriptionPaymentsState: StateFlow<List<SubscriptionPaymentRecord>> =
        repository.observeSubscriptionPayments(currentUserId)
            .catch { emit(emptyList()) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = emptyList()
            )

    private val _geniusPayState = MutableStateFlow<GeniusPayUiState>(GeniusPayUiState.Idle)
    val geniusPayState: StateFlow<GeniusPayUiState> = _geniusPayState.asStateFlow()

    val geniusPayRuntimeConfig: GeniusPayRuntimeConfig
        get() = geniusPayRepository.currentConfig()

    private val _rolePermissionsMap = MutableStateFlow(loadPersistedRoleMatrix())
    val rolePermissionsMap: StateFlow<Map<WorkspaceRole, Set<AccessPermission>>> =
        _rolePermissionsMap.asStateFlow()

    private fun loadPersistedRoleMatrix(): Map<WorkspaceRole, Set<AccessPermission>> {
        val defaults = WorkspaceRole.entries.associateWith { RolePermissionMatrix.defaultPermissionsFor(it) }
        val prefs = appContext?.getSharedPreferences("pressing_rbac_matrix_${currentUserId.take(40)}", Context.MODE_PRIVATE)
            ?: return defaults
        return WorkspaceRole.entries.associateWith { role ->
            val raw = prefs.getString("role_${role.name}", null)
            if (raw == null) {
                defaults[role].orEmpty()
            } else if (raw.isBlank()) {
                emptySet()
            } else {
                raw.split(",")
                    .mapNotNull { token -> AccessPermission.entries.firstOrNull { it.name == token.trim() } }
                    .toSet()
            }
        }
    }

    private fun persistRoleMatrix(matrix: Map<WorkspaceRole, Set<AccessPermission>>) {
        val prefs = appContext?.getSharedPreferences("pressing_rbac_matrix_${currentUserId.take(40)}", Context.MODE_PRIVATE)
            ?: return
        val editor = prefs.edit()
        matrix.forEach { (role, perms) ->
            editor.putString("role_${role.name}", perms.joinToString(",") { it.name })
        }
        editor.apply()
    }

    private val _activeRoleSession = MutableStateFlow(
        ActiveRoleSession(
            role = WorkspaceRole.DIRECTEUR,
            operatorName = sanitizeOperatorName(currentUserName, "Directeur Général"),
            isolatedAgency = null,
            permissions = RolePermissionMatrix.defaultPermissionsFor(WorkspaceRole.DIRECTEUR)
        )
    )
    val activeRoleSession: StateFlow<ActiveRoleSession> = _activeRoleSession.asStateFlow()

    val activeManagerPolicy: StateFlow<ManagerAccessPolicy?> = combine(
        activeRoleSession,
        managerPoliciesState,
        employeesState
    ) { session, policies, empUi ->
        val staff = (empUi as? UiState.Success)?.data.orEmpty()
        AuthorizationEngine.resolvePolicyForSession(session, policies, staff)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = null
    )

    private val _localAuditLog = MutableStateFlow(
        listOf(
            RoleAuditEvent(
                timestampLabel = nowFormatted(),
                actor = sanitizeOperatorName(currentUserName, "Directeur Général"),
                roleLabel = WorkspaceRole.DIRECTEUR.shortTitleFr,
                scopeLabel = "Multi-agences",
                action = "Ouverture de session sécurisée",
                allowed = true
            )
        )
    )

    private val remoteAuditLogsState: StateFlow<List<RoleAuditEvent>> =
        repository.observeAuditLogs(currentUserId)
            .map { records ->
                records.map { rec ->
                    val ts = rec.createdAt?.toDate()?.let {
                        java.text.SimpleDateFormat("dd/MM HH:mm", java.util.Locale.FRANCE).format(it)
                    } ?: nowFormatted()
                    RoleAuditEvent(
                        timestampLabel = ts,
                        actor = rec.actor.ifBlank { "Utilisateur" },
                        roleLabel = rec.roleLabel.ifBlank { "Opérateur" },
                        scopeLabel = rec.scopeLabel.ifBlank { "Agence" },
                        action = rec.action,
                        allowed = rec.allowed
                    )
                }
            }
            .catch { emit(emptyList()) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = emptyList()
            )

    val auditLog: StateFlow<List<RoleAuditEvent>> = combine(_localAuditLog, remoteAuditLogsState) { local, remote ->
        (local + remote)
            .distinctBy { "${it.actor}|${it.action}|${it.allowed}" }
            .take(50)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = _localAuditLog.value
    )

    init {
        // 1. Immediate one-shot profile lookup right after login so role & agency bind immediately
        viewModelScope.launch {
            repository.fetchUserRoleContext(currentUserId).onSuccess { (company, staff) ->
                val resolved = RoleSessionResolver.resolveForUser(
                    userEmail = currentUserEmail,
                    userPhone = currentUserPhone,
                    userDisplayName = safeUserDisplayName,
                    company = company,
                    employees = staff,
                    rolePermissionsMap = _rolePermissionsMap.value,
                    managerPolicies = managerPoliciesState.value,
                    agentDelegations = agentDelegationsState.value
                )
                applyResolvedSession(resolved)
            }
        }

        // 2. Continuous real-time synchronization of company, staff roster, role matrix, manager policies & delegations
        viewModelScope.launch {
            combine(
                companyState,
                employeesState,
                _rolePermissionsMap,
                managerPoliciesState,
                agentDelegationsState
            ) { compUi, empUi, permsMap, policies, delegations ->
                val company = (compUi as? UiState.Success)?.data
                val staff = (empUi as? UiState.Success)?.data.orEmpty()
                RoleSessionResolver.resolveForUser(
                    userEmail = currentUserEmail,
                    userPhone = currentUserPhone,
                    userDisplayName = safeUserDisplayName,
                    company = company,
                    employees = staff,
                    rolePermissionsMap = permsMap,
                    managerPolicies = policies,
                    agentDelegations = delegations
                )
            }.collect { resolved ->
                applyResolvedSession(resolved)
            }
        }

        // 3. Automatic Room -> Firestore synchronization as soon as internet connectivity returns
        if (offlineSyncRepository != null) {
            viewModelScope.launch {
                combine(isOnline, pendingOfflineOrders) { online, pending -> online to pending.size }
                    .collect { (online, pendingCount) ->
                        if (online && pendingCount > 0 && !_isSyncingOffline.value) {
                            syncPendingOfflineOrders(autoTriggered = true)
                        }
                    }
            }
        }
    }

    private var lastRegisteredFcmKey: String = ""

    private fun applyResolvedSession(resolved: ActiveRoleSession) {
        val cleanResolved = resolved.copy(
            operatorName = sanitizeOperatorName(resolved.operatorName, resolved.role.labelFr)
        )
        val previous = _activeRoleSession.value
        _activeRoleSession.value = cleanResolved
        if (previous.role != cleanResolved.role || previous.isolatedAgency != cleanResolved.isolatedAgency) {
            recordAudit(
                "Profil rattaché automatiquement : ${cleanResolved.role.labelFr} (${cleanResolved.isolatedAgency ?: "Multi-agences"})",
                allowed = true
            )
        }
        // Register FCM device token & role/agency topics once per resolved role+agency
        val fcmKey = "${cleanResolved.role.name}|${cleanResolved.isolatedAgency.orEmpty()}"
        if (appContext != null && fcmKey != lastRegisteredFcmKey) {
            lastRegisteredFcmKey = fcmKey
            PressingNotificationManager.registerFcmTokenAndTopics(
                context = appContext,
                role = cleanResolved.role,
                agencyName = cleanResolved.isolatedAgency
            ) { token, topics ->
                _fcmTopics.value = topics
                viewModelScope.launch {
                    repository.saveFcmToken(
                        currentUserId,
                        FcmTokenRecord(
                            token = token,
                            role = cleanResolved.role.name,
                            agencyName = cleanResolved.isolatedAgency.orEmpty(),
                            topics = topics
                        )
                    )
                }
            }
        }
    }

    fun syncPendingOfflineOrders(autoTriggered: Boolean = false) {
        val syncRepo = offlineSyncRepository ?: return
        if (_isSyncingOffline.value) return
        if (connectivityObserver != null && !connectivityObserver.isCurrentlyOnline()) {
            if (!autoTriggered) {
                _feedbackMessage.value = "Toujours hors-ligne : les commandes restent sécurisées dans le cache Room."
            }
            return
        }
        viewModelScope.launch {
            _isSyncingOffline.value = true
            val batch = runCatching { syncRepo.syncPendingOrders(currentUserId) }
                .getOrDefault(com.example.data.local.OfflineSyncBatchResult())
            _isSyncingOffline.value = false
            if (batch.syncedCount > 0) {
                recordAudit(
                    "Synchronisation auto Room → Cloud : ${batch.syncedCount} commande(s) transmise(s)",
                    allowed = true
                )
                appContext?.let {
                    PressingNotificationManager.showOfflineSyncCompletedNotification(it, batch.syncedCount)
                }
                repository.dispatchPushNotificationRecord(
                    currentUserId,
                    PushNotificationRecord(
                        eventType = PressingNotificationManager.TYPE_OFFLINE_SYNCED,
                        targetRole = "CAISSIER",
                        agencyName = _activeRoleSession.value.isolatedAgency.orEmpty(),
                        orderNumber = batch.syncedOrderNumbers.firstOrNull().orEmpty(),
                        title = "Synchronisation hors-ligne terminée",
                        body = "${batch.syncedCount} commande(s) enregistrée(s) hors-ligne synchronisée(s) vers Firestore."
                    )
                )
                _feedbackMessage.value = "${batch.syncedCount} commande(s) hors-ligne synchronisée(s) avec succès."
            } else if (!autoTriggered && batch.failedCount > 0) {
                _feedbackMessage.value = "Synchronisation partielle : ${batch.failedCount} commande(s) en attente de réseau stable."
            }
        }
    }

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _garmentVisionState = MutableStateFlow<GarmentVisionState>(GarmentVisionState.Idle)
    val garmentVisionState: StateFlow<GarmentVisionState> = _garmentVisionState.asStateFlow()

    private val _aiAdvisorState = MutableStateFlow<AiStreamState>(AiStreamState.Idle)
    val aiAdvisorState: StateFlow<AiStreamState> = _aiAdvisorState.asStateFlow()

    private fun recordAudit(
        action: String,
        allowed: Boolean = true,
        route: String = "",
        persistToFirestore: Boolean = !allowed
    ) {
        val session = _activeRoleSession.value
        val event = RoleAuditEvent(
            timestampLabel = nowFormatted(),
            actor = session.operatorName,
            roleLabel = session.role.shortTitleFr,
            scopeLabel = session.isolatedAgency ?: "Multi-agences",
            action = action,
            allowed = allowed
        )
        _localAuditLog.update { (listOf(event) + it).take(40) }
        if (persistToFirestore) {
            viewModelScope.launch {
                repository.logAuditEvent(
                    currentUserId,
                    AuditLogRecord(
                        actor = session.operatorName,
                        roleLabel = session.role.shortTitleFr,
                        scopeLabel = session.isolatedAgency ?: "Multi-agences",
                        action = action,
                        route = route,
                        allowed = allowed
                    )
                )
            }
        }
    }

    /** Logs an unauthorized direct navigation attempt to Firestore audit_logs. */
    fun logUnauthorizedNavigation(route: String, requiredPermission: AccessPermission?) {
        val permLabel = requiredPermission?.labelFr ?: "Module restreint"
        recordAudit(
            action = "Accès bloqué vers « $route » (privilège requis : $permLabel)",
            allowed = false,
            route = route,
            persistToFirestore = true
        )
    }

    private fun requirePermission(permission: AccessPermission, actionLabel: String): Boolean {
        val session = _activeRoleSession.value
        if (session.has(permission)) return true
        recordAudit("Refus : $actionLabel (${permission.labelFr})", allowed = false, persistToFirestore = true)
        _feedbackMessage.value = "Action bloquée : privilège « ${permission.labelFr} » requis."
        return false
    }

    /** Operational counter/workshop/POS guard: enforces Super-Admin isolation, subscription status, and ABAC context. */
    private fun requireOperationalPermission(
        permission: AccessPermission,
        actionLabel: String,
        targetAgency: String? = null
    ): Boolean {
        val session = _activeRoleSession.value
        val company = (companyState.value as? UiState.Success)?.data
        val subStatus = company?.subscriptionStatus ?: "ACTIVE"
        when (val subDecision = AuthorizationEngine.checkSubscriptionWriteAllowed(subStatus, session.isSuperAdmin)) {
            is AuthorizationDecision.Denied -> {
                recordAudit("Abonnement suspendu — action bloquée ($actionLabel)", allowed = false, persistToFirestore = true)
                _feedbackMessage.value = subDecision.reasonFr
                return false
            }
            else -> Unit
        }
        if (session.isSuperAdmin) {
            recordAudit("Isolation Super-Admin : action métier utilisateur bloquée ($actionLabel)", allowed = false, persistToFirestore = true)
            _feedbackMessage.value = "Isolation Super-Admin : votre rôle gouverne les droits et la plateforme, sans accès opérationnel comptoir."
            return false
        }
        val policy = activeManagerPolicy.value
        val currentHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when (val decision = AuthorizationEngine.evaluateContextualAccess(
            session = session,
            permission = permission,
            targetAgency = targetAgency ?: session.isolatedAgency,
            subscriptionStatus = subStatus,
            policy = policy,
            currentHour24 = currentHour
        )) {
            is AuthorizationDecision.Denied -> {
                recordAudit("Refus ABAC ($actionLabel) : ${decision.reasonFr}", allowed = false, persistToFirestore = true)
                _feedbackMessage.value = decision.reasonFr
                return false
            }
            is AuthorizationDecision.RequiresApproval -> {
                _feedbackMessage.value = decision.reasonFr
                return false
            }
            AuthorizationDecision.Allowed -> return true
        }
    }

    // Role session is strictly bound to the authenticated Firestore user profile — no client-side role switching.

    fun selectIsolatedAgency(agency: String?) {
        val current = _activeRoleSession.value
        if (current.isSuperAdmin || current.role != WorkspaceRole.DIRECTEUR) {
            recordAudit("Tentative changement périmètre agence refusée", allowed = false, persistToFirestore = true)
            _feedbackMessage.value = if (current.isSuperAdmin) {
                "Le tableau de bord Super-Admin reste verrouillé sur la gouvernance plateforme."
            } else {
                "Ce rôle reste strictement isolé sur son agence d'affectation."
            }
            return
        }
        _activeRoleSession.update { it.copy(isolatedAgency = agency?.takeIf { a -> a.isNotBlank() }) }
        recordAudit("Filtre agence Direction : ${agency?.takeIf { it.isNotBlank() } ?: "Toutes les agences"}", allowed = true)
        _feedbackMessage.value = if (agency.isNullOrBlank()) {
            "Vue multi-agences activée."
        } else {
            "Tableau de bord filtré sur : $agency"
        }
    }

    fun toggleRolePermission(role: WorkspaceRole, permission: AccessPermission) {
        val actor = _activeRoleSession.value
        when (val decision = AuthorizationEngine.canGrantOrModifyPrivileges(actor, role, permission)) {
            is AuthorizationDecision.Denied -> {
                recordAudit("Modification matrice privilèges refusée (${role.shortTitleFr})", allowed = false, persistToFirestore = true)
                _feedbackMessage.value = decision.reasonFr
                return
            }
            is AuthorizationDecision.RequiresApproval -> {
                _feedbackMessage.value = decision.reasonFr
                return
            }
            AuthorizationDecision.Allowed -> Unit
        }
        var grantedNow = false
        _rolePermissionsMap.update { currentMap ->
            val currentSet = currentMap[role] ?: RolePermissionMatrix.defaultPermissionsFor(role)
            grantedNow = permission !in currentSet
            val nextSet = if (grantedNow) currentSet + permission else currentSet - permission
            val updatedMap = currentMap + (role to nextSet)
            persistRoleMatrix(updatedMap)
            updatedMap
        }
        if (!actor.isSuperAdmin && actor.role == role) {
            val updated = _rolePermissionsMap.value[role].orEmpty()
            _activeRoleSession.update { it.copy(permissions = updated) }
        }
        recordAudit(
            "${if (grantedNow) "Accordé" else "Révoqué"} par ${actor.roleShortTitleFr} : ${permission.labelFr} (${role.shortTitleFr})",
            allowed = true,
            persistToFirestore = actor.isSuperAdmin
        )
    }

    fun resetRolePermissions(role: WorkspaceRole) {
        val actor = _activeRoleSession.value
        when (val decision = AuthorizationEngine.canGrantOrModifyPrivileges(actor, role, null)) {
            is AuthorizationDecision.Denied -> {
                recordAudit("Réinitialisation privilèges refusée (${role.shortTitleFr})", allowed = false, persistToFirestore = true)
                _feedbackMessage.value = decision.reasonFr
                return
            }
            is AuthorizationDecision.RequiresApproval -> {
                _feedbackMessage.value = decision.reasonFr
                return
            }
            AuthorizationDecision.Allowed -> Unit
        }
        val defaults = RolePermissionMatrix.defaultPermissionsFor(role)
        _rolePermissionsMap.update {
            val updated = it + (role to defaults)
            persistRoleMatrix(updated)
            updated
        }
        if (!actor.isSuperAdmin && actor.role == role) {
            _activeRoleSession.update { it.copy(permissions = defaults) }
        }
        recordAudit("Réinitialisation des privilèges (${role.shortTitleFr})", allowed = true)
        _feedbackMessage.value = "Privilèges par défaut restaurés pour ${role.labelFr}."
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun resetGarmentVision() {
        _garmentVisionState.value = GarmentVisionState.Idle
    }

    private fun showResult(result: Result<*>, successMsg: String) {
        result.fold(
            onSuccess = { _feedbackMessage.value = successMsg },
            onFailure = { e ->
                _feedbackMessage.value = sanitizeErrorMessage(e, "Opération échouée. Veuillez réessayer.")
            }
        )
    }

    fun saveCompanyConfig(config: CompanyConfig, silent: Boolean = false, onDone: () -> Unit = {}) {
        if (_isBusy.value) return
        val session = _activeRoleSession.value
        val allowed = session.isSuperAdmin || session.canEditAgencySettingsAndTariffs || session.canManageLocalPrinter || !config.setupCompleted
        if (!allowed) {
            recordAudit("Refus modification paramètres entreprise", allowed = false)
            _feedbackMessage.value = "Action bloquée : accès réservé à la direction ou au gérant d'agence."
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.saveCompanyConfig(currentUserId, config)
            _isBusy.value = false
            if (!silent) showResult(res, "Paramètres agence enregistrés.")
            if (res.isSuccess) onDone()
        }
    }

    fun recordDailyCashCloseZ(
        company: CompanyConfig,
        summary: CashCloseSummary,
        justification: String,
        onDone: () -> Unit = {}
    ) {
        if (_isBusy.value) return
        val session = _activeRoleSession.value
        if (!requireOperationalPermission(AccessPermission.MANAGE_CASH_REGISTER_Z, "Clôture Z de caisse", summary.agencyName)) {
            return
        }
        val policy = activeManagerPolicy.value
        if (policy != null && !policy.allowCashRegisterClose && session.role != WorkspaceRole.DIRECTEUR) {
            recordAudit("Refus clôture Z (désactivée sur profil gestionnaire)", allowed = false, persistToFirestore = true)
            _feedbackMessage.value = "Clôture Z de caisse non autorisée par votre profil gestionnaire."
            return
        }
        if (company.lastCashCloseDate == summary.dateKey) {
            _feedbackMessage.value = "La journée du ${summary.dateKey} est déjà clôturée et verrouillée."
            return
        }
        if (summary.requiresJustification && justification.trim().length < 5) {
            _feedbackMessage.value = "Une justification détaillée est obligatoire lorsque l'écart de caisse est non nul."
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val varianceText = when {
                summary.isBalanced -> "Écart 0"
                summary.isSurplus -> "Excédent +${summary.variance}"
                else -> "Manquant ${summary.variance}"
            }
            val label = buildString {
                append("Clôture Z ${summary.dateKey} (${summary.agencyName}) · $varianceText")
                if (justification.isNotBlank()) append(" · Justif: ${justification.trim()}")
            }.take(200)

            val entry = AccountingEntry(
                reference = "Z-${summary.dateKey.replace("-", "")}-${System.currentTimeMillis() % 1000}",
                entryType = "CASH_CLOSE",
                category = "Clôture Z Caisse",
                syscohadaAccount = "571",
                label = label,
                amount = summary.countedCash.coerceAtLeast(0L),
                paymentMethod = PaymentMethod.ESPECES.name,
                counterparty = session.operatorName,
                agencyName = summary.agencyName
            )
            val entryRes = repository.addAccountingEntry(currentUserId, entry)
            if (entryRes.isSuccess) {
                repository.saveCompanyConfig(currentUserId, company.copy(lastCashCloseDate = summary.dateKey))
                recordAudit("Clôture Z validée (${summary.dateKey} · $varianceText)", allowed = true)
            }
            _isBusy.value = false
            showResult(entryRes, "Clôture Z de caisse validée et journée verrouillée.")
            if (entryRes.isSuccess) onDone()
        }
    }

    fun seedStarterServices(onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.seedStarterServicesIfEmpty(
                currentUserId,
                DefaultCatalogTemplates.ivorianStarterServices()
            )
            _isBusy.value = false
            if (res.isSuccess) onDone() else showResult(res, "")
        }
    }

    fun saveService(item: ServiceItem, onDone: () -> Unit = {}) {
        if (!requireOperationalPermission(AccessPermission.MANAGE_CATALOG, "Modifier le catalogue")) return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.saveService(currentUserId, item)
            _isBusy.value = false
            showResult(res, "Service enregistré dans le catalogue.")
            if (res.isSuccess) onDone()
        }
    }

    fun deleteService(serviceId: String) {
        if (!requireOperationalPermission(AccessPermission.MANAGE_CATALOG, "Supprimer un service")) return
        viewModelScope.launch {
            val res = repository.deleteService(currentUserId, serviceId)
            showResult(res, "Service supprimé.")
        }
    }

    fun saveClient(client: ClientRecord, onCreated: (String) -> Unit = {}) {
        if (!requireOperationalPermission(AccessPermission.MANAGE_CLIENTS, "Enregistrer un client")) return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.saveClient(currentUserId, client)
            _isBusy.value = false
            res.fold(
                onSuccess = { id ->
                    _feedbackMessage.value = "Fiche client enregistrée."
                    onCreated(id)
                },
                onFailure = { e ->
                    _feedbackMessage.value = sanitizeErrorMessage(e, "Erreur d'enregistrement client.")
                }
            )
        }
    }

    fun deleteClient(clientId: String) {
        if (!requireOperationalPermission(AccessPermission.CANCEL_DELETE_ORDER, "Supprimer un client")) return
        viewModelScope.launch {
            val res = repository.deleteClient(currentUserId, clientId)
            showResult(res, "Client supprimé.")
        }
    }

    fun createOrder(
        orderNumber: String,
        agencyName: String,
        clientId: String,
        clientName: String,
        clientPhone: String,
        clientAddress: String,
        priority: OrderPriority,
        items: List<OrderGarmentItem>,
        discountAmount: Long,
        expressFee: Long,
        deliveryFee: Long,
        taxAmount: Long,
        paidAmount: Long,
        paymentMethod: PaymentMethod,
        deliveryRequested: Boolean,
        deliveryZone: String,
        assignedEmployee: String,
        clientSignatureName: String,
        observations: String,
        dueDateMillis: Long,
        selectedDeliverySlot: DeliverySlot? = null,
        onCreated: (String) -> Unit
    ) {
        if (_isBusy.value) return
        val session = _activeRoleSession.value
        if (!requireOperationalPermission(AccessPermission.CREATE_ORDER, "Créer une commande", agencyName)) return

        val company = (companyState.value as? UiState.Success)?.data
        val policy = activeManagerPolicy.value
        val subtotal = items.sumOf { it.quantity.coerceAtLeast(1L) * it.unitPrice.coerceAtLeast(0L) }
        val safeDiscount = discountAmount.coerceIn(0L, subtotal)
        val totalNet = (subtotal - safeDiscount + expressFee.coerceAtLeast(0L) + deliveryFee.coerceAtLeast(0L) + taxAmount.coerceAtLeast(0L))
            .coerceAtLeast(0L)
        val safePaid = paidAmount.coerceIn(0L, totalNet)
        val remaining = (totalNet - safePaid).coerceAtLeast(0L)

        // Enforce discount permission & configurable ceiling across all non-Director roles
        if (safeDiscount > 0L && session.role != WorkspaceRole.DIRECTEUR) {
            if (!session.has(AccessPermission.APPLY_STANDARD_DISCOUNT)) {
                recordAudit("Remise refusée sur $orderNumber (privilège manquant)", allowed = false, persistToFirestore = true)
                _feedbackMessage.value = "Privilège « Appliquer remise standard » requis pour accorder une remise."
                return
            }
            val discountPct = if (subtotal > 0L) (safeDiscount.toDouble() / subtotal.toDouble()) * 100.0 else 0.0
            if (policy != null) {
                when (val limitDecision = AuthorizationEngine.checkFinancialLimit(
                    session = session,
                    operation = SensitiveOperationType.EXCEPTIONAL_DISCOUNT,
                    amountFcfa = safeDiscount,
                    discountPercent = discountPct,
                    policy = policy
                )) {
                    is AuthorizationDecision.RequiresApproval, is AuthorizationDecision.Denied -> {
                        val msg = when (limitDecision) {
                            is AuthorizationDecision.RequiresApproval -> limitDecision.reasonFr
                            is AuthorizationDecision.Denied -> limitDecision.reasonFr
                            else -> ""
                        }
                        recordAudit("Plafond remise dépassé sur $orderNumber (${discountPct.toInt()}%)", allowed = false, persistToFirestore = true)
                        _feedbackMessage.value = msg
                        return
                    }
                    AuthorizationDecision.Allowed -> Unit
                }
            } else if (session.role == WorkspaceRole.CAISSIER && company != null && discountPct > company.maxCashierDiscountPercent + 0.01) {
                recordAudit("Plafond remise Caissier dépassé sur $orderNumber", allowed = false, persistToFirestore = true)
                _feedbackMessage.value = "Remise limitée à ${company.maxCashierDiscountPercent.toInt()}% sans validation Admin."
                return
            }
        }

        // Enforce deferred payment policy & client creditLimit
        if (remaining > 0L && session.role != WorkspaceRole.DIRECTEUR) {
            if (policy != null && !policy.allowDeferredPayment) {
                recordAudit("Paiement différé bloqué sur $orderNumber (profil gestionnaire)", allowed = false, persistToFirestore = true)
                _feedbackMessage.value = "Votre profil n'autorise pas les commandes à crédit / paiement différé. Encaissez la totalité ou sollicitez l'Admin."
                return
            }
            val client = (clientsState.value as? UiState.Success)?.data?.firstOrNull { it.id == clientId }
            if (client != null && client.creditLimit > 0L && (client.balanceDue + remaining) > client.creditLimit) {
                val currency = company?.currency ?: "FCFA"
                recordAudit("Plafond crédit client dépassé pour ${client.fullName} ($orderNumber)", allowed = false, persistToFirestore = true)
                _feedbackMessage.value = "Plafond crédit client dépassé (encours ${formatMoney(client.balanceDue + remaining, currency)} > limite ${formatMoney(client.creditLimit, currency)})."
                return
            }
        }

        val orderTrackingToken = TrackingTokenGenerator.generate()
        viewModelScope.launch {
            _isBusy.value = true
            val offlineNow = connectivityObserver != null && !connectivityObserver.isCurrentlyOnline()
            if (offlineNow && offlineSyncRepository != null) {
                val offlineObs = if (selectedDeliverySlot != null) {
                    listOf(observations, "Créneau livraison souhaité : ${selectedDeliverySlot.dateIso} (${selectedDeliverySlot.timeRangeLabel})")
                        .filter { it.isNotBlank() }
                        .joinToString(" · ")
                } else {
                    observations
                }
                val localEntity = offlineSyncRepository.enqueueOrder(
                    userId = currentUserId,
                    orderNumber = orderNumber,
                    agencyName = agencyName,
                    clientId = clientId,
                    clientName = clientName,
                    clientPhone = clientPhone,
                    clientAddress = clientAddress,
                    priority = priority,
                    items = items,
                    discountAmount = discountAmount,
                    expressFee = expressFee,
                    deliveryFee = deliveryFee,
                    taxAmount = taxAmount,
                    paidAmount = paidAmount,
                    paymentMethod = paymentMethod,
                    deliveryRequested = deliveryRequested,
                    deliveryZone = deliveryZone,
                    assignedEmployee = assignedEmployee,
                    clientSignatureName = clientSignatureName,
                    observations = offlineObs,
                    dueDateMillis = dueDateMillis,
                    trackingToken = orderTrackingToken
                )
                _isBusy.value = false
                recordAudit("Commande $orderNumber mise en cache local Room (hors-ligne)", allowed = true, persistToFirestore = false)
                _feedbackMessage.value = if (selectedDeliverySlot != null) {
                    "Mode hors-ligne : $orderNumber en cache local. Le créneau sera confirmé après synchronisation."
                } else {
                    "Mode hors-ligne : $orderNumber enregistrée en cache local (sync auto au retour d'internet)."
                }
                onCreated(localEntity.localId)
                return@launch
            }

            val res = repository.createOrder(
                userId = currentUserId,
                orderNumber = orderNumber,
                agencyName = agencyName,
                clientId = clientId,
                clientName = clientName,
                clientPhone = clientPhone,
                clientAddress = clientAddress,
                priority = priority,
                items = items,
                discountAmount = discountAmount,
                expressFee = expressFee,
                deliveryFee = deliveryFee,
                taxAmount = taxAmount,
                paidAmount = paidAmount,
                paymentMethod = paymentMethod,
                deliveryRequested = deliveryRequested,
                deliveryZone = deliveryZone,
                assignedEmployee = assignedEmployee,
                clientSignatureName = clientSignatureName,
                observations = observations,
                dueDateMillis = dueDateMillis,
                trackingToken = orderTrackingToken
            )
            var slotBookedOk = true
            var slotErrMsg: String? = null
            if (res.isSuccess && selectedDeliverySlot != null) {
                val effectiveAddr = clientAddress.ifBlank { deliveryZone.ifBlank { company?.commune ?: "À domicile" } }
                val booking = DeliveryBooking(
                    slotId = selectedDeliverySlot.id,
                    orderNumber = orderNumber.trim(),
                    trackingToken = orderTrackingToken,
                    clientName = clientName.trim(),
                    clientPhone = clientPhone.trim(),
                    deliveryAddress = effectiveAddr.trim(),
                    deliveryZone = selectedDeliverySlot.zone.ifBlank { deliveryZone },
                    agencyName = selectedDeliverySlot.agencyName.ifBlank { agencyName },
                    dateIso = selectedDeliverySlot.dateIso,
                    timeRange = selectedDeliverySlot.timeRangeLabel,
                    status = DeliveryBookingStatus.SCHEDULED.name,
                    notes = "Réservée lors de la création de $orderNumber"
                )
                val slotRes = repository.bookDeliverySlot(currentUserId, selectedDeliverySlot.id, booking)
                if (slotRes.isFailure) {
                    slotBookedOk = false
                    slotErrMsg = slotRes.exceptionOrNull()?.localizedMessage
                }
            }
            _isBusy.value = false
            res.fold(
                onSuccess = { orderId ->
                    recordAudit("Création commande $orderNumber ($agencyName)", allowed = true)
                    val totalPieces = items.sumOf { it.quantity.coerceAtLeast(1L) }
                    val currency = company?.currency ?: "FCFA"
                    val totalLabel = formatMoney(totalNet, currency)
                    // Dispatch FCM cashier notification outbox + local alert
                    repository.dispatchPushNotificationRecord(
                        currentUserId,
                        PushNotificationRecord(
                            eventType = PressingNotificationManager.TYPE_NEW_ORDER_CASHIER,
                            targetRole = "CAISSIER",
                            agencyName = agencyName,
                            orderNumber = orderNumber,
                            clientPhone = clientPhone,
                            title = "Nouvelle commande · $orderNumber",
                            body = "$clientName ($totalPieces pièce(s)) · $totalLabel · $agencyName"
                        )
                    )
                    appContext?.let {
                        PressingNotificationManager.showCashierNewOrderNotification(
                            context = it,
                            orderNumber = orderNumber,
                            clientName = clientName,
                            agencyName = agencyName,
                            itemCount = totalPieces,
                            totalLabel = totalLabel
                        )
                    }
                    _feedbackMessage.value = when {
                        selectedDeliverySlot != null && slotBookedOk ->
                            "Commande $orderNumber créée et créneau de livraison (${selectedDeliverySlot.timeRangeLabel}) réservé."
                        selectedDeliverySlot != null && !slotBookedOk ->
                            "Commande $orderNumber créée, mais le créneau de livraison n'a pas pu être bloqué (${slotErrMsg ?: "complet"})."
                        else -> "Commande $orderNumber créée et comptabilisée."
                    }
                    onCreated(orderId)
                },
                onFailure = { e ->
                    val isNetworkIssue = e is FirebaseFirestoreException &&
                        (e.code == FirebaseFirestoreException.Code.UNAVAILABLE ||
                            e.code == FirebaseFirestoreException.Code.DEADLINE_EXCEEDED)
                    if (isNetworkIssue && offlineSyncRepository != null) {
                        val localEntity = offlineSyncRepository.enqueueOrder(
                            userId = currentUserId,
                            orderNumber = orderNumber,
                            agencyName = agencyName,
                            clientId = clientId,
                            clientName = clientName,
                            clientPhone = clientPhone,
                            clientAddress = clientAddress,
                            priority = priority,
                            items = items,
                            discountAmount = discountAmount,
                            expressFee = expressFee,
                            deliveryFee = deliveryFee,
                            taxAmount = taxAmount,
                            paidAmount = paidAmount,
                            paymentMethod = paymentMethod,
                            deliveryRequested = deliveryRequested,
                            deliveryZone = deliveryZone,
                            assignedEmployee = assignedEmployee,
                            clientSignatureName = clientSignatureName,
                            observations = observations,
                            dueDateMillis = dueDateMillis,
                            trackingToken = orderTrackingToken
                        )
                        _feedbackMessage.value = "Réseau instable : $orderNumber sauvegardée en cache Room pour sync auto."
                        onCreated(localEntity.localId)
                    } else {
                        _feedbackMessage.value = sanitizeErrorMessage(e, "Échec de création de commande.")
                    }
                }
            )
        }
    }

    fun updateOrderStatus(
        order: PressingOrder,
        newStatus: OrderStatus,
        assignedEmployee: String = order.assignedEmployee,
        qualityChecked: Boolean = order.qualityChecked,
        note: String = ""
    ) {
        if (newStatus == OrderStatus.CANCELLED) {
            cancelOrderWithReason(order, note.ifBlank { "Annulation depuis le suivi commande" })
            return
        }
        val session = _activeRoleSession.value
        val requiredPerm = when (newStatus) {
            OrderStatus.READY -> AccessPermission.VALIDATE_QUALITY
            OrderStatus.DELIVERED -> AccessPermission.MANAGE_DELIVERY_RUNS
            OrderStatus.PICKED_UP -> if (session.has(AccessPermission.COLLECT_PAYMENT)) AccessPermission.COLLECT_PAYMENT else AccessPermission.CREATE_ORDER
            else -> if (session.has(AccessPermission.ADVANCE_PRODUCTION)) AccessPermission.ADVANCE_PRODUCTION else AccessPermission.RETURN_FOR_REWORK
        }
        if (!requireOperationalPermission(requiredPerm, "Transition ${order.orderNumber} → ${newStatus.labelFr}", order.agencyName)) {
            return
        }
        if (!session.canTransitionOrderTo(newStatus)) {
            recordAudit("Refus transition ${order.orderNumber} → ${newStatus.labelFr}", allowed = false, persistToFirestore = true)
            _feedbackMessage.value = "Votre rôle ne permet pas de passer cette commande à « ${newStatus.labelFr} »."
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.updateOrderStatus(
                currentUserId, order, newStatus, assignedEmployee, qualityChecked, note
            )
            _isBusy.value = false
            if (res.isSuccess) {
                recordAudit("Statut ${order.orderNumber} → ${newStatus.labelFr}", allowed = true)
                if (newStatus == OrderStatus.READY) {
                    notifyClientOrderReady(order)
                }
            }
            showResult(res, "Statut mis à jour : ${newStatus.labelFr}")
        }
    }

    fun cancelOrderWithReason(order: PressingOrder, reason: String) {
        if (_isBusy.value) return
        if (!requireOperationalPermission(AccessPermission.CANCEL_DELETE_ORDER, "Annuler ${order.orderNumber}", order.agencyName)) return
        val safeReason = reason.trim()
        if (safeReason.length < 4) {
            _feedbackMessage.value = "Indiquez un motif d'annulation (minimum 4 caractères)."
            return
        }
        val session = _activeRoleSession.value
        val policy = activeManagerPolicy.value
        if (policy != null && session.role != WorkspaceRole.DIRECTEUR) {
            val hasExecutedApproval = approvalRequestsState.value.any { req ->
                req.operationEnum() == SensitiveOperationType.ORDER_CANCELLATION &&
                    req.resourceRef.equals(order.orderNumber, ignoreCase = true) &&
                    req.statusEnum() in listOf(ApprovalStatus.APPROVED, ApprovalStatus.EXECUTED)
            }
            if (!hasExecutedApproval) {
                submitApprovalRequest(
                    operationType = SensitiveOperationType.ORDER_CANCELLATION,
                    resourceRef = order.orderNumber,
                    amountFcfa = order.totalAmount,
                    ceilingFcfa = 0L,
                    reason = safeReason
                )
                return
            }
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.cancelOrderReconciled(
                userId = currentUserId,
                order = order,
                actorName = session.operatorName,
                reason = safeReason,
                activeBookings = deliveryBookingsState.value
            )
            _isBusy.value = false
            if (res.isSuccess) {
                recordAudit("Commande ${order.orderNumber} annulée et réconciliée : $safeReason", allowed = true, persistToFirestore = true)
            }
            showResult(res, "Commande ${order.orderNumber} annulée et réconciliée (solde client & livraison libérés).")
        }
    }

    private fun notifyClientOrderReady(order: PressingOrder) {
        val agencyLabel = order.agencyName.ifBlank { "votre agence Pressing Pro" }
        viewModelScope.launch {
            repository.dispatchPushNotificationRecord(
                currentUserId,
                PushNotificationRecord(
                    eventType = PressingNotificationManager.TYPE_ORDER_READY_CLIENT,
                    targetRole = "CLIENT",
                    agencyName = agencyLabel,
                    orderNumber = order.orderNumber,
                    clientPhone = order.clientPhone,
                    title = "Vêtements prêts · ${order.orderNumber}",
                    body = "Bonjour ${order.clientName}, vos vêtements sont prêts au retrait à $agencyLabel."
                )
            )
        }
        appContext?.let {
            PressingNotificationManager.showClientGarmentReadyNotification(
                context = it,
                orderNumber = order.orderNumber,
                clientName = order.clientName,
                agencyName = agencyLabel
            )
        }
    }

    fun updateGarmentWorkshopStatus(
        order: PressingOrder,
        garmentIndex: Int,
        newWorkshopStatus: GarmentWorkshopStatus
    ) {
        val requiredPerm = when (newWorkshopStatus) {
            GarmentWorkshopStatus.READY -> AccessPermission.VALIDATE_QUALITY
            else -> AccessPermission.ADVANCE_PRODUCTION
        }
        if (!requireOperationalPermission(requiredPerm, "Atelier ${order.orderNumber} → ${newWorkshopStatus.labelFr}")) return
        val session = _activeRoleSession.value
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.updateGarmentWorkshopStatus(
                userId = currentUserId,
                order = order,
                garmentIndex = garmentIndex,
                newStatus = newWorkshopStatus,
                operatorName = session.operatorName,
                allowReadyOrderSync = session.has(AccessPermission.VALIDATE_QUALITY)
            )
            _isBusy.value = false
            if (res.isSuccess) {
                recordAudit("Atelier ${order.orderNumber} (article #${garmentIndex + 1}) → ${newWorkshopStatus.labelFr}", allowed = true)
                if (newWorkshopStatus == GarmentWorkshopStatus.READY) {
                    val parsed = order.parsedItems()
                    val allReady = parsed.indices.all { idx ->
                        idx == garmentIndex || parsed[idx].workshopStatusEnum() == GarmentWorkshopStatus.READY
                    }
                    if (allReady) {
                        notifyClientOrderReady(order)
                    }
                }
            }
            showResult(res, "Article passé à : ${newWorkshopStatus.labelFr}")
        }
    }

    fun returnOrderToRework(
        order: PressingOrder,
        targetStage: GarmentWorkshopStatus,
        reason: String
    ) {
        if (!requireOperationalPermission(AccessPermission.RETURN_FOR_REWORK, "Renvoyer ${order.orderNumber} en reprise")) return
        val session = _activeRoleSession.value
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.returnOrderToRework(
                userId = currentUserId,
                order = order,
                targetStage = targetStage,
                reason = reason,
                operatorName = session.operatorName
            )
            _isBusy.value = false
            if (res.isSuccess) {
                recordAudit(
                    "Reprise qualité ${order.orderNumber} → ${targetStage.labelFr} (${reason.ifBlank { "Non conforme" }})",
                    allowed = true,
                    persistToFirestore = true
                )
            }
            showResult(res, "Commande renvoyée en reprise (${targetStage.labelFr}).")
        }
    }

    fun recordOrderPayment(order: PressingOrder, amount: Long, method: PaymentMethod) {
        if (_isBusy.value) return
        if (!requireOperationalPermission(AccessPermission.COLLECT_PAYMENT, "Encaisser ${order.orderNumber}")) return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.recordOrderPayment(currentUserId, order, amount, method)
            _isBusy.value = false
            if (res.isSuccess) {
                recordAudit("Encaissement ${order.orderNumber} (${method.labelFr})", allowed = true)
            }
            showResult(res, "Paiement encaissé et enregistré en comptabilité.")
        }
    }

    fun assignDelivery(order: PressingOrder, driverName: String, zone: String, markDelivered: Boolean = false) {
        if (!requireOperationalPermission(AccessPermission.MANAGE_DELIVERY_RUNS, "Gérer livraison ${order.orderNumber}")) return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.assignDelivery(currentUserId, order, driverName, zone, markDelivered)
            _isBusy.value = false
            if (res.isSuccess) {
                recordAudit(
                    if (markDelivered) "Livraison clôturée ${order.orderNumber}" else "Livreur $driverName affecté (${order.orderNumber})",
                    allowed = true
                )
            }
            showResult(res, if (markDelivered) "Livraison confirmée !" else "Livreur $driverName affecté.")
        }
    }

    fun confirmDeliveryWithProof(
        order: PressingOrder,
        recipientName: String,
        proofNote: String
    ) {
        if (!requireOperationalPermission(AccessPermission.MANAGE_DELIVERY_RUNS, "Valider livraison ${order.orderNumber}")) return
        val session = _activeRoleSession.value
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.confirmDeliveryWithProof(
                userId = currentUserId,
                order = order,
                driverName = session.operatorName,
                zone = order.deliveryZone.ifBlank { order.clientAddress.ifBlank { "Zone client" } },
                recipientName = recipientName,
                proofNote = proofNote
            )
            _isBusy.value = false
            if (res.isSuccess) {
                recordAudit(
                    "Livraison validée avec preuve ${order.orderNumber} (reçu par ${recipientName.ifBlank { order.clientName }})",
                    allowed = true,
                    persistToFirestore = true
                )
            }
            showResult(res, "Livraison confirmée et preuve enregistrée !")
        }
    }

    fun addAccountingEntry(entry: AccountingEntry, onDone: () -> Unit = {}) {
        val session = _activeRoleSession.value
        val requiredPerm = if (entry.entryType == "EXPENSE" || entry.entryType == "REFUND") {
            AccessPermission.ADD_EXPENSE
        } else {
            AccessPermission.COLLECT_PAYMENT
        }
        if (!requireOperationalPermission(requiredPerm, "Écriture comptable (${entry.entryType})", entry.agencyName)) {
            return
        }
        val policy = activeManagerPolicy.value
        if (policy != null && session.role != WorkspaceRole.DIRECTEUR) {
            val opType = when (entry.entryType) {
                "REFUND" -> SensitiveOperationType.REFUND
                "EXPENSE" -> SensitiveOperationType.LARGE_EXPENSE
                else -> SensitiveOperationType.CASH_ADJUSTMENT
            }
            if (entry.entryType == "EXPENSE" || entry.entryType == "REFUND") {
                val allTx = (transactionsState.value as? UiState.Success)?.data.orEmpty()
                val dailyTotal = AuthorizationEngine.computeTodayOperationTotalFcfa(
                    transactions = allTx,
                    agencyName = entry.agencyName.ifBlank { session.isolatedAgency }
                )
                when (val limitDecision = AuthorizationEngine.checkFinancialLimit(
                    session = session,
                    operation = opType,
                    amountFcfa = entry.amount,
                    dailyCumulativeFcfa = dailyTotal,
                    policy = policy
                )) {
                    is AuthorizationDecision.RequiresApproval -> {
                        recordAudit(
                            action = "Plafond dépassé (${opType.labelFr} ${entry.amount} FCFA) — validation Admin requise",
                            allowed = false,
                            persistToFirestore = true
                        )
                        _feedbackMessage.value = limitDecision.reasonFr
                        return
                    }
                    is AuthorizationDecision.Denied -> {
                        recordAudit("Écriture bloquée : ${limitDecision.reasonFr}", allowed = false, persistToFirestore = true)
                        _feedbackMessage.value = limitDecision.reasonFr
                        return
                    }
                    AuthorizationDecision.Allowed -> Unit
                }
            }
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.addAccountingEntry(currentUserId, entry)
            _isBusy.value = false
            if (res.isSuccess) {
                recordAudit("Écriture SYSCOHADA ${entry.syscohadaAccount} (${entry.entryType})", allowed = true)
            }
            showResult(res, "Écriture comptable SYSCOHADA enregistrée.")
            if (res.isSuccess) onDone()
        }
    }

    fun saveStockItem(item: StockItem, onDone: () -> Unit = {}) {
        val session = _activeRoleSession.value
        val perm = if (session.has(AccessPermission.CONFIGURE_PRINTER_AND_AGENCY)) {
            AccessPermission.CONFIGURE_PRINTER_AND_AGENCY
        } else {
            AccessPermission.ADVANCE_PRODUCTION
        }
        if (!requireOperationalPermission(perm, "Modifier stock / équipement")) return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.saveStockItem(currentUserId, item)
            _isBusy.value = false
            showResult(res, "Article / équipement mis à jour.")
            if (res.isSuccess) onDone()
        }
    }

    fun deleteStockItem(stockId: String) {
        if (!requireOperationalPermission(AccessPermission.CONFIGURE_PRINTER_AND_AGENCY, "Supprimer un article de stock")) return
        viewModelScope.launch {
            val res = repository.deleteStockItem(currentUserId, stockId)
            showResult(res, "Article supprimé du stock.")
        }
    }

    fun saveEmployee(emp: EmployeeRecord, onDone: () -> Unit = {}) {
        if (_isBusy.value) return
        if (!requirePermission(AccessPermission.MANAGE_USERS_AND_ROLES, "Gérer le personnel")) return
        val session = _activeRoleSession.value
        val existingList = (employeesState.value as? UiState.Success)?.data.orEmpty()
        val existingEmp = if (emp.id.isNotBlank()) existingList.firstOrNull { it.id == emp.id } else null
        val targetRole = WorkspaceRole.fromRaw(emp.role)
        if (!session.canModifyEmployee(existingEmp, targetRole, emp.agencyName, currentUserPhone)) {
            recordAudit(
                action = "Tentative d'élévation de privilège bloquée sur ${emp.fullName.ifBlank { "employé" }} (${targetRole.shortTitleFr})",
                allowed = false,
                route = "staff",
                persistToFirestore = true
            )
            _feedbackMessage.value = "Action bloquée : vous ne pouvez pas attribuer un rôle supérieur ou égal au vôtre."
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.saveEmployee(currentUserId, emp)
            _isBusy.value = false
            if (res.isSuccess) {
                recordAudit("Mise à jour employé ${emp.fullName} (${targetRole.shortTitleFr})", allowed = true)
            }
            showResult(res, "Fiche employé enregistrée.")
            if (res.isSuccess) onDone()
        }
    }

    fun deleteEmployee(empId: String) {
        if (_isBusy.value) return
        if (!requirePermission(AccessPermission.MANAGE_USERS_AND_ROLES, "Supprimer un employé")) return
        val session = _activeRoleSession.value
        val existingList = (employeesState.value as? UiState.Success)?.data.orEmpty()
        val existingEmp = existingList.firstOrNull { it.id == empId }
        if (existingEmp != null && !session.canModifyEmployee(
                existingEmployee = existingEmp,
                targetRole = WorkspaceRole.fromRaw(existingEmp.role),
                targetAgencyName = existingEmp.agencyName,
                actorPhone = currentUserPhone
            )
        ) {
            recordAudit(
                action = "Suppression employé refusée (hiérarchie protégée : ${existingEmp.fullName})",
                allowed = false,
                route = "staff",
                persistToFirestore = true
            )
            _feedbackMessage.value = "Action bloquée : impossible de supprimer un profil de niveau égal ou supérieur."
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.deleteEmployee(currentUserId, empId)
            _isBusy.value = false
            showResult(res, "Employé supprimé.")
        }
    }

    fun createClaim(claim: ClaimRecord, onDone: () -> Unit = {}) {
        if (!requireOperationalPermission(AccessPermission.HANDLE_SAV_CLAIMS, "Créer une réclamation")) return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.createClaim(currentUserId, claim)
            _isBusy.value = false
            showResult(res, "Réclamation enregistrée.")
            if (res.isSuccess) onDone()
        }
    }

    fun updateClaimStatus(claimId: String, status: String, severity: String, resolutionNote: String) {
        if (!requireOperationalPermission(AccessPermission.HANDLE_SAV_CLAIMS, "Mettre à jour une réclamation")) return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.updateClaimStatus(currentUserId, claimId, status, severity, resolutionNote)
            _isBusy.value = false
            showResult(res, "Réclamation mise à jour.")
        }
    }

    // --- FIREBASE AI LOGIC (GEMINI 3.8 FLASH) ---

    fun analyzeGarmentPhoto(bitmap: Bitmap) {
        viewModelScope.launch {
            _garmentVisionState.value = GarmentVisionState.Loading
            val result = aiRepository.analyzeGarmentPhoto(bitmap)
            result.fold(
                onSuccess = { analysis ->
                    _garmentVisionState.value = GarmentVisionState.Success(analysis)
                },
                onFailure = { e ->
                    _garmentVisionState.value = GarmentVisionState.Error(
                        e.localizedMessage ?: "Échec de l'analyse IA de la photo."
                    )
                }
            )
        }
    }

    fun askAiAdvisor(question: String) {
        val session = _activeRoleSession.value
        val company = (companyState.value as? UiState.Success)?.data
        val rawOrders = (ordersState.value as? UiState.Success)?.data.orEmpty()
        val rawClients = (clientsState.value as? UiState.Success)?.data.orEmpty()
        val rawTransactions = (transactionsState.value as? UiState.Success)?.data.orEmpty()
        val rawStocks = (stocksState.value as? UiState.Success)?.data.orEmpty()
        val rawClaims = (claimsState.value as? UiState.Success)?.data.orEmpty()

        // Strictly scope AI prompt context to active role & isolated agency
        val orders = TenantDataScoper.scopeOrders(rawOrders, session)
        val transactions = TenantDataScoper.scopeTransactions(rawTransactions, session)
        val clients = TenantDataScoper.scopeClients(rawClients, orders, session, rawOrders)
        val stocks = TenantDataScoper.scopeStocks(rawStocks, session)
        val claims = TenantDataScoper.scopeClaims(rawClaims, orders, session)

        val currency = company?.currency ?: "FCFA"
        val lateCount = orders.count { it.isLate() }
        val lowStocks = stocks.filter { it.isLowStock() }
        val brokenMachines = stocks.filter { it.itemKind == "MACHINE" && it.machineStatus != "OPERATIONAL" }

        val contextSummary = buildString {
            appendLine("Entreprise : ${company?.companyName ?: "Pressing"} (${company?.city ?: "Abidjan"}, ${company?.country ?: "Côte d'Ivoire"})")
            appendLine("Rôle utilisateur : ${session.role.labelFr} · Périmètre isolé : ${session.scopeLabel()}")
            appendLine("Commandes du périmètre : ${orders.size} (En cours: ${orders.count { it.orderStatusEnum() !in listOf(OrderStatus.PICKED_UP, OrderStatus.DELIVERED, OrderStatus.CANCELLED) }}, En retard: $lateCount)")
            if (session.has(AccessPermission.MANAGE_CLIENTS)) {
                appendLine("Clients actifs : ${clients.size} (VIP: ${clients.count { it.category == "VIP" }})")
            }
            if (session.has(AccessPermission.VIEW_AGENCY_REVENUE) || session.has(AccessPermission.VIEW_MULTI_AGENCY_SYSCOHADA)) {
                val totalRevenue = transactions.filter { it.entryType == "REVENUE" }.sumOf { it.amount }
                val totalExpenses = transactions.filter { it.entryType == "EXPENSE" || it.entryType == "REFUND" }.sumOf { it.amount }
                val unpaidTotal = orders.filter { it.status != "CANCELLED" }.sumOf { it.remainingAmount }
                appendLine("Recettes encaissées : ${formatMoney(totalRevenue, currency)}")
                appendLine("Dépenses totales : ${formatMoney(totalExpenses, currency)}")
                appendLine("Bénéfice net estimé : ${formatMoney(totalRevenue - totalExpenses, currency)}")
                appendLine("Créances clients (impayés) : ${formatMoney(unpaidTotal, currency)}")
            } else {
                appendLine("Données financières : CONFIDENTIELLES (ne jamais mentionner de chiffres financiers à ce rôle).")
            }
            if (session.has(AccessPermission.ADVANCE_PRODUCTION) || session.has(AccessPermission.CONFIGURE_PRINTER_AND_AGENCY)) {
                appendLine("Stocks critiques (${lowStocks.size}) : ${lowStocks.joinToString { "${it.name} (${it.quantity} ${it.unit})" }.ifBlank { "Aucun" }}")
                appendLine("Machines en maintenance/panne : ${brokenMachines.joinToString { it.name }.ifBlank { "Aucune" }}")
            }
            if (session.has(AccessPermission.HANDLE_SAV_CLAIMS)) {
                appendLine("Réclamations ouvertes : ${claims.count { it.status != "RESOLVED" }}")
            }
        }

        viewModelScope.launch {
            _aiAdvisorState.value = AiStreamState.Loading
            var finalText = ""
            try {
                aiRepository.streamAdvisorAnswer(contextSummary, question).collect { partial ->
                    finalText = partial
                    _aiAdvisorState.value = AiStreamState.Streaming(partial)
                }
                _aiAdvisorState.value = AiStreamState.Success(finalText)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _aiAdvisorState.value = AiStreamState.Error(
                    e.localizedMessage ?: "Impossible de joindre l'assistant IA."
                )
            }
        }
    }

    // --- RBAC+ABAC MANAGER POLICIES, APPROVAL WORKFLOW & SUPPORT SESSION ---

    fun saveManagerPolicy(policy: ManagerAccessPolicy) {
        if (!requirePermission(AccessPermission.EDIT_PRIVILEGE_MATRIX, "Configurer accès & plafonds gestionnaire")) return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.saveManagerPolicy(currentUserId, policy)
            _isBusy.value = false
            if (res.isSuccess) {
                recordAudit(
                    action = "Politique d'accès mise à jour pour ${policy.employeeName} (profil ${policy.profileCode}, remise max ${policy.maxDiscountPercent}%)",
                    allowed = true
                )
            }
            showResult(res, "Politique d'accès et plafonds enregistrés pour ${policy.employeeName}.")
        }
    }

    fun submitApprovalRequest(
        operationType: SensitiveOperationType,
        resourceRef: String,
        amountFcfa: Long,
        ceilingFcfa: Long,
        reason: String
    ) {
        val session = _activeRoleSession.value
        val safeReason = reason.trim()
        if (safeReason.length < 4) {
            _feedbackMessage.value = "Veuillez renseigner un motif clair (au moins 4 caractères)."
            return
        }
        val agency = session.isolatedAgency
            ?: (companyState.value as? UiState.Success)?.data?.agencies?.firstOrNull()
            ?: "Agence Principale"
        val cleanRef = resourceRef.trim().ifBlank { "OP-${System.currentTimeMillis() % 100000}" }.take(80)
        val req = ApprovalRequestRecord(
            agencyName = agency,
            requestedBy = session.operatorName,
            requestedByRole = session.role.labelFr,
            operationType = operationType.name,
            resourceRef = cleanRef,
            amountFcfa = amountFcfa.coerceAtLeast(0L),
            ceilingFcfa = ceilingFcfa.coerceAtLeast(0L),
            reason = safeReason,
            payloadHash = AuthorizationEngine.computePayloadHash(operationType.name, cleanRef, amountFcfa, agency),
            status = ApprovalStatus.PENDING.name
        )
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.submitApprovalRequest(currentUserId, req)
            _isBusy.value = false
            if (res.isSuccess) {
                recordAudit(
                    action = "Demande de validation soumise : ${operationType.labelFr} (${formatMoney(amountFcfa)}) — $safeReason",
                    allowed = true
                )
            }
            showResult(res, "Demande transmise à l'Admin Pressing pour validation.")
        }
    }

    fun reviewApprovalRequest(
        request: ApprovalRequestRecord,
        approve: Boolean,
        note: String
    ) {
        val reviewer = _activeRoleSession.value
        when (val decision = AuthorizationEngine.validateApprovalReview(reviewer, request)) {
            is AuthorizationDecision.Denied -> {
                recordAudit(
                    action = "Validation bloquée sur ${request.resourceRef} : ${decision.reasonFr}",
                    allowed = false
                )
                _feedbackMessage.value = decision.reasonFr
                return
            }
            is AuthorizationDecision.RequiresApproval -> {
                _feedbackMessage.value = decision.reasonFr
                return
            }
            AuthorizationDecision.Allowed -> Unit
        }
        val targetStatus = if (approve) ApprovalStatus.EXECUTED else ApprovalStatus.REJECTED
        val execTs = if (approve) System.currentTimeMillis() else 0L
        val safeNote = note.trim().ifBlank { if (approve) "Approuvée et exécutée" else "Rejetée par l'administrateur" }
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.reviewApprovalRequest(
                userId = currentUserId,
                requestId = request.id,
                newStatus = targetStatus,
                reviewedBy = reviewer.operatorName,
                reviewNote = safeNote,
                executedAtMillis = execTs
            )
            var sideEffectNote = ""
            if (approve && res.isSuccess) {
                val allOrders = (ordersState.value as? UiState.Success)?.data.orEmpty()
                when (request.operationEnum()) {
                    SensitiveOperationType.REFUND -> {
                        repository.addAccountingEntry(
                            currentUserId,
                            AccountingEntry(
                                reference = "RMB-${request.resourceRef.takeLast(8)}-${execTs % 1000}",
                                entryType = "REFUND",
                                category = "Remboursement approuvé",
                                syscohadaAccount = "709",
                                label = "Remboursement ${request.resourceRef} · validé par ${reviewer.operatorName}",
                                amount = request.amountFcfa,
                                paymentMethod = PaymentMethod.ESPECES.name,
                                counterparty = request.requestedBy,
                                agencyName = request.agencyName
                            )
                        )
                        sideEffectNote = " Écriture SYSCOHADA 709 générée."
                    }
                    SensitiveOperationType.LARGE_EXPENSE,
                    SensitiveOperationType.CASH_ADJUSTMENT -> {
                        val isExpense = request.operationEnum() == SensitiveOperationType.LARGE_EXPENSE
                        repository.addAccountingEntry(
                            currentUserId,
                            AccountingEntry(
                                reference = "${if (isExpense) "DEP" else "CAJ"}-${execTs % 100000}",
                                entryType = "EXPENSE",
                                category = request.operationEnum().labelFr,
                                syscohadaAccount = if (isExpense) "604" else "571",
                                label = "${request.operationEnum().labelFr} ${request.resourceRef} · ${request.reason}".take(200),
                                amount = request.amountFcfa,
                                paymentMethod = PaymentMethod.ESPECES.name,
                                counterparty = request.requestedBy,
                                agencyName = request.agencyName
                            )
                        )
                        sideEffectNote = " Écriture comptable comptabilisée."
                    }
                    SensitiveOperationType.ORDER_CANCELLATION -> {
                        val targetOrder = allOrders.firstOrNull {
                            it.orderNumber.equals(request.resourceRef, ignoreCase = true)
                        }
                        if (targetOrder != null && targetOrder.orderStatusEnum() != OrderStatus.CANCELLED) {
                            repository.cancelOrderReconciled(
                                userId = currentUserId,
                                order = targetOrder,
                                actorName = reviewer.operatorName,
                                reason = "${request.reason} ($safeNote)",
                                activeBookings = deliveryBookingsState.value
                            )
                            sideEffectNote = " Commande ${targetOrder.orderNumber} annulée et réconciliée."
                        }
                    }
                    SensitiveOperationType.EXCEPTIONAL_DISCOUNT -> {
                        val targetOrder = allOrders.firstOrNull {
                            it.orderNumber.equals(request.resourceRef, ignoreCase = true)
                        }
                        if (targetOrder != null) {
                            repository.appendOrderObservationNote(
                                userId = currentUserId,
                                order = targetOrder,
                                noteText = "Remise exceptionnelle approuvée (${request.amountFcfa}) par ${reviewer.operatorName} : $safeNote"
                            )
                            sideEffectNote = " Accord consigné sur ${targetOrder.orderNumber}."
                        }
                    }
                    SensitiveOperationType.STOCK_ADJUSTMENT,
                    SensitiveOperationType.PRICE_OVERRIDE -> Unit
                }
            }
            _isBusy.value = false
            if (res.isSuccess) {
                recordAudit(
                    action = "${if (approve) "Demande approuvée & exécutée" else "Demande rejetée"} : ${request.operationEnum().labelFr} (${formatMoney(request.amountFcfa)})$sideEffectNote",
                    allowed = approve,
                    persistToFirestore = true
                )
            }
            showResult(
                res,
                if (approve) "Demande approuvée, exécutée et journalisée.$sideEffectNote"
                else "Demande rejetée et motif enregistré."
            )
        }
    }

    fun startSupportSession(ticketId: String, reason: String, durationMinutes: Int = 30) {
        val session = _activeRoleSession.value
        if (!session.isSuperAdmin) {
            _feedbackMessage.value = "Session d'assistance réservée au Super-Admin."
            return
        }
        if (ticketId.isBlank() || reason.trim().length < 5) {
            _feedbackMessage.value = "Numéro de ticket et motif obligatoires pour une session d'assistance."
            return
        }
        val now = System.currentTimeMillis()
        val companyName = (companyState.value as? UiState.Success)?.data?.companyName ?: "Entreprise"
        _supportSession.value = SupportAccessSession(
            ticketId = ticketId.trim(),
            superAdminName = session.operatorName,
            targetCompanyName = companyName,
            reason = reason.trim(),
            startsAtMillis = now,
            expiresAtMillis = now + durationMinutes.coerceIn(5, 120) * 60_000L,
            readOnly = true,
            revoked = false
        )
        recordAudit(
            action = "Session d'assistance Super-Admin ouverte (Ticket #${ticketId.trim()}, lecture seule, ${durationMinutes} min) — ${reason.trim()}",
            allowed = true
        )
    }

    fun revokeSupportSession() {
        val current = _supportSession.value ?: return
        _supportSession.value = null
        recordAudit(
            action = "Session d'assistance Super-Admin révoquée (Ticket #${current.ticketId})",
            allowed = true
        )
        _feedbackMessage.value = "Session d'assistance révoquée immédiatement."
    }

    fun ensureAdminExistsIfSuperAdmin() {
        if (!PlatformSuperAdminConfig.isPlatformSuperAdminEmail(currentUserEmail)) return
        viewModelScope.launch {
            val manager = AdminProvisioningManager(
                firestoreProfileSeeder = { uid, email ->
                    repository.ensureSuperAdminCompanyProfile(uid, email)
                }
            )
            manager.ensureAdminExists()
            appContext?.let { ctx ->
                AdminBootstrap.ensureAdminExists(ctx)
            }
        }
    }

    fun clearGeniusPayState() {
        _geniusPayState.value = GeniusPayUiState.Idle
    }

    fun startGeniusPaySubscriptionRenewal(
        plan: SubscriptionPlan,
        billingCycle: String
    ) {
        val session = _activeRoleSession.value
        if (session.role != WorkspaceRole.DIRECTEUR && !session.isSuperAdmin) {
            recordAudit(
                action = "Tentative non autorisée de réabonnement en ligne (${plan.labelFr})",
                allowed = false
            )
            _feedbackMessage.value = "Seul l'Administrateur Pressing ou le Super-Admin peut payer un réabonnement."
            return
        }
        val currentState = _geniusPayState.value
        if (currentState is GeniusPayUiState.CreatingCheckout || currentState is GeniusPayUiState.Verifying) {
            return
        }
        val company = (companyState.value as? UiState.Success)?.data ?: CompanyConfig()
        val email = currentUserEmail.ifBlank { company.email }
        val phone = currentUserPhone.ifBlank { company.phone }
        val customerName = safeUserDisplayName.ifBlank { company.companyName }

        viewModelScope.launch {
            _geniusPayState.value = GeniusPayUiState.CreatingCheckout
            val result = geniusPayRepository.initiateSubscriptionRenewal(
                companyName = company.companyName,
                customerName = customerName,
                customerEmail = email,
                customerPhone = phone,
                plan = plan,
                billingCycle = billingCycle,
                tenantUid = currentUserId
            )
            result.onSuccess { checkout ->
                val paymentRecord = SubscriptionPaymentRecord(
                    userId = currentUserId,
                    reference = checkout.reference,
                    provider = "GENIUSPAY",
                    mode = checkout.mode,
                    plan = checkout.plan.name,
                    billingCycle = checkout.billingCycle,
                    amountFcfa = checkout.amountFcfa,
                    currency = checkout.currency,
                    status = SubscriptionPaymentStatus.PENDING.name,
                    checkoutUrl = checkout.checkoutUrl,
                    customerEmail = email,
                    customerPhone = phone
                )
                repository.saveSubscriptionPayment(currentUserId, paymentRecord)
                recordAudit(
                    action = "Paiement réabonnement GeniusPay initié : ${checkout.plan.labelFr} (${checkout.billingCycle}) — ${formatMoney(checkout.amountFcfa)} · Réf ${checkout.reference}",
                    allowed = true
                )
                _geniusPayState.value = GeniusPayUiState.CheckoutReady(checkout)
                _feedbackMessage.value = "Lien de paiement GeniusPay prêt (Réf. ${checkout.reference})."
            }.onFailure { err ->
                val msg = err.message ?: "Impossible d'initialiser le paiement GeniusPay."
                _geniusPayState.value = GeniusPayUiState.Error(msg)
                _feedbackMessage.value = msg
            }
        }
    }

    fun verifyGeniusPaySubscriptionPayment(
        reference: String,
        plan: SubscriptionPlan,
        billingCycle: String,
        amountFcfa: Long
    ) {
        val currentState = _geniusPayState.value
        if (currentState is GeniusPayUiState.Verifying || currentState is GeniusPayUiState.CreatingCheckout) {
            return
        }
        viewModelScope.launch {
            _geniusPayState.value = GeniusPayUiState.Verifying(reference)
            val result = geniusPayRepository.verifyPaymentStatus(reference)
            result.onSuccess { paymentStatus ->
                when (paymentStatus) {
                    SubscriptionPaymentStatus.COMPLETED -> {
                        repository.updateSubscriptionPaymentStatus(currentUserId, reference, SubscriptionPaymentStatus.COMPLETED)
                        val company = (companyState.value as? UiState.Success)?.data ?: CompanyConfig()
                        val activated = company.copy(
                            subscriptionPlan = plan.name,
                            subscriptionBilling = billingCycle,
                            subscriptionStatus = "ACTIVE"
                        )
                        repository.saveCompanyConfig(currentUserId, activated)
                        recordAudit(
                            action = "Réabonnement GeniusPay confirmé et activé : ${plan.labelFr} ($billingCycle) — ${formatMoney(amountFcfa)} · Réf $reference",
                            allowed = true
                        )
                        _geniusPayState.value = GeniusPayUiState.Paid(
                            reference = reference,
                            plan = plan,
                            billingCycle = billingCycle,
                            amountFcfa = amountFcfa
                        )
                        _feedbackMessage.value = "Paiement GeniusPay confirmé ! Abonnement ${plan.labelFr} activé."
                    }
                    SubscriptionPaymentStatus.PENDING -> {
                        _geniusPayState.value = GeniusPayUiState.Error(
                            "Paiement encore en attente chez GeniusPay (Réf. $reference). Finalisez sur la page GeniusPay puis revérifiez."
                        )
                    }
                    SubscriptionPaymentStatus.FAILED,
                    SubscriptionPaymentStatus.CANCELLED -> {
                        repository.updateSubscriptionPaymentStatus(currentUserId, reference, paymentStatus)
                        recordAudit(
                            action = "Réabonnement GeniusPay ${paymentStatus.labelFr.lowercase()} · Réf $reference",
                            allowed = false
                        )
                        _geniusPayState.value = GeniusPayUiState.Error(
                            "Paiement ${paymentStatus.labelFr.lowercase()} par GeniusPay (Réf. $reference)."
                        )
                    }
                }
            }.onFailure { err ->
                val msg = err.message ?: "Impossible de vérifier le statut GeniusPay."
                _geniusPayState.value = GeniusPayUiState.Error(msg)
                _feedbackMessage.value = msg
            }
        }
    }

    // --- GRANULAR AGENT DELEGATION MANAGEMENT ---

    fun saveAgentDelegation(delegation: AgentDelegation) {
        val actor = _activeRoleSession.value
        val withGrantor = delegation.copy(grantedBy = actor.operatorName)
        when (val decision = DelegationPolicyValidator.validate(actor, withGrantor)) {
            is AuthorizationDecision.Denied -> {
                recordAudit(
                    action = "Délégation refusée pour ${delegation.delegateName} : ${decision.reasonFr}",
                    allowed = false
                )
                _feedbackMessage.value = decision.reasonFr
                return
            }
            is AuthorizationDecision.RequiresApproval -> {
                _feedbackMessage.value = decision.reasonFr
                return
            }
            AuthorizationDecision.Allowed -> Unit
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.saveAgentDelegation(currentUserId, withGrantor)
            _isBusy.value = false
            if (res.isSuccess) {
                recordAudit(
                    action = "Délégation granulaire accordée à ${withGrantor.delegateName} (${withGrantor.effectiveDelegatedCodes().size} permissions atomiques)",
                    allowed = true
                )
            }
            showResult(res, "Délégation granulaire enregistrée pour ${withGrantor.delegateName}.")
        }
    }

    fun revokeAgentDelegation(delegation: AgentDelegation) {
        val actor = _activeRoleSession.value
        if (actor.role != WorkspaceRole.DIRECTEUR && !actor.isSuperAdmin) {
            recordAudit(
                action = "Tentative non autorisée de révocation de délégation (${delegation.delegateName})",
                allowed = false
            )
            _feedbackMessage.value = "Seul l'Admin Pressing ou le Super-Admin peut révoquer une délégation."
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.revokeAgentDelegation(currentUserId, delegation.id)
            _isBusy.value = false
            if (res.isSuccess) {
                recordAudit(
                    action = "Délégation granulaire révoquée immédiatement pour ${delegation.delegateName}",
                    allowed = true
                )
            }
            showResult(res, "Délégation révoquée pour ${delegation.delegateName}.")
        }
    }

    // --- DELIVERY SCHEDULING (MANAGER SLOTS + CLIENT RESERVATION) ---

    fun saveDeliverySlot(slot: DeliverySlot) {
        if (!requirePermission(AccessPermission.MANAGE_DELIVERY_RUNS, "Configurer les créneaux de livraison")) return
        val validationError = DeliverySlotAvailability.validateSlotInput(slot)
        if (validationError != null) {
            _feedbackMessage.value = validationError
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.saveDeliverySlot(currentUserId, slot)
            _isBusy.value = false
            if (res.isSuccess) {
                recordAudit(
                    action = "Créneau livraison configuré : ${slot.dateIso} ${slot.timeRangeLabel} (${slot.zone}, max ${slot.maxCapacity})",
                    allowed = true
                )
            }
            showResult(res, "Créneau de livraison ${slot.dateIso} (${slot.timeRangeLabel}) enregistré.")
        }
    }

    fun toggleDeliverySlotActive(slot: DeliverySlot, active: Boolean) {
        if (!requirePermission(AccessPermission.MANAGE_DELIVERY_RUNS, "Activer/suspendre un créneau")) return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.toggleDeliverySlotActive(currentUserId, slot.id, active)
            _isBusy.value = false
            showResult(
                res,
                if (active) "Créneau réactivé (${slot.dateIso} ${slot.timeRangeLabel})."
                else "Créneau mis en pause (${slot.dateIso} ${slot.timeRangeLabel})."
            )
        }
    }

    fun deleteDeliverySlot(slot: DeliverySlot) {
        if (!requirePermission(AccessPermission.MANAGE_DELIVERY_RUNS, "Supprimer un créneau")) return
        if (slot.bookedCount > 0) {
            _feedbackMessage.value = "Impossible de supprimer un créneau ayant déjà ${slot.bookedCount} livraison(s) planifiée(s)."
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.deleteDeliverySlot(currentUserId, slot.id)
            _isBusy.value = false
            showResult(res, "Créneau supprimé.")
        }
    }

    fun generateStandardDeliveryWeek(
        agencyName: String,
        zone: String,
        driverName: String,
        maxCapacityPerSlot: Int = 6
    ) {
        if (!requirePermission(AccessPermission.MANAGE_DELIVERY_RUNS, "Générer des créneaux de livraison")) return
        val dates = DeliverySlotAvailability.upcomingDateChoices(daysAhead = 5).map { it.first }
        val windows = listOf("09:00" to "11:00", "14:00" to "16:00", "17:00" to "19:00")
        val existingKeys = deliverySlotsState.value.map { "${it.dateIso}|${it.startTime}|${it.endTime}" }.toSet()
        viewModelScope.launch {
            _isBusy.value = true
            var createdCount = 0
            for (d in dates) {
                for ((start, end) in windows) {
                    val key = "$d|$start|$end"
                    if (key !in existingKeys) {
                        val slot = DeliverySlot(
                            agencyName = agencyName.ifBlank { "Agence Principale" },
                            dateIso = d,
                            startTime = start,
                            endTime = end,
                            zone = zone.ifBlank { "Centre & Périphérie" },
                            driverName = driverName.ifBlank { "Livreur Pressing" },
                            maxCapacity = maxCapacityPerSlot.coerceIn(1, 200),
                            active = true
                        )
                        val r = repository.saveDeliverySlot(currentUserId, slot)
                        if (r.isSuccess) createdCount++
                    }
                }
            }
            _isBusy.value = false
            _feedbackMessage.value = if (createdCount > 0) {
                "$createdCount créneau(x) de livraison générés pour les 5 prochains jours."
            } else {
                "Tous les créneaux standard des 5 prochains jours existent déjà."
            }
        }
    }

    fun bookClientDeliverySlot(
        slot: DeliverySlot,
        orderNumber: String,
        trackingToken: String,
        clientName: String,
        clientPhone: String,
        deliveryAddress: String,
        notes: String = "",
        onBooked: (DeliveryBooking) -> Unit = {}
    ) {
        if (!slot.isAvailableForBooking) {
            _feedbackMessage.value = "Ce créneau est complet ou inactif. Sélectionnez une autre plage horaire."
            return
        }
        if (clientName.isBlank() || deliveryAddress.isBlank()) {
            _feedbackMessage.value = "Veuillez renseigner le nom et l'adresse exacte de livraison."
            return
        }
        val booking = DeliveryBooking(
            slotId = slot.id,
            orderNumber = orderNumber.trim(),
            trackingToken = trackingToken.trim(),
            clientName = clientName.trim(),
            clientPhone = clientPhone.trim(),
            deliveryAddress = deliveryAddress.trim(),
            deliveryZone = slot.zone,
            agencyName = slot.agencyName,
            dateIso = slot.dateIso,
            timeRange = slot.timeRangeLabel,
            status = DeliveryBookingStatus.SCHEDULED.name,
            notes = notes.trim()
        )
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.bookDeliverySlot(currentUserId, slot.id, booking)
            _isBusy.value = false
            res.onSuccess { newId ->
                val confirmed = booking.copy(id = newId)
                recordAudit(
                    action = "Livraison planifiée le ${slot.dateIso} (${slot.timeRangeLabel}) pour ${clientName.trim()} (${orderNumber.ifBlank { "Collecte/Livraison" }})",
                    allowed = true
                )
                _feedbackMessage.value = "Livraison confirmée pour le ${DeliverySlotAvailability.formatDateFriendlyFr(slot.dateIso)} (${slot.timeRangeLabel})."
                onBooked(confirmed)
            }.onFailure { err ->
                _feedbackMessage.value = err.message ?: "Impossible de réserver ce créneau."
            }
        }
    }

    fun updateDeliveryBookingStatus(
        booking: DeliveryBooking,
        newStatus: DeliveryBookingStatus
    ) {
        if (!requirePermission(AccessPermission.MANAGE_DELIVERY_RUNS, "Mettre à jour une livraison planifiée")) return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.updateDeliveryBookingStatus(
                userId = currentUserId,
                bookingId = booking.id,
                slotId = booking.slotId,
                newStatus = newStatus
            )
            _isBusy.value = false
            showResult(res, "Statut de la livraison mis à jour (${newStatus.labelFr}).")
        }
    }
}
