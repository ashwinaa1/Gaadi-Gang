package com.example.ui.components

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.CarpoolRide
import com.example.data.model.CorporateRole
import com.example.data.model.PanIndiaCorridors
import com.example.data.model.PaymentMethod
import com.example.data.model.RideBooking
import com.example.data.model.RideNotification
import com.example.data.model.RideScope
import com.example.data.model.UserProfile
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.VerifiedGreen

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProfileSetupDialog(
    initialName: String,
    initialPhone: String = "",
    existingProfile: UserProfile?,
    onDismiss: () -> Unit,
    onSave: (
        displayName: String,
        phone: String,
        companyName: String,
        role: CorporateRole,
        homeHub: String,
        workHub: String,
        city: String,
        upiId: String,
        vehicleModel: String,
        vehiclePlate: String,
    ) -> Unit,
) {
    var displayName by remember { mutableStateOf(existingProfile?.displayName ?: initialName) }
    var phone by remember { mutableStateOf(existingProfile?.phone ?: initialPhone) }
    var companyName by remember { mutableStateOf(existingProfile?.companyName.orEmpty()) }
    var role by remember { mutableStateOf(existingProfile?.roleEnum ?: CorporateRole.EMPLOYEE) }
    var city by remember { mutableStateOf(existingProfile?.city ?: "Bengaluru") }
    var homeHub by remember { mutableStateOf(existingProfile?.homeHub.orEmpty()) }
    var workHub by remember { mutableStateOf(existingProfile?.workHub.orEmpty()) }
    var upiId by remember { mutableStateOf(existingProfile?.upiId.orEmpty()) }
    var vehicleModel by remember { mutableStateOf(existingProfile?.vehicleModel.orEmpty()) }
    var vehiclePlate by remember { mutableStateOf(existingProfile?.vehiclePlate.orEmpty()) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (existingProfile == null) "Complete Corporate Profile" else "Edit Commuter Profile",
                style = MaterialTheme.typography.headlineSmall,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Verify your corporate identity and default hubs for trusted carpooling.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    CorporateRole.entries.forEach { r ->
                        FilterChip(
                            selected = role == r,
                            onClick = { role = r },
                            label = { Text(r.label) },
                        )
                    }
                }
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    label = { Text("Full Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = companyName,
                    onValueChange = { companyName = it },
                    label = { Text("Company / Business Name *") },
                    placeholder = { Text("e.g., Infosys, FinEdge, Self-Employed") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = city,
                    onValueChange = { city = it },
                    label = { Text("Primary City *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = homeHub,
                    onValueChange = { homeHub = it },
                    label = { Text("Home Hub / Locality *") },
                    placeholder = { Text("e.g., Indiranagar / Powai / CyberCity") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = workHub,
                    onValueChange = { workHub = it },
                    label = { Text("Office / Business Hub *") },
                    placeholder = { Text("e.g., Whitefield ITPL / BKC / Hinjewadi") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = upiId,
                    onValueChange = { upiId = it },
                    label = { Text("UPI VPA (Optional)") },
                    placeholder = { Text("name@okicici") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Mobile Number") },
                    placeholder = { Text("+91 9876543210") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = vehicleModel,
                    onValueChange = { vehicleModel = it },
                    label = { Text("Vehicle Model (For Ride Hosts)") },
                    placeholder = { Text("e.g., Tata Nexon EV / Honda City") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = vehiclePlate,
                    onValueChange = { vehiclePlate = it.uppercase() },
                    label = { Text("Registration Plate") },
                    placeholder = { Text("e.g., KA01AB1234") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (errorText != null) {
                    Text(
                        text = errorText.orEmpty(),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (displayName.isBlank() || companyName.isBlank() || homeHub.isBlank() || workHub.isBlank()) {
                        errorText = "Please fill in Name, Company, Home Hub, and Work Hub."
                        return@Button
                    }
                    onSave(displayName, phone, companyName, role, homeHub, workHub, city, upiId, vehicleModel, vehiclePlate)
                },
                modifier = Modifier.testTag("save_profile_button"),
            ) {
                Text("Save Profile")
            }
        },
        dismissButton = {
            if (existingProfile != null) {
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PublishRideSheet(
    userProfile: UserProfile?,
    onDismiss: () -> Unit,
    onPublish: (
        scope: RideScope,
        originCity: String,
        originHub: String,
        destinationCity: String,
        destinationHub: String,
        departureLabel: String,
        distanceKm: Long,
        fareInr: Long,
        totalSeats: Long,
        vehicleModel: String,
        vehiclePlate: String,
        startLat: Double,
        startLng: Double,
    ) -> Unit,
) {
    var scope by remember { mutableStateOf(RideScope.LOCAL) }
    val matchingPresets = remember(scope) {
        PanIndiaCorridors.presets.filter { it.scope == scope }
    }
    var selectedPreset by remember(scope) { mutableStateOf(matchingPresets.first()) }
    var originCity by remember(selectedPreset) { mutableStateOf(selectedPreset.originCity) }
    var originHub by remember(selectedPreset) { mutableStateOf(selectedPreset.originHub) }
    var destCity by remember(selectedPreset) { mutableStateOf(selectedPreset.destinationCity) }
    var destHub by remember(selectedPreset) { mutableStateOf(selectedPreset.destinationHub) }
    var departureLabel by remember { mutableStateOf("08:30 AM") }
    var distanceKm by remember(selectedPreset) { mutableStateOf(selectedPreset.distanceKm.toString()) }
    var fareInr by remember(selectedPreset) { mutableStateOf(selectedPreset.suggestedFareInr.toString()) }
    var seats by remember { mutableIntStateOf(3) }
    var vehicleModel by remember { mutableStateOf(userProfile?.vehicleModel ?: "Tata Nexon EV") }
    var vehiclePlate by remember { mutableStateOf(userProfile?.vehiclePlate ?: "KA01CP2026") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Offer Corporate Carpool",
                style = MaterialTheme.typography.headlineSmall,
            )
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                RideScope.entries.forEachIndexed { index, item ->
                    SegmentedButton(
                        selected = scope == item,
                        onClick = { scope = item },
                        shape = SegmentedButtonDefaults.itemShape(index, RideScope.entries.size),
                    ) {
                        Text(item.label)
                    }
                }
            }

            Text(
                text = "Quick Corridor Presets",
                style = MaterialTheme.typography.labelLarge,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                matchingPresets.forEach { preset ->
                    FilterChip(
                        selected = selectedPreset.id == preset.id,
                        onClick = { selectedPreset = preset },
                        label = {
                            Text(
                                if (preset.scope == RideScope.LOCAL) "${preset.originCity}: ${preset.originHub.take(12)}..."
                                else "${preset.originCity} -> ${preset.destinationCity}"
                            )
                        },
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = originCity,
                    onValueChange = { originCity = it },
                    label = { Text("Origin City") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = destCity,
                    onValueChange = { destCity = it },
                    label = { Text("Dest City") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }
            OutlinedTextField(
                value = originHub,
                onValueChange = { originHub = it },
                label = { Text("Pickup Hub") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = destHub,
                onValueChange = { destHub = it },
                label = { Text("Drop Hub") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = departureLabel,
                    onValueChange = { departureLabel = it },
                    label = { Text("Departure") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = fareInr,
                    onValueChange = { fareInr = it.filter(Char::isDigit) },
                    label = { Text("Fare (₹/seat)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = distanceKm,
                    onValueChange = { distanceKm = it.filter(Char::isDigit) },
                    label = { Text("Km") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(0.75f),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Available Seats", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(1, 2, 3, 4).forEach { count ->
                        FilterChip(
                            selected = seats == count,
                            onClick = { seats = count },
                            label = { Text("$count") },
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = vehicleModel,
                    onValueChange = { vehicleModel = it },
                    label = { Text("Vehicle") },
                    singleLine = true,
                    modifier = Modifier.weight(1.2f),
                )
                OutlinedTextField(
                    value = vehiclePlate,
                    onValueChange = { vehiclePlate = it.uppercase() },
                    label = { Text("Plate No.") },
                    singleLine = true,
                    modifier = Modifier.weight(0.9f),
                )
            }

            if (errorMsg != null) {
                Text(errorMsg.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            Button(
                onClick = {
                    val dist = distanceKm.toLongOrNull() ?: 0L
                    val fare = fareInr.toLongOrNull() ?: 0L
                    if (originCity.isBlank() || originHub.isBlank() || destCity.isBlank() || destHub.isBlank()) {
                        errorMsg = "Origin and destination hubs are required."
                        return@Button
                    }
                    if (dist !in 1L..3000L || fare !in 10L..25000L) {
                        errorMsg = "Distance must be 1–3000 km and fare ₹10–₹25,000."
                        return@Button
                    }
                    val wp = selectedPreset.waypoints.firstOrNull()
                    onPublish(
                        scope,
                        originCity,
                        originHub,
                        destCity,
                        destHub,
                        departureLabel,
                        dist,
                        fare,
                        seats.toLong(),
                        vehicleModel,
                        vehiclePlate,
                        wp?.lat ?: 12.9716,
                        wp?.lng ?: 77.5946,
                    )
                    onDismiss()
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("confirm_publish_ride_button"),
            ) {
                Text("Publish Carpool Ride")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaymentCheckoutSheet(
    ride: CarpoolRide,
    walletBalanceInr: Long,
    onDismiss: () -> Unit,
    onConfirmBooking: (PaymentMethod) -> Unit,
) {
    val context = LocalContext.current
    var selectedMethod by remember { mutableStateOf(PaymentMethod.UPI) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text("Secure Seat Checkout", style = MaterialTheme.typography.headlineSmall)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(ride.corridorLabel, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "${ride.departureLabel} • Host: ${ride.driverName} (${ride.driverCompany})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("1 Seat • GST Inclusive", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = "₹${ride.fareInr}",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            Text("Select Settlement Method", style = MaterialTheme.typography.labelLarge)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PaymentMethodOption(
                    title = "UPI Instant Pay (GPay / PhonePe / BHIM)",
                    subtitle = "Zero convenience fee • Instant settlement ref",
                    icon = Icons.Rounded.QrCode2,
                    selected = selectedMethod == PaymentMethod.UPI,
                    onClick = { selectedMethod = PaymentMethod.UPI },
                )
                PaymentMethodOption(
                    title = "Corporate Wallet (Balance: ₹$walletBalanceInr)",
                    subtitle = if (walletBalanceInr >= ride.fareInr) "Instant auto-deduction with GST invoice"
                    else "Insufficient balance — top up in Wallet tab",
                    icon = Icons.Rounded.AccountBalanceWallet,
                    selected = selectedMethod == PaymentMethod.CORPORATE_WALLET,
                    onClick = { selectedMethod = PaymentMethod.CORPORATE_WALLET },
                )
                PaymentMethodOption(
                    title = "Corporate Credit / Expense Card",
                    subtitle = "Reimbursable corporate travel tag",
                    icon = Icons.Rounded.CreditCard,
                    selected = selectedMethod == PaymentMethod.CARD,
                    onClick = { selectedMethod = PaymentMethod.CARD },
                )
            }

            if (selectedMethod == PaymentMethod.UPI) {
                OutlinedButton(
                    onClick = {
                        val upiUri = Uri.parse(
                            "upi://pay?pa=gaadigang@icici&pn=GaadiGang%20India&am=${ride.fareInr}&cu=INR&tn=${Uri.encode(ride.corridorLabel)}"
                        )
                        val intent = Intent(Intent.ACTION_VIEW, upiUri)
                        runCatching { context.startActivity(intent) }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Open External UPI App (Optional)")
                }
            }

            Button(
                onClick = {
                    onConfirmBooking(selectedMethod)
                    onDismiss()
                },
                enabled = selectedMethod != PaymentMethod.CORPORATE_WALLET || walletBalanceInr >= ride.fareInr,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("confirm_pay_book_button"),
            ) {
                Text("Pay ₹${ride.fareInr} & Confirm Seat")
            }
        }
    }
}

@Composable
private fun PaymentMethodOption(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        tonalElevation = if (selected) 2.dp else 0.dp,
        border = androidx.compose.foundation.BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(icon, contentDescription = title, tint = MaterialTheme.colorScheme.primary)
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SafetyRatingDialog(
    booking: RideBooking,
    onDismiss: () -> Unit,
    onSubmit: (score: Long, safety: Long, punctuality: Long, tags: List<String>, comment: String) -> Unit,
) {
    var score by remember { mutableLongStateOf(5L) }
    var safetyScore by remember { mutableLongStateOf(5L) }
    var punctualityScore by remember { mutableLongStateOf(5L) }
    val selectedTags = remember { mutableStateListOf("Verified Corp ID", "Smooth Driving") }
    var comment by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.Shield, contentDescription = "Safety Rating", tint = VerifiedGreen) },
        title = { Text("Rate Safety & Ride Quality") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Host: ${booking.driverName} • ${booking.corridorLabel}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                StarRow("Overall Experience", score) { score = it }
                StarRow("Driving Safety", safetyScore) { safetyScore = it }
                StarRow("Punctuality", punctualityScore) { punctualityScore = it }

                Text("Safety Badges", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    PanIndiaCorridors.safetyTags.forEach { tag ->
                        val active = tag in selectedTags
                        FilterChip(
                            selected = active,
                            onClick = {
                                if (active) selectedTags.remove(tag)
                                else if (selectedTags.size < 5) selectedTags.add(tag)
                            },
                            label = { Text(tag) },
                        )
                    }
                }
                OutlinedTextField(
                    value = comment,
                    onValueChange = { comment = it.take(300) },
                    label = { Text("Safety Notes (Optional)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSubmit(score, safetyScore, punctualityScore, selectedTags.toList(), comment)
                    onDismiss()
                },
                modifier = Modifier.testTag("submit_safety_rating_button"),
            ) {
                Text("Submit Rating")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}

@Composable
private fun StarRow(label: String, value: Long, onChange: (Long) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Row {
            (1L..5L).forEach { star ->
                IconButton(
                    onClick = { onChange(star) },
                    modifier = Modifier.size(36.dp),
                ) {
                    Icon(
                        imageVector = if (star <= value) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                        contentDescription = "$star stars",
                        tint = if (star <= value) AmberGlow else MaterialTheme.colorScheme.outline,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlertsSheet(
    notifications: List<RideNotification>,
    onMarkRead: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Ride & Safety Alerts", style = MaterialTheme.typography.headlineSmall)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close alerts")
                }
            }
            if (notifications.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        Icons.Rounded.Notifications,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(40.dp),
                    )
                    Text("No alerts yet", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Seat confirmations, live tracking pings, and wallet receipts appear here.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(notifications, key = { it.id }) { notif ->
                        Surface(
                            onClick = { if (!notif.read) onMarkRead(notif.id) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (notif.read) MaterialTheme.colorScheme.surfaceVariant
                            else MaterialTheme.colorScheme.primaryContainer,
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(notif.title, style = MaterialTheme.typography.titleSmall)
                                    if (!notif.read) {
                                        Text(
                                            "NEW",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.secondary,
                                        )
                                    }
                                }
                                Text(
                                    notif.body,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
