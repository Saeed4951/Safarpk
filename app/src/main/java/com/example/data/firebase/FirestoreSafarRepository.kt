package com.example.data.firebase

import com.example.data.db.AppConfigEntity
import com.example.data.db.BidEntity
import com.example.data.db.DriverEntity
import com.example.data.db.RideMessageEntity
import com.example.data.db.RideRequestEntity
import com.example.data.db.RIDE_VOICE_MESSAGE_PREFIX
import com.example.data.db.WalletTransactionEntity
import com.example.model.BidStatus
import com.example.model.DriverCommissionRules
import com.example.model.PeshawarData
import com.example.model.RideStatus
import com.example.model.VehicleCategory
import com.example.model.formatPkPhone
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

private fun defaultBaseFaresPkr(): Map<String, Long> = mapOf(
    "ECONOMY" to 200L,
    "ECONOMY_CAR" to 200L,
    "AC_RIDE" to 280L,
    "CITY_TO_CITY" to 1200L,
    "RICKSHAW" to 120L,
    "MOTO" to 100L
)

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

    suspend fun verifyOfficePin(pin: String): Boolean {
        require(pin.length == 6 && pin.all(Char::isDigit)) { "Office PIN must be six digits" }
        val snapshot = db.collection("config").document("admin_security").get().await()
        val officePin = snapshot.getString("officePin")
            ?: throw IllegalStateException("Office PIN is not configured in config/admin_security")
        return officePin == pin
    }

    suspend fun updateUserProfile(displayName: String, phone: String): Result<Unit> {
        val uid = requireUserId()
        val path = "users/$uid"
        return try {
            db.document(path).update(
                mapOf(
                    "displayName" to displayName.trim().take(80),
                    "phone" to phone.trim().take(24),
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

    suspend fun updateBaseFare(category: String, amountPkr: Int): Result<Unit> {
        val minimumFare = when (category) {
            "ECONOMY" -> 150
            "ECONOMY_CAR" -> 200
            "AC_RIDE" -> 280
            "CITY_TO_CITY" -> 500
            "RICKSHAW" -> 120
            "MOTO" -> 100
            else -> return Result.failure(IllegalArgumentException("Invalid fare category"))
        }
        if (amountPkr !in minimumFare..100_000) {
            return Result.failure(IllegalArgumentException("Fare is outside the allowed range"))
        }
        val path = "config/global"
        return try {
            val uid = requireUserId()
            val userRole = db.collection("users").document(uid).get().await().getString("role")
            check(userRole == "super_admin") { "Only super admins can update fares" }
            val configRef = db.document(path)
            val snapshot = configRef.get().await()
            val existing = snapshot.get("baseFaresPkr") as? Map<*, *>
            val baseFares = defaultBaseFaresPkr().mapValues { (key, defaultValue) ->
                (existing?.get(key) as? Number)?.toLong() ?: defaultValue
            }.toMutableMap()
            baseFares[category] = amountPkr.toLong()
            if (snapshot.exists()) {
                configRef.update(
                    mapOf(
                        "baseFaresPkr" to baseFares,
                        "updatedBy" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                configRef.set(
                    mapOf(
                        "commissionPercent" to 10L,
                        "baseFaresPkr" to baseFares,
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
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observePassengerRideCount(uid: String): Flow<Int> {
        if (uid.isBlank()) return flowOf(0)
        return db.collection("rides")
            .whereEqualTo("passengerUid", uid)
            .limit(1000L)
            .snapshots()
            .map { it.size() }
            .handleStreamError(uid, OperationType.LIST, "rides?passengerUid=$uid")
    }

    suspend fun setUserRole(targetUid: String, role: String): Result<Unit> {
        if (role !in setOf("customer", "driver", "office_staff", "super_admin")) {
            return Result.failure(IllegalArgumentException("Invalid user role"))
        }
        if (targetUid.isBlank()) return Result.failure(IllegalArgumentException("User ID missing"))
        val path = "users/$targetUid"
        return try {
            val uid = requireUserId()
            val actorRole = db.collection("users").document(uid).get().await().getString("role")
            check(actorRole == "super_admin") { "Only super admins can manage staff roles" }
            db.document(path).update(
                mapOf(
                    "role" to role,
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
                .limit(150L)
                .snapshots()
                .map { snap -> snap.toObjects(DriverDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamError(uid, OperationType.LIST, "drivers")
        } else {
            val approvedFlow = db.collection("drivers")
                .whereEqualTo("approved", true)
                .limit(120L)
                .snapshots()
                .map { snap -> snap.toObjects(DriverDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamError(uid, OperationType.LIST, "drivers?approved=true")
            val ownedFlow = db.collection("drivers")
                .whereEqualTo("ownerUid", uid)
                .limit(15L)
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

    fun observeOwnedDrivers(uid: String): Flow<List<DriverEntity>> {
        if (uid.isBlank()) return flowOf(emptyList())
        return db.collection("drivers")
            .whereEqualTo("ownerUid", uid)
            .limit(15L)
            .snapshots()
            .map { snap ->
                snap.toObjects(DriverDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.rating }
                    .map { doc ->
                        driverMetaByDoc[doc.id] = doc
                        doc.toEntity(
                            numericId = driverIds.toLong(doc.id),
                            phone = driverPhoneCache[doc.id] ?: ""
                        )
                    }
            }
            .handleStreamError(uid, OperationType.LIST, "drivers?ownerUid=$uid")
    }

    fun observeRides(uid: String, isAdmin: Boolean): Flow<List<RideRequestEntity>> {
        if (uid.isBlank()) return flowOf(emptyList())
        val baseFlow: Flow<List<RideDoc>> = if (isAdmin) {
            db.collection("rides")
                .limit(120L)
                .snapshots()
                .map { snap -> snap.toObjects(RideDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamError(uid, OperationType.LIST, "rides")
        } else {
            val mineFlow = db.collection("rides")
                .whereEqualTo("passengerUid", uid)
                .limit(40L)
                .snapshots()
                .map { snap -> snap.toObjects(RideDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamError(uid, OperationType.LIST, "rides?passengerUid=$uid")
            val openFlow = db.collection("rides")
                .whereEqualTo("status", RideStatus.OPEN.name)
                .limit(60L)
                .snapshots()
                .map { snap -> snap.toObjects(RideDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamError(uid, OperationType.LIST, "rides?status=OPEN")
            val assignedFlow = db.collection("rides")
                .whereEqualTo("acceptedDriverUid", uid)
                .limit(40L)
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
                .limit(120L)
                .snapshots()
                .map { snap -> snap.toObjects(BidDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamError(uid, OperationType.LIST, "bids")
        } else {
            val passengerFlow = db.collection("bids")
                .whereEqualTo("passengerUid", uid)
                .limit(50L)
                .snapshots()
                .map { snap -> snap.toObjects(BidDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamError(uid, OperationType.LIST, "bids?passengerUid=$uid")
            val driverFlow = db.collection("bids")
                .whereEqualTo("driverUid", uid)
                .limit(50L)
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
                .limit(100L)
                .snapshots()
                .map { snap -> snap.toObjects(RideMessageDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamError(uid, OperationType.LIST, "ride_messages")
        } else {
            val passengerFlow = db.collection("ride_messages")
                .whereEqualTo("passengerUid", uid)
                .limit(60L)
                .snapshots()
                .map { snap -> snap.toObjects(RideMessageDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamError(uid, OperationType.LIST, "ride_messages?passengerUid=$uid")
            val driverFlow = db.collection("ride_messages")
                .whereEqualTo("driverUid", uid)
                .limit(60L)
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
            .limit(60L)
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

    fun observeTopUpRequests(uid: String, isAdmin: Boolean): Flow<List<WalletTopUpRequest>> {
        if (uid.isBlank()) return flowOf(emptyList())
        val query = if (isAdmin) {
            db.collection("wallet_topups").limit(60L)
        } else {
            db.collection("wallet_topups").whereEqualTo("driverUid", uid).limit(25L)
        }
        return query.snapshots()
            .map { snap ->
                snap.toObjects(WalletTopUpDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt.toEpochMillis() }
                    .map { doc ->
                        WalletTopUpRequest(
                            docId = doc.id,
                            driverUid = doc.driverUid,
                            driverDocId = doc.driverId,
                            driverNumericId = driverIds.toLong(doc.driverId),
                            driverName = doc.driverName,
                            amountPkr = doc.amountPkr.toInt(),
                            method = doc.method,
                            referenceTid = doc.referenceTid,
                            status = doc.status,
                            createdAt = doc.createdAt.toEpochMillis(),
                            driverCity = doc.driverCity.ifBlank { "Peshawar" },
                            proofImageBase64 = doc.proofImageBase64
                        )
                    }
            }
            .handleStreamError(uid, OperationType.LIST, "wallet_topups")
    }

    fun observeAllUsers(uid: String, isAdmin: Boolean): Flow<List<UserProfileDoc>> {
        if (uid.isBlank() || !isAdmin) return flowOf(emptyList())
        return db.collection("users")
            .limit(120L)
            .snapshots()
            .map { snap ->
                snap.toObjects(UserProfileDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt.toEpochMillis() }
            }
            .handleStreamError(uid, OperationType.LIST, "users")
    }

    suspend fun setUserBlocked(targetUid: String, blocked: Boolean): Result<Unit> {
        if (targetUid.isBlank()) return Result.failure(IllegalArgumentException("User ID missing"))
        val path = "users/$targetUid"
        return try {
            requireUserId()
            db.document(path).update(
                mapOf(
                    "blocked" to blocked,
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

    suspend fun ensureUserAndSeeded(
        uid: String,
        displayName: String,
        email: String,
        photoUrl: String
    ): Result<Unit> {
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid) { "Active session UID mismatch" }
            val userRef = db.collection("users").document(uid)
            val userSnap = userRef.get().await()
            val safeName = displayName.trim().ifBlank { "" }.take(80)
            if (!userSnap.exists()) {
                val payload = mapOf<String, Any?>(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to email.trim().take(120).takeIf { it.isNotEmpty() },
                    "photoUrl" to photoUrl.trim().take(2048).takeIf { it.isNotEmpty() },
                    "activeRole" to "PASSENGER",
                    "activeLanguage" to "en",
                    "darkMode" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                userRef.set(payload).await()
            } else if (photoUrl.isNotBlank() && userSnap.getString("photoUrl") != photoUrl) {
                userRef.update(
                    mapOf(
                        "photoUrl" to photoUrl.take(2048),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            // Ensure global config exists when admin signs in
            if (userSnap.getString("role") == "super_admin") {
                val configRef = db.collection("config").document("global")
                if (!configRef.get().await().exists()) {
                    configRef.set(
                        mapOf(
                            "commissionPercent" to PeshawarData.INTRACITY_COMMISSION_PERCENT.toLong(),
                            "baseFaresPkr" to defaultBaseFaresPkr(),
                            "updatedBy" to uid,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            // Load owned driver private contacts into cache (no hardcoded demo drivers)
            val ownedDrivers = db.collection("drivers")
                .whereEqualTo("ownerUid", uid)
                .get()
                .await()

            ownedDrivers.documents.forEach { doc ->
                runCatching {
                    val contact = doc.reference.collection("private").document("contact").get().await()
                    contact.getString("phone")?.let { driverPhoneCache[doc.id] = it }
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

    suspend fun loadDriverPrivateInfo(driverLongId: Long): DriverPrivateInfo? {
        val docId = driverIds.toDocId(driverLongId) ?: return null
        return runCatching {
            val snap = db.collection("drivers").document(docId)
                .collection("private").document("contact").get().await()
            if (!snap.exists()) null
            else DriverPrivateInfo(
                phone = snap.getString("phone").orEmpty(),
                cnicNumber = snap.getString("cnicNumber").orEmpty(),
                licenseNumber = snap.getString("licenseNumber").orEmpty(),
                licenseExpiryDate = snap.getString("licenseExpiryDate").orEmpty(),
                dateOfBirth = snap.getString("dateOfBirth").orEmpty(),
                serviceType = snap.getString("serviceType").orEmpty().ifBlank { "Driver" },
                verificationDocuments = DriverVerificationDocuments(
                    driverPhotoBase64 = snap.getString("driverPhoto")
                        ?: snap.getString("selfieBase64").orEmpty(),
                    cnicPhotoBase64 = snap.getString("cnicPhoto")
                        ?: snap.getString("cnicFrontBase64").orEmpty(),
                    carRegistrationPhotoBase64 = ((snap.get("verificationDocuments") as? Map<*, *>)?.get("car_photo") as? String)?.takeIf { it.isNotBlank() } ?: snap.getString("carRegistrationPhoto")
                        ?: snap.getString("vehiclePhotoBase64").orEmpty(),
                    licensePhotoBase64 = snap.getString("licensePhoto")
                        ?: snap.getString("drivingLicenseBase64").orEmpty(),
                    cnicBackPhotoBase64 = snap.getString("cnicBackPhoto").orEmpty(),
                    licenseBackPhotoBase64 = snap.getString("licenseBackPhoto").orEmpty(),
                    vehiclePhotoBase64 = snap.getString("vehiclePhoto").orEmpty(),
                    registrationBackPhotoBase64 = snap.getString("registrationBackPhoto").orEmpty()
                )
            ).also {
                if (it.phone.isNotBlank()) driverPhoneCache[docId] = it.phone
            }
        }.getOrNull()
    }

    suspend fun loadDriverPhoto(driverLongId: Long): String? {
        val docId = driverIds.toDocId(driverLongId) ?: return null
        val path = "drivers/$docId/profile/photo"
        return try {
            db.document(path).get().await().getString("driverPhoto")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            throw e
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
            val current = ref.get().await()
            val baseFares = current.get("baseFaresPkr") as? Map<*, *>
            val safeBaseFares = baseFares?.let { values ->
                defaultBaseFaresPkr().mapValues { (category, defaultValue) ->
                    (values[category] as? Number)?.toLong() ?: defaultValue
                }
            } ?: defaultBaseFaresPkr()
            if (current.exists()) {
                ref.update(
                    mapOf(
                        "commissionPercent" to safe,
                        "baseFaresPkr" to safeBaseFares,
                        "updatedBy" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "commissionPercent" to safe,
                        "baseFaresPkr" to safeBaseFares,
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
        note: String,
        city: String = "Peshawar",
        passengerPhotoUrl: String = "",
        scheduledAtMillis: Long? = null,
        passengerCount: Int = 1,
        returnTripDiscount: Boolean = false,
        hospitalPriority: Boolean = false
    ): Result<Long> {
        var path = "rides"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("rides").document()
            path = docRef.path
            val payload = mapOf<String, Any?>(
                "passengerUid" to uid,
                "passengerName" to passengerName.trim().ifBlank { "Passenger" }.take(80),
                "passengerPhone" to passengerPhone.trim().take(24).takeIf { it.isNotEmpty() },
                "passengerPhotoUrl" to passengerPhotoUrl.trim().take(2048),
                "pickupArea" to pickupEn.trim().take(100),
                "dropoffArea" to dropoffEn.trim().take(100),
                "pickupAreaUr" to pickupUr.trim().take(100),
                "dropoffAreaUr" to dropoffUr.trim().take(100),
                "distanceKm" to distanceKm.coerceIn(0.0, 3000.0),
                "cityToCity" to isCityToCity,
                "vehicleCategory" to category.id,
                "offeredFarePkr" to offeredFarePkr.coerceIn(category.minimumFarePkr(isCityToCity), 500000).toLong(),
                "recommendedFarePkr" to recommendedFarePkr.coerceIn(category.minimumFarePkr(isCityToCity), 500000).toLong(),
                "status" to RideStatus.OPEN.name,
                "commissionPkr" to 0L,
                "paymentMethod" to paymentMethod.takeIf { it in listOf("CASH", "EASYPAISA", "JAZZCASH") }.orEmpty().ifBlank { "CASH" },
                "note" to note.trim().take(400),
                "scheduledAtMillis" to scheduledAtMillis?.takeIf { it > 0L },
                "passengerCount" to passengerCount.coerceIn(1, 4).toLong(),
                "returnTripDiscount" to (isCityToCity && returnTripDiscount),
                "hospitalPriority" to hospitalPriority,
                "passengerRating" to 0L,
                "city" to city.trim().ifBlank { "Peshawar" }.take(60),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(rideIds.toLong(docRef.id))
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
        val canBid = DriverCommissionRules.canAcceptRide(
            isCityToCity = ride.isCityToCity,
            walletBalancePkr = driver.walletBalancePkr,
            freeIntracityLeft = driver.freeIntracityLeft,
            freeCityToCityLeft = driver.freeCityToCityLeft
        )
        if (driver.isBlocked || !driver.isApproved || !canBid) {
            return Result.failure(IllegalStateException("Wallet balance below Rs ${PeshawarData.MIN_DRIVER_WALLET_PKR} after free trial or account not approved"))
        }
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
                        "offeredFarePkr" to offeredFarePkr.coerceIn(
                            VehicleCategory.fromId(ride.vehicleCategory).minimumFarePkr(ride.isCityToCity),
                            500000
                        ).toLong(),
                        "etaMinutes" to etaMinutes.coerceIn(1, 180).toLong(),
                        "status" to BidStatus.PENDING.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val docRef = db.collection("bids").document()
                path = docRef.path
                val driverPayload = mapOf(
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
                        "offeredFarePkr" to offeredFarePkr.coerceIn(
                            VehicleCategory.fromId(ride.vehicleCategory).minimumFarePkr(ride.isCityToCity),
                            500000
                        ).toLong(),
                        "etaMinutes" to etaMinutes.coerceIn(1, 180).toLong(),
                        "status" to BidStatus.PENDING.name,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                docRef.set(driverPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun cancelUnacceptedPassengerRides(): Result<List<Long>> {
        var path = "rides"
        return try {
            val uid = requireUserId()
            path = "rides?passengerUid=$uid"
            val rides = db.collection("rides")
                .whereEqualTo("passengerUid", uid)
                .limit(40L)
                .get()
                .await()
            val activeStatuses = setOf(
                RideStatus.OPEN.name,
                RideStatus.ACCEPTED.name,
                RideStatus.ARRIVED.name,
                RideStatus.IN_PROGRESS.name
            )
            val cancelledIds = mutableListOf<Long>()

            for (document in rides.documents) {
                val reference = document.reference
                val wasCancelled = db.runTransaction { transaction ->
                    val current = transaction.get(reference)
                    val status = current.getString("status")
                    val acceptedDriverUid = current.getString("acceptedDriverUid")
                    val acceptedDriverId = current.getString("acceptedDriverId")
                    if (
                        status != null &&
                        status in activeStatuses &&
                        (
                            status == RideStatus.OPEN.name ||
                                (acceptedDriverUid.isNullOrBlank() && acceptedDriverId.isNullOrBlank())
                            )
                    ) {
                        val existingNote = current.getString("note").orEmpty()
                        val cancellationNote = "[Cancelled: stale unaccepted ride]"
                        transaction.update(
                            reference,
                            mapOf(
                                "status" to RideStatus.CANCELLED.name,
                                "note" to (
                                    if (existingNote.isBlank()) cancellationNote
                                    else "${existingNote.trim()} $cancellationNote"
                                ).take(400),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        true
                    } else {
                        false
                    }
                }.await()
                if (wasCancelled) cancelledIds += rideIds.toLong(document.id)
            }
            Result.success(cancelledIds)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun acceptBid(bid: BidEntity, commissionPercent: Int): Result<Unit> {
        val bidDocId = bidIds.toDocId(bid.id) ?: return Result.failure(IllegalArgumentException("Bid not found"))
        val bidMeta = bidMetaByDoc[bidDocId] ?: return Result.failure(IllegalStateException("Bid metadata missing"))
        val path = "rides/${bidMeta.rideId}"
        return try {
            val uid = requireUserId()
            val rideMeta = rideMetaByDoc[bidMeta.rideId]
                ?: return Result.failure(IllegalStateException("Ride metadata missing"))
            val driverSnapshot = db.collection("drivers").document(bidMeta.driverId).get().await()
            val drvMeta = driverSnapshot.toObject(DriverDoc::class.java)
                ?: return Result.failure(IllegalStateException("Driver profile missing"))
            if (drvMeta.ownerUid != bidMeta.driverUid || !drvMeta.approved || drvMeta.blocked) {
                return Result.failure(IllegalStateException("Driver is no longer eligible for this ride"))
            }
            val acceptedFare = bid.offeredFarePkr.coerceIn(
                VehicleCategory.fromId(rideMeta.vehicleCategory).minimumFarePkr(rideMeta.cityToCity),
                500000
            )
            val isFreeTrialRide = drvMeta != null && DriverCommissionRules.isFreeRide(
                isCityToCity = rideMeta.cityToCity,
                freeIntracityLeft = (drvMeta.freeIntracityLeft).toInt(),
                freeCityToCityLeft = (drvMeta.freeCityToCityLeft).toInt()
            )
            val effectivePct = if (isFreeTrialRide) 0 else commissionPercent.coerceIn(0, 35)
            val commission = ((acceptedFare * effectivePct) / 100.0).toInt().coerceAtLeast(0).toLong()
            val drvPhone = resolveDriverPhone(bidMeta.driverId, uid)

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
                "acceptedFarePkr" to acceptedFare.toLong(),
                "commissionPkr" to commission,
                "startPin" to DriverCommissionRules.generateTripStartPin(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            val acceptanceBatch = db.batch()
            acceptanceBatch.update(
                db.collection("bids").document(bidDocId),
                mapOf("status" to BidStatus.ACCEPTED.name, "updatedAt" to FieldValue.serverTimestamp())
            )
            acceptanceBatch.update(db.document(path), rideUpdates)
            acceptanceBatch.commit().await()

            bidMetaByDoc.values.filter { it.rideId == bidMeta.rideId && it.id != bidDocId }.forEach { other ->
                runCatching {
                    db.collection("bids").document(other.id).update(
                        mapOf("status" to BidStatus.DECLINED.name, "updatedAt" to FieldValue.serverTimestamp())
                    ).await()
                }
            }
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
        val canAccept = DriverCommissionRules.canAcceptRide(
            isCityToCity = ride.isCityToCity,
            walletBalancePkr = driver.walletBalancePkr,
            freeIntracityLeft = driver.freeIntracityLeft,
            freeCityToCityLeft = driver.freeCityToCityLeft
        )
        if (driver.isBlocked || !driver.isApproved || !canAccept) {
            return Result.failure(IllegalStateException("Wallet balance below Rs ${PeshawarData.MIN_DRIVER_WALLET_PKR} after free trial or account not approved"))
        }
        val rideDocId = rideIds.toDocId(ride.id) ?: return Result.failure(IllegalArgumentException("Ride not found"))
        val driverDocId = driverIds.toDocId(driver.id) ?: return Result.failure(IllegalArgumentException("Driver not found"))
        val rideMeta = rideMetaByDoc[rideDocId] ?: return Result.failure(IllegalStateException("Ride metadata missing"))
        val path = "rides/$rideDocId"
        return try {
            val uid = requireUserId()
            val isFreeTrialRide = DriverCommissionRules.isFreeRide(
                isCityToCity = ride.isCityToCity,
                freeIntracityLeft = driver.freeIntracityLeft,
                freeCityToCityLeft = driver.freeCityToCityLeft
            )
            val effectivePct = if (isFreeTrialRide) 0 else commissionPercent.coerceIn(0, 35)
            val acceptedFare = ride.offeredFarePkr.coerceIn(
                VehicleCategory.fromId(ride.vehicleCategory).minimumFarePkr(ride.isCityToCity),
                500000
            )
            val commission = ((acceptedFare * effectivePct) / 100.0).toInt().coerceAtLeast(0).toLong()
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
                    "offeredFarePkr" to acceptedFare.toLong(),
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
                "acceptedFarePkr" to acceptedFare.toLong(),
                "commissionPkr" to commission,
                "startPin" to DriverCommissionRules.generateTripStartPin(),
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
        newStatus: RideStatus
    ): Result<Unit> {
        val docId = rideIds.toDocId(rideLongId) ?: return Result.failure(IllegalArgumentException("Ride not found"))
        val ride = rideMetaByDoc[docId] ?: return Result.failure(IllegalStateException("Ride metadata missing"))
        if (ride.status == RideStatus.COMPLETED.name) return Result.success(Unit)
        val path = "rides/$docId"
        return try {
            val uid = requireUserId()
            if (newStatus == RideStatus.COMPLETED) {
                val finalFare = (ride.acceptedFarePkr ?: ride.offeredFarePkr).toLong()
                val drvDocId = ride.acceptedDriverId
                val drvMeta = drvDocId?.let { driverMetaByDoc[it] }
                val freeIntra = (drvMeta?.freeIntracityLeft ?: 0L).toInt().coerceIn(0, PeshawarData.FREE_INTRACITY_TRIAL_RIDES)
                val freeInter = (drvMeta?.freeCityToCityLeft ?: 0L).toInt().coerceIn(0, PeshawarData.FREE_CITY_TO_CITY_TRIAL_RIDES)
                val isFreeTrialRide = drvMeta != null && DriverCommissionRules.isFreeRide(
                    isCityToCity = ride.cityToCity,
                    freeIntracityLeft = freeIntra,
                    freeCityToCityLeft = freeInter
                )
                val commission = ride.commissionPkr.coerceAtLeast(0L)
                if (drvDocId == null || drvMeta == null || drvMeta.ownerUid != uid) {
                    return Result.failure(IllegalStateException("Assigned driver account is unavailable"))
                }
                val newFreeIntra = if (!ride.cityToCity && freeIntra > 0) (freeIntra - 1).toLong() else freeIntra.toLong()
                val newFreeInter = if (ride.cityToCity && freeInter > 0) (freeInter - 1).toLong() else freeInter.toLong()

                // Cash rides debit commission only; digital rides credit fare minus commission.
                val newBalance = if (ride.paymentMethod == "CASH") {
                    drvMeta.walletBalancePkr - commission
                } else {
                    drvMeta.walletBalancePkr + finalFare - commission
                }
                val keepOnline = drvMeta.online && DriverCommissionRules.canGoOnline(
                    isApproved = drvMeta.approved,
                    isBlocked = drvMeta.blocked,
                    walletBalancePkr = newBalance.toInt(),
                    freeIntracityLeft = newFreeIntra.toInt(),
                    freeCityToCityLeft = newFreeInter.toInt()
                )
                val batch = db.batch()
                batch.update(
                    db.document(path),
                    mapOf(
                        "status" to RideStatus.COMPLETED.name,
                        "acceptedFarePkr" to finalFare,
                        "commissionPkr" to commission,
                        "walletSettled" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    db.collection("drivers").document(drvDocId),
                    mapOf(
                        "tripsCount" to (drvMeta.tripsCount + 1L),
                        "walletBalancePkr" to newBalance,
                        "totalCommissionPaidPkr" to (drvMeta.totalCommissionPaidPkr + commission),
                        "freeIntracityLeft" to newFreeIntra,
                        "freeCityToCityLeft" to newFreeInter,
                        "lastSettledRideId" to docId,
                        "online" to keepOnline,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                val txCol = db.collection("users").document(uid).collection("wallet_transactions")
                batch.set(
                    txCol.document("${docId}_fare"),
                    mapOf(
                        "driverId" to drvDocId,
                        "rideId" to docId,
                        "type" to "FARE_EARNED",
                        "amountPkr" to finalFare,
                        "descriptionEn" to "${ride.pickupArea} → ${ride.dropoffArea}".take(160),
                        "descriptionUr" to "${ride.pickupAreaUr} ← ${ride.dropoffAreaUr}".take(160),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                val rideTypeEn = if (ride.cityToCity) "City-to-City" else "Inside-City"
                val rideTypeUr = if (ride.cityToCity) "شہر سے شہر" else "اندرون شہر"
                val effectivePct = if (isFreeTrialRide || finalFare == 0L) 0 else {
                    ((commission * 100L) / finalFare).toInt()
                }
                val commissionDescriptionEn = if (isFreeTrialRide) {
                    "Free trial $rideTypeEn ride (0% commission)"
                } else {
                    "Platform commission ($effectivePct% • $rideTypeEn)"
                }
                val commissionDescriptionUr = if (isFreeTrialRide) {
                    "مفت ٹرائل $rideTypeUr رائیڈ (0% کمیشن)"
                } else {
                    "پلیٹ فارم کمیشن ($effectivePct% • $rideTypeUr)"
                }
                batch.set(
                    txCol.document("${docId}_commission"),
                    mapOf(
                        "driverId" to drvDocId,
                        "rideId" to docId,
                        "type" to "COMMISSION_DEDUCTED",
                        "amountPkr" to -commission,
                        "descriptionEn" to commissionDescriptionEn.take(160),
                        "descriptionUr" to commissionDescriptionUr.take(160),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.commit().await()
            } else {
                val updates = mutableMapOf<String, Any>(
                    "status" to newStatus.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (newStatus == RideStatus.ARRIVED) {
                    updates["arrivedAt"] = FieldValue.serverTimestamp()
                }
                db.document(path).update(updates).await()
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateDriverLocation(
        rideLongId: Long,
        latitude: Double,
        longitude: Double
    ): Result<Unit> {
        if (!latitude.isFinite() || latitude !in -90.0..90.0 ||
            !longitude.isFinite() || longitude !in -180.0..180.0
        ) {
            return Result.failure(IllegalArgumentException("Invalid driver coordinates"))
        }
        val docId = rideIds.toDocId(rideLongId)
            ?: return Result.failure(IllegalArgumentException("Ride not found"))
        val ride = rideMetaByDoc[docId]
            ?: return Result.failure(IllegalStateException("Ride metadata missing"))
        val path = "rides/$docId"
        return try {
            val uid = requireUserId()
            if (ride.acceptedDriverUid != uid ||
                ride.status !in setOf(
                    RideStatus.ACCEPTED.name,
                    RideStatus.ARRIVED.name,
                    RideStatus.IN_PROGRESS.name
                )
            ) {
                return Result.failure(IllegalStateException("Driver is not assigned to an active ride"))
            }
            db.document(path).update(
                mapOf(
                    "driverLat" to latitude,
                    "driverLng" to longitude,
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

    suspend fun rateRideAsDriver(rideLongId: Long, stars: Int): Result<Unit> {
        val docId = rideIds.toDocId(rideLongId) ?: return Result.failure(IllegalArgumentException("Ride not found"))
        val path = "rides/$docId"
        return try {
            requireUserId()
            db.document(path).update(
                mapOf(
                    "driverRating" to stars.coerceIn(1, 5).toLong(),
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
        val safeOnline = if (meta == null) {
            false
        } else if (online) {
            DriverCommissionRules.canGoOnline(
                isApproved = meta.approved,
                isBlocked = meta.blocked,
                walletBalancePkr = meta.walletBalancePkr.toInt(),
                freeIntracityLeft = meta.freeIntracityLeft.toInt(),
                freeCityToCityLeft = meta.freeCityToCityLeft.toInt()
            )
        } else {
            false
        }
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

    suspend fun submitTopUpRequest(
        driverLongId: Long,
        amountPkr: Int,
        method: String,
        referenceTid: String,
        proofImageBase64: String? = null
    ): Result<Unit> {
        val docId = driverIds.toDocId(driverLongId) ?: return Result.failure(IllegalArgumentException("Driver not found"))
        val meta = driverMetaByDoc[docId] ?: return Result.failure(IllegalStateException("Driver metadata missing"))
        val cleanTid = referenceTid.trim().take(40)
        if (cleanTid.length < 4) return Result.failure(IllegalArgumentException("Enter a valid Transaction ID (min 4 characters)"))
        val safeMethod = if (method.equals("JAZZCASH", ignoreCase = true)) "JAZZCASH" else "EASYPAISA"
        val safeAmount = amountPkr.coerceIn(100, 100000).toLong()
        val safeProof = proofImageBase64?.takeIf { it.isNotBlank() && it.length <= 135000 }
        var path = "wallet_topups"
        return try {
            val uid = requireUserId()
            val ref = db.collection("wallet_topups").document()
            path = ref.path
            val payload = mapOf<String, Any?>(
                "driverUid" to uid,
                "driverId" to docId,
                "driverName" to meta.name.take(80),
                "driverCity" to meta.city.ifBlank { "Peshawar" }.take(60),
                "amountPkr" to safeAmount,
                "method" to safeMethod,
                "referenceTid" to cleanTid,
                "status" to "PENDING",
                "proofImageBase64" to safeProof,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun reviewTopUpRequest(
        request: WalletTopUpRequest,
        approve: Boolean
    ): Result<Unit> {
        val path = "wallet_topups/${request.docId}"
        return try {
            val adminUid = requireUserId()
            val newStatus = if (approve) "APPROVED" else "REJECTED"
            db.document(path).update(
                mapOf(
                    "status" to newStatus,
                    "reviewedBy" to adminUid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (approve) {
                val drvRef = db.collection("drivers").document(request.driverDocId)
                val drvSnap = drvRef.get().await()
                val currentBal = drvSnap.getLong("walletBalancePkr") ?: 0L
                val amountLong = request.amountPkr.toLong().coerceIn(100L, 100000L)
                drvRef.update(
                    mapOf(
                        "walletBalancePkr" to (currentBal + amountLong),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                val methodLabel = if (request.method == "JAZZCASH") "JazzCash" else "Easypaisa"
                db.collection("users").document(request.driverUid)
                    .collection("wallet_transactions").document().set(
                        mapOf(
                            "driverId" to request.driverDocId,
                            "type" to "TOP_UP",
                            "amountPkr" to amountLong,
                            "descriptionEn" to "$methodLabel top-up (TID: ${request.referenceTid})".take(160),
                            "descriptionUr" to "$methodLabel ٹاپ اپ (${request.referenceTid})".take(160),
                            "createdAt" to FieldValue.serverTimestamp()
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
                "kycStatus" to if (approved) "APPROVED" else "PENDING",
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (blocked || !approved) updates["online"] = false
            if (approved && !blocked) {
                val snap = db.document(path).get().await()
                if (!snap.contains("freeIntracityLeft")) {
                    updates["freeIntracityLeft"] = PeshawarData.FREE_INTRACITY_TRIAL_RIDES.toLong()
                }
                if (!snap.contains("freeCityToCityLeft")) {
                    updates["freeCityToCityLeft"] = PeshawarData.FREE_CITY_TO_CITY_TRIAL_RIDES.toLong()
                }
            }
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
        val isVoiceMessage = clean.startsWith(RIDE_VOICE_MESSAGE_PREFIX)
        if (isVoiceMessage && clean.length > 120_000) {
            return Result.failure(IllegalArgumentException("Voice message is too large"))
        }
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
                    "text" to if (isVoiceMessage) clean else clean.take(500),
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
        plate: String,
        cnicNumber: String = "",
        licenseNumber: String = "",
        licenseExpiryDate: String = "",
        dateOfBirth: String = "",
        serviceType: String = "Driver",
        verificationDocuments: DriverVerificationDocuments = DriverVerificationDocuments(),
        autoApproveForAdmin: Boolean = false,
        city: String = "Peshawar"
    ): Result<Unit> {
        var path = "drivers"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("drivers").document()
            path = docRef.path
            val cleanName = name.trim().take(80)
            val cleanPhone = formatPkPhone(phone).ifBlank { "+92 300 0000000" }.take(24)
            val cleanCnic = cnicNumber.trim().take(30)
            val cleanLicense = licenseNumber.trim().take(30)
            val cleanCity = city.trim().ifBlank { "Peshawar" }.take(60)
            if (!autoApproveForAdmin && !verificationDocuments.isComplete) {
                return Result.failure(IllegalArgumentException("All driver verification photos are required"))
            }
            val driverPayload = mapOf(
                    "ownerUid" to uid,
                    "name" to cleanName,
                    "vehicleCategory" to category.id,
                    "vehicleModel" to model.trim().take(100),
                    "vehicleYear" to year.coerceIn(1995, 2027).toLong(),
                    "vehiclePlate" to plate.trim().uppercase().take(24),
                    "rating" to 5.0,
                    "tripsCount" to 0L,
                    "walletBalancePkr" to 0L,
                    "totalCommissionPaidPkr" to 0L,
                    "online" to false,
                    "approved" to autoApproveForAdmin,
                    "blocked" to false,
                    "kycStatus" to if (autoApproveForAdmin) "APPROVED" else "PENDING",
                    "avatarKey" to if ((cleanName.length % 2) == 0) "avatar_2" else "avatar_1",
                    "city" to cleanCity,
                    "freeIntracityLeft" to PeshawarData.FREE_INTRACITY_TRIAL_RIDES.toLong(),
                    "freeCityToCityLeft" to PeshawarData.FREE_CITY_TO_CITY_TRIAL_RIDES.toLong(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
            )
            val contactPayload = mapOf<String, Any?>(
                "ownerUid" to uid,
                "phone" to cleanPhone,
                "cnicNumber" to cleanCnic.takeIf { it.isNotEmpty() },
                "licenseNumber" to cleanLicense.takeIf { it.isNotEmpty() },
                "licenseExpiryDate" to licenseExpiryDate.trim().take(20).takeIf { it.isNotEmpty() },
                "dateOfBirth" to dateOfBirth.trim().take(20).takeIf { it.isNotEmpty() },
                "serviceType" to serviceType.trim().take(20).ifBlank { "Driver" },
                "driverPhoto" to verificationDocuments.driverPhotoBase64.takeIf { it.isNotBlank() },
                "cnicPhoto" to verificationDocuments.cnicPhotoBase64.takeIf { it.isNotBlank() },
                "cnicBackPhoto" to verificationDocuments.cnicBackPhotoBase64.takeIf { it.isNotBlank() },
                "carRegistrationPhoto" to verificationDocuments.carRegistrationPhotoBase64.takeIf { it.isNotBlank() },
                "registrationBackPhoto" to verificationDocuments.registrationBackPhotoBase64.takeIf { it.isNotBlank() },
                "licensePhoto" to verificationDocuments.licensePhotoBase64.takeIf { it.isNotBlank() },
                "licenseBackPhoto" to verificationDocuments.licenseBackPhotoBase64.takeIf { it.isNotBlank() },
                "vehiclePhoto" to verificationDocuments.vehiclePhotoBase64.takeIf { it.isNotBlank() },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            val batch = db.batch()
            batch.set(docRef, driverPayload)
            batch.set(docRef.collection("private").document("contact"), contactPayload)
            if (verificationDocuments.driverPhotoBase64.isNotBlank()) {
                batch.set(docRef.collection("profile").document("photo"),
                    mapOf(
                        "ownerUid" to uid,
                        "driverPhoto" to verificationDocuments.driverPhotoBase64,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            driverPhoneCache[docRef.id] = cleanPhone
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    /**
     * Nudges Firestore's underlying transport back online immediately after a signal drop
     * or when switching between Wi-Fi and 3G/4G mobile data.
     */
    suspend fun forceReconnectNetwork(): Result<Unit> {
        return try {
            db.enableNetwork().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "network")
            Result.failure(e)
        }
    }
}

