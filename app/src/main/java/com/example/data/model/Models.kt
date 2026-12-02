package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class CorporateRole(val label: String) {
    EMPLOYEE("Corporate Employee"),
    BUSINESS_OWNER("Business Owner"),
    COMMUTER("Office Commuter");

    companion object {
        fun fromRaw(raw: String?): CorporateRole =
            entries.firstOrNull { it.name == raw } ?: EMPLOYEE
    }
}

enum class RideScope(val label: String) {
    LOCAL("Local City"),
    INTERCITY("Pan-India Intercity");

    companion object {
        fun fromRaw(raw: String?): RideScope =
            entries.firstOrNull { it.name == raw } ?: LOCAL
    }
}

enum class RideStatus(val label: String) {
    OPEN("Open"),
    IN_PROGRESS("Live En-Route"),
    COMPLETED("Completed"),
    CANCELLED("Cancelled");

    companion object {
        fun fromRaw(raw: String?): RideStatus =
            entries.firstOrNull { it.name == raw } ?: OPEN
    }
}

enum class BookingStatus(val label: String) {
    CONFIRMED("Confirmed"),
    BOARDED("On Board"),
    COMPLETED("Completed"),
    CANCELLED("Cancelled");

    companion object {
        fun fromRaw(raw: String?): BookingStatus =
            entries.firstOrNull { it.name == raw } ?: CONFIRMED
    }
}

enum class PaymentMethod(val label: String) {
    UPI("UPI Instant"),
    CORPORATE_WALLET("Corp Wallet"),
    CARD("Corp Card");

    companion object {
        fun fromRaw(raw: String?): PaymentMethod =
            entries.firstOrNull { it.name == raw } ?: UPI
    }
}

enum class PaymentStatus(val label: String) {
    PENDING("Pending"),
    PAID("Paid"),
    SETTLED("Settled");

    companion object {
        fun fromRaw(raw: String?): PaymentStatus =
            entries.firstOrNull { it.name == raw } ?: SETTLED
    }
}

enum class TransactionType(val label: String) {
    DEBIT("Ride Debit"),
    CREDIT("Host Settlement"),
    TOPUP("Wallet Top-Up");

    companion object {
        fun fromRaw(raw: String?): TransactionType =
            entries.firstOrNull { it.name == raw } ?: DEBIT
    }
}

enum class NotificationCategory(val label: String) {
    RIDE_UPDATE("Ride Update"),
    BOOKING("Seat Booking"),
    PAYMENT("Payment"),
    SAFETY("Safety");

    companion object {
        fun fromRaw(raw: String?): NotificationCategory =
            entries.firstOrNull { it.name == raw } ?: RIDE_UPDATE
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String? = null,
    val phone: String? = null,
    val companyName: String = "",
    val roleType: String = CorporateRole.EMPLOYEE.name,
    val homeHub: String = "",
    val workHub: String = "",
    val city: String = "Bengaluru",
    val upiId: String? = null,
    val walletBalanceInr: Long = 1500L,
    val vehicleModel: String? = null,
    val vehiclePlate: String? = null,
    val ratingAvg: Double = 5.0,
    val ratingCount: Long = 0L,
    val tripsCompleted: Long = 0L,
    val co2SavedKg: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val roleEnum: CorporateRole get() = CorporateRole.fromRaw(roleType)

    fun toCreateMap(): Map<String, Any> = buildMap {
        put("userId", userId)
        put("displayName", displayName.take(80))
        if (!email.isNullOrBlank()) put("email", email.take(120))
        if (!phone.isNullOrBlank()) put("phone", phone.take(20))
        put("companyName", companyName.take(80))
        put("roleType", roleEnum.name)
        put("homeHub", homeHub.take(80))
        put("workHub", workHub.take(80))
        put("city", city.take(50))
        if (!upiId.isNullOrBlank()) put("upiId", upiId.take(80))
        put("walletBalanceInr", walletBalanceInr.coerceIn(0L, 500000L))
        if (!vehicleModel.isNullOrBlank()) put("vehicleModel", vehicleModel.take(60))
        if (!vehiclePlate.isNullOrBlank()) put("vehiclePlate", vehiclePlate.take(20))
        put("ratingAvg", ratingAvg.coerceIn(0.0, 5.0))
        put("ratingCount", ratingCount.coerceAtLeast(0L))
        put("tripsCompleted", tripsCompleted.coerceAtLeast(0L))
        put("co2SavedKg", co2SavedKg.coerceAtLeast(0.0))
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }
}

@Keep
@IgnoreExtraProperties
data class WalletTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val bookingId: String? = null,
    val title: String = "",
    val amountInr: Long = 0L,
    val txType: String = TransactionType.DEBIT.name,
    val method: String = PaymentMethod.UPI.name,
    val status: String = PaymentStatus.SETTLED.name,
    val referenceCode: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    val pendingSyncLocal: Boolean = false,
) {
    val typeEnum: TransactionType get() = TransactionType.fromRaw(txType)
    val methodEnum: PaymentMethod get() = PaymentMethod.fromRaw(method)

    fun toCreateMap(): Map<String, Any> = buildMap {
        put("userId", userId)
        if (!bookingId.isNullOrBlank()) put("bookingId", bookingId.take(128))
        put("title", title.take(120))
        put("amountInr", amountInr.coerceIn(1L, 500000L))
        put("txType", typeEnum.name)
        put("method", methodEnum.name)
        put("status", PaymentStatus.fromRaw(status).name)
        put("referenceCode", referenceCode.take(40))
        put("createdAt", FieldValue.serverTimestamp())
    }
}

@Keep
@IgnoreExtraProperties
data class RideNotification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val rideId: String? = null,
    val title: String = "",
    val body: String = "",
    val category: String = NotificationCategory.RIDE_UPDATE.name,
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
) {
    val categoryEnum: NotificationCategory get() = NotificationCategory.fromRaw(category)

    fun toCreateMap(): Map<String, Any> = buildMap {
        put("userId", userId)
        if (!rideId.isNullOrBlank()) put("rideId", rideId.take(128))
        put("title", title.take(100))
        put("body", body.take(240))
        put("category", categoryEnum.name)
        put("read", read)
        put("createdAt", FieldValue.serverTimestamp())
    }
}

@Keep
@IgnoreExtraProperties
data class CarpoolRide(
    @DocumentId val id: String = "",
    val driverId: String = "",
    val driverName: String = "",
    val driverCompany: String = "",
    val driverRole: String = CorporateRole.EMPLOYEE.name,
    val driverRating: Double = 5.0,
    val rideScope: String = RideScope.LOCAL.name,
    val originCity: String = "",
    val originHub: String = "",
    val destinationCity: String = "",
    val destinationHub: String = "",
    val corridorLabel: String = "",
    val departureLabel: String = "",
    val departureEpochMs: Long = 0L,
    val distanceKm: Long = 10L,
    val fareInr: Long = 100L,
    val totalSeats: Long = 3L,
    val availableSeats: Long = 3L,
    val vehicleModel: String = "",
    val vehiclePlate: String = "",
    val status: String = RideStatus.OPEN.name,
    val passengerIds: List<String> = emptyList(),
    val liveProgress: Double = 0.0,
    val liveLat: Double = 12.9716,
    val liveLng: Double = 77.5946,
    val currentWaypoint: String = "",
    val etaMinutes: Long = 30L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
    val pendingSyncLocal: Boolean = false,
) {
    val scopeEnum: RideScope get() = RideScope.fromRaw(rideScope)
    val statusEnum: RideStatus get() = RideStatus.fromRaw(status)
    val driverRoleEnum: CorporateRole get() = CorporateRole.fromRaw(driverRole)

    fun toCreateMap(): Map<String, Any> = mapOf(
        "driverId" to driverId,
        "driverName" to driverName.take(80),
        "driverCompany" to driverCompany.take(80),
        "driverRole" to driverRoleEnum.name,
        "driverRating" to driverRating.coerceIn(0.0, 5.0),
        "rideScope" to scopeEnum.name,
        "originCity" to originCity.take(50),
        "originHub" to originHub.take(100),
        "destinationCity" to destinationCity.take(50),
        "destinationHub" to destinationHub.take(100),
        "corridorLabel" to corridorLabel.take(120),
        "departureLabel" to departureLabel.take(40),
        "departureEpochMs" to departureEpochMs.coerceAtLeast(1L),
        "distanceKm" to distanceKm.coerceIn(1L, 3000L),
        "fareInr" to fareInr.coerceIn(10L, 25000L),
        "totalSeats" to totalSeats.coerceIn(1L, 6L),
        "availableSeats" to availableSeats.coerceIn(0L, totalSeats.coerceIn(1L, 6L)),
        "vehicleModel" to vehicleModel.take(60),
        "vehiclePlate" to vehiclePlate.take(20),
        "status" to RideStatus.OPEN.name,
        "passengerIds" to emptyList<String>(),
        "liveProgress" to liveProgress.coerceIn(0.0, 1.0),
        "liveLat" to liveLat.coerceIn(-90.0, 90.0),
        "liveLng" to liveLng.coerceIn(-180.0, 180.0),
        "currentWaypoint" to currentWaypoint.ifBlank { originHub }.take(100),
        "etaMinutes" to etaMinutes.coerceIn(0L, 2000L),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
    )
}

@Keep
@IgnoreExtraProperties
data class RideCheckpoint(
    @DocumentId val id: String = "",
    val rideId: String = "",
    val driverId: String = "",
    val passengerIds: List<String> = emptyList(),
    val label: String = "",
    val lat: Double = 0.0,
    val lng: Double = 0.0,
    val progress: Double = 0.0,
    val etaMinutes: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class RideBooking(
    @DocumentId val id: String = "",
    val rideId: String = "",
    val driverId: String = "",
    val driverName: String = "",
    val passengerId: String = "",
    val passengerName: String = "",
    val passengerCompany: String = "",
    val corridorLabel: String = "",
    val rideScope: String = RideScope.LOCAL.name,
    val departureLabel: String = "",
    val seatsBooked: Long = 1L,
    val totalFareInr: Long = 0L,
    val paymentMethod: String = PaymentMethod.UPI.name,
    val paymentStatus: String = PaymentStatus.SETTLED.name,
    val transactionRef: String = "",
    val boardingOtp: String = "",
    val status: String = BookingStatus.CONFIRMED.name,
    val driverRated: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
    val pendingSyncLocal: Boolean = false,
) {
    val statusEnum: BookingStatus get() = BookingStatus.fromRaw(status)
    val paymentMethodEnum: PaymentMethod get() = PaymentMethod.fromRaw(paymentMethod)
    val paymentStatusEnum: PaymentStatus get() = PaymentStatus.fromRaw(paymentStatus)
    val scopeEnum: RideScope get() = RideScope.fromRaw(rideScope)

    fun toCreateMap(): Map<String, Any> = mapOf(
        "rideId" to rideId,
        "driverId" to driverId,
        "driverName" to driverName.take(80),
        "passengerId" to passengerId,
        "passengerName" to passengerName.take(80),
        "passengerCompany" to passengerCompany.take(80),
        "corridorLabel" to corridorLabel.take(120),
        "rideScope" to scopeEnum.name,
        "departureLabel" to departureLabel.take(40),
        "seatsBooked" to seatsBooked.coerceIn(1L, 4L),
        "totalFareInr" to totalFareInr.coerceIn(10L, 50000L),
        "paymentMethod" to paymentMethodEnum.name,
        "paymentStatus" to paymentStatusEnum.name,
        "transactionRef" to transactionRef.take(40),
        "boardingOtp" to boardingOtp.take(6),
        "status" to BookingStatus.CONFIRMED.name,
        "driverRated" to false,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
    )
}

@Keep
@IgnoreExtraProperties
data class SafetyRating(
    @DocumentId val id: String = "",
    val bookingId: String = "",
    val rideId: String = "",
    val raterId: String = "",
    val rateeId: String = "",
    val raterName: String = "",
    val score: Long = 5L,
    val safetyScore: Long = 5L,
    val punctualityScore: Long = 5L,
    val tags: List<String> = emptyList(),
    val comment: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
) {
    fun toCreateMap(): Map<String, Any> = buildMap {
        put("bookingId", bookingId)
        put("rideId", rideId)
        put("raterId", raterId)
        put("rateeId", rateeId)
        put("raterName", raterName.take(80))
        put("score", score.coerceIn(1L, 5L))
        put("safetyScore", safetyScore.coerceIn(1L, 5L))
        put("punctualityScore", punctualityScore.coerceIn(1L, 5L))
        put("tags", tags.take(5))
        if (!comment.isNullOrBlank()) put("comment", comment.take(300))
        put("createdAt", FieldValue.serverTimestamp())
    }
}
