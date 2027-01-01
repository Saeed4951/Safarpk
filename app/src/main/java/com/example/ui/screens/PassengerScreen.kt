package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.FlightTakeoff
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Store
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TextButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.db.BidEntity
import com.example.data.db.DriverEntity
import com.example.data.db.RideMessageEntity
import com.example.data.db.RideRequestEntity
import com.example.data.maps.DeviceLocationHelper
import com.example.data.maps.GpsLocationResult
import com.example.data.maps.NominatimGeocodingClient
import com.example.data.firebase.UserProfileDoc
import com.example.localization.AppStrings
import com.example.model.AppRole
import com.example.model.BidStatus
import com.example.model.CityRoute
import com.example.model.PaymentMethod
import com.example.model.PeshawarData
import com.example.model.PeshawarLocation
import com.example.model.RideStatus
import com.example.model.VehicleCategory
import com.example.ui.BookingDraft
import com.example.ui.components.DriverAvatar
import com.example.ui.components.DriverProfileBottomSheet
import com.example.ui.components.DriverProfileInfo
import com.example.ui.components.EnterRouteFullScreenModal
import com.example.ui.components.InDrivePassengerBookingHome
import com.example.ui.components.PeshawarInteractiveMap
import com.example.ui.components.RatingChip
import com.example.ui.components.RideChatBottomSheet
import com.example.ui.components.VehicleIllustration
import com.example.ui.components.WhatsAppGreen
import com.example.ui.components.openPhoneDialer
import com.example.ui.components.openWhatsAppChat
import com.example.ui.components.shareLiveTripText
import com.example.ui.util.RideAlertHelper
import com.example.ui.theme.SafarAmber
import com.example.ui.theme.SafarEmerald
import com.example.ui.theme.SafarEmeraldVibrant
import com.example.ui.theme.SafarLime
import com.example.ui.theme.SafarLimeInk
import com.example.ui.theme.SafarRed
import com.example.ui.theme.SafarSky
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PassengerScreen(
    strings: AppStrings,
    draft: BookingDraft,
    drivers: List<DriverEntity>,
    rides: List<RideRequestEntity>,
    sessionRideId: Long? = null,
    cancelledRideIds: Set<Long> = emptySet(),
    allBids: List<BidEntity>,
    allMessages: List<RideMessageEntity>,
    activeTab: Int, // 0 = Ride, 1 = Trips
    onSetCityToCity: (Boolean) -> Unit,
    onSetPickup: (PeshawarLocation) -> Unit,
    onSetDropoff: (PeshawarLocation) -> Unit,
    onSwapLocations: () -> Unit,
    onSetCityRoute: (CityRoute) -> Unit,
    onSelectCategory: (VehicleCategory) -> Unit,
    onSelectRouteAlternative: (Int) -> Unit = {},
    onAdjustFare: (Int) -> Unit,
    onSetFare: (Int) -> Unit,
    onSetPayment: (PaymentMethod) -> Unit,
    onSetNote: (String) -> Unit,
    onApplyPromo: (String) -> Unit,
    onClearPromo: () -> Unit,
    onRequestRide: () -> Unit,
    onAcceptBid: (BidEntity) -> Unit,
    onDeclineBid: (Long) -> Unit,
    onCancelRide: (Long, String) -> Unit,
    onRateRide: (Long, Int) -> Unit,
    onBookAgain: (RideRequestEntity) -> Unit,
    onSendMessage: (Long, String) -> Unit,
    isAccountSuspended: Boolean = false,
    currentRole: AppRole = AppRole.PASSENGER,
    canAccessAdmin: Boolean = false,
    userProfile: UserProfileDoc? = null,
    profileReady: Boolean = false,
    totalPassengerRides: Int = 0,
    onUpdateProfile: (String, String) -> Unit = { _, _ -> },
    darkTheme: Boolean = false,
    isNetworkConnected: Boolean = true,
    connectionState: com.example.ui.util.NetworkConnectionState = if (isNetworkConnected) com.example.ui.util.NetworkConnectionState.ONLINE else com.example.ui.util.NetworkConnectionState.OFFLINE,
    onRetryNetwork: () -> Unit = {},
    onRoleSelected: (AppRole) -> Unit = {},
    onToggleLanguage: () -> Unit = {},
    onToggleDarkTheme: () -> Unit = {},
    onLogout: () -> Unit = {},
    onSelectCity: (String) -> Unit = {},
    onShowAlertBanner: (title: String, subtitle: String, kind: String) -> Unit = { _, _, _ -> },
    onLoadDriverPhoto: suspend (Long) -> String? = { null },
    onSetSchedule: (Long?) -> Unit = {},
    onSetPassengerCount: (Int) -> Unit = {},
    onSetReturnTripDiscount: (Boolean) -> Unit = {},
    onSetHospitalPriority: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    var selectingField by remember { mutableStateOf<String?>(null) } // "pickup", "dropoff", "city"
    var showRouteModal by remember { mutableStateOf(false) }
    var routeModalFocusField by remember { mutableStateOf("TO") }
    var routeModalDestinationChosen by remember { mutableStateOf(false) }
    var showFareControls by remember { mutableStateOf(false) }
    var returnToRouteModalAfterMapPick by remember { mutableStateOf(false) }
    var autoAcceptOffer by remember { mutableStateOf(false) }
    var autoAcceptedRideId by remember { mutableStateOf<Long?>(null) }
    var mapPickMode by remember { mutableStateOf<String?>(null) } // "FROM" or "TO"
    var isConfirmingMapPick by remember { mutableStateOf(false) }
    var showChatSheet by remember { mutableStateOf(false) }
    var showSafetySheet by remember { mutableStateOf(false) }
    var cancelTargetRideId by remember { mutableStateOf<Long?>(null) }
    var viewingProfile by remember { mutableStateOf<DriverProfileInfo?>(null) }
    var activeRideDriverPhoto by remember { mutableStateOf("") }
    var isLocatingGps by remember { mutableStateOf(false) }
    var gpsStatusMessage by remember { mutableStateOf<String?>(null) }
    var showOpenLocationSettings by remember { mutableStateOf(false) }
    var hasAutoDetectedPickup by remember { mutableStateOf(false) }

    fun fetchAndApplyGpsPickup() {
        if (isLocatingGps) return
        isLocatingGps = true
        gpsStatusMessage = null
        showOpenLocationSettings = false
        coroutineScope.launch {
            when (val result = DeviceLocationHelper.fetchCurrentPickupLocation(context)) {
                is GpsLocationResult.Success -> {
                    onSelectCity(result.cityName)
                    onSetPickup(result.location)
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    gpsStatusMessage = if (strings.isUrdu) {
                        "لائیو لوکیشن سیٹ ہو گئی: ${result.location.nameUr} (${result.cityName})"
                    } else {
                        "GPS pickup set: ${result.location.nameEn} (${result.cityName})"
                    }
                }
                GpsLocationResult.PermissionDenied -> {
                    gpsStatusMessage = if (strings.isUrdu) {
                        "براہِ کرم لوکیشن کی اجازت دیں یا نقشے پر جگہ منتخب کریں"
                    } else {
                        "Please allow location permission or pick an area on the map"
                    }
                }
                GpsLocationResult.GpsDisabled -> {
                    showOpenLocationSettings = true
                    gpsStatusMessage = if (strings.isUrdu) {
                        "فون کا GPS بند ہے۔ لوکیشن آن کریں"
                    } else {
                        "Device GPS is off. Turn on Location to use live pickup"
                    }
                }
                GpsLocationResult.Unavailable -> {
                    gpsStatusMessage = if (strings.isUrdu) {
                        "ابھی GPS سگنل نہیں ملا۔ باہر جائیں یا علاقہ منتخب کریں"
                    } else {
                        "Could not get GPS signal right now. Try again or pick manually"
                    }
                }
            }
            isLocatingGps = false
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            fetchAndApplyGpsPickup()
        } else {
            gpsStatusMessage = if (strings.isUrdu) {
                "لوکیشن کی اجازت مسترد ہوئی۔ علاقہ لسٹ یا نقشے سے منتخب کریں"
            } else {
                "Location permission denied. You can still pick on the map"
            }
        }
    }

    fun onUseGpsClicked(provideFeedback: Boolean = true) {
        if (provideFeedback) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
        if (DeviceLocationHelper.hasLocationPermission(context)) {
            fetchAndApplyGpsPickup()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    LaunchedEffect(showRouteModal, activeTab) {
        if (activeTab == 0) {
            val shouldAutoDetectPickup = showRouteModal || !hasAutoDetectedPickup
            if (shouldAutoDetectPickup) {
                hasAutoDetectedPickup = true
                if (!DeviceLocationHelper.isGpsLocation(draft.pickup)) {
                    onUseGpsClicked(provideFeedback = false)
                }
            }
        }
    }

    if (activeTab == 1) {
        PassengerHistoryTab(
            strings = strings,
            rides = rides,
            drivers = drivers,
            onBookAgain = onBookAgain,
            modifier = modifier
        )
        return
    }

    val activeRide = sessionRideId
        ?.let { currentRideId -> rides.firstOrNull { it.id == currentRideId } }
        ?.takeIf { ride ->
            ride.id !in cancelledRideIds && ride.status in setOf(
                RideStatus.OPEN.name,
                RideStatus.ACCEPTED.name,
                RideStatus.ARRIVED.name,
                RideStatus.IN_PROGRESS.name
            )
        }
    LaunchedEffect(activeRide?.acceptedDriverId) {
        activeRideDriverPhoto = activeRide?.acceptedDriverId
            ?.let { onLoadDriverPhoto(it).orEmpty() }
            .orEmpty()
    }
    LaunchedEffect(viewingProfile?.driverId) {
        val profile = viewingProfile ?: return@LaunchedEffect
        val driverId = profile.driverId ?: return@LaunchedEffect
        val photo = onLoadDriverPhoto(driverId)
        if (!photo.isNullOrBlank() && viewingProfile?.driverId == driverId) {
            viewingProfile = viewingProfile?.copy(driverPhotoBase64 = photo)
        }
    }
    val unratedCompletedRide = if (activeRide == null) {
        rides.firstOrNull {
            it.id == sessionRideId &&
                it.status == RideStatus.COMPLETED.name &&
                it.passengerRating == 0 &&
                it.acceptedDriverId != null
        }
    } else null

    val incomingBids = remember(activeRide, allBids) {
        if (activeRide == null) emptyList()
        else allBids.filter { it.rideId == activeRide.id && it.status == BidStatus.PENDING.name }
    }

    LaunchedEffect(activeRide?.id, incomingBids.map { it.id }, autoAcceptOffer) {
        val ride = activeRide ?: return@LaunchedEffect
        if (!autoAcceptOffer || ride.status != RideStatus.OPEN.name || autoAcceptedRideId == ride.id) {
            return@LaunchedEffect
        }
        val firstPendingBid = incomingBids.minByOrNull { it.createdAt } ?: return@LaunchedEffect
        autoAcceptedRideId = ride.id
        autoAcceptOffer = false
        onAcceptBid(firstPendingBid)
    }

    val realOnlineDriversInCat = remember(drivers, draft.selectedCategory, draft.isCityToCity, draft.activeCity) {
        drivers.count {
            it.isApproved && !it.isBlocked && it.isOnline &&
                com.example.model.PakistanData.matchesDriverCity(
                    isCityToCity = draft.isCityToCity,
                    rideCity = draft.activeCity,
                    driverCity = it.city
                ) &&
                com.example.model.DriverCommissionRules.canAcceptRide(
                    isCityToCity = draft.isCityToCity,
                    walletBalancePkr = it.walletBalancePkr,
                    freeIntracityLeft = it.freeIntracityLeft,
                    freeCityToCityLeft = it.freeCityToCityLeft
                ) &&
                draft.selectedCategory.matchesCategoryId(it.vehicleCategory)
        }
    }

    // Play sound + top banner + system notification when assigned driver ARRIVES
    var lastObservedRideStatus by remember(activeRide?.id) { mutableStateOf<String?>(null) }
    LaunchedEffect(activeRide?.id, activeRide?.status) {
        val ride = activeRide ?: return@LaunchedEffect
        val prev = lastObservedRideStatus
        lastObservedRideStatus = ride.status
        if ((prev == null || prev != RideStatus.ARRIVED.name) && ride.status == RideStatus.ARRIVED.name) {
            val title = if (strings.isUrdu) "آپ کا ڈرائیور پہنچ گیا ہے" else "Your driver has arrived"
            val body = if (strings.isUrdu) {
                "ڈرائیور پک اپ پوائنٹ پر آپ کا انتظار کر رہے ہیں"
            } else {
                "Your driver is waiting at your pickup point"
            }
            RideAlertHelper.playDriverArrivedChime()
            RideAlertHelper.showDriverArrivedNotification(context, title, body, ride.id)
            onShowAlertBanner(title, body, "ARRIVED")
        }
    }
    LaunchedEffect(activeRide?.id, activeRide?.status, activeRide?.arrivedAt) {
        val ride = activeRide ?: return@LaunchedEffect
        if (ride.status != RideStatus.ARRIVED.name) return@LaunchedEffect
        val arrivedAt = ride.arrivedAt ?: System.currentTimeMillis()
        for (minute in 1..5) {
            val reminderAt = arrivedAt + minute * 60_000L
            val untilReminder = reminderAt - System.currentTimeMillis()
            if (untilReminder > 0L) delay(untilReminder)
            if (System.currentTimeMillis() >= reminderAt) {
                RideAlertHelper.playDriverArrivedChime()
            }
        }
    }

    val seenBidIds = remember(activeRide?.id) { mutableSetOf<Long>() }
    LaunchedEffect(incomingBids.map { it.id }) {
        val currentIds = incomingBids.map { it.id }
        if (seenBidIds.isEmpty() && currentIds.isNotEmpty()) {
            seenBidIds.addAll(currentIds)
            return@LaunchedEffect
        }
        val brandNew = currentIds.filter { it !in seenBidIds }
        if (brandNew.isNotEmpty()) {
            seenBidIds.addAll(brandNew)
            RideAlertHelper.playNewBidPing()
            val latestBid = incomingBids.firstOrNull { it.id == brandNew.last() }
            if (latestBid != null) {
                val title = if (strings.isUrdu) "نئی ڈرائیور آفر موصول!" else "New Driver Fare Offer!"
                val body = if (strings.isUrdu) {
                    "${latestBid.driverName} (${latestBid.vehicleModel}) • Rs ${latestBid.offeredFarePkr} • ${latestBid.etaMinutes} منٹ"
                } else {
                    "${latestBid.driverName} (${latestBid.vehicleModel}) • Rs ${latestBid.offeredFarePkr} • ${latestBid.etaMinutes} min away"
                }
                RideAlertHelper.showNewBidNotification(context, title, body, latestBid.id)
                onShowAlertBanner(title, body, "BID")
            }
        }
    }

    InDrivePassengerBookingHome(
        strings = strings,
        draft = draft,
        onlineDriversCount = realOnlineDriversInCat,
        hasActiveRide = activeRide != null,
        isSearchingDrivers = activeRide?.status == RideStatus.OPEN.name,
        isAccountSuspended = isAccountSuspended,
        isLocatingGps = isLocatingGps,
        isNetworkConnected = isNetworkConnected,
        connectionState = connectionState,
        onRetryNetwork = onRetryNetwork,
        onSelectCity = onSelectCity,
        activeRideStatus = activeRide?.status,
        liveDriverLat = activeRide?.driverLat,
        liveDriverLng = activeRide?.driverLng,
        currentRole = currentRole,
        canAccessAdmin = canAccessAdmin,
        darkTheme = darkTheme,
        onRoleSelected = onRoleSelected,
        userProfile = userProfile,
        profileReady = profileReady,
        totalPassengerRides = totalPassengerRides,
        onUpdateProfile = onUpdateProfile,
        onToggleLanguage = onToggleLanguage,
        onToggleDarkTheme = onToggleDarkTheme,
        onLogout = onLogout,
        onSetCityToCity = onSetCityToCity,
        onSetPickup = onSetPickup,
        onSetDropoff = onSetDropoff,
        onSetCityRoute = onSetCityRoute,
        onSelectRouteAlternative = onSelectRouteAlternative,
        onSelectCategory = onSelectCategory,
        onOpenPickupPicker = {
            showFareControls = false
            showRouteModal = false
            returnToRouteModalAfterMapPick = false
            mapPickMode = "FROM"
        },
        onOpenFareDrawer = {
            routeModalFocusField = "TO"
            routeModalDestinationChosen = false
            showFareControls = false
            showRouteModal = true
        },
        onSelectSmartPlace = { loc ->
            onSetDropoff(loc)
            showFareControls = true
            showRouteModal = false
        },
        onSelectSmartCityRoute = { route ->
            onSetCityRoute(route)
            showFareControls = true
            showRouteModal = false
        },
        showFareControls = showFareControls,
        autoAcceptOffer = autoAcceptOffer,
        onToggleAutoAcceptOffer = { autoAcceptOffer = it },
        onAdjustFare = onAdjustFare,
        onSetFare = onSetFare,
        onSetPayment = onSetPayment,
        onSetSchedule = onSetSchedule,
        onSetPassengerCount = onSetPassengerCount,
        onSetReturnTripDiscount = onSetReturnTripDiscount,
        onSetHospitalPriority = onSetHospitalPriority,
        onRequestRide = {
            showFareControls = false
            onRequestRide()
        },
        onDismissFareControls = { showFareControls = false },
        onUseGpsClick = { onUseGpsClicked() },
        mapPickMode = mapPickMode,
        isConfirmingMapPick = isConfirmingMapPick,
        isMapPaused = showRouteModal && activeRide == null,
        onConfirmMapPick = { lat, lon ->
            if (!isConfirmingMapPick) {
                isConfirmingMapPick = true
                val target = mapPickMode ?: "TO"
                coroutineScope.launch {
                    val pickedLoc = NominatimGeocodingClient.reverseGeocodeOrFallback(lat, lon)
                    if (target == "FROM") {
                        onSetPickup(pickedLoc)
                    } else {
                        onSetDropoff(pickedLoc)
                    }
                    isConfirmingMapPick = false
                    mapPickMode = null
                    if (target == "TO") {
                        showFareControls = true
                    }
                    returnToRouteModalAfterMapPick = false
                }
            }
        },
        onCancelMapPick = {
            mapPickMode = null
            showRouteModal = returnToRouteModalAfterMapPick
            returnToRouteModalAfterMapPick = false
        },
        activeRideContent = if (activeRide != null) {
            {
                if (activeRide.status == RideStatus.OPEN.name) {
                    val onlineForRide = drivers.count {
                        it.isApproved && !it.isBlocked && it.isOnline &&
                            com.example.model.PakistanData.matchesDriverCity(
                                isCityToCity = activeRide.isCityToCity,
                                rideCity = activeRide.city,
                                driverCity = it.city
                            ) &&
                            com.example.model.DriverCommissionRules.canAcceptRide(
                                isCityToCity = activeRide.isCityToCity,
                                walletBalancePkr = it.walletBalancePkr,
                                freeIntracityLeft = it.freeIntracityLeft,
                                freeCityToCityLeft = it.freeCityToCityLeft
                            ) &&
                            VehicleCategory.fromId(activeRide.vehicleCategory).matchesCategoryId(it.vehicleCategory)
                    }
                    WaitingAndBidsCard(
                        ride = activeRide,
                        bids = incomingBids,
                        drivers = drivers,
                        onlineDriversCount = onlineForRide,
                        strings = strings,
                        onViewProfile = { profile -> viewingProfile = profile },
                        onAcceptBid = onAcceptBid,
                        onDeclineBid = onDeclineBid,
                        onCancelRide = { cancelTargetRideId = activeRide.id }
                    )
                } else {
                    val rideMsgCount = allMessages.count { it.rideId == activeRide.id }
                    val matchedDriver = drivers.firstOrNull { it.id == activeRide.acceptedDriverId }
                    val driverPhone = activeRide.acceptedDriverPhone ?: matchedDriver?.phone
                    ActiveRideTrackingCard(
                        ride = activeRide,
                        driverPhone = driverPhone,
                        driverPhotoBase64 = activeRideDriverPhoto,
                        messageCount = rideMsgCount,
                        strings = strings,
                        onViewProfile = {
                            viewingProfile = DriverProfileInfo(
                                name = activeRide.acceptedDriverName ?: strings.driverLabel,
                                avatarKey = activeRide.acceptedDriverAvatar ?: matchedDriver?.avatarKey ?: "avatar_1",
                                rating = activeRide.acceptedDriverRating ?: matchedDriver?.rating ?: 4.9f,
                                tripsCount = matchedDriver?.tripsCount ?: 0,
                                city = matchedDriver?.city ?: "Peshawar",
                                vehicleCategory = VehicleCategory.fromId(activeRide.vehicleCategory),
                                vehicleModel = activeRide.acceptedDriverModel ?: matchedDriver?.vehicleModel ?: "",
                                vehicleYear = activeRide.acceptedDriverYear ?: matchedDriver?.vehicleYear ?: 2022,
                                vehiclePlate = activeRide.acceptedDriverPlate ?: matchedDriver?.vehiclePlate ?: "",
                                whatsappPhone = driverPhone,
                                isAccepted = true,
                                driverId = activeRide.acceptedDriverId ?: matchedDriver?.id,
                                driverPhotoBase64 = activeRideDriverPhoto
                            )
                        },
                        onOpenChat = { showChatSheet = true },
                        onQuickMessage = { text -> onSendMessage(activeRide.id, text) },
                        onOpenSafety = { showSafetySheet = true },
                        onCancel = { cancelTargetRideId = activeRide.id }
                    )
                }
            }
        } else null,
        ratingBannerContent = if (unratedCompletedRide != null && activeRide == null) {
            {
                RateRideCard(
                    ride = unratedCompletedRide,
                    strings = strings,
                    onSubmit = { stars -> onRateRide(unratedCompletedRide.id, stars) }
                )
            }
        } else null,
        modifier = modifier
    )

    // Route search modal; fare controls live on the passenger booking screen.
    if (showRouteModal && activeRide == null) {
        EnterRouteFullScreenModal(
            strings = strings,
            draft = draft,
            initialFocusField = routeModalFocusField,
            initialDestinationChosen = routeModalDestinationChosen,
            onDismiss = { showRouteModal = false },
            onSetPickup = onSetPickup,
            onSetDropoff = onSetDropoff,
            onSwapLocations = onSwapLocations,
            onSetCityRoute = onSetCityRoute,
            onDestinationConfirmed = {
                routeModalDestinationChosen = true
                showFareControls = true
                showRouteModal = false
            },
            onSelectOnMap = { targetField ->
                showRouteModal = false
                mapPickMode = targetField
                returnToRouteModalAfterMapPick = true
            },
        )
    }

    // Automatic 5-star rating popup after a completed ride
    var dismissedRateRideId by remember { mutableStateOf<Long?>(null) }
    if (unratedCompletedRide != null && dismissedRateRideId != unratedCompletedRide.id) {
        var popupStars by remember(unratedCompletedRide.id) { mutableIntStateOf(5) }
        AlertDialog(
            onDismissRequest = { dismissedRateRideId = unratedCompletedRide.id },
            title = {
                Text(
                    text = if (strings.isUrdu) "اپنا سفر ریٹ کریں" else "Rate Your Driver",
                    fontWeight = FontWeight.ExtraBold
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "${unratedCompletedRide.acceptedDriverName ?: "Driver"} • Rs ${unratedCompletedRide.acceptedFarePkr ?: unratedCompletedRide.offeredFarePkr}",
                        fontWeight = FontWeight.Bold
                    )
                    Row {
                        for (i in 1..5) {
                            IconButton(
                                onClick = { popupStars = i },
                                modifier = Modifier.testTag("passenger_rate_popup_star_$i")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = "$i stars",
                                    tint = if (i <= popupStars) SafarAmber else MaterialTheme.colorScheme.outline,
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRateRide(unratedCompletedRide.id, popupStars)
                        dismissedRateRideId = unratedCompletedRide.id
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SafarEmerald),
                    modifier = Modifier.testTag("passenger_rate_popup_submit")
                ) {
                    Text(strings.submitRating, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { dismissedRateRideId = unratedCompletedRide.id }) {
                    Text(if (strings.isUrdu) "بعد میں" else "Later")
                }
            }
        )
    }

    // Full Driver Profile Bottom Sheet (WhatsApp unlocked ONLY after accepting)
    viewingProfile?.let { profile ->
        DriverProfileBottomSheet(
            profile = profile,
            strings = strings,
            onDismiss = { viewingProfile = null }
        )
    }

    // Live Passenger <-> Driver Chat Bottom Sheet
    if (showChatSheet && activeRide != null) {
        val rideMessages = remember(allMessages, activeRide.id) {
            allMessages.filter { it.rideId == activeRide.id }
        }
        RideChatBottomSheet(
            strings = strings,
            currentRole = "PASSENGER",
            peerName = activeRide.acceptedDriverName ?: strings.driverLabel,
            messages = rideMessages,
            onSend = { text -> onSendMessage(activeRide.id, text) },
            onDismiss = { showChatSheet = false },
            phoneNumber = activeRide.acceptedDriverPhone?.takeIf { it.isNotBlank() }
                ?: drivers.firstOrNull { it.id == activeRide.acceptedDriverId }?.phone,
            onCall = {
                openPhoneDialer(
                    context,
                    activeRide.acceptedDriverPhone?.takeIf { it.isNotBlank() }
                        ?: drivers.firstOrNull { it.id == activeRide.acceptedDriverId }?.phone.orEmpty()
                )
            }
        )
    }

    // Pakistan Safety SOS & Share Trip Sheet
    if (showSafetySheet && activeRide != null) {
        val clipboard = LocalClipboardManager.current
        var copied by remember { mutableStateOf(false) }
        val shareCd = stringResource(R.string.cd_share_live_trip)
        val copyCd = stringResource(R.string.cd_copy_trip_details)
        val mapLink = if (DeviceLocationHelper.isGpsLocation(draft.pickup)) {
            "\nPickup Pin: https://www.openstreetmap.org/?mlat=${draft.pickup.lat}&mlon=${draft.pickup.lon}#map=16/${draft.pickup.lat}/${draft.pickup.lon}"
        } else ""
        val liveTripShareText = buildString {
            append("SafarPK Live Trip Alert\n")
            append("Driver: ${activeRide.acceptedDriverName ?: "Driver"}")
            if (!activeRide.acceptedDriverPlate.isNullOrBlank()) append(" (${activeRide.acceptedDriverPlate})")
            append("\n")
            if (!activeRide.acceptedDriverModel.isNullOrBlank()) append("Vehicle: ${activeRide.acceptedDriverModel}\n")
            append("Route: ${activeRide.pickupArea} → ${activeRide.dropoffArea}\n")
            append("Agreed Fare: Rs ${activeRide.acceptedFarePkr ?: activeRide.offeredFarePkr}")
            append(mapLink)
        }
        ModalBottomSheet(onDismissRequest = { showSafetySheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Shield, contentDescription = null, tint = SafarRed)
                    Text(strings.safetyTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("${activeRide.acceptedDriverName ?: ""} • ${activeRide.acceptedDriverPlate ?: ""}", fontWeight = FontWeight.ExtraBold)
                        Text("${activeRide.acceptedDriverModel ?: ""}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = if (strings.isUrdu) "${activeRide.pickupAreaUr} ← ${activeRide.dropoffAreaUr}"
                            else "${activeRide.pickupArea} → ${activeRide.dropoffArea}",
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "${strings.pkrPrefix} ${activeRide.acceptedFarePkr ?: activeRide.offeredFarePkr}",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp,
                            color = SafarEmeraldVibrant
                        )
                    }
                }
                val waShareUrl = "https://www.openstreetmap.org/?mlat=${draft.pickup.lat}&mlon=${draft.pickup.lon}#map=15/${draft.pickup.lat}/${draft.pickup.lon}"
                val sosFullText = if (liveTripShareText.contains("openstreetmap.org")) liveTripShareText else "$liveTripShareText\nLive Map: $waShareUrl"
                Button(
                    onClick = {
                        val opened = com.example.ui.components.openWhatsAppWithText(context, sosFullText)
                        if (!opened) {
                            clipboard.setText(AnnotatedString(sosFullText))
                            copied = true
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("safety_whatsapp_sos_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreen, contentColor = Color.White)
                ) {
                    Icon(Icons.Rounded.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (strings.isUrdu) "واٹس ایپ پر لائیو سفر بھیجیں" else "Send Driver & Trip via WhatsApp",
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            val shared = shareLiveTripText(
                                context = context,
                                subject = if (strings.isUrdu) "SafarPK لائیو سفر کی تفصیل" else "SafarPK Live Trip Details",
                                text = sosFullText
                            )
                            if (!shared) {
                                clipboard.setText(AnnotatedString(sosFullText))
                                copied = true
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("safety_share_trip_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SafarEmerald)
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = shareCd, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.shareTripBtn, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(sosFullText))
                            copied = true
                        },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("safety_copy_trip_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = copyCd, modifier = Modifier.size(16.dp))
                    }
                }
                if (copied) {
                    Text(strings.tripSharedMsg, color = SafarEmeraldVibrant, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { openPhoneDialer(context, "15") },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("passenger_dial_15"),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = SafarRed),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.rescuePolice, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = { openPhoneDialer(context, "1122") },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("passenger_dial_1122"),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = SafarRed),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.rescueEmergency, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }

    // Cancel Ride Reason Confirmation Bottom Sheet
    cancelTargetRideId?.let { targetRideId ->
        val reasons = listOf(
            strings.cancelReasonFar,
            strings.cancelReasonPlans,
            strings.cancelReasonOtherRide,
            strings.cancelReasonWrongPickup
        )
        var selectedReason by remember(targetRideId) { mutableStateOf(reasons.first()) }
        ModalBottomSheet(onDismissRequest = { cancelTargetRideId = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = SafarRed.copy(alpha = 0.14f),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = null,
                                tint = SafarRed
                            )
                        }
                    }
                    Column {
                        Text(
                            text = strings.cancelSheetTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = strings.cancelSheetSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    reasons.forEachIndexed { idx, reason ->
                        val isSelected = selectedReason == reason
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) SafarRed.copy(alpha = 0.1f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .border(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) SafarRed
                                    else MaterialTheme.colorScheme.outlineVariant,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { selectedReason = reason }
                                .testTag("cancel_reason_$idx")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 13.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = reason,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = SafarRed,
                                        modifier = Modifier.size(20.dp)
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .border(1.5.dp, MaterialTheme.colorScheme.outline, CircleShape)
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { cancelTargetRideId = null },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("keep_ride_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(strings.keepRideBtn, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = {
                            onCancelRide(targetRideId, selectedReason)
                            cancelTargetRideId = null
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("confirm_cancel_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SafarRed)
                    ) {
                        Text(strings.confirmCancelBtn, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    // Location / Route Picker Modal Bottom Sheet
    if (selectingField != null) {
        var areaQuery by remember(selectingField) { mutableStateOf("") }
        var selectedRegion by remember(selectingField) { mutableStateOf("ALL") }
        val q = areaQuery.trim().lowercase()
        val matchingRoutes = remember(q, selectedRegion) {
            PeshawarData.cityToCityRoutes.filter { route ->
                val matchesRegion = selectedRegion == "ALL" ||
                    route.region == selectedRegion ||
                    (selectedRegion == "ISLAMABAD" && (route.fromEn.contains("Islamabad") || route.toEn.contains("Islamabad"))) ||
                    (selectedRegion == "RAWALPINDI" && (route.fromEn.contains("Rawalpindi") || route.toEn.contains("Rawalpindi"))) ||
                    (selectedRegion == "LAHORE" && (route.fromEn.contains("Lahore") || route.toEn.contains("Lahore"))) ||
                    (selectedRegion == "SARGODHA" && (route.fromEn.contains("Sargodha") || route.toEn.contains("Sargodha")))
                val matchesQuery = q.isEmpty() ||
                    route.fromEn.lowercase().contains(q) ||
                    route.toEn.lowercase().contains(q) ||
                    route.fromUr.contains(q) ||
                    route.toUr.contains(q) ||
                    route.region.lowercase().contains(q)
                matchesRegion && matchesQuery
            }
        }
        val matchingLocations = remember(q) {
            if (q.isEmpty()) PeshawarData.intracityLocations
            else PeshawarData.intracityLocations.filter {
                it.nameEn.lowercase().contains(q) ||
                    it.nameUr.contains(q) ||
                    it.landmarkEn.lowercase().contains(q) ||
                    it.landmarkUr.contains(q)
            }
        }

        ModalBottomSheet(
            onDismissRequest = { selectingField = null }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = when (selectingField) {
                            "pickup" -> strings.selectPickup
                            "dropoff" -> strings.selectDropoff
                            else -> strings.chooseRoute
                        },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    if (selectingField == "city") {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = "${matchingRoutes.size}",
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = areaQuery,
                    onValueChange = { areaQuery = it },
                    placeholder = { Text(strings.searchAreaHint, fontSize = 13.sp) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("area_picker_search")
                )
                if (selectingField == "city") {
                    Spacer(Modifier.height(8.dp))
                    val regionChips = listOf(
                        "ALL" to (if (strings.isUrdu) "سب" else "All"),
                        "KPK" to (if (strings.isUrdu) "کے پی کے" else "KPK"),
                        "ISLAMABAD" to (if (strings.isUrdu) "اسلام آباد" else "Islamabad"),
                        "RAWALPINDI" to (if (strings.isUrdu) "راولپنڈی" else "Rawalpindi"),
                        "LAHORE" to (if (strings.isUrdu) "لاہور" else "Lahore"),
                        "SARGODHA" to (if (strings.isUrdu) "سرگودھا" else "Sargodha")
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        regionChips.forEach { (key, label) ->
                            val selected = selectedRegion == key
                            FilterChip(
                                selected = selected,
                                onClick = { selectedRegion = key },
                                label = {
                                    Text(
                                        text = label,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = SafarLime,
                                    selectedLabelColor = SafarLimeInk
                                ),
                                modifier = Modifier.testTag("route_region_chip_${key.lowercase()}")
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                if (selectingField == "city") {
                    if (matchingRoutes.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocationCity,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = if (strings.isUrdu) "اس تلاش کے لیے کوئی روٹ نہیں ملا" else "No matching city routes found",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp
                            )
                        }
                    } else {
                        matchingRoutes.forEach { route ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        onSetCityRoute(route)
                                        selectingField = null
                                    }
                                    .testTag("route_item_${route.id}"),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(
                                            text = if (strings.isUrdu) "${route.fromUr} ← ${route.toUr}" else "${route.fromEn} → ${route.toEn}",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp
                                        )
                                        Text(
                                            text = "${route.distanceKm.toInt()} ${strings.kmUnit} • " +
                                                if (strings.isUrdu) route.durationLabelUr else route.durationLabelEn,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "${strings.pkrPrefix} ${VehicleCategory.CITY_TO_CITY.estimateFare(route.distanceKm)}",
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                } else {
                    matchingLocations.forEach { loc ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    if (selectingField == "pickup") onSetPickup(loc) else onSetDropoff(loc)
                                    selectingField = null
                                },
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.Place,
                                    contentDescription = null,
                                    tint = if (selectingField == "pickup") SafarEmeraldVibrant else SafarRed,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = if (strings.isUrdu) loc.nameUr else loc.nameEn,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (strings.isUrdu) loc.landmarkUr else loc.landmarkEn,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun ModePill(
    label: String,
    selected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        color = if (selected) SafarEmerald else Color.Transparent,
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) SafarLime else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
        }
    }
}

@Composable
private fun CityToCityBanner(route: CityRoute, isUrdu: Boolean) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(175.dp)
            .clip(RoundedCornerShape(22.dp))
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_city_to_city_1797676213074),
            contentDescription = stringResource(R.string.cd_city_to_city_banner),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, SafarEmerald.copy(alpha = 0.88f))
                    )
                )
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(16.dp)
        ) {
            Surface(shape = RoundedCornerShape(50), color = SafarLime) {
                Text(
                    text = if (isUrdu) "موٹروے • انٹر سٹی اے سی" else "Motorway • Intercity AC",
                    color = SafarLimeInk,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = if (isUrdu) "${route.fromUr} ← ${route.toUr}" else "${route.fromEn} → ${route.toEn}",
                color = Color.White,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

@Composable
private fun LocationSelectorRow(
    label: String,
    value: String,
    dotColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(12.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Spacer(Modifier.width(12.dp))
        Column {
            Text(
                text = label,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun VehicleCategoryCard(
    category: VehicleCategory,
    estimatedFare: Int,
    isSelected: Boolean,
    strings: AppStrings,
    onClick: () -> Unit
) {
    val glideDistance = if (isSelected) 15f else 8f
    val bounceHeight = if (isSelected) 3f else 1.5f
    val glideDuration = if (isSelected) 1000 else 1400
    val vehicleTransition = rememberInfiniteTransition(label = "vehicle_glide_${category.id}")
    val vehicleOffsetX by vehicleTransition.animateFloat(
        initialValue = -glideDistance,
        targetValue = glideDistance,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = glideDuration, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "vehicle_offset_${category.id}"
    )
    val vehicleOffsetY by vehicleTransition.animateFloat(
        initialValue = 0f,
        targetValue = -bounceHeight,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = glideDuration, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "vehicle_bounce_${category.id}"
    )
    val indicatorAlpha by vehicleTransition.animateFloat(
        initialValue = 0.12f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 480, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "vehicle_indicators_${category.id}"
    )
    val headlightGlow by vehicleTransition.animateFloat(
        initialValue = 0.72f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "vehicle_headlights_${category.id}"
    )
    val roadDashOffset by vehicleTransition.animateFloat(
        initialValue = 0f,
        targetValue = 15f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 650, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "road_dash_${category.id}"
    )
    val vehicleMotionModifier = Modifier.graphicsLayer {
        val glideProgress = vehicleOffsetX / glideDistance
        translationX = vehicleOffsetX.dp.toPx()
        translationY = vehicleOffsetY.dp.toPx()
        rotationY = -5f - glideProgress * (if (isSelected) 2f else 1.5f)
        rotationZ = glideProgress * (if (isSelected) 1.8f else 1f)
        cameraDistance = 12f * density
    }

    Surface(
        modifier = Modifier
            .width(152.dp)
            .testTag("vehicle_${category.id.lowercase()}")
            .clip(RoundedCornerShape(18.dp))
            .clipToBounds()
            .border(
                width = if (isSelected) 2.5.dp else 1.dp,
                color = if (isSelected) SafarEmeraldVibrant else MaterialTheme.colorScheme.outline,
                shape = RoundedCornerShape(18.dp)
            )
            .clickable(onClick = onClick),
        color = if (category == VehicleCategory.AC_RIDE) {
            Color.Transparent
        } else if (isSelected) {
            SafarLime.copy(alpha = 0.22f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        tonalElevation = if (isSelected) 3.dp else 1.dp,
        shape = RoundedCornerShape(18.dp)
    ) {
        Box(
            modifier = Modifier.background(
                if (category == VehicleCategory.AC_RIDE) {
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xFFD8F8EA),
                            Color(0xFFDDF2FF)
                        )
                    )
                } else {
                    Brush.verticalGradient(
                        colors = listOf(
                            if (isSelected) SafarLime.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surface,
                            if (isSelected) SafarEmeraldVibrant.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surface
                        )
                    )
                }
            )
        ) {
            Column(
                modifier = Modifier.padding(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = when (category) {
                            VehicleCategory.AC_RIDE -> SafarEmeraldVibrant.copy(alpha = 0.16f)
                            VehicleCategory.PREMIUM_COMFORT -> SafarAmber.copy(alpha = 0.10f)
                            else -> SafarEmerald.copy(alpha = 0.12f)
                        }
                    ) {
                        Text(
                            text = if (strings.isUrdu) category.tagUr else category.tagEn,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            maxLines = 1
                        )
                    }
                    Text(
                        text = "${category.etaMin}m",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .width(136.dp)
                        .height(82.dp)
                        .clipToBounds(),
                    contentAlignment = Alignment.Center
                ) {
                    VehicleIllustration(
                        category = category,
                        width = 136.dp,
                        height = 82.dp,
                        cornerRadius = 12.dp,
                        imageModifier = vehicleMotionModifier
                    )
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(vehicleMotionModifier)
                    ) {
                        if (category == VehicleCategory.AC_RIDE) {
                            drawRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color(0xFF31B68A).copy(alpha = 0.09f),
                                        Color(0xFF8DDCF2).copy(alpha = 0.12f),
                                        Color.Transparent
                                    ),
                                    start = Offset.Zero,
                                    end = Offset(size.width, size.height)
                                )
                            )
                            drawLine(
                                color = Color(0xFF258F91).copy(alpha = 0.56f),
                                start = Offset(size.width * 0.28f, size.height * 0.15f),
                                end = Offset(size.width * 0.72f, size.height * 0.15f),
                                strokeWidth = 1.dp.toPx()
                            )
                        }

                        val headlightX = size.width * 0.84f
                        val headlightY = size.height * 0.53f
                        val beam = Path().apply {
                            moveTo(headlightX, headlightY)
                            lineTo(size.width, headlightY - 13.dp.toPx())
                            lineTo(size.width, headlightY + 13.dp.toPx())
                            close()
                        }
                        drawPath(
                            path = beam,
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = headlightGlow * 0.34f),
                                    Color.White.copy(alpha = headlightGlow * 0.025f)
                                ),
                                startX = headlightX,
                                endX = size.width
                            )
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = headlightGlow * 0.88f),
                                    Color(0xFFEAF8FF).copy(alpha = headlightGlow * 0.28f),
                                    Color.Transparent
                                ),
                                center = Offset(headlightX, headlightY),
                                radius = 8.dp.toPx()
                            ),
                            radius = 8.dp.toPx(),
                            center = Offset(headlightX, headlightY)
                        )
                        drawCircle(
                            color = Color(0xFFFFFFFF).copy(alpha = 0.95f),
                            radius = 2.dp.toPx(),
                            center = Offset(headlightX, headlightY)
                        )

                        listOf(
                            Offset(size.width * 0.16f, size.height * 0.61f),
                            Offset(size.width * 0.84f, size.height * 0.61f)
                        ).forEach { indicator ->
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        Color(0xFFFFA52F).copy(alpha = indicatorAlpha * 0.86f),
                                        Color(0xFFFF7A18).copy(alpha = indicatorAlpha * 0.30f),
                                        Color.Transparent
                                    ),
                                    center = indicator,
                                    radius = 7.dp.toPx()
                                ),
                                radius = 7.dp.toPx(),
                                center = indicator
                            )
                            drawCircle(
                                color = Color(0xFFFFA52F).copy(alpha = indicatorAlpha),
                                radius = 1.8.dp.toPx(),
                                center = indicator
                            )
                        }
                    }
                    if (isSelected) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val dashEffect = PathEffect.dashPathEffect(
                                floatArrayOf(8.dp.toPx(), 7.dp.toPx()),
                                roadDashOffset.dp.toPx()
                            )
                            drawLine(
                                color = SafarEmeraldVibrant.copy(alpha = 0.6f),
                                start = Offset(8.dp.toPx(), size.height - 2.dp.toPx()),
                                end = Offset(size.width - 8.dp.toPx(), size.height - 2.dp.toPx()),
                                strokeWidth = 1.dp.toPx(),
                                pathEffect = dashEffect
                            )
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))

                Text(
                    text = if (strings.isUrdu) category.nameUr else category.nameEn,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 13.sp,
                    maxLines = 1
                )
                Text(
                    text = "${strings.pkrPrefix} $estimatedFare",
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp
                )
                Text(
                    text = if (category == VehicleCategory.CITY_TO_CITY) {
                        if (strings.isUrdu) "فی سیٹ • واپسی پر 10٪ رعایت" else "Per seat • 10% off return"
                    } else {
                        "${if (strings.isUrdu) "کم از کم" else "Min"} ${strings.pkrPrefix} ${category.minimumFarePkr()}"
                    },
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun FareBiddingCard(
    draft: BookingDraft,
    strings: AppStrings,
    onAdjustFare: (Int) -> Unit,
    onSetFare: (Int) -> Unit,
    onSetPayment: (PaymentMethod) -> Unit,
    onSetNote: (String) -> Unit,
    onApplyPromo: (String) -> Unit,
    onClearPromo: () -> Unit,
    onRequestRide: () -> Unit
) {
    val step = if (draft.isCityToCity) 100 else 20
    val haptics = LocalHapticFeedback.current
    var promoInput by remember(draft.promoCode) { mutableStateOf(draft.promoCode) }
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 3.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.offerFareTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "${strings.recommendedFare}: ${strings.pkrPrefix} ${draft.recommendedFarePkr}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // Big inDrive-style fare stepper
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("fare_decrease_button")
                        .clip(CircleShape)
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onAdjustFare(-step)
                        },
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 1.dp,
                    shape = CircleShape
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Remove, contentDescription = "Decrease fare", modifier = Modifier.size(18.dp))
                        Text("$step", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = strings.yourOffer,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    AnimatedContent(
                        targetState = draft.offeredFarePkr,
                        transitionSpec = {
                            if (targetState > initialState) {
                                (slideInVertically(tween(150)) { -it / 2 } + fadeIn(tween(150))) togetherWith
                                    (slideOutVertically(tween(120)) { it / 2 } + fadeOut(tween(120)))
                            } else {
                                (slideInVertically(tween(150)) { it / 2 } + fadeIn(tween(150))) togetherWith
                                    (slideOutVertically(tween(120)) { -it / 2 } + fadeOut(tween(120)))
                            }
                        },
                        label = "offered_fare_roll"
                    ) { fare ->
                        Text(
                            text = "${strings.pkrPrefix} $fare",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Surface(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("fare_increase_button")
                        .clip(CircleShape)
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onAdjustFare(step)
                        },
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 1.dp,
                    shape = CircleShape
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Increase fare", modifier = Modifier.size(18.dp))
                        Text("$step", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Quick Saver / Fair / Fast Pickup Fare Presets
            val lowFare = (draft.recommendedFarePkr - step * 2).coerceAtLeast(draft.minFarePkr)
            val fairFare = draft.recommendedFarePkr
            val fastFare = draft.recommendedFarePkr + step * 2
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    Triple(strings.farePresetLow, lowFare, "low"),
                    Triple(strings.farePresetFair, fairFare, "fair"),
                    Triple(strings.farePresetFast, fastFare, "fast")
                ).forEach { (label, price, key) ->
                    val selected = draft.offeredFarePkr == price
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("fare_preset_$key")
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSetFare(price)
                            },
                        color = if (selected) SafarLime else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 7.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = label,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) SafarLimeInk else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${strings.pkrPrefix} $price",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (selected) SafarLimeInk else SafarEmerald
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Payment method selector
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PaymentMethod.entries.forEach { method ->
                    val selected = draft.paymentMethod == method
                    FilterChip(
                        selected = selected,
                        onClick = { onSetPayment(method) },
                        label = {
                            Text(
                                text = if (strings.isUrdu) method.labelUr else method.labelEn,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SafarEmerald,
                            selectedLabelColor = SafarLime
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            OutlinedTextField(
                value = draft.note,
                onValueChange = onSetNote,
                placeholder = { Text(strings.noteHint, fontSize = 13.sp) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(10.dp))

            // Promo Code Row (SAFAR10 / PEW50)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = promoInput,
                    onValueChange = { promoInput = it.uppercase() },
                    placeholder = { Text(strings.promoHint, fontSize = 12.sp) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.LocalOffer,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).testTag("promo_code_input")
                )
                if (draft.promoCode.isNotEmpty()) {
                    OutlinedButton(
                        onClick = {
                            promoInput = ""
                            onClearPromo()
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = SafarRed),
                        modifier = Modifier.height(52.dp).testTag("promo_remove_button")
                    ) {
                        Text(strings.removePromo, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                } else {
                    Button(
                        onClick = { onApplyPromo(promoInput) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SafarEmerald),
                        modifier = Modifier.height(52.dp).testTag("promo_apply_button")
                    ) {
                        Text(strings.applyPromo, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }

            if (draft.promoCode.isNotEmpty() && draft.effectiveDiscountPkr > 0) {
                Spacer(Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SafarLime.copy(alpha = 0.28f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "${draft.promoCode} • ${strings.discountLabel}",
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                        Text(
                            text = "-${strings.pkrPrefix} ${draft.effectiveDiscountPkr}",
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            Button(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onRequestRide()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("find_driver_button"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SafarLime,
                    contentColor = SafarLimeInk
                )
            ) {
                Icon(Icons.Rounded.DirectionsCar, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "${strings.findDriverCta} • ${strings.pkrPrefix} ${draft.finalOfferPkr}",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

@Composable
private fun SavedFavoritePlacesRow(
    strings: AppStrings,
    currentPickupId: String,
    currentDropoffId: String,
    onPickPickup: (PeshawarLocation) -> Unit,
    onPickDropoff: (PeshawarLocation) -> Unit
) {
    var pickModeIsPickup by remember { mutableStateOf(false) }
    val landmarkIds = remember {
        listOf(
            "hayatabad_1", "hayatabad_2", "hayatabad_3", "hayatabad_4",
            "hayatabad_5", "hayatabad_6", "hayatabad_7",
            "university_road", "saddar", "karkhano", "hmc_hospital",
            "airport", "haji_camp", "charsadda_adda", "ring_road"
        )
    }
    val landmarks = remember {
        landmarkIds.mapNotNull { id -> PeshawarData.intracityLocations.firstOrNull { it.id == id } }
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (strings.isUrdu) "پشاور کے مشہور مقامات (ایک کلک)" else "Peshawar Quick Landmarks",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(
                    selected = pickModeIsPickup,
                    onClick = { pickModeIsPickup = true },
                    label = { Text(if (strings.isUrdu) "پک اپ" else "Pickup", fontSize = 10.sp, fontWeight = FontWeight.Bold) },
                    modifier = Modifier.testTag("landmark_mode_pickup")
                )
                FilterChip(
                    selected = !pickModeIsPickup,
                    onClick = { pickModeIsPickup = false },
                    label = { Text(if (strings.isUrdu) "منزل" else "Drop-off", fontSize = 10.sp, fontWeight = FontWeight.Bold) },
                    modifier = Modifier.testTag("landmark_mode_dropoff")
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            landmarks.forEach { location ->
                val isSelected = if (pickModeIsPickup) currentPickupId == location.id else currentDropoffId == location.id
                val label = if (strings.isUrdu) location.nameUr else location.nameEn
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isSelected) SafarEmerald else MaterialTheme.colorScheme.surface,
                    shadowElevation = 1.dp,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("fav_place_${location.id}")
                        .border(
                            width = 1.dp,
                            color = if (isSelected) SafarEmerald else MaterialTheme.colorScheme.outlineVariant,
                            shape = RoundedCornerShape(50)
                        )
                        .clip(RoundedCornerShape(50))
                        .clickable {
                            if (pickModeIsPickup) onPickPickup(location) else onPickDropoff(location)
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = when (location.id) {
                                "airport" -> Icons.Rounded.FlightTakeoff
                                "hmc_hospital" -> Icons.Rounded.LocalHospital
                                "university_road" -> Icons.Rounded.School
                                "haji_camp", "charsadda_adda" -> Icons.Rounded.DirectionsBus
                                "saddar", "karkhano" -> Icons.Rounded.Store
                                else -> Icons.Rounded.Place
                            },
                            contentDescription = label,
                            tint = if (isSelected) SafarLime else SafarEmerald,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = label,
                            color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickCityRoutesRow(
    strings: AppStrings,
    currentRouteId: String,
    onSelectRoute: (CityRoute) -> Unit
) {
    val quickIds = remember {
        listOf("pew_isb", "pew_mardan", "pew_nowshera", "pew_swat", "pew_charsadda", "pew_kohat")
    }
    val quickRoutes = remember {
        quickIds.mapNotNull { id -> PeshawarData.cityToCityRoutes.firstOrNull { it.id == id } }
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = if (strings.isUrdu) "پشاور سے مشہور روٹس" else "Quick Routes from Peshawar",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            quickRoutes.forEach { route ->
                val isSelected = currentRouteId == route.id
                val destLabel = if (strings.isUrdu) route.toUr else route.toEn
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isSelected) SafarEmerald else MaterialTheme.colorScheme.surface,
                    shadowElevation = 1.dp,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("quick_city_${route.id}")
                        .border(
                            width = 1.dp,
                            color = if (isSelected) SafarEmerald else MaterialTheme.colorScheme.outlineVariant,
                            shape = RoundedCornerShape(50)
                        )
                        .clip(RoundedCornerShape(50))
                        .clickable { onSelectRoute(route) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocationCity,
                            contentDescription = destLabel,
                            tint = if (isSelected) SafarLime else SafarEmerald,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = destLabel,
                            color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WaitingAndBidsCard(
    ride: RideRequestEntity,
    bids: List<BidEntity>,
    drivers: List<DriverEntity>,
    onlineDriversCount: Int,
    strings: AppStrings,
    onViewProfile: (DriverProfileInfo) -> Unit,
    onAcceptBid: (BidEntity) -> Unit,
    onDeclineBid: (Long) -> Unit,
    onCancelRide: () -> Unit
) {
    val category = VehicleCategory.fromId(ride.vehicleCategory)
    var bidSort by remember { mutableStateOf("PRICE") } // PRICE, RATING, ETA
    val sortedBids = remember(bids, bidSort) {
        when (bidSort) {
            "RATING" -> bids.sortedByDescending { it.driverRating }
            "ETA" -> bids.sortedBy { it.etaMinutes }
            else -> bids.sortedBy { it.offeredFarePkr }
        }
    }
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 3.dp
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.waitingTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = if (strings.isUrdu) "${ride.pickupAreaUr} ← ${ride.dropoffAreaUr}"
                        else "${ride.pickupArea} → ${ride.dropoffArea}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                VehicleIllustration(category = category, width = 68.dp, height = 40.dp)
            }

            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(50)),
                color = SafarEmeraldVibrant,
                trackColor = SafarLime.copy(alpha = 0.3f)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (onlineDriversCount > 0) SafarLime.copy(alpha = 0.35f) else MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = if (onlineDriversCount > 0) {
                            if (strings.isUrdu) "$onlineDriversCount آن لائن ڈرائیور دستیاب" else "$onlineDriversCount online verified drivers"
                        } else {
                            if (strings.isUrdu) "درخواست ڈرائیورز کو لائیو بھیج دی گئی" else "Live request sent to drivers"
                        },
                        color = SafarLimeInk,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
                OutlinedButton(
                    onClick = onCancelRide,
                    modifier = Modifier.height(48.dp).testTag("cancel_ride_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = SafarRed)
                ) {
                    Text(
                        if (strings.isUrdu) "سفر منسوخ کریں" else "Cancel Ride",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (sortedBids.isNotEmpty()) {
                HorizontalDivider()
                Text(
                    text = "${strings.incomingOffersTitle} (${sortedBids.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "PRICE" to (if (strings.isUrdu) "کم کرایہ" else "Lowest Price"),
                        "RATING" to (if (strings.isUrdu) "بہترین ریٹنگ" else "Top Rating"),
                        "ETA" to (if (strings.isUrdu) "قریبی فاصلہ" else "Nearest")
                    ).forEach { (key, label) ->
                        FilterChip(
                            selected = bidSort == key,
                            onClick = { bidSort = key },
                            label = { Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SafarEmerald,
                                selectedLabelColor = SafarLime
                            ),
                            modifier = Modifier.testTag("bid_sort_${key.lowercase()}")
                        )
                    }
                }
                sortedBids.forEach { bid ->
                    val matchedDriver = drivers.firstOrNull { it.id == bid.driverId }
                    DriverBidOfferItem(
                        bid = bid,
                        strings = strings,
                        onViewProfile = {
                            onViewProfile(
                                DriverProfileInfo(
                                    name = bid.driverName,
                                    avatarKey = bid.avatarKey,
                                    rating = bid.driverRating,
                                    tripsCount = bid.driverTrips,
                                    city = matchedDriver?.city ?: "Peshawar",
                                    vehicleCategory = VehicleCategory.fromId(bid.vehicleCategory),
                                    vehicleModel = bid.vehicleModel,
                                    vehicleYear = bid.vehicleYear,
                                    vehiclePlate = bid.vehiclePlate,
                                    whatsappPhone = null, // Locked until accepted
                                    isAccepted = false,
                                    driverId = matchedDriver?.id
                                )
                            )
                        },
                        onAccept = { onAcceptBid(bid) },
                        onDecline = { onDeclineBid(bid.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun DriverBidOfferItem(
    bid: BidEntity,
    strings: AppStrings,
    onViewProfile: () -> Unit,
    onAccept: () -> Unit,
    onDecline: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, SafarEmeraldVibrant.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onViewProfile)
            ) {
                DriverAvatar(avatarKey = bid.avatarKey, size = 48.dp)
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(bid.driverName, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                        RatingChip(rating = bid.driverRating)
                    }
                    Text(
                        text = "${bid.etaMinutes} ${strings.minAway} • ${bid.driverTrips} ${strings.tripsWord}",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Text(
                    text = "${strings.pkrPrefix} ${bid.offeredFarePkr}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            // Real Driver Car Photo + Model + Year + Plate Strip (tap to view full profile)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onViewProfile)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    VehicleIllustration(
                        category = VehicleCategory.fromId(bid.vehicleCategory),
                        width = 88.dp,
                        height = 54.dp,
                        cornerRadius = 10.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = bid.vehicleModel,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            maxLines = 1
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Surface(shape = RoundedCornerShape(6.dp), color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)) {
                                Text(
                                    text = "${bid.vehicleYear}",
                                    color = MaterialTheme.colorScheme.primary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            Text(
                                text = bid.vehiclePlate,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("view_profile_bid_${bid.id}")
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onViewProfile)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = strings.viewDriverProfile,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = strings.viewDriverProfile,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(2.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onDecline,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = SafarRed)
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.declineOffer, fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = onAccept,
                    modifier = Modifier.weight(1.4f).testTag("accept_bid_${bid.id}"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SafarLime,
                        contentColor = SafarLimeInk
                    )
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.acceptOffer, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@Composable
private fun ActiveRideTrackingCard(
    ride: RideRequestEntity,
    driverPhone: String?,
    driverPhotoBase64: String,
    messageCount: Int,
    strings: AppStrings,
    onViewProfile: () -> Unit,
    onOpenChat: () -> Unit,
    onQuickMessage: (String) -> Unit,
    onOpenSafety: () -> Unit,
    onCancel: () -> Unit
) {
    val quickChatLabel = if (strings.isUrdu) "فوری چیٹ" else "Quick Chat"
    val statusText = when (ride.status) {
        RideStatus.ARRIVED.name -> strings.driverArrived
        RideStatus.IN_PROGRESS.name -> strings.rideInProgress
        else -> strings.driverHeading
    }
    var contactHint by remember { mutableStateOf<String?>(null) }
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val phoneDisplay = driverPhone.orEmpty()

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 4.dp,
        modifier = Modifier.border(2.dp, SafarEmeraldVibrant, RoundedCornerShape(22.dp))
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(shape = RoundedCornerShape(50), color = SafarEmerald) {
                    Text(
                        text = statusText,
                        color = SafarLime,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
                Text(
                    text = "${strings.pkrPrefix} ${ride.acceptedFarePkr ?: ride.offeredFarePkr}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Text(
                text = if (strings.isUrdu) {
                    "طے شدہ کرائے کے علاوہ انتظار کا کوئی چارج نہیں"
                } else {
                    "No extra charge for waiting; you pay only the agreed fare"
                },
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("passenger_wait_fare_notice")
            )

            // Live step-by-step trip progress track
            TripProgressStepper(status = ride.status, strings = strings)

            // 4-Digit Security Start PIN (visible before trip starts)
            if (ride.startPin.isNotBlank() &&
                (ride.status == RideStatus.ACCEPTED.name || ride.status == RideStatus.ARRIVED.name)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SafarLime.copy(alpha = 0.25f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.5.dp, SafarEmerald, RoundedCornerShape(16.dp))
                        .testTag("passenger_start_pin_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (strings.isUrdu) "سفر شروع کرنے کا خفیہ پن" else "Trip Start PIN",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 12.sp,
                                color = SafarEmerald
                            )
                            Text(
                                text = if (strings.isUrdu) "گاڑی میں بیٹھنے کے بعد ڈرائیور کو بتائیں" else "Share with driver only after boarding",
                                fontSize = 10.sp,
                                color = SafarLimeInk
                            )
                        }
                        Surface(shape = RoundedCornerShape(12.dp), color = SafarEmerald) {
                            Text(
                                text = ride.startPin,
                                color = SafarLime,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 4.sp,
                                modifier = Modifier
                                    .padding(horizontal = 14.dp, vertical = 6.dp)
                                    .testTag("passenger_start_pin_value")
                            )
                        }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onViewProfile)
            ) {
                DriverAvatar(
                    avatarKey = ride.acceptedDriverAvatar ?: "avatar_1",
                    size = 56.dp,
                    borderColor = SafarLime,
                    photoBase64 = driverPhotoBase64
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(ride.acceptedDriverName ?: "Driver", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                        Icon(
                            imageVector = Icons.Rounded.Verified,
                            contentDescription = strings.verifiedDriverBadge,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    RatingChip(rating = ride.acceptedDriverRating ?: 4.9f)
                }
                OutlinedButton(
                    onClick = onViewProfile,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("active_view_driver_profile")
                ) {
                    Icon(Icons.Rounded.Person, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.viewDriverProfile, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }

            // Original Car Photo + Model + Year + Plate
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onViewProfile)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    VehicleIllustration(
                        category = VehicleCategory.fromId(ride.vehicleCategory),
                        width = 104.dp,
                        height = 64.dp,
                        cornerRadius = 10.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = ride.acceptedDriverModel ?: "",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (ride.acceptedDriverYear != null) {
                                Surface(shape = RoundedCornerShape(6.dp), color = SafarEmerald) {
                                    Text(
                                        text = "${ride.acceptedDriverYear}",
                                        color = SafarLime,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = ride.acceptedDriverPlate ?: "",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (phoneDisplay.isNotBlank()) {
                // Show contact actions only when Firestore provides a verified driver number.
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = WhatsAppGreen.copy(alpha = 0.12f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, WhatsAppGreen.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                        .testTag("active_whatsapp_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(WhatsAppGreen),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Chat,
                            contentDescription = strings.whatsappLabel,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.whatsappLabel,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = WhatsAppGreen
                        )
                        Text(
                            text = phoneDisplay,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(phoneDisplay))
                            contactHint = strings.whatsappCopied
                        },
                        modifier = Modifier.testTag("copy_active_whatsapp")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = strings.copyNumberCd,
                            tint = WhatsAppGreen,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Button(
                        onClick = {
                            val opened = openWhatsAppChat(context, phoneDisplay)
                            if (!opened) {
                                clipboard.setText(AnnotatedString(phoneDisplay))
                                contactHint = strings.whatsappCopied
                            }
                        },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = WhatsAppGreen,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.height(48.dp).testTag("open_active_whatsapp")
                    ) {
                        Text(strings.openWhatsApp, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                listOf(
                    "میں باہر کھڑا ہوں",
                    "5 منٹ میں پہنچ رہا ہوں",
                    "لوکیشن بھیج دیں"
                ).forEachIndexed { index, text ->
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { onQuickMessage(text) }
                            .testTag("quick_chat_chip_$index")
                    ) {
                        Text(
                            text = text,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (phoneDisplay.isNotBlank()) {
                    OutlinedButton(
                        onClick = {
                            openPhoneDialer(context, phoneDisplay)
                            contactHint = if (strings.isUrdu) "ڈرائیور سے رابطہ: $phoneDisplay" else "Dialing driver: $phoneDisplay"
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.callDriver, fontSize = 12.sp)
                    }
                }
                OutlinedButton(
                    onClick = onOpenChat,
                    modifier = Modifier.weight(1.2f).testTag("open_passenger_chat"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.ChatBubbleOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (messageCount > 0) "$quickChatLabel ($messageCount)" else quickChatLabel,
                        fontSize = 12.sp
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        val tripDetails = buildString {
                            appendLine("SafarPK Live Trip")
                            appendLine("Driver: ${ride.acceptedDriverName ?: "Driver"}")
                            appendLine("Vehicle: ${ride.acceptedDriverModel.orEmpty()}")
                            appendLine("Plate: ${ride.acceptedDriverPlate.orEmpty()}")
                            appendLine("Rating: ${ride.acceptedDriverRating ?: "—"}")
                            appendLine("Pickup: ${ride.pickupArea}")
                            appendLine("Drop-off: ${ride.dropoffArea}")
                            appendLine("Status: $statusText")
                            append("Fare: ${strings.pkrPrefix} ${ride.acceptedFarePkr ?: ride.offeredFarePkr}")
                        }
                        if (!shareLiveTripText(context, "SafarPK Live Trip Details", tripDetails)) {
                            clipboard.setText(AnnotatedString(tripDetails))
                            contactHint = strings.tripSharedMsg
                        }
                    },
                    modifier = Modifier.weight(1f).height(48.dp).testTag("share_active_ride_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(if (strings.isUrdu) "سفر شیئر کریں" else "Share Ride", fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = onOpenSafety,
                    modifier = Modifier.weight(0.8f).height(48.dp).testTag("safety_sos_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SafarRed, contentColor = Color.White),
                    contentPadding = PaddingValues(horizontal = 12.dp)
                ) {
                    Icon(Icons.Rounded.Shield, contentDescription = strings.safetySosBtn, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "SOS",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
            if (contactHint != null) {
                Surface(shape = RoundedCornerShape(10.dp), color = SafarLime.copy(alpha = 0.25f)) {
                    Text(
                        text = contactHint!!,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = SafarLimeInk,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onCancel,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("cancel_active_ride_button"),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = SafarRed),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        if (strings.isUrdu) "سفر منسوخ کریں" else "Cancel Ride",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun RateRideCard(
    ride: RideRequestEntity,
    strings: AppStrings,
    onSubmit: (Int) -> Unit
) {
    var stars by remember { mutableIntStateOf(5) }
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(strings.rideCompleted, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
            Text(
                text = "${strings.rateYourRide}: ${ride.acceptedDriverName ?: ""}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            Row {
                for (i in 1..5) {
                    IconButton(onClick = { stars = i }) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = "$i stars",
                            tint = if (i <= stars) SafarAmber else MaterialTheme.colorScheme.outline,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
            }
            Button(
                onClick = { onSubmit(stars) },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SafarEmerald)
            ) {
                Text(strings.submitRating, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun TripProgressStepper(
    status: String,
    strings: AppStrings
) {
    val activeStep = when (status) {
        RideStatus.ACCEPTED.name -> 0
        RideStatus.ARRIVED.name -> 1
        RideStatus.IN_PROGRESS.name -> 2
        RideStatus.COMPLETED.name -> 3
        else -> 0
    }
    val labels = listOf(strings.stepBooked, strings.stepArrived, strings.stepOnTrip, strings.stepDone)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
            .padding(horizontal = 10.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            labels.forEachIndexed { index, _ ->
                val reached = index <= activeStep
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(if (reached) SafarEmerald else MaterialTheme.colorScheme.outlineVariant),
                    contentAlignment = Alignment.Center
                ) {
                    if (index < activeStep || activeStep == 3) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = SafarLime,
                            modifier = Modifier.size(14.dp)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (reached) SafarLime else Color.White)
                        )
                    }
                }
                if (index < labels.lastIndex) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(3.dp)
                            .background(
                                if (index < activeStep) SafarEmeraldVibrant
                                else MaterialTheme.colorScheme.outlineVariant
                            )
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            labels.forEachIndexed { index, label ->
                Text(
                    text = label,
                    fontSize = 10.sp,
                    fontWeight = if (index == activeStep) FontWeight.ExtraBold else FontWeight.SemiBold,
                    color = if (index <= activeStep) SafarEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PassengerHistoryTab(
    strings: AppStrings,
    rides: List<RideRequestEntity>,
    drivers: List<DriverEntity>,
    onBookAgain: (RideRequestEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var receiptRide by remember { mutableStateOf<RideRequestEntity?>(null) }
    var receiptCopied by remember { mutableStateOf(false) }

    if (rides.isEmpty()) {
        Box(modifier = modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(56.dp), tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
                Spacer(Modifier.height(10.dp))
                Text(strings.noTripsYet, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(strings.noTripsTip, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        return
    }
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            val completedRides = rides.filter { it.status == RideStatus.COMPLETED.name }
            val totalSpent = completedRides.sumOf { it.acceptedFarePkr ?: it.offeredFarePkr }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Column {
                    Text(strings.rideHistoryTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                    Text(
                        text = strings.tapForReceipt,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        strings.totalTripsLabel to "${rides.size}",
                        strings.stepDone to "${completedRides.size}",
                        strings.totalSpentLabel to "${strings.pkrPrefix} $totalSpent"
                    ).forEach { (label, value) ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            shadowElevation = 1.dp,
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = value,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 15.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = label,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
        items(rides, key = { it.id }) { ride ->
            val historyPhone = ride.acceptedDriverPhone
                ?: drivers.firstOrNull { it.id == ride.acceptedDriverId }?.phone
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 1.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("history_ride_${ride.id}")
                    .clip(RoundedCornerShape(16.dp))
                    .clickable {
                        receiptCopied = false
                        receiptRide = ride
                    }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    VehicleIllustration(
                        category = VehicleCategory.fromId(ride.vehicleCategory),
                        width = 68.dp,
                        height = 42.dp,
                        cornerRadius = 8.dp
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = if (strings.isUrdu) "${ride.pickupAreaUr} ← ${ride.dropoffAreaUr}"
                            else "${ride.pickupArea} → ${ride.dropoffArea}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val badgeColor = when (ride.status) {
                                RideStatus.COMPLETED.name -> SafarEmeraldVibrant
                                RideStatus.CANCELLED.name -> SafarRed
                                RideStatus.OPEN.name -> SafarAmber
                                else -> SafarSky
                            }
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = badgeColor.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = ride.status.replace('_', ' '),
                                    color = badgeColor,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            Text(
                                text = ride.acceptedDriverName ?: strings.passengerOfferNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                        if (ride.acceptedDriverModel != null) {
                            Text(
                                text = "${ride.acceptedDriverModel}${ride.acceptedDriverYear?.let { " ($it)" } ?: ""}",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        if (ride.status == RideStatus.CANCELLED.name && ride.note.isNotBlank()) {
                            Text(
                                text = ride.note,
                                fontSize = 11.sp,
                                color = SafarRed,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1
                            )
                        }
                        if (!historyPhone.isNullOrBlank() && ride.acceptedDriverId != null) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(top = 4.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val message = if (strings.isUrdu) {
                                            "سلام، سفر #${ride.id} کے بعد میری ایک چیز گم ہے۔ براہِ کرم رابطہ کریں۔"
                                        } else {
                                            "Hi, I lost an item after ride #${ride.id}. Please contact me."
                                        }
                                        openWhatsAppChat(context, historyPhone, message)
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                    modifier = Modifier.weight(1f).height(34.dp).testTag("history_lost_found_${ride.id}")
                                ) {
                                    Icon(Icons.Rounded.Chat, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        if (strings.isUrdu) "گمشدہ چیز • واٹس ایپ" else "Lost & Found • WhatsApp",
                                        fontSize = 9.sp,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                                OutlinedButton(
                                    onClick = { openPhoneDialer(context, historyPhone) },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                    modifier = Modifier.height(34.dp).testTag("history_call_driver_${ride.id}")
                                ) {
                                    Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(3.dp))
                                    Text(if (strings.isUrdu) "کال" else "Call", fontSize = 9.sp)
                                }
                            }
                        }
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "${strings.pkrPrefix} ${ride.acceptedFarePkr ?: ride.offeredFarePkr}",
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Icon(
                            imageVector = Icons.Rounded.ReceiptLong,
                            contentDescription = strings.receiptTitle,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }

    // Digital Fare Receipt Bottom Sheet
    receiptRide?.let { ride ->
        val clipboard = LocalClipboardManager.current
        val category = VehicleCategory.fromId(ride.vehicleCategory)
        val fare = ride.acceptedFarePkr ?: ride.offeredFarePkr
        val routeText = if (strings.isUrdu) "${ride.pickupAreaUr} ← ${ride.dropoffAreaUr}" else "${ride.pickupArea} → ${ride.dropoffArea}"

        ModalBottomSheet(
            onDismissRequest = { receiptRide = null },
            modifier = Modifier.testTag("receipt_bottom_sheet")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.ReceiptLong, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = strings.receiptTitle,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Surface(shape = RoundedCornerShape(50), color = SafarLime) {
                        Text(
                            text = ride.status,
                            color = SafarLimeInk,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                // Driver + Original Car Photo Header
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        DriverAvatar(avatarKey = ride.acceptedDriverAvatar ?: "avatar_1", size = 48.dp, borderColor = SafarLime)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = ride.acceptedDriverName ?: strings.driverLabel,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp
                            )
                            Text(
                                text = "${ride.acceptedDriverModel ?: (if (strings.isUrdu) category.nameUr else category.nameEn)}${ride.acceptedDriverYear?.let { " • $it" } ?: ""}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (ride.acceptedDriverPlate != null) {
                                Text(
                                    text = ride.acceptedDriverPlate,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        VehicleIllustration(
                            category = category,
                            width = 92.dp,
                            height = 56.dp,
                            cornerRadius = 10.dp
                        )
                    }
                }

                // Route & Fare Breakdown
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(routeText, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        ReceiptRow(strings.distanceLabel, "${ride.distanceKm} ${strings.kmUnit}")
                        ReceiptRow(strings.paymentLabel, ride.paymentMethod)
                        val historyDriverPhone = ride.acceptedDriverPhone
                            ?: drivers.firstOrNull { it.id == ride.acceptedDriverId }?.phone
                        if (!historyDriverPhone.isNullOrBlank()) {
                            ReceiptRow(strings.whatsappLabel, historyDriverPhone)
                        }
                        ReceiptRow(
                            if (strings.isUrdu) "گاڑی کی قسم" else "Vehicle",
                            if (strings.isUrdu) category.nameUr else category.nameEn
                        )
                        if (ride.passengerRating > 0) {
                            ReceiptRow(strings.ratingLabel, "★".repeat(ride.passengerRating))
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (strings.isUrdu) "کل کرایہ" else "Total Fare",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp
                            )
                            Text(
                                text = "${strings.pkrPrefix} $fare",
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 20.sp
                            )
                        }
                        Text(
                            text = if (strings.isUrdu) {
                                "طے شدہ کرائے کے علاوہ انتظار کا کوئی چارج نہیں"
                            } else {
                                "No extra charge for waiting"
                            },
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (receiptCopied) {
                    Text(
                        text = strings.receiptCopied,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { receiptRide = null },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(strings.closeBtn, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = {
                            val historyPhone = ride.acceptedDriverPhone
                                ?: drivers.firstOrNull { it.id == ride.acceptedDriverId }?.phone
                            val summary = buildString {
                                appendLine("SafarPK Receipt #${ride.id}")
                                appendLine("Route: $routeText")
                                appendLine("Driver: ${ride.acceptedDriverName ?: "N/A"}")
                                if (!historyPhone.isNullOrBlank()) appendLine("WhatsApp: $historyPhone")
                                appendLine("Vehicle: ${ride.acceptedDriverModel ?: category.nameEn} (${ride.acceptedDriverYear ?: "-"}) • ${ride.acceptedDriverPlate ?: "-"}")
                                appendLine("Distance: ${ride.distanceKm} km")
                                appendLine("Payment: ${ride.paymentMethod}")
                                appendLine("Total Fare: Rs $fare")
                            }
                            clipboard.setText(AnnotatedString(summary))
                            receiptCopied = true
                        },
                        modifier = Modifier.weight(1.4f).testTag("copy_receipt_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SafarEmerald)
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.copyReceipt, fontWeight = FontWeight.Bold)
                    }
                }
                Button(
                    onClick = {
                        receiptRide = null
                        onBookAgain(ride)
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("book_again_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SafarLime,
                        contentColor = SafarLimeInk
                    )
                ) {
                    Icon(Icons.Rounded.DirectionsCar, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.bookAgainBtn, fontWeight = FontWeight.ExtraBold)
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun ReceiptRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun OnlineDriversShowcaseRow(
    drivers: List<DriverEntity>,
    strings: AppStrings,
    onDriverClick: (DriverEntity) -> Unit
) {
    var selectedCatFilter by remember { mutableStateOf("ALL") }
    val filteredDrivers = remember(drivers, selectedCatFilter) {
        if (selectedCatFilter == "ALL") drivers
        else {
            val targetCat = VehicleCategory.fromId(selectedCatFilter)
            drivers.filter { targetCat.matchesCategoryId(it.vehicleCategory) }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Column {
            Text(
                text = "${strings.nearbyDriversTitle} (${filteredDrivers.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = strings.tapToInspectDriver,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(
                selected = selectedCatFilter == "ALL",
                onClick = { selectedCatFilter = "ALL" },
                label = { Text(strings.filterAll, fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = SafarEmerald,
                    selectedLabelColor = SafarLime
                )
            )
            VehicleCategory.primaryCategories.forEach { cat ->
                if (drivers.any { cat.matchesCategoryId(it.vehicleCategory) }) {
                    FilterChip(
                        selected = selectedCatFilter == cat.id,
                        onClick = { selectedCatFilter = cat.id },
                        label = {
                            Text(
                                text = if (strings.isUrdu) cat.nameUr else cat.nameEn,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SafarEmerald,
                            selectedLabelColor = SafarLime
                        )
                    )
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            filteredDrivers.forEach { d ->
                val cat = VehicleCategory.fromId(d.vehicleCategory)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .width(196.dp)
                        .testTag("browse_driver_${d.id}")
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onDriverClick(d) }
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DriverAvatar(avatarKey = d.avatarKey, size = 40.dp, borderColor = SafarLime)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = d.name,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.sp,
                                    maxLines = 1
                                )
                                RatingChip(rating = d.rating)
                            }
                        }
                        VehicleIllustration(
                            category = cat,
                            width = 176.dp,
                            height = 92.dp,
                            cornerRadius = 12.dp,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = d.vehicleModel,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                maxLines = 1
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(shape = RoundedCornerShape(6.dp), color = SafarEmerald) {
                                    Text(
                                        text = "${d.vehicleYear}",
                                        color = SafarLime,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Text(
                                    text = d.vehiclePlate,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}


