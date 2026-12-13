package com.example

import com.example.data.AccessPermission
import com.example.data.ActiveRoleSession
import com.example.data.AdminRecordBootstrapResult
import com.example.data.AgentDelegation
import com.example.data.AuthUserProfile
import com.example.data.DelegationPolicyValidator
import com.example.data.DeliverySlot
import com.example.data.DeliverySlotAvailability
import com.example.data.SystemRoleTier
import com.example.data.WorkspaceRole
import com.example.ui.viewmodel.AdminViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DeliverySchedulingAndDelegationTest {

    @Test
    fun `AdminViewModel syncAuthorizationState assigns SUPER_ADMIN exclusively to lebest2london`() {
        val vm = AdminViewModel()
        val superProfile = AuthUserProfile(
            uid = "uid_super",
            displayName = "Super Admin",
            email = "lebest2london@gmail.com",
            photoUrl = null,
            providerIds = listOf("password"),
            isEmailVerified = true,
            creationTimestamp = null,
            lastSignInTimestamp = null
        )
        val directorSession = ActiveRoleSession(
            role = WorkspaceRole.DIRECTEUR,
            operatorName = "Super Admin",
            permissions = AccessPermission.entries.toSet(),
            isSuperAdmin = true
        )

        vm.syncAuthorizationState(superProfile, directorSession)
        val state = vm.authzState.value
        assertTrue(state.isAuthenticated)
        assertTrue(state.isSuperAdmin)
        assertEquals(SystemRoleTier.SUPER_ADMIN, state.roleTier)
        assertTrue(state.canDelegateRoles)
        assertTrue(state.canConfigureDeliverySlots)

        // Typo email must NOT get SUPER_ADMIN tier
        val typoProfile = superProfile.copy(uid = "uid_typo", email = "best2london@gmail.com")
        val cashierSession = ActiveRoleSession(
            role = WorkspaceRole.CAISSIER,
            operatorName = "Caissier",
            permissions = setOf(AccessPermission.CREATE_ORDER),
            isSuperAdmin = false
        )
        vm.syncAuthorizationState(typoProfile, cashierSession)
        val typoState = vm.authzState.value
        assertFalse(typoState.isSuperAdmin)
        assertEquals(SystemRoleTier.PRESSING_MANAGER, typoState.roleTier)
        assertFalse(typoState.canDelegateRoles)
    }

    @Test
    fun `AdminViewModel evaluateBootstrapPolicy blocks production builds and rejects typo email`() {
        val vm = AdminViewModel()

        val releaseGuard = vm.evaluateBootstrapPolicy(
            allowClientBootstrap = false,
            email = "lebest2london@gmail.com",
            uid = "uid_super"
        )
        assertEquals(AdminRecordBootstrapResult.SkippedInProductionBuild, releaseGuard)

        val typoGuard = vm.evaluateBootstrapPolicy(
            allowClientBootstrap = true,
            email = "best2london@gmail.com",
            uid = "uid_typo"
        )
        assertEquals(AdminRecordBootstrapResult.SkippedUnauthorizedSession, typoGuard)

        val validDebugGuard = vm.evaluateBootstrapPolicy(
            allowClientBootstrap = true,
            email = "lebest2london@gmail.com",
            uid = "uid_super"
        )
        assertNull(validDebugGuard)
    }

    @Test
    fun `DeliverySlotAvailability filters out full or paused slots and groups available dates`() {
        val slots = listOf(
            DeliverySlot(
                id = "s1",
                agencyName = "Cocody",
                dateIso = "2026-12-06",
                startTime = "14:00",
                endTime = "16:00",
                zone = "Angre",
                maxCapacity = 5,
                bookedCount = 2,
                active = true
            ),
            DeliverySlot(
                id = "s2",
                agencyName = "Cocody",
                dateIso = "2026-12-05",
                startTime = "09:00",
                endTime = "11:00",
                zone = "Riviera",
                maxCapacity = 3,
                bookedCount = 3, // Full!
                active = true
            ),
            DeliverySlot(
                id = "s3",
                agencyName = "Cocody",
                dateIso = "2026-12-05",
                startTime = "11:00",
                endTime = "13:00",
                zone = "Deux Plateaux",
                maxCapacity = 4,
                bookedCount = 1,
                active = false // Paused!
            ),
            DeliverySlot(
                id = "s4",
                agencyName = "Cocody",
                dateIso = "2026-12-05",
                startTime = "16:00",
                endTime = "18:00",
                zone = "Cocody Centre",
                maxCapacity = 6,
                bookedCount = 4,
                active = true
            )
        )

        val available = DeliverySlotAvailability.availableSlots(slots, "Cocody")
        assertEquals(listOf("s4", "s1"), available.map { it.id })
        assertEquals(listOf("2026-12-05", "2026-12-06"), DeliverySlotAvailability.availableDates(slots, "Cocody"))
        assertEquals(2, available.first().remainingCapacity)
        assertEquals(3, available.last().remainingCapacity)
    }

    @Test
    fun `DeliverySlotAvailability validates date, time range, and zone inputs`() {
        val badTime = DeliverySlot(
            agencyName = "Cocody",
            dateIso = "2026-12-05",
            startTime = "15:00",
            endTime = "14:00",
            zone = "Riviera",
            maxCapacity = 4
        )
        assertNotNull(DeliverySlotAvailability.validateSlotInput(badTime))

        val valid = DeliverySlot(
            agencyName = "Cocody",
            dateIso = "2026-12-05",
            startTime = "09:00",
            endTime = "11:00",
            zone = "Riviera",
            maxCapacity = 4
        )
        assertNull(DeliverySlotAvailability.validateSlotInput(valid))
    }

    @Test
    fun `DelegationPolicyValidator prevents privilege escalation and honors explicit DENY`() {
        val directorSession = ActiveRoleSession(
            role = WorkspaceRole.DIRECTEUR,
            operatorName = "Directeur",
            permissions = AccessPermission.entries.toSet()
        )
        val cashierSession = ActiveRoleSession(
            role = WorkspaceRole.CAISSIER,
            operatorName = "Caissier",
            permissions = setOf(AccessPermission.CREATE_ORDER)
        )

        val validDelegation = AgentDelegation(
            delegateEmployeeId = "emp_1",
            delegateName = "Awa Livreur",
            delegateRoleCode = "LIVREUR",
            allowedAgencies = listOf("Agence Cocody"),
            delegatedAtomicCodes = listOf("orders.view_branch", "deliveries.view_assigned", "deliveries.update_status"),
            deniedAtomicCodes = listOf("orders.view_branch"),
            maxDiscountPercent = 5,
            maxRefundFcfa = 5_000L,
            expiresAtMillis = System.currentTimeMillis() + 86_400_000L,
            canManageSubRoles = false,
            active = true
        )

        // Non-director cannot delegate
        assertTrue(DelegationPolicyValidator.validate(cashierSession, validDelegation) is com.example.data.AuthorizationDecision.Denied)

        // Cascading sub-delegation forbidden
        val subRoleEscalation = validDelegation.copy(canManageSubRoles = true)
        assertTrue(DelegationPolicyValidator.validate(directorSession, subRoleEscalation) is com.example.data.AuthorizationDecision.Denied)

        // Non-delegable platform/user permission forbidden
        val adminEscalation = validDelegation.copy(
            delegatedAtomicCodes = listOf("orders.view_branch", "users.assign_permissions")
        )
        assertTrue(DelegationPolicyValidator.validate(directorSession, adminEscalation) is com.example.data.AuthorizationDecision.Denied)

        // Valid delegation succeeds and applies explicit DENY precedence
        assertEquals(com.example.data.AuthorizationDecision.Allowed, DelegationPolicyValidator.validate(directorSession, validDelegation))
        assertEquals(setOf("deliveries.view_assigned", "deliveries.update_status"), validDelegation.effectiveDelegatedCodes())
    }
}
