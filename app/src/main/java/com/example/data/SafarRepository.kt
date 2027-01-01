package com.example.data

import com.example.data.db.AppConfigEntity
import com.example.data.db.BidEntity
import com.example.data.db.DriverEntity
import com.example.data.db.RideMessageEntity
import com.example.data.db.RideRequestEntity
import com.example.data.db.SafarDao
import com.example.data.db.WalletTransactionEntity
import com.example.model.BidStatus
import com.example.model.PeshawarLocation
import com.example.model.RideStatus
import com.example.model.VehicleCategory
import kotlinx.coroutines.flow.Flow

class SafarRepository(private val dao: SafarDao) {

    val config: Flow<AppConfigEntity?> = dao.observeConfig()
    val drivers: Flow<List<DriverEntity>> = dao.observeDrivers()
    val allRides: Flow<List<RideRequestEntity>> = dao.observeAllRides()
    val openRides: Flow<List<RideRequestEntity>> = dao.observeOpenRides()
    val allBids: Flow<List<BidEntity>> = dao.observeAllBids()
    val allTransactions: Flow<List<WalletTransactionEntity>> = dao.observeAllTransactions()
    val allMessages: Flow<List<RideMessageEntity>> = dao.observeAllMessages()

    fun bidsForRide(rideId: Long): Flow<List<BidEntity>> = dao.observeBidsForRide(rideId)

    fun transactionsForDriver(driverId: Long): Flow<List<WalletTransactionEntity>> =
        dao.observeTransactionsForDriver(driverId)

    suspend fun ensureSeeded() {
        if (dao.getConfigOnce() == null) {
            dao.upsertConfig(AppConfigEntity(id = 1, commissionPercent = 10, activeLanguage = "en"))
        }
        if (dao.countDrivers() == 0) {
            val seedDrivers = listOf(
                DriverEntity(
                    name = "Tariq Khan",
                    phone = "+92 301 5542198",
                    vehicleCategory = VehicleCategory.AC_RIDE.id,
                    vehicleModel = "Toyota Corolla GLi (White)",
                    vehicleYear = 2021,
                    vehiclePlate = "PEW-4821",
                    rating = 4.9f,
                    tripsCount = 412,
                    walletBalancePkr = 3250,
                    totalCommissionPaidPkr = 4800,
                    isOnline = true,
                    isApproved = true,
                    isBlocked = false,
                    avatarKey = "avatar_1"
                ),
                DriverEntity(
                    name = "Bilal Afridi",
                    phone = "+92 333 9128374",
                    vehicleCategory = VehicleCategory.COMFORT.id,
                    vehicleModel = "Honda City 1.5 Aspire (Silver)",
                    vehicleYear = 2022,
                    vehiclePlate = "KPK-9024",
                    rating = 4.8f,
                    tripsCount = 289,
                    walletBalancePkr = 2480,
                    totalCommissionPaidPkr = 3150,
                    isOnline = true,
                    isApproved = true,
                    isBlocked = false,
                    avatarKey = "avatar_2"
                ),
                DriverEntity(
                    name = "Salman Bangash",
                    phone = "+92 302 8814490",
                    vehicleCategory = VehicleCategory.CITY_TO_CITY.id,
                    vehicleModel = "Toyota Corolla Altis Grande",
                    vehicleYear = 2023,
                    vehiclePlate = "ICT-4109",
                    rating = 4.9f,
                    tripsCount = 214,
                    walletBalancePkr = 4900,
                    totalCommissionPaidPkr = 5400,
                    isOnline = true,
                    isApproved = true,
                    isBlocked = false,
                    avatarKey = "avatar_1"
                ),
                DriverEntity(
                    name = "Kamran Shah",
                    phone = "+92 315 7710922",
                    vehicleCategory = VehicleCategory.RICKSHAW.id,
                    vehicleModel = "Sazgar CNG Auto Rickshaw",
                    vehicleYear = 2020,
                    vehiclePlate = "PRK-3105",
                    rating = 4.7f,
                    tripsCount = 634,
                    walletBalancePkr = 1140,
                    totalCommissionPaidPkr = 1920,
                    isOnline = true,
                    isApproved = true,
                    isBlocked = false,
                    avatarKey = "avatar_1"
                ),
                DriverEntity(
                    name = "Usman Yousafzai",
                    phone = "+92 345 6623109",
                    vehicleCategory = VehicleCategory.MOTO.id,
                    vehicleModel = "Honda CG 125 (Red)",
                    vehicleYear = 2022,
                    vehiclePlate = "PMB-7742",
                    rating = 4.8f,
                    tripsCount = 528,
                    walletBalancePkr = 860,
                    totalCommissionPaidPkr = 1240,
                    isOnline = true,
                    isApproved = true,
                    isBlocked = false,
                    avatarKey = "avatar_2"
                ),
                DriverEntity(
                    name = "Hamza Gul",
                    phone = "+92 300 4481023",
                    vehicleCategory = VehicleCategory.PREMIUM_COMFORT.id,
                    vehicleModel = "Toyota Fortuner Sigma (Black)",
                    vehicleYear = 2024,
                    vehiclePlate = "ICT-8840",
                    rating = 4.95f,
                    tripsCount = 198,
                    walletBalancePkr = 6400,
                    totalCommissionPaidPkr = 7100,
                    isOnline = true,
                    isApproved = true,
                    isBlocked = false,
                    avatarKey = "avatar_1"
                ),
                DriverEntity(
                    name = "Asif Mahmood",
                    phone = "+92 321 9034412",
                    vehicleCategory = VehicleCategory.ECONOMY_CAR.id,
                    vehicleModel = "Suzuki Alto VXL (White)",
                    vehicleYear = 2023,
                    vehiclePlate = "PEW-1169",
                    rating = 4.5f,
                    tripsCount = 67,
                    walletBalancePkr = 450,
                    totalCommissionPaidPkr = 320,
                    isOnline = false,
                    isApproved = false,
                    isBlocked = false,
                    avatarKey = "avatar_2"
                )
            )
            dao.insertDrivers(seedDrivers)

            val now = System.currentTimeMillis()
            // Sample completed rides for realistic Admin & History metrics
            val pastRide1 = dao.insertRide(
                RideRequestEntity(
                    passengerName = "Saeed Ullah",
                    passengerPhone = "+92 300 1234567",
                    pickupArea = "Hayatabad Phase 1",
                    dropoffArea = "Saddar Bazar",
                    pickupAreaUr = "حیات آباد فیز 1",
                    dropoffAreaUr = "صدر بازار",
                    distanceKm = 9.4,
                    isCityToCity = false,
                    vehicleCategory = VehicleCategory.AC_RIDE.id,
                    offeredFarePkr = 550,
                    recommendedFarePkr = 570,
                    status = RideStatus.COMPLETED.name,
                    acceptedDriverId = 1,
                    acceptedDriverName = "Tariq Khan",
                    acceptedDriverPlate = "PEW-4821",
                    acceptedDriverModel = "Toyota Corolla GLi (White)",
                    acceptedDriverYear = 2021,
                    acceptedDriverRating = 4.9f,
                    acceptedDriverAvatar = "avatar_1",
                    acceptedDriverPhone = "+92 301 5542198",
                    acceptedFarePkr = 580,
                    commissionPkr = 58,
                    paymentMethod = "CASH",
                    passengerRating = 5,
                    createdAt = now - 3600_000L * 4
                )
            )
            dao.insertRide(
                RideRequestEntity(
                    passengerName = "Ayesha Rehman",
                    passengerPhone = "+92 331 5544221",
                    pickupArea = "Peshawar",
                    dropoffArea = "Islamabad",
                    pickupAreaUr = "پشاور",
                    dropoffAreaUr = "اسلام آباد",
                    distanceKm = 185.0,
                    isCityToCity = true,
                    vehicleCategory = VehicleCategory.CITY_TO_CITY.id,
                    offeredFarePkr = 6200,
                    recommendedFarePkr = 6400,
                    status = RideStatus.COMPLETED.name,
                    acceptedDriverId = 3,
                    acceptedDriverName = "Salman Bangash",
                    acceptedDriverPlate = "ICT-4109",
                    acceptedDriverModel = "Toyota Corolla Altis Grande",
                    acceptedDriverYear = 2023,
                    acceptedDriverRating = 4.9f,
                    acceptedDriverAvatar = "avatar_1",
                    acceptedDriverPhone = "+92 302 8814490",
                    acceptedFarePkr = 6400,
                    commissionPkr = 640,
                    paymentMethod = "EASYPAISA",
                    passengerRating = 5,
                    createdAt = now - 3600_000L * 18
                )
            )
            dao.insertTransactions(
                listOf(
                    WalletTransactionEntity(
                        driverId = 1,
                        rideId = pastRide1,
                        type = "FARE_EARNED",
                        amountPkr = 580,
                        descriptionEn = "Hayatabad → Saddar (AC Ride)",
                        descriptionUr = "حیات آباد ← صدر (اے سی رائیڈ)",
                        timestamp = now - 3600_000L * 4
                    ),
                    WalletTransactionEntity(
                        driverId = 1,
                        rideId = pastRide1,
                        type = "COMMISSION_DEDUCTED",
                        amountPkr = -58,
                        descriptionEn = "Platform commission (10%)",
                        descriptionUr = "پلیٹ فارم کمیشن (10%)",
                        timestamp = now - 3600_000L * 4 + 1000
                    ),
                    WalletTransactionEntity(
                        driverId = 1,
                        rideId = null,
                        type = "TOP_UP",
                        amountPkr = 2000,
                        descriptionEn = "Easypaisa wallet top-up",
                        descriptionUr = "ایزی پیسہ والیٹ ٹاپ اپ",
                        timestamp = now - 3600_000L * 24
                    ),
                    WalletTransactionEntity(
                        driverId = 2,
                        rideId = null,
                        type = "FARE_EARNED",
                        amountPkr = 6400,
                        descriptionEn = "Peshawar → Islamabad (City-to-City)",
                        descriptionUr = "پشاور ← اسلام آباد (شہر سے شہر)",
                        timestamp = now - 3600_000L * 18
                    ),
                    WalletTransactionEntity(
                        driverId = 2,
                        rideId = null,
                        type = "COMMISSION_DEDUCTED",
                        amountPkr = -640,
                        descriptionEn = "Platform commission (10%)",
                        descriptionUr = "پلیٹ فارم کمیشن (10%)",
                        timestamp = now - 3600_000L * 18 + 1000
                    )
                )
            )
        }
    }

    suspend fun setLanguage(lang: String) {
        val current = dao.getConfigOnce() ?: AppConfigEntity()
        dao.upsertConfig(current.copy(activeLanguage = lang))
    }

    suspend fun setDarkMode(enabled: Boolean) {
        val current = dao.getConfigOnce() ?: AppConfigEntity()
        dao.upsertConfig(current.copy(isDarkMode = enabled))
    }

    suspend fun setCommissionPercent(percent: Int) {
        val safe = percent.coerceIn(1, 35)
        val current = dao.getConfigOnce() ?: AppConfigEntity()
        dao.upsertConfig(current.copy(commissionPercent = safe))
    }

    suspend fun createRideRequest(
        passengerName: String,
        passengerPhone: String,
        pickupEn: String,
        pickupUr: String,
        dropoffEn: String,
        dropoffUr: String,
        distanceKm: Double,
        isCityToCity: Boolean,
        category: VehicleCategory,
        offeredFarePkr: Int,
        recommendedFarePkr: Int,
        paymentMethod: String,
        note: String
    ): Long {
        return dao.insertRide(
            RideRequestEntity(
                passengerName = passengerName,
                passengerPhone = passengerPhone,
                pickupArea = pickupEn,
                dropoffArea = dropoffEn,
                pickupAreaUr = pickupUr,
                dropoffAreaUr = dropoffUr,
                distanceKm = distanceKm,
                isCityToCity = isCityToCity,
                vehicleCategory = category.id,
                offeredFarePkr = offeredFarePkr,
                recommendedFarePkr = recommendedFarePkr,
                status = RideStatus.OPEN.name,
                paymentMethod = paymentMethod,
                note = note.trim()
            )
        )
    }

    suspend fun cancelRide(rideId: Long, reason: String = "") {
        val ride = dao.getRideById(rideId) ?: return
        val cleanReason = reason.trim()
        val updatedNote = if (cleanReason.isNotEmpty()) {
            val tag = "[Cancelled: $cleanReason]"
            if (ride.note.isBlank()) tag else "${ride.note.trim()} $tag"
        } else {
            ride.note
        }
        dao.updateRide(ride.copy(status = RideStatus.CANCELLED.name, note = updatedNote))
    }

    suspend fun submitDriverBid(
        ride: RideRequestEntity,
        driver: DriverEntity,
        offeredFarePkr: Int,
        etaMinutes: Int = (2..7).random()
    ) {
        if (driver.isBlocked || !driver.isApproved) return
        val existing = dao.getDriverBidForRide(ride.id, driver.id)
        if (existing != null) {
            dao.insertBid(
                existing.copy(
                    offeredFarePkr = offeredFarePkr,
                    status = BidStatus.PENDING.name,
                    createdAt = System.currentTimeMillis()
                )
            )
        } else {
            dao.insertBid(
                BidEntity(
                    rideId = ride.id,
                    driverId = driver.id,
                    driverName = driver.name,
                    vehicleModel = driver.vehicleModel,
                    vehicleYear = driver.vehicleYear,
                    vehiclePlate = driver.vehiclePlate,
                    vehicleCategory = driver.vehicleCategory,
                    driverRating = driver.rating,
                    driverTrips = driver.tripsCount,
                    avatarKey = driver.avatarKey,
                    offeredFarePkr = offeredFarePkr,
                    etaMinutes = etaMinutes
                )
            )
        }
    }

    suspend fun simulateIncomingBidsForRide(ride: RideRequestEntity, drivers: List<DriverEntity>) {
        val eligible = drivers.filter { it.isApproved && !it.isBlocked }
        if (eligible.isEmpty()) return
        val rideCat = VehicleCategory.fromId(ride.vehicleCategory)
        val matching = eligible.sortedByDescending { rideCat.matchesCategoryId(it.vehicleCategory) }.take(3)
        val step = if (ride.isCityToCity) 150 else 20
        val deltas = listOf(0, step, step * 2)
        matching.forEachIndexed { idx, driver ->
            val minFare = VehicleCategory.fromId(ride.vehicleCategory).minimumFarePkr(ride.isCityToCity)
            val offer = (ride.offeredFarePkr + deltas.getOrElse(idx) { step }).coerceAtLeast(minFare)
            submitDriverBid(
                ride = ride,
                driver = driver,
                offeredFarePkr = offer,
                etaMinutes = 2 + idx * 2
            )
        }
    }

    suspend fun acceptBid(bid: BidEntity) {
        val ride = dao.getRideById(bid.rideId) ?: return
        val driver = dao.getDriverById(bid.driverId)
        val config = dao.getConfigOnce() ?: AppConfigEntity()
        val commission = ((bid.offeredFarePkr * config.commissionPercent) / 100.0).toInt()
        dao.updateBidStatus(bid.id, BidStatus.ACCEPTED.name)
        dao.declineOtherBids(bid.rideId, bid.id)
        dao.updateRide(
            ride.copy(
                status = RideStatus.ACCEPTED.name,
                acceptedDriverId = bid.driverId,
                acceptedDriverName = bid.driverName,
                acceptedDriverPlate = bid.vehiclePlate,
                acceptedDriverModel = bid.vehicleModel,
                acceptedDriverYear = bid.vehicleYear,
                acceptedDriverRating = bid.driverRating,
                acceptedDriverAvatar = bid.avatarKey,
                acceptedDriverPhone = driver?.phone,
                acceptedFarePkr = bid.offeredFarePkr,
                commissionPkr = commission
            )
        )
    }

    suspend fun declineBid(bidId: Long) {
        dao.updateBidStatus(bidId, BidStatus.DECLINED.name)
    }

    suspend fun driverAcceptOfferedFareDirectly(ride: RideRequestEntity, driver: DriverEntity) {
        if (driver.isBlocked || !driver.isApproved) return
        val config = dao.getConfigOnce() ?: AppConfigEntity()
        val commission = ((ride.offeredFarePkr * config.commissionPercent) / 100.0).toInt()
        val bidId = dao.insertBid(
            BidEntity(
                rideId = ride.id,
                driverId = driver.id,
                driverName = driver.name,
                vehicleModel = driver.vehicleModel,
                vehicleYear = driver.vehicleYear,
                vehiclePlate = driver.vehiclePlate,
                vehicleCategory = driver.vehicleCategory,
                driverRating = driver.rating,
                driverTrips = driver.tripsCount,
                avatarKey = driver.avatarKey,
                offeredFarePkr = ride.offeredFarePkr,
                etaMinutes = 3,
                status = BidStatus.ACCEPTED.name
            )
        )
        dao.declineOtherBids(ride.id, bidId)
        dao.updateRide(
            ride.copy(
                status = RideStatus.ACCEPTED.name,
                acceptedDriverId = driver.id,
                acceptedDriverName = driver.name,
                acceptedDriverPlate = driver.vehiclePlate,
                acceptedDriverModel = driver.vehicleModel,
                acceptedDriverYear = driver.vehicleYear,
                acceptedDriverRating = driver.rating,
                acceptedDriverAvatar = driver.avatarKey,
                acceptedDriverPhone = driver.phone,
                acceptedFarePkr = ride.offeredFarePkr,
                commissionPkr = commission
            )
        )
    }

    suspend fun advanceRideStatus(rideId: Long, newStatus: RideStatus) {
        val ride = dao.getRideById(rideId) ?: return
        if (ride.status == RideStatus.COMPLETED.name) return

        if (newStatus == RideStatus.COMPLETED) {
            val config = dao.getConfigOnce() ?: AppConfigEntity()
            val finalFare = ride.acceptedFarePkr ?: ride.offeredFarePkr
            val commission = ((finalFare * config.commissionPercent) / 100.0).toInt()
            dao.updateRide(
                ride.copy(
                    status = RideStatus.COMPLETED.name,
                    acceptedFarePkr = finalFare,
                    commissionPkr = commission
                )
            )
            ride.acceptedDriverId?.let { driverId ->
                val driver = dao.getDriverById(driverId)
                if (driver != null) {
                    val netBalance = driver.walletBalancePkr + finalFare - commission
                    dao.updateDriver(
                        driver.copy(
                            tripsCount = driver.tripsCount + 1,
                            walletBalancePkr = netBalance,
                            totalCommissionPaidPkr = driver.totalCommissionPaidPkr + commission
                        )
                    )
                    val now = System.currentTimeMillis()
                    dao.insertTransactions(
                        listOf(
                            WalletTransactionEntity(
                                driverId = driverId,
                                rideId = ride.id,
                                type = "FARE_EARNED",
                                amountPkr = finalFare,
                                descriptionEn = "${ride.pickupArea} → ${ride.dropoffArea}",
                                descriptionUr = "${ride.pickupAreaUr} ← ${ride.dropoffAreaUr}",
                                timestamp = now
                            ),
                            WalletTransactionEntity(
                                driverId = driverId,
                                rideId = ride.id,
                                type = "COMMISSION_DEDUCTED",
                                amountPkr = -commission,
                                descriptionEn = "Platform commission (${config.commissionPercent}%)",
                                descriptionUr = "پلیٹ فارم کمیشن (${config.commissionPercent}%)",
                                timestamp = now + 500
                            )
                        )
                    )
                }
            }
        } else {
            dao.updateRide(
                ride.copy(
                    status = newStatus.name,
                    arrivedAt = if (newStatus == RideStatus.ARRIVED) System.currentTimeMillis() else ride.arrivedAt
                )
            )
        }
    }

    suspend fun rateRide(rideId: Long, stars: Int) {
        val ride = dao.getRideById(rideId) ?: return
        dao.updateRide(ride.copy(passengerRating = stars.coerceIn(1, 5)))
    }

    suspend fun toggleDriverOnline(driverId: Long, online: Boolean) {
        val driver = dao.getDriverById(driverId) ?: return
        if (driver.isBlocked || !driver.isApproved) {
            dao.setDriverOnline(driverId, false)
        } else {
            dao.setDriverOnline(driverId, online)
        }
    }

    suspend fun topUpDriverWallet(driverId: Long, amountPkr: Int, methodLabel: String) {
        val driver = dao.getDriverById(driverId) ?: return
        dao.updateDriver(driver.copy(walletBalancePkr = driver.walletBalancePkr + amountPkr))
        dao.insertTransaction(
            WalletTransactionEntity(
                driverId = driverId,
                rideId = null,
                type = "TOP_UP",
                amountPkr = amountPkr,
                descriptionEn = "$methodLabel wallet top-up",
                descriptionUr = "$methodLabel والیٹ ٹاپ اپ"
            )
        )
    }

    suspend fun setDriverApproval(driverId: Long, approved: Boolean, blocked: Boolean) {
        dao.setDriverApproval(driverId, approved, blocked)
        if (blocked || !approved) {
            dao.setDriverOnline(driverId, false)
        }
    }

    suspend fun sendRideMessage(
        rideId: Long,
        senderRole: String,
        senderName: String,
        text: String
    ) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        dao.insertMessage(
            RideMessageEntity(
                rideId = rideId,
                senderRole = senderRole,
                senderName = senderName,
                text = clean
            )
        )
    }

    suspend fun registerNewDriver(
        name: String,
        phone: String,
        category: VehicleCategory,
        model: String,
        year: Int,
        plate: String,
        carPhotoBase64: String = ""
    ) {
        dao.insertDriver(
            DriverEntity(
                name = name.trim(),
                phone = if (phone.startsWith("+92")) phone.trim() else "+92 ${phone.trim()}",
                vehicleCategory = category.id,
                vehicleModel = model.trim(),
                vehicleYear = year.coerceIn(1995, 2027),
                vehiclePlate = plate.trim().uppercase(),
                rating = 5.0f,
                tripsCount = 0,
                walletBalancePkr = 1000,
                totalCommissionPaidPkr = 0,
                isOnline = true,
                isApproved = true,
                isBlocked = false,
                avatarKey = if ((name.length % 2) == 0) "avatar_2" else "avatar_1",
                carPhotoBase64 = carPhotoBase64
            )
        )
    }
}
