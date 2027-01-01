package com.example.data.firebase

import androidx.annotation.Keep
import com.example.data.db.AppConfigEntity
import com.example.data.db.BidEntity
import com.example.data.db.DriverEntity
import com.example.data.db.RideMessageEntity
import com.example.data.db.RideRequestEntity
import com.example.data.db.WalletTransactionEntity
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfileDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val phone: String = "",
    val photoUrl: String = "",
    val role: String = "customer",
    val activeRole: String = "PASSENGER",
    val activeLanguage: String = "en",
    val darkMode: Boolean = false,
    val blocked: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppConfigDoc(
    @DocumentId val id: String = "",
    val commissionPercent: Long = 10L,
    val baseFaresPkr: Map<String, Long> = emptyMap(),
    val updatedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DriverDoc(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val name: String = "",
    val vehicleCategory: String = "ECONOMY",
    val vehicleModel: String = "",
    val vehicleYear: Long = 2022L,
    val vehiclePlate: String = "",
    val rating: Double = 5.0,
    val tripsCount: Long = 0L,
    val walletBalancePkr: Long = 0L,
    val totalCommissionPaidPkr: Long = 0L,
    val online: Boolean = false,
    val approved: Boolean = false,
    val blocked: Boolean = false,
    val kycStatus: String = "PENDING",
    val avatarKey: String = "avatar_1",
    val city: String = "Peshawar",
    val freeIntracityLeft: Long = 10L,
    val freeCityToCityLeft: Long = 3L,
    val lastSettledRideId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DriverContactDoc(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val phone: String = "",
    val cnicNumber: String = "",
    val licenseNumber: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WalletTopUpDoc(
    @DocumentId val id: String = "",
    val driverUid: String = "",
    val driverId: String = "",
    val driverName: String = "",
    val amountPkr: Long = 0L,
    val method: String = "EASYPAISA",
    val referenceTid: String = "",
    val status: String = "PENDING",
    val reviewedBy: String? = null,
    val driverCity: String = "Peshawar",
    val proofImageBase64: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class WalletTopUpRequest(
    val docId: String,
    val driverUid: String,
    val driverDocId: String,
    val driverNumericId: Long,
    val driverName: String,
    val amountPkr: Int,
    val method: String,
    val referenceTid: String,
    val status: String,
    val createdAt: Long,
    val driverCity: String = "Peshawar",
    val proofImageBase64: String? = null
)

data class DriverPrivateInfo(
    val phone: String = "",
    val cnicNumber: String = "",
    val licenseNumber: String = "",
    val licenseExpiryDate: String = "",
    val dateOfBirth: String = "",
    val serviceType: String = "Driver",
    val verificationDocuments: DriverVerificationDocuments = DriverVerificationDocuments()
)

data class DriverVerificationDocuments(
    val driverPhotoBase64: String = "",
    val cnicPhotoBase64: String = "",
    val carRegistrationPhotoBase64: String = "",
    val licensePhotoBase64: String = "",
    val cnicBackPhotoBase64: String = "",
    val licenseBackPhotoBase64: String = "",
    val vehiclePhotoBase64: String = "",
    val registrationBackPhotoBase64: String = ""
) {
    val isComplete: Boolean
        get() {
            val photos = listOf(
            driverPhotoBase64,
            cnicPhotoBase64,
            cnicBackPhotoBase64,
            licensePhotoBase64,
            licenseBackPhotoBase64,
            vehiclePhotoBase64,
            carRegistrationPhotoBase64,
            registrationBackPhotoBase64
            )
            return photos.all { it.isNotBlank() && it.length <= 125_000 } &&
                photos.sumOf(String::length) <= 750_000
        }
}

@Keep
@IgnoreExtraProperties
data class RideDoc(
    @DocumentId val id: String = "",
    val passengerUid: String = "",
    val passengerName: String = "",
    val passengerPhone: String = "",
    val passengerPhotoUrl: String = "",
    val pickupArea: String = "",
    val dropoffArea: String = "",
    val pickupAreaUr: String = "",
    val dropoffAreaUr: String = "",
    val distanceKm: Double = 0.0,
    val cityToCity: Boolean = false,
    val vehicleCategory: String = "ECONOMY",
    val offeredFarePkr: Long = 0L,
    val recommendedFarePkr: Long = 0L,
    val status: String = "OPEN",
    val acceptedDriverUid: String? = null,
    val acceptedDriverId: String? = null,
    val acceptedDriverName: String? = null,
    val acceptedDriverPlate: String? = null,
    val acceptedDriverModel: String? = null,
    val acceptedDriverYear: Long? = null,
    val acceptedDriverRating: Double? = null,
    val acceptedDriverAvatar: String? = null,
    val acceptedDriverPhone: String? = null,
    val acceptedFarePkr: Long? = null,
    val commissionPkr: Long = 0L,
    val paymentMethod: String = "CASH",
    val note: String = "",
    val scheduledAtMillis: Long? = null,
    val passengerCount: Long = 1L,
    val returnTripDiscount: Boolean = false,
    val hospitalPriority: Boolean = false,
    val passengerRating: Long = 0L,
    val driverRating: Long = 0L,
    val startPin: String = "",
    val city: String = "Peshawar",
    val driverLat: Double? = null,
    val driverLng: Double? = null,
    val arrivedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BidDoc(
    @DocumentId val id: String = "",
    val rideId: String = "",
    val passengerUid: String = "",
    val driverUid: String = "",
    val driverId: String = "",
    val driverName: String = "",
    val vehicleModel: String = "",
    val vehicleYear: Long = 2022L,
    val vehiclePlate: String = "",
    val vehicleCategory: String = "ECONOMY",
    val driverRating: Double = 5.0,
    val driverTrips: Long = 0L,
    val avatarKey: String = "avatar_1",
    val offeredFarePkr: Long = 0L,
    val etaMinutes: Long = 3L,
    val status: String = "PENDING",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WalletTransactionDoc(
    @DocumentId val id: String = "",
    val driverId: String = "",
    val rideId: String? = null,
    val type: String = "TOP_UP",
    val amountPkr: Long = 0L,
    val descriptionEn: String = "",
    val descriptionUr: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RideMessageDoc(
    @DocumentId val id: String = "",
    val rideId: String = "",
    val passengerUid: String = "",
    val driverUid: String = "",
    val senderUid: String = "",
    val senderRole: String = "PASSENGER",
    val senderName: String = "",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

/**
 * Safe mapping helpers converting Firestore documents to existing UI domain entities.
 */
fun Timestamp?.toEpochMillis(): Long = this?.toDate()?.time ?: System.currentTimeMillis()

fun toAppConfigEntity(user: UserProfileDoc?, globalConfig: AppConfigDoc?): AppConfigEntity =
    AppConfigEntity(
        id = 1,
        commissionPercent = (globalConfig?.commissionPercent ?: 10L).toInt().coerceIn(1, 35),
        economyBaseFarePkr = (globalConfig?.baseFaresPkr?.get("ECONOMY_CAR") ?: 200L).toInt().coerceIn(200, 100000),
        miniBaseFarePkr = (globalConfig?.baseFaresPkr?.get("ECONOMY") ?: 200L).toInt().coerceIn(150, 100000),
        acRideBaseFarePkr = (globalConfig?.baseFaresPkr?.get("AC_RIDE") ?: 280L).toInt().coerceIn(280, 100000),
        cityToCityBaseFarePkr = (globalConfig?.baseFaresPkr?.get("CITY_TO_CITY") ?: 1200L).toInt().coerceIn(500, 100000),
        rickshawBaseFarePkr = (globalConfig?.baseFaresPkr?.get("RICKSHAW") ?: 120L).toInt().coerceIn(120, 100000),
        motoBaseFarePkr = (globalConfig?.baseFaresPkr?.get("MOTO") ?: 100L).toInt().coerceIn(100, 100000),
        activeLanguage = user?.activeLanguage?.takeIf { it == "ur" || it == "en" } ?: "en",
        isDarkMode = user?.darkMode ?: false
    )

fun DriverDoc.toEntity(numericId: Long, phone: String): DriverEntity = DriverEntity(
    id = numericId,
    name = name,
    phone = phone,
    vehicleCategory = vehicleCategory,
    vehicleModel = vehicleModel,
    vehicleYear = vehicleYear.toInt(),
    vehiclePlate = vehiclePlate,
    rating = rating.toFloat(),
    tripsCount = tripsCount.toInt(),
    walletBalancePkr = walletBalancePkr.toInt(),
    totalCommissionPaidPkr = totalCommissionPaidPkr.toInt(),
    isOnline = online,
    isApproved = approved,
    isBlocked = blocked,
    avatarKey = avatarKey,
    city = city,
    freeIntracityLeft = freeIntracityLeft.toInt().coerceIn(0, 10),
    freeCityToCityLeft = freeCityToCityLeft.toInt().coerceIn(0, 3)
)

fun RideDoc.toEntity(numericId: Long, driverNumericId: Long?): RideRequestEntity = RideRequestEntity(
    id = numericId,
    passengerName = passengerName,
    passengerPhone = passengerPhone,
    passengerPhotoUrl = passengerPhotoUrl,
    pickupArea = pickupArea,
    dropoffArea = dropoffArea,
    pickupAreaUr = pickupAreaUr,
    dropoffAreaUr = dropoffAreaUr,
    distanceKm = distanceKm,
    isCityToCity = cityToCity,
    vehicleCategory = vehicleCategory,
    offeredFarePkr = offeredFarePkr.toInt(),
    recommendedFarePkr = recommendedFarePkr.toInt(),
    status = status,
    acceptedDriverId = driverNumericId,
    acceptedDriverName = acceptedDriverName,
    acceptedDriverPlate = acceptedDriverPlate,
    acceptedDriverModel = acceptedDriverModel,
    acceptedDriverYear = acceptedDriverYear?.toInt(),
    acceptedDriverRating = acceptedDriverRating?.toFloat(),
    acceptedDriverAvatar = acceptedDriverAvatar,
    acceptedDriverPhone = acceptedDriverPhone,
    acceptedFarePkr = acceptedFarePkr?.toInt(),
    commissionPkr = commissionPkr.toInt(),
    paymentMethod = paymentMethod,
    note = note,
    scheduledAtMillis = scheduledAtMillis,
    passengerCount = passengerCount.toInt().coerceIn(1, 4),
    returnTripDiscount = returnTripDiscount,
    hospitalPriority = hospitalPriority,
    passengerRating = passengerRating.toInt(),
    driverRating = driverRating.toInt(),
    startPin = startPin,
    city = city.ifBlank { "Peshawar" },
    driverLat = driverLat,
    driverLng = driverLng,
    arrivedAt = arrivedAt?.toDate()?.time,
    createdAt = createdAt.toEpochMillis()
)

fun BidDoc.toEntity(numericId: Long, rideNumericId: Long, driverNumericId: Long): BidEntity = BidEntity(
    id = numericId,
    rideId = rideNumericId,
    driverId = driverNumericId,
    driverName = driverName,
    vehicleModel = vehicleModel,
    vehicleYear = vehicleYear.toInt(),
    vehiclePlate = vehiclePlate,
    vehicleCategory = vehicleCategory,
    driverRating = driverRating.toFloat(),
    driverTrips = driverTrips.toInt(),
    avatarKey = avatarKey,
    offeredFarePkr = offeredFarePkr.toInt(),
    etaMinutes = etaMinutes.toInt(),
    status = status,
    createdAt = createdAt.toEpochMillis()
)

fun WalletTransactionDoc.toEntity(
    numericId: Long,
    driverNumericId: Long,
    rideNumericId: Long?
): WalletTransactionEntity = WalletTransactionEntity(
    id = numericId,
    driverId = driverNumericId,
    rideId = rideNumericId,
    type = type,
    amountPkr = amountPkr.toInt(),
    descriptionEn = descriptionEn,
    descriptionUr = descriptionUr,
    timestamp = createdAt.toEpochMillis()
)

fun RideMessageDoc.toEntity(numericId: Long, rideNumericId: Long): RideMessageEntity = RideMessageEntity(
    id = numericId,
    rideId = rideNumericId,
    senderRole = senderRole,
    senderName = senderName,
    text = text,
    timestamp = createdAt.toEpochMillis()
)
