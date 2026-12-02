package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.BookingStatus
import com.example.data.model.CarpoolRide
import com.example.data.model.CorporateRole
import com.example.data.model.NotificationCategory
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentStatus
import com.example.data.model.RideBooking
import com.example.data.model.RideCheckpoint
import com.example.data.model.RideNotification
import com.example.data.model.RideScope
import com.example.data.model.RideStatus
import com.example.data.model.SafetyRating
import com.example.data.model.TransactionType
import com.example.data.model.UserProfile
import com.example.data.model.WalletTransaction
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.PersistentCacheSettings
import com.google.firebase.firestore.firestoreSettings
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID
import kotlin.random.Random

class CorpPoolRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        provideFirestore(context.applicationContext)
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in before accessing Firestore.")
    }

    private fun <T> Flow<T>.logAndRethrow(op: OperationType, path: String, expectedUid: String): Flow<T> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val exceptionToLog = firestoreError ?: (error as? Exception)
            if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
                handleFirestoreError(exceptionToLog, op, path)
            }
            throw error
        }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Refusing cross-user profile observation" }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logAndRethrow(OperationType.GET, path, uid)
        )
    }

    fun observeOpenRides(userId: String): Flow<List<CarpoolRide>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "rides"
        emitAll(
            db.collection(path)
                .whereEqualTo("status", RideStatus.OPEN.name)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(CarpoolRide::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.departureEpochMs }
                }
                .logAndRethrow(OperationType.LIST, path, uid)
        )
    }

    fun observeHostedRides(userId: String): Flow<List<CarpoolRide>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "rides"
        emitAll(
            db.collection(path)
                .whereEqualTo("driverId", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(CarpoolRide::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.departureEpochMs }
                }
                .logAndRethrow(OperationType.LIST, path, uid)
        )
    }

    fun observeJoinedRides(userId: String): Flow<List<CarpoolRide>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "rides"
        emitAll(
            db.collection(path)
                .whereArrayContains("passengerIds", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(CarpoolRide::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.departureEpochMs }
                }
                .logAndRethrow(OperationType.LIST, path, uid)
        )
    }

    fun observeBookingsAsPassenger(userId: String): Flow<List<RideBooking>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "bookings"
        emitAll(
            db.collection(path)
                .whereEqualTo("passengerId", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(RideBooking::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logAndRethrow(OperationType.LIST, path, uid)
        )
    }

    fun observeBookingsAsDriver(userId: String): Flow<List<RideBooking>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "bookings"
        emitAll(
            db.collection(path)
                .whereEqualTo("driverId", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(RideBooking::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logAndRethrow(OperationType.LIST, path, uid)
        )
    }

    fun observeTransactions(userId: String): Flow<List<WalletTransaction>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "users/$uid/transactions"
        emitAll(
            db.collection("users").document(uid).collection("transactions")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(WalletTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(OperationType.LIST, path, uid)
        )
    }

    fun observeNotifications(userId: String): Flow<List<RideNotification>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "users/$uid/notifications"
        emitAll(
            db.collection("users").document(uid).collection("notifications")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(RideNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(OperationType.LIST, path, uid)
        )
    }

    fun observeRatingsReceived(userId: String): Flow<List<SafetyRating>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "ratings"
        emitAll(
            db.collection(path)
                .whereEqualTo("rateeId", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(SafetyRating::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(OperationType.LIST, path, uid)
        )
    }

    fun observeCheckpoints(rideId: String, userId: String, isDriver: Boolean): Flow<List<RideCheckpoint>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "rides/$rideId/checkpoints"
        val query = if (isDriver) {
            db.collection("rides").document(rideId).collection("checkpoints")
                .whereEqualTo("driverId", uid)
        } else {
            db.collection("rides").document(rideId).collection("checkpoints")
                .whereArrayContains("passengerIds", uid)
        }
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(RideCheckpoint::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.progress }
                }
                .logAndRethrow(OperationType.LIST, path, uid)
        )
    }

    suspend fun ensureOrUpdateProfile(
        displayName: String,
        email: String?,
        phone: String?,
        companyName: String,
        role: CorporateRole,
        homeHub: String,
        workHub: String,
        city: String,
        upiId: String?,
        vehicleModel: String?,
        vehiclePlate: String?,
        existingProfile: UserProfile?,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}"
        return try {
            val uid = requireUserId()
            require(displayName.isNotBlank()) { "Display name required" }
            require(companyName.isNotBlank()) { "Company name required" }
            require(homeHub.isNotBlank() && workHub.isNotBlank()) { "Home & work hubs required" }
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path

            if (existingProfile == null) {
                val profile = UserProfile(
                    userId = uid,
                    displayName = displayName.trim(),
                    email = email?.trim()?.takeIf { it.isNotBlank() },
                    phone = phone?.trim()?.takeIf { it.isNotBlank() },
                    companyName = companyName.trim(),
                    roleType = role.name,
                    homeHub = homeHub.trim(),
                    workHub = workHub.trim(),
                    city = city.trim().ifBlank { "Bengaluru" },
                    upiId = upiId?.trim()?.takeIf { it.isNotBlank() },
                    walletBalanceInr = 1500L,
                    vehicleModel = vehicleModel?.trim()?.takeIf { it.isNotBlank() },
                    vehiclePlate = vehiclePlate?.trim()?.takeIf { it.isNotBlank() },
                    ratingAvg = 5.0,
                    ratingCount = 0L,
                    tripsCompleted = 0L,
                    co2SavedKg = 0.0,
                )
                docRef.set(profile.toCreateMap()).await()
            } else {
                val updates = buildMap<String, Any> {
                    put("displayName", displayName.trim().take(80))
                    if (!email.isNullOrBlank()) put("email", email.trim().take(120))
                    if (!phone.isNullOrBlank()) put("phone", phone.trim().take(20))
                    put("companyName", companyName.trim().take(80))
                    put("roleType", role.name)
                    put("homeHub", homeHub.trim().take(80))
                    put("workHub", workHub.trim().take(80))
                    put("city", city.trim().ifBlank { "Bengaluru" }.take(50))
                    if (!upiId.isNullOrBlank()) put("upiId", upiId.trim().take(80))
                    if (!vehicleModel.isNullOrBlank()) put("vehicleModel", vehicleModel.trim().take(60))
                    if (!vehiclePlate.isNullOrBlank()) put("vehiclePlate", vehiclePlate.trim().take(20))
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createRide(
        rideId: String = "ride_${UUID.randomUUID().toString().replace("-", "").take(16)}",
        driverProfile: UserProfile,
        scope: RideScope,
        originCity: String,
        originHub: String,
        destinationCity: String,
        destinationHub: String,
        departureLabel: String,
        departureEpochMs: Long,
        distanceKm: Long,
        fareInr: Long,
        totalSeats: Long,
        vehicleModel: String,
        vehiclePlate: String,
        startLat: Double,
        startLng: Double,
    ): Result<String> {
        var docPath = "rides/$rideId"
        return try {
            val uid = requireUserId()
            require(originCity.isNotBlank() && originHub.isNotBlank()) { "Origin required" }
            require(destinationCity.isNotBlank() && destinationHub.isNotBlank()) { "Destination required" }
            require(distanceKm in 1L..3000L) { "Distance must be between 1 and 3000 km" }
            require(fareInr in 10L..25000L) { "Fare must be between ₹10 and ₹25,000" }
            require(totalSeats in 1L..6L) { "Seats must be between 1 and 6" }

            val corridorLabel = if (scope == RideScope.LOCAL) {
                "$originCity • $originHub -> $destinationHub"
            } else {
                "$originCity -> $destinationCity ($originHub)"
            }

            val ride = CarpoolRide(
                driverId = uid,
                driverName = driverProfile.displayName.ifBlank { "Corporate Host" },
                driverCompany = driverProfile.companyName.ifBlank { "GaadiGang Partner" },
                driverRole = driverProfile.roleType,
                driverRating = driverProfile.ratingAvg,
                rideScope = scope.name,
                originCity = originCity.trim(),
                originHub = originHub.trim(),
                destinationCity = destinationCity.trim(),
                destinationHub = destinationHub.trim(),
                corridorLabel = corridorLabel.take(120),
                departureLabel = departureLabel.trim().ifBlank { "08:30 AM" },
                departureEpochMs = departureEpochMs.coerceAtLeast(System.currentTimeMillis()),
                distanceKm = distanceKm,
                fareInr = fareInr,
                totalSeats = totalSeats,
                availableSeats = totalSeats,
                vehicleModel = vehicleModel.trim().ifBlank { "Corporate Sedan" },
                vehiclePlate = vehiclePlate.trim().ifBlank { "KA01CP1024" },
                status = RideStatus.OPEN.name,
                passengerIds = emptyList(),
                liveProgress = 0.0,
                liveLat = startLat.coerceIn(-90.0, 90.0),
                liveLng = startLng.coerceIn(-180.0, 180.0),
                currentWaypoint = originHub.trim(),
                etaMinutes = (distanceKm * 2L).coerceIn(10L, 1200L),
            )

            val rideRef = db.collection("rides").document(rideId)
            docPath = rideRef.path
            val notifRef = db.collection("users").document(uid).collection("notifications").document()
            val notif = RideNotification(
                userId = uid,
                rideId = rideId,
                title = "Ride Published • ${scope.label}",
                body = "$corridorLabel at ${ride.departureLabel} for ₹$fareInr/seat.",
                category = NotificationCategory.RIDE_UPDATE.name,
                read = false,
            )

            val batch = db.batch()
            batch.set(rideRef, ride.toCreateMap())
            batch.set(notifRef, notif.toCreateMap())
            batch.commit().await()
            Result.success(rideId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun bookRideSeat(
        ride: CarpoolRide,
        passengerProfile: UserProfile,
        paymentMethod: PaymentMethod,
    ): Result<RideBooking> {
        val bookingId = "bk_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val docPath = "bookings/$bookingId"
        return try {
            val uid = requireUserId()
            check(ride.driverId != uid) { "You cannot book a seat on your own hosted ride." }
            check(ride.statusEnum == RideStatus.OPEN && ride.availableSeats >= 1L) {
                "No seats available on this ride."
            }
            check(!ride.passengerIds.contains(uid)) {
                "You already hold a confirmed seat on this ride."
            }
            if (paymentMethod == PaymentMethod.CORPORATE_WALLET) {
                check(passengerProfile.walletBalanceInr >= ride.fareInr) {
                    "Insufficient Corporate Wallet balance. Please top up or select UPI."
                }
            }

            val otp = Random.nextInt(1000, 9999).toString()
            val txRef = "${paymentMethod.name.take(3)}${Random.nextInt(100000, 999999)}"
            val booking = RideBooking(
                id = bookingId,
                rideId = ride.id,
                driverId = ride.driverId,
                driverName = ride.driverName,
                passengerId = uid,
                passengerName = passengerProfile.displayName.ifBlank { "Commuter" },
                passengerCompany = passengerProfile.companyName.ifBlank { "Corp Member" },
                corridorLabel = ride.corridorLabel,
                rideScope = ride.rideScope,
                departureLabel = ride.departureLabel,
                seatsBooked = 1L,
                totalFareInr = ride.fareInr,
                paymentMethod = paymentMethod.name,
                paymentStatus = PaymentStatus.SETTLED.name,
                transactionRef = txRef,
                boardingOtp = otp,
                status = BookingStatus.CONFIRMED.name,
                driverRated = false,
            )

            val rideRef = db.collection("rides").document(ride.id)
            val bookingRef = db.collection("bookings").document(bookingId)
            val txDocRef = db.collection("users").document(uid).collection("transactions").document()
            val notifRef = db.collection("users").document(uid).collection("notifications").document()

            val tx = WalletTransaction(
                userId = uid,
                bookingId = bookingId,
                title = "Carpool: ${ride.corridorLabel}",
                amountInr = ride.fareInr,
                txType = TransactionType.DEBIT.name,
                method = paymentMethod.name,
                status = PaymentStatus.SETTLED.name,
                referenceCode = txRef,
            )
            val notif = RideNotification(
                userId = uid,
                rideId = ride.id,
                title = "Seat Confirmed • OTP $otp",
                body = "${ride.corridorLabel} with ${ride.driverName} (${ride.vehiclePlate}).",
                category = NotificationCategory.BOOKING.name,
                read = false,
            )

            val batch = db.batch()
            batch.set(bookingRef, booking.toCreateMap())
            batch.update(
                rideRef,
                mapOf(
                    "availableSeats" to FieldValue.increment(-1L),
                    "passengerIds" to FieldValue.arrayUnion(uid),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.set(txDocRef, tx.toCreateMap())
            batch.set(notifRef, notif.toCreateMap())
            if (paymentMethod == PaymentMethod.CORPORATE_WALLET) {
                batch.update(
                    db.collection("users").document(uid),
                    mapOf(
                        "walletBalanceInr" to FieldValue.increment(-ride.fareInr),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
            batch.commit().await()
            Result.success(booking)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateRideTracking(
        ride: CarpoolRide,
        newStatus: RideStatus,
        progress: Double,
        lat: Double,
        lng: Double,
        waypointLabel: String,
        etaMinutes: Long,
        relatedBookings: List<RideBooking>,
    ): Result<Unit> {
        val docPath = "rides/${ride.id}"
        return try {
            val uid = requireUserId()
            check(ride.driverId == uid) { "Only the ride host can broadcast live tracking." }

            val rideRef = db.collection("rides").document(ride.id)
            val cpRef = rideRef.collection("checkpoints").document()
            val notifRef = db.collection("users").document(uid).collection("notifications").document()

            val batch = db.batch()
            batch.update(
                rideRef,
                mapOf(
                    "status" to newStatus.name,
                    "liveProgress" to progress.coerceIn(0.0, 1.0),
                    "liveLat" to lat.coerceIn(-90.0, 90.0),
                    "liveLng" to lng.coerceIn(-180.0, 180.0),
                    "currentWaypoint" to waypointLabel.take(100),
                    "etaMinutes" to etaMinutes.coerceIn(0L, 2000L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.set(
                cpRef,
                mapOf(
                    "rideId" to ride.id,
                    "driverId" to uid,
                    "passengerIds" to ride.passengerIds.take(6),
                    "label" to waypointLabel.take(100),
                    "lat" to lat.coerceIn(-90.0, 90.0),
                    "lng" to lng.coerceIn(-180.0, 180.0),
                    "progress" to progress.coerceIn(0.0, 1.0),
                    "etaMinutes" to etaMinutes.coerceIn(0L, 2000L),
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            )

            if (newStatus == RideStatus.COMPLETED) {
                relatedBookings.filter { it.rideId == ride.id && it.status != BookingStatus.CANCELLED.name }.forEach { bk ->
                    batch.update(
                        db.collection("bookings").document(bk.id),
                        mapOf(
                            "status" to BookingStatus.COMPLETED.name,
                            "paymentStatus" to PaymentStatus.SETTLED.name,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                }
                val co2Delta = (ride.distanceKm * 0.14).coerceAtLeast(1.0)
                batch.update(
                    db.collection("users").document(uid),
                    mapOf(
                        "tripsCompleted" to FieldValue.increment(1L),
                        "co2SavedKg" to FieldValue.increment(co2Delta),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                batch.set(
                    notifRef,
                    RideNotification(
                        userId = uid,
                        rideId = ride.id,
                        title = "Trip Completed",
                        body = "${ride.corridorLabel} completed. +${String.format("%.1f", co2Delta)} kg CO2 saved!",
                        category = NotificationCategory.RIDE_UPDATE.name,
                        read = false,
                    ).toCreateMap()
                )
            } else if (newStatus == RideStatus.IN_PROGRESS && ride.statusEnum == RideStatus.OPEN) {
                relatedBookings.filter { it.rideId == ride.id && it.status == BookingStatus.CONFIRMED.name }.forEach { bk ->
                    batch.update(
                        db.collection("bookings").document(bk.id),
                        mapOf(
                            "status" to BookingStatus.BOARDED.name,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                }
                batch.set(
                    notifRef,
                    RideNotification(
                        userId = uid,
                        rideId = ride.id,
                        title = "Live Tracking Active",
                        body = "Broadcasting corridor telemetry for ${ride.corridorLabel}.",
                        category = NotificationCategory.RIDE_UPDATE.name,
                        read = false,
                    ).toCreateMap()
                )
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun topUpWallet(amountInr: Long, method: PaymentMethod): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}"
        return try {
            val uid = requireUserId()
            require(amountInr in 100L..100000L) { "Top-up must be between ₹100 and ₹1,00,000" }
            val userRef = db.collection("users").document(uid)
            docPath = userRef.path
            val txRef = userRef.collection("transactions").document()
            val notifRef = userRef.collection("notifications").document()
            val code = "TOP${Random.nextInt(100000, 999999)}"

            val tx = WalletTransaction(
                userId = uid,
                title = "Corporate Wallet Top-Up",
                amountInr = amountInr,
                txType = TransactionType.TOPUP.name,
                method = method.name,
                status = PaymentStatus.SETTLED.name,
                referenceCode = code,
            )
            val notif = RideNotification(
                userId = uid,
                title = "Wallet Credited • ₹$amountInr",
                body = "Settled via ${method.label} (Ref: $code).",
                category = NotificationCategory.PAYMENT.name,
                read = false,
            )

            val batch = db.batch()
            batch.update(
                userRef,
                mapOf(
                    "walletBalanceInr" to FieldValue.increment(amountInr),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.set(txRef, tx.toCreateMap())
            batch.set(notifRef, notif.toCreateMap())
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun submitSafetyRating(
        booking: RideBooking,
        raterName: String,
        score: Long,
        safetyScore: Long,
        punctualityScore: Long,
        tags: List<String>,
        comment: String?,
    ): Result<Unit> {
        val ratingId = "rt_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val docPath = "ratings/$ratingId"
        return try {
            val uid = requireUserId()
            check(booking.passengerId == uid) { "Only the passenger on this booking can rate the driver." }

            val rating = SafetyRating(
                bookingId = booking.id,
                rideId = booking.rideId,
                raterId = uid,
                rateeId = booking.driverId,
                raterName = raterName.ifBlank { "Verified Commuter" },
                score = score.coerceIn(1L, 5L),
                safetyScore = safetyScore.coerceIn(1L, 5L),
                punctualityScore = punctualityScore.coerceIn(1L, 5L),
                tags = tags.take(5),
                comment = comment?.trim()?.takeIf { it.isNotBlank() },
            )

            val ratingRef = db.collection("ratings").document(ratingId)
            val bookingRef = db.collection("bookings").document(booking.id)
            val notifRef = db.collection("users").document(uid).collection("notifications").document()

            val batch = db.batch()
            batch.set(ratingRef, rating.toCreateMap())
            batch.update(
                bookingRef,
                mapOf(
                    "driverRated" to true,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.set(
                notifRef,
                RideNotification(
                    userId = uid,
                    rideId = booking.rideId,
                    title = "Safety Rating Recorded",
                    body = "Rated ${booking.driverName} $score/5 for ${booking.corridorLabel}.",
                    category = NotificationCategory.SAFETY.name,
                    read = false,
                ).toCreateMap()
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(notificationId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/notifications/$notificationId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("notifications").document(notificationId)
            docPath = ref.path
            ref.update("read", true).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    companion object {
        @Volatile
        private var configuredDb: FirebaseFirestore? = null

        fun provideFirestore(context: Context): FirebaseFirestore {
            configuredDb?.let { return it }
            return synchronized(this) {
                configuredDb ?: run {
                    val databaseId = context.applicationContext.getString(R.string.firestore_database_id)
                    val instance = FirebaseFirestore.getInstance(databaseId)
                    runCatching {
                        instance.firestoreSettings = firestoreSettings {
                            setLocalCacheSettings(
                                PersistentCacheSettings.newBuilder()
                                    .setSizeBytes(50L * 1024L * 1024L)
                                    .build()
                            )
                        }
                    }
                    configuredDb = instance
                    instance
                }
            }
        }
    }
}
