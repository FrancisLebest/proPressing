package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * Créneau de livraison configuré par le gérant du pressing.
 * Stocké sous `users/{userId}/delivery_slots/{slotId}`.
 */
@Keep
@IgnoreExtraProperties
data class DeliverySlot(
    @DocumentId val id: String = "",
    val userId: String = "",
    val agencyName: String = "",
    val dateIso: String = "",
    val startTime: String = "",
    val endTime: String = "",
    val zone: String = "",
    val driverName: String = "",
    val maxCapacity: Int = 5,
    val bookedCount: Int = 0,
    val active: Boolean = true,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    val remainingCapacity: Int
        get() = (maxCapacity - bookedCount).coerceAtLeast(0)

    val isAvailableForBooking: Boolean
        get() = active && maxCapacity > 0 && bookedCount < maxCapacity

    val timeRangeLabel: String
        get() = "${startTime.trim()} - ${endTime.trim()}"

    fun toCreateMap(ownerUid: String): Map<String, Any> = mapOf(
        "userId" to ownerUid,
        "agencyName" to agencyName.trim().ifBlank { "Agence Principale" }.take(100),
        "dateIso" to dateIso.trim().take(12),
        "startTime" to startTime.trim().take(8),
        "endTime" to endTime.trim().take(8),
        "zone" to zone.trim().take(100),
        "driverName" to driverName.trim().take(100),
        "maxCapacity" to maxCapacity.coerceIn(1, 200),
        "bookedCount" to 0,
        "active" to active,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toConfigUpdateMap(): Map<String, Any> = mapOf(
        "agencyName" to agencyName.trim().ifBlank { "Agence Principale" }.take(100),
        "dateIso" to dateIso.trim().take(12),
        "startTime" to startTime.trim().take(8),
        "endTime" to endTime.trim().take(8),
        "zone" to zone.trim().take(100),
        "driverName" to driverName.trim().take(100),
        "maxCapacity" to maxCapacity.coerceIn(bookedCount.coerceAtLeast(1), 200),
        "active" to active,
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

enum class DeliveryBookingStatus(val labelFr: String) {
    SCHEDULED("Planifiée"),
    IN_TRANSIT("En cours de livraison"),
    DELIVERED("Livrée"),
    CANCELLED("Annulée");

    companion object {
        fun fromRaw(raw: String): DeliveryBookingStatus =
            entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) } ?: SCHEDULED
    }
}

/**
 * Réservation client sur un créneau de livraison configuré par le gérant.
 * Stockée sous `users/{userId}/delivery_bookings/{bookingId}`.
 */
@Keep
@IgnoreExtraProperties
data class DeliveryBooking(
    @DocumentId val id: String = "",
    val userId: String = "",
    val slotId: String = "",
    val orderNumber: String = "",
    val trackingToken: String = "",
    val clientName: String = "",
    val clientPhone: String = "",
    val deliveryAddress: String = "",
    val deliveryZone: String = "",
    val agencyName: String = "",
    val dateIso: String = "",
    val timeRange: String = "",
    val status: String = DeliveryBookingStatus.SCHEDULED.name,
    val notes: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun statusEnum(): DeliveryBookingStatus = DeliveryBookingStatus.fromRaw(status)

    fun toCreateMap(ownerUid: String): Map<String, Any> = mapOf(
        "userId" to ownerUid,
        "slotId" to slotId.trim().take(128),
        "orderNumber" to orderNumber.trim().take(40),
        "trackingToken" to trackingToken.trim().take(32),
        "clientName" to clientName.trim().take(120),
        "clientPhone" to clientPhone.trim().take(30),
        "deliveryAddress" to deliveryAddress.trim().take(250),
        "deliveryZone" to deliveryZone.trim().take(100),
        "agencyName" to agencyName.trim().ifBlank { "Agence Principale" }.take(100),
        "dateIso" to dateIso.trim().take(12),
        "timeRange" to timeRange.trim().take(30),
        "status" to DeliveryBookingStatus.SCHEDULED.name,
        "notes" to notes.trim().take(300),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

object DeliverySlotAvailability {

    private val isoRegex = Regex("""^\d{4}-\d{2}-\d{2}$""")
    private val timeRegex = Regex("""^([01]\d|2[0-3]):[0-5]\d$""")

    fun isValidIsoDate(dateIso: String): Boolean = isoRegex.matches(dateIso.trim())

    fun isValidTime(hhmm: String): Boolean = timeRegex.matches(hhmm.trim())

    fun validateSlotInput(slot: DeliverySlot): String? {
        if (!isValidIsoDate(slot.dateIso)) {
            return "Format de date invalide (attendu AAAA-MM-JJ)."
        }
        if (!isValidTime(slot.startTime) || !isValidTime(slot.endTime)) {
            return "Format d'horaire invalide (attendu HH:MM, ex. 09:00)."
        }
        if (slot.startTime.trim() >= slot.endTime.trim()) {
            return "L'heure de fin doit être postérieure à l'heure de début."
        }
        if (slot.maxCapacity !in 1..200) {
            return "La capacité du créneau doit être comprise entre 1 et 200 livraisons."
        }
        if (slot.zone.trim().isEmpty()) {
            return "Indiquez la zone ou le quartier desservi."
        }
        return null
    }

    fun availableSlots(
        slots: List<DeliverySlot>,
        agencyFilter: String? = null
    ): List<DeliverySlot> = slots
        .asSequence()
        .filter { it.isAvailableForBooking }
        .filter { agencyFilter.isNullOrBlank() || it.agencyName.equals(agencyFilter, ignoreCase = true) }
        .sortedWith(compareBy<DeliverySlot> { it.dateIso }.thenBy { it.startTime })
        .toList()

    fun availableDates(
        slots: List<DeliverySlot>,
        agencyFilter: String? = null
    ): List<String> = availableSlots(slots, agencyFilter)
        .map { it.dateIso }
        .distinct()

    fun slotsForDate(
        slots: List<DeliverySlot>,
        dateIso: String,
        agencyFilter: String? = null
    ): List<DeliverySlot> = availableSlots(slots, agencyFilter)
        .filter { it.dateIso == dateIso }

    fun upcomingDateChoices(daysAhead: Int = 7): List<Pair<String, String>> {
        val isoFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val displayFmt = SimpleDateFormat("EEE dd MMM", Locale.FRENCH)
        val cal = Calendar.getInstance()
        return (0 until daysAhead.coerceIn(1, 30)).map { offset ->
            val c = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, offset) }
            val iso = isoFmt.format(c.time)
            val label = when (offset) {
                0 -> "Aujourd'hui ($iso)"
                1 -> "Demain ($iso)"
                else -> "${displayFmt.format(c.time).replaceFirstChar { it.uppercase() }} ($iso)"
            }
            iso to label
        }
    }

    fun formatDateFriendlyFr(dateIso: String): String {
        if (!isValidIsoDate(dateIso)) return dateIso
        return try {
            val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(dateIso) ?: return dateIso
            SimpleDateFormat("EEE dd MMM yyyy", Locale.FRENCH)
                .format(parsed)
                .replaceFirstChar { it.uppercase() }
        } catch (_: Exception) {
            dateIso
        }
    }
}

/**
 * Délégation granulaire d'administration des rôles / modules pour un agent ou gestionnaire.
 * Stockée sous `users/{userId}/agent_delegations/{delegationId}`.
 */
@Keep
@IgnoreExtraProperties
data class AgentDelegation(
    @DocumentId val id: String = "",
    val userId: String = "",
    val delegateEmployeeId: String = "",
    val delegateName: String = "",
    val delegateRoleCode: String = "",
    val allowedAgencies: List<String> = emptyList(),
    val delegatedAtomicCodes: List<String> = emptyList(),
    val deniedAtomicCodes: List<String> = emptyList(),
    val maxDiscountPercent: Int = 5,
    val maxRefundFcfa: Long = 5_000L,
    val expiresAtMillis: Long = 0L,
    val canManageSubRoles: Boolean = false,
    val active: Boolean = true,
    val grantedBy: String = "",
    val notes: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun isExpiredAt(nowMillis: Long = System.currentTimeMillis()): Boolean =
        expiresAtMillis > 0L && nowMillis > expiresAtMillis

    fun isEffectiveAt(nowMillis: Long = System.currentTimeMillis()): Boolean =
        active && !isExpiredAt(nowMillis) && effectiveDelegatedCodes().isNotEmpty()

    fun effectiveDelegatedCodes(): Set<String> =
        (delegatedAtomicCodes.toSet() - deniedAtomicCodes.toSet())
            .filter { code -> AtomicPermissionRegistry.byCode[code]?.isDelegable == true }
            .toSet()

    fun toFirestoreMap(ownerUid: String, isCreate: Boolean): Map<String, Any> {
        val safeDelegated = effectiveDelegatedCodes().sorted()
        val safeDenied = deniedAtomicCodes
            .map { it.trim() }
            .filter { it.isNotEmpty() && AtomicPermissionRegistry.byCode.containsKey(it) }
            .distinct()
            .sorted()
        val map = mutableMapOf<String, Any>(
            "userId" to ownerUid,
            "delegateEmployeeId" to delegateEmployeeId.trim().take(128),
            "delegateName" to delegateName.trim().take(120),
            "delegateRoleCode" to delegateRoleCode.trim().take(40),
            "allowedAgencies" to allowedAgencies.map { it.trim().take(100) }.filter { it.isNotEmpty() }.distinct(),
            "delegatedAtomicCodes" to safeDelegated,
            "deniedAtomicCodes" to safeDenied,
            "maxDiscountPercent" to maxDiscountPercent.coerceIn(0, 30),
            "maxRefundFcfa" to maxRefundFcfa.coerceIn(0L, 100_000_000L),
            "expiresAtMillis" to expiresAtMillis.coerceAtLeast(0L),
            "canManageSubRoles" to false, // Toujours false côté client par sécurité anti-escalade
            "active" to active,
            "grantedBy" to grantedBy.trim().take(100),
            "notes" to notes.trim().take(300),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (isCreate) {
            map["createdAt"] = FieldValue.serverTimestamp()
        }
        return map
    }
}

/**
 * Validateur pur garantissant l'absence d'escalade de privilèges lors des délégations granulaires.
 */
object DelegationPolicyValidator {

    val forbiddenPrivilegedCodes: Set<String> = AtomicPermissionRegistry.allPermissions
        .filter { !it.isDelegable }
        .map { it.code }
        .toSet()

    fun validate(
        actorSession: ActiveRoleSession,
        delegation: AgentDelegation,
        nowMillis: Long = System.currentTimeMillis()
    ): AuthorizationDecision {
        if (actorSession.role != WorkspaceRole.DIRECTEUR && !actorSession.isSuperAdmin) {
            return AuthorizationDecision.Denied(
                "Seul l'Admin Pressing (Directeur) ou le Super-Admin peut déléguer des permissions granulaires."
            )
        }
        if (delegation.delegateEmployeeId.isBlank() || delegation.delegateName.isBlank()) {
            return AuthorizationDecision.Denied("Sélectionnez un agent bénéficiaire valide.")
        }
        if (delegation.allowedAgencies.isEmpty()) {
            return AuthorizationDecision.Denied("Sélectionnez au moins une agence autorisée.")
        }
        if (delegation.canManageSubRoles) {
            return AuthorizationDecision.Denied(
                "Sous-délégation en cascade interdite par politique anti-escalade."
            )
        }
        val forbiddenRequested = delegation.delegatedAtomicCodes.filter {
            it in forbiddenPrivilegedCodes || AtomicPermissionRegistry.byCode[it]?.isDelegable != true
        }
        if (forbiddenRequested.isNotEmpty()) {
            return AuthorizationDecision.Denied(
                "Permissions non délégables détectées : ${forbiddenRequested.joinToString(", ")}."
            )
        }
        if (delegation.effectiveDelegatedCodes().isEmpty()) {
            return AuthorizationDecision.Denied("Sélectionnez au moins une permission atomique autorisée.")
        }
        if (delegation.expiresAtMillis in 1L..nowMillis) {
            return AuthorizationDecision.Denied("La date d'expiration de la délégation est déjà dépassée.")
        }
        if (delegation.maxDiscountPercent !in 0..30 || delegation.maxRefundFcfa < 0L) {
            return AuthorizationDecision.Denied("Les plafonds financiers de délégation sont invalides.")
        }
        return AuthorizationDecision.Allowed
    }
}
