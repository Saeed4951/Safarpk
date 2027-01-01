package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.AppConfigEntity
import com.example.data.db.BidEntity
import com.example.data.db.DriverEntity
import com.example.data.db.RideMessageEntity
import com.example.data.db.RideRequestEntity
import com.example.data.db.WalletTransactionEntity
import com.example.data.firebase.DriverPrivateInfo
import com.example.data.firebase.DriverVerificationDocuments
import com.example.data.firebase.FirestoreSafarRepository
import com.example.data.firebase.UserProfileDoc
import com.example.data.firebase.WalletTopUpRequest
import com.example.data.firebase.extractRootFirestoreError
import com.example.data.maps.OsrmRouteResult
import com.example.data.maps.OsrmRoutingClient
import com.example.localization.AppStrings
import com.example.localization.EnglishStrings
import com.example.localization.UrduStrings
import com.example.model.AppRole
import com.example.model.CityRoute
import com.example.model.PakistanData
import com.example.model.PaymentMethod
import com.example.model.PeshawarData
import com.example.model.PeshawarLocation
import com.example.model.RideStatus
import com.example.model.VehicleCategory
import com.example.model.UserRole
import kotlinx.coroutines.Job
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BookingDraft(
    val activeCity: String = "Peshawar",
    val isCityToCity: Boolean = false,
    val pickup: PeshawarLocation = PeshawarData.intracityLocations[0],
    val dropoff: PeshawarLocation = PeshawarData.intracityLocations[6],
    val cityRoute: CityRoute = PeshawarData.cityToCityRoutes[0],
    val selectedCategory: VehicleCategory = VehicleCategory.ECONOMY_CAR,
    val offeredFarePkr: Int = 420,
    val paymentMethod: PaymentMethod = PaymentMethod.CASH,
    val note: String = "",
    val scheduledAtMillis: Long? = null,
    val passengerCount: Int = 1,
    val returnTripDiscount: Boolean = false,
    val hospitalPriority: Boolean = false,
    val promoCode: String = "",
    val discountPkr: Int = 0,
    val baseFareOverridesPkr: Map<String, Int> = emptyMap(),
    val liveRoute: OsrmRouteResult? = null,
    val isLoadingRoute: Boolean = false
) {
    val distanceKm: Double
        get() = if (isCityToCity) liveRoute?.takeIf { it.isLiveRoadRoute }?.distanceKm ?: cityRoute.distanceKm
        else liveRoute?.distanceKm ?: PeshawarData.distanceBetween(pickup, dropoff)

    val recommendedFarePkr: Int
        get() = (
            selectedCategory.estimateFare(
                distanceKm,
                baseFareOverridesPkr[selectedCategory.canonicalPrimary().id]
            ) * if (isCityToCity && returnTripDiscount) 0.9 else 1.0
        ).toInt().coerceAtLeast(minFarePkr)

    val minFarePkr: Int
        get() = selectedCategory.minimumFarePkr(isCityToCity)

    val effectiveDiscountPkr: Int
        get() = when (promoCode.uppercase()) {
            "SAFAR10" -> ((offeredFarePkr * 10) / 100).coerceAtLeast(10)
            "PEW50" -> 50
            else -> discountPkr
        }.coerceAtMost((offeredFarePkr - minFarePkr).coerceAtLeast(0))

    val finalOfferPkr: Int
        get() = (offeredFarePkr - effectiveDiscountPkr).coerceAtLeast(minFarePkr)
}

data class InAppAlertBanner(
    val id: Long = System.currentTimeMillis(),
    val title: String,
    val subtitle: String,
    val kind: String = "INFO" // "RIDE", "BID", "ARRIVED", "INFO"
)

data class SessionState(
    val isLoggedIn: Boolean = true,
    val phoneNumber: String = "",
    val userName: String = "",
    val currentRole: AppRole = AppRole.PASSENGER,
    val activeDriverId: Long = 1L,
    val isAdmin: Boolean = false,
    val toastMessage: String? = null
)

class SafarViewModel(
    private val repository: FirestoreSafarRepository,
    private val currentUserId: String,
    private val displayName: String,
    private val email: String,
    private val photoUrl: String = "",
    initialRole: AppRole = AppRole.PASSENGER,
    initialPhone: String = "",
    initialCity: String = "Peshawar"
) : ViewModel() {

    private val _session = MutableStateFlow(
        SessionState(
            isLoggedIn = true,
            phoneNumber = initialPhone,
            userName = displayName.ifBlank { "" },
            currentRole = initialRole.takeUnless { it == AppRole.ADMIN } ?: AppRole.PASSENGER
        )
    )
    val session: StateFlow<SessionState> = _session.asStateFlow()

    private val _draft = MutableStateFlow(
        BookingDraft(
            activeCity = initialCity,
            pickup = PakistanData.defaultPickupForCity(initialCity),
            dropoff = PakistanData.defaultDropoffForCity(initialCity)
        )
    )
    val draft: StateFlow<BookingDraft> = _draft.asStateFlow()

    private val _syncError = MutableStateFlow<String?>(null)
    val syncError: StateFlow<String?> = _syncError.asStateFlow()

    private val _cancelledRideIds = MutableStateFlow<Set<Long>>(emptySet())
    val cancelledRideIds: StateFlow<Set<Long>> = _cancelledRideIds.asStateFlow()

    private val _sessionRideId = MutableStateFlow<Long?>(null)
    val sessionRideId: StateFlow<Long?> = _sessionRideId.asStateFlow()

    private val _alertBanner = MutableStateFlow<InAppAlertBanner?>(null)
    val alertBanner: StateFlow<InAppAlertBanner?> = _alertBanner.asStateFlow()

    private var routeFetchJob: Job? = null
    private var bannerDismissJob: Job? = null
    private var isCreatingRide = false

    fun showAlertBanner(title: String, subtitle: String, kind: String = "INFO") {
        bannerDismissJob?.cancel()
        _alertBanner.value = InAppAlertBanner(
            id = System.currentTimeMillis(),
            title = title,
            subtitle = subtitle,
            kind = kind
        )
        bannerDismissJob = viewModelScope.launch {
            delay(4_500L)
            _alertBanner.value = null
        }
    }

    fun dismissAlertBanner() {
        bannerDismissJob?.cancel()
        _alertBanner.value = null
    }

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

    val userProfile: StateFlow<UserProfileDoc?> = repository.observeUserProfile(currentUserId)
        .catch { error ->
            val root = extractRootFirestoreError(error)
            _syncError.value = root.localizedMessage
            emit(null)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = null
        )

    private val _profileReady = MutableStateFlow(false)
    val profileReady: StateFlow<Boolean> = _profileReady.asStateFlow()

    val isPrivilegedAdmin: StateFlow<Boolean> = userProfile
        .map { profile ->
            UserRole.fromValue(profile?.role.orEmpty()) in
                setOf(UserRole.SUPER_ADMIN, UserRole.OFFICE_STAFF)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), false)

    val isSuperAdmin: StateFlow<Boolean> = userProfile
        .map { UserRole.fromValue(it?.role.orEmpty()) == UserRole.SUPER_ADMIN }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), false)

    private val _adminPinVerified = MutableStateFlow(false)

    val drivers: StateFlow<List<DriverEntity>> = isPrivilegedAdmin
        .flatMapLatest { repository.observeDrivers(currentUserId, it) }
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

    val ownedDrivers: StateFlow<List<DriverEntity>> = repository.observeOwnedDrivers(currentUserId)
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

    val allRides: StateFlow<List<RideRequestEntity>> = isPrivilegedAdmin
        .flatMapLatest { repository.observeRides(currentUserId, it) }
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

    val passengerRideCount: StateFlow<Int> = repository.observePassengerRideCount(currentUserId)
        .catch { error ->
            val root = extractRootFirestoreError(error)
            _syncError.value = root.localizedMessage
            emit(0)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = 0
        )

    val openRides: StateFlow<List<RideRequestEntity>> = allRides
        .map { rides -> rides.filter { it.status == RideStatus.OPEN.name } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    val allBids: StateFlow<List<BidEntity>> = isSuperAdmin
        .flatMapLatest { repository.observeBids(currentUserId, it) }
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

    val allMessages: StateFlow<List<RideMessageEntity>> = isSuperAdmin
        .flatMapLatest { repository.observeMessages(currentUserId, it) }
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

    val topUpRequests: StateFlow<List<WalletTopUpRequest>> = isSuperAdmin
        .flatMapLatest { repository.observeTopUpRequests(currentUserId, it) }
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

    val isCurrentUserBlocked: StateFlow<Boolean> = repository.observeUserProfile(currentUserId)
        .map { it?.blocked ?: false }
        .catch { emit(false) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = false
        )

    val allUsers: StateFlow<List<UserProfileDoc>> = isSuperAdmin
        .flatMapLatest { repository.observeAllUsers(currentUserId, it) }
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

    suspend fun loadDriverPrivateInfo(driverId: Long): DriverPrivateInfo? =
        repository.loadDriverPrivateInfo(driverId)

    suspend fun loadDriverPhoto(driverId: Long): String? =
        try {
            repository.loadDriverPhoto(driverId)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            _syncError.value = error.localizedMessage ?: "Could not load driver profile photo"
            null
        }

    init {
        _draft.update { it.copy(offeredFarePkr = it.recommendedFarePkr) }
        viewModelScope.launch {
            config.collect { appConfig ->
                _draft.update {
                    val overrides = mapOf(
                        "ECONOMY_CAR" to appConfig.economyBaseFarePkr,
                        "ECONOMY" to appConfig.miniBaseFarePkr,
                        "AC_RIDE" to appConfig.acRideBaseFarePkr,
                        "CITY_TO_CITY" to appConfig.cityToCityBaseFarePkr,
                        "RICKSHAW" to appConfig.rickshawBaseFarePkr,
                        "MOTO" to appConfig.motoBaseFarePkr
                    )
                    val updated = it.copy(baseFareOverridesPkr = overrides)
                    updated.copy(
                        offeredFarePkr = if (it.offeredFarePkr == it.recommendedFarePkr) {
                            updated.recommendedFarePkr
                        } else {
                            it.offeredFarePkr.coerceAtLeast(updated.minFarePkr)
                        }
                    )
                }
            }
        }
        refreshLiveRoadRoute()
        viewModelScope.launch {
            repository.ensureUserAndSeeded(
                uid = currentUserId,
                displayName = displayName,
                email = email,
                photoUrl = photoUrl,
            ).onSuccess {
                _profileReady.value = true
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
            ownedDrivers.collect { list ->
                if (list.isNotEmpty() && list.none { it.id == _session.value.activeDriverId }) {
                    _session.update { it.copy(activeDriverId = list.first().id) }
                }
            }
        }
    }

    private fun refreshLiveRoadRoute() {
        val current = _draft.value
        val pickup = current.pickup
        val dropoff = current.dropoff
        routeFetchJob?.cancel()
        val fallback = OsrmRoutingClient.estimateFallbackRoute(pickup, dropoff)
        _draft.update { draft ->
            val updated = draft.copy(liveRoute = fallback, isLoadingRoute = pickup.id != dropoff.id)
            updated.copy(offeredFarePkr = updated.recommendedFarePkr)
        }
        if (pickup.id == dropoff.id) return
        routeFetchJob = viewModelScope.launch {
            delay(300L) // Debounce rapid taps/GPS jitter on weak 3G/4G
            val result = OsrmRoutingClient.fetchRoute(pickup, dropoff)
            _draft.update { draft ->
                if (draft.pickup.id == pickup.id && draft.dropoff.id == dropoff.id &&
                    draft.pickup.lat == pickup.lat && draft.pickup.lon == pickup.lon &&
                    draft.dropoff.lat == dropoff.lat && draft.dropoff.lon == dropoff.lon
                ) {
                    val updated = draft.copy(liveRoute = result, isLoadingRoute = false)
                    updated.copy(offeredFarePkr = updated.recommendedFarePkr)
                } else {
                    draft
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
        if (role == AppRole.ADMIN && (!_adminPinVerified.value || !isPrivilegedAdmin.value)) return
        _session.update { it.copy(currentRole = role) }
        if (role != AppRole.ADMIN) _adminPinVerified.value = false
        viewModelScope.launch {
            repository.updateUserPreference(activeRole = role.name)
        }
    }

    fun requestAdminAccess(pin: String) {
        viewModelScope.launch {
            val profileRole = UserRole.fromValue(userProfile.value?.role.orEmpty())
            if (profileRole !in setOf(UserRole.SUPER_ADMIN, UserRole.OFFICE_STAFF)) {
                showToast("Admin access is not available for this account")
                return@launch
            }
            if (pin.length != 6 || pin.any { !it.isDigit() }) {
                showToast("Enter the 6-digit Office PIN")
                return@launch
            }
            try {
                if (repository.verifyOfficePin(pin)) {
                    _adminPinVerified.value = true
                    switchRole(AppRole.ADMIN)
                } else {
                    showToast("Incorrect Office PIN")
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                showToast(error.localizedMessage ?: "Could not verify Office PIN")
            }
        }
    }

    fun updateProfile(name: String, phone: String) {
        viewModelScope.launch {
            repository.updateUserProfile(name, phone)
                .onSuccess {
                    _session.update { it.copy(userName = name.trim(), phoneNumber = phone.trim()) }
                    showToast("Profile saved")
                }
                .onFailure { error ->
                    showToast(error.localizedMessage ?: "Could not save profile")
                }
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

    /**
     * Called automatically when mobile signal returns after a drop, when the user taps Retry,
     * or when returning from background to ensure Firestore & live route stay fresh.
     */
    fun onNetworkReconnected(showFeedbackToast: Boolean = false) {
        val isUr = config.value.activeLanguage == "ur"
        _syncError.value = null
        viewModelScope.launch {
            repository.forceReconnectNetwork().onFailure { error ->
                _syncError.value = error.localizedMessage ?: "Could not reconnect to Firestore"
            }
            if (_draft.value.pickup.id != _draft.value.dropoff.id) {
                refreshLiveRoadRoute()
            }
            if (showFeedbackToast) {
                showToast(
                    if (isUr) "دوبارہ رابطے کی کوشش ہو گئی • ڈیٹا اپ ڈیٹ ہو رہا ہے"
                    else "Reconnecting & syncing live data..."
                )
            }
        }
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
            val routePickup = if (enabled && !current.isCityToCity) {
                locationForCityEndpoint(current.cityRoute.fromEn)
            } else if (!enabled && current.isCityToCity) {
                PakistanData.defaultPickupForCity(current.activeCity)
            } else {
                current.pickup
            }
            val routeDropoff = if (enabled && !current.isCityToCity) {
                locationForCityEndpoint(current.cityRoute.toEn)
            } else if (!enabled && current.isCityToCity) {
                PakistanData.defaultDropoffForCity(current.activeCity)
            } else {
                current.dropoff
            }
            val updated = current.copy(
                activeCity = if (enabled && !current.isCityToCity) {
                    PakistanData.detectCityForCoordinates(routePickup.lat, routePickup.lon)
                } else {
                    current.activeCity
                },
                isCityToCity = enabled,
                selectedCategory = nextCat,
                pickup = routePickup,
                dropoff = routeDropoff,
                passengerCount = if (enabled) current.passengerCount else 1,
                returnTripDiscount = enabled && current.returnTripDiscount,
                liveRoute = if (enabled != current.isCityToCity) null else current.liveRoute
            )
            updated.copy(offeredFarePkr = updated.recommendedFarePkr)
        }
        refreshLiveRoadRoute()
    }

    fun selectActiveCity(cityName: String, movePickupToCity: Boolean = true) {
        val hub = PakistanData.findCityHubByName(cityName) ?: return
        _draft.update { current ->
            if (!movePickupToCity) {
                current.copy(activeCity = hub.nameEn)
            } else {
                val newPickup = PakistanData.defaultPickupForCity(hub.nameEn)
                val newDropoff = PakistanData.defaultDropoffForCity(hub.nameEn)
                val matchingRoute = PeshawarData.cityToCityRoutes.firstOrNull {
                    it.fromEn.contains(hub.nameEn, ignoreCase = true)
                } ?: current.cityRoute
                val updated = current.copy(
                    activeCity = hub.nameEn,
                    pickup = newPickup,
                    dropoff = newDropoff,
                    cityRoute = matchingRoute,
                    liveRoute = null
                )
                updated.copy(offeredFarePkr = updated.recommendedFarePkr)
            }
        }
        if (movePickupToCity && !_draft.value.isCityToCity) {
            refreshLiveRoadRoute()
        }
    }

    fun setPickup(loc: PeshawarLocation) {
        val detectedCity = PakistanData.detectCityForCoordinates(loc.lat, loc.lon)
        _draft.update { current ->
            val updated = current.copy(
                pickup = loc,
                activeCity = detectedCity,
                cityRoute = if (current.isCityToCity) {
                    cityRouteForEndpoints(current.cityRoute, loc, current.dropoff)
                } else {
                    current.cityRoute
                }
            )
            updated.copy(offeredFarePkr = updated.recommendedFarePkr)
        }
        refreshLiveRoadRoute()
    }

    fun setDropoff(loc: PeshawarLocation) {
        _draft.update { current ->
            val updated = current.copy(
                dropoff = loc,
                cityRoute = if (current.isCityToCity) {
                    cityRouteForEndpoints(current.cityRoute, current.pickup, loc)
                } else {
                    current.cityRoute
                }
            )
            updated.copy(offeredFarePkr = updated.recommendedFarePkr)
        }
        refreshLiveRoadRoute()
    }

    fun swapLocations() {
        _draft.update { current ->
            if (current.isCityToCity) {
                val r = current.cityRoute
                val swappedRoute = r.copy(
                    fromEn = r.toEn,
                    fromUr = r.toUr,
                    toEn = r.fromEn,
                    toUr = r.fromUr
                )
                current.copy(
                    cityRoute = swappedRoute,
                    pickup = locationForCityEndpoint(swappedRoute.fromEn),
                    dropoff = locationForCityEndpoint(swappedRoute.toEn),
                    liveRoute = null
                )
            } else {
                current.copy(pickup = current.dropoff, dropoff = current.pickup)
            }
        }
        refreshLiveRoadRoute()
    }

    fun setCityRoute(route: CityRoute) {
        _draft.update { current ->
            val pickup = locationForCityEndpoint(route.fromEn)
            val dropoff = locationForCityEndpoint(route.toEn)
            val updated = current.copy(
                activeCity = PakistanData.detectCityForCoordinates(pickup.lat, pickup.lon),
                pickup = pickup,
                dropoff = dropoff,
                cityRoute = route,
                liveRoute = null
            )
            updated.copy(offeredFarePkr = updated.recommendedFarePkr)
        }
        refreshLiveRoadRoute()
    }

    fun selectRouteAlternative(index: Int) {
        _draft.update { current ->
            val route = current.liveRoute ?: return@update current
            val selectedRoute = route.selectRouteOption(index) ?: return@update current
            val updated = current.copy(liveRoute = selectedRoute)
            updated.copy(offeredFarePkr = updated.recommendedFarePkr)
        }
    }

    fun selectVehicleCategory(category: VehicleCategory) {
        _draft.update { current ->
            val isIntercity = category == VehicleCategory.CITY_TO_CITY
            val enteringIntercity = isIntercity && !current.isCityToCity
            val pickup = if (enteringIntercity) locationForCityEndpoint(current.cityRoute.fromEn) else current.pickup
            val dropoff = if (enteringIntercity) locationForCityEndpoint(current.cityRoute.toEn) else current.dropoff
            val updated = current.copy(
                activeCity = if (enteringIntercity) PakistanData.detectCityForCoordinates(pickup.lat, pickup.lon) else current.activeCity,
                selectedCategory = category,
                isCityToCity = isIntercity,
                pickup = pickup,
                dropoff = dropoff,
                passengerCount = if (isIntercity) current.passengerCount else 1,
                returnTripDiscount = isIntercity && current.returnTripDiscount,
                liveRoute = if (enteringIntercity) null else current.liveRoute
            )
            updated.copy(offeredFarePkr = updated.recommendedFarePkr)
        }
        refreshLiveRoadRoute()
    }

    private fun locationForCityEndpoint(endpoint: String): PeshawarLocation {
        val locations = PeshawarData.intracityLocations + PakistanData.majorCityHubs.flatMap { it.landmarks }
        val normalized = endpoint.trim().lowercase()
        locations.firstOrNull { it.nameEn.trim().lowercase() == normalized }?.let { return it }

        val parenthetical = Regex("\\(([^)]+)\\)").find(endpoint)?.groupValues?.getOrNull(1)?.trim()
        if (!parenthetical.isNullOrBlank()) {
            locations.firstOrNull {
                it.nameEn.contains(parenthetical, ignoreCase = true) ||
                    it.landmarkEn.contains(parenthetical, ignoreCase = true)
            }?.let { return it }
        }

        val hub = PakistanData.findCityHubByName(endpoint) ?: PakistanData.majorCityHubs.firstOrNull {
            it.nameEn.contains(endpoint, ignoreCase = true) ||
                endpoint.contains(it.nameEn, ignoreCase = true)
        }
        if (hub != null) {
            val landmarks = PakistanData.landmarksForCity(hub.nameEn)
            return landmarks.firstOrNull { it.nameEn.contains(endpoint, ignoreCase = true) }
                ?: PakistanData.defaultPickupForCity(hub.nameEn)
        }

        return locations.firstOrNull { it.nameEn.contains(endpoint, ignoreCase = true) }
            ?: PakistanData.defaultPickupForCity(PakistanData.detectCityForCoordinates(_draft.value.pickup.lat, _draft.value.pickup.lon))
    }

    private fun cityRouteForEndpoints(
        existing: CityRoute,
        pickup: PeshawarLocation,
        dropoff: PeshawarLocation
    ): CityRoute {
        val distanceKm = OsrmRoutingClient.estimateFallbackRoute(pickup, dropoff).distanceKm
        val durationMinutes = (distanceKm / 55.0 * 60.0).toInt().coerceAtLeast(4)
        val hours = durationMinutes / 60
        val minutes = durationMinutes % 60
        return existing.copy(
            id = "custom_${pickup.id}_${dropoff.id}",
            fromEn = pickup.nameEn,
            fromUr = pickup.nameUr,
            toEn = dropoff.nameEn,
            toUr = dropoff.nameUr,
            distanceKm = distanceKm,
            durationLabelEn = if (hours > 0) "${hours}h ${minutes}m" else "${durationMinutes}m",
            durationLabelUr = if (hours > 0) "$hours گھنٹے $minutes منٹ" else "$durationMinutes منٹ"
        )
    }

    fun adjustOfferedFare(delta: Int) {
        _draft.update { current ->
            current.copy(offeredFarePkr = (current.offeredFarePkr + delta).coerceAtLeast(current.minFarePkr))
        }
    }

    fun setOfferedFare(amount: Int) {
        _draft.update { it.copy(offeredFarePkr = amount.coerceAtLeast(it.minFarePkr)) }
    }

    fun setPaymentMethod(method: PaymentMethod) {
        _draft.update { it.copy(paymentMethod = method) }
    }

    fun setNote(note: String) {
        _draft.update { it.copy(note = note) }
    }

    fun setSchedule(millis: Long?) {
        _draft.update { it.copy(scheduledAtMillis = millis?.takeIf { it > 0L }) }
    }

    fun setPassengerCount(count: Int) {
        _draft.update { it.copy(passengerCount = count.coerceIn(1, 4)) }
    }

    fun setReturnTripDiscount(enabled: Boolean) {
        _draft.update { current ->
            val updated = current.copy(returnTripDiscount = current.isCityToCity && enabled)
            updated.copy(
                offeredFarePkr = if (current.offeredFarePkr == current.recommendedFarePkr) {
                    updated.recommendedFarePkr
                } else {
                    current.offeredFarePkr.coerceAtLeast(updated.minFarePkr)
                }
            )
        }
    }

    fun setHospitalPriority(enabled: Boolean) {
        _draft.update { it.copy(hospitalPriority = enabled) }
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
                    offeredFarePkr = maxOf(ride.offeredFarePkr, category.minimumFarePkr(isCityToCity = true)),
                    paymentMethod = payment,
                    scheduledAtMillis = ride.scheduledAtMillis,
                    passengerCount = ride.passengerCount.coerceIn(1, 4),
                    returnTripDiscount = ride.returnTripDiscount,
                    hospitalPriority = ride.hospitalPriority,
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
                    offeredFarePkr = maxOf(ride.offeredFarePkr, category.minimumFarePkr(isCityToCity = false)),
                    paymentMethod = payment,
                    scheduledAtMillis = ride.scheduledAtMillis,
                    passengerCount = 1,
                    returnTripDiscount = false,
                    hospitalPriority = ride.hospitalPriority,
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
        if (isCreatingRide) return
        val d = _draft.value
        val s = _session.value
        val isUr = config.value.activeLanguage == "ur"

        if (isCurrentUserBlocked.value) {
            showToast(
                if (isUr) "آپ کا اکاؤنٹ ایڈمن نے معطل کر دیا ہے۔ بکنگ ممکن نہیں۔"
                else "Your account is suspended by Admin and cannot place bookings."
            )
            return
        }

        if (!d.isCityToCity && d.pickup.id == d.dropoff.id) {
            showToast(
                if (isUr) "پک اپ اور منزل الگ الگ منتخب کریں"
                else "Please choose different pickup & drop-off areas"
            )
            return
        }

        val appliedNote = if (d.promoCode.isNotEmpty() && d.effectiveDiscountPkr > 0) {
            val tag = "[${d.promoCode}: -Rs ${d.effectiveDiscountPkr}]"
            if (d.note.isBlank()) tag else "${d.note.trim()} $tag"
        } else {
            d.note
        }
        val rideCity = if (d.isCityToCity) {
            PakistanData.findCityHubByName(d.cityRoute.fromEn)?.nameEn ?: d.cityRoute.fromEn
        } else {
            d.activeCity.ifBlank { PakistanData.detectCityForCoordinates(d.pickup.lat, d.pickup.lon) }
        }
        val currentRideId = _sessionRideId.value
        val currentSessionRide = allRides.value.firstOrNull { it.id == currentRideId }
        val hasActiveSessionRide = currentRideId != null &&
            currentRideId !in _cancelledRideIds.value &&
            (currentSessionRide == null || currentSessionRide.status in setOf(
                        RideStatus.OPEN.name,
                        RideStatus.ACCEPTED.name,
                        RideStatus.ARRIVED.name,
                        RideStatus.IN_PROGRESS.name
                    ))
        if (false && hasActiveSessionRide) {
            showToast(
                if (isUr) "پہلے موجودہ سفر مکمل یا منسوخ کریں"
                else "Please complete or cancel your active ride first"
            )
            return
        }

        isCreatingRide = true
        viewModelScope.launch {
            try {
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
                    note = appliedNote,
                    city = rideCity,
                    passengerPhotoUrl = photoUrl,
                    scheduledAtMillis = d.scheduledAtMillis,
                    passengerCount = if (d.isCityToCity) d.passengerCount.coerceIn(1, 4) else 1,
                    returnTripDiscount = d.isCityToCity && d.returnTripDiscount,
                    hospitalPriority = d.hospitalPriority
                ).onSuccess { rideId ->
                    _sessionRideId.value = rideId
                    _draft.update {
                        it.copy(
                            note = "",
                            promoCode = "",
                            discountPkr = 0,
                            scheduledAtMillis = null,
                            passengerCount = 1,
                            returnTripDiscount = false,
                            hospitalPriority = false
                        )
                    }
                    showToast(if (isUr) "درخواست لائیو ڈرائیورز کو بھیج دی گئی!" else "Ride live in Driver Mode!")
                }.onFailure {
                    showToast(if (isUr) "درخواست بھیجنے میں مسئلہ آیا، دوبارہ کوشش کریں" else "Could not create ride. Please try again.")
                }
            } finally {
                isCreatingRide = false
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
                    _cancelledRideIds.update { it + rideId }
                    if (_sessionRideId.value == rideId) _sessionRideId.value = null
                    showToast(if (isUr) "سفر منسوخ ہو گیا" else "Ride cancelled")
                }
                .onFailure {
                    showToast(if (isUr) "منسوخ کرنے میں مسئلہ آیا" else "Could not cancel ride. Please retry.")
                }
        }
    }

    fun advanceRide(rideId: Long, status: RideStatus) {
        val isUr = config.value.activeLanguage == "ur"
        viewModelScope.launch {
            repository.advanceRideStatus(rideId, status)
                .onSuccess {
                    if (status == RideStatus.COMPLETED) {
                        showToast(
                            if (isUr) "سفر مکمل! مفت ٹرائل یا والیٹ کمیشن اپ ڈیٹ ہو گیا۔"
                            else "Trip completed! Free trial / wallet updated."
                        )
                    }
                }
                .onFailure {
                    showToast(if (isUr) "اسٹیٹس اپ ڈیٹ نہیں ہو سکا" else "Could not update trip status. Please retry.")
                }
        }
    }

    fun updateDriverLocation(rideId: Long, latitude: Double, longitude: Double) {
        viewModelScope.launch {
            repository.updateDriverLocation(rideId, latitude, longitude)
                .onFailure {
                    showToast(
                        if (config.value.activeLanguage == "ur") {
                            "ڈرائیور کی لوکیشن اپ ڈیٹ نہیں ہو سکی"
                        } else {
                            "Could not update driver location."
                        }
                    )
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

    fun rateCompletedRideAsDriver(rideId: Long, stars: Int) {
        val isUr = config.value.activeLanguage == "ur"
        viewModelScope.launch {
            repository.rateRideAsDriver(rideId, stars)
                .onSuccess {
                    showToast(if (isUr) "مسافر کو ریٹ کرنے کا شکریہ!" else "Thanks for rating your passenger!")
                }
                .onFailure {
                    showToast(if (isUr) "ریٹنگ محفوظ نہیں ہو سکی" else "Could not save passenger rating.")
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
            if (!com.example.model.DriverCommissionRules.canGoOnline(
                    isApproved = driver.isApproved,
                    isBlocked = driver.isBlocked,
                    walletBalancePkr = driver.walletBalancePkr,
                    freeIntracityLeft = driver.freeIntracityLeft,
                    freeCityToCityLeft = driver.freeCityToCityLeft
                ) && online
            ) {
                showToast(
                    if (isUr) "مفت ٹرائل ختم! آن لائن ہونے کے لیے کم از کم Rs ${PeshawarData.MIN_DRIVER_WALLET_PKR} بیلنس ضروری ہے"
                    else "Free trial used! Minimum Rs ${PeshawarData.MIN_DRIVER_WALLET_PKR} balance required to go Online"
                )
                return@launch
            }
            repository.toggleDriverOnline(driver.id, online)
        }
    }

    fun driverAcceptOfferedFare(ride: RideRequestEntity, driver: DriverEntity) {
        val isUr = config.value.activeLanguage == "ur"
        if (!driver.isApproved || driver.isBlocked) {
            showToast(if (isUr) "ایڈمن کی منظوری باقی ہے" else "Pending Admin Approval")
            return
        }
        val canAccept = com.example.model.DriverCommissionRules.canAcceptRide(
            isCityToCity = ride.isCityToCity,
            walletBalancePkr = driver.walletBalancePkr,
            freeIntracityLeft = driver.freeIntracityLeft,
            freeCityToCityLeft = driver.freeCityToCityLeft
        )
        if (!canAccept) {
            showToast(
                if (isUr) "اس قسم کی مفت رائیڈز ختم! کم از کم Rs ${PeshawarData.MIN_DRIVER_WALLET_PKR} ٹاپ اپ کروائیں"
                else "Free trial used for this ride type. Top up at least Rs ${PeshawarData.MIN_DRIVER_WALLET_PKR}."
            )
            return
        }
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
        if (!driver.isApproved || driver.isBlocked) {
            showToast(if (isUr) "ایڈمن کی منظوری باقی ہے" else "Pending Admin Approval")
            return
        }
        val canBid = com.example.model.DriverCommissionRules.canAcceptRide(
            isCityToCity = ride.isCityToCity,
            walletBalancePkr = driver.walletBalancePkr,
            freeIntracityLeft = driver.freeIntracityLeft,
            freeCityToCityLeft = driver.freeCityToCityLeft
        )
        if (!canBid) {
            showToast(
                if (isUr) "اس قسم کی مفت رائیڈز ختم! کم از کم Rs ${PeshawarData.MIN_DRIVER_WALLET_PKR} ٹاپ اپ کروائیں"
                else "Free trial used for this ride type. Top up at least Rs ${PeshawarData.MIN_DRIVER_WALLET_PKR}."
            )
            return
        }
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

    fun submitTopUpRequest(
        driverId: Long,
        amountPkr: Int,
        method: String,
        referenceTid: String,
        proofImageBase64: String? = null
    ) {
        val isUr = config.value.activeLanguage == "ur"
        viewModelScope.launch {
            repository.submitTopUpRequest(driverId, amountPkr, method, referenceTid, proofImageBase64)
                .onSuccess {
                    showToast(
                        if (isUr) "Rs $amountPkr ٹاپ اپ درخواست ایڈمن کو بھیج دی گئی"
                        else "Top-up request for Rs $amountPkr sent for Admin approval"
                    )
                }
                .onFailure { err ->
                    showToast(
                        err.localizedMessage ?: if (isUr) "ٹاپ اپ درخواست ناکام رہی" else "Could not submit top-up request."
                    )
                }
        }
    }

    fun reviewTopUpRequest(request: WalletTopUpRequest, approve: Boolean) {
        if (!isSuperAdmin.value) {
            showToast("Only super admins can review wallet top-ups")
            return
        }
        val isUr = config.value.activeLanguage == "ur"
        viewModelScope.launch {
            repository.reviewTopUpRequest(request, approve)
                .onSuccess {
                    showToast(
                        if (approve) {
                            if (isUr) "${request.driverName} کے والیٹ میں Rs ${request.amountPkr} شامل کر دیے گئے"
                            else "Approved Rs ${request.amountPkr} for ${request.driverName}"
                        } else {
                            if (isUr) "ٹاپ اپ درخواست مسترد کر دی گئی"
                            else "Top-up request rejected"
                        }
                    )
                }
                .onFailure {
                    showToast(if (isUr) "کارروائی مکمل نہیں ہو سکی" else "Could not review top-up request.")
                }
        }
    }

    // Admin Actions
    fun updateCommissionRate(percent: Int) {
        if (!isSuperAdmin.value) {
            showToast("Only super admins can update commission")
            return
        }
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

    fun updateBaseFare(category: String, amountPkr: Int) {
        if (!isSuperAdmin.value) {
            showToast("Only super admins can update fares")
            return
        }
        viewModelScope.launch {
            repository.updateBaseFare(category, amountPkr)
                .onSuccess { showToast("$category base fare updated") }
                .onFailure { error ->
                    showToast(error.localizedMessage ?: "Could not update base fare")
                }
        }
    }

    fun approveDriver(driverId: Long) {
        if (!isPrivilegedAdmin.value) {
            showToast("Admin access is required to approve driver KYC")
            return
        }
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
        if (!isSuperAdmin.value) {
            showToast("Only super admins can block drivers")
            return
        }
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

    fun toggleBlockUser(user: UserProfileDoc) {
        if (!isSuperAdmin.value) {
            showToast("Only super admins can manage users")
            return
        }
        val isUr = config.value.activeLanguage == "ur"
        val targetUid = user.id.ifBlank { user.userId }
        if (targetUid == currentUserId) {
            showToast(if (isUr) "آپ اپنا اکاؤنٹ بلاک نہیں کر سکتے" else "Cannot suspend your own Admin account")
            return
        }
        viewModelScope.launch {
            val nextBlocked = !user.blocked
            repository.setUserBlocked(targetUid, nextBlocked)
                .onSuccess {
                    showToast(
                        if (nextBlocked) {
                            if (isUr) "${user.displayName} معطل ہو گیا" else "${user.displayName} suspended"
                        } else {
                            if (isUr) "${user.displayName} بحال ہو گیا" else "${user.displayName} restored"
                        }
                    )
                }
                .onFailure {
                    showToast(if (isUr) "صارف کا اسٹیٹس تبدیل نہیں ہو سکا" else "Could not update user status.")
                }
        }
    }

    fun updateUserRole(user: UserProfileDoc, role: String) {
        if (!isSuperAdmin.value) {
            showToast("Only super admins can manage staff roles")
            return
        }
        val targetUid = user.id.ifBlank { user.userId }
        if (targetUid == currentUserId) {
            showToast("You cannot change your own role")
            return
        }
        viewModelScope.launch {
            repository.setUserRole(targetUid, role)
                .onFailure { error ->
                    showToast(error.localizedMessage ?: "Could not update user role")
                }
        }
    }

    fun sendRideMessage(rideId: Long, senderRole: String, senderName: String, text: String) {
        viewModelScope.launch {
            repository.sendRideMessage(rideId, senderRole, senderName, text)
                .onFailure {
                    showToast(
                        if (config.value.activeLanguage == "ur") {
                            "پیغام بھیجا نہیں جا سکا"
                        } else {
                            "Could not send message. Please try again."
                        }
                    )
                }
        }
    }

    fun registerDriver(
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
        autoApproveIfAdmin: Boolean = false,
        city: String = "Peshawar",
        onResult: (Boolean) -> Unit = {}
    ) {
        val isUr = config.value.activeLanguage == "ur"
        val approveNow = isSuperAdmin.value && autoApproveIfAdmin
        if (autoApproveIfAdmin && !approveNow) {
            showToast("Only super admins can add approved drivers")
            onResult(false)
            return
        }
        viewModelScope.launch {
            repository.registerNewDriver(
                name = name,
                phone = phone,
                category = category,
                model = model,
                year = year,
                plate = plate,
                cnicNumber = cnicNumber,
                licenseNumber = licenseNumber,
                licenseExpiryDate = licenseExpiryDate,
                dateOfBirth = dateOfBirth,
                serviceType = serviceType,
                verificationDocuments = verificationDocuments,
                autoApproveForAdmin = approveNow,
                city = city
            )
                .onSuccess {
                    onResult(true)
                    showToast(
                        if (approveNow) {
                            if (isUr) "نیا ڈرائیور ${name.trim()} شامل اور منظور کر دیا گیا!"
                            else "Driver ${name.trim()} added & approved!"
                        } else {
                            if (isUr) "درخواست جمع ہو گئی! ایڈمن کی منظوری کے بعد آپ آن لائن ہو سکیں گے۔"
                            else "Application submitted! Waiting for Admin approval."
                        }
                    )
                }
                .onFailure {
                    onResult(false)
                    showToast(if (isUr) "درخواست جمع نہیں ہو سکی" else "Could not submit driver registration.")
                }
        }
    }

    override fun onCleared() {
        routeFetchJob?.cancel()
        routeFetchJob = null
        bannerDismissJob?.cancel()
        bannerDismissJob = null
        super.onCleared()
    }
}

