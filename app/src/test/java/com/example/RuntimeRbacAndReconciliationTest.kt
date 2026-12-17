package com.example

import com.example.data.AccessPermission
import com.example.data.AccountingEntry
import com.example.data.ActiveRoleSession
import com.example.data.AgentDelegation
import com.example.data.ApprovalRequestRecord
import com.example.data.ApprovalStatus
import com.example.data.AuthorizationDecision
import com.example.data.AuthorizationEngine
import com.example.data.CompanyConfig
import com.example.data.EmployeeRecord
import com.example.data.ManagerAccessPolicy
import com.example.data.ManagerPermissionProfile
import com.example.data.RoleSessionResolver
import com.example.data.SensitiveOperationType
import com.example.data.WorkspaceRole
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date

class RuntimeRbacAndReconciliationTest {

    private val company = CompanyConfig(
        userId = "uid_tenant_ci",
        companyName = "Pressing Élite Abidjan",
        email = "directeur@pressing-elite.ci",
        agencies = listOf("Cocody", "Yopougon")
    )

    private val cashierEmployee = EmployeeRecord(
        id = "emp_awa_01",
        fullName = "Awa Koné",
        phone = "+2250701020304",
        role = WorkspaceRole.CAISSIER.name,
        agencyName = "Cocody",
        active = true
    )

    @Test
    fun roleSessionResolverMergesManagerPolicyAndLocksOutInactivePolicy() {
        val activePolicy = ManagerAccessPolicy(
            employeeId = "emp_awa_01",
            employeeName = "Awa Koné",
            profileCode = ManagerPermissionProfile.RECEPTIONNISTE.name,
            allowedAgencies = listOf("Yopougon"),
            grantedPermissions = listOf(AccessPermission.VIEW_AGENCY_REVENUE.name),
            deniedPermissions = listOf(AccessPermission.REPRINT_CLIENT_RECEIPT.name),
            allowCashRegisterClose = true,
            active = true
        )

        val resolved = RoleSessionResolver.resolveForUser(
            userEmail = "",
            userPhone = "0701020304",
            userDisplayName = "Awa Koné",
            company = company,
            employees = listOf(cashierEmployee),
            managerPolicies = listOf(activePolicy)
        )

        assertEquals(WorkspaceRole.CAISSIER, resolved.role)
        assertEquals("Yopougon", resolved.isolatedAgency)
        assertTrue(resolved.has(AccessPermission.VIEW_AGENCY_REVENUE))
        assertTrue(resolved.has(AccessPermission.MANAGE_CASH_REGISTER_Z))
        assertFalse(resolved.has(AccessPermission.REPRINT_CLIENT_RECEIPT))
        // Non-delegable admin permission cannot be granted via policy
        val escalatedPolicy = activePolicy.copy(
            grantedPermissions = listOf(
                AccessPermission.EDIT_PRIVILEGE_MATRIX.name,
                AccessPermission.VIEW_HR_SALARIES.name
            )
        )
        val nonEscalated = RoleSessionResolver.resolveForUser(
            userEmail = "",
            userPhone = "0701020304",
            userDisplayName = "Awa Koné",
            company = company,
            employees = listOf(cashierEmployee),
            managerPolicies = listOf(escalatedPolicy)
        )
        assertFalse(nonEscalated.has(AccessPermission.EDIT_PRIVILEGE_MATRIX))
        assertFalse(nonEscalated.has(AccessPermission.VIEW_HR_SALARIES))

        // Inactive policy revokes all operational privileges immediately
        val inactiveSession = RoleSessionResolver.resolveForUser(
            userEmail = "",
            userPhone = "0701020304",
            userDisplayName = "Awa Koné",
            company = company,
            employees = listOf(cashierEmployee),
            managerPolicies = listOf(activePolicy.copy(active = false))
        )
        assertTrue(inactiveSession.permissions.isEmpty())
    }

    @Test
    fun roleSessionResolverAppliesActiveDelegationAndIgnoresExpiredOrNonDelegable() {
        val now = 1_750_000_000_000L
        val validDelegation = AgentDelegation(
            id = "del_1",
            delegateEmployeeId = "emp_awa_01",
            delegateName = "Awa Koné",
            delegateRoleCode = WorkspaceRole.CAISSIER.name,
            allowedAgencies = listOf("Cocody"),
            delegatedAtomicCodes = listOf(
                "production.quality_check",
                "users.assign_permissions" // non-delegable
            ),
            deniedAtomicCodes = listOf("customers.delete"),
            expiresAtMillis = now + 3_600_000L,
            active = true
        )

        val activeSession = RoleSessionResolver.resolveForUser(
            userEmail = "",
            userPhone = "+2250701020304",
            userDisplayName = "Awa Koné",
            company = company,
            employees = listOf(cashierEmployee),
            agentDelegations = listOf(validDelegation),
            nowMillis = now
        )
        assertTrue(activeSession.has(AccessPermission.VALIDATE_QUALITY))
        assertFalse(activeSession.has(AccessPermission.EDIT_PRIVILEGE_MATRIX))

        val expiredSession = RoleSessionResolver.resolveForUser(
            userEmail = "",
            userPhone = "+2250701020304",
            userDisplayName = "Awa Koné",
            company = company,
            employees = listOf(cashierEmployee),
            agentDelegations = listOf(validDelegation),
            nowMillis = now + 7_200_000L
        )
        assertFalse(expiredSession.has(AccessPermission.VALIDATE_QUALITY))
    }

    @Test
    fun subscriptionWriteGuardAndDailyCumulativeAntiSplittingWorkAsExpected() {
        // Suspended blocks operational writes for tenant roles, permits billing renewal and Super-Admin
        assertTrue(
            AuthorizationEngine.checkSubscriptionWriteAllowed("SUSPENDED", isSuperAdmin = false, isBillingAction = false)
                is AuthorizationDecision.Denied
        )
        assertTrue(
            AuthorizationEngine.checkSubscriptionWriteAllowed("SUSPENDED", isSuperAdmin = false, isBillingAction = true)
                is AuthorizationDecision.Allowed
        )
        assertTrue(
            AuthorizationEngine.checkSubscriptionWriteAllowed("SUSPENDED", isSuperAdmin = true, isBillingAction = false)
                is AuthorizationDecision.Allowed
        )

        val now = System.currentTimeMillis()
        val yesterday = now - 48 * 3_600_000L
        val entries = listOf(
            AccountingEntry(
                entryType = "EXPENSE",
                amount = 18_000L,
                agencyName = "Cocody",
                createdAt = Timestamp(Date(now))
            ),
            AccountingEntry(
                entryType = "REFUND",
                amount = 7_000L,
                agencyName = "Cocody",
                createdAt = Timestamp(Date(now))
            ),
            AccountingEntry(
                entryType = "REVENUE",
                amount = 90_000L,
                agencyName = "Cocody",
                createdAt = Timestamp(Date(now))
            ),
            AccountingEntry(
                entryType = "EXPENSE",
                amount = 40_000L,
                agencyName = "Yopougon",
                createdAt = Timestamp(Date(now))
            ),
            AccountingEntry(
                entryType = "EXPENSE",
                amount = 30_000L,
                agencyName = "Cocody",
                createdAt = Timestamp(Date(yesterday))
            )
        )

        val cocodyToday = AuthorizationEngine.computeTodayOperationTotalFcfa(entries, "Cocody", now)
        assertEquals(25_000L, cocodyToday)

        val cashierSession = ActiveRoleSession(
            role = WorkspaceRole.CAISSIER,
            operatorName = "Awa Koné",
            isolatedAgency = "Cocody"
        )
        val directorSession = ActiveRoleSession(
            role = WorkspaceRole.DIRECTEUR,
            operatorName = "Kouassi Yao",
            isolatedAgency = null
        )
        val policy = ManagerAccessPolicy(
            employeeId = "emp_awa_01",
            employeeName = "Awa Koné",
            dailyOperationCapFcfa = 30_000L
        )
        assertNotNull(AuthorizationEngine.resolvePolicyForSession(cashierSession, listOf(policy), listOf(cashierEmployee)))
        assertNull(AuthorizationEngine.resolvePolicyForSession(directorSession, listOf(policy), listOf(cashierEmployee)))

        // 25,000 today + 8,000 new expense > 30,000 daily cap -> RequiresApproval
        assertTrue(
            AuthorizationEngine.checkFinancialLimit(
                session = cashierSession,
                operation = SensitiveOperationType.LARGE_EXPENSE,
                amountFcfa = 8_000L,
                dailyCumulativeFcfa = cocodyToday,
                policy = policy
            ) is AuthorizationDecision.RequiresApproval
        )
    }

    @Test
    fun approvalRequestNormalizedRefPreservesPayloadHashIntegrity() {
        val cleanRef = "COM-0012"
        val hash = AuthorizationEngine.computePayloadHash(
            SensitiveOperationType.ORDER_CANCELLATION.name,
            cleanRef,
            12_500L,
            "Cocody"
        )
        val req = ApprovalRequestRecord(
            id = "req_cancel_1",
            agencyName = "Cocody",
            requestedBy = "Awa Koné",
            operationType = SensitiveOperationType.ORDER_CANCELLATION.name,
            resourceRef = cleanRef,
            amountFcfa = 12_500L,
            reason = "Erreur de saisie client",
            payloadHash = hash,
            status = ApprovalStatus.PENDING.name,
            expiresAtMillis = System.currentTimeMillis() + 3_600_000L
        )
        val director = ActiveRoleSession(
            role = WorkspaceRole.DIRECTEUR,
            operatorName = "Kouassi Yao",
            isolatedAgency = null,
            permissions = AccessPermission.entries.toSet()
        )
        assertTrue(AuthorizationEngine.validateApprovalReview(director, req) is AuthorizationDecision.Allowed)
    }
}
