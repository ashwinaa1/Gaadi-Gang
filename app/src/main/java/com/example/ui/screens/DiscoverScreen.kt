package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AirlineSeatReclineNormal
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CarpoolRide
import com.example.data.model.PanIndiaCorridors
import com.example.data.model.RideScope
import com.example.data.model.UserProfile
import com.example.ui.UiState
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.BrightTeal
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.VerifiedGreen

@Composable
fun DiscoverScreen(
    currentUserId: String,
    profile: UserProfile?,
    ridesState: UiState<List<CarpoolRide>>,
    offlineQueuedRides: List<CarpoolRide>,
    selectedScope: RideScope?,
    selectedCity: String,
    searchQuery: String,
    onScopeSelected: (RideScope?) -> Unit,
    onCitySelected: (String) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onOfferRideClick: () -> Unit,
    onBookRideClick: (CarpoolRide) -> Unit,
    onTrackRideClick: (CarpoolRide) -> Unit,
) {
    val combinedRides = remember(ridesState, offlineQueuedRides, selectedScope, selectedCity, searchQuery) {
        val cloud = (ridesState as? UiState.Success)?.data.orEmpty()
        (offlineQueuedRides + cloud)
            .distinctBy { it.id }
            .filter { ride ->
                val matchesScope = selectedScope == null || ride.scopeEnum == selectedScope
                val matchesCity = selectedCity == "All India" ||
                    ride.originCity.contains(selectedCity, ignoreCase = true) ||
                    ride.destinationCity.contains(selectedCity, ignoreCase = true)
                val q = searchQuery.trim()
                val matchesQuery = q.isEmpty() ||
                    ride.corridorLabel.contains(q, ignoreCase = true) ||
                    ride.driverCompany.contains(q, ignoreCase = true) ||
                    ride.originHub.contains(q, ignoreCase = true) ||
                    ride.destinationHub.contains(q, ignoreCase = true)
                matchesScope && matchesCity && matchesQuery
            }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            HeroCorridorCard(
                isIntercity = selectedScope == RideScope.INTERCITY,
                profile = profile,
                onOfferRideClick = onOfferRideClick,
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                MetricTile(
                    label = "Wallet",
                    value = "₹${profile?.walletBalanceInr ?: 1500}",
                    modifier = Modifier.weight(1f),
                )
                MetricTile(
                    label = "Safety",
                    value = String.format("%.1f ★", profile?.ratingAvg ?: 5.0),
                    modifier = Modifier.weight(1f),
                )
                MetricTile(
                    label = "CO₂ Saved",
                    value = String.format("%.1f kg", profile?.co2SavedKg ?: 0.0),
                    icon = Icons.Rounded.Eco,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    val options = listOf<RideScope?>(null, RideScope.LOCAL, RideScope.INTERCITY)
                    options.forEachIndexed { idx, opt ->
                        SegmentedButton(
                            selected = selectedScope == opt,
                            onClick = { onScopeSelected(opt) },
                            shape = SegmentedButtonDefaults.itemShape(idx, options.size),
                        ) {
                            Text(
                                text = when (opt) {
                                    null -> "All Rides"
                                    RideScope.LOCAL -> "Local City"
                                    RideScope.INTERCITY -> "Intercity"
                                },
                                maxLines = 1,
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    placeholder = { Text("Search hub, corridor, or company…") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(PanIndiaCorridors.indianCities) { city ->
                        FilterChip(
                            selected = selectedCity == city,
                            onClick = { onCitySelected(city) },
                            label = { Text(city) },
                        )
                    }
                }
            }
        }

        when (ridesState) {
            is UiState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }
            is UiState.Error -> {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                    ) {
                        Text(
                            text = ridesState.message,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }
            }
            is UiState.Success -> {
                if (combinedRides.isEmpty()) {
                    item {
                        EmptyRidesCard(onOfferRideClick = onOfferRideClick)
                    }
                } else {
                    items(combinedRides, key = { it.id }) { ride ->
                        RideListingCard(
                            ride = ride,
                            isHost = ride.driverId == currentUserId,
                            alreadyJoined = ride.passengerIds.contains(currentUserId),
                            onBookClick = { onBookRideClick(ride) },
                            onTrackClick = { onTrackRideClick(ride) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroCorridorCard(
    isIntercity: Boolean,
    profile: UserProfile?,
    onOfferRideClick: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(168.dp),
        ) {
            Image(
                painter = painterResource(
                    id = if (isIntercity) R.drawable.img_intercity_route_1796224840979
                    else R.drawable.img_hero_corridor_1796224840404
                ),
                contentDescription = "GaadiGang corridor banner",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(DeepNavy.copy(alpha = 0.90f), DeepNavy.copy(alpha = 0.35f))
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = if (isIntercity) "PAN-INDIA EXPRESS CORRIDORS" else "DAILY CORPORATE COMMUTE",
                        style = MaterialTheme.typography.labelSmall,
                        color = BrightTeal,
                    )
                    Text(
                        text = profile?.let { "${it.city} • ${it.workHub}" } ?: "Coordinate Your Office Pool",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "Verified corporate rides across tech parks & expressways.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f),
                    )
                }
                Button(
                    onClick = onOfferRideClick,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("hero_offer_ride_button"),
                ) {
                    Icon(Icons.Rounded.DirectionsCar, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(8.dp))
                    Text("Offer a Ride")
                }
            }
        }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (icon != null) {
                    Icon(icon, contentDescription = null, tint = VerifiedGreen, modifier = Modifier.size(14.dp))
                }
                Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun RideListingCard(
    ride: CarpoolRide,
    isHost: Boolean,
    alreadyJoined: Boolean,
    onBookClick: () -> Unit,
    onTrackClick: () -> Unit,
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
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (ride.scopeEnum == RideScope.INTERCITY) MaterialTheme.colorScheme.tertiaryContainer
                        else MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Text(
                            text = if (ride.scopeEnum == RideScope.INTERCITY) "INTERCITY" else "LOCAL",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                    if (ride.pendingSyncLocal) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                        ) {
                            Text(
                                text = "QUEUED OFFLINE",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
                Text(
                    text = "₹${ride.fareInr}/seat",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = ride.corridorLabel,
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = "${ride.departureLabel} • ${ride.distanceKm} km • ${ride.vehicleModel} (${ride.vehiclePlate})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Rounded.Verified, contentDescription = "Verified Corporate Host", tint = VerifiedGreen, modifier = Modifier.size(16.dp))
                    Text(
                        text = "${ride.driverName} • ${ride.driverCompany}",
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Icon(Icons.Rounded.Star, contentDescription = null, tint = AmberGlow, modifier = Modifier.size(15.dp))
                    Text(String.format("%.1f", ride.driverRating), style = MaterialTheme.typography.labelMedium)
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(Icons.Rounded.AirlineSeatReclineNormal, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text("${ride.availableSeats}/${ride.totalSeats}", style = MaterialTheme.typography.labelMedium)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onTrackClick,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize(),
                ) {
                    Icon(Icons.Rounded.Route, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Preview Route")
                }

                when {
                    isHost -> {
                        Button(
                            onClick = onTrackClick,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize(),
                        ) {
                            Text("Manage Host Ride")
                        }
                    }
                    alreadyJoined -> {
                        Button(
                            onClick = onTrackClick,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize(),
                        ) {
                            Text("Seat Confirmed")
                        }
                    }
                    else -> {
                        Button(
                            onClick = onBookClick,
                            enabled = ride.availableSeats > 0 && !ride.pendingSyncLocal,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("book_ride_${ride.id}"),
                        ) {
                            Text(if (ride.availableSeats > 0) "Book Seat" else "Full")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyRidesCard(onOfferRideClick: () -> Unit) {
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
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Rounded.DirectionsCar,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(30.dp),
                )
            }
            Text("No open rides on this filter", style = MaterialTheme.typography.titleMedium)
            Text(
                "Be the first corporate host on this Pan-India corridor — publish your daily office commute or intercity trip.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
                onClick = onOfferRideClick,
                modifier = Modifier.testTag("empty_offer_ride_button"),
            ) {
                Text("Publish First Ride")
            }
        }
    }
}
