package com.example.data.firebase

import com.example.data.db.AppConfigEntity
import com.example.data.db.BidEntity
import com.example.data.db.DriverEntity
import com.example.data.db.RideMessageEntity
import com.example.data.db.RideRequestEntity
import com.example.data.db.WalletTransactionEntity
import com.example.model.BidStatus
import com.example.model.RideStatus
import com.example.model.VehicleCategory
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

/**
 * Thread-safe bidirectional mapping between Firestore String doc IDs and Long UI IDs
 * so existing Compose screens and test tags continue working with zero collisions.
 */
class DocIdRegistry {
    private val nextId = AtomicLong(1L)
    private val docToLong = ConcurrentHashMap<String, Long>()
    private val longToDoc = ConcurrentHashMap<Long, String>()

    fun toLong(docId: String): Long {
        if (docId.isBlank()) return 0L
        return docToLong.computeIfAbsent(docId) {
            val id = nextId.getAndIncrement()
            longToDoc[id] = docId
            id
        }
    }

    fun toDocId(longId: Long): String? = longToDoc[longId]
}

class FirestoreSafarRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private val driverIds = DocIdRegistry()
    private val rideIds = DocIdRegistry()
    private val bidIds = DocIdRegistry()
    private val txIds = DocIdRegistry()
    private val msgIds = DocIdRegistry()

    private val driverMetaByDoc = ConcurrentHashMap<String, DriverDoc>()
    private val driverPhoneCache = ConcurrentHashMap<String, String>()
    private val rideMetaByDoc = ConcurrentHashMap<String, RideDoc>()
    private val bidMetaByDoc = ConcurrentHashMap<String, BidDoc>()

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun <T> Flow<T>.handleStreamError(uid: String, op: OperationType, path: String): Flow<T> =
        catch { error ->
            val root = extractRootFirestoreError(error)
            if (auth.currentUser?.uid == uid) {
                handleFirestoreError(root, op, path)
            }
            throw root
        }

    fun observeUserProfile(uid: String): Flow<UserProfileDoc?> {
        if (uid.isBlank()) return flowOf(null)
        val path = "users/$uid"
        return db.collection("users").document(uid)
            .snapshots()
            .map { it.toObject(UserProfileDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .handleStreamError(uid, OperationType.GET, path)
    }

    fun observeGlobalConfig(uid: String): Flow<AppConfigDoc?> {
        if (uid.isBlank()) return flowOf(null)
        val path = "config/global"
        return db.collection("config").document("global")
            .snapshots()
            .map { it.toObject(AppConfigDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { error ->
                val root = extractRootFirestoreError(error)
                if (auth.currentUser?.uid == uid) {
                    handleFirestoreError(root, OperationType.GET, path)
                }
                emit(null)
            }
    }

    fun observeConfig(uid: String): Flow<AppConfigEntity> =
        combine(observeUserProfile(uid), observeGlobalConfig(uid)) { user, global ->
            toAppConfigEntity(user, global)
        }

    fun observeDrivers(uid: String, isAdmin: Boolean): Flow<List<DriverEntity>> {
        if (uid.isBlank()) return flowOf(emptyList())
        val baseFlow: Flow<List<DriverDoc>> = if (isAdmin) {
            db.collection("drivers")
                .snapshots()
                .map { snap -> snap.toObjects(DriverDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamError(uid, OperationType.LIST, "drivers")
        } else {
            val approvedFlow = db.collection("drivers")
                .whereEqualTo("approved", true)
                .snapshots()
                .map { snap -> snap.toObjects(DriverDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamError(uid, OperationType.LIST, "drivers?approved=true")
            val ownedFlow = db.collection("drivers")
                .whereEqualTo("ownerUid", uid)
                .snapshots()
                .map { snap -> snap.toObjects(DriverDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamError(uid, OperationType.LIST, "drivers?ownerUid=$uid")
            combine(approvedFlow, ownedFlow) { approved, owned ->
                (approved + owned).distinctBy { it.id }
            }
        }
        return baseFlow.map { docs ->
            docs.sortedByDescending { it.rating }.map { doc ->
                driverMetaByDoc[doc.id] = doc
                val phone = driverPhoneCache[doc.id] ?: ""
                doc.toEntity(numericId = driverIds.toLong(doc.id), phone = phone)
            }
        }
    }

    fun observeRides(uid: String, isAdmin: Boolean): Flow<List<RideRequestEntity>> {
        if (uid.isBlank()) return flowOf(emptyList())
        val baseFlow: Flow<List<RideDoc>> = if (isAdmin) {
            db.collection("rides")
                .snapshots()
                .map { snap -> snap.toObjects(RideDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamError(uid, OperationType.LIST, "rides")
        } else {
            val mineFlow = db.collection("rides")
                .whereEqualTo("passengerUid", uid)
                .snapshots()
                .map { snap -> snap.toObjects(RideDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamError(uid, OperationType.LIST, "rides?passengerUid=$uid")
            val openFlow = db.collection("rides")
                .whereEqualTo("status", RideStatus.OPEN.name)
                .snapshots()
                .map { snap -> snap.toObjects(RideDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamError(uid, OperationType.LIST, "rides?status=OPEN")
            val assignedFlow = db.collection("rides")
                .whereEqualTo("acceptedDriverUid", uid)
                .snapshots()
                .map { snap -> snap.toObjects(RideDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamError(uid, OperationType.LIST, "rides?acceptedDriverUid=$uid")
            combine(mineFlow, openFlow, assignedFlow) { mine, open, assigned ->
                (mine + open + assigned).distinctBy { it.id }
            }
        }
        return baseFlow.map { docs ->
            docs.sortedByDescending { it.createdAt.toEpochMillis() }.map { doc ->
                rideMetaByDoc[doc.id] = doc
                val drvLongId = doc.acceptedDriverId?.takeIf { it.isNotBlank() }?.let { driverIds.toLong(it) }
                doc.toEntity(numericId = rideIds.toLong(doc.id), driverNumericId = drvLongId)
            }
        }
    }

    fun observeBids(uid: String, isAdmin: Boolean): Flow<List<BidEntity>> {
        if (uid.isBlank()) return flowOf(emptyList())
        val baseFlow: Flow<List<BidDoc>> = if (isAdmin) {
            db.collection("bids")
                .snapshots()
                .map { snap -> snap.toObjects(BidDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamError(uid, OperationType.LIST, "bids")
        } else {
            val passengerFlow = db.collection("bids")
                .whereEqualTo("passengerUid", uid)
                .snapshots()
                .map { snap -> snap.toObjects(BidDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamError(uid, OperationType.LIST, "bids?passengerUid=$uid")
            val driverFlow = db.collection("bids")
                .whereEqualTo("driverUid", uid)
                .snapshots()
                .map { snap -> snap.toObjects(BidDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamError(uid, OperationType.LIST, "bids?driverUid=$uid")
            combine(passengerFlow, driverFlow) { p, d ->
                (p + d).distinctBy { it.id }
            }
        }
        return baseFlow.map { docs ->
            docs.sortedByDescending { it.createdAt.toEpochMillis() }.map { doc ->
                bidMetaByDoc[doc.id] = doc
                doc.toEntity(
                    numericId = bidIds.toLong(doc.id),
                    rideNumericId = rideIds.toLong(doc.rideId),
                    driverNumericId = driverIds.toLong(doc.driverId)
                )
            }
        }
    }

    fun observeMessages(uid: String, isAdmin: Boolean): Flow<List<RideMessageEntity>> {
        if (uid.isBlank()) return flowOf(emptyList())
        val baseFlow: Flow<List<RideMessageDoc>> = if (isAdmin) {
            db.collection("ride_messages")
                .snapshots()
                .map { snap -> snap.toObjects(RideMessageDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamError(uid, OperationType.LIST, "ride_messages")
        } else {
            val passengerFlow = db.collection("ride_messages")
                .whereEqualTo("passengerUid", uid)
                .snapshots()
                .map { snap -> snap.toObjects(RideMessageDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamError(uid, OperationType.LIST, "ride_messages?passengerUid=$uid")
            val driverFlow = db.collection("ride_messages")
                .whereEqualTo("driverUid", uid)
                .snapshots()
                .map { snap -> snap.toObjects(RideMessageDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamError(uid, OperationType.LIST, "ride_messages?driverUid=$uid")
            combine(passengerFlow, driverFlow) { p, d ->
                (p + d).distinctBy { it.id }
            }
        }
        return baseFlow.map { docs ->
            docs.sortedBy { it.createdAt.toEpochMillis() }.map { doc ->
                doc.toEntity(
                    numericId = msgIds.toLong(doc.id),
                    rideNumericId = rideIds.toLong(doc.rideId)
                )
            }
        }
    }

    fun observeTransactions(uid: String): Flow<List<WalletTransactionEntity>> {
        if (uid.isBlank()) return flowOf(emptyList())
        val path = "users/$uid/wallet_transactions"
        return db.collection("users").document(uid)
            .collection("wallet_transactions")
            .snapshots()
            .map { snap ->
                snap.toObjects(WalletTransactionDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt.toEpochMillis() }
                    .map { doc ->
                        doc.toEntity(
                            numericId = txIds.toLong(doc.id),
                            driverNumericId = driverIds.toLong(doc.driverId),
                            rideNumericId = doc.rideId?.takeIf { it.isNotBlank() }?.let { rideIds.toLong(it) }
                        )
                    }
            }
            .handleStreamError(uid, OperationType.LIST, path)
    }

    suspend fun ensureUserAndSeeded(
        uid: String,
        displayName: String,
        email: String,
        isAdmin: Boolean
    ): Result<Unit> {
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid) { "Active session UID mismatch" }
            val userRef = db.collection("users").document(uid)
            val userSnap = userRef.get().await()
            val safeName = displayName.trim().ifBlank { "SafarPK User" }.take(80)
            if (!userSnap.exists()) {
                val payload = mapOf<String, Any?>(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to email.trim().take(120).takeIf { it.isNotEmpty() },
                    "activeRole" to "PASSENGER",
                    "activeLanguage" to "en",
                    "darkMode" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                userRef.set(payload).await()
            }

            // Ensure global config exists when admin signs in
            if (isAdmin) {
                val configRef = db.collection("config").document("global")
                if (!configRef.get().await().exists()) {
                    configRef.set(
                        mapOf(
                            "commissionPercent" to 10L,
                            "updatedBy" to uid,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            // Load owned driver private contacts into cache and seed starter fleet if user has none
            val ownedDrivers = db.collection("drivers")
                .whereEqualTo("ownerUid", uid)
                .get()
                .await()

            if (ownedDrivers.isEmpty) {
                seedStarterDriversForUser(uid)
            } else {
                ownedDrivers.documents.forEach { doc ->
                    runCatching {
                        val contact = doc.reference.collection("private").document("contact").get().await()
                        contact.getString("phone")?.let { driverPhoneCache[doc.id] = it }
                    }
                }
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid")
            Result.failure(e)
        }
    }

    private suspend fun seedStarterDriversForUser(uid: String) {
        data class SeedDriver(
            val idSuffix: String,
            val name: String,
            val phone: String,
            val cat: VehicleCategory,
            val model: String,
            val year: Long,
            val plate: String,
            val rating: Double,
            val trips: Long,
            val wallet: Long,
            val commPaid: Long,
            val online: Boolean,
            val approved: Boolean,
            val avatar: String
        )

        val seeds = listOf(
            SeedDriver("tariq", "Tariq Khan", "+92 301 5542198", VehicleCategory.AC_RIDE, "Toyota Corolla GLi (White)", 2021, "PEW-4821", 4.9, 412, 3250, 4800, true, true, "avatar_1"),
            SeedDriver("bilal", "Bilal Afridi", "+92 333 9128374", VehicleCategory.COMFORT, "Honda City 1.5 Aspire (Silver)", 2022, "KPK-9024", 4.8, 289, 2480, 3150, true, true, "avatar_2"),
            SeedDriver("salman", "Salman Bangash", "+92 302 8814490", VehicleCategory.CITY_TO_CITY, "Toyota Corolla Altis Grande", 2023, "ICT-4109", 4.9, 214, 4900, 5400, true, true, "avatar_1"),
            SeedDriver("kamran", "Kamran Shah", "+92 315 7710922", VehicleCategory.RICKSHAW, "Sazgar CNG Auto Rickshaw", 2020, "PRK-3105", 4.7, 634, 1140, 1920, true, true, "avatar_1"),
            SeedDriver("usman", "Usman Yousafzai", "+92 345 6623109", VehicleCategory.MOTO, "Honda CG 125 (Red)", 2022, "PMB-7742", 4.8, 528, 860, 1240, true, true, "avatar_2"),
            SeedDriver("hamza", "Hamza Gul", "+92 300 4481023", VehicleCategory.PREMIUM_COMFORT, "Toyota Fortuner Sigma (Black)", 2024, "ICT-8840", 4.95, 198, 6400, 7100, true, true, "avatar_1"),
            SeedDriver("asif", "Asif Mahmood", "+92 321 9034412", VehicleCategory.ECONOMY, "Suzuki Alto VXL (White)", 2023, "PEW-1169", 4.5, 67, 450, 320, false, false, "avatar_2")
        )

        val shortUid = uid.take(12).replace(Regex("[^a-zA-Z0-9]"), "")
        seeds.forEach { s ->
            val docId = "drv_${shortUid}_${s.idSuffix}"
            val docRef = db.collection("drivers").document(docId)
            docRef.set(
                mapOf(
                    "ownerUid" to uid,
                    "name" to s.name,
                    "vehicleCategory" to s.cat.id,
                    "vehicleModel" to s.model,
                    "vehicleYear" to s.year,
                    "vehiclePlate" to s.plate,
                    "rating" to s.rating,
                    "tripsCount" to s.trips,
                    "walletBalancePkr" to s.wallet,
                    "totalCommissionPaidPkr" to s.commPaid,
                    "online" to s.online,
                    "approved" to s.approved,
                    "blocked" to false,
                    "avatarKey" to s.avatar,
                    "city" to "Peshawar",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            docRef.collection("private").document("contact").set(
                mapOf(
                    "ownerUid" to uid,
                    "phone" to s.phone,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            driverPhoneCache[docId] = s.phone
        }
    }

    suspend fun updateUserPreference(
        language: String? = null,
        darkMode: Boolean? = null,
        activeRole: String? = null,
        phone: String? = null
    ): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            language?.takeIf { it == "en" || it == "ur" }?.let { updates["activeLanguage"] = it }
            darkMode?.let { updates["darkMode"] = it }
            activeRole?.takeIf { it in listOf("PASSENGER", "DRIVER", "ADMIN") }?.let { updates["activeRole"] = it }
            phone?.trim()?.take(24)?.takeIf { it.isNotEmpty() }?.let { updates["phone"] = it }
            db.document(path).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setCommissionPercent(percent: Int): Result<Unit> {
        val path = "config/global"
        return try {
            val uid = requireUserId()
            val safe = percent.coerceIn(1, 35).toLong()
            val ref = db.document(path)
            if (ref.get().await().exists()) {
                ref.update(
                    mapOf(
                        "commissionPercent" to safe,
                        "updatedBy" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "commissionPercent" to safe,
                        "updatedBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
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
    ): Result<String> {
        var path = "rides"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("rides").document()
            path = docRef.path
            val payload = mapOf<String, Any?>(
                "passengerUid" to uid,
                "passengerName" to passengerName.trim().ifBlank { "Passenger" }.take(80),
                "passengerPhone" to passengerPhone.trim().take(24).takeIf { it.isNotEmpty() },
                "pickupArea" to pickupEn.trim().take(100),
                "dropoffArea" to dropoffEn.trim().take(100),
                "pickupAreaUr" to pickupUr.trim().take(100),
                "dropoffAreaUr" to dropoffUr.trim().take(100),
                "distanceKm" to distanceKm.coerceIn(0.0, 3000.0),
                "cityToCity" to isCityToCity,
                "vehicleCategory" to category.id,
                "offeredFarePkr" to offeredFarePkr.coerceIn(20, 500000).toLong(),
                "recommendedFarePkr" to recommendedFarePkr.coerceIn(20, 500000).toLong(),
                "status" to RideStatus.OPEN.name,
                "commissionPkr" to 0L,
                "paymentMethod" to paymentMethod.takeIf { it in listOf("CASH", "EASYPAISA", "JAZZCASH") }.orEmpty().ifBlank { "CASH" },
                "note" to note.trim().take(400),
                "passengerRating" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun cancelRide(rideLongId: Long, reason: String = ""): Result<Unit> {
        val docId = rideIds.toDocId(rideLongId) ?: return Result.failure(IllegalArgumentException("Ride not found"))
        val path = "rides/$docId"
        return try {
            requireUserId()
            val ride = rideMetaByDoc[docId]
            val cleanReason = reason.trim()
            val baseNote = ride?.note.orEmpty()
            val updatedNote = if (cleanReason.isNotEmpty()) {
                val tag = "[Cancelled: $cleanReason]"
                if (baseNote.isBlank()) tag else "${baseNote.trim()} $tag"
            } else {
                baseNote
            }.take(400)
            db.document(path).update(
                mapOf(
                    "status" to RideStatus.CANCELLED.name,
                    "note" to updatedNote,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitDriverBid(
        ride: RideRequestEntity,
        driver: DriverEntity,
        offeredFarePkr: Int,
        etaMinutes: Int = (2..7).random()
    ): Result<Unit> {
        if (driver.isBlocked || !driver.isApproved) return Result.success(Unit)
        val rideDocId = rideIds.toDocId(ride.id) ?: return Result.failure(IllegalArgumentException("Ride not found"))
        val driverDocId = driverIds.toDocId(driver.id) ?: return Result.failure(IllegalArgumentException("Driver not found"))
        val rideMeta = rideMetaByDoc[rideDocId] ?: return Result.failure(IllegalStateException("Ride metadata missing"))
        var path = "bids"
        return try {
            val uid = requireUserId()
            val existing = bidMetaByDoc.values.firstOrNull {
                it.rideId == rideDocId && it.driverId == driverDocId && it.driverUid == uid
            }
            if (existing != null) {
                path = "bids/${existing.id}"
                db.document(path).update(
                    mapOf(
                        "offeredFarePkr" to offeredFarePkr.coerceIn(20, 500000).toLong(),
                        "etaMinutes" to etaMinutes.coerceIn(1, 180).toLong(),
                        "status" to BidStatus.PENDING.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val docRef = db.collection("bids").document()
                path = docRef.path
                docRef.set(
                    mapOf(
                        "rideId" to rideDocId,
                        "passengerUid" to rideMeta.passengerUid,
                        "driverUid" to uid,
                        "driverId" to driverDocId,
                        "driverName" to driver.name.take(80),
                        "vehicleModel" to driver.vehicleModel.take(100),
                        "vehicleYear" to driver.vehicleYear.coerceIn(1990, 2030).toLong(),
                        "vehiclePlate" to driver.vehiclePlate.take(24),
                        "vehicleCategory" to driver.vehicleCategory,
                        "driverRating" to driver.rating.toDouble().coerceIn(0.0, 5.0),
                        "driverTrips" to driver.tripsCount.coerceAtLeast(0).toLong(),
                        "avatarKey" to driver.avatarKey.take(40),
                        "offeredFarePkr" to offeredFarePkr.coerceIn(20, 500000).toLong(),
                        "etaMinutes" to etaMinutes.coerceIn(1, 180).toLong(),
                        "status" to BidStatus.PENDING.name,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun simulateIncomingBidsForRide(
        ride: RideRequestEntity,
        drivers: List<DriverEntity>
    ): Result<Unit> {
        val eligible = drivers.filter { it.isApproved && !it.isBlocked }
        if (eligible.isEmpty()) return Result.success(Unit)
        val matching = eligible.sortedByDescending { it.vehicleCategory == ride.vehicleCategory }.take(3)
        val step = if (ride.isCityToCity) 150 else 20
        val deltas = listOf(0, step, step * 2)
        matching.forEachIndexed { idx, driver ->
            val offer = (ride.offeredFarePkr + deltas.getOrElse(idx) { step }).coerceAtLeast(50)
            submitDriverBid(ride, driver, offer, etaMinutes = 2 + idx * 2)
        }
        return Result.success(Unit)
    }

    suspend fun acceptBid(bid: BidEntity, commissionPercent: Int): Result<Unit> {
        val bidDocId = bidIds.toDocId(bid.id) ?: return Result.failure(IllegalArgumentException("Bid not found"))
        val bidMeta = bidMetaByDoc[bidDocId] ?: return Result.failure(IllegalStateException("Bid metadata missing"))
        val path = "rides/${bidMeta.rideId}"
        return try {
            val uid = requireUserId()
            val commission = ((bid.offeredFarePkr * commissionPercent) / 100.0).toInt().coerceAtLeast(0).toLong()
            val drvPhone = resolveDriverPhone(bidMeta.driverId, uid)

            // Mark chosen bid accepted and decline competing bids
            db.collection("bids").document(bidDocId).update(
                mapOf("status" to BidStatus.ACCEPTED.name, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            bidMetaByDoc.values.filter { it.rideId == bidMeta.rideId && it.id != bidDocId }.forEach { other ->
                runCatching {
                    db.collection("bids").document(other.id).update(
                        mapOf("status" to BidStatus.DECLINED.name, "updatedAt" to FieldValue.serverTimestamp())
                    ).await()
                }
            }

            val rideUpdates = mutableMapOf<String, Any?>(
                "status" to RideStatus.ACCEPTED.name,
                "acceptedDriverUid" to bidMeta.driverUid,
                "acceptedDriverId" to bidMeta.driverId,
                "acceptedDriverName" to bid.driverName.take(80),
                "acceptedDriverPlate" to bid.vehiclePlate.take(24),
                "acceptedDriverModel" to bid.vehicleModel.take(100),
                "acceptedDriverYear" to bid.vehicleYear.coerceIn(1990, 2030).toLong(),
                "acceptedDriverRating" to bid.driverRating.toDouble().coerceIn(0.0, 5.0),
                "acceptedDriverAvatar" to bid.avatarKey.take(40),
                "acceptedDriverPhone" to drvPhone?.take(24),
                "acceptedFarePkr" to bid.offeredFarePkr.coerceIn(20, 500000).toLong(),
                "commissionPkr" to commission,
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            db.document(path).update(rideUpdates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private suspend fun resolveDriverPhone(driverDocId: String, currentUid: String): String? {
        driverPhoneCache[driverDocId]?.takeIf { it.isNotBlank() }?.let { return it }
        val meta = driverMetaByDoc[driverDocId]
        if (meta?.ownerUid == currentUid) {
            return runCatching {
                val snap = db.collection("drivers").document(driverDocId)
                    .collection("private").document("contact").get().await()
                snap.getString("phone")?.also { driverPhoneCache[driverDocId] = it }
            }.getOrNull()
        }
        return null
    }

    suspend fun declineBid(bidLongId: Long): Result<Unit> {
        val docId = bidIds.toDocId(bidLongId) ?: return Result.failure(IllegalArgumentException("Bid not found"))
        val path = "bids/$docId"
        return try {
            requireUserId()
            db.document(path).update(
                mapOf("status" to BidStatus.DECLINED.name, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun driverAcceptOfferedFareDirectly(
        ride: RideRequestEntity,
        driver: DriverEntity,
        commissionPercent: Int
    ): Result<Unit> {
        if (driver.isBlocked || !driver.isApproved) return Result.success(Unit)
        val rideDocId = rideIds.toDocId(ride.id) ?: return Result.failure(IllegalArgumentException("Ride not found"))
        val driverDocId = driverIds.toDocId(driver.id) ?: return Result.failure(IllegalArgumentException("Driver not found"))
        val rideMeta = rideMetaByDoc[rideDocId] ?: return Result.failure(IllegalStateException("Ride metadata missing"))
        val path = "rides/$rideDocId"
        return try {
            val uid = requireUserId()
            val commission = ((ride.offeredFarePkr * commissionPercent) / 100.0).toInt().coerceAtLeast(0).toLong()
            val phone = resolveDriverPhone(driverDocId, uid) ?: driver.phone.takeIf { it.isNotBlank() }

            val bidRef = db.collection("bids").document()
            bidRef.set(
                mapOf(
                    "rideId" to rideDocId,
                    "passengerUid" to rideMeta.passengerUid,
                    "driverUid" to uid,
                    "driverId" to driverDocId,
                    "driverName" to driver.name.take(80),
                    "vehicleModel" to driver.vehicleModel.take(100),
                    "vehicleYear" to driver.vehicleYear.coerceIn(1990, 2030).toLong(),
                    "vehiclePlate" to driver.vehiclePlate.take(24),
                    "vehicleCategory" to driver.vehicleCategory,
                    "driverRating" to driver.rating.toDouble().coerceIn(0.0, 5.0),
                    "driverTrips" to driver.tripsCount.coerceAtLeast(0).toLong(),
                    "avatarKey" to driver.avatarKey.take(40),
                    "offeredFarePkr" to ride.offeredFarePkr.coerceIn(20, 500000).toLong(),
                    "etaMinutes" to 3L,
                    "status" to BidStatus.ACCEPTED.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val updates = mapOf<String, Any?>(
                "status" to RideStatus.ACCEPTED.name,
                "acceptedDriverUid" to uid,
                "acceptedDriverId" to driverDocId,
                "acceptedDriverName" to driver.name.take(80),
                "acceptedDriverPlate" to driver.vehiclePlate.take(24),
                "acceptedDriverModel" to driver.vehicleModel.take(100),
                "acceptedDriverYear" to driver.vehicleYear.coerceIn(1990, 2030).toLong(),
                "acceptedDriverRating" to driver.rating.toDouble().coerceIn(0.0, 5.0),
                "acceptedDriverAvatar" to driver.avatarKey.take(40),
                "acceptedDriverPhone" to phone?.take(24),
                "acceptedFarePkr" to ride.offeredFarePkr.coerceIn(20, 500000).toLong(),
                "commissionPkr" to commission,
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            db.document(path).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun advanceRideStatus(
        rideLongId: Long,
        newStatus: RideStatus,
        commissionPercent: Int
    ): Result<Unit> {
        val docId = rideIds.toDocId(rideLongId) ?: return Result.failure(IllegalArgumentException("Ride not found"))
        val ride = rideMetaByDoc[docId] ?: return Result.failure(IllegalStateException("Ride metadata missing"))
        if (ride.status == RideStatus.COMPLETED.name) return Result.success(Unit)
        val path = "rides/$docId"
        return try {
            val uid = requireUserId()
            if (newStatus == RideStatus.COMPLETED) {
                val finalFare = (ride.acceptedFarePkr ?: ride.offeredFarePkr).coerceIn(20L, 500000L)
                val commission = ((finalFare * commissionPercent) / 100.0).toLong().coerceAtLeast(0L)
                db.document(path).update(
                    mapOf(
                        "status" to RideStatus.COMPLETED.name,
                        "acceptedFarePkr" to finalFare,
                        "commissionPkr" to commission,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()

                val drvDocId = ride.acceptedDriverId
                val drvMeta = drvDocId?.let { driverMetaByDoc[it] }
                if (drvDocId != null && drvMeta != null && drvMeta.ownerUid == uid) {
                    val netBalance = drvMeta.walletBalancePkr + finalFare - commission
                    db.collection("drivers").document(drvDocId).update(
                        mapOf(
                            "tripsCount" to (drvMeta.tripsCount + 1L),
                            "walletBalancePkr" to netBalance,
                            "totalCommissionPaidPkr" to (drvMeta.totalCommissionPaidPkr + commission),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                    val txCol = db.collection("users").document(uid).collection("wallet_transactions")
                    txCol.document().set(
                        mapOf(
                            "driverId" to drvDocId,
                            "rideId" to docId,
                            "type" to "FARE_EARNED",
                            "amountPkr" to finalFare,
                            "descriptionEn" to "${ride.pickupArea} → ${ride.dropoffArea}".take(160),
                            "descriptionUr" to "${ride.pickupAreaUr} ← ${ride.dropoffAreaUr}".take(160),
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                    txCol.document().set(
                        mapOf(
                            "driverId" to drvDocId,
                            "rideId" to docId,
                            "type" to "COMMISSION_DEDUCTED",
                            "amountPkr" to -commission,
                            "descriptionEn" to "Platform commission ($commissionPercent%)",
                            "descriptionUr" to "پلیٹ فارم کمیشن ($commissionPercent%)",
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            } else {
                db.document(path).update(
                    mapOf(
                        "status" to newStatus.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun rateRide(rideLongId: Long, stars: Int): Result<Unit> {
        val docId = rideIds.toDocId(rideLongId) ?: return Result.failure(IllegalArgumentException("Ride not found"))
        val path = "rides/$docId"
        return try {
            requireUserId()
            db.document(path).update(
                mapOf(
                    "passengerRating" to stars.coerceIn(1, 5).toLong(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleDriverOnline(driverLongId: Long, online: Boolean): Result<Unit> {
        val docId = driverIds.toDocId(driverLongId) ?: return Result.failure(IllegalArgumentException("Driver not found"))
        val meta = driverMetaByDoc[docId]
        val safeOnline = if (meta == null || meta.blocked || !meta.approved) false else online
        val path = "drivers/$docId"
        return try {
            requireUserId()
            db.document(path).update(
                mapOf("online" to safeOnline, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun topUpDriverWallet(
        driverLongId: Long,
        amountPkr: Int,
        methodLabel: String
    ): Result<Unit> {
        val docId = driverIds.toDocId(driverLongId) ?: return Result.failure(IllegalArgumentException("Driver not found"))
        val meta = driverMetaByDoc[docId] ?: return Result.failure(IllegalStateException("Driver metadata missing"))
        val path = "drivers/$docId"
        return try {
            val uid = requireUserId()
            val safeAmount = amountPkr.coerceIn(100, 500000).toLong()
            db.document(path).update(
                mapOf(
                    "walletBalancePkr" to (meta.walletBalancePkr + safeAmount),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("users").document(uid).collection("wallet_transactions").document().set(
                mapOf(
                    "driverId" to docId,
                    "type" to "TOP_UP",
                    "amountPkr" to safeAmount,
                    "descriptionEn" to "$methodLabel wallet top-up".take(160),
                    "descriptionUr" to "$methodLabel والیٹ ٹاپ اپ".take(160),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setDriverApproval(
        driverLongId: Long,
        approved: Boolean,
        blocked: Boolean
    ): Result<Unit> {
        val docId = driverIds.toDocId(driverLongId) ?: return Result.failure(IllegalArgumentException("Driver not found"))
        val path = "drivers/$docId"
        return try {
            requireUserId()
            val updates = mutableMapOf<String, Any>(
                "approved" to approved,
                "blocked" to blocked,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (blocked || !approved) updates["online"] = false
            db.document(path).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendRideMessage(
        rideLongId: Long,
        senderRole: String,
        senderName: String,
        text: String
    ): Result<Unit> {
        val clean = text.trim()
        if (clean.isEmpty()) return Result.success(Unit)
        val rideDocId = rideIds.toDocId(rideLongId) ?: return Result.failure(IllegalArgumentException("Ride not found"))
        val rideMeta = rideMetaByDoc[rideDocId] ?: return Result.failure(IllegalStateException("Ride metadata missing"))
        var path = "ride_messages"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("ride_messages").document()
            path = docRef.path
            val safeDriverUid = rideMeta.acceptedDriverUid?.takeIf { it.isNotBlank() } ?: uid
            docRef.set(
                mapOf(
                    "rideId" to rideDocId,
                    "passengerUid" to rideMeta.passengerUid,
                    "driverUid" to safeDriverUid,
                    "senderUid" to uid,
                    "senderRole" to if (senderRole == "DRIVER") "DRIVER" else "PASSENGER",
                    "senderName" to senderName.trim().ifBlank { "User" }.take(80),
                    "text" to clean.take(500),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun registerNewDriver(
        name: String,
        phone: String,
        category: VehicleCategory,
        model: String,
        year: Int,
        plate: String
    ): Result<Unit> {
        var path = "drivers"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("drivers").document()
            path = docRef.path
            val cleanName = name.trim().take(80)
            val cleanPhone = (if (phone.trim().startsWith("+92")) phone.trim() else "+92 ${phone.trim()}").take(24)
            docRef.set(
                mapOf(
                    "ownerUid" to uid,
                    "name" to cleanName,
                    "vehicleCategory" to category.id,
                    "vehicleModel" to model.trim().take(100),
                    "vehicleYear" to year.coerceIn(1995, 2027).toLong(),
                    "vehiclePlate" to plate.trim().uppercase().take(24),
                    "rating" to 5.0,
                    "tripsCount" to 0L,
                    "walletBalancePkr" to 1000L,
                    "totalCommissionPaidPkr" to 0L,
                    "online" to true,
                    "approved" to true,
                    "blocked" to false,
                    "avatarKey" to if ((cleanName.length % 2) == 0) "avatar_2" else "avatar_1",
                    "city" to "Peshawar",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            docRef.collection("private").document("contact").set(
                mapOf(
                    "ownerUid" to uid,
                    "phone" to cleanPhone,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            driverPhoneCache[docRef.id] = cleanPhone
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }
}
