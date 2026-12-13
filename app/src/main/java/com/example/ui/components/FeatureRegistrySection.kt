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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.unit.dp
import com.example.data.FeatureGovernanceRegistry
import com.example.data.SystemRoleTier
import com.example.ui.theme.AfricaGold
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SoftBlueContainer

/**
 * Interactive explorer for the complete 610-feature RBAC/ABAC governance catalog
 * (170 Super-Admin, 340 Admin Pressing, 100 Gestionnaire Pressing) and the 20 security checks.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FeatureRegistryGovernanceSection(
    modifier: Modifier = Modifier
) {
    var selectedRole by remember { mutableStateOf<SystemRoleTier?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var visibleLimit by remember { mutableIntStateOf(30) }

    val allFeatures = remember { FeatureGovernanceRegistry.allFeatures }
    val filteredFeatures = remember(selectedRole, searchQuery) {
        val base = if (selectedRole == null) allFeatures else FeatureGovernanceRegistry.featuresForRole(selectedRole!!)
        val q = searchQuery.trim()
        if (q.isBlank()) base else base.filter {
            it.id.contains(q, ignoreCase = true) ||
                it.titleFr.contains(q, ignoreCase = true) ||
                it.moduleFr.contains(q, ignoreCase = true) ||
                it.permissionCode.contains(q, ignoreCase = true)
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Summary KPI Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Référentiel des ${allFeatures.size} fonctionnalités gouvernées",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = RoyalBlue
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RegistryCountPill("Super-Admin : ${FeatureGovernanceRegistry.superAdminFeatures.size}", MidnightNavy, AfricaGold)
                    RegistryCountPill("Admin Pressing : ${FeatureGovernanceRegistry.adminPressingFeatures.size}", SoftBlueContainer, RoyalBlue)
                    RegistryCountPill("Gestionnaire : ${FeatureGovernanceRegistry.managerPressingFeatures.size}", EmeraldContainer, Color(0xFF065F46))
                }

                // Role Filter Chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedRole == null,
                        onClick = {
                            selectedRole = null
                            visibleLimit = 30
                        },
                        label = { Text("Toutes (610)") },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("registry_filter_all")
                    )
                    FilterChip(
                        selected = selectedRole == SystemRoleTier.SUPER_ADMIN,
                        onClick = {
                            selectedRole = SystemRoleTier.SUPER_ADMIN
                            visibleLimit = 30
                        },
                        label = { Text("Super-Admin (170)") },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("registry_filter_sa")
                    )
                    FilterChip(
                        selected = selectedRole == SystemRoleTier.PRESSING_ADMIN,
                        onClick = {
                            selectedRole = SystemRoleTier.PRESSING_ADMIN
                            visibleLimit = 30
                        },
                        label = { Text("Admin Pressing (340)") },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("registry_filter_ap")
                    )
                    FilterChip(
                        selected = selectedRole == SystemRoleTier.PRESSING_MANAGER,
                        onClick = {
                            selectedRole = SystemRoleTier.PRESSING_MANAGER
                            visibleLimit = 30
                        },
                        label = { Text("Gestionnaire (100)") },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("registry_filter_gp")
                    )
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = {
                        searchQuery = it
                        visibleLimit = 30
                    },
                    label = { Text("Rechercher par ID (SA01, AP21, GP56), module ou permission") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("registry_search_input")
                )

                Text(
                    text = "${filteredFeatures.size} fonctionnalité(s) trouvée(s)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold
                )

                filteredFeatures.take(visibleLimit).forEachIndexed { idx, entry ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = when (entry.roleTier) {
                                    SystemRoleTier.SUPER_ADMIN -> MidnightNavy
                                    SystemRoleTier.PRESSING_ADMIN -> RoyalBlue
                                    SystemRoleTier.PRESSING_MANAGER -> EmeraldSuccess
                                    SystemRoleTier.CLIENT_PORTAL -> AfricaGold
                                }
                            ) {
                                Text(
                                    text = entry.id,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            Text(
                                text = entry.permissionCode,
                                style = MaterialTheme.typography.labelSmall,
                                color = RoyalBlue,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Text(
                            text = entry.titleFr,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${entry.moduleFr} · ${entry.scope.labelFr}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (idx < filteredFeatures.take(visibleLimit).lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                    }
                }

                if (filteredFeatures.size > visibleLimit) {
                    TextButton(
                        onClick = { visibleLimit += 50 },
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .heightIn(min = 48.dp)
                            .testTag("registry_load_more_button")
                    ) {
                        Text(
                            text = "Afficher plus (${filteredFeatures.size - visibleLimit} restantes)",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // 20-Item Mandatory Security Validation Checklist
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.45f))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VerifiedUser,
                        contentDescription = "Checklist de validation sécurité",
                        tint = EmeraldSuccess,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "Checklist Sécurité RBAC / ABAC (${FeatureGovernanceRegistry.securityValidationChecklist.count { it.verified }}/${FeatureGovernanceRegistry.securityValidationChecklist.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MidnightNavy
                    )
                }
                FeatureGovernanceRegistry.securityValidationChecklist.forEach { item ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = EmeraldSuccess,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(16.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${item.code} · ${item.requirementFr}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Vérifié par : ${item.verifiedByTest}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
            }
        }
    }
}

@Composable
private fun RegistryCountPill(text: String, bg: Color, fg: Color) {
    Surface(shape = RoundedCornerShape(50), color = bg) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}
