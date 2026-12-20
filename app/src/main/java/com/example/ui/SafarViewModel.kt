package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.AppConfigEntity
import com.example.data.db.BidEntity
import com.example.data.db.DriverEntity
import com.example.data.db.RideMessageEntity
import com.example.data.db.RideRequestEntity
import com.example.data.db.WalletTransactionEntity
import com.example.data.firebase.FirestoreSafarRepository
import com.example.data.firebase.extractRootFirestoreError
import com.example.localization.AppStrings
import com.example.localization.EnglishStrings
import com.example.localization.UrduStrings
import com.example.model.AppRole
import com.example.model.CityRoute
import com.example.model.PaymentMethod
import com.example.model.PeshawarData
import com.example.model.PeshawarLocation
import com.example.model.RideStatus
import com.example.model.VehicleCategory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BookingDraft(
    val isCityToCity: Boolean = false,
    val pickup: PeshawarLocation = PeshawarData.intracityLocations[0],
    val dropoff: PeshawarLocation = PeshawarData.intracityLocations[6],
    val cityRoute: CityRoute = PeshawarData.cityToCityRoutes[0],
    val selectedCategory: VehicleCategory = VehicleCategory.ECONOMY,
    val offeredFarePkr: Int = 420,
    val paymentMethod: PaymentMethod = PaymentMethod.CASH,
    val note: String = "",
    val promoCode: String = "",
    val discountPkr: Int = 0
) {
    val distanceKm: Double
        get() = if (isCityToCity) cityRoute.distanceKm else PeshawarData.distanceBetween(pickup, dropoff)

    val recommendedFarePkr: Int
        get() = selectedCategory.estimateFare(distanceKm)

    val minFarePkr: Int
        get() = if (isCityToCity) 500 else 50

    val effectiveDiscountPkr: Int
        get() = when (promoCode.uppercase()) {
            "SAFAR10" -> ((offeredFarePkr * 10) / 100).coerceAtLeast(10)
            "PEW50" -> 50
            else -> discountPkr
        }.coerceAtMost((offeredFarePkr - minFarePkr).coerceAtLeast(0))

    val finalOfferPkr: Int
        get() = (offeredFarePkr - effectiveDiscountPkr).coerceAtLeast(minFarePkr)
}

data class SessionState(
    val isLoggedIn: Boolean = true,
    val phoneNumber: String = "",
    val userName: String = "SafarPK User",
    val currentRole: AppRole = AppRole.PASSENGER,
    val activeDriverId: Long = 1L,
    val toastMessage: String? = null
)

class SafarViewModel(
    private val repository: FirestoreSafarRepository,
    private val currentUserId: String,
    private val displayName: String,
    private val email: String,
    private val isAdmin: Boolean,
    initialRole: AppRole = AppRole.PASSENGER,
    initialPhone: String = ""
) : ViewModel() {

    private val _session = MutableStateFlow(
        SessionState(
            isLoggedIn = true,
            phoneNumber = initialPhone,
            userName = displayName.ifBlank { "SafarPK User" },
            currentRole = initialRole
        )
    )
    val session: StateFlow<SessionState> = _session.asStateFlow()

    private val _draft = MutableStateFlow(BookingDraft())
    val draft: StateFlow<BookingDraft> = _draft.asStateFlow()

    private val _syncError = MutableStateFlow<String?>(null)
    val syncError: StateFlow<String?> = _syncError.asStateFlow()

    val config: StateFlow<AppConfigEntity> = repository.observeConfig(currentUserId)
        .catch { error ->
            val root = extractRootFirestoreError(error)
            _syncError.value = root.localizedMessage
            emit(AppConfigEntity())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = AppConfigEntity()
        )

    val drivers: StateFlow<List<DriverEntity>> = repository.observeDrivers(currentUserId, isAdmin)
        .catch { error ->
            val root = extractRootFirestoreError(error)
            _syncError.value = root.localizedMessage
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    val allRides: StateFlow<List<RideRequestEntity>> = repository.observeRides(currentUserId, isAdmin)
        .catch { error ->
            val root = extractRootFirestoreError(error)
            _syncError.value = root.localizedMessage
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    val openRides: StateFlow<List<RideRequestEntity>> = allRides
        .map { rides -> rides.filter { it.status == RideStatus.OPEN.name } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    val allBids: StateFlow<List<BidEntity>> = repository.observeBids(currentUserId, isAdmin)
        .catch { error ->
            val root = extractRootFirestoreError(error)
            _syncError.value = root.localizedMessage
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    val allTransactions: StateFlow<List<WalletTransactionEntity>> = repository.observeTransactions(currentUserId)
        .catch { error ->
            val root = extractRootFirestoreError(error)
            _syncError.value = root.localizedMessage
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    val allMessages: StateFlow<List<RideMessageEntity>> = repository.observeMessages(currentUserId, isAdmin)
        .catch { error ->
            val root = extractRootFirestoreError(error)
            _syncError.value = root.localizedMessage
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    init {
        _draft.update { it.copy(offeredFarePkr = it.recommendedFarePkr) }
        viewModelScope.launch {
            repository.ensureUserAndSeeded(
                uid = currentUserId,
                displayName = displayName,
                email = email,
                isAdmin = isAdmin
            ).onSuccess {
                if (initialPhone.isNotBlank() || initialRole != AppRole.PASSENGER) {
                    repository.updateUserPreference(
                        activeRole = initialRole.name,
                        phone = initialPhone.takeIf { it.isNotBlank() }
                    )
                }
            }.onFailure { err ->
                showToast(
                    err.localizedMessage ?: "Could not sync cloud profile"
                )
            }
        }
        // Keep activeDriverId pointing at an existing driver once snapshots load
        viewModelScope.launch {
            drivers.collect { list ->
                if (list.isNotEmpty() && list.none { it.id == _session.value.activeDriverId }) {
                    _session.update { it.copy(activeDriverId = list.first().id) }
                }
            }
        }
    }

    fun stringsFor(lang: String): AppStrings =
        if (lang == "ur") UrduStrings else EnglishStrings

    fun toggleLanguage() {
        val next = if (config.value.activeLanguage == "ur") "en" else "ur"
        viewModelScope.launch {
            repository.updateUserPreference(language = next).onFailure {
                showToast(if (next == "ur") "زبان اپ ڈیٹ نہیں ہو سکی" else "Could not save language")
            }
        }
    }

    fun toggleDarkMode() {
        val next = !config.value.isDarkMode
        viewModelScope.launch {
            repository.updateUserPreference(darkMode = next).onFailure {
                showToast(if (config.value.activeLanguage == "ur") "تھیم محفوظ نہیں ہو سکا" else "Could not save theme")
            }
        }
    }

    fun switchRole(role: AppRole) {
        _session.update { it.copy(currentRole = role) }
        viewModelScope.launch {
            repository.updateUserPreference(activeRole = role.name)
        }
    }

    fun selectActiveDriver(driverId: Long) {
        _session.update { it.copy(activeDriverId = driverId) }
    }

    fun clearToast() {
        _session.update { it.copy(toastMessage = null) }
    }

    fun clearSyncError() {
        _syncError.value = null
    }

    private fun showToast(msg: String) {
        _session.update { it.copy(toastMessage = msg) }
    }

    // Booking Draft
    fun setCityToCityMode(enabled: Boolean) {
        _draft.update { current ->
            val nextCat = if (enabled) {
                VehicleCategory.CITY_TO_CITY
            } else if (current.selectedCategory == VehicleCategory.CITY_TO_CITY) {
                VehicleCategory.AC_RIDE
            } else {
                current.selectedCategory
            }
            val updated = current.copy(isCityToCity = enabled, selectedCategory = nextCat)
            updated.copy(offeredFarePkr = updated.recommendedFarePkr)
        }
    }

    fun setPickup(loc: PeshawarLocation) {
        _draft.update { current ->
            val updated = current.copy(pickup = loc)
            updated.copy(offeredFarePkr = updated.recommendedFarePkr)
        }
    }

    fun setDropoff(loc: PeshawarLocation) {
        _draft.update { current ->
            val updated = current.copy(dropoff = loc)
            updated.copy(offeredFarePkr = updated.recommendedFarePkr)
        }
    }

    fun swapLocations() {
        _draft.update { current ->
            if (current.isCityToCity) {
                val r = current.cityRoute
                current.copy(
                    cityRoute = r.copy(
                        fromEn = r.toEn,
                        fromUr = r.toUr,
                        toEn = r.fromEn,
                        toUr = r.fromUr
                    )
                )
            } else {
                current.copy(pickup = current.dropoff, dropoff = current.pickup)
            }
        }
    }

    fun setCityRoute(route: CityRoute) {
        _draft.update { current ->
            val updated = current.copy(cityRoute = route)
            updated.copy(offeredFarePkr = updated.recommendedFarePkr)
        }
    }

    fun selectVehicleCategory(category: VehicleCategory) {
        _draft.update { current ->
            val isIntercity = category == VehicleCategory.CITY_TO_CITY
            val updated = current.copy(selectedCategory = category, isCityToCity = isIntercity)
            updated.copy(offeredFarePkr = updated.recommendedFarePkr)
        }
    }

    fun adjustOfferedFare(delta: Int) {
        _draft.update { current ->
            val min = if (current.isCityToCity) 800 else 50
            current.copy(offeredFarePkr = (current.offeredFarePkr + delta).coerceAtLeast(min))
        }
    }

    fun setOfferedFare(amount: Int) {
        val min = if (_draft.value.isCityToCity) 500 else 40
        _draft.update { it.copy(offeredFarePkr = amount.coerceAtLeast(min)) }
    }

    fun setPaymentMethod(method: PaymentMethod) {
        _draft.update { it.copy(paymentMethod = method) }
    }

    fun setNote(note: String) {
        _draft.update { it.copy(note = note) }
    }

    fun loadRideIntoDraft(ride: RideRequestEntity) {
        val isUr = config.value.activeLanguage == "ur"
        val category = VehicleCategory.fromId(ride.vehicleCategory)
        val payment = PaymentMethod.entries.firstOrNull { it.name == ride.paymentMethod } ?: PaymentMethod.CASH
        _draft.update { current ->
            if (ride.isCityToCity) {
                val matchedRoute = PeshawarData.cityToCityRoutes.firstOrNull {
                    it.fromEn.equals(ride.pickupArea, ignoreCase = true) &&
                        it.toEn.equals(ride.dropoffArea, ignoreCase = true)
                } ?: current.cityRoute
                current.copy(
                    isCityToCity = true,
                    cityRoute = matchedRoute,
                    selectedCategory = category,
                    offeredFarePkr = ride.offeredFarePkr,
                    paymentMethod = payment,
                    promoCode = "",
                    discountPkr = 0
                )
            } else {
                val matchedPickup = PeshawarData.intracityLocations.firstOrNull {
                    it.nameEn.equals(ride.pickupArea, ignoreCase = true)
                } ?: current.pickup
                val matchedDropoff = PeshawarData.intracityLocations.firstOrNull {
                    it.nameEn.equals(ride.dropoffArea, ignoreCase = true)
                } ?: current.dropoff
                current.copy(
                    isCityToCity = false,
                    pickup = matchedPickup,
                    dropoff = matchedDropoff,
                    selectedCategory = category,
                    offeredFarePkr = ride.offeredFarePkr,
                    paymentMethod = payment,
                    promoCode = "",
                    discountPkr = 0
                )
            }
        }
        showToast(
            if (isUr) "پرانے سفر کی تفصیل لوڈ ہو گئی، اب بک کریں!"
            else "Previous trip loaded — ready to book!"
        )
    }

    fun applyPromoCode(rawCode: String) {
        val code = rawCode.trim().uppercase()
        val isUr = config.value.activeLanguage == "ur"
        if (code.isEmpty()) {
            clearPromoCode()
            return
        }
        when (code) {
            "SAFAR10" -> {
                _draft.update { current ->
                    val discount = ((current.offeredFarePkr * 10) / 100).coerceAtLeast(10)
                    current.copy(promoCode = code, discountPkr = discount)
                }
                showToast(
                    if (isUr) "پرومو SAFAR10 لاگو ہو گیا! 10% رعایت شامل ہے۔"
                    else "Promo SAFAR10 applied! 10% discount added."
                )
            }
            "PEW50" -> {
                _draft.update { current ->
                    current.copy(promoCode = code, discountPkr = 50)
                }
                showToast(
                    if (isUr) "پرومو PEW50 لاگو ہو گیا! روپے 50 رعایت شامل ہے۔"
                    else "Promo PEW50 applied! Rs 50 discount added."
                )
            }
            else -> {
                _draft.update { it.copy(promoCode = "", discountPkr = 0) }
                showToast(
                    if (isUr) "غلط پرومو کوڈ۔ SAFAR10 یا PEW50 آزمائیں۔"
                    else "Invalid promo code. Try SAFAR10 or PEW50."
                )
            }
        }
    }

    fun clearPromoCode() {
        _draft.update { it.copy(promoCode = "", discountPkr = 0) }
    }

    // Passenger Actions
    fun requestRide() {
        val d = _draft.value
        val s = _session.value
        val isUr = config.value.activeLanguage == "ur"

        if (!d.isCityToCity && d.pickup.id == d.dropoff.id) {
            showToast(
                if (isUr) "پک اپ اور منزل الگ الگ منتخب کریں"
                else "Please choose different pickup & drop-off areas"
            )
            return
        }

        val hasActiveRide = allRides.value.any {
            it.status == RideStatus.OPEN.name ||
                it.status == RideStatus.ACCEPTED.name ||
                it.status == RideStatus.ARRIVED.name ||
                it.status == RideStatus.IN_PROGRESS.name
        }
        if (hasActiveRide) {
            showToast(
                if (isUr) "پہلے موجودہ سفر مکمل یا منسوخ کریں"
                else "Please complete or cancel your active ride first"
            )
            return
        }

        val appliedNote = if (d.promoCode.isNotEmpty() && d.effectiveDiscountPkr > 0) {
            val tag = "[${d.promoCode}: -Rs ${d.effectiveDiscountPkr}]"
            if (d.note.isBlank()) tag else "${d.note.trim()} $tag"
        } else {
            d.note
        }
        viewModelScope.launch {
            repository.createRideRequest(
                passengerName = s.userName,
                passengerPhone = s.phoneNumber,
                pickupEn = if (d.isCityToCity) d.cityRoute.fromEn else d.pickup.nameEn,
                pickupUr = if (d.isCityToCity) d.cityRoute.fromUr else d.pickup.nameUr,
                dropoffEn = if (d.isCityToCity) d.cityRoute.toEn else d.dropoff.nameEn,
                dropoffUr = if (d.isCityToCity) d.cityRoute.toUr else d.dropoff.nameUr,
                distanceKm = d.distanceKm,
                isCityToCity = d.isCityToCity,
                category = d.selectedCategory,
                offeredFarePkr = d.finalOfferPkr,
                recommendedFarePkr = d.recommendedFarePkr,
                paymentMethod = d.paymentMethod.name,
                note = appliedNote
            ).onSuccess {
                _draft.update { it.copy(note = "", promoCode = "", discountPkr = 0) }
                showToast(if (isUr) "درخواست لائیو ڈرائیورز کو بھیج دی گئی!" else "Ride live in Driver Mode!")
            }.onFailure {
                showToast(if (isUr) "درخواست بھیجنے میں مسئلہ آیا، دوبارہ کوشش کریں" else "Could not create ride. Please try again.")
            }
        }
    }

    fun simulateDriverBids(ride: RideRequestEntity) {
        val isUr = config.value.activeLanguage == "ur"
        viewModelScope.launch {
            repository.simulateIncomingBidsForRide(ride, drivers.value)
                .onSuccess {
                    showToast(if (isUr) "قریبی ڈرائیوروں کی آفرز آگئی ہیں" else "Nearby driver offers received!")
                }
                .onFailure {
                    showToast(if (isUr) "آفرز حاصل کرنے میں مسئلہ آیا" else "Could not fetch offers.")
                }
        }
    }

    fun acceptBid(bid: BidEntity) {
        val isUr = config.value.activeLanguage == "ur"
        val comm = config.value.commissionPercent
        viewModelScope.launch {
            repository.acceptBid(bid, comm)
                .onSuccess {
                    showToast(if (isUr) "${bid.driverName} کی آفر قبول ہو گئی" else "Accepted ${bid.driverName}!")
                }
                .onFailure {
                    showToast(if (isUr) "آفر قبول کرنے میں مسئلہ آیا" else "Could not accept offer. Please retry.")
                }
        }
    }

    fun declineBid(bidId: Long) {
        viewModelScope.launch { repository.declineBid(bidId) }
    }

    fun cancelRide(rideId: Long, reason: String = "") {
        val isUr = config.value.activeLanguage == "ur"
        viewModelScope.launch {
            repository.cancelRide(rideId, reason)
                .onSuccess {
                    showToast(if (isUr) "سفر منسوخ ہو گیا" else "Ride cancelled")
                }
                .onFailure {
                    showToast(if (isUr) "منسوخ کرنے میں مسئلہ آیا" else "Could not cancel ride. Please retry.")
                }
        }
    }

    fun advanceRide(rideId: Long, status: RideStatus) {
        val isUr = config.value.activeLanguage == "ur"
        val comm = config.value.commissionPercent
        viewModelScope.launch {
            repository.advanceRideStatus(rideId, status, comm)
                .onSuccess {
                    if (status == RideStatus.COMPLETED) {
                        showToast(
                            if (isUr) "سفر مکمل! والیٹ اور کمیشن اپ ڈیٹ ہو گیا۔"
                            else "Trip completed! Wallet & commission updated."
                        )
                    }
                }
                .onFailure {
                    showToast(if (isUr) "اسٹیٹس اپ ڈیٹ نہیں ہو سکا" else "Could not update trip status. Please retry.")
                }
        }
    }

    fun rateCompletedRide(rideId: Long, stars: Int) {
        val isUr = config.value.activeLanguage == "ur"
        viewModelScope.launch {
            repository.rateRide(rideId, stars)
                .onSuccess {
                    showToast(if (isUr) "ریٹنگ کا شکریہ!" else "Thanks for rating your driver!")
                }
                .onFailure {
                    showToast(if (isUr) "ریٹنگ محفوظ نہیں ہو سکی" else "Could not save rating.")
                }
        }
    }

    // Driver Actions
    fun toggleDriverOnline(driver: DriverEntity, online: Boolean) {
        val isUr = config.value.activeLanguage == "ur"
        viewModelScope.launch {
            if (online && driver.isBlocked) {
                showToast(if (isUr) "اکاؤنٹ بلاک ہے" else "Account blocked by Admin")
                return@launch
            }
            if (online && !driver.isApproved) {
                showToast(if (isUr) "ایڈمن کی منظوری باقی ہے" else "Awaiting Admin approval")
                return@launch
            }
            repository.toggleDriverOnline(driver.id, online)
        }
    }

    fun driverAcceptOfferedFare(ride: RideRequestEntity, driver: DriverEntity) {
        val isUr = config.value.activeLanguage == "ur"
        val comm = config.value.commissionPercent
        viewModelScope.launch {
            repository.driverAcceptOfferedFareDirectly(ride, driver, comm)
                .onSuccess {
                    showToast(if (isUr) "سفر قبول کر لیا گیا!" else "Ride accepted at Rs ${ride.offeredFarePkr}!")
                }
                .onFailure {
                    showToast(if (isUr) "سفر قبول نہیں ہو سکا" else "Could not accept ride.")
                }
        }
    }

    fun driverSendCounterOffer(ride: RideRequestEntity, driver: DriverEntity, farePkr: Int) {
        val isUr = config.value.activeLanguage == "ur"
        viewModelScope.launch {
            repository.submitDriverBid(ride, driver, farePkr)
                .onSuccess {
                    showToast(if (isUr) "روپے $farePkr کی آفر مسافر کو بھیج دی!" else "Counter-offer Rs $farePkr sent!")
                }
                .onFailure {
                    showToast(if (isUr) "آفر بھیجنے میں مسئلہ آیا" else "Could not send offer.")
                }
        }
    }

    fun topUpWallet(driverId: Long, amountPkr: Int, methodLabel: String) {
        val isUr = config.value.activeLanguage == "ur"
        viewModelScope.launch {
            repository.topUpDriverWallet(driverId, amountPkr, methodLabel)
                .onSuccess {
                    showToast(if (isUr) "روپے $amountPkr والیٹ میں شامل ہو گئے" else "Rs $amountPkr added to wallet")
                }
                .onFailure {
                    showToast(if (isUr) "والیٹ ٹاپ اپ ناکام رہا" else "Could not top up wallet.")
                }
        }
    }

    // Admin Actions
    fun updateCommissionRate(percent: Int) {
        val isUr = config.value.activeLanguage == "ur"
        viewModelScope.launch {
            repository.setCommissionPercent(percent)
                .onSuccess {
                    showToast(if (isUr) "کمیشن شرح $percent% محفوظ ہو گئی" else "Commission rate updated to $percent%")
                }
                .onFailure {
                    showToast(
                        if (isUr) "کمیشن شرح صرف ایڈمن تبدیل کر سکتے ہیں"
                        else "Only verified admin can update commission rate"
                    )
                }
        }
    }

    fun approveDriver(driverId: Long) {
        val isUr = config.value.activeLanguage == "ur"
        viewModelScope.launch {
            repository.setDriverApproval(driverId, approved = true, blocked = false)
                .onSuccess {
                    showToast(if (isUr) "ڈرائیور منظور ہو گیا" else "Driver approved")
                }
                .onFailure {
                    showToast(if (isUr) "منظوری میں مسئلہ آیا" else "Could not approve driver.")
                }
        }
    }

    fun toggleBlockDriver(driver: DriverEntity) {
        val isUr = config.value.activeLanguage == "ur"
        viewModelScope.launch {
            val nextBlocked = !driver.isBlocked
            repository.setDriverApproval(driver.id, approved = true, blocked = nextBlocked)
                .onSuccess {
                    showToast(
                        if (nextBlocked) {
                            if (isUr) "${driver.name} بلاک ہو گیا" else "${driver.name} blocked"
                        } else {
                            if (isUr) "${driver.name} ان بلاک ہو گیا" else "${driver.name} unblocked"
                        }
                    )
                }
                .onFailure {
                    showToast(if (isUr) "اپ ڈیٹ میں مسئلہ آیا" else "Could not update driver status.")
                }
        }
    }

    fun sendRideMessage(rideId: Long, senderRole: String, senderName: String, text: String) {
        viewModelScope.launch {
            repository.sendRideMessage(rideId, senderRole, senderName, text)
        }
    }

    fun registerDriver(
        name: String,
        phone: String,
        category: VehicleCategory,
        model: String,
        year: Int,
        plate: String
    ) {
        val isUr = config.value.activeLanguage == "ur"
        viewModelScope.launch {
            repository.registerNewDriver(name, phone, category, model, year, plate)
                .onSuccess {
                    showToast(
                        if (isUr) "نیا ڈرائیور ${name.trim()} شامل کر دیا گیا!"
                        else "Driver ${name.trim()} added & approved!"
                    )
                }
                .onFailure {
                    showToast(if (isUr) "ڈرائیور شامل نہیں ہو سکا" else "Could not add driver.")
                }
        }
    }
}
