package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.formatDateMillis
import com.example.core.formatMoney
import com.example.core.openMapIntent
import com.example.core.shareTextIntent
import com.example.data.AccessPermission
import com.example.data.AccountingEntry
import com.example.data.ActiveRoleSession
import com.example.data.AuthUserProfile
import com.example.data.ClaimRecord
import com.example.data.ClientPortalOrderView
import com.example.data.ClientRecord
import com.example.data.CompanyConfig
import com.example.data.DeliverySlot
import com.example.data.OrderStatus
import com.example.data.PressingOrder
import com.example.data.QrCodeValidator
import com.example.data.RolePermissionMatrix
import com.example.data.ServiceItem
import com.example.data.SubscriptionPlan
import com.example.data.SupportAccessSession
import com.example.data.TrackingTokenGenerator
import com.example.data.WorkspaceRole
import android.content.Intent
import android.net.Uri
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.OpenInNew
import com.example.data.GeniusPayRuntimeConfig
import com.example.data.GeniusPayUrlValidator
import com.example.data.PlatformSuperAdminConfig
import com.example.data.SubscriptionPaymentRecord
import com.example.data.SubscriptionPaymentStatus
import com.example.data.SubscriptionRenewalPricing
import com.example.ui.components.ClientDeliverySlotSchedulerCard
import com.example.ui.components.GestionProBrandHeader
import com.example.ui.components.HorizontalOrderTimeline
import com.example.ui.components.OrderStatusChip
import com.example.ui.viewmodel.GeniusPayUiState
import com.example.ui.components.PaymentStatusChip
import com.example.ui.components.QrBarcodeScannerDialog
import com.example.ui.components.RoleBadgeChip
import com.example.ui.theme.AfricaGold
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.SoftBlueContainer
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonDanger
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.PastelBlueBorder
import com.example.ui.theme.PastelBlueTint
import com.example.ui.theme.RoyalBlue
import com.example.ui.viewmodel.AiStreamState
import com.example.ui.viewmodel.AuthUiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AiAssistantScreen(
    aiState: AiStreamState,
    activeSession: ActiveRoleSession = ActiveRoleSession(),
    onAskQuestion: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    var prompt by remember { mutableStateOf("") }
    val canSeeFinances = activeSession.canViewFinancialAmounts

    val quickPrompts = if (canSeeFinances) {
        listOf(
            "Analyse ma rentabilité et mes créances clients",
            "Quelles commandes risquent d'être en retard ?",
            "Prévision de mes besoins en lessive et stocks",
            "Génère un rapport financier exécutif en français",
            "Propose 3 idées de promotions pour fidéliser mes clients"
        )
    } else {
        listOf(
            "Quelles commandes risquent d'être en retard ?",
            "Priorités contrôle qualité et retouches SAV aujourd'hui",
            "Conseils détachage pour tissus délicats (bazin, soie)",
            "Comment réduire les réclamations qualité en atelier ?"
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = AfricaGold)
                        Text("Assistant IA Pressing Pro", fontWeight = FontWeight.Bold)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Retour", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MidnightNavy, titleContentColor = Color.White)
            )
        }
    ) { inner ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(inner)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = PastelBlueTint,
                border = BorderStroke(1.dp, PastelBlueBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Contexte IA strictement isolé", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MidnightNavy)
                        Text(
                            if (canSeeFinances) activeSession.scopeLabel()
                            else "${activeSession.scopeLabel()} · Données financières masquées",
                            style = MaterialTheme.typography.labelSmall,
                            color = RoyalBlue
                        )
                    }
                    RoleBadgeChip(role = activeSession.role)
                }
            }

            Surface(shape = RoundedCornerShape(14.dp), color = AmberContainer, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Assistant opérationnel connecté en temps réel à vos données isolées Firestore. Toute décision financière ou traitement textile critique nécessite validation humaine.",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(12.dp)
                )
            }

            Text("Analyses rapides :", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                quickPrompts.forEach { q ->
                    FilterChip(
                        selected = false,
                        onClick = {
                            prompt = q
                            onAskQuestion(q)
                        },
                        label = { Text(q, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = prompt,
                    onValueChange = { prompt = it },
                    placeholder = { Text("Posez une question sur votre pressing...") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_prompt_input"),
                    maxLines = 3
                )
                Button(
                    onClick = { if (prompt.isNotBlank()) onAskQuestion(prompt.trim()) },
                    enabled = prompt.isNotBlank() && aiState !is AiStreamState.Loading,
                    modifier = Modifier
                        .heightIn(min = 52.dp)
                        .testTag("ai_send_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Envoyer")
                }
            }

            when (aiState) {
                AiStreamState.Idle -> {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Text(
                            text = "Sélectionnez une analyse rapide ci-dessus ou interrogez directement vos données de commandes, caisse, stocks et rentabilité.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
                AiStreamState.Loading -> {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp))
                            Text("Analyse Gemini en cours sur vos données...")
                        }
                    }
                }
                is AiStreamState.Streaming -> {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(1.dp, RoyalBlue)
                    ) {
                        Text(aiState.text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(16.dp))
                    }
                }
                is AiStreamState.Success -> {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(1.dp, EmeraldSuccess)
                    ) {
                        Text(aiState.text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(16.dp))
                    }
                }
                is AiStreamState.Error -> {
                    Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.errorContainer, modifier = Modifier.fillMaxWidth()) {
                        Text(aiState.message, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(14.dp))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ClientPortalScreen(
    company: CompanyConfig,
    orders: List<PressingOrder>,
    services: List<ServiceItem>,
    deliverySlots: List<DeliverySlot> = emptyList(),
    isBusy: Boolean = false,
    onBookDeliverySlot: (
        slot: DeliverySlot,
        orderNumber: String,
        trackingToken: String,
        clientName: String,
        clientPhone: String,
        deliveryAddress: String,
        notes: String
    ) -> Unit = { _, _, _, _, _, _, _ -> },
    onCreateClaim: (ClaimRecord) -> Unit = {},
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    var trackingQuery by remember { mutableStateOf("") }
    var showSupportTicketDialog by remember { mutableStateOf(false) }
    var showTokenScanner by remember { mutableStateOf(false) }
    var scanError by remember { mutableStateOf<String?>(null) }

    // Strict, non-enumerable token verification: returns ONLY sanitized ClientPortalOrderView
    val normalizedToken = trackingQuery.trim().uppercase()
    val hasValidTokenSyntax = TrackingTokenGenerator.isValidFormat(normalizedToken)
    val sanitizedOrderView = remember(normalizedToken, orders) {
        ClientPortalOrderView.findByExactToken(orders, normalizedToken)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Portail Client · ${company.companyName}", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Retour", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MidnightNavy, titleContentColor = Color.White)
            )
        }
    ) { inner ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(inner),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MidnightNavy)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GestionProBrandHeader(compact = true)
                        Text(
                            text = "Vos vêtements entre de bonnes mains !",
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            softWrap = true
                        )
                        Text(
                            text = "Suivi sécurisé par code privé (TRK-XXXX-XXXX-XXXX) imprimé sur votre reçu à ${company.commune.ifBlank { company.city }}.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFD5E1FF),
                            softWrap = true
                        )
                        Button(
                            onClick = { showSupportTicketDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = AfricaGold, contentColor = MidnightNavy),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Demander une collecte / Support →", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = trackingQuery,
                            onValueChange = {
                                trackingQuery = it.uppercase().take(24)
                                scanError = null
                            },
                            label = { Text("Code de suivi privé (TRK-XXXX-XXXX-XXXX)") },
                            leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("client_portal_tracking_token_input")
                        )
                        Button(
                            onClick = { showTokenScanner = true },
                            modifier = Modifier
                                .heightIn(min = 52.dp)
                                .testTag("client_portal_scan_qr_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue)
                        ) {
                            Icon(Icons.Rounded.QrCodeScanner, contentDescription = "Scanner le QR reçu")
                        }
                    }
                    scanError?.let { err ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = CrimsonContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = err,
                                style = MaterialTheme.typography.bodySmall,
                                color = CrimsonDanger,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }

            if (sanitizedOrderView != null) {
                item {
                    val stepIdx = sanitizedOrderView.status.stepIndex
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("client_portal_verified_order_card"),
                        border = BorderStroke(1.dp, RoyalBlue),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(sanitizedOrderView.orderNumber, fontWeight = FontWeight.ExtraBold, color = RoyalBlue)
                                OrderStatusChip(sanitizedOrderView.status, sanitizedOrderView.isLate)
                            }
                            Text("Titulaire : ${sanitizedOrderView.maskedClientLabel}", fontWeight = FontWeight.SemiBold)
                            Text("Agence : ${sanitizedOrderView.agencyName} · ${sanitizedOrderView.itemCount} pièce(s)", style = MaterialTheme.typography.bodySmall)
                            Text("Disponibilité estimée : ${formatDateMillis(sanitizedOrderView.dueDateMillis)}", style = MaterialTheme.typography.bodySmall)
                            HorizontalOrderTimeline(currentStepIndex = stepIdx)
                            HorizontalDivider()
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                PaymentStatusChip(sanitizedOrderView.paymentStatus)
                                Text("Reste à régler : ${formatMoney(sanitizedOrderView.remainingAmount, company.currency)}", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            } else {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = PastelBlueTint,
                        border = BorderStroke(1.dp, PastelBlueBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(20.dp))
                            Text(
                                text = when {
                                    normalizedToken.isBlank() ->
                                        "Confidentialité protégée : saisissez le code privé imprimé sur votre reçu client (TRK-XXXX-XXXX-XXXX) ou scannez le QR code pour consulter votre commande."
                                    !hasValidTokenSyntax ->
                                        "Format attendu : TRK-XXXX-XXXX-XXXX. Les recherches par nom ou téléphone sont désactivées pour protéger la vie privée des clients."
                                    else ->
                                        "Aucune commande trouvée pour ce code de suivi. Vérifiez le code imprimé sur votre ticket de dépôt."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MidnightNavy,
                                softWrap = true
                            )
                        }
                    }
                }
            }

            item {
                ClientDeliverySlotSchedulerCard(
                    deliverySlots = deliverySlots,
                    defaultOrderNumber = sanitizedOrderView?.orderNumber.orEmpty(),
                    defaultTrackingToken = if (sanitizedOrderView != null) normalizedToken else "",
                    defaultAddress = company.commune.ifBlank { company.city },
                    agencyFilter = sanitizedOrderView?.agencyName,
                    isBusy = isBusy,
                    onBookSlot = onBookDeliverySlot
                )
            }

            item {
                Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Localisation & Horaires du Pressing", fontWeight = FontWeight.Bold)
                        Text("${company.address.ifBlank { company.commune }}, ${company.city}", style = MaterialTheme.typography.bodySmall)
                        Text("Horaires : ${company.openingHours}", style = MaterialTheme.typography.bodySmall)
                        Text("Contact : ${company.phone}", style = MaterialTheme.typography.bodySmall, color = RoyalBlue)
                        OutlinedButton(
                            onClick = { openMapIntent(context, company.latitude, company.longitude, company.companyName) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Itinéraire vers le pressing")
                        }
                    }
                }
            }

            item {
                Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Tarifs publics (${company.currency})", fontWeight = FontWeight.Bold)
                        services.filter { it.available }.forEach { srv ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${srv.name} (${srv.treatmentType})", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f).padding(end = 8.dp), softWrap = true)
                                Text(formatMoney(srv.unitPrice, company.currency), fontWeight = FontWeight.Bold, color = RoyalBlue)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showTokenScanner) {
        QrBarcodeScannerDialog(
            title = "Scanner votre ticket client",
            subtitle = "Pointez la caméra vers le QR code de votre reçu de dépôt.",
            onCodeScanned = { rawCode ->
                showTokenScanner = false
                val extracted = QrCodeValidator.extractTrackingToken(rawCode)
                if (extracted != null) {
                    trackingQuery = extracted
                    scanError = null
                } else {
                    scanError = "Ce QR code ne contient pas de code de suivi client valide (format TRK-XXXX-XXXX-XXXX)."
                }
            },
            onDismiss = { showTokenScanner = false }
        )
    }

    if (showSupportTicketDialog) {
        var clientName by remember { mutableStateOf("") }
        var orderNum by remember { mutableStateOf(sanitizedOrderView?.orderNumber ?: "") }
        var subject by remember { mutableStateOf("Demande de collecte / Assistance") }
        var message by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSupportTicketDialog = false },
            title = { Text("Nouveau Ticket Support / Collecte", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = clientName, onValueChange = { clientName = it }, label = { Text("Votre nom *") }, singleLine = true)
                    OutlinedTextField(value = orderNum, onValueChange = { orderNum = it }, label = { Text("N° Commande (optionnel)") }, singleLine = true)
                    OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Sujet *") }, singleLine = true)
                    OutlinedTextField(value = message, onValueChange = { message = it }, label = { Text("Votre message / Adresse de collecte *") }, minLines = 3)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (clientName.isNotBlank() && subject.isNotBlank() && message.isNotBlank()) {
                            onCreateClaim(
                                ClaimRecord(
                                    orderNumber = orderNum.trim(),
                                    clientName = clientName.trim(),
                                    subject = subject.trim(),
                                    description = message.trim(),
                                    severity = "MEDIUM"
                                )
                            )
                            showSupportTicketDialog = false
                        }
                    },
                    enabled = clientName.isNotBlank() && subject.isNotBlank() && message.isNotBlank(),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Envoyer le message") }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showSupportTicketDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Annuler") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SaasAdminScreen(
    company: CompanyConfig,
    orders: List<PressingOrder>,
    clients: List<ClientRecord>,
    transactions: List<AccountingEntry>,
    activeSupportSession: com.example.data.SupportAccessSession? = null,
    isSuperAdmin: Boolean = false,
    geniusPayState: GeniusPayUiState = GeniusPayUiState.Idle,
    geniusPayConfig: GeniusPayRuntimeConfig = GeniusPayRuntimeConfig(),
    subscriptionPayments: List<SubscriptionPaymentRecord> = emptyList(),
    onPaySubscriptionOnline: (SubscriptionPlan, String) -> Unit = { _, _ -> },
    onVerifySubscriptionPayment: (String, SubscriptionPlan, String, Long) -> Unit = { _, _, _, _ -> },
    onDismissGeniusPayState: () -> Unit = {},
    onStartSupportSession: (String, String, Int) -> Unit = { _, _, _ -> },
    onRevokeSupportSession: () -> Unit = {},
    onUpdateCompany: (CompanyConfig) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    var selectedPlan by remember { mutableStateOf(SubscriptionPlan.fromRaw(company.subscriptionPlan)) }
    var selectedBilling by remember { mutableStateOf(company.subscriptionBilling) }
    var supportTicketId by remember { mutableStateOf("SUP-2026-01") }
    var supportReason by remember { mutableStateOf("") }
    var supportDurationMin by remember { mutableIntStateOf(30) }
    val renewalQuote = remember(selectedPlan, selectedBilling) {
        SubscriptionRenewalPricing.computeQuote(selectedPlan, selectedBilling)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Super-Admin SaaS & Abonnements", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Retour", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MidnightNavy, titleContentColor = Color.White)
            )
        }
    ) { inner ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(inner)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            var newAgencyName by remember { mutableStateOf("") }
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MidnightNavy)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    GestionProBrandHeader(compact = true)
                    Text("Espace Tenant : ${company.companyName}", color = Color.White, fontWeight = FontWeight.Bold)
                    Text("Statut SaaS : ${company.subscriptionStatus} · Formule ${selectedPlan.labelFr}", color = AfricaGold, style = MaterialTheme.typography.bodySmall)
                    if (isSuperAdmin) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = AfricaGold.copy(alpha = 0.2f),
                            border = BorderStroke(1.dp, AfricaGold)
                        ) {
                            Text(
                                text = "Super-Admin Plateforme : ${PlatformSuperAdminConfig.SUPER_ADMIN_EMAIL}",
                                color = AfricaGold,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Text("${company.agencies.size} entité(s)/agence(s) · ${clients.size} clients · ${orders.size} commandes · ${transactions.size} écritures", color = Color(0xFFCCD9FF), style = MaterialTheme.typography.labelSmall)
                }
            }

            // Audited Read-Only Super-Admin Support Session Card (Section 3.9)
            if (isSuperAdmin) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, AfricaGold)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Session d'assistance Super-Admin (Lecture seule auditée)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MidnightNavy
                        )
                        Text(
                            text = "Tout accès de support est limité dans le temps, rattaché à un ticket d'assistance, journalisé intégralement et révocable immédiatement.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (activeSupportSession != null && activeSupportSession.isValidAt()) {
                            Surface(shape = RoundedCornerShape(12.dp), color = EmeraldContainer, modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "Session active · Ticket #${activeSupportSession.ticketId} (Lecture seule)",
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF065F46),
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                    Text(
                                        text = "Motif : ${activeSupportSession.reason}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFF065F46)
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = onRevokeSupportSession,
                                border = BorderStroke(1.dp, CrimsonDanger),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) {
                                Text("Révoquer immédiatement la session d'assistance", color = CrimsonDanger, fontWeight = FontWeight.Bold)
                            }
                        } else {
                            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                                if (maxWidth < 380.dp) {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = supportTicketId,
                                            onValueChange = { supportTicketId = it.take(30) },
                                            label = { Text("N° Ticket") },
                                            singleLine = true,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        OutlinedTextField(
                                            value = supportReason,
                                            onValueChange = { supportReason = it.take(180) },
                                            label = { Text("Motif obligatoire") },
                                            singleLine = true,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                } else {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = supportTicketId,
                                            onValueChange = { supportTicketId = it.take(30) },
                                            label = { Text("N° Ticket") },
                                            singleLine = true,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.width(132.dp)
                                        )
                                        OutlinedTextField(
                                            value = supportReason,
                                            onValueChange = { supportReason = it.take(180) },
                                            label = { Text("Motif obligatoire") },
                                            singleLine = true,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(15, 30, 60).forEach { mins ->
                                    FilterChip(
                                        selected = supportDurationMin == mins,
                                        onClick = { supportDurationMin = mins },
                                        label = { Text("$mins min") },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                            }
                            Button(
                                onClick = {
                                    onStartSupportSession(supportTicketId, supportReason, supportDurationMin)
                                    supportReason = ""
                                },
                                enabled = supportTicketId.isNotBlank() && supportReason.trim().length >= 5,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MidnightNavy),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("saas_start_support_session_btn")
                            ) {
                                Text("Ouvrir session d'assistance auditée", color = AfricaGold, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Multi-Entity / Isolated Agencies Management Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, PastelBlueBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Business, contentDescription = null, tint = RoyalBlue)
                        Text("Entités & Agences Privées (${company.agencies.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        "Chaque agence dispose d'un périmètre isolé (commandes, caisse, tableau de bord et personnel dédiés).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    company.agencies.forEach { ag ->
                        val agOrders = orders.count { it.agencyName.equals(ag, ignoreCase = true) }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = PastelBlueTint,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    ag,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MidnightNavy,
                                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                                    softWrap = true
                                )
                                Text("$agOrders cmd", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = RoyalBlue)
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newAgencyName,
                            onValueChange = { newAgencyName = it },
                            placeholder = { Text("Ex : Agence Marcory Zone 4") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("saas_new_agency_input")
                        )
                        Button(
                            onClick = {
                                val trimmed = newAgencyName.trim()
                                if (trimmed.isNotBlank() && company.agencies.none { it.equals(trimmed, ignoreCase = true) }) {
                                    onUpdateCompany(company.copy(agencies = company.agencies + trimmed))
                                    newAgencyName = ""
                                }
                            },
                            enabled = newAgencyName.isNotBlank(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("saas_add_agency_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Ajouter une agence")
                        }
                    }
                }
            }

            Text("Formules & Tarifs SaaS Pressing Pro", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            SubscriptionPlan.entries.forEach { plan ->
                val isSelected = selectedPlan == plan
                Card(
                    onClick = { selectedPlan = plan },
                    modifier = Modifier.fillMaxWidth(),
                    border = BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) RoyalBlue else MaterialTheme.colorScheme.outlineVariant),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(plan.labelFr, fontWeight = FontWeight.Bold)
                            Text(plan.tagline, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text("${formatMoney(plan.monthlyFcfa, "FCFA")}/m", fontWeight = FontWeight.ExtraBold, color = RoyalBlue)
                    }
                }
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "MONTHLY" to "Mensuel",
                    "QUARTERLY" to "Trimestriel (-10%)",
                    "ANNUAL" to "Annuel (-20%)"
                ).forEach { (c, l) ->
                    FilterChip(selected = selectedBilling == c, onClick = { selectedBilling = c }, label = { Text(l) })
                }
            }

            // GeniusPay Online Subscription Renewal Payment Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("saas_geniuspay_payment_card"),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.5.dp, RoyalBlue.copy(alpha = 0.45f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f).padding(end = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.CreditCard, contentDescription = null, tint = RoyalBlue)
                            Text(
                                text = "Réabonnement en ligne GeniusPay",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MidnightNavy,
                                softWrap = true
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (geniusPayConfig.isConfigured) EmeraldContainer else AmberContainer
                        ) {
                            Text(
                                text = if (geniusPayConfig.isConfigured) {
                                    "Mode ${geniusPayConfig.normalizedMode.uppercase()}"
                                } else {
                                    "Clés à configurer"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (geniusPayConfig.isConfigured) Color(0xFF065F46) else Color(0xFF92400E),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Text(
                        text = "Wave · Orange Money · MTN MoMo · Moov Money · Carte bancaire via GeniusPay Côte d'Ivoire.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = PastelBlueTint,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${renewalQuote.plan.labelFr} · ${renewalQuote.periodLabelFr}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MidnightNavy
                                )
                                if (renewalQuote.discountPercent > 0) {
                                    Text(
                                        text = "Économie ${renewalQuote.discountPercent}% incluse",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = EmeraldSuccess,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                            Text(
                                text = formatMoney(renewalQuote.finalAmountFcfa, "FCFA"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = RoyalBlue
                            )
                        }
                    }

                    when (val gp = geniusPayState) {
                        is GeniusPayUiState.CheckoutReady -> {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = EmeraldContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Session GeniusPay prête · Réf ${gp.session.reference}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF065F46)
                                    )
                                    Button(
                                        onClick = {
                                            if (GeniusPayUrlValidator.isSafeCheckoutUrl(gp.session.checkoutUrl)) {
                                                runCatching {
                                                    context.startActivity(
                                                        Intent(Intent.ACTION_VIEW, Uri.parse(gp.session.checkoutUrl))
                                                    )
                                                }
                                            }
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = MidnightNavy),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("saas_geniuspay_open_checkout_button")
                                    ) {
                                        Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text("Ouvrir la page de paiement GeniusPay", fontWeight = FontWeight.Bold)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            onVerifySubscriptionPayment(
                                                gp.session.reference,
                                                gp.session.plan,
                                                gp.session.billingCycle,
                                                gp.session.amountFcfa
                                            )
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("saas_geniuspay_verify_button")
                                    ) {
                                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text("Vérifier la confirmation GeniusPay", fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }

                        is GeniusPayUiState.Paid -> {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = EmeraldContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = EmeraldSuccess)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Réabonnement ${gp.plan.labelFr} payé & activé",
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF065F46)
                                        )
                                        Text(
                                            text = "Réf. ${gp.reference} · ${formatMoney(gp.amountFcfa, "FCFA")}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFF065F46)
                                        )
                                    }
                                    TextButton(onClick = onDismissGeniusPayState) { Text("OK") }
                                }
                            }
                        }

                        is GeniusPayUiState.Error -> {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = CrimsonContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = gp.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFF991B1B),
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }

                        GeniusPayUiState.CreatingCheckout,
                        is GeniusPayUiState.Verifying,
                        GeniusPayUiState.Idle -> Unit
                    }

                    val isPaymentBusy = geniusPayState is GeniusPayUiState.CreatingCheckout ||
                        geniusPayState is GeniusPayUiState.Verifying

                    Button(
                        onClick = { onPaySubscriptionOnline(selectedPlan, selectedBilling) },
                        enabled = !isPaymentBusy,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("saas_geniuspay_checkout_button")
                    ) {
                        if (isPaymentBusy) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                if (geniusPayState is GeniusPayUiState.Verifying) {
                                    "Vérification GeniusPay..."
                                } else {
                                    "Initialisation GeniusPay..."
                                },
                                fontWeight = FontWeight.Bold
                            )
                        } else {
                            Icon(Icons.Rounded.CreditCard, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "Payer ${formatMoney(renewalQuote.finalAmountFcfa, "FCFA")} via GeniusPay",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    if (isSuperAdmin) {
                        OutlinedButton(
                            onClick = {
                                onUpdateCompany(
                                    company.copy(
                                        subscriptionPlan = selectedPlan.name,
                                        subscriptionBilling = selectedBilling,
                                        subscriptionStatus = "ACTIVE"
                                    )
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("saas_update_plan_button")
                        ) {
                            Text("Activation manuelle Super-Admin (sans facturation)")
                        }
                    }

                    if (subscriptionPayments.isNotEmpty()) {
                        HorizontalDivider()
                        Text(
                            text = "Historique des réabonnements GeniusPay (${subscriptionPayments.size})",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MidnightNavy
                        )
                        subscriptionPayments.take(5).forEach { pay ->
                            val st = pay.statusEnum()
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = PastelBlueTint,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${pay.plan} · ${pay.reference}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MidnightNavy
                                        )
                                        Text(
                                            text = "${formatMoney(pay.amountFcfa, "FCFA")} · ${st.labelFr}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (st == SubscriptionPaymentStatus.PENDING) {
                                        TextButton(
                                            onClick = {
                                                onVerifySubscriptionPayment(
                                                    pay.reference,
                                                    SubscriptionPlan.fromRaw(pay.plan),
                                                    pay.billingCycle,
                                                    pay.amountFcfa
                                                )
                                            }
                                        ) {
                                            Text("Vérifier", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 6-Role Multi-Dashboard Architecture & Security Overview Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("saas_multi_role_dashboards_card"),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, PastelBlueBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = RoyalBlue)
                        Text(
                            "Architecture Multi-Tableaux de Bord (6 Rôles + Super-Admin)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        "Verrouillage strict par rôle Firestore et isolation par entité/agence (27 privilèges actifs) :",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    WorkspaceRole.entries.forEach { role ->
                        val permsCount = RolePermissionMatrix.defaultPermissionsFor(role).size
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = PastelBlueTint,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(role.labelFr, fontWeight = FontWeight.Bold, color = MidnightNavy, style = MaterialTheme.typography.bodySmall)
                                    Text(role.descriptionFr, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Surface(shape = RoundedCornerShape(50), color = SoftBlueContainer) {
                                    Text(
                                        "$permsCount/27 droits",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = RoyalBlue,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = {
                    val backupSummary = buildString {
                        appendLine("{")
                        appendLine("  \"company\": \"${company.companyName}\",")
                        appendLine("  \"plan\": \"${company.subscriptionPlan}\",")
                        appendLine("  \"agenciesCount\": ${company.agencies.size},")
                        appendLine("  \"ordersCount\": ${orders.size},")
                        appendLine("  \"clientsCount\": ${clients.size},")
                        appendLine("  \"transactionsCount\": ${transactions.size}")
                        appendLine("}")
                    }
                    shareTextIntent(context, "Sauvegarde SaaS ${company.companyName}", backupSummary)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("saas_export_backup_button")
            ) {
                Icon(Icons.Rounded.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Exporter une sauvegarde des données (JSON)")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    company: CompanyConfig,
    userProfile: AuthUserProfile,
    authUiState: AuthUiState,
    isDarkTheme: Boolean,
    activeSession: ActiveRoleSession = ActiveRoleSession(),
    onToggleDarkTheme: (Boolean) -> Unit,
    onReopenSetupWizard: () -> Unit,
    onOpenRbacMatrix: () -> Unit = {},
    onUpdateDisplayName: (String) -> Unit,
    onRefreshSession: () -> Unit,
    onClearAuthMessages: () -> Unit,
    onSignOut: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler {
        onClearAuthMessages()
        onBack()
    }
    var showEditNameDialog by remember { mutableStateOf(false) }
    var editedName by remember(userProfile.displayName) { mutableStateOf(userProfile.displayLabel) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Paramètres Entreprise", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = {
                        onClearAuthMessages()
                        onBack()
                    }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Retour", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MidnightNavy, titleContentColor = Color.White)
            )
        }
    ) { inner ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(inner)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Active Role & Isolation Security Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = PastelBlueTint,
                border = BorderStroke(1.dp, PastelBlueBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        RoleBadgeChip(role = activeSession.role)
                        Text(activeSession.scopeLabel(), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = MidnightNavy)
                    }
                    if (activeSession.has(AccessPermission.MANAGE_USERS_AND_ROLES) || activeSession.has(AccessPermission.EDIT_PRIVILEGE_MATRIX)) {
                        OutlinedButton(onClick = onOpenRbacMatrix) {
                            Icon(Icons.Rounded.Security, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Droits")
                        }
                    }
                }
            }

            // Connected Firebase Auth Account Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(RoyalBlue),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = userProfile.initials,
                                color = Color.White,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = userProfile.displayLabel,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = userProfile.effectiveContactLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = {
                                editedName = userProfile.displayLabel
                                showEditNameDialog = true
                            },
                            modifier = Modifier.testTag("settings_edit_profile_name_button")
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Modifier le nom du profil", tint = RoyalBlue)
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = EmeraldContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.VerifiedUser,
                                    contentDescription = null,
                                    tint = EmeraldSuccess,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = when {
                                        userProfile.hasGoogleProvider -> "Google Sign-In · Actif"
                                        userProfile.isSyntheticPhoneAccount -> "Téléphone · Actif"
                                        else -> "E-mail & Mot de passe · Actif"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldSuccess,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        Text(
                            text = "Compte sécurisé vérifié",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (authUiState.errorMessage != null) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = CrimsonContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = authUiState.errorMessage,
                                color = CrimsonDanger,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                    if (authUiState.infoMessage != null) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = EmeraldContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = authUiState.infoMessage,
                                color = EmeraldSuccess,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onRefreshSession,
                        enabled = !authUiState.isProfileUpdating,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("settings_refresh_session_button")
                    ) {
                        if (authUiState.isProfileUpdating) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                            Text("Synchronisation...")
                        } else {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Actualiser la session Firebase Auth")
                        }
                    }
                }
            }

            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(company.companyName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("${company.legalName} · RCCM ${company.rccm.ifBlank { "Non renseigné" }}", style = MaterialTheme.typography.bodySmall)
                    Text("${company.address.ifBlank { company.commune }}, ${company.city} (${company.country})", style = MaterialTheme.typography.bodySmall)
                }
            }

            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.DarkMode, contentDescription = null, tint = RoyalBlue)
                        Column {
                            Text("Mode Sombre", fontWeight = FontWeight.Bold)
                            Text("Basculer entre thème clair et nuit", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Switch(checked = isDarkTheme, onCheckedChange = onToggleDarkTheme)
                }
            }

            Button(
                onClick = onReopenSetupWizard,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("settings_reopen_setup_button"),
                colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue)
            ) {
                Icon(Icons.Rounded.Tune, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Modifier la configuration complète (10 étapes)", softWrap = true)
            }

            OutlinedButton(
                onClick = onSignOut,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("settings_sign_out_button"),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonDanger),
                border = BorderStroke(1.dp, CrimsonDanger)
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Se déconnecter", fontWeight = FontWeight.Bold)
            }
        }
    }

    if (showEditNameDialog) {
        AlertDialog(
            onDismissRequest = { showEditNameDialog = false },
            title = { Text("Modifier le nom du profil", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = editedName,
                    onValueChange = { editedName = it },
                    label = { Text("Nom complet") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_edit_name_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateDisplayName(editedName)
                        showEditNameDialog = false
                    },
                    modifier = Modifier.testTag("settings_save_name_button")
                ) {
                    Text("Enregistrer")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditNameDialog = false }) {
                    Text("Annuler")
                }
            }
        )
    }
}
