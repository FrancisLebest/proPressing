package com.example

import com.example.data.AccessPermission
import com.example.data.ActiveRoleSession
import com.example.data.AuthorizationDecision
import com.example.data.AuthorizationEngine
import com.example.data.OrderStatus
import com.example.data.RolePermissionMatrix
import com.example.data.SupplementaryServiceCatalog
import com.example.data.WorkspaceRole
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SuperAdminAndSupplementaryServicesTest {

    private val superAdminSession = ActiveRoleSession(
        role = WorkspaceRole.DIRECTEUR,
        operatorName = "Super-Admin Plateforme",
        isolatedAgency = null,
        permissions = AccessPermission.entries.toSet(),
        isSuperAdmin = true
    )

    private val directorSession = ActiveRoleSession(
        role = WorkspaceRole.DIRECTEUR,
        operatorName = "Directeur Tenant",
        isolatedAgency = null,
        permissions = AccessPermission.entries.toSet(),
        isSuperAdmin = false
    )

    private val managerSession = ActiveRoleSession(
        role = WorkspaceRole.GERANT_AGENCE,
        operatorName = "Gérant Cocody",
        isolatedAgency = "Cocody",
        permissions = RolePermissionMatrix.defaultPermissionsFor(WorkspaceRole.GERANT_AGENCE),
        isSuperAdmin = false
    )

    @Test
    fun superAdmin_cannotAccessOperationalRoutes_andOnlySeesGovernanceRoutes() {
        val allowedGovernanceRoutes = listOf(
            "dashboard", "roles_rbac", "saas_admin", "staff", "reports", "notifications", "profile", "help", "more"
        )
        allowedGovernanceRoutes.forEach { route ->
            assertTrue("Super-Admin should access $route", superAdminSession.canAccessRoute(route))
        }

        val blockedOperationalRoutes = listOf(
            "new_order", "orders", "order_detail", "pos_cash", "workshop_tracker",
            "catalog", "stocks", "deliveries", "clients", "quotes",
            "marketing", "claims", "finance", "ai_assistant", "client_portal", "settings"
        )
        blockedOperationalRoutes.forEach { route ->
            assertFalse("Super-Admin must be blocked from operational route $route", superAdminSession.canAccessRoute(route))
        }
    }

    @Test
    fun superAdmin_operationalCapabilitiesLockedOut() {
        assertFalse(superAdminSession.canViewFinancialAmounts)
        assertFalse(superAdminSession.canViewDeliveryCodAmount)
        assertFalse(superAdminSession.canEditAgencySettingsAndTariffs)
        assertFalse(superAdminSession.canManageLocalPrinter)
        assertFalse(superAdminSession.canRunCashClose)
        assertFalse(superAdminSession.canPrintFinancialReceipt)
        assertFalse(superAdminSession.canPrintGarmentLabels)
        assertFalse(superAdminSession.canReworkGarment)
        assertFalse(superAdminSession.canViewOperationalOrders)
        assertFalse(superAdminSession.canTransitionOrderTo(OrderStatus.WASHING))
        assertFalse(superAdminSession.canTransitionOrderTo(OrderStatus.READY))
    }

    @Test
    fun roleHierarchyRankAndPrivilegeDelegation_enforcedStrictly() {
        assertEquals(ActiveRoleSession.SUPER_ADMIN_PRIVILEGE_RANK, superAdminSession.effectivePrivilegeRank)
        assertTrue(superAdminSession.effectivePrivilegeRank > directorSession.effectivePrivilegeRank)
        assertTrue(directorSession.effectivePrivilegeRank > managerSession.effectivePrivilegeRank)
        assertTrue(WorkspaceRole.GERANT_AGENCE.privilegeRank > WorkspaceRole.CAISSIER.privilegeRank)
        assertTrue(WorkspaceRole.CAISSIER.privilegeRank > WorkspaceRole.CONTROLE_QUALITE.privilegeRank)
        assertTrue(WorkspaceRole.CONTROLE_QUALITE.privilegeRank > WorkspaceRole.OPERATEUR.privilegeRank)

        // Super-Admin CAN grant/revoke critical permissions even on DIRECTEUR
        assertTrue(
            AuthorizationEngine.canGrantOrModifyPrivileges(
                actor = superAdminSession,
                targetRole = WorkspaceRole.DIRECTEUR,
                targetPermission = AccessPermission.EDIT_PRIVILEGE_MATRIX
            ) is AuthorizationDecision.Allowed
        )

        // DIRECTEUR CANNOT modify critical self-permissions or elevate above himself
        assertTrue(
            AuthorizationEngine.canGrantOrModifyPrivileges(
                actor = directorSession,
                targetRole = WorkspaceRole.DIRECTEUR,
                targetPermission = AccessPermission.EDIT_PRIVILEGE_MATRIX
            ) is AuthorizationDecision.Denied
        )

        // Lower role (GERANT_AGENCE) CANNOT modify DIRECTEUR privileges
        assertTrue(
            AuthorizationEngine.canGrantOrModifyPrivileges(
                actor = managerSession,
                targetRole = WorkspaceRole.DIRECTEUR,
                targetPermission = AccessPermission.CREATE_ORDER
            ) is AuthorizationDecision.Denied
        )

        // Only DIRECTEUR / GERANT_AGENCE / CAISSIER can access client_portal; others blocked
        val operatorSession = ActiveRoleSession(
            role = WorkspaceRole.OPERATEUR,
            operatorName = "Opérateur",
            isolatedAgency = "Cocody",
            permissions = RolePermissionMatrix.defaultPermissionsFor(WorkspaceRole.OPERATEUR)
        )
        val driverSession = ActiveRoleSession(
            role = WorkspaceRole.LIVREUR,
            operatorName = "Livreur",
            isolatedAgency = "Cocody",
            permissions = RolePermissionMatrix.defaultPermissionsFor(WorkspaceRole.LIVREUR)
        )
        assertTrue(directorSession.canAccessRoute("client_portal"))
        assertTrue(managerSession.canAccessRoute("client_portal"))
        assertFalse(operatorSession.canAccessRoute("client_portal"))
        assertFalse(driverSession.canAccessRoute("client_portal"))
        assertFalse(operatorSession.canAccessRoute("pos_cash"))
        assertFalse(driverSession.canAccessRoute("finance"))
    }

    @Test
    fun supplementaryServicesCatalog_calculatesTotalsAndCreatesOrderLines() {
        val selected = mapOf(
            "DETACHAGE" to 2L,
            "DESINFECTION" to 1L,
            "PARFUMAGE" to 0L,
            "CINTRE_HOUSSE" to 3L
        )
        // 2 * 500 + 1 * 750 + 3 * 500 = 1000 + 750 + 1500 = 3250 FCFA
        assertEquals(3250L, SupplementaryServiceCatalog.computeTotal(selected))
        assertEquals(6L, SupplementaryServiceCatalog.selectedCount(selected))

        val items = SupplementaryServiceCatalog.toOrderGarmentItems(selected)
        assertEquals(3, items.size)
        assertTrue(items.all { it.serviceName == SupplementaryServiceCatalog.GARMENT_SERVICE_TAG })
        assertEquals(3250L, items.sumOf { it.lineTotal })

        val obs = SupplementaryServiceCatalog.formatObservationsNote(selected)
        assertTrue(obs.contains("Détachage intensif x2"))
        assertTrue(obs.contains("Désinfection & Vapeur x1"))
        assertTrue(obs.contains("Cintre & Housse luxe x3"))
        assertFalse(obs.contains("Parfumage"))
    }
}
