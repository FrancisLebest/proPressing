package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddModerator
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ActiveRoleSession
import com.example.data.AgentDelegation
import com.example.data.AtomicPermissionRegistry
import com.example.data.CompanyConfig
import com.example.data.EmployeeRecord
import com.example.data.WorkspaceRole
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonDanger
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SoftBlueContainer

private enum class DelegationDurationPreset(val labelFr: String, val durationMillis: Long) {
    HOURS_24("24 heures", 24 * 3_600_000L),
    DAYS_7("7 jours", 7 * 86_400_000L),
    DAYS_30("30 jours", 30 * 86_400_000L),
    PERMANENT("Permanent", 0L)
}

/**
 * Interface modulaire de délégation granulaire des permissions par agent.
 * Respecte strictement le principe anti-escalade :
 * - Réservé Admin Pressing (DIRECTEUR) / Super-Admin
 * - Sous-délégation en cascade désactivée (`canManageSubRoles = false`)
 * - Permissions critiques non délégables verrouillées
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AgentDelegationSection(
    company: CompanyConfig,
    employees: List<EmployeeRecord>,
    activeSession: ActiveRoleSession,
    delegations: List<AgentDelegation>,
    onSaveDelegation: (AgentDelegation) -> Unit,
    onRevokeDelegation: (AgentDelegation) -> Unit
) {
    val isDirector = activeSession.role == WorkspaceRole.DIRECTEUR || activeSession.isSuperAdmin
    val eligibleAgents = remember(employees) {
        employees.filter { it.role != "DIRECTEUR" && it.active }
    }
    val availableAgencies = remember(company.agencies) {
        company.agencies.filter { it.isNotBlank() }.ifEmpty { listOf("Agence Principale") }
    }
    val delegableModules = remember {
        AtomicPermissionRegistry.byModule
            .mapValues { (_, list) -> list.filter { it.isDelegable } }
            .filterValues { it.isNotEmpty() }
    }
    val moduleNames = remember(delegableModules) { delegableModules.keys.toList() }

    var selectedAgentIndex by remember { mutableIntStateOf(0) }
    val selectedAgent = eligibleAgents.getOrNull(selectedAgentIndex)
    var selectedAgencies by remember(availableAgencies) {
        mutableStateOf(setOf(availableAgencies.first()))
    }
    var selectedDuration by remember { mutableStateOf(DelegationDurationPreset.DAYS_7) }
    var selectedModule by remember(moduleNames) {
        mutableStateOf(moduleNames.firstOrNull() ?: "Commandes")
    }
    var selectedAtomicCodes by remember {
        mutableStateOf(
            setOf("orders.view_branch", "orders.create", "deliveries.view_assigned", "deliveries.update_status")
        )
    }
    var maxDiscountPctText by remember { mutableStateOf("5") }
    var maxRefundFcfaText by remember { mutableStateOf("5000") }
    var notes by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Security Banner
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = SoftBlueContainer,
            border = BorderStroke(1.dp, RoyalBlue.copy(alpha = 0.25f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.AddModerator,
                    contentDescription = "Délégation sécurisée",
                    tint = RoyalBlue,
                    modifier = Modifier.size(22.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Délégation granulaire des droits par agent",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MidnightNavy
                    )
                    Text(
                        text = "Accordez des permissions atomiques temporaires ou ciblées par agence. Anti-escalade et audit Firestore actifs.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Delegation Builder Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("agent_delegation_builder_card"),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Nouvelle délégation granulaire",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = RoyalBlue
                )

                if (eligibleAgents.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = AmberContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Ajoutez d'abord un employé actif (Caissier, Opérateur, Livreur, Contrôle Qualité) dans Personnel pour lui déléguer des droits granulaires.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF92400E),
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                } else {
                    Text(
                        text = "1. Agent bénéficiaire",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        eligibleAgents.forEachIndexed { idx, emp ->
                            FilterChip(
                                selected = selectedAgentIndex == idx,
                                onClick = {
                                    selectedAgentIndex = idx
                                    if (emp.agencyName.isNotBlank() && emp.agencyName in availableAgencies) {
                                        selectedAgencies = setOf(emp.agencyName)
                                    }
                                },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Person, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                label = { Text("${emp.fullName} (${emp.role})", maxLines = 1) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }

                    Text(
                        text = "2. Agence(s) autorisée(s)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        availableAgencies.forEach { agency ->
                            val checked = agency in selectedAgencies
                            FilterChip(
                                selected = checked,
                                onClick = {
                                    selectedAgencies = if (checked && selectedAgencies.size > 1) {
                                        selectedAgencies - agency
                                    } else {
                                        selectedAgencies + agency
                                    }
                                },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Business, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                label = { Text(agency) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }

                    Text(
                        text = "3. Durée de validité",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DelegationDurationPreset.entries.forEach { preset ->
                            FilterChip(
                                selected = selectedDuration == preset,
                                onClick = { selectedDuration = preset },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                label = { Text(preset.labelFr) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = maxDiscountPctText,
                            onValueChange = { maxDiscountPctText = it.filter { c -> c.isDigit() }.take(2) },
                            label = { Text("Remise max (%)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = maxRefundFcfaText,
                            onValueChange = { maxRefundFcfaText = it.filter { c -> c.isDigit() }.take(7) },
                            label = { Text("Remb. max (${company.currency})") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    HorizontalDivider()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "4. Permissions atomiques (${selectedAtomicCodes.size})",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = RoyalBlue
                        )
                        Surface(shape = RoundedCornerShape(50), color = EmeraldContainer) {
                            Text(
                                text = "Sous-délégation bloquée",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldSuccess,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        moduleNames.forEach { mod ->
                            val modPerms = delegableModules[mod].orEmpty()
                            val countInMod = modPerms.count { it.code in selectedAtomicCodes }
                            FilterChip(
                                selected = selectedModule == mod,
                                onClick = { selectedModule = mod },
                                label = { Text("$mod ($countInMod/${modPerms.size})") },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }

                    val modulePerms = delegableModules[selectedModule].orEmpty()
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        modulePerms.forEach { perm ->
                            val isSelected = perm.code in selectedAtomicCodes
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) SoftBlueContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) RoyalBlue.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = perm.labelFr,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${perm.code} · ${perm.riskLevel.labelFr}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontFamily = JetBrainsMonoFamily,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = isSelected,
                                        enabled = isDirector,
                                        onCheckedChange = { enable ->
                                            selectedAtomicCodes = if (enable) {
                                                selectedAtomicCodes + perm.code
                                            } else {
                                                selectedAtomicCodes - perm.code
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it.take(250) },
                        label = { Text("Motif / note de délégation (optionnel)") },
                        placeholder = { Text("Ex. Renfort livraison & caisse week-end Cocody") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (isDirector && selectedAgent != null) {
                        Button(
                            onClick = {
                                val expiresAt = if (selectedDuration.durationMillis > 0L) {
                                    System.currentTimeMillis() + selectedDuration.durationMillis
                                } else {
                                    0L
                                }
                                onSaveDelegation(
                                    AgentDelegation(
                                        delegateEmployeeId = selectedAgent.id.ifBlank { selectedAgent.fullName },
                                        delegateName = selectedAgent.fullName,
                                        delegateRoleCode = selectedAgent.role,
                                        allowedAgencies = selectedAgencies.toList(),
                                        delegatedAtomicCodes = selectedAtomicCodes.sorted(),
                                        deniedAtomicCodes = emptyList(),
                                        maxDiscountPercent = (maxDiscountPctText.toIntOrNull() ?: 5).coerceIn(0, 30),
                                        maxRefundFcfa = (maxRefundFcfaText.toLongOrNull() ?: 5_000L).coerceAtLeast(0L),
                                        expiresAtMillis = expiresAt,
                                        canManageSubRoles = false,
                                        active = true,
                                        notes = notes.trim()
                                    )
                                )
                                notes = ""
                            },
                            enabled = selectedAtomicCodes.isNotEmpty() && selectedAgencies.isNotEmpty(),
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .testTag("save_agent_delegation_button")
                        ) {
                            Icon(Icons.Rounded.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Accorder la délégation à ${selectedAgent.fullName}", fontWeight = FontWeight.Bold)
                        }
                    } else if (!isDirector) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = CrimsonContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Lock, contentDescription = null, tint = CrimsonDanger, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "Seul l'Admin Pressing (Directeur) peut créer ou modifier des délégations.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CrimsonDanger
                                )
                            }
                        }
                    }
                }
            }
        }

        // Active & Past Delegations List
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Délégations enregistrées (${delegations.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MidnightNavy
                    )
                    Surface(shape = RoundedCornerShape(50), color = SoftBlueContainer) {
                        Text(
                            text = "${delegations.count { it.isEffectiveAt() }} active(s)",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = RoyalBlue,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                HorizontalDivider()

                if (delegations.isEmpty()) {
                    Text(
                        text = "Aucune délégation granulaire active. Sélectionnez un agent ci-dessus pour lui déléguer des droits spécifiques.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    delegations.forEach { del ->
                        val effectiveNow = del.isEffectiveAt()
                        val expired = del.isExpiredAt()
                        val statusColor = when {
                            !del.active -> CrimsonDanger
                            expired -> Color(0xFFB45309)
                            else -> EmeraldSuccess
                        }
                        val statusContainer = when {
                            !del.active -> CrimsonContainer
                            expired -> AmberContainer
                            else -> EmeraldContainer
                        }
                        val statusLabel = when {
                            !del.active -> "RÉVOQUÉE"
                            expired -> "EXPIRÉE"
                            else -> "ACTIVE"
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                            border = BorderStroke(1.dp, statusColor.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${del.delegateName} (${del.delegateRoleCode})",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Agences : ${del.allowedAgencies.joinToString(", ")}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Surface(shape = RoundedCornerShape(50), color = statusContainer) {
                                        Text(
                                            text = statusLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = statusColor,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "${del.effectiveDelegatedCodes().size} permission(s) : ${del.effectiveDelegatedCodes().take(4).joinToString(", ")}${if (del.effectiveDelegatedCodes().size > 4) "…" else ""}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = JetBrainsMonoFamily
                                )
                                Text(
                                    text = "Plafonds : remise ${del.maxDiscountPercent}% · remb. ${del.maxRefundFcfa} ${company.currency} · par ${del.grantedBy.ifBlank { "Admin" }}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (del.notes.isNotBlank()) {
                                    Text(
                                        text = "Note : ${del.notes}",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                if (effectiveNow && isDirector) {
                                    OutlinedButton(
                                        onClick = { onRevokeDelegation(del) },
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonDanger),
                                        border = BorderStroke(1.dp, CrimsonDanger.copy(alpha = 0.6f)),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("revoke_delegation_${del.id}")
                                    ) {
                                        Icon(Icons.Rounded.Block, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Révoquer immédiatement", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
