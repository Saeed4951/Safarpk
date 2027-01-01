package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.Luggage
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Calendar
import java.util.Date
import java.text.SimpleDateFormat
import java.util.Locale
import com.example.R
import com.example.data.maps.DeviceLocationHelper
import com.example.data.firebase.UserProfileDoc
import com.example.localization.AppStrings
import com.example.model.AppRole
import com.example.model.CityRoute
import com.example.model.PakistanData
import com.example.model.PeshawarData
import com.example.model.PeshawarLocation
import com.example.model.PaymentMethod
import com.example.model.VehicleCategory
import com.example.model.isValidPkMobilePhone
import com.example.ui.BookingDraft
import com.example.ui.theme.SafarEmerald
import com.example.ui.theme.SafarEmeraldVibrant
import com.example.ui.theme.SafarLime
import com.example.ui.theme.SafarLimeInk
import com.example.ui.theme.SafarRed
import com.example.ui.theme.SafarSky
import com.example.ui.components.DRIVOPK_SUPPORT_EMAIL

private val INDRIVE_CARD_ORDER = VehicleCategory.primaryCategories

private val SMART_PESHAWAR_PLACE_IDS = listOf(
    "hayatabad_1",
    "kth_hospital",
    "hmc_hospital",
    "uop_campus",
    "saddar",
    "karkhano",
    "faisal_movers_adda",
    "airport",
    "hayatabad_2",
    "hayatabad_3",
    "hayatabad_4",
    "hayatabad_5",
    "hayatabad_6",
    "hayatabad_7",
    "haji_camp",
    "charsadda_adda",
    "ring_road"
)

private val POPULAR_INTERCITY_IDS = listOf(
    "pew_isb",
    "pew_mardan",
    "pew_nowshera",
    "pew_swat",
    "pew_charsadda",
    "pew_kohat",
    "pew_lhr"
)

private fun shortVehicleLabel(category: VehicleCategory, isUrdu: Boolean): String =
    if (isUrdu) category.nameUr else category.nameEn

private fun routeDurationLabel(minutes: Int, isUrdu: Boolean): String =
    if (minutes >= 60) {
        val hours = minutes / 60
        val remainingMinutes = minutes % 60
        if (isUrdu) "$hours گھنٹے $remainingMinutes منٹ" else "${hours}h ${remainingMinutes}m"
    } else {
        if (isUrdu) "$minutes منٹ" else "$minutes min"
    }

/**
 * Modern, sleek inDrive-style Passenger Booking Home Screen:
 * - Top 55% full-screen interactive OpenStreetMap (Light & Dark modes)
 * - Floating black "Pickup point: [Area] >" pill directly above a crisp central map pin
 * - Floating top-left menu/mode switcher (Passenger / Driver / Admin & اردو / English)
 * - Floating "My Location" button on the right
 * - Rounded bottom sheet with horizontal vehicle cards, "Where to & for how much?" search bar,
 *   and smart Peshawar places list with live distance (km) calculated from current pickup.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InDrivePassengerBookingHome(
    strings: AppStrings,
    draft: BookingDraft,
    onlineDriversCount: Int,
    hasActiveRide: Boolean,
    isSearchingDrivers: Boolean,
    isAccountSuspended: Boolean,
    isLocatingGps: Boolean,
    isNetworkConnected: Boolean,
    connectionState: com.example.ui.util.NetworkConnectionState = if (isNetworkConnected) com.example.ui.util.NetworkConnectionState.ONLINE else com.example.ui.util.NetworkConnectionState.OFFLINE,
    onRetryNetwork: () -> Unit = {},
    currentRole: AppRole,
    canAccessAdmin: Boolean = false,
    userProfile: UserProfileDoc? = null,
    profileReady: Boolean = false,
    totalPassengerRides: Int = 0,
    onUpdateProfile: (String, String) -> Unit = { _, _ -> },
    darkTheme: Boolean,
    onRoleSelected: (AppRole) -> Unit,
    onToggleLanguage: () -> Unit,
    onToggleDarkTheme: () -> Unit,
    onLogout: () -> Unit,
    onSetCityToCity: (Boolean) -> Unit,
    onSetPickup: (PeshawarLocation) -> Unit,
    onSetDropoff: (PeshawarLocation) -> Unit,
    onSetCityRoute: (CityRoute) -> Unit,
    onSelectRouteAlternative: (Int) -> Unit,
    onSelectCategory: (VehicleCategory) -> Unit,
    onOpenPickupPicker: () -> Unit,
    onOpenFareDrawer: () -> Unit,
    onSelectSmartPlace: (PeshawarLocation) -> Unit = onSetDropoff,
    onSelectSmartCityRoute: (CityRoute) -> Unit = onSetCityRoute,
    showFareControls: Boolean = false,
    autoAcceptOffer: Boolean = false,
    onToggleAutoAcceptOffer: (Boolean) -> Unit = {},
    onAdjustFare: (Int) -> Unit = {},
    onSetFare: (Int) -> Unit = {},
    onSetPayment: (PaymentMethod) -> Unit = {},
    onSetSchedule: (Long?) -> Unit = {},
    onSetPassengerCount: (Int) -> Unit = {},
    onSetReturnTripDiscount: (Boolean) -> Unit = {},
    onSetHospitalPriority: (Boolean) -> Unit = {},
    onRequestRide: () -> Unit = {},
    onDismissFareControls: () -> Unit = {},
    onUseGpsClick: () -> Unit,
    mapPickMode: String? = null, // "FROM" or "TO" when user taps "Select on map"
    isConfirmingMapPick: Boolean = false,
    isMapPaused: Boolean = false,
    onConfirmMapPick: (Double, Double) -> Unit = { _, _ -> },
    onCancelMapPick: () -> Unit = {},
    onSelectCity: (String) -> Unit = {},
    activeRideStatus: String? = null,
    liveDriverLat: Double? = null,
    liveDriverLng: Double? = null,
    activeRideContent: (@Composable () -> Unit)? = null,
    ratingBannerContent: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.35f
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    var showModeMenu by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showProfileDialog by remember { mutableStateOf(false) }
    var profileName by remember { mutableStateOf("") }
    var profilePhone by remember { mutableStateOf("") }
    var profileSaveRequested by remember { mutableStateOf(false) }
    var showDistrictPicker by remember { mutableStateOf(false) }
    var recenterSignal by remember { mutableIntStateOf(0) }
    var isPinLifted by remember { mutableStateOf(false) }
    LaunchedEffect(profileReady, userProfile) {
        if (profileReady) {
            profileName = userProfile?.displayName.orEmpty()
            profilePhone = userProfile?.phone.orEmpty()
            if (profileName.isBlank() || profileName == "" || profilePhone.isBlank()) {
                showProfileDialog = true
            }
        }
    }
    LaunchedEffect(profileSaveRequested, userProfile) {
        if (profileSaveRequested &&
            userProfile?.displayName == profileName.trim() &&
            userProfile?.phone == profilePhone.trim()
        ) {
            profileSaveRequested = false
            showProfileDialog = false
        }
    }
    var mapPickLat by remember(draft.pickup.lat, draft.dropoff.lat, mapPickMode) {
        mutableStateOf(if (mapPickMode == "TO") draft.dropoff.lat else draft.pickup.lat)
    }
    var mapPickLon by remember(draft.pickup.lon, draft.dropoff.lon, mapPickMode) {
        mutableStateOf(if (mapPickMode == "TO") draft.dropoff.lon else draft.pickup.lon)
    }
    val mapPickArea = remember(mapPickLat, mapPickLon, mapPickMode) {
        if (mapPickMode == null) {
            draft.pickup
        } else {
            val city = PakistanData.detectCityForCoordinates(mapPickLat, mapPickLon)
            PakistanData.landmarksForCity(city).minByOrNull { loc ->
                val latDelta = loc.lat - mapPickLat
                val lonDelta = loc.lon - mapPickLon
                latDelta * latDelta + lonDelta * lonDelta
            } ?: PeshawarData.findNearestLandmark(mapPickLat, mapPickLon)
        }
    }

    val smartPlaces = remember(draft.activeCity) {
        if (draft.activeCity.equals("Peshawar", ignoreCase = true)) {
            val byId = PeshawarData.intracityLocations.associateBy { it.id }
            SMART_PESHAWAR_PLACE_IDS.mapNotNull { byId[it] }
        } else {
            PakistanData.landmarksForCity(draft.activeCity)
        }
    }
    val popularRoutes = remember(draft.activeCity) {
        val cityMatches = PeshawarData.cityToCityRoutes.filter {
            it.fromEn.contains(draft.activeCity, ignoreCase = true) ||
                it.toEn.contains(draft.activeCity, ignoreCase = true)
        }
        if (cityMatches.isNotEmpty()) {
            cityMatches.take(8)
        } else {
            val byId = PeshawarData.cityToCityRoutes.associateBy { it.id }
            POPULAR_INTERCITY_IDS.mapNotNull { byId[it] }
        }
    }

    val pickupLabelText = if (draft.isCityToCity) {
        if (strings.isUrdu) draft.cityRoute.fromUr else draft.cityRoute.fromEn
    } else {
        if (strings.isUrdu) draft.pickup.nameUr else draft.pickup.nameEn
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val totalHeight = maxHeight
        val sheetOverlap = 26.dp
        val mapHeight = when {
            mapPickMode != null -> totalHeight * 0.72f
            hasActiveRide -> totalHeight * 0.42f
            showFareControls -> totalHeight * 0.40f
            else -> totalHeight * 0.55f
        }

        // 1. TOP 55% FULL-BLEED INTERACTIVE MAP
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(mapHeight + sheetOverlap)
                .align(Alignment.TopCenter)
        ) {
            PeshawarInteractiveMap(
                pickup = draft.pickup,
                dropoff = draft.dropoff,
                isUrdu = strings.isUrdu,
                isSearchingDrivers = isSearchingDrivers,
                selectedCategory = draft.selectedCategory,
                routeResult = draft.liveRoute,
                isLoadingRoute = draft.isLoadingRoute,
                onlineDriversCount = onlineDriversCount,
                fullBleedMode = true,
                centerPickupPinMode = mapPickMode != null || (!hasActiveRide && !draft.isCityToCity && !showFareControls),
                recenterSignal = recenterSignal,
                isSuspended = isMapPaused,
                activeRideStatus = activeRideStatus,
                liveDriverLat = liveDriverLat,
                liveDriverLng = liveDriverLng,
                onUserPanCenterChanged = { lat, lon ->
                    if (mapPickMode != null) {
                        mapPickLat = lat
                        mapPickLon = lon
                    } else if (!draft.isCityToCity && !hasActiveRide) {
                        val isExactUserPin = draft.pickup.id.startsWith("custom_") ||
                            draft.pickup.id.startsWith("osm_") ||
                            draft.pickup.id.startsWith("gps_")
                        if (!isExactUserPin) {
                            val nearest = PeshawarData.findNearestLandmark(lat, lon)
                            if (nearest.id != draft.pickup.id) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSetPickup(nearest)
                            }
                        }
                    }
                    isPinLifted = false
                },
                onLocationTap = { loc ->
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    if (mapPickMode == "FROM") {
                        mapPickLat = loc.lat
                        mapPickLon = loc.lon
                        onSetPickup(loc)
                    } else if (mapPickMode == "TO") {
                        mapPickLat = loc.lat
                        mapPickLon = loc.lon
                        onSetDropoff(loc)
                    } else {
                        onSelectSmartPlace(loc)
                    }
                },
                modifier = Modifier.fillMaxSize()
            )

            // Subtle offline reconnecting banner under status bar
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Top Floating Controls Row: Menu/Mode switcher (left) & quick اردو/EN + Theme pill (right)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (isDark) Color(0xFF141C18).copy(alpha = 0.94f) else Color.White.copy(alpha = 0.96f),
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .size(48.dp)
                            .border(
                                width = 1.dp,
                                color = if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.06f),
                                shape = CircleShape
                            )
                            .clip(CircleShape)
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                showModeMenu = true
                            }
                            .testTag("home_menu_mode_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Menu,
                                contentDescription = if (strings.isUrdu) "مینو اور موڈ سوئچر" else "Menu and mode switcher",
                                tint = if (isDark) SafarLime else Color(0xFF15803D),
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Subtle dark/light quick toggle pill
                        Surface(
                            shape = CircleShape,
                            color = if (isDark) Color(0xFF141C18).copy(alpha = 0.94f) else Color.White.copy(alpha = 0.96f),
                            shadowElevation = 6.dp,
                            modifier = Modifier
                                .size(48.dp)
                                .border(
                                    width = 1.dp,
                                    color = if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.06f),
                                    shape = CircleShape
                                )
                                .clip(CircleShape)
                                .clickable {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleDarkTheme()
                                }
                                .testTag("theme_toggle_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (darkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                    contentDescription = if (darkTheme) "Light mode" else "Dark mode",
                                    tint = if (isDark) SafarLime else Color(0xFF15803D),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        // Compact اردو / EN pill
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (isDark) Color(0xFF141C18).copy(alpha = 0.94f) else Color.White.copy(alpha = 0.96f),
                            shadowElevation = 6.dp,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .border(
                                    width = 1.dp,
                                    color = if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.06f),
                                    shape = RoundedCornerShape(50)
                                )
                                .clip(RoundedCornerShape(50))
                                .clickable {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleLanguage()
                                }
                                .testTag("language_toggle_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Language,
                                    contentDescription = stringResource(R.string.cd_language_toggle),
                                    tint = if (isDark) SafarLime else SafarEmerald,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (strings.isUrdu) "EN" else "اردو",
                                    color = if (isDark) Color.White else Color(0xFF15803D),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                    if (connectionState != com.example.ui.util.NetworkConnectionState.ONLINE) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (connectionState == com.example.ui.util.NetworkConnectionState.RECONNECTED) {
                                SafarEmerald
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            shadowElevation = 2.dp,
                            modifier = Modifier.fillMaxWidth().testTag("passenger_connection_status")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = if (connectionState == com.example.ui.util.NetworkConnectionState.RECONNECTED) {
                                        if (strings.isUrdu) "آن لائن" else "Online"
                                    } else {
                                        if (strings.isUrdu) "دوبارہ رابطہ ہو رہا ہے..." else "Reconnecting..."
                                    },
                                    color = if (connectionState == com.example.ui.util.NetworkConnectionState.RECONNECTED) {
                                        Color.White
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                if (connectionState == com.example.ui.util.NetworkConnectionState.OFFLINE) {
                                    Text(
                                        text = if (strings.isUrdu) "دوبارہ کوشش" else "Retry",
                                        color = SafarEmeraldVibrant,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable(onClick = onRetryNetwork)
                                            .padding(horizontal = 6.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                SignalStatusBanner(
                    connectionState = connectionState,
                    isUrdu = strings.isUrdu,
                    onRetryClick = onRetryNetwork,
                    rounded = true
                )
            }

            // Center Map Pin + Floating Black "Pickup point / Drop-off point" Pill Badge
            if (!hasActiveRide) {
                val isPickingDropoff = mapPickMode == "TO"
                val pinAccent = if (isPickingDropoff) SafarRed else (if (isDark) SafarLime else SafarEmerald)
                val badgeText = when (mapPickMode) {
                    "TO" -> if (strings.isUrdu) "منزل: ${mapPickArea.nameUr}" else "Drop-off: ${mapPickArea.nameEn}"
                    "FROM" -> if (strings.isUrdu) "پک اپ: ${mapPickArea.nameUr}" else "Pickup: ${mapPickArea.nameEn}"
                    else -> if (strings.isUrdu) "پک اپ پوائنٹ: $pickupLabelText" else "Pickup point: $pickupLabelText"
                }
                val pinBounce by animateDpAsState(
                    targetValue = if (isPinLifted) (-8).dp else 0.dp,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "pin_bounce"
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .offset(y = (-24).dp + pinBounce),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Floating black pill badge right above the central pin
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0xFF15803D),
                        shadowElevation = 8.dp,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .border(
                                width = 1.dp,
                                color = if (isPickingDropoff) SafarRed.copy(alpha = 0.8f) else (if (isDark) SafarLime.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.2f)),
                                shape = RoundedCornerShape(50)
                            )
                            .clip(RoundedCornerShape(50))
                            .clickable(enabled = mapPickMode == null) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenPickupPicker()
                            }
                            .testTag("pickup_selector")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            isPickingDropoff -> SafarRed
                                            DeviceLocationHelper.isGpsLocation(draft.pickup) -> SafarSky
                                            else -> SafarLime
                                        }
                                    )
                            )
                            Text(
                                text = badgeText,
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (mapPickMode == null) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = SafarLime,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(4.dp))

                    // Central pin head + crisp stem + ground halo dot
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .shadow(6.dp, CircleShape)
                                .clip(CircleShape)
                                .background(pinAccent)
                                .border(3.dp, Color.White, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(if (isPickingDropoff) Color.White else (if (isDark) SafarLimeInk else SafarLime))
                            )
                        }
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(16.dp)
                                .background(pinAccent)
                        )
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(pinAccent.copy(alpha = 0.28f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(pinAccent)
                            )
                        }
                    }
                }
            }

            // Floating "My Location" Button on the Right above the sheet edge
            Surface(
                shape = CircleShape,
                color = if (isDark) Color(0xFF141C18).copy(alpha = 0.96f) else Color.White,
                shadowElevation = 6.dp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 14.dp, bottom = sheetOverlap + 14.dp)
                    .size(48.dp)
                    .border(
                        width = 1.dp,
                        color = if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.06f),
                        shape = CircleShape
                    )
                    .clip(CircleShape)
                    .clickable(enabled = !isLocatingGps) {
                        recenterSignal += 1
                        onUseGpsClick()
                    }
                    .testTag("use_gps_pickup_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (isLocatingGps) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = if (isDark) SafarLime else SafarEmerald,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.MyLocation,
                            contentDescription = stringResource(R.string.cd_use_gps_location),
                            tint = if (DeviceLocationHelper.isGpsLocation(draft.pickup)) SafarSky else (if (isDark) SafarLime else Color(0xFF15803D)),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            // Small online driver availability chip on bottom-left above sheet (when drivers online)
            if (!hasActiveRide && !showFareControls && onlineDriversCount > 0) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = SafarEmerald.copy(alpha = 0.94f),
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 14.dp, bottom = sheetOverlap + 14.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(SafarLime)
                        )
                        Text(
                            text = if (strings.isUrdu) "$onlineDriversCount آن لائن ڈرائیورز" else "$onlineDriversCount nearby",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            if (showFareControls && (draft.liveRoute?.routeOptions?.size ?: 0) > 1) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = sheetOverlap + 62.dp)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    draft.liveRoute?.routeOptions?.forEachIndexed { index, route ->
                        val selected = index == draft.liveRoute?.selectedRouteIndex
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (selected) SafarLime else MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                            shadowElevation = 5.dp,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { onSelectRouteAlternative(index) }
                                .testTag("map_route_option_$index")
                        ) {
                            Text(
                                text = if (strings.isUrdu) {
                                    "راستہ ${index + 1} • ${route.distanceKm} کلومیٹر • ${routeDurationLabel(route.durationMinutes, true)}"
                                } else {
                                    "Route ${index + 1} • ${route.distanceKm} km • ${routeDurationLabel(route.durationMinutes, false)}"
                                },
                                color = if (selected) SafarLimeInk else MaterialTheme.colorScheme.onSurface,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }
        }

        // 2. SLEEK BOTTOM BOOKING SHEET (ROUNDED TOP CORNERS)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(totalHeight - mapHeight)
                .align(Alignment.BottomCenter),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            shadowElevation = 14.dp
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Crisp drag handle pill
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp, bottom = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(40.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.28f))
                    )
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = 0.dp, horizontal = 4.dp), // start = 16.dp, end = 16.dp, top = 4.dp, bottom = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Suspended warning banner (fake booking protection)
                    if (isAccountSuspended) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = SafarRed.copy(alpha = 0.14f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, SafarRed, RoundedCornerShape(10.dp))
                                    .testTag("passenger_suspended_banner")
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.Block, contentDescription = null, tint = SafarRed)
                                    Text(
                                        text = if (strings.isUrdu) {
                                            "آپ کا اکاؤنٹ ایڈمن کی طرف سے معطل کر دیا گیا ہے۔ نئی بکنگ نہیں ہو سکتی۔"
                                        } else {
                                            "Your account is suspended by Admin. New ride bookings are disabled."
                                        },
                                        color = SafarRed,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }

                    // Map Pick Confirmation Card (when user tapped "Select on map")
                    if (mapPickMode != null) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                                Text(
                                    text = if (mapPickMode == "TO") {
                                        if (strings.isUrdu) "اپنا ڈراپ آف پوائنٹ کنفرم کریں" else "Confirm your drop-off point"
                                    } else {
                                        if (strings.isUrdu) "اپنا پک اپ پوائنٹ کنفرم کریں" else "Confirm your pickup point"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = if (strings.isUrdu) {
                                        "${mapPickArea.nameUr} • ${mapPickArea.landmarkUr}"
                                    } else {
                                        "${mapPickArea.nameEn} • ${mapPickArea.landmarkEn}"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (mapPickMode == "FROM") {
                                        OutlinedButton(
                                            onClick = {
                                                recenterSignal += 1
                                                onUseGpsClick()
                                            },
                                            enabled = !isLocatingGps,
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.height(50.dp).testTag("map_pick_my_location")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.MyLocation,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = if (strings.isUrdu) "میری لوکیشن" else "My location",
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = onCancelMapPick,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(0.42f).height(50.dp).testTag("map_pick_cancel")
                                    ) {
                                        Text(
                                            text = if (strings.isUrdu) "واپس" else "Cancel",
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    androidx.compose.material3.Button(
                                        onClick = { onConfirmMapPick(mapPickLat, mapPickLon) },
                                        enabled = !isConfirmingMapPick,
                                        shape = RoundedCornerShape(10.dp),
                                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                                            containerColor = SafarLime,
                                            contentColor = SafarLimeInk
                                        ),
                                        modifier = Modifier.weight(1f).height(50.dp).testTag("map_pick_confirm")
                                    ) {
                                        if (isConfirmingMapPick) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(18.dp),
                                                color = SafarLimeInk,
                                                strokeWidth = 2.dp
                                            )
                                        } else {
                                            Text(
                                                text = if (strings.isUrdu) "لاگو کریں" else "Apply",
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else if (showFareControls) {
                        item {
                            val fareStep = if (draft.isCityToCity) 100 else 20
                            val fairFare = draft.recommendedFarePkr
                            val saverFare = (fairFare * 0.85).toInt().coerceAtLeast(draft.minFarePkr)
                            val fastFare = (((fairFare * 1.20).toInt() + fareStep / 2) / fareStep) * fareStep
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 2.dp, vertical = 18.dp),
                                verticalArrangement = Arrangement.spacedBy(18.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (strings.isUrdu) "آپ کا راستہ" else "Your route",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = if (draft.isCityToCity) {
                                                "${draft.cityRoute.fromEn} → ${draft.cityRoute.toEn}"
                                            } else {
                                                "${draft.pickup.nameEn} → ${draft.dropoff.nameEn}"
                                            },
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    val paymentMethods = PaymentMethod.entries
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .clickable {
                                                val next = (paymentMethods.indexOf(draft.paymentMethod) + 1) % paymentMethods.size
                                                onSetPayment(paymentMethods[next])
                                            }
                                            .testTag("fare_payment_cycle")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Text(
                                                text = if (strings.isUrdu) draft.paymentMethod.labelUr else draft.paymentMethod.labelEn,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }

                                if ((draft.liveRoute?.routeOptions?.size ?: 0) > 1) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                                    ) {
                                        draft.liveRoute?.routeOptions?.forEachIndexed { index, route ->
                                            val selected = index == draft.liveRoute?.selectedRouteIndex
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = if (selected) SafarLime else MaterialTheme.colorScheme.surfaceVariant,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(50))
                                                    .clickable { onSelectRouteAlternative(index) }
                                                    .testTag("route_option_$index")
                                            ) {
                                                Text(
                                                    text = if (strings.isUrdu) {
                                                        "${index + 1} • ${route.distanceKm} کلومیٹر • ${routeDurationLabel(route.durationMinutes, true)}"
                                                    } else {
                                                        "${index + 1} • ${route.distanceKm} km • ${routeDurationLabel(route.durationMinutes, false)}"
                                                    },
                                                    color = if (selected) SafarLimeInk else MaterialTheme.colorScheme.onSurface,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    val minutes = draft.liveRoute?.durationMinutes
                                    Text(
                                        text = if (minutes == null) {
                                            if (draft.isCityToCity) {
                                                if (strings.isUrdu) {
                                                    "${draft.distanceKm} کلومیٹر • ${draft.cityRoute.durationLabelUr}"
                                                } else {
                                                    "${draft.distanceKm} km • ${draft.cityRoute.durationLabelEn}"
                                                }
                                            } else {
                                                "${draft.distanceKm} ${strings.kmUnit}"
                                            }
                                        } else if (strings.isUrdu) {
                                            "${draft.distanceKm} کلومیٹر • ${routeDurationLabel(minutes, true)}"
                                        } else {
                                            "${draft.distanceKm} km • ${routeDurationLabel(minutes, false)}"
                                        },
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                OutlinedButton(
                                    onClick = {
                                        val calendar = Calendar.getInstance().apply {
                                            draft.scheduledAtMillis?.let { timeInMillis = it }
                                        }
                                        val dateDialog = android.app.DatePickerDialog(
                                            context,
                                            { _, year, month, day ->
                                                val selected = Calendar.getInstance().apply {
                                                    set(Calendar.YEAR, year)
                                                    set(Calendar.MONTH, month)
                                                    set(Calendar.DAY_OF_MONTH, day)
                                                    set(Calendar.HOUR_OF_DAY, 9)
                                                    set(Calendar.MINUTE, 0)
                                                    set(Calendar.SECOND, 0)
                                                    set(Calendar.MILLISECOND, 0)
                                                }
                                                android.app.TimePickerDialog(
                                                    context,
                                                    { _, hour, minute ->
                                                        selected.set(Calendar.HOUR_OF_DAY, hour)
                                                        selected.set(Calendar.MINUTE, minute)
                                                        if (selected.timeInMillis > System.currentTimeMillis()) {
                                                            onSetSchedule(selected.timeInMillis)
                                                        } else {
                                                            android.widget.Toast.makeText(
                                                                context,
                                                                if (strings.isUrdu) "براہِ کرم مستقبل کا وقت منتخب کریں" else "Choose a future time",
                                                                android.widget.Toast.LENGTH_SHORT
                                                            ).show()
                                                        }
                                                    },
                                                    calendar.get(Calendar.HOUR_OF_DAY),
                                                    calendar.get(Calendar.MINUTE),
                                                    false
                                                ).show()
                                            },
                                            calendar.get(Calendar.YEAR),
                                            calendar.get(Calendar.MONTH),
                                            calendar.get(Calendar.DAY_OF_MONTH)
                                        )
                                        dateDialog.datePicker.minDate = System.currentTimeMillis()
                                        dateDialog.show()
                                    },
                                    modifier = Modifier.fillMaxWidth().testTag("schedule_ride_button"),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = draft.scheduledAtMillis?.let {
                                            val formatted = SimpleDateFormat("EEE, d MMM • h:mm a", Locale.getDefault()).format(Date(it))
                                            if (strings.isUrdu) "شیڈول: $formatted" else "Schedule ride • $formatted"
                                        } ?: if (strings.isUrdu) "سفر کا وقت شیڈول کریں" else "Schedule ride",
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                if (draft.scheduledAtMillis != null) {
                                    Text(
                                        text = if (strings.isUrdu) "شیڈول منسوخ کریں" else "Clear scheduled time",
                                        color = MaterialTheme.colorScheme.primary,
                                        fontSize = 12.sp,
                                        modifier = Modifier.align(Alignment.End).clickable { onSetSchedule(null) }
                                    )
                                }

                                if (draft.isCityToCity) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column {
                                                Text(
                                                    if (strings.isUrdu) "شیئرڈ سیٹیں" else "Shared seats",
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp
                                                )
                                                Text(
                                                    if (strings.isUrdu) "1 سے 4 مسافر" else "1–4 passengers",
                                                    fontSize = 10.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                OutlinedButton(
                                                    onClick = { onSetPassengerCount(draft.passengerCount - 1) },
                                                    enabled = draft.passengerCount > 1,
                                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                                    modifier = Modifier.height(38.dp)
                                                ) { Text("−") }
                                                Text(
                                                    "${draft.passengerCount}",
                                                    fontWeight = FontWeight.ExtraBold,
                                                    modifier = Modifier.padding(horizontal = 14.dp)
                                                )
                                                OutlinedButton(
                                                    onClick = { onSetPassengerCount(draft.passengerCount + 1) },
                                                    enabled = draft.passengerCount < 4,
                                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                                    modifier = Modifier.height(38.dp)
                                                ) { Text("+") }
                                            }
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                if (strings.isUrdu) "واپسی کے سفر پر 10% رعایت" else "10% return-trip discount",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp
                                            )
                                            Text(
                                                if (strings.isUrdu) "واپسی کا سفر شامل کریں" else "Include a return trip",
                                                fontSize = 10.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Switch(
                                            checked = draft.returnTripDiscount,
                                            onCheckedChange = onSetReturnTripDiscount,
                                            modifier = Modifier.testTag("return_trip_discount_switch")
                                        )
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (draft.hospitalPriority) SafarEmerald else SafarRed.copy(alpha = 0.14f),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .clickable { onSetHospitalPriority(!draft.hospitalPriority) }
                                        .testTag("hospital_priority_tag")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.LocalHospital,
                                            contentDescription = null,
                                            tint = if (draft.hospitalPriority) Color.White else SafarRed,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = if (strings.isUrdu) "＋ ہسپتال ترجیح" else "＋ Hospital / Medical priority",
                                            color = if (draft.hospitalPriority) Color.White else SafarRed,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 11.sp
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f))
                                        .padding(horizontal = 8.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    OutlinedButton(
                                        onClick = { onAdjustFare(-fareStep) },
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(vertical = 0.dp, horizontal = 4.dp), // horizontal = 14.dp, vertical = 18.dp),
                                        modifier = Modifier.height(46.dp).testTag("fare_decrease_button")
                                    ) {
                                        Text("−$fareStep", color = SafarRed, fontWeight = FontWeight.ExtraBold)
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = if (strings.isUrdu) "آپ کا کرایہ" else "Your offer",
                                            fontSize = 10.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "${strings.pkrPrefix} ${draft.finalOfferPkr}",
                                            fontSize = 22.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = { onAdjustFare(fareStep) },
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(vertical = 0.dp, horizontal = 4.dp), // horizontal = 14.dp, vertical = 18.dp),
                                        modifier = Modifier.height(46.dp).testTag("fare_increase_button")
                                    ) {
                                        Text("+$fareStep", color = SafarEmeraldVibrant, fontWeight = FontWeight.ExtraBold)
                                    }
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    listOf(
                                        Triple(if (strings.isUrdu) "کم کرایہ" else "Saver", saverFare, "saver"),
                                        Triple(if (strings.isUrdu) "مناسب" else "Fair", fairFare, "fair"),
                                        Triple(if (strings.isUrdu) "تیز" else "Fast", fastFare, "fast")
                                    ).forEach { (label, amount, tag) ->
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = if (draft.offeredFarePkr == amount) SafarLime else MaterialTheme.colorScheme.surfaceVariant,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .clickable { onSetFare(amount) }
                                                .testTag("fare_preset_$tag")
                                        ) {
                                            Text(
                                                text = "$label • ${strings.pkrPrefix} $amount",
                                                color = if (draft.offeredFarePkr == amount) SafarLimeInk else MaterialTheme.colorScheme.onSurface,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                        .padding(start = 12.dp, end = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (strings.isUrdu) "آفر خودکار قبول کریں" else "Auto-accept offer",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp
                                        )
                                        Text(
                                            text = if (strings.isUrdu) "پہلی ڈرائیور آفر خود قبول ہو گی" else "Accept the first pending driver bid",
                                            fontSize = 10.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = autoAcceptOffer,
                                        onCheckedChange = onToggleAutoAcceptOffer,
                                        modifier = Modifier.testTag("auto_accept_offer_switch")
                                    )
                                }

                                Button(
                                    onClick = onRequestRide,
                                    enabled = !isAccountSuspended,
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = SafarLime,
                                        contentColor = SafarLimeInk
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(56.dp)
                                        .testTag("request_ride_button")
                                ) {
                                    Text(
                                        text = if (strings.isUrdu) "ڈرائیور تلاش کریں • Rs ${draft.finalOfferPkr}" else "Find drivers • PKR ${draft.finalOfferPkr}",
                                        fontSize = 19.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                Text(
                                    text = if (strings.isUrdu) "واپس تلاش پر" else "Change destination",
                                    color = MaterialTheme.colorScheme.primary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .align(Alignment.CenterHorizontally)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable(onClick = onDismissFareControls)
                                        .padding(horizontal = 12.dp, vertical = 4.dp)
                                )
                            }
                        }
                    } else if (hasActiveRide && activeRideContent != null) {
                        item {
                            activeRideContent()
                        }
                    } else {
                        if (ratingBannerContent != null) {
                            item { ratingBannerContent() }
                        }

                        // Quick All-Pakistan City Selector Chips (10 major hubs)
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Quick button to browse/search ALL KPK districts (including small villages) & Pakistan hubs
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (isDark) Color(0xFF1F3228) else SafarEmerald.copy(alpha = 0.12f),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .border(
                                            width = 1.dp,
                                            color = if (isDark) SafarLime.copy(alpha = 0.55f) else SafarEmerald.copy(alpha = 0.45f),
                                            shape = RoundedCornerShape(50)
                                        )
                                        .clip(RoundedCornerShape(50))
                                        .clickable {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            showDistrictPicker = true
                                        }
                                        .testTag("all_districts_picker_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Search,
                                            contentDescription = null,
                                            tint = if (isDark) SafarLime else SafarEmerald,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = if (strings.isUrdu) "تمام اضلاع (${PakistanData.majorCityHubs.size})" else "All Districts (${PakistanData.majorCityHubs.size})",
                                            color = if (isDark) SafarLime else SafarEmerald,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1
                                        )
                                    }
                                }
                                PakistanData.majorCityHubs.forEach { hub ->
                                    val selected = draft.activeCity.equals(hub.nameEn, ignoreCase = true)
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = when {
                                            selected && isDark -> SafarLime
                                            selected -> SafarEmerald
                                            isDark -> Color(0xFF1E2924)
                                            else -> Color(0xFFF1F5F3)
                                        },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .border(
                                                width = 1.dp,
                                                color = when {
                                                    selected -> Color.Transparent
                                                    isDark -> Color.White.copy(alpha = 0.12f)
                                                    else -> Color.Black.copy(alpha = 0.08f)
                                                },
                                                shape = RoundedCornerShape(50)
                                            )
                                            .clip(RoundedCornerShape(50))
                                            .clickable {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onSelectCity(hub.nameEn)
                                            }
                                            .testTag("city_chip_${hub.id}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.LocationCity,
                                                contentDescription = null,
                                                tint = when {
                                                    selected && isDark -> SafarLimeInk
                                                    selected -> Color.White
                                                    isDark -> SafarLime
                                                    else -> SafarEmerald
                                                },
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = if (strings.isUrdu) hub.nameUr else hub.nameEn,
                                                color = when {
                                                    selected && isDark -> SafarLimeInk
                                                    selected -> Color.White
                                                    else -> MaterialTheme.colorScheme.onSurface
                                                },
                                                fontSize = 11.5.sp,
                                                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // A. Horizontal Vehicle Selector Cards (Mini, Comfort A/C, City to City, Rickshaw, Bike)
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(18.dp)
                            ) {
                                INDRIVE_CARD_ORDER.forEach { category ->
                                    val isSelected = if (category == VehicleCategory.CITY_TO_CITY) {
                                        draft.isCityToCity
                                    } else {
                                        !draft.isCityToCity && draft.selectedCategory == category
                                    }
                                    val estFare = if (category == VehicleCategory.CITY_TO_CITY) {
                                        category.estimateFare(draft.cityRoute.distanceKm)
                                    } else {
                                        category.estimateFare(draft.distanceKm)
                                    }
                                    SleekVehicleCard(
                                        category = category,
                                        label = shortVehicleLabel(category, strings.isUrdu),
                                        estimatedFare = estFare,
                                        isSelected = isSelected,
                                        isDark = isDark,
                                        isUrdu = strings.isUrdu,
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            if (category == VehicleCategory.CITY_TO_CITY) {
                                                onSetCityToCity(true)
                                                onSelectCategory(VehicleCategory.CITY_TO_CITY)
                                            } else {
                                                if (draft.isCityToCity) onSetCityToCity(false)
                                                onSelectCategory(category)
                                            }
                                        }
                                    )
                                }
                            }
                        }

                        // B. Large Rounded "Where to & for how much?" Search Bar
                        item {
                            Surface(
                                shape = RoundedCornerShape(32.dp),
                                color = if (isDark) Color(0xFF1A2821) else Color.White,
                                shadowElevation = 4.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(80.dp)
                                    .shadow(12.dp, RoundedCornerShape(32.dp))
                                    .border(
                                        width = 2.5.dp,
                                        brush = Brush.linearGradient(
                                            listOf(
                                                if (isDark) SafarLime else SafarEmeraldVibrant,
                                                SafarLime
                                            )
                                        ),
                                        shape = RoundedCornerShape(32.dp)
                                    )
                                    .clip(RoundedCornerShape(32.dp))
                                    .clickable {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onOpenFareDrawer()
                                    }
                                    .testTag("dropoff_selector")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(CircleShape)
                                            .background(if (isDark) SafarLime else SafarEmerald),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Search,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(30.dp)
                                        )
                                    }
                                    Text(
                                        text = if (strings.isUrdu) {
                                            "کہاں جانا ہے اور کتنا کرایہ؟"
                                        } else {
                                            "Where to & for how much?"
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontSize = 17.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = SafarLime
                                    ) {
                                        Text(
                                            text = "${strings.pkrPrefix} ${draft.finalOfferPkr}",
                                            color = SafarLimeInk,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // C. Smart Peshawar Places List (with live distance km) OR Popular City-to-City Routes
                        if (!draft.isCityToCity) {
                            itemsIndexed(
                                items = smartPlaces,
                                key = { _, loc -> "smart_place_${loc.id}" }
                            ) { index, loc ->
                                val liveKm = remember(draft.pickup.lat, draft.pickup.lon, loc.id) {
                                    if (loc.id == draft.pickup.id) 0.0
                                    else PeshawarData.roadDistanceKm(
                                        draft.pickup.lat,
                                        draft.pickup.lon,
                                        loc.lat,
                                        loc.lon
                                    )
                                }
                                val isCurrentDropoff = loc.id == draft.dropoff.id
                                SmartPlaceRow(
                                    title = if (strings.isUrdu) loc.nameUr else loc.nameEn,
                                    subtitle = if (strings.isUrdu) loc.landmarkUr else loc.landmarkEn,
                                    distanceText = if (liveKm <= 0.05) {
                                        if (strings.isUrdu) "پک اپ" else "Pickup"
                                    } else {
                                        if (strings.isUrdu) "$liveKm کلومیٹر" else "$liveKm km"
                                    },
                                    useClockIcon = index < 3,
                                    highlighted = isCurrentDropoff,
                                    isDark = isDark,
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSelectSmartPlace(loc)
                                    },
                                    modifier = Modifier.testTag("smart_place_${loc.id}")
                                )
                                if (index < smartPlaces.lastIndex) {
                                    HorizontalDivider(
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
                                        modifier = Modifier.padding(start = 52.dp)
                                    )
                                }
                            }
                        } else {
                            itemsIndexed(
                                items = popularRoutes,
                                key = { _, r -> "smart_city_${r.id}" }
                            ) { index, route ->
                                val isSelected = route.id == draft.cityRoute.id
                                val est = VehicleCategory.CITY_TO_CITY.estimateFare(route.distanceKm)
                                SmartPlaceRow(
                                    title = if (strings.isUrdu) "${route.fromUr} ← ${route.toUr}" else "${route.fromEn} → ${route.toEn}",
                                    subtitle = if (strings.isUrdu) "${route.durationLabelUr} • ${strings.pkrPrefix} $est" else "${route.durationLabelEn} • ${strings.pkrPrefix} $est",
                                    distanceText = if (strings.isUrdu) "${route.distanceKm.toInt()} کلومیٹر" else "${route.distanceKm.toInt()} km",
                                    useClockIcon = index < 2,
                                    highlighted = isSelected,
                                    isDark = isDark,
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSelectSmartCityRoute(route)
                                    },
                                    modifier = Modifier.testTag("smart_city_${route.id}")
                                )
                                if (index < popularRoutes.lastIndex) {
                                    HorizontalDivider(
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
                                        modifier = Modifier.padding(start = 52.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Top-Left Menu / Mode Switcher Modal Sheet (Passenger / Driver / Admin & اردو / English & Theme & Logout)
    if (showModeMenu) {
        val menuContext = LocalContext.current
        ModalBottomSheet(onDismissRequest = { showModeMenu = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SafarLime,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.DirectionsCar,
                                    contentDescription = null,
                                    tint = SafarLimeInk,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Column {
                            Text(
                                text = strings.appName,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = strings.optimizedBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(18.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = SafarEmerald.copy(alpha = 0.12f),
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.clip(CircleShape)) {
                                    Icon(
                                        Icons.Rounded.Person,
                                        contentDescription = if (strings.isUrdu) "پروفائل تصویر" else "Profile photo",
                                        tint = SafarEmerald,
                                        modifier = Modifier.size(30.dp)
                                    )
                                    AsyncImage(
                                        model = userProfile?.photoUrl?.takeIf { it.isNotBlank() },
                                        contentDescription = if (strings.isUrdu) "پروفائل تصویر" else "Profile photo",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    userProfile?.displayName?.ifBlank { "" } ?: "",
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    listOf(userProfile?.phone, userProfile?.email).filterNotNull()
                                        .filter { it.isNotBlank() }.joinToString(" • "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = if (strings.isUrdu) "کل سفر: $totalPassengerRides" else "Total Rides: $totalPassengerRides",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    profileName = userProfile?.displayName.orEmpty()
                                    profilePhone = userProfile?.phone.orEmpty()
                                    showProfileDialog = true
                                }
                            ) {
                                Text(if (strings.isUrdu) "پروفائل" else "Profile")
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    showModeMenu = false
                                    openWhatsAppSupport(menuContext, strings.isUrdu)
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(if (strings.isUrdu) "واٹس ایپ رابطہ" else "Contact on WhatsApp")
                            }
                            OutlinedButton(
                                onClick = {
                                    showModeMenu = false
                                    val emailIntent = Intent(
                                        Intent.ACTION_SENDTO,
                                        Uri.parse("mailto:$DRIVOPK_SUPPORT_EMAIL")
                                    )
                                    if (emailIntent.resolveActivity(menuContext.packageManager) != null) {
                                        menuContext.startActivity(emailIntent)
                                    } else {
                                        android.widget.Toast.makeText(
                                            menuContext,
                                            "No email app is available",
                                            android.widget.Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(if (strings.isUrdu) "ای میل رابطہ" else "Contact via Email")
                            }
                        }
                    }
                }

                Button(
                    onClick = {
                        onRoleSelected(AppRole.DRIVER)
                        showModeMenu = false
                    },
                    modifier = Modifier.fillMaxWidth().testTag("passenger_switch_to_driver"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SafarLime,
                        contentColor = SafarLimeInk
                    )
                ) {
                    Icon(Icons.Rounded.DirectionsCar, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (strings.isUrdu) "ڈرائیور موڈ" else "Driver mode",
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                // Role Switcher
                Text(
                    text = if (strings.isUrdu) "موڈ منتخب کریں" else "Switch Mode",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    buildList {
                        add(Triple(AppRole.PASSENGER, strings.rolePassenger, Icons.Rounded.Person))
                        add(Triple(AppRole.DRIVER, strings.roleDriver, Icons.Rounded.DirectionsCar))
                        if (canAccessAdmin) {
                            add(Triple(AppRole.ADMIN, strings.roleAdmin, Icons.Rounded.AdminPanelSettings))
                        }
                    }.forEach { (role, label, icon) ->
                        val selected = role == currentRole
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) SafarLime else Color.Transparent,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    onRoleSelected(role)
                                    showModeMenu = false
                                }
                                .testTag("role_switch_${role.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = label,
                                    tint = if (selected) SafarLimeInk else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = label,
                                    color = if (selected) SafarLimeInk else MaterialTheme.colorScheme.onSurface,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // Language & Theme Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    OutlinedButton(
                        onClick = { onToggleLanguage() },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Language, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (strings.isUrdu) "English" else "اردو",
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    OutlinedButton(
                        onClick = { onToggleDarkTheme() },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(
                            imageVector = if (darkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (darkTheme) {
                                if (strings.isUrdu) "لائٹ موڈ" else "Light"
                            } else {
                                if (strings.isUrdu) "ڈارک موڈ" else "Dark"
                            },
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                // Support & Legal (WhatsApp Customer Support + Privacy Policy Modal)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            showModeMenu = false
                            openWhatsAppSupport(menuContext, strings.isUrdu)
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("menu_whatsapp_support_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Chat,
                            contentDescription = null,
                            tint = Color(0xFF16A34A),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = if (strings.isUrdu) "واٹس ایپ مدد" else "Support",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.sp
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            showModeMenu = false
                            showPrivacyDialog = true
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("menu_privacy_policy_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PrivacyTip,
                            contentDescription = null,
                            tint = SafarEmerald,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = if (strings.isUrdu) "رازداری پالیسی" else "Privacy",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.sp
                        )
                    }
                }

                // Logout
                OutlinedButton(
                    onClick = {
                        showModeMenu = false
                        onLogout()
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("logout_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = strings.logoutCd,
                        tint = SafarRed,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (strings.isUrdu) "لاگ آؤٹ" else "Sign Out",
                        color = SafarRed,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showProfileDialog) {
        AlertDialog(
            onDismissRequest = {
                if (profileReady && profileName.isNotBlank() && profilePhone.isNotBlank()) {
                    showProfileDialog = false
                }
            },
            title = {
                Text(if (strings.isUrdu) "10 سیکنڈ میں پروفائل مکمل کریں" else "Set up your profile in 10 seconds")
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = profileName,
                        onValueChange = { profileName = it.take(80) },
                        label = { Text(if (strings.isUrdu) "پورا نام" else "Full Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("quick_profile_name")
                    )
                    OutlinedTextField(
                        value = profilePhone,
                        onValueChange = { profilePhone = it.take(24) },
                        label = { Text(strings.phoneLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("quick_profile_phone")
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = profileName.trim().length >= 2 && isValidPkMobilePhone(profilePhone),
                    onClick = {
                        profileSaveRequested = true
                        onUpdateProfile(profileName, profilePhone)
                    }
                ) { Text(if (strings.isUrdu) "محفوظ کریں اور سفر شروع کریں" else "Save & Start Riding") }
            }
        )
    }

    if (showPrivacyDialog) {
        PrivacyPolicyDialog(
            isUrdu = strings.isUrdu,
            onDismiss = { showPrivacyDialog = false }
        )
    }

    // Searchable All KPK Districts & Pakistan Cities Picker Modal
    if (showDistrictPicker) {
        var districtQuery by remember { mutableStateOf("") }
        var provinceFilter by remember { mutableStateOf("ALL") } // "ALL" | "KPK" | "OTHER"
        val filteredHubs = remember(districtQuery, provinceFilter) {
            val byProv = when (provinceFilter) {
                "KPK" -> PakistanData.majorCityHubs.filter { it.province.equals("KPK", ignoreCase = true) }
                "OTHER" -> PakistanData.majorCityHubs.filter { !it.province.equals("KPK", ignoreCase = true) }
                else -> PakistanData.majorCityHubs
            }
            val q = districtQuery.trim().lowercase()
            if (q.isEmpty()) byProv
            else byProv.filter { hub ->
                hub.nameEn.lowercase().contains(q) ||
                    hub.nameUr.contains(q) ||
                    hub.province.lowercase().contains(q) ||
                    hub.landmarks.any { lm ->
                        lm.nameEn.lowercase().contains(q) ||
                            lm.nameUr.contains(q) ||
                            lm.landmarkEn.lowercase().contains(q)
                    }
            }
        }
        ModalBottomSheet(onDismissRequest = { showDistrictPicker = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Text(
                    text = if (strings.isUrdu) "تمام KPK اضلاع، گاؤں اور پاکستان کے شہر" else "All KPK Districts, Villages & Pakistan",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold
                )
                OutlinedTextField(
                    value = districtQuery,
                    onValueChange = { districtQuery = it },
                    placeholder = {
                        Text(
                            text = if (strings.isUrdu) "مثلاً کرم، ہنگو، شالوزان، دوآبہ، دیر، چترال..." else "e.g. Kurram, Hangu, Shalozan, Doaba, Dir, Chitral...",
                            fontSize = 12.sp
                        )
                    },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().testTag("district_picker_search")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        "ALL" to (if (strings.isUrdu) "سب (${PakistanData.majorCityHubs.size})" else "All (${PakistanData.majorCityHubs.size})"),
                        "KPK" to (if (strings.isUrdu) "خیبر پختونخوا" else "All KPK"),
                        "OTHER" to (if (strings.isUrdu) "دیگر صوبے" else "Other Cities")
                    ).forEach { (key, label) ->
                        val active = provinceFilter == key
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (active) (if (isDark) SafarLime else SafarEmerald) else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(50))
                                .clickable { provinceFilter = key }
                        ) {
                            Text(
                                text = label,
                                color = if (active) (if (isDark) SafarLimeInk else Color.White) else MaterialTheme.colorScheme.onSurface,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(320.dp),
                    contentPadding = PaddingValues(vertical = 0.dp, horizontal = 4.dp), // bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    itemsIndexed(filteredHubs, key = { _, h -> "dp_${h.id}" }) { idx, hub ->
                        val selected = draft.activeCity.equals(hub.nameEn, ignoreCase = true)
                        val sampleVillages = if (hub.id == "peshawar") {
                            if (strings.isUrdu) "حیات آباد، صدر، کارخانو، یونیورسٹی روڈ" else "Hayatabad, Saddar, Karkhano, Univ. Road"
                        } else {
                            hub.landmarks.take(3).joinToString(" • ") { if (strings.isUrdu) it.nameUr else it.nameEn }
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) {
                                if (isDark) SafarLime.copy(alpha = 0.14f) else SafarEmerald.copy(alpha = 0.08f)
                            } else Color.Transparent,
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectCity(hub.nameEn)
                                    showDistrictPicker = false
                                }
                                .testTag("district_picker_item_${hub.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(18.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LocationCity,
                                    contentDescription = null,
                                    tint = if (selected) (if (isDark) SafarLime else SafarEmeraldVibrant) else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (strings.isUrdu) "${hub.nameUr} (${hub.nameEn})" else "${hub.nameEn} (${hub.nameUr})",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = sampleVillages,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = hub.province,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (hub.province == "KPK") SafarEmeraldVibrant else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (idx < filteredHubs.lastIndex) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SleekVehicleCard(
    category: VehicleCategory,
    label: String,
    estimatedFare: Int,
    isSelected: Boolean,
    isDark: Boolean,
    isUrdu: Boolean,
    onClick: () -> Unit
) {
    val glideDistance = if (isSelected) 18f else 10f
    val bounceHeight = if (isSelected) 2.5f else 0f
    val glideDuration = if (isSelected) 1100 else 1500
    val vehicleTransition = rememberInfiniteTransition(label = "home_vehicle_glide_${category.id}")
    val vehicleOffsetX by vehicleTransition.animateFloat(
        initialValue = -glideDistance,
        targetValue = glideDistance,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = glideDuration, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "home_vehicle_offset_${category.id}"
    )
    val vehicleOffsetY by vehicleTransition.animateFloat(
        initialValue = 0f,
        targetValue = -bounceHeight,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = glideDuration, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "home_vehicle_bounce_${category.id}"
    )
    val vibrantGreen = if (isDark) SafarLime else Color(0xFF16A34A)
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) vibrantGreen else {
            if (isDark) Color.White.copy(alpha = 0.12f) else Color(0xFFE2E8F0)
        },
        animationSpec = tween(160),
        label = "veh_border"
    )
    val bgColor by animateColorAsState(
        targetValue = if (isSelected) {
            if (isDark) Color(0xFF162C22) else Color(0xFFF0FDF4)
        } else {
            if (isDark) Color(0xFF1A2420) else Color.White
        },
        animationSpec = tween(160),
        label = "veh_bg"
    )
    val cardElevation by animateDpAsState(
        targetValue = if (isSelected) 6.dp else 2.5.dp,
        animationSpec = tween(160),
        label = "veh_elev"
    )

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = bgColor,
        shadowElevation = cardElevation,
        modifier = Modifier
            .width(128.dp)
            .clip(RoundedCornerShape(18.dp))
            .border(
                width = if (isSelected) 2.2.dp else 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(18.dp)
            )
            .clickable(onClick = onClick)
            .testTag("vehicle_${category.id.lowercase()}")
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 7.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Clean white stage so glossy side-profile photos blend seamlessly in Light & Dark modes
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = vehiclePhotoRes(category)),
                        contentDescription = "${category.nameEn} ${stringResource(R.string.cd_vehicle_icon)}",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .width(104.dp)
                            .height(58.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(Color.White)
                            .padding(1.dp)
                            .graphicsLayer {
                                translationX = vehicleOffsetX.dp.toPx()
                                translationY = vehicleOffsetY.dp.toPx()
                            }
                    )
                }

                Text(
                    text = label,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isSelected) {
                        if (isDark) SafarLime.copy(alpha = 0.22f) else Color(0xFFDCFCE7)
                    } else {
                        if (isDark) Color.White.copy(alpha = 0.08f) else Color(0xFFF1F5F9)
                    }
                ) {
                    Text(
                        text = "Rs $estimatedFare",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isSelected) {
                            if (isDark) SafarLime else Color(0xFF15803D)
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
                Text(
                    text = when (category) {
                        VehicleCategory.CITY_TO_CITY -> if (isUrdu) "فی سیٹ • واپسی پر 10٪ رعایت" else "Per seat • 10% off return"
                        else -> if (isUrdu) {
                            "کم از کم Rs ${category.minimumFarePkr()}"
                        } else {
                            "Min Rs ${category.minimumFarePkr()}"
                        }
                    },
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    minLines = 2
                )
            }

            // Sleek corner badges for Ride A/C (blue snowflake A/C tag) and City to city (travel luggage badge)
            when (category) {
                VehicleCategory.AC_RIDE -> {
                    Surface(
                        shape = RoundedCornerShape(bottomStart = 10.dp, topEnd = 16.dp),
                        color = Color(0xFF0284C7),
                        shadowElevation = 2.dp,
                        modifier = Modifier.align(Alignment.TopEnd)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AcUnit,
                                contentDescription = if (isUrdu) "اے سی" else "A/C",
                                tint = Color.White,
                                modifier = Modifier.size(10.dp)
                            )
                            Text(
                                text = "A/C",
                                color = Color.White,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
                VehicleCategory.CITY_TO_CITY -> {
                    Surface(
                        shape = RoundedCornerShape(bottomStart = 10.dp, topEnd = 16.dp),
                        color = SafarEmerald,
                        shadowElevation = 2.dp,
                        modifier = Modifier.align(Alignment.TopEnd)
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Luggage,
                                contentDescription = if (isUrdu) "سامان کے ساتھ سفر" else "Intercity luggage",
                                tint = SafarLime,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }
                else -> Unit
            }
        }
    }
}

@Composable
private fun SmartPlaceRow(
    title: String,
    subtitle: String,
    distanceText: String,
    useClockIcon: Boolean,
    highlighted: Boolean,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (highlighted) {
                    if (isDark) SafarLime.copy(alpha = 0.08f) else SafarEmerald.copy(alpha = 0.06f)
                } else Color.Transparent
            )
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = if (highlighted) {
                if (isDark) SafarLime.copy(alpha = 0.2f) else SafarEmerald.copy(alpha = 0.14f)
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            },
            modifier = Modifier.size(40.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (useClockIcon) Icons.Rounded.Schedule else Icons.Rounded.Place,
                    contentDescription = null,
                    tint = if (highlighted) (if (isDark) SafarLime else SafarEmeraldVibrant) else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = distanceText,
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold,
            color = if (highlighted) (if (isDark) SafarLime else SafarEmeraldVibrant) else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}
