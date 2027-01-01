package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.ColumnInfo

const val RIDE_VOICE_MESSAGE_PREFIX = "VOICE_M4A_BASE64:"

@Entity(tableName = "app_config")
data class AppConfigEntity(
    @PrimaryKey val id: Int = 1,
    val commissionPercent: Int = 10,
    val economyBaseFarePkr: Int = 200,
    @ColumnInfo(defaultValue = "150") val miniBaseFarePkr: Int = 150,
    val acRideBaseFarePkr: Int = 280,
    val cityToCityBaseFarePkr: Int = 1200,
    val rickshawBaseFarePkr: Int = 120,
    val motoBaseFarePkr: Int = 100,
    val activeLanguage: String = "en",
    val isDarkMode: Boolean = false
)

@Entity(tableName = "drivers")
data class DriverEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val phone: String,
    val vehicleCategory: String,
    val vehicleModel: String,
    val vehicleYear: Int = 2022,
    val vehiclePlate: String,
    val rating: Float,
    val tripsCount: Int,
    val walletBalancePkr: Int,
    val totalCommissionPaidPkr: Int,
    val isOnline: Boolean,
    val isApproved: Boolean,
    val isBlocked: Boolean,
    val avatarKey: String,
    val city: String = "Peshawar",
    val freeIntracityLeft: Int = 10,
    val freeCityToCityLeft: Int = 3,
    val carPhotoBase64: String = ""
)

@Entity(tableName = "rides")
data class RideRequestEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val passengerName: String,
    val passengerPhone: String,
    val passengerPhotoUrl: String = "",
    val pickupArea: String,
    val dropoffArea: String,
    val pickupAreaUr: String,
    val dropoffAreaUr: String,
    val distanceKm: Double,
    val isCityToCity: Boolean,
    val vehicleCategory: String,
    val offeredFarePkr: Int,
    val recommendedFarePkr: Int,
    val status: String, // OPEN, ACCEPTED, ARRIVED, IN_PROGRESS, COMPLETED, CANCELLED
    val acceptedDriverId: Long? = null,
    val acceptedDriverName: String? = null,
    val acceptedDriverPlate: String? = null,
    val acceptedDriverModel: String? = null,
    val acceptedDriverYear: Int? = null,
    val acceptedDriverRating: Float? = null,
    val acceptedDriverAvatar: String? = null,
    val acceptedDriverPhone: String? = null,
    val acceptedFarePkr: Int? = null,
    val commissionPkr: Int = 0,
    val paymentMethod: String = "CASH",
    val note: String = "",
    val scheduledAtMillis: Long? = null,
    val passengerCount: Int = 1,
    val returnTripDiscount: Boolean = false,
    val hospitalPriority: Boolean = false,
    val passengerRating: Int = 0,
    val driverRating: Int = 0,
    val startPin: String = "",
    val city: String = "Peshawar",
    val driverLat: Double? = null,
    val driverLng: Double? = null,
    val arrivedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "bids")
data class BidEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val rideId: Long,
    val driverId: Long,
    val driverName: String,
    val vehicleModel: String,
    val vehicleYear: Int = 2022,
    val vehiclePlate: String,
    val vehicleCategory: String,
    val driverRating: Float,
    val driverTrips: Int,
    val avatarKey: String,
    val offeredFarePkr: Int,
    val etaMinutes: Int,
    val status: String = "PENDING", // PENDING, ACCEPTED, DECLINED
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "wallet_transactions")
data class WalletTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val driverId: Long,
    val rideId: Long? = null,
    val type: String, // FARE_EARNED, COMMISSION_DEDUCTED, TOP_UP
    val amountPkr: Int,
    val descriptionEn: String,
    val descriptionUr: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "ride_messages")
data class RideMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val rideId: Long,
    val senderRole: String, // PASSENGER or DRIVER
    val senderName: String,
    val text: String,
    val timestamp: Long = System.currentTimeMillis()
)
