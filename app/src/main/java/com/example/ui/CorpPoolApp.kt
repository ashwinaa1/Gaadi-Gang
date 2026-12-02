package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.auth.AuthScreen
import com.example.auth.signOutUser
import com.example.data.model.CarpoolRide
import com.example.data.model.RideBooking
import com.example.data.offline.OfflineSyncDatabase
import com.example.data.repository.CorpPoolRepository
import com.example.platform.ConnectivityMonitor
import com.example.platform.LiveLocationTracker
import com.example.platform.RideNotificationManager
import com.example.ui.components.AlertsSheet
import com.example.ui.components.PaymentCheckoutSheet
import com.example.ui.components.ProfileSetupDialog
import com.example.ui.components.PublishRideSheet
import com.example.ui.components.SafetyRatingDialog
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.LiveTrackingSheet
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.TripsAndTrackScreen
import com.example.ui.screens.WalletScreen
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

private enum class CorpDest(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    DISCOVER("discover", "Commute", Icons.Rounded.DirectionsCar, Icons.Outlined.DirectionsCar),
    TRIPS("trips", "Trips", Icons.Rounded.Route, Icons.Outlined.Route),
    WALLET("wallet", "Wallet", Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
    PROFILE("profile", "Profile", Icons.Rounded.Person, Icons.Outlined.Person),
}

@Composable
fun CorpPoolRoot(auth: FirebaseAuth = Firebase.auth) {
    var currentUser by remember { mutableStateOf(auth.currentUser) }

    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = auth.currentUser })
    } else {
        val uid = user.uid
        key(uid) {
            AuthenticatedCorpPoolShell(
                currentUserId = uid,
                currentUserName = user.displayName.orEmpty().ifBlank { user.phoneNumber ?: "GaadiGang Commuter" },
                currentUserEmail = user.email,
                currentUserPhone = user.phoneNumber,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedCorpPoolShell(
    currentUserId: String,
    currentUserName: String,
    currentUserEmail: String?,
    currentUserPhone: String?,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: CorpPoolViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val repository = CorpPoolRepository(app)
                val offlineDao = OfflineSyncDatabase.getInstance(app).offlineSyncDao()
                val connectivity = ConnectivityMonitor(app)
                val notifications = RideNotificationManager(app)
                val locationTracker = LiveLocationTracker(app)
                CorpPoolViewModel(
                    repository = repository,
                    offlineDao = offlineDao,
                    connectivityMonitor = connectivity,
                    notificationManager = notifications,
                    locationTracker = locationTracker,
                    currentUserId = currentUserId,
                    currentUserName = currentUserName,
                    currentUserEmail = currentUserEmail,
                )
            }
        }
    )

    val profileState by viewModel.userProfileState.collectAsStateWithLifecycle()
    val openRidesState by viewModel.openRidesState.collectAsStateWithLifecycle()
    val hostedRidesState by viewModel.hostedRidesState.collectAsStateWithLifecycle()
    val passengerBookingsState by viewModel.passengerBookingsState.collectAsStateWithLifecycle()
    val transactionsState by viewModel.transactionsState.collectAsStateWithLifecycle()
    val notificationsState by viewModel.notificationsState.collectAsStateWithLifecycle()
    val ratingsState by viewModel.ratingsState.collectAsStateWithLifecycle()
    val allUserRides by viewModel.allUserRides.collectAsStateWithLifecycle()
    val activeTrackingRideId by viewModel.activeTrackingRideId.collectAsStateWithLifecycle()
    val activeCheckpoints by viewModel.activeTrackingCheckpoints.collectAsStateWithLifecycle()
    val selectedScope by viewModel.selectedScope.collectAsStateWithLifecycle()
    val selectedCity by viewModel.selectedCity.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val manualOfflineMode by viewModel.manualOfflineMode.collectAsStateWithLifecycle()
    val isSyncing by viewModel.isSyncing.collectAsStateWithLifecycle()
    val pendingSyncActions by viewModel.pendingSyncActions.collectAsStateWithLifecycle()
    val bannerMessage by viewModel.bannerMessage.collectAsStateWithLifecycle()

    val profile = (profileState as? UiState.Success)?.data
    val notifications = (notificationsState as? UiState.Success)?.data.orEmpty()
    val unreadCount = notifications.count { !it.read }
    val offlineQueuedRides = allUserRides.filter { it.pendingSyncLocal }

    var showProfileDialog by remember { mutableStateOf(false) }
    var dismissedOnboardingOnce by remember { mutableStateOf(false) }
    var showPublishSheet by remember { mutableStateOf(false) }
    var showAlertsSheet by remember { mutableStateOf(false) }
    var checkoutRide by remember { mutableStateOf<CarpoolRide?>(null) }
    var ratingTargetBooking by remember { mutableStateOf<RideBooking?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(bannerMessage) {
        val msg = bannerMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearBannerMessage()
    }

    LaunchedEffect(profileState) {
        if (profileState is UiState.Success && profile == null && !dismissedOnboardingOnce) {
            showProfileDialog = true
        }
    }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: CorpDest.DISCOVER.route

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text("GaadiGang", style = MaterialTheme.typography.titleLarge)
                            Text(
                                text = profile?.companyName?.takeIf { it.isNotBlank() } ?: "Corporate Mobility",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                    ),
                    actions = {
                        if (!isOnline || pendingSyncActions.isNotEmpty() || isSyncing) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (!isOnline) MaterialTheme.colorScheme.errorContainer
                                else MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.padding(end = 6.dp),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = if (!isOnline) Icons.Rounded.CloudOff else Icons.Rounded.Sync,
                                        contentDescription = "Connectivity state",
                                        modifier = Modifier.padding(2.dp),
                                    )
                                    Text(
                                        text = when {
                                            isSyncing -> "Syncing"
                                            !isOnline -> "Offline (${pendingSyncActions.size})"
                                            else -> "${pendingSyncActions.size} Queued"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                }
                            }
                        }

                        IconButton(
                            onClick = { showAlertsSheet = true },
                            modifier = Modifier.testTag("alerts_bell_button"),
                        ) {
                            BadgedBox(
                                badge = {
                                    if (unreadCount > 0) {
                                        Badge { Text("$unreadCount") }
                                    }
                                }
                            ) {
                                Icon(Icons.Rounded.Notifications, contentDescription = "Ride alerts")
                            }
                        }
                    },
                )
            },
            floatingActionButton = {
                if (currentRoute == CorpDest.DISCOVER.route) {
                    FloatingActionButton(
                        onClick = { showPublishSheet = true },
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary,
                        modifier = Modifier.testTag("fab_offer_ride"),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Offer a carpool ride")
                    }
                }
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(modifier = Modifier.navigationBarsPadding()) {
                        CorpDest.entries.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(dest.route) {
                                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label,
                                    )
                                },
                                label = { Text(dest.label) },
                                modifier = Modifier.testTag("nav_${dest.route}"),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
                        CorpDest.entries.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(dest.route) {
                                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label,
                                    )
                                },
                                label = { Text(dest.label) },
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    AnimatedVisibility(visible = !isOnline || isSyncing) {
                        Surface(
                            color = if (!isOnline) MaterialTheme.colorScheme.errorContainer
                            else MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = if (isSyncing) "Connectivity restored — syncing ${pendingSyncActions.size} queued trip action(s)…"
                                else "Offline Mode — Trip updates are queued locally and will auto-sync when online.",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (!isOnline) MaterialTheme.colorScheme.onErrorContainer
                                else MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 720.dp),
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = CorpDest.DISCOVER.route,
                        ) {
                            composable(CorpDest.DISCOVER.route) {
                                DiscoverScreen(
                                    currentUserId = currentUserId,
                                    profile = profile,
                                    ridesState = openRidesState,
                                    offlineQueuedRides = offlineQueuedRides,
                                    selectedScope = selectedScope,
                                    selectedCity = selectedCity,
                                    searchQuery = searchQuery,
                                    onScopeSelected = viewModel::setScopeFilter,
                                    onCitySelected = viewModel::setCityFilter,
                                    onSearchQueryChange = viewModel::setSearchQuery,
                                    onOfferRideClick = { showPublishSheet = true },
                                    onBookRideClick = { ride -> checkoutRide = ride },
                                    onTrackRideClick = { ride -> viewModel.openTracking(ride.id) },
                                )
                            }
                            composable(CorpDest.TRIPS.route) {
                                TripsAndTrackScreen(
                                    currentUserId = currentUserId,
                                    hostedRidesState = hostedRidesState,
                                    offlineQueuedRides = offlineQueuedRides,
                                    passengerBookingsState = passengerBookingsState,
                                    onOpenTracking = { rideId -> viewModel.openTracking(rideId) },
                                    onAdvanceTracking = { ride, useGps -> viewModel.advanceRideTracking(ride, useGps) },
                                    onRateDriverClick = { bk -> ratingTargetBooking = bk },
                                )
                            }
                            composable(CorpDest.WALLET.route) {
                                WalletScreen(
                                    profile = profile,
                                    transactionsState = transactionsState,
                                    onTopUp = viewModel::topUpWallet,
                                )
                            }
                            composable(CorpDest.PROFILE.route) {
                                ProfileScreen(
                                    profile = profile,
                                    ratingsState = ratingsState,
                                    isOnline = isOnline,
                                    manualOfflineMode = manualOfflineMode,
                                    isSyncing = isSyncing,
                                    pendingActions = pendingSyncActions,
                                    onToggleManualOffline = viewModel::toggleManualOfflineMode,
                                    onSyncNow = viewModel::syncPendingActions,
                                    onEditProfile = { showProfileDialog = true },
                                    onSignOut = {
                                        signOutUser(credentialManager = credentialManager, scope = scope)
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showProfileDialog) {
        ProfileSetupDialog(
            initialName = currentUserName,
            initialPhone = currentUserPhone.orEmpty(),
            existingProfile = profile,
            onDismiss = {
                dismissedOnboardingOnce = true
                showProfileDialog = false
            },
            onSave = { name, phone, company, role, home, work, city, upi, model, plate ->
                viewModel.saveCorporateProfile(name, phone, company, role, home, work, city, upi, model, plate)
                showProfileDialog = false
            },
        )
    }

    if (showPublishSheet) {
        PublishRideSheet(
            userProfile = profile,
            onDismiss = { showPublishSheet = false },
            onPublish = { rScope, oCity, oHub, dCity, dHub, dep, dist, fare, seats, model, plate, lat, lng ->
                viewModel.publishRide(rScope, oCity, oHub, dCity, dHub, dep, dist, fare, seats, model, plate, lat, lng)
            },
        )
    }

    checkoutRide?.let { ride ->
        PaymentCheckoutSheet(
            ride = ride,
            walletBalanceInr = profile?.walletBalanceInr ?: 1500L,
            onDismiss = { checkoutRide = null },
            onConfirmBooking = { method -> viewModel.bookRideSeat(ride, method) },
        )
    }

    ratingTargetBooking?.let { booking ->
        SafetyRatingDialog(
            booking = booking,
            onDismiss = { ratingTargetBooking = null },
            onSubmit = { score, safety, punctuality, tags, comment ->
                viewModel.submitSafetyRating(booking, score, safety, punctuality, tags, comment)
            },
        )
    }

    if (showAlertsSheet) {
        AlertsSheet(
            notifications = notifications,
            onMarkRead = viewModel::markNotificationRead,
            onDismiss = { showAlertsSheet = false },
        )
    }

    val trackedRide = activeTrackingRideId?.let { id -> allUserRides.firstOrNull { it.id == id } }
    if (trackedRide != null) {
        LiveTrackingSheet(
            ride = trackedRide,
            isHost = trackedRide.driverId == currentUserId,
            checkpoints = activeCheckpoints,
            onDismiss = { viewModel.closeTracking() },
            onAdvanceTracking = { useGps -> viewModel.advanceRideTracking(trackedRide, useGps) },
        )
    }
}
