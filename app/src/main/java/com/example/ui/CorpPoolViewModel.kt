package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.CarpoolRide
import com.example.data.model.CorporateRole
import com.example.data.model.PanIndiaCorridors
import com.example.data.model.PaymentMethod
import com.example.data.model.RideBooking
import com.example.data.model.RideCheckpoint
import com.example.data.model.RideNotification
import com.example.data.model.RideScope
import com.example.data.model.RideStatus
import com.example.data.model.SafetyRating
import com.example.data.model.TransactionType
import com.example.data.model.UserProfile
import com.example.data.model.WalletTransaction
import com.example.data.offline.OfflineActionTypes
import com.example.data.offline.OfflineSyncDao
import com.example.data.offline.PendingSyncAction
import com.example.data.repository.CorpPoolRepository
import com.example.platform.ConnectivityMonitor
import com.example.platform.LiveLocationTracker
import com.example.platform.RideNotificationManager
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

class CorpPoolViewModel(
    private val repository: CorpPoolRepository,
    private val offlineDao: OfflineSyncDao,
    private val connectivityMonitor: ConnectivityMonitor,
    private val notificationManager: RideNotificationManager,
    private val locationTracker: LiveLocationTracker,
    val currentUserId: String,
    val currentUserName: String,
    val currentUserEmail: String?,
) : ViewModel() {

    private val _selectedScope = MutableStateFlow<RideScope?>(null)
    val selectedScope: StateFlow<RideScope?> = _selectedScope.asStateFlow()

    private val _selectedCity = MutableStateFlow("All India")
    val selectedCity: StateFlow<String> = _selectedCity.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _bannerMessage = MutableStateFlow<String?>(null)
    val bannerMessage: StateFlow<String?> = _bannerMessage.asStateFlow()

    private val _activeTrackingRideId = MutableStateFlow<String?>(null)
    val activeTrackingRideId: StateFlow<String?> = _activeTrackingRideId.asStateFlow()

    val isOnline: StateFlow<Boolean> = connectivityMonitor.isEffectivelyOnline
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), connectivityMonitor.isOnlineNow())

    val manualOfflineMode: StateFlow<Boolean> = connectivityMonitor.manualOfflineMode

    val pendingSyncActions: StateFlow<List<PendingSyncAction>> =
        offlineDao.observePendingActions(currentUserId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private fun <T> Flow<T>.asUiState(label: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Error observing $label", root)
                emit(UiState.Error(root.localizedMessage ?: "Failed to load $label"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val userProfileState: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId).asUiState("profile")

    val openRidesState: StateFlow<UiState<List<CarpoolRide>>> =
        repository.observeOpenRides(currentUserId).asUiState("open rides")

    val hostedRidesState: StateFlow<UiState<List<CarpoolRide>>> =
        repository.observeHostedRides(currentUserId).asUiState("hosted rides")

    val joinedRidesState: StateFlow<UiState<List<CarpoolRide>>> =
        repository.observeJoinedRides(currentUserId).asUiState("joined rides")

    val passengerBookingsState: StateFlow<UiState<List<RideBooking>>> =
        repository.observeBookingsAsPassenger(currentUserId).asUiState("passenger bookings")

    val driverBookingsState: StateFlow<UiState<List<RideBooking>>> =
        repository.observeBookingsAsDriver(currentUserId).asUiState("driver bookings")

    val transactionsState: StateFlow<UiState<List<WalletTransaction>>> =
        repository.observeTransactions(currentUserId).asUiState("transactions")

    val notificationsState: StateFlow<UiState<List<RideNotification>>> =
        repository.observeNotifications(currentUserId).asUiState("notifications")

    val ratingsState: StateFlow<UiState<List<SafetyRating>>> =
        repository.observeRatingsReceived(currentUserId).asUiState("safety ratings")

    val allUserRides: StateFlow<List<CarpoolRide>> = combine(
        hostedRidesState,
        joinedRidesState,
        openRidesState,
        pendingSyncActions,
    ) { hosted, joined, open, pending ->
        val cloudRides = buildList {
            (hosted as? UiState.Success)?.data?.let(::addAll)
            (joined as? UiState.Success)?.data?.let(::addAll)
            (open as? UiState.Success)?.data?.let(::addAll)
        }.associateBy { it.id }

        val offlineQueuedRides = pending
            .filter { it.actionType == OfflineActionTypes.CREATE_RIDE }
            .mapNotNull { parseOfflineRide(it) }

        (offlineQueuedRides + cloudRides.values).distinctBy { it.id }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val activeTrackingCheckpoints: StateFlow<List<RideCheckpoint>> = combine(
        _activeTrackingRideId,
        allUserRides,
    ) { rideId, rides ->
        rideId to rides.firstOrNull { it.id == rideId }
    }.flatMapLatest { (rideId, ride) ->
        if (rideId.isNullOrBlank() || ride == null || ride.pendingSyncLocal) {
            flowOf(emptyList())
        } else {
            val isDriver = ride.driverId == currentUserId
            repository.observeCheckpoints(rideId, currentUserId, isDriver)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    emit(emptyList())
                }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val deliveredNotificationIds = mutableSetOf<String>()
    private var initialNotifSnapshotSeen = false

    init {
        viewModelScope.launch {
            isOnline.collect { online ->
                if (online) {
                    syncPendingActions()
                }
            }
        }

        // Dispatch local Android push notifications for new unread ride updates
        viewModelScope.launch {
            notificationsState.collect { state ->
                val list = (state as? UiState.Success)?.data ?: return@collect
                if (!initialNotifSnapshotSeen) {
                    initialNotifSnapshotSeen = true
                    list.forEach { deliveredNotificationIds.add(it.id) }
                    return@collect
                }
                list.filter { !it.read && deliveredNotificationIds.add(it.id) }.forEach { notif ->
                    notificationManager.showRideNotification(
                        id = notif.id.hashCode(),
                        title = notif.title,
                        message = notif.body,
                    )
                }
            }
        }
    }

    fun setScopeFilter(scope: RideScope?) {
        _selectedScope.value = scope
    }

    fun setCityFilter(city: String) {
        _selectedCity.value = city
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun clearBannerMessage() {
        _bannerMessage.value = null
    }

    fun openTracking(rideId: String) {
        _activeTrackingRideId.value = rideId
    }

    fun closeTracking() {
        _activeTrackingRideId.value = null
    }

    fun toggleManualOfflineMode(enabled: Boolean) {
        connectivityMonitor.setManualOfflineMode(enabled)
        _bannerMessage.value = if (enabled) {
            "Offline Field Mode enabled — trip actions will queue locally."
        } else {
            "Connectivity restored — checking offline queue…"
        }
    }

    fun saveCorporateProfile(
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
    ) {
        viewModelScope.launch {
            val existing = (userProfileState.value as? UiState.Success)?.data
            val res = repository.ensureOrUpdateProfile(
                displayName = displayName.ifBlank { currentUserName },
                email = currentUserEmail,
                phone = phone,
                companyName = companyName,
                role = role,
                homeHub = homeHub,
                workHub = workHub,
                city = city,
                upiId = upiId,
                vehicleModel = vehicleModel,
                vehiclePlate = vehiclePlate,
                existingProfile = existing,
            )
            _bannerMessage.value = res.fold(
                onSuccess = { "Corporate commuter profile saved." },
                onFailure = { it.localizedMessage ?: "Failed to save profile" },
            )
        }
    }

    fun publishRide(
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
    ) {
        viewModelScope.launch {
            val profile = currentProfileOrFallback()
            val rideId = "ride_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val departureEpochMs = System.currentTimeMillis() + 30 * 60 * 1000L

            if (!connectivityMonitor.isOnlineNow()) {
                val json = JSONObject().apply {
                    put("rideId", rideId)
                    put("scope", scope.name)
                    put("originCity", originCity)
                    put("originHub", originHub)
                    put("destinationCity", destinationCity)
                    put("destinationHub", destinationHub)
                    put("departureLabel", departureLabel)
                    put("departureEpochMs", departureEpochMs)
                    put("distanceKm", distanceKm)
                    put("fareInr", fareInr)
                    put("totalSeats", totalSeats)
                    put("vehicleModel", vehicleModel)
                    put("vehiclePlate", vehiclePlate)
                    put("startLat", startLat)
                    put("startLng", startLng)
                }
                offlineDao.enqueue(
                    PendingSyncAction(
                        actionId = "act_${UUID.randomUUID().toString().take(12)}",
                        userId = currentUserId,
                        actionType = OfflineActionTypes.CREATE_RIDE,
                        summary = "Publish $originCity -> $destinationCity ($departureLabel)",
                        payloadJson = json.toString(),
                        createdAtMillis = System.currentTimeMillis(),
                    )
                )
                _bannerMessage.value = "Offline: Ride saved to sync queue."
                return@launch
            }

            val res = repository.createRide(
                rideId = rideId,
                driverProfile = profile,
                scope = scope,
                originCity = originCity,
                originHub = originHub,
                destinationCity = destinationCity,
                destinationHub = destinationHub,
                departureLabel = departureLabel,
                departureEpochMs = departureEpochMs,
                distanceKm = distanceKm,
                fareInr = fareInr,
                totalSeats = totalSeats,
                vehicleModel = vehicleModel,
                vehiclePlate = vehiclePlate,
                startLat = startLat,
                startLng = startLng,
            )
            _bannerMessage.value = res.fold(
                onSuccess = { "Ride published! Commuters can now book seats." },
                onFailure = { it.localizedMessage ?: "Failed to publish ride" },
            )
        }
    }

    fun bookRideSeat(
        ride: CarpoolRide,
        paymentMethod: PaymentMethod,
    ) {
        viewModelScope.launch {
            val profile = currentProfileOrFallback()
            if (!connectivityMonitor.isOnlineNow()) {
                val json = JSONObject().apply {
                    put("rideId", ride.id)
                    put("paymentMethod", paymentMethod.name)
                }
                offlineDao.enqueue(
                    PendingSyncAction(
                        actionId = "act_${UUID.randomUUID().toString().take(12)}",
                        userId = currentUserId,
                        actionType = OfflineActionTypes.BOOK_SEAT,
                        summary = "Book ${ride.corridorLabel} (${paymentMethod.label})",
                        payloadJson = json.toString(),
                        createdAtMillis = System.currentTimeMillis(),
                    )
                )
                _bannerMessage.value = "Offline: Booking queued and will settle when online."
                return@launch
            }

            val res = repository.bookRideSeat(ride, profile, paymentMethod)
            _bannerMessage.value = res.fold(
                onSuccess = { bk ->
                    notificationManager.showRideNotification(
                        id = bk.id.hashCode(),
                        title = "Seat Confirmed • OTP ${bk.boardingOtp}",
                        message = "${bk.corridorLabel} • Paid ₹${bk.totalFareInr} via ${paymentMethod.label}.",
                    )
                    "Seat booked! Boarding OTP: ${bk.boardingOtp}"
                },
                onFailure = { it.localizedMessage ?: "Booking failed" },
            )
        }
    }

    fun advanceRideTracking(
        ride: CarpoolRide,
        useDeviceGps: Boolean,
    ) {
        viewModelScope.launch {
            val waypoints = PanIndiaCorridors.findWaypointsForRide(ride)
            val nextStatus: RideStatus
            val nextProgress: Double
            val nextWaypoint: String
            var nextLat = ride.liveLat
            var nextLng = ride.liveLng

            when (ride.statusEnum) {
                RideStatus.OPEN -> {
                    nextStatus = RideStatus.IN_PROGRESS
                    nextProgress = 0.25
                    val wp = waypoints.getOrElse(1) { waypoints.first() }
                    nextWaypoint = wp.name
                    nextLat = wp.lat
                    nextLng = wp.lng
                }
                RideStatus.IN_PROGRESS -> {
                    val candidateProgress = (ride.liveProgress + 0.30).coerceAtMost(1.0)
                    if (candidateProgress >= 0.95) {
                        nextStatus = RideStatus.COMPLETED
                        nextProgress = 1.0
                        val wp = waypoints.last()
                        nextWaypoint = wp.name
                        nextLat = wp.lat
                        nextLng = wp.lng
                    } else {
                        nextStatus = RideStatus.IN_PROGRESS
                        nextProgress = candidateProgress
                        val wp = waypoints.minByOrNull { kotlin.math.abs(it.progress - candidateProgress) }
                            ?: waypoints.last()
                        nextWaypoint = wp.name
                        nextLat = wp.lat
                        nextLng = wp.lng
                    }
                }
                else -> return@launch
            }

            if (useDeviceGps) {
                locationTracker.fetchCurrentLocation()?.let { sample ->
                    nextLat = sample.lat
                    nextLng = sample.lng
                }
            }

            val nextEta = ((1.0 - nextProgress) * (ride.distanceKm * 1.5)).toLong().coerceAtLeast(0L)

            if (!connectivityMonitor.isOnlineNow()) {
                val json = JSONObject().apply {
                    put("rideId", ride.id)
                    put("status", nextStatus.name)
                    put("progress", nextProgress)
                    put("lat", nextLat)
                    put("lng", nextLng)
                    put("waypoint", nextWaypoint)
                    put("etaMinutes", nextEta)
                }
                offlineDao.enqueue(
                    PendingSyncAction(
                        actionId = "act_${UUID.randomUUID().toString().take(12)}",
                        userId = currentUserId,
                        actionType = OfflineActionTypes.UPDATE_TRACKING,
                        summary = "Checkpoint: $nextWaypoint (${(nextProgress * 100).toInt()}%)",
                        payloadJson = json.toString(),
                        createdAtMillis = System.currentTimeMillis(),
                    )
                )
                _bannerMessage.value = "Offline: Telemetry checkpoint queued locally."
                return@launch
            }

            val driverBookings = (driverBookingsState.value as? UiState.Success)?.data.orEmpty()
            val res = repository.updateRideTracking(
                ride = ride,
                newStatus = nextStatus,
                progress = nextProgress,
                lat = nextLat,
                lng = nextLng,
                waypointLabel = nextWaypoint,
                etaMinutes = nextEta,
                relatedBookings = driverBookings,
            )
            _bannerMessage.value = res.fold(
                onSuccess = {
                    if (nextStatus == RideStatus.COMPLETED) {
                        notificationManager.showRideNotification(
                            id = ride.id.hashCode(),
                            title = "Trip Completed",
                            message = "${ride.corridorLabel} arrived safely at $nextWaypoint.",
                        )
                        "Trip marked completed!"
                    } else {
                        "Live checkpoint updated: $nextWaypoint"
                    }
                },
                onFailure = { it.localizedMessage ?: "Failed to update live tracking" },
            )
        }
    }

    fun topUpWallet(amountInr: Long, method: PaymentMethod) {
        viewModelScope.launch {
            if (!connectivityMonitor.isOnlineNow()) {
                val json = JSONObject().apply {
                    put("amountInr", amountInr)
                    put("method", method.name)
                }
                offlineDao.enqueue(
                    PendingSyncAction(
                        actionId = "act_${UUID.randomUUID().toString().take(12)}",
                        userId = currentUserId,
                        actionType = OfflineActionTypes.TOPUP_WALLET,
                        summary = "Top-Up ₹$amountInr via ${method.label}",
                        payloadJson = json.toString(),
                        createdAtMillis = System.currentTimeMillis(),
                    )
                )
                _bannerMessage.value = "Offline: Wallet top-up queued for sync."
                return@launch
            }

            val res = repository.topUpWallet(amountInr, method)
            _bannerMessage.value = res.fold(
                onSuccess = {
                    notificationManager.showRideNotification(
                        id = amountInr.toInt(),
                        title = "Wallet Credited • ₹$amountInr",
                        message = "Corporate Wallet topped up via ${method.label}.",
                    )
                    "₹$amountInr added to your Corporate Wallet."
                },
                onFailure = { it.localizedMessage ?: "Top-up failed" },
            )
        }
    }

    fun submitSafetyRating(
        booking: RideBooking,
        score: Long,
        safetyScore: Long,
        punctualityScore: Long,
        tags: List<String>,
        comment: String,
    ) {
        viewModelScope.launch {
            val profile = currentProfileOrFallback()
            if (!connectivityMonitor.isOnlineNow()) {
                val json = JSONObject().apply {
                    put("bookingId", booking.id)
                    put("score", score)
                    put("safetyScore", safetyScore)
                    put("punctualityScore", punctualityScore)
                    put("tags", JSONArray(tags))
                    put("comment", comment)
                }
                offlineDao.enqueue(
                    PendingSyncAction(
                        actionId = "act_${UUID.randomUUID().toString().take(12)}",
                        userId = currentUserId,
                        actionType = OfflineActionTypes.SUBMIT_RATING,
                        summary = "Safety Rating ${score}/5 for ${booking.driverName}",
                        payloadJson = json.toString(),
                        createdAtMillis = System.currentTimeMillis(),
                    )
                )
                _bannerMessage.value = "Offline: Safety rating queued for sync."
                return@launch
            }

            val res = repository.submitSafetyRating(
                booking = booking,
                raterName = profile.displayName,
                score = score,
                safetyScore = safetyScore,
                punctualityScore = punctualityScore,
                tags = tags,
                comment = comment,
            )
            _bannerMessage.value = res.fold(
                onSuccess = { "Safety rating submitted. Thank you for keeping GaadiGang safe!" },
                onFailure = { it.localizedMessage ?: "Failed to submit rating" },
            )
        }
    }

    fun markNotificationRead(id: String) {
        viewModelScope.launch {
            repository.markNotificationRead(id)
        }
    }

    fun syncPendingActions() {
        if (!connectivityMonitor.isOnlineNow() || _isSyncing.value) return
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val actions = offlineDao.getPendingActionsOnce(currentUserId)
            if (actions.isEmpty()) return@launch
            _isSyncing.value = true
            var syncedCount = 0
            val profile = currentProfileOrFallback()

            for (action in actions) {
                val success = executeQueuedAction(action, profile)
                if (success) {
                    offlineDao.remove(action.actionId)
                    syncedCount++
                }
            }
            _isSyncing.value = false
            if (syncedCount > 0) {
                val msg = "Synced $syncedCount offline trip update(s) to cloud."
                _bannerMessage.value = msg
                notificationManager.showRideNotification(
                    id = 9001,
                    title = "Offline Data Synced",
                    message = msg,
                )
            }
        }
    }

    private suspend fun executeQueuedAction(
        action: PendingSyncAction,
        profile: UserProfile,
    ): Boolean {
        return try {
            val json = JSONObject(action.payloadJson)
            val result: Result<Any> = when (action.actionType) {
                OfflineActionTypes.CREATE_RIDE -> repository.createRide(
                    rideId = json.getString("rideId"),
                    driverProfile = profile,
                    scope = RideScope.fromRaw(json.getString("scope")),
                    originCity = json.getString("originCity"),
                    originHub = json.getString("originHub"),
                    destinationCity = json.getString("destinationCity"),
                    destinationHub = json.getString("destinationHub"),
                    departureLabel = json.getString("departureLabel"),
                    departureEpochMs = json.getLong("departureEpochMs"),
                    distanceKm = json.getLong("distanceKm"),
                    fareInr = json.getLong("fareInr"),
                    totalSeats = json.getLong("totalSeats"),
                    vehicleModel = json.getString("vehicleModel"),
                    vehiclePlate = json.getString("vehiclePlate"),
                    startLat = json.getDouble("startLat"),
                    startLng = json.getDouble("startLng"),
                )
                OfflineActionTypes.TOPUP_WALLET -> repository.topUpWallet(
                    amountInr = json.getLong("amountInr"),
                    method = PaymentMethod.fromRaw(json.getString("method")),
                )
                OfflineActionTypes.UPDATE_TRACKING -> {
                    val rideId = json.getString("rideId")
                    val ride = allUserRides.value.firstOrNull { it.id == rideId }
                    if (ride == null) Result.failure(IllegalStateException("Ride unavailable"))
                    else repository.updateRideTracking(
                        ride = ride,
                        newStatus = RideStatus.fromRaw(json.getString("status")),
                        progress = json.getDouble("progress"),
                        lat = json.getDouble("lat"),
                        lng = json.getDouble("lng"),
                        waypointLabel = json.getString("waypoint"),
                        etaMinutes = json.getLong("etaMinutes"),
                        relatedBookings = (driverBookingsState.value as? UiState.Success)?.data.orEmpty(),
                    )
                }
                OfflineActionTypes.BOOK_SEAT -> {
                    val rideId = json.getString("rideId")
                    val ride = allUserRides.value.firstOrNull { it.id == rideId }
                    if (ride == null) Result.failure(IllegalStateException("Ride unavailable"))
                    else repository.bookRideSeat(
                        ride = ride,
                        passengerProfile = profile,
                        paymentMethod = PaymentMethod.fromRaw(json.getString("paymentMethod")),
                    )
                }
                OfflineActionTypes.SUBMIT_RATING -> {
                    val bookingId = json.getString("bookingId")
                    val booking = (passengerBookingsState.value as? UiState.Success)?.data
                        ?.firstOrNull { it.id == bookingId }
                    if (booking == null) Result.failure(IllegalStateException("Booking unavailable"))
                    else {
                        val tagsArr = json.optJSONArray("tags") ?: JSONArray()
                        val tags = (0 until tagsArr.length()).map { tagsArr.getString(it) }
                        repository.submitSafetyRating(
                            booking = booking,
                            raterName = profile.displayName,
                            score = json.getLong("score"),
                            safetyScore = json.getLong("safetyScore"),
                            punctualityScore = json.getLong("punctualityScore"),
                            tags = tags,
                            comment = json.optString("comment"),
                        )
                    }
                }
                else -> Result.success(Unit)
            }
            if (result.isFailure) {
                offlineDao.recordFailure(
                    action.actionId,
                    result.exceptionOrNull()?.localizedMessage ?: "Sync error"
                )
                false
            } else {
                true
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            offlineDao.recordFailure(action.actionId, e.localizedMessage ?: "Malformed queued action")
            false
        }
    }

    private fun currentProfileOrFallback(): UserProfile {
        val loaded = (userProfileState.value as? UiState.Success)?.data
        return loaded ?: UserProfile(
            userId = currentUserId,
            displayName = currentUserName.ifBlank { "Corporate Commuter" },
            email = currentUserEmail,
            companyName = "GaadiGang Partner",
            roleType = CorporateRole.EMPLOYEE.name,
            homeHub = "City Center",
            workHub = "Tech Park",
            city = "Bengaluru",
            walletBalanceInr = 1500L,
        )
    }

    private fun parseOfflineRide(action: PendingSyncAction): CarpoolRide? {
        return try {
            val json = JSONObject(action.payloadJson)
            val originCity = json.getString("originCity")
            val originHub = json.getString("originHub")
            val destinationCity = json.getString("destinationCity")
            val destinationHub = json.getString("destinationHub")
            val scope = RideScope.fromRaw(json.getString("scope"))
            val profile = currentProfileOrFallback()
            CarpoolRide(
                id = json.getString("rideId"),
                driverId = currentUserId,
                driverName = profile.displayName,
                driverCompany = profile.companyName,
                driverRole = profile.roleType,
                driverRating = profile.ratingAvg,
                rideScope = scope.name,
                originCity = originCity,
                originHub = originHub,
                destinationCity = destinationCity,
                destinationHub = destinationHub,
                corridorLabel = if (scope == RideScope.LOCAL) "$originCity • $originHub -> $destinationHub"
                else "$originCity -> $destinationCity ($originHub)",
                departureLabel = json.getString("departureLabel"),
                departureEpochMs = json.getLong("departureEpochMs"),
                distanceKm = json.getLong("distanceKm"),
                fareInr = json.getLong("fareInr"),
                totalSeats = json.getLong("totalSeats"),
                availableSeats = json.getLong("totalSeats"),
                vehicleModel = json.getString("vehicleModel"),
                vehiclePlate = json.getString("vehiclePlate"),
                status = RideStatus.OPEN.name,
                liveLat = json.getDouble("startLat"),
                liveLng = json.getDouble("startLng"),
                currentWaypoint = originHub,
                etaMinutes = json.getLong("distanceKm") * 2L,
                pendingSyncLocal = true,
            )
        } catch (_: Exception) {
            null
        }
    }

    companion object {
        private const val TAG = "CorpPoolVM"
    }
}
