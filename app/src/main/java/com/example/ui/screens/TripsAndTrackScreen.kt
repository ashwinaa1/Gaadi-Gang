package com.example.ui.screens

import android.Manifest
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.BookingStatus
import com.example.data.model.CarpoolRide
import com.example.data.model.PanIndiaCorridors
import com.example.data.model.RideBooking
import com.example.data.model.RideCheckpoint
import com.example.data.model.RideStatus
import com.example.ui.UiState
import com.example.ui.components.CorridorTrackCanvas
import com.example.ui.theme.VerifiedGreen

@Composable
fun TripsAndTrackScreen(
    currentUserId: String,
    hostedRidesState: UiState<List<CarpoolRide>>,
    offlineQueuedRides: List<CarpoolRide>,
    passengerBookingsState: UiState<List<RideBooking>>,
    onOpenTracking: (String) -> Unit,
    onAdvanceTracking: (CarpoolRide, Boolean) -> Unit,
    onRateDriverClick: (RideBooking) -> Unit,
) {
    var tabIndex by remember { mutableIntStateOf(0) }
    val hosted = ((hostedRidesState as? UiState.Success)?.data.orEmpty() + offlineQueuedRides)
        .distinctBy { it.id }
    val bookings = (passengerBookingsState as? UiState.Success)?.data.orEmpty()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                listOf("My Bookings (${bookings.size})", "Hosted Rides (${hosted.size})").forEachIndexed { idx, label ->
                    SegmentedButton(
                        selected = tabIndex == idx,
                        onClick = { tabIndex = idx },
                        shape = SegmentedButtonDefaults.itemShape(idx, 2),
                    ) {
                        Text(label)
                    }
                }
            }
        }

        if (tabIndex == 0) {
            if (bookings.isEmpty()) {
                item {
                    EmptyTripsPlaceholder(
                        title = "No booked seats yet",
                        subtitle = "Explore local city or Pan-India intercity rides on the Commute tab to reserve your seat.",
                    )
                }
            } else {
                items(bookings, key = { it.id }) { booking ->
                    PassengerBookingCard(
                        booking = booking,
                        onTrackClick = { onOpenTracking(booking.rideId) },
                        onRateClick = { onRateDriverClick(booking) },
                    )
                }
            }
        } else {
            if (hosted.isEmpty()) {
                item {
                    EmptyTripsPlaceholder(
                        title = "No hosted rides yet",
                        subtitle = "Offer your daily office commute or intercity route to split fuel & toll costs with corporate peers.",
                    )
                }
            } else {
                items(hosted, key = { it.id }) { ride ->
                    HostedRideCard(
                        ride = ride,
                        onOpenTracking = { onOpenTracking(ride.id) },
                        onQuickAdvance = { onAdvanceTracking(ride, false) },
                    )
                }
            }
        }
    }
}

@Composable
private fun PassengerBookingCard(
    booking: RideBooking,
    onTrackClick: () -> Unit,
    onRateClick: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Text(
                        text = booking.statusEnum.label.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                ) {
                    Text(
                        text = "OTP: ${booking.boardingOtp}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            Text(booking.corridorLabel, style = MaterialTheme.typography.titleMedium)
            Text(
                text = "${booking.departureLabel} • Host: ${booking.driverName} • ₹${booking.totalFareInr} (${booking.paymentMethodEnum.label})",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onTrackClick,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("live_track_booking_${booking.id}"),
                ) {
                    Icon(Icons.Rounded.GpsFixed, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Live Track")
                }

                if (!booking.driverRated && booking.statusEnum != BookingStatus.CANCELLED) {
                    Button(
                        onClick = onRateClick,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("rate_safety_${booking.id}"),
                    ) {
                        Icon(Icons.Rounded.Star, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Rate Safety")
                    }
                }
            }
        }
    }
}

@Composable
private fun HostedRideCard(
    ride: CarpoolRide,
    onOpenTracking: () -> Unit,
    onQuickAdvance: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (ride.statusEnum == RideStatus.IN_PROGRESS) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceVariant,
                ) {
                    Text(
                        text = if (ride.pendingSyncLocal) "QUEUED OFFLINE" else ride.statusEnum.label.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
                Text(
                    text = "${ride.passengerIds.size}/${ride.totalSeats} Booked • ₹${ride.fareInr}",
                    style = MaterialTheme.typography.labelMedium,
                )
            }

            Text(ride.corridorLabel, style = MaterialTheme.typography.titleMedium)
            Text(
                text = "Checkpoint: ${ride.currentWaypoint} • ${(ride.liveProgress * 100).toInt()}% • ETA ${ride.etaMinutes}m",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onOpenTracking,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize(),
                ) {
                    Text("Live Console")
                }
                if (ride.statusEnum == RideStatus.OPEN || ride.statusEnum == RideStatus.IN_PROGRESS) {
                    Button(
                        onClick = onQuickAdvance,
                        enabled = !ride.pendingSyncLocal,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("advance_ride_${ride.id}"),
                    ) {
                        Text(if (ride.statusEnum == RideStatus.OPEN) "Start Trip" else "Next Checkpoint")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiveTrackingSheet(
    ride: CarpoolRide,
    isHost: Boolean,
    checkpoints: List<RideCheckpoint>,
    onDismiss: () -> Unit,
    onAdvanceTracking: (useGps: Boolean) -> Unit,
) {
    val context = LocalContext.current
    val waypoints = remember(ride.id) { PanIndiaCorridors.findWaypointsForRide(ride) }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted ->
            onAdvanceTracking(granted)
        }
    )

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(ride.corridorLabel, style = MaterialTheme.typography.headlineSmall)

            CorridorTrackCanvas(
                originLabel = ride.originHub,
                destinationLabel = ride.destinationHub,
                currentWaypoint = ride.currentWaypoint,
                progress = ride.liveProgress,
                etaMinutes = ride.etaMinutes,
                lat = ride.liveLat,
                lng = ride.liveLng,
                waypoints = waypoints,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(
                                Intent.EXTRA_TEXT,
                                "GaadiGang Safety Share: Riding ${ride.corridorLabel} with ${ride.driverName} (${ride.vehicleModel}, ${ride.vehiclePlate}). Live checkpoint: ${ride.currentWaypoint}, ETA ${ride.etaMinutes} min."
                            )
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "Share Live Trip Status"))
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("share_sos_trip_button"),
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Safety Share")
                }

                if (isHost && (ride.statusEnum == RideStatus.OPEN || ride.statusEnum == RideStatus.IN_PROGRESS)) {
                    Button(
                        onClick = {
                            locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("broadcast_gps_checkpoint_button"),
                    ) {
                        Icon(Icons.Rounded.GpsFixed, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(6.dp))
                        Text(if (ride.statusEnum == RideStatus.OPEN) "Start + GPS" else "Ping GPS Checkpoint")
                    }
                }
            }

            Text("Checkpoint Log", style = MaterialTheme.typography.titleSmall)
            if (checkpoints.isEmpty()) {
                Text(
                    text = "Awaiting live highway/city checkpoint pings from ${ride.driverName}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                checkpoints.forEach { cp ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Rounded.Shield, contentDescription = null, tint = VerifiedGreen, modifier = Modifier.size(16.dp))
                                Text(cp.label, style = MaterialTheme.typography.bodyMedium)
                            }
                            Text(
                                text = "${(cp.progress * 100).toInt()}%",
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyTripsPlaceholder(title: String, subtitle: String) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                Icons.Rounded.DirectionsCar,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(36.dp),
            )
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
