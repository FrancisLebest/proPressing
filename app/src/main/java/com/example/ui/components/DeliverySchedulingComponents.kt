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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import com.example.data.CompanyConfig
import com.example.data.DeliveryBooking
import com.example.data.DeliveryBookingStatus
import com.example.data.DeliverySlot
import com.example.data.DeliverySlotAvailability
import com.example.data.EmployeeRecord
import com.example.ui.theme.AfricaGold
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonDanger
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SoftBlueContainer

private val PRESET_TIME_WINDOWS = listOf(
    "08:00" to "10:00",
    "10:00" to "12:00",
    "14:00" to "16:00",
    "16:00" to "18:00",
    "18:00" to "20:00"
)

/**
 * Interface Gérant : configuration des dates, plages horaires et capacités de livraison,
 * ainsi que le suivi des livraisons planifiées par les clients.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ManagerDeliverySchedulingPanel(
    company: CompanyConfig,
    employees: List<EmployeeRecord>,
    deliverySlots: List<DeliverySlot>,
    deliveryBookings: List<DeliveryBooking>,
    canManage: Boolean,
    onSaveSlot: (DeliverySlot) -> Unit,
    onToggleSlotActive: (DeliverySlot, Boolean) -> Unit,
    onDeleteSlot: (DeliverySlot) -> Unit,
    onGenerateWeekSlots: (agencyName: String, zone: String, driverName: String, maxCapacity: Int) -> Unit,
    onUpdateBookingStatus: (DeliveryBooking, DeliveryBookingStatus) -> Unit
) {
    val upcomingDates = remember { DeliverySlotAvailability.upcomingDateChoices(daysAhead = 7) }
    val availableAgencies = remember(company.agencies) {
        company.agencies.filter { it.isNotBlank() }.ifEmpty { listOf("Agence Principale") }
    }
    val drivers = remember(employees) {
        employees.filter { it.role == "LIVREUR" && it.active }
    }

    var selectedAgency by remember(availableAgencies) { mutableStateOf(availableAgencies.first()) }
    var dateIso by remember(upcomingDates) { mutableStateOf(upcomingDates.firstOrNull()?.first ?: "2026-12-05") }
    var startTime by remember { mutableStateOf("09:00") }
    var endTime by remember { mutableStateOf("11:00") }
    var zone by remember(company.commune) {
        mutableStateOf(company.commune.ifBlank { company.city.ifBlank { "Centre-ville" } })
    }
    var driverName by remember(drivers) {
        mutableStateOf(drivers.firstOrNull()?.fullName ?: "Livreur Pressing")
    }
    var maxCapText by remember { mutableStateOf("6") }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        if (canManage) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("manager_delivery_slot_config_card"),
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
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Configurer un créneau de livraison",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = RoyalBlue
                            )
                            Text(
                                text = "Les clients ne peuvent sélectionner que les créneaux actifs ayant des places libres.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Text("Date du créneau", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        upcomingDates.forEach { (iso, label) ->
                            FilterChip(
                                selected = dateIso == iso,
                                onClick = { dateIso = iso },
                                leadingIcon = {
                                    Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                label = { Text(label, maxLines = 1) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }

                    Text("Plage horaire", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PRESET_TIME_WINDOWS.forEach { (s, e) ->
                            FilterChip(
                                selected = startTime == s && endTime == e,
                                onClick = {
                                    startTime = s
                                    endTime = e
                                },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                label = { Text("$s - $e") },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = dateIso,
                            onValueChange = { dateIso = it.take(10) },
                            label = { Text("Date (AAAA-MM-JJ)") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1.2f)
                        )
                        OutlinedTextField(
                            value = startTime,
                            onValueChange = { startTime = it.take(5) },
                            label = { Text("Début") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(0.9f)
                        )
                        OutlinedTextField(
                            value = endTime,
                            onValueChange = { endTime = it.take(5) },
                            label = { Text("Fin") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(0.9f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = zone,
                            onValueChange = { zone = it.take(80) },
                            label = { Text("Zone / Quartier *") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1.3f)
                        )
                        OutlinedTextField(
                            value = maxCapText,
                            onValueChange = { maxCapText = it.filter { c -> c.isDigit() }.take(3) },
                            label = { Text("Capacité max") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(0.7f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = driverName,
                            onValueChange = { driverName = it.take(80) },
                            label = { Text("Livreur assigné") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                        if (availableAgencies.size > 1) {
                            OutlinedTextField(
                                value = selectedAgency,
                                onValueChange = { selectedAgency = it.take(80) },
                                label = { Text("Agence") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                onSaveSlot(
                                    DeliverySlot(
                                        agencyName = selectedAgency,
                                        dateIso = dateIso.trim(),
                                        startTime = startTime.trim(),
                                        endTime = endTime.trim(),
                                        zone = zone.trim(),
                                        driverName = driverName.trim(),
                                        maxCapacity = (maxCapText.toIntOrNull() ?: 6).coerceIn(1, 200),
                                        active = true
                                    )
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("create_delivery_slot_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Ajouter créneau", fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = {
                                onGenerateWeekSlots(
                                    selectedAgency,
                                    zone.trim(),
                                    driverName.trim(),
                                    (maxCapText.toIntOrNull() ?: 6).coerceIn(1, 200)
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, AfricaGold),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("generate_week_slots_button")
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color(0xFFB45309), modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Semaine type (5j)", color = MidnightNavy, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        // Configured slots inventory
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
                        text = "Créneaux configurés (${deliverySlots.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MidnightNavy
                    )
                    Surface(shape = RoundedCornerShape(50), color = SoftBlueContainer) {
                        Text(
                            text = "${deliverySlots.count { it.isAvailableForBooking }} dispo.",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = RoyalBlue,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                HorizontalDivider()

                if (deliverySlots.isEmpty()) {
                    Text(
                        text = "Aucun créneau de livraison configuré. Ajoutez une plage horaire ou générez la semaine type ci-dessus.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    deliverySlots.forEach { slot ->
                        val ratio = if (slot.maxCapacity > 0) {
                            (slot.bookedCount.toFloat() / slot.maxCapacity.toFloat()).coerceIn(0f, 1f)
                        } else 1f
                        val badgeColor = when {
                            !slot.active -> MaterialTheme.colorScheme.onSurfaceVariant
                            slot.remainingCapacity == 0 -> CrimsonDanger
                            else -> EmeraldSuccess
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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
                                            text = "${DeliverySlotAvailability.formatDateFriendlyFr(slot.dateIso)} · ${slot.timeRangeLabel}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${slot.zone} · ${slot.driverName.ifBlank { "Livreur" }}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (canManage) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Switch(
                                                checked = slot.active,
                                                onCheckedChange = { onToggleSlotActive(slot, it) }
                                            )
                                            if (slot.bookedCount == 0) {
                                                IconButton(onClick = { onDeleteSlot(slot) }) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Delete,
                                                        contentDescription = "Supprimer le créneau",
                                                        tint = CrimsonDanger
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                LinearProgressIndicator(
                                    progress = { ratio },
                                    color = badgeColor,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Text(
                                    text = "${slot.bookedCount}/${slot.maxCapacity} réservée(s) · ${slot.remainingCapacity} place(s) restante(s)",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = JetBrainsMonoFamily,
                                    color = badgeColor
                                )
                            }
                        }
                    }
                }
            }
        }

        // Scheduled client bookings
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
                Text(
                    text = "Réservations clients planifiées (${deliveryBookings.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MidnightNavy
                )
                HorizontalDivider()

                if (deliveryBookings.isEmpty()) {
                    Text(
                        text = "Aucune réservation client enregistrée sur vos créneaux pour l'instant.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    deliveryBookings.forEach { booking ->
                        val st = booking.statusEnum()
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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
                                    Text(
                                        text = "${booking.clientName} ${if (booking.orderNumber.isNotBlank()) "· ${booking.orderNumber}" else ""}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = when (st) {
                                            DeliveryBookingStatus.DELIVERED -> EmeraldContainer
                                            DeliveryBookingStatus.CANCELLED -> CrimsonContainer
                                            DeliveryBookingStatus.IN_TRANSIT -> AmberContainer
                                            DeliveryBookingStatus.SCHEDULED -> SoftBlueContainer
                                        }
                                    ) {
                                        Text(
                                            text = st.labelFr,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = when (st) {
                                                DeliveryBookingStatus.DELIVERED -> EmeraldSuccess
                                                DeliveryBookingStatus.CANCELLED -> CrimsonDanger
                                                DeliveryBookingStatus.IN_TRANSIT -> Color(0xFFB45309)
                                                DeliveryBookingStatus.SCHEDULED -> RoyalBlue
                                            },
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "${DeliverySlotAvailability.formatDateFriendlyFr(booking.dateIso)} · ${booking.timeRange} · ${booking.deliveryZone}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = RoyalBlue
                                )
                                Text(
                                    text = "Adresse : ${booking.deliveryAddress}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                if (booking.clientPhone.isNotBlank()) {
                                    Text(
                                        text = "Tél. : ${booking.clientPhone}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (canManage && (st == DeliveryBookingStatus.SCHEDULED || st == DeliveryBookingStatus.IN_TRANSIT)) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (st == DeliveryBookingStatus.SCHEDULED) {
                                            OutlinedButton(
                                                onClick = { onUpdateBookingStatus(booking, DeliveryBookingStatus.IN_TRANSIT) },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) {
                                                Text("Démarrer tournée")
                                            }
                                        }
                                        Button(
                                            onClick = { onUpdateBookingStatus(booking, DeliveryBookingStatus.DELIVERED) },
                                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess),
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Text("Marquer livrée", fontWeight = FontWeight.Bold)
                                        }
                                        OutlinedButton(
                                            onClick = { onUpdateBookingStatus(booking, DeliveryBookingStatus.CANCELLED) },
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonDanger),
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Text("Annuler")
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
}

/**
 * Module Client : permet au client de choisir une date et une plage horaire
 * parmi les créneaux disponibles configurés par le gérant du pressing.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ClientDeliverySlotSchedulerCard(
    deliverySlots: List<DeliverySlot>,
    defaultOrderNumber: String = "",
    defaultTrackingToken: String = "",
    defaultAddress: String = "",
    agencyFilter: String? = null,
    isBusy: Boolean = false,
    onBookSlot: (
        slot: DeliverySlot,
        orderNumber: String,
        trackingToken: String,
        clientName: String,
        clientPhone: String,
        deliveryAddress: String,
        notes: String
    ) -> Unit
) {
    val availableDates = remember(deliverySlots, agencyFilter) {
        DeliverySlotAvailability.availableDates(deliverySlots, agencyFilter)
    }
    var selectedDateIso by remember(availableDates) {
        mutableStateOf(availableDates.firstOrNull().orEmpty())
    }
    LaunchedEffect(availableDates) {
        if (selectedDateIso !in availableDates) {
            selectedDateIso = availableDates.firstOrNull().orEmpty()
        }
    }

    val slotsForSelectedDate = remember(deliverySlots, selectedDateIso, agencyFilter) {
        DeliverySlotAvailability.slotsForDate(deliverySlots, selectedDateIso, agencyFilter)
    }
    var selectedSlotId by remember(selectedDateIso) { mutableStateOf("") }
    val selectedSlot = remember(slotsForSelectedDate, selectedSlotId) {
        slotsForSelectedDate.firstOrNull { it.id == selectedSlotId } ?: slotsForSelectedDate.firstOrNull()
    }

    var clientName by remember { mutableStateOf("") }
    var clientPhone by remember { mutableStateOf("") }
    var orderNumber by remember(defaultOrderNumber) { mutableStateOf(defaultOrderNumber) }
    var deliveryAddress by remember(defaultAddress) { mutableStateOf(defaultAddress) }
    var notes by remember { mutableStateOf("") }
    var confirmedSlotSummary by remember { mutableStateOf<String?>(null) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("client_delivery_scheduler_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, RoyalBlue.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(shape = RoundedCornerShape(12.dp), color = SoftBlueContainer) {
                    Icon(
                        imageVector = Icons.Rounded.LocalShipping,
                        contentDescription = "Planification de livraison",
                        tint = RoyalBlue,
                        modifier = Modifier
                            .padding(8.dp)
                            .size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Planifier votre livraison à domicile",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MidnightNavy
                    )
                    Text(
                        text = "Choisissez une date et une plage horaire parmi les créneaux disponibles du pressing.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            confirmedSlotSummary?.let { summary ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = EmeraldContainer,
                    border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = EmeraldSuccess)
                        Text(
                            text = summary,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF065F46)
                        )
                    }
                }
            }

            if (availableDates.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = AmberContainer.copy(alpha = 0.7f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Aucun créneau de livraison disponible pour le moment. Le gérant du pressing n'a pas encore ouvert de plage horaire.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF92400E),
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else {
                Text(
                    text = "1. Sélectionnez une date",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    availableDates.forEach { d ->
                        val dateSlotsCount = DeliverySlotAvailability.slotsForDate(deliverySlots, d, agencyFilter).size
                        FilterChip(
                            selected = selectedDateIso == d,
                            onClick = { selectedDateIso = d },
                            leadingIcon = {
                                Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            label = {
                                Text(
                                    "${DeliverySlotAvailability.formatDateFriendlyFr(d)} ($dateSlotsCount)",
                                    maxLines = 1
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RoyalBlue,
                                selectedLabelColor = Color.White,
                                selectedLeadingIconColor = Color.White
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("client_delivery_date_$d")
                        )
                    }
                }

                Text(
                    text = "2. Sélectionnez une plage horaire",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    slotsForSelectedDate.forEach { slot ->
                        val isChosen = selectedSlot?.id == slot.id
                        Surface(
                            onClick = { selectedSlotId = slot.id },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isChosen) SoftBlueContainer.copy(alpha = 0.65f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
                            border = BorderStroke(
                                width = if (isChosen) 2.dp else 1.dp,
                                color = if (isChosen) RoyalBlue else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .testTag("client_delivery_slot_${slot.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Schedule,
                                        contentDescription = null,
                                        tint = if (isChosen) RoyalBlue else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Column {
                                        Text(
                                            text = slot.timeRangeLabel,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isChosen) RoyalBlue else MaterialTheme.colorScheme.onSurface
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.LocationOn,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = "${slot.zone} · ${slot.agencyName}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                                Surface(shape = RoundedCornerShape(50), color = EmeraldContainer) {
                                    Text(
                                        text = "${slot.remainingCapacity} place(s)",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = EmeraldSuccess,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider()

                Text(
                    text = "3. Coordonnées de livraison",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = clientName,
                        onValueChange = { clientName = it.take(100) },
                        label = { Text("Nom complet *") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = clientPhone,
                        onValueChange = { clientPhone = it.take(25) },
                        label = { Text("Téléphone") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = deliveryAddress,
                    onValueChange = { deliveryAddress = it.take(220) },
                    label = { Text("Adresse exacte de livraison *") },
                    placeholder = { Text("Ex. Cocody Angré 8e Tranche, Immeuble Horizon") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = orderNumber,
                        onValueChange = { orderNumber = it.take(32) },
                        label = { Text("N° Commande (optionnel)") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it.take(180) },
                        label = { Text("Instructions livreur") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                }

                Button(
                    onClick = {
                        val chosen = selectedSlot ?: return@Button
                        onBookSlot(
                            chosen,
                            orderNumber.trim(),
                            defaultTrackingToken.trim(),
                            clientName.trim(),
                            clientPhone.trim(),
                            deliveryAddress.trim(),
                            notes.trim()
                        )
                        confirmedSlotSummary =
                            "Livraison réservée le ${DeliverySlotAvailability.formatDateFriendlyFr(chosen.dateIso)} (${chosen.timeRangeLabel}) — ${chosen.zone}."
                        notes = ""
                    },
                    enabled = !isBusy &&
                        selectedSlot != null &&
                        selectedSlot.isAvailableForBooking &&
                        clientName.isNotBlank() &&
                        deliveryAddress.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("confirm_client_delivery_slot_button")
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (selectedSlot != null) {
                            "Confirmer (${DeliverySlotAvailability.formatDateFriendlyFr(selectedSlot.dateIso)} · ${selectedSlot.timeRangeLabel})"
                        } else {
                            "Sélectionnez un créneau"
                        },
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
