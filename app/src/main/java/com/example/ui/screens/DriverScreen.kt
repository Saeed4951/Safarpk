package com.example.ui.screens
import android.net.Uri
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import java.io.ByteArrayOutputStream
import androidx.compose.foundation.Image
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.animation.core.animateFloat
import androidx.compose.ui.graphics.graphicsLayer
import androidx.activity.compose.BackHandler

import android.Manifest
import com.example.service.DriverLocationService
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Looper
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.db.BidEntity
import com.example.data.db.DriverEntity
import com.example.data.db.RideMessageEntity
import com.example.data.db.RideRequestEntity
import com.example.data.db.WalletTransactionEntity
import com.example.data.firebase.WalletTopUpRequest
import com.example.data.firebase.DriverVerificationDocuments
import com.example.localization.AppStrings
import com.example.model.PeshawarData
import com.example.model.RideStatus
import com.example.model.VehicleCategory
import com.example.ui.components.DriverAvatar
import com.example.ui.components.RatingChip
import com.example.ui.components.RideChatBottomSheet
import com.example.ui.components.VehicleCategoryIconBadge
import com.example.ui.components.VehicleIllustration
import com.example.ui.components.WhatsAppGreen
import com.example.ui.components.openPhoneDialer
import com.example.ui.components.BackgroundAndBubbleCard
import com.example.ui.components.openWhatsAppChat
import com.example.ui.components.shareLiveTripText
import com.example.data.maps.DeviceLocationHelper
import com.example.ui.util.NetworkConnectionState
import com.example.ui.util.RideAlertHelper
import com.example.ui.theme.SafarAmber
import com.example.ui.theme.SafarEmerald
import com.example.ui.theme.SafarEmeraldVibrant
import com.example.ui.theme.SafarLime
import com.example.ui.theme.SafarLimeInk
import com.example.ui.theme.SafarRed
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
@SuppressLint("MissingPermission")
fun DriverScreen(
    strings: AppStrings,
    drivers: List<DriverEntity>,
    activeDriverId: Long,
    openRides: List<RideRequestEntity>,
    allRides: List<RideRequestEntity>,
    allBids: List<BidEntity>,
    allMessages: List<RideMessageEntity>,
    transactions: List<WalletTransactionEntity>,
    topUpRequests: List<WalletTopUpRequest>,
    defaultUserName: String,
    defaultUserPhone: String,
    commissionPercent: Int,
    activeTab: Int, // 0 = Requests, 1 = Wallet
    connectionState: NetworkConnectionState = NetworkConnectionState.ONLINE,
    bgModeEnabled: Boolean = true,
    floatingBubbleEnabled: Boolean = true,
    onToggleBgMode: (Boolean) -> Unit = {},
    onToggleFloatingBubble: (Boolean) -> Unit = {},
    onRetryNetwork: () -> Unit = {},
    onToggleOnline: (DriverEntity, Boolean) -> Unit,
    onAcceptOfferedFare: (RideRequestEntity, DriverEntity) -> Unit,
    onSendCounterOffer: (RideRequestEntity, DriverEntity, Int) -> Unit,
    onAdvanceRide: (Long, RideStatus) -> Unit,
    onCancelRide: (Long, String) -> Unit = { _, _ -> },
    onUpdateDriverLocation: (Long, Double, Double) -> Unit = { _, _, _ -> },
    onRatePassenger: (Long, Int) -> Unit = { _, _ -> },
    onSubmitTopUpRequest: (driverId: Long, amountPkr: Int, method: String, referenceTid: String, proofImageBase64: String?) -> Unit,
    onRegisterDriver: (name: String, phone: String, category: VehicleCategory, model: String, year: Int, plate: String, cnic: String, license: String, licenseExpiryDate: String, dateOfBirth: String, serviceType: String, city: String, documents: DriverVerificationDocuments, onResult: (Boolean) -> Unit) -> Unit,
    onSwitchToPassenger: () -> Unit = {},
    onOpenWallet: () -> Unit = {},
    onLoadDriverPhoto: suspend (Long) -> String? = { null },
    onSendMessage: (Long, DriverEntity, String) -> Unit,
    onShowAlertBanner: (title: String, subtitle: String, kind: String) -> Unit = { _, _, _ -> },
    modifier: Modifier = Modifier
) {
    BackHandler(enabled = true) { }
    val appCtx = androidx.compose.ui.platform.LocalContext.current; val carPrefs = remember { appCtx.getSharedPreferences("safar_driver_car_prefs", android.content.Context.MODE_PRIVATE) }; var showChangeCarDialog by remember { mutableStateOf(false) }; var cityToCityLockedMode by remember { mutableStateOf(false) }; var localCarPhotoOverride by remember { mutableStateOf(carPrefs.getString("car_photo", "") ?: "") }; var localCarModelOverride by remember { mutableStateOf(carPrefs.getString("car_model", "") ?: "") }; var localCarPlateOverride by remember { mutableStateOf(carPrefs.getString("car_plate", "") ?: "") }; var localCarCatOverride by remember { mutableStateOf(carPrefs.getString("car_cat", "") ?: "") }; var localDriverCityOverride by remember { mutableStateOf(carPrefs.getString("car_city", "") ?: "") }

    val context = LocalContext.current

    val activeDriver = drivers.firstOrNull { it.id == activeDriverId } ?: drivers.firstOrNull()
    var registrationSubmitted by remember { mutableStateOf(false) }
    LaunchedEffect(activeDriver?.isOnline, activeDriver?.isBlocked) { if (activeDriver?.isOnline == true && !activeDriver.isBlocked) DriverLocationService.start(context) else DriverLocationService.stop(context) }
    if (registrationSubmitted) {
        Column(
            modifier = modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text("Documents submitted", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.height(8.dp))
            Text(
                "Verification takes up to 12 hours",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(20.dp))
            Text("Turn on notifications", fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = {
                    context.startActivity(
                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                    )
                },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SafarLime, contentColor = SafarLimeInk)
            ) {
                Text("Go to settings", fontWeight = FontWeight.ExtraBold)
            }
        }
        return
    }
    if (activeDriver == null) {
        LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Button(
                    onClick = onSwitchToPassenger,
                    modifier = Modifier.fillMaxWidth().testTag("driver_switch_to_passenger"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SafarLime,
                        contentColor = SafarLimeInk
                    )
                ) {
                    Icon(Icons.Rounded.Person, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (strings.isUrdu) "مسافر موڈ پر جائیں" else "Switch to Passenger Mode", fontWeight = FontWeight.ExtraBold)
                }
            }
            item {
                DriverOnboardingCard(
                    strings = strings,
                    defaultName = defaultUserName,
                    defaultPhone = defaultUserPhone,
                    onSubmit = { name: String, phone: String, category: VehicleCategory, model: String, year: Int, plate: String, cnic: String, license: String, licenseExpiryDate: String, dateOfBirth: String, serviceType: String, city: String, documents: DriverVerificationDocuments, onResult: (Boolean) -> Unit ->
                        onRegisterDriver(name, phone, category, model, year, plate, cnic, license, licenseExpiryDate, dateOfBirth, serviceType, city, documents) { success ->
                            if (success) registrationSubmitted = true
                            onResult(success)
                        }
                    }
                )
            }

        }
        return
    }

    var driverPhoto by remember(activeDriver.id) { mutableStateOf("") }
    LaunchedEffect(activeDriver.id) {
        driverPhoto = onLoadDriverPhoto(activeDriver.id).orEmpty()
    }

    val assignedTrip = allRides.firstOrNull {
        it.acceptedDriverId == activeDriver.id &&
            it.status in setOf(
                RideStatus.ACCEPTED.name,
                RideStatus.ARRIVED.name,
                RideStatus.IN_PROGRESS.name
            )
    }
    var hasLocationPermission by remember {
        mutableStateOf(DeviceLocationHelper.hasLocationPermission(context))
    }
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        hasLocationPermission = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
    }
    val latestLocationCallback by rememberUpdatedState(onUpdateDriverLocation)
    LaunchedEffect(assignedTrip?.id, assignedTrip?.status, hasLocationPermission) {
        if (assignedTrip != null &&
            assignedTrip.status in setOf(
                RideStatus.ACCEPTED.name,
                RideStatus.ARRIVED.name,
                RideStatus.IN_PROGRESS.name
            ) &&
            !hasLocationPermission
        ) {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }
    DisposableEffect(assignedTrip?.id, assignedTrip?.status, hasLocationPermission) {
        val rideId = assignedTrip?.id
        val active = assignedTrip != null && assignedTrip.status in setOf(
            RideStatus.ACCEPTED.name,
            RideStatus.ARRIVED.name,
            RideStatus.IN_PROGRESS.name
        )
        if (rideId == null || !active || !hasLocationPermission) {
            onDispose {}
        } else {
            val locationManager = context.getSystemService(LocationManager::class.java)
            val listener = object : LocationListener {
                override fun onLocationChanged(location: Location) {
                    if (!location.hasAccuracy() || location.accuracy <= 100f) {
                        latestLocationCallback(rideId, location.latitude, location.longitude)
                    }
                }
            }
            val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
                .filter(locationManager::isProviderEnabled)
            providers.forEach { provider ->
                locationManager.requestLocationUpdates(
                    provider,
                    5_000L,
                    10f,
                    listener,
                    Looper.getMainLooper()
                )
            }
            onDispose { locationManager.removeUpdates(listener) }
        }
    }

    var counterRide by remember { mutableStateOf<RideRequestEntity?>(null) }
    var selectedRequestRide by remember { mutableStateOf<RideRequestEntity?>(null) }
    var counterAmount by remember { mutableIntStateOf(0) }
    var showTopUpSheet by remember { mutableStateOf(false) }
    var showDriverMenu by remember { mutableStateOf(false) }
    var showNewRequests by remember { mutableStateOf(true) }
    var enabledTariffIds by remember {
        mutableStateOf(VehicleCategory.primaryCategories.map { it.id }.toSet())
    }
    var chatRide by remember { mutableStateOf<RideRequestEntity?>(null) }
    var requestFilter by remember { mutableStateOf("ALL") } // "ALL", "MY_VEHICLE", "INTERCITY"
    var dismissedRatingRideIds by remember { mutableStateOf(setOf<Long>()) }

    val hasAnyFreeTrial = com.example.model.DriverCommissionRules.hasAnyFreeTrial(
        activeDriver.freeIntracityLeft,
        activeDriver.freeCityToCityLeft
    )
    val isLowWallet = activeDriver.walletBalancePkr < PeshawarData.MIN_DRIVER_WALLET_PKR && !hasAnyFreeTrial
    val canReceiveRides = activeDriver.isApproved && !activeDriver.isBlocked && !isLowWallet

    // Sound + top banner + system alert when a NEW matching OPEN ride arrives in driver's city (or intercity)
    val seenRideIds = remember(activeDriver.id) { mutableSetOf<Long>() }
    var initializedRideSnapshot by remember(activeDriver.id) { mutableStateOf(false) }
    val matchingOpenRideIds = remember(openRides, cityToCityLockedMode, (localCarCatOverride.ifBlank { activeDriver.vehicleCategory }), (localDriverCityOverride.ifBlank { activeDriver.city })) {
        val driverCat = VehicleCategory.fromId((localCarCatOverride.ifBlank { activeDriver.vehicleCategory }))
        openRides.filter {
            driverCat.matchesCategoryId(it.vehicleCategory) &&
                (if (cityToCityLockedMode) it.isCityToCity else !it.isCityToCity) && com.example.model.PakistanData.matchesDriverCity(it.isCityToCity, it.city, (localDriverCityOverride.ifBlank { activeDriver.city }))
        }.map { it.id }
    }
    LaunchedEffect(matchingOpenRideIds, canReceiveRides, activeDriver.isOnline) {
        if (!initializedRideSnapshot) {
            seenRideIds.addAll(matchingOpenRideIds)
            initializedRideSnapshot = true
            return@LaunchedEffect
        }
        val brandNew = matchingOpenRideIds.filter { it !in seenRideIds }
        if (brandNew.isNotEmpty()) {
            seenRideIds.addAll(brandNew)
            if (activeDriver.isOnline && canReceiveRides) {
                val latestRide = openRides.firstOrNull { it.id == brandNew.last() }
                if (latestRide != null && latestRide.createdAt >= System.currentTimeMillis() - 120_000L) {
                    RideAlertHelper.playNewRideAlert(context)
                    val title = if (strings.isUrdu) "نئی رائیڈ درخواست! (${latestRide.city})" else "New Ride Request! (${latestRide.city})"
                    val body = if (strings.isUrdu) {
                        "${latestRide.pickupAreaUr} ← ${latestRide.dropoffAreaUr} • Rs ${latestRide.offeredFarePkr}"
                    } else {
                        "${latestRide.pickupArea} → ${latestRide.dropoffArea} • Rs ${latestRide.offeredFarePkr}"
                    }
                    RideAlertHelper.showRideRequestNotification(context, title, body, latestRide.id)
                    onShowAlertBanner(title, body, "RIDE")
                }
            }
        }
    }

    val myTransactions = remember(transactions, activeDriver.id) {
        transactions.filter { it.driverId == activeDriver.id }
    }
    val myTopUps = remember(topUpRequests, activeDriver.id) {
        topUpRequests.filter { it.driverNumericId == activeDriver.id }
    }
    val completedDriverRides = remember(allRides, activeDriver.id) {
        allRides.filter {
            it.acceptedDriverId == activeDriver.id && it.status == RideStatus.COMPLETED.name
        }
    }
    val todayStart = remember {
        java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.HOUR_OF_DAY, 0)
            set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
    fun netIncome(rides: List<RideRequestEntity>) = rides.sumOf {
        ((it.acceptedFarePkr ?: it.offeredFarePkr) - it.commissionPkr).coerceAtLeast(0)
    }

    if (activeTab == 1) {
        DriverWalletTab(
            strings = strings,
            driver = activeDriver,
            commissionPercent = commissionPercent,
            transactions = myTransactions,
            topUpRequests = myTopUps,
            onOpenTopUp = { showTopUpSheet = true },
            modifier = modifier
        )
    } else {
        val displayedOpenRides = remember(openRides, requestFilter, enabledTariffIds, (localCarCatOverride.ifBlank { activeDriver.vehicleCategory }), (localDriverCityOverride.ifBlank { activeDriver.city })) {
            val cityScoped = openRides.filter {
                com.example.model.PakistanData.matchesDriverCity(it.isCityToCity, it.city, (localDriverCityOverride.ifBlank { activeDriver.city }))
            }
            val tariffScoped = cityScoped.filter {
                VehicleCategory.fromId(it.vehicleCategory).canonicalPrimary().id in enabledTariffIds
            }
            val localRides = tariffScoped.filter { if (cityToCityLockedMode) it.isCityToCity else !it.isCityToCity }
            when (requestFilter) {
                "MY_VEHICLE" -> {
                    val driverCat = VehicleCategory.fromId((localCarCatOverride.ifBlank { activeDriver.vehicleCategory }))
                    localRides.filter { driverCat.matchesCategoryId(it.vehicleCategory) }
                }
                "INTERCITY" -> tariffScoped.filter { it.isCityToCity }
                else -> localRides
            }
        }

        LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (connectionState != NetworkConnectionState.ONLINE) {
                        Text(
                            text = if (connectionState == NetworkConnectionState.RECONNECTED) "Online" else "Reconnecting...",
                            color = if (connectionState == NetworkConnectionState.RECONNECTED) SafarEmeraldVibrant else SafarRed,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f).testTag("driver_connection_status")
                        )
                    } else {
                        Spacer(Modifier.weight(1f))
                    }
                    IconButton(
                        onClick = { showDriverMenu = true },
                        modifier = Modifier.testTag("driver_menu_button")
                    ) {
                        Icon(Icons.Rounded.Menu, contentDescription = if (strings.isUrdu) "مینو" else "Menu")
                    }
                    OutlinedButton(
                        onClick = onSwitchToPassenger,
                        modifier = Modifier.testTag("driver_switch_to_passenger"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.Person, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (strings.isUrdu) "مسافر موڈ" else "Switch to Passenger Mode", fontWeight = FontWeight.Bold)
                    }
                }
            }
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = SafarEmerald,
                    shadowElevation = 3.dp,
                    modifier = Modifier.fillMaxWidth().testTag("driver_wallet_summary")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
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
                                Icon(
                                    Icons.Rounded.AccountBalanceWallet,
                                    contentDescription = null,
                                    tint = SafarLime
                                )
                                Text(
                                    text = if (strings.isUrdu) "ڈرائیور والیٹ (PKR)" else "Driver Wallet (PKR)",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = "${strings.pkrPrefix} ${activeDriver.walletBalancePkr}",
                                color = SafarLime,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Text(
                            text = if (hasAnyFreeTrial) {
                                if (strings.isUrdu) "مفت ٹرائل پر کمیشن صفر ہے" else "Free-trial trips have 0% commission"
                            } else {
                                if (strings.isUrdu) "$commissionPercent% پلیٹ فارم کمیشن" else "$commissionPercent% platform commission"
                            },
                            color = Color.White.copy(alpha = 0.88f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (strings.isUrdu) {
                                "ٹرائل کے بعد نئی رائیڈز کے لیے کم از کم Rs ${PeshawarData.MIN_DRIVER_WALLET_PKR} درکار ہیں"
                            } else {
                                "Minimum ${strings.pkrPrefix} ${PeshawarData.MIN_DRIVER_WALLET_PKR} required for new rides after trial"
                            },
                            color = Color.White.copy(alpha = 0.75f),
                            fontSize = 11.sp
                        )
                        if (isLowWallet) {
                            Button(
                                onClick = { showTopUpSheet = true },
                                modifier = Modifier.fillMaxWidth().height(44.dp).testTag("driver_wallet_summary_topup"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SafarLime,
                                    contentColor = SafarLimeInk
                                )
                            ) {
                                Text(strings.topUpWallet, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }
            }

            item {
                val todayCompletedRides = completedDriverRides.count { it.createdAt >= todayStart }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        (if (strings.isUrdu) "آج کی آمدنی" else "Today's Income") to
                            "${strings.pkrPrefix} ${netIncome(completedDriverRides.filter { it.createdAt >= todayStart })}",
                        (if (strings.isUrdu) "مکمل سفر" else "Completed rides") to "$todayCompletedRides",
                        (if (strings.isUrdu) "کل آمدنی" else "Total Income") to
                            "${strings.pkrPrefix} ${netIncome(completedDriverRides)}"
                    ).forEach { (label, value) ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            shadowElevation = 1.dp,
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    value,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.sp,
                                    color = SafarEmeraldVibrant
                                )
                                Text(
                                    label,
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Online / Offline Status Hero Card
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = if (activeDriver.isOnline && !activeDriver.isBlocked) SafarEmerald else MaterialTheme.colorScheme.surface,
                    shadowElevation = 3.dp
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            DriverAvatar(
                                avatarKey = activeDriver.avatarKey,
                                size = 54.dp,
                                borderColor = if (activeDriver.isOnline) SafarLime else MaterialTheme.colorScheme.outline,
                                photoBase64 = driverPhoto
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = activeDriver.name,
                                    color = if (activeDriver.isOnline && !activeDriver.isBlocked) Color.White else MaterialTheme.colorScheme.onSurface,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "${(localCarModelOverride.ifBlank { activeDriver.vehicleModel })}",
                                    color = if (activeDriver.isOnline && !activeDriver.isBlocked) Color.White.copy(alpha = 0.90f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (defaultUserPhone.isNotBlank()) {
                                    Text(
                                        text = defaultUserPhone,
                                        color = if (activeDriver.isOnline && !activeDriver.isBlocked) Color.White.copy(alpha = 0.82f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 11.sp
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    RatingChip(rating = activeDriver.rating)
                                    Text(
                                        text = "${strings.pkrPrefix} ${activeDriver.walletBalancePkr}",
                                        color = if (activeDriver.isOnline && !activeDriver.isBlocked) SafarLime else SafarEmerald,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Switch(
                                    checked = activeDriver.isOnline && !activeDriver.isBlocked && activeDriver.isApproved,
                                    onCheckedChange = { onToggleOnline(activeDriver, it) },
                                    modifier = Modifier.testTag("driver_online_switch"),
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = SafarLimeInk,
                                        checkedTrackColor = SafarLime
                                    )
                                )
                                Text(
                                    text = if (activeDriver.isOnline && !activeDriver.isBlocked) strings.driverOnline else strings.driverOffline,
                                    color = if (activeDriver.isOnline && !activeDriver.isBlocked) SafarLime else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (activeDriver.isOnline && !activeDriver.isBlocked) Color.White.copy(alpha = 0.14f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                run { val b64 = (localCarPhotoOverride.ifBlank { activeDriver.carPhotoBase64 }).substringAfter(","); val bmp = remember(b64) { try { if (b64.isNotBlank()) Base64.decode(b64, Base64.DEFAULT).let { BitmapFactory.decodeByteArray(it, 0, it.size, BitmapFactory.Options().apply { inSampleSize = 4 }) } else null } catch (_: Exception) { null } }; if (bmp != null) { Image(bitmap = bmp.asImageBitmap(), contentDescription = "Car Photo", contentScale = ContentScale.Crop, modifier = Modifier.width(104.dp).height(62.dp).clip(RoundedCornerShape(10.dp))) } else { VehicleIllustration(category = VehicleCategory.fromId((localCarCatOverride.ifBlank { activeDriver.vehicleCategory })), width = 104.dp, height = 62.dp, cornerRadius = 10.dp) } }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = (localCarModelOverride.ifBlank { activeDriver.vehicleModel }),
                                        color = if (activeDriver.isOnline && !activeDriver.isBlocked) Color.White else MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 13.sp
                                    )
                                    Spacer(Modifier.height(3.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Surface(shape = RoundedCornerShape(6.dp), color = SafarLime) {
                                            Text(
                                                text = (Regex("\\((19|20)\\d{2}\\)").find((localCarModelOverride.ifBlank { activeDriver.vehicleModel }))?.groupValues?.get(0)?.trim('(', ')') ?: activeDriver.vehicleYear.toString()),
                                                color = SafarLimeInk,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                        Text(
                                            text = (localCarPlateOverride.ifBlank { activeDriver.vehiclePlate }),
                                            color = if (activeDriver.isOnline && !activeDriver.isBlocked) Color.White.copy(alpha = 0.9f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        // Motivating Free Launch Trial Counter Banner
                        Surface(onClick = { showChangeCarDialog = true }, shape = RoundedCornerShape(14.dp), color = Color(0xFF0D47A1), shadowElevation = 4.dp, modifier = Modifier.fillMaxWidth()) {
    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(Icons.Rounded.Star, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
            Column {
                Text("Change Car / Photo & City", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                Text("گاڑی، تصویر اور شہر تبدیل کریں", color = Color(0xFFBBDEFB), fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }
        Icon(Icons.Rounded.Star, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
    }
}
if (showChangeCarDialog) {
    var editCity by remember { mutableStateOf(localDriverCityOverride.ifBlank { activeDriver.city }) }
    var editCat by remember { mutableStateOf(localCarCatOverride.ifBlank { activeDriver.vehicleCategory }) }
    var editModel by remember { mutableStateOf(localCarModelOverride.ifBlank { activeDriver.vehicleModel }) }
    var editYear by remember { mutableStateOf("") }
    var editPlate by remember { mutableStateOf(localCarPlateOverride.ifBlank { activeDriver.vehiclePlate }) }
    var editPhoto by remember { mutableStateOf(localCarPhotoOverride.ifBlank { activeDriver.carPhotoBase64 }) }
    val pickCarImg = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            try {
                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                if (bytes != null) {
                    val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = 4 })
                    if (bmp != null) {
                        val out = ByteArrayOutputStream()
                        bmp.compress(android.graphics.Bitmap.CompressFormat.JPEG, 70, out)
                        editPhoto = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
                    }
                }
            } catch (_: Exception) {}
        }
    }
    AlertDialog(
        onDismissRequest = { showChangeCarDialog = false },
        title = { Text("Change Car • گاڑی تبدیل کریں", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Profile, rating & wallet stay 100% safe", fontSize = 11.sp, color = Color(0xFF2E7D32), fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    VehicleCategory.primaryCategories.forEach { vehicleCategory ->
                        FilterChip(
                            selected = editCat == vehicleCategory.id,
                            onClick = { editCat = vehicleCategory.id },
                            label = { Text(vehicleCategory.nameEn, fontSize = 10.sp) }
                        )
                    }
                }
                OutlinedTextField(value = editCity, onValueChange = { editCity = it }, label = { Text("City • شہر") }, singleLine = true)
                OutlinedTextField(value = editModel, onValueChange = { editModel = it }, label = { Text("Car Model") }, singleLine = true)
                OutlinedTextField(value = editYear, onValueChange = { editYear = it.filter { c -> c.isDigit() }.take(4) }, label = { Text("Model Year") }, singleLine = true)
                OutlinedTextField(value = editPlate, onValueChange = { editPlate = it.uppercase() }, label = { Text("Plate Number") }, singleLine = true)
                Button(onClick = { pickCarImg.launch("image/*") }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (editPhoto.isNotBlank()) "Original Car Photo Selected ✅" else "Upload Original Car Photo 📷")
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val finalModel = if (editYear.isNotBlank()) "${editModel.substringBefore(" (").trim()} (${editYear.trim()})" else editModel.trim()
                val ed = carPrefs.edit()
                if (editCity.isNotBlank()) { localDriverCityOverride = editCity.trim(); ed.putString("car_city", localDriverCityOverride) }
                localCarCatOverride = editCat; ed.putString("car_cat", editCat)
                if (finalModel.isNotBlank()) { localCarModelOverride = finalModel; ed.putString("car_model", finalModel) }
                if (editPlate.isNotBlank()) { localCarPlateOverride = editPlate.trim(); ed.putString("car_plate", localCarPlateOverride) }
                if (editPhoto.isNotBlank()) { localCarPhotoOverride = editPhoto; ed.putString("car_photo", editPhoto) }
                ed.apply()
                showChangeCarDialog = false
            }) { Text("Save • محفوظ کریں") }
        },
        dismissButton = { TextButton(onClick = { showChangeCarDialog = false }) { Text("Cancel") } }
    )
}
Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
    Button(onClick = { cityToCityLockedMode = false }, colors = ButtonDefaults.buttonColors(containerColor = if (!cityToCityLockedMode) Color(0xFF1B5E20) else Color(0xFFE0E0E0), contentColor = if (!cityToCityLockedMode) Color.White else Color.Black), shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Local Orders", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
            Text("مقامی آرڈرز", fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }
    }
    Button(onClick = { cityToCityLockedMode = true }, colors = ButtonDefaults.buttonColors(containerColor = if (cityToCityLockedMode) Color(0xFF0D47A1) else Color(0xFFE0E0E0), contentColor = if (cityToCityLockedMode) Color.White else Color.Black), shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("City to City Orders", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
            Text("شہر سے شہر آرڈرز", fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }
    }
}
Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (hasAnyFreeTrial) SafarLime.copy(alpha = 0.22f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    1.dp,
                                    if (hasAnyFreeTrial) SafarLime else MaterialTheme.colorScheme.outlineVariant,
                                    RoundedCornerShape(14.dp)
                                )
                                .testTag("driver_free_trial_banner")
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = if (hasAnyFreeTrial) {
                                        if (strings.isUrdu) {
                                            "مفت ٹرائل باقی: ${activeDriver.freeIntracityLeft} اندرون شہر | ${activeDriver.freeCityToCityLeft} شہر سے شہر"
                                        } else {
                                            "Free Trial Remaining: ${activeDriver.freeIntracityLeft} Inside-City | ${activeDriver.freeCityToCityLeft} City-to-City"
                                        }
                                    } else {
                                        if (strings.isUrdu) {
                                            "کمیشن ریٹس: ${PeshawarData.INTRACITY_COMMISSION_PERCENT}% اندرون شہر | ${PeshawarData.CITY_TO_CITY_COMMISSION_PERCENT}% شہر سے شہر"
                                        } else {
                                            "Standard Rates: ${PeshawarData.INTRACITY_COMMISSION_PERCENT}% Inside-City | ${PeshawarData.CITY_TO_CITY_COMMISSION_PERCENT}% City-to-City"
                                        }
                                    },
                                    color = if (activeDriver.isOnline && !activeDriver.isBlocked) {
                                        if (hasAnyFreeTrial) SafarLime else Color.White
                                    } else {
                                        if (hasAnyFreeTrial) SafarEmerald else MaterialTheme.colorScheme.onSurface
                                    },
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = if (hasAnyFreeTrial) {
                                        if (strings.isUrdu) {
                                            "ٹرائل کے دوران 0% کمیشن • بعد میں $commissionPercent% پلیٹ فارم کمیشن"
                                        } else {
                                            "0% commission during trial (even at Rs 0 wallet) • Then $commissionPercent% platform commission"
                                        }
                                    } else {
                                        if (strings.isUrdu) {
                                            "مفت ٹرائل مکمل • نئی رائیڈز کے لیے کم از کم Rs ${PeshawarData.MIN_DRIVER_WALLET_PKR} بیلنس ضروری ہے"
                                        } else {
                                            "Trial complete • Keep Rs ${PeshawarData.MIN_DRIVER_WALLET_PKR}+ wallet balance for new rides"
                                        }
                                    },
                                    color = if (activeDriver.isOnline && !activeDriver.isBlocked) {
                                        Color.White.copy(alpha = 0.85f)
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        if (activeDriver.isBlocked) {
                            Spacer(Modifier.height(10.dp))
                            AlertBanner(
                                text = strings.driverBlockedAlert,
                                icon = Icons.Rounded.Block,
                                containerColor = SafarRed.copy(alpha = 0.14f),
                                contentColor = SafarRed
                            )
                        } else if (!activeDriver.isApproved) {
                            Spacer(Modifier.height(10.dp))
                            val pulseTrans = androidx.compose.animation.core.rememberInfiniteTransition(label = "pendingPulse"); val pulseScale by pulseTrans.animateFloat(initialValue = 0.97f, targetValue = 1.03f, animationSpec = androidx.compose.animation.core.infiniteRepeatable(animation = androidx.compose.animation.core.tween(650), repeatMode = androidx.compose.animation.core.RepeatMode.Reverse), label = "scale"); Surface(modifier = Modifier.fillMaxWidth().graphicsLayer(scaleX = pulseScale, scaleY = pulseScale), shape = RoundedCornerShape(14.dp), color = Color(0xFFD84315), shadowElevation = 6.dp) { Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) { Icon(Icons.Rounded.Warning, contentDescription = null, tint = Color.White, modifier = Modifier.size(30.dp)); Column(modifier = Modifier.weight(1f)) { Text("Pending Admin Approval", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp); Text("ایڈمن کی منظوری کا انتظار ہے", color = Color(0xFFFFF3E0), fontWeight = FontWeight.Bold, fontSize = 15.sp) } } }
                        } else if (isLowWallet) {
                            Spacer(Modifier.height(10.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                AlertBanner(
                                    text = if (strings.isUrdu) {
                                        "مفت ٹرائل ختم اور والیٹ بیلنس Rs ${PeshawarData.MIN_DRIVER_WALLET_PKR} سے کم ہے! ٹاپ اپ کروائیں۔"
                                    } else {
                                        "Free trial used & wallet below Rs ${PeshawarData.MIN_DRIVER_WALLET_PKR} — top up to keep receiving rides."
                                    },
                                    icon = Icons.Rounded.AccountBalanceWallet,
                                    containerColor = SafarRed.copy(alpha = 0.14f),
                                    contentColor = SafarRed
                                )
                                Button(
                                    onClick = { showTopUpSheet = true },
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("low_wallet_topup_btn"),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = SafarLime, contentColor = SafarLimeInk)
                                ) {
                                    Text(
                                        text = if (strings.isUrdu) "EasyPaisa / JazzCash ٹاپ اپ کریں" else "Top Up Now (EasyPaisa / JazzCash)",
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Currently Assigned Trip Card
            if (assignedTrip != null) {
                item {
                    val chatCount = allMessages.count { it.rideId == assignedTrip.id }
                    AssignedTripCard(
                        ride = assignedTrip,
                        driver = activeDriver,
                        messageCount = chatCount,
                        strings = strings,
                        commissionPercent = commissionPercent,
                        onOpenChat = { chatRide = assignedTrip },
                        onAdvance = { status -> onAdvanceRide(assignedTrip.id, status) },
                        onCancelRide = onCancelRide
                    )
                }
            }

            // Background Mode, Auto-Reconnect & Floating Screen Icon Card
            item {
                BackgroundAndBubbleCard(
                    strings = strings,
                    connectionState = connectionState,
                    bgEnabled = bgModeEnabled,
                    bubbleEnabled = floatingBubbleEnabled,
                    onToggleBg = onToggleBgMode,
                    onToggleBubble = onToggleFloatingBubble,
                    onRetryNetwork = onRetryNetwork
                )
            }

            // Live Incoming Ride Requests Header + Filter Chips
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { showNewRequests = !showNewRequests }
                                .testTag("show_new_requests_pill"),
                            shape = RoundedCornerShape(50),
                            color = SafarLime.copy(alpha = 0.28f)
                        ) {
                            Text(
                                text = "${if (strings.isUrdu) "نئی درخواستیں دکھائیں" else "Show new requests"} · ${displayedOpenRides.size}",
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = SafarLimeInk
                            )
                        }
                        Surface(shape = RoundedCornerShape(50), color = SafarLime.copy(alpha = 0.35f)) {
                            Text(
                                text = if (hasAnyFreeTrial) {
                                    if (strings.isUrdu) "مفت ٹرائل: 0%" else "Trial: 0% Comm."
                                } else {
                                    if (strings.isUrdu) "$commissionPercent% کمیشن" else "$commissionPercent% commission"
                                },
                                color = SafarLimeInk,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    if (showNewRequests) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                "ALL" to strings.filterAll,
                                "MY_VEHICLE" to strings.filterMyVehicle,
                                "INTERCITY" to strings.filterCityToCity
                            ).forEach { (key, label) ->
                                val selected = requestFilter == key
                                FilterChip(
                                    selected = selected,
                                    onClick = { requestFilter = key },
                                    label = { Text(label, fontWeight = FontWeight.Bold, fontSize = 12.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = SafarEmerald,
                                        selectedLabelColor = SafarLime
                                    ),
                                    modifier = Modifier.testTag("driver_filter_${key.lowercase()}")
                                )
                            }
                        }
                        Text("Tariffs", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            VehicleCategory.primaryCategories.forEach { category ->
                                FilterChip(
                                    selected = category.id in enabledTariffIds,
                                    onClick = {
                                        enabledTariffIds = if (category.id in enabledTariffIds) {
                                            enabledTariffIds - category.id
                                        } else {
                                            enabledTariffIds + category.id
                                        }
                                    },
                                    leadingIcon = {
                                        VehicleCategoryIconBadge(
                                            category = category,
                                            size = 20.dp,
                                            containerColor = MaterialTheme.colorScheme.surface,
                                            tint = SafarEmerald
                                        )
                                    },
                                    label = {
                                        Text(
                                            "${category.nameEn} · Rs ${category.minimumFarePkr()}",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    },
                                    modifier = Modifier.testTag("driver_tariff_${category.id.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }

            if (showNewRequests && displayedOpenRides.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(strings.noIncomingRequests, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(2.dp))
                            Text(
                                strings.noIncomingTip,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else if (showNewRequests) {
                items(displayedOpenRides, key = { it.id }) { ride ->
                    val existingBid = allBids.firstOrNull { it.rideId == ride.id && it.driverId == activeDriver.id }
                    IncomingRideRequestCard(
                        ride = ride,
                        driver = activeDriver,
                        commissionPercent = commissionPercent,
                        existingBid = existingBid,
                        strings = strings,
                        onAcceptDirect = { onAcceptOfferedFare(ride, activeDriver) },
                        onOpenDetails = { selectedRequestRide = ride },
                        onOpenCounter = {
                            counterRide = ride
                            counterAmount = ride.offeredFarePkr + (if (ride.isCityToCity) 200 else 30)
                        }
                    )
                }
            }
        }
    }

    // Counter-Offer Bottom Sheet
    if (counterRide != null) {
        val ride = counterRide!!
        val step = if (ride.isCityToCity) 100 else 20
        ModalBottomSheet(onDismissRequest = { counterRide = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = strings.counterOfferBtn,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = if (strings.isUrdu) "${ride.pickupAreaUr} ← ${ride.dropoffAreaUr}"
                    else "${ride.pickupArea} → ${ride.dropoffArea}",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable { counterAmount = (counterAmount - step).coerceAtLeast(50) },
                        color = MaterialTheme.colorScheme.surface,
                        shape = CircleShape
                    ) {
                        Box(Modifier.padding(10.dp)) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Decrease")
                        }
                    }
                    Text(
                        text = "${strings.pkrPrefix} $counterAmount",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable { counterAmount += step },
                        color = MaterialTheme.colorScheme.surface,
                        shape = CircleShape
                    ) {
                        Box(Modifier.padding(10.dp)) {
                            Icon(Icons.Rounded.Add, contentDescription = "Increase")
                        }
                    }
                }

                // Quick bump chips
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(step, step * 2, step * 3).forEach { bump ->
                        OutlinedButton(
                            onClick = { counterAmount = ride.offeredFarePkr + bump },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("+$bump")
                        }
                    }
                }

                Button(
                    onClick = {
                        onSendCounterOffer(ride, activeDriver, counterAmount)
                        counterRide = null
                    },
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("submit_counter_offer"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SafarLime, contentColor = SafarLimeInk)
                ) {
                    Text(
                        text = "${strings.sendBidBtn} • ${strings.pkrPrefix} $counterAmount",
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }

    if (selectedRequestRide != null) {
        val ride = selectedRequestRide!!
        val selectedRideCanAccept =
            activeDriver.isApproved &&
                !activeDriver.isBlocked &&
                VehicleCategory.fromId(ride.vehicleCategory).matchesCategoryId(activeDriver.vehicleCategory) &&
                com.example.model.DriverCommissionRules.canAcceptRide(
                    isCityToCity = ride.isCityToCity,
                    walletBalancePkr = activeDriver.walletBalancePkr,
                    freeIntracityLeft = activeDriver.freeIntracityLeft,
                    freeCityToCityLeft = activeDriver.freeCityToCityLeft
                )
        ModalBottomSheet(onDismissRequest = { selectedRequestRide = null }) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (strings.isUrdu) "نئی رائیڈ درخواست" else "Ride request",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = if (strings.isUrdu) "${ride.pickupAreaUr} ← ${ride.dropoffAreaUr}" else "${ride.pickupArea} → ${ride.dropoffArea}",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${strings.pkrPrefix} ${ride.offeredFarePkr}",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold
                )
                Button(
                    onClick = {
                        selectedRequestRide = null
                        onAcceptOfferedFare(ride, activeDriver)
                    },
                    enabled = selectedRideCanAccept,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = SafarLime, contentColor = SafarLimeInk)
                ) {
                    Text(
                        if (strings.isUrdu) "Rs ${ride.offeredFarePkr} میں قبول کریں"
                        else "Accept for PKR ${ride.offeredFarePkr}",
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                OutlinedButton(
                    onClick = {
                        counterRide = ride
                        counterAmount = ride.offeredFarePkr + if (ride.isCityToCity) 200 else 30
                        selectedRequestRide = null
                    },
                    enabled = selectedRideCanAccept,
                    modifier = Modifier.fillMaxWidth()
                ) { Text(if (strings.isUrdu) "اپنا کرایہ پیش کریں" else "Offer your fare") }
                OutlinedButton(
                    onClick = { selectedRequestRide = null },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(if (strings.isUrdu) "بند کریں" else "Close") }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showDriverMenu) {
        ModalBottomSheet(onDismissRequest = { showDriverMenu = false }) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(if (strings.isUrdu) "ڈرائیور مینو" else "Driver menu", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                OutlinedButton(
                    onClick = {
                        showDriverMenu = false
                        onOpenWallet()
                    },
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (strings.isUrdu) "والیٹ" else "Wallet", fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = {
                        showDriverMenu = false
                        onSwitchToPassenger()
                    },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SafarLime, contentColor = SafarLimeInk)
                ) {
                    Icon(Icons.Rounded.Person, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (strings.isUrdu) "مسافر موڈ" else "Passenger mode", fontWeight = FontWeight.ExtraBold)
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    // Wallet Top-Up Request Bottom Sheet (EasyPaisa / JazzCash + TID + Screenshot Proof -> Admin Approval)
    if (showTopUpSheet) {
        TopUpRequestBottomSheet(
            strings = strings,
            onSubmit = { amount: Int, method: String, tid: String, proofBase64: String? ->
                onSubmitTopUpRequest(activeDriver.id, amount, method, tid, proofBase64)
            },
            onDismiss = { showTopUpSheet = false }
        )
    }

    // Live Driver <-> Passenger Chat Bottom Sheet
    if (chatRide != null) {
        val target = chatRide!!
        val rideMessages = remember(allMessages, target.id) {
            allMessages.filter { it.rideId == target.id }
        }
        RideChatBottomSheet(
            strings = strings,
            currentRole = "DRIVER",
            peerName = target.passengerName,
            messages = rideMessages,
            onSend = { text -> onSendMessage(target.id, activeDriver, text) },
            onDismiss = { chatRide = null },
            phoneNumber = target.passengerPhone,
            onCall = { openPhoneDialer(context, target.passengerPhone) }
        )
    }

    // Automatic Post-Ride 5-Star Rating Popup for Driver -> Passenger
    val rideToRate = remember(allRides, activeDriver.id, dismissedRatingRideIds) {
        allRides.firstOrNull {
            it.acceptedDriverId == activeDriver.id &&
                it.status == RideStatus.COMPLETED.name &&
                it.driverRating == 0 &&
                it.id !in dismissedRatingRideIds
        }
    }
    if (rideToRate != null) {
        var selectedStars by remember(rideToRate.id) { mutableIntStateOf(5) }
        AlertDialog(
            onDismissRequest = { dismissedRatingRideIds = dismissedRatingRideIds + rideToRate.id },
            title = {
                Text(
                    text = if (strings.isUrdu) "مسافر کو ریٹنگ دیں" else "Rate Your Passenger",
                    fontWeight = FontWeight.ExtraBold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (strings.isUrdu) {
                            "${rideToRate.passengerName} کے ساتھ سفر مکمل ہو گیا۔ برائے مہربانی ستارے منتخب کریں:"
                        } else {
                            "Trip with ${rideToRate.passengerName} is complete. How was your passenger?"
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        (1..5).forEach { star ->
                            IconButton(
                                onClick = { selectedStars = star },
                                modifier = Modifier.testTag("driver_rate_star_$star")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = "$star stars",
                                    tint = if (star <= selectedStars) SafarAmber else MaterialTheme.colorScheme.outlineVariant,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = if (strings.isUrdu) "$selectedStars / 5 ستارے" else "$selectedStars / 5 stars",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = SafarEmeraldVibrant,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRatePassenger(rideToRate.id, selectedStars)
                        dismissedRatingRideIds = dismissedRatingRideIds + rideToRate.id
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SafarLime, contentColor = SafarLimeInk),
                    modifier = Modifier.testTag("driver_submit_rating_button")
                ) {
                    Text(
                        text = if (strings.isUrdu) "ریٹنگ بھیجیں" else "Submit Rating",
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { dismissedRatingRideIds = dismissedRatingRideIds + rideToRate.id },
                    modifier = Modifier.testTag("driver_skip_rating_button")
                ) {
                    Text(text = if (strings.isUrdu) "بعد میں" else "Later")
                }
            }
        )
    }
}

@Composable
private fun AlertBanner(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    containerColor: Color,
    contentColor: Color
) {
    Surface(shape = RoundedCornerShape(12.dp), color = containerColor) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(18.dp))
            Text(text, color = contentColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AssignedTripCard(
    ride: RideRequestEntity,
    driver: DriverEntity,
    messageCount: Int,
    strings: AppStrings,
    commissionPercent: Int,
    onOpenChat: () -> Unit,
    onAdvance: (RideStatus) -> Unit,
    onCancelRide: (Long, String) -> Unit
) {
    val quickChatLabel = if (strings.isUrdu) "فوری چیٹ" else "Quick Chat"
    val fare = ride.acceptedFarePkr ?: ride.offeredFarePkr
    val isFreeTrialRide = com.example.model.DriverCommissionRules.isFreeRide(
        isCityToCity = ride.isCityToCity,
        freeIntracityLeft = driver.freeIntracityLeft,
        freeCityToCityLeft = driver.freeCityToCityLeft
    )
    val commPct = if (isFreeTrialRide) 0 else commissionPercent.coerceIn(0, 35)
    val comm = ((fare * commPct) / 100.0).toInt()
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var copiedPhone by remember { mutableStateOf(false) }
    var showDriverSos by remember { mutableStateOf(false) }
    var showPinDialog by remember(ride.id) { mutableStateOf(false) }
    var pinInput by remember(ride.id) { mutableStateOf("") }
    var pinError by remember(ride.id) { mutableStateOf(false) }
    var tripShareHint by remember(ride.id) { mutableStateOf<String?>(null) }
    var secondsUntilNoShowEnabled by remember(ride.id, ride.arrivedAt) {
        mutableIntStateOf(
            if (ride.status == RideStatus.ARRIVED.name && ride.arrivedAt != null) {
                (300 - ((System.currentTimeMillis() - ride.arrivedAt) / 1000L).toInt()).coerceIn(0, 300)
            } else {
                300
            }
        )
    }

    LaunchedEffect(ride.id, ride.status, ride.arrivedAt) {
        if (ride.status != RideStatus.ARRIVED.name) {
            secondsUntilNoShowEnabled = 300
            return@LaunchedEffect
        }
        val arrivedAt = ride.arrivedAt ?: System.currentTimeMillis()
        while (true) {
            secondsUntilNoShowEnabled =
                (300 - ((System.currentTimeMillis() - arrivedAt) / 1000L).toInt()).coerceIn(0, 300)
            if (secondsUntilNoShowEnabled == 0) break
            delay(1_000L)
        }
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 4.dp,
        modifier = Modifier.border(2.dp, SafarLime, RoundedCornerShape(20.dp))
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(shape = RoundedCornerShape(50), color = SafarEmerald) {
                    Text(
                        text = "${strings.currentRideLabel} • ${ride.status}",
                        color = SafarLime,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = "${strings.pkrPrefix} $fare",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Text(
                text = if (strings.isUrdu) "${ride.pickupAreaUr} ← ${ride.dropoffAreaUr}"
                else "${ride.pickupArea} → ${ride.dropoffArea}",
                fontWeight = FontWeight.Bold
            )
            if (ride.status == RideStatus.ARRIVED.name) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SafarLime.copy(alpha = 0.24f),
                    modifier = Modifier.fillMaxWidth().testTag("driver_wait_fare_notice")
                ) {
                    Text(
                        text = if (strings.isUrdu) {
                            "طے شدہ کرائے کے علاوہ انتظار کا کوئی چارج نہیں"
                        } else {
                            "Waiting does not add any charge to the agreed fare"
                        },
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                    )
                }
            }
            Text(
                text = if (commPct == 0) {
                    if (strings.isUrdu) "${strings.passengerLabel}: ${ride.passengerName} • مفت ٹرائل (0% کمیشن)"
                    else "${strings.passengerLabel}: ${ride.passengerName} • FREE TRIAL (0% commission)"
                } else {
                    "${strings.passengerLabel}: ${ride.passengerName} • ${strings.commissionWord}: -${strings.pkrPrefix} $comm ($commPct%)"
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (commPct == 0) SafarEmeraldVibrant else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = if (commPct == 0) FontWeight.Bold else FontWeight.Normal
            )

            // Passenger WhatsApp & Call Strip (visible after accepting)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = WhatsAppGreen.copy(alpha = 0.12f),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, WhatsAppGreen.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                    .testTag("driver_passenger_whatsapp_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.passengerWhatsappLabel,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = WhatsAppGreen
                        )
                        Text(
                            text = ride.passengerPhone,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    IconButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(ride.passengerPhone))
                            copiedPhone = true
                        },
                        modifier = Modifier.testTag("driver_copy_passenger_phone")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = strings.copyNumberCd,
                            tint = WhatsAppGreen,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = { openPhoneDialer(context, ride.passengerPhone) },
                        modifier = Modifier.testTag("driver_call_passenger")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Call,
                            contentDescription = if (strings.isUrdu) "مسافر کو کال کریں" else "Call Passenger",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Button(
                        onClick = {
                            val opened = openWhatsAppChat(context, ride.passengerPhone)
                            if (!opened) {
                                clipboard.setText(AnnotatedString(ride.passengerPhone))
                                copiedPhone = true
                            }
                        },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreen, contentColor = Color.White),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.height(48.dp).testTag("driver_open_whatsapp")
                    ) {
                        Icon(Icons.Rounded.Chat, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.openWhatsApp, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
            if (copiedPhone) {
                Text(
                    text = strings.whatsappCopied,
                    color = WhatsAppGreen,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenChat,
                    modifier = Modifier.weight(1f).testTag("open_driver_chat"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.ChatBubbleOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (messageCount > 0) "$quickChatLabel ($messageCount)" else quickChatLabel, fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = {
                        val tripDetails = buildString {
                            appendLine("DrivoPK Live Trip")
                            appendLine("Passenger: ${ride.passengerName}")
                            appendLine("Route: ${ride.pickupArea} → ${ride.dropoffArea}")
                            append("Fare: ${strings.pkrPrefix} $fare")
                        }
                        if (!shareLiveTripText(context, "DrivoPK Live Trip", tripDetails)) {
                            clipboard.setText(AnnotatedString(tripDetails))
                            tripShareHint = strings.tripSharedMsg
                        }
                    },
                    modifier = Modifier.weight(1f).testTag("driver_share_ride_button"),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(3.dp))
                    Text(if (strings.isUrdu) "سفر شیئر" else "Share Ride", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = { showDriverSos = true },
                    modifier = Modifier.weight(0.8f).testTag("driver_sos_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SafarRed, contentColor = Color.White),
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    Icon(Icons.Rounded.Shield, contentDescription = strings.safetySosBtn, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(3.dp))
                    Text("SOS", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
            tripShareHint?.let { hint ->
                Text(hint, color = MaterialTheme.colorScheme.primary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                when (ride.status) {
                    RideStatus.ACCEPTED.name -> Button(
                        onClick = { onAdvance(RideStatus.ARRIVED) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SafarEmerald)
                    ) {
                        Text(
                            text = if (strings.isUrdu) "میں پہنچ گیا ہوں" else "I've Arrived",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }

                    RideStatus.ARRIVED.name -> Button(
                        onClick = {
                            if (ride.startPin.isNotBlank()) {
                                pinInput = ""
                                pinError = false
                                showPinDialog = true
                            } else {
                                onAdvance(RideStatus.IN_PROGRESS)
                            }
                        },
                        modifier = Modifier.weight(1f).testTag("driver_start_trip_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SafarEmeraldVibrant)
                    ) { Text(strings.startTrip, fontWeight = FontWeight.Bold, fontSize = 12.sp) }

                    else -> Button(
                        onClick = { onAdvance(RideStatus.COMPLETED) },
                        modifier = Modifier.weight(1f).testTag("driver_complete_ride"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SafarLime, contentColor = SafarLimeInk)
                    ) { Text(strings.finishTrip, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp) }
                }
            }
            if (ride.status == RideStatus.ARRIVED.name) {
                Text(
                    text = if (strings.isUrdu) {
                        "مسافر کے انتظار میں: ${secondsUntilNoShowEnabled / 60}:${(secondsUntilNoShowEnabled % 60).toString().padStart(2, '0')}"
                    } else {
                        "Passenger no-show timer: ${secondsUntilNoShowEnabled / 60}:${(secondsUntilNoShowEnabled % 60).toString().padStart(2, '0')}"
                    },
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.testTag("driver_no_show_timer")
                )
                if (secondsUntilNoShowEnabled == 0) {
                    OutlinedButton(
                        onClick = { onCancelRide(ride.id, "Passenger No-Show") },
                        modifier = Modifier.fillMaxWidth().testTag("driver_cancel_passenger_no_show"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = SafarRed)
                    ) {
                        Text(
                            text = if (strings.isUrdu) "منسوخ کریں (مسافر موجود نہیں)" else "Cancel (Passenger No-Show)",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            if (ride.status == RideStatus.ARRIVED.name && ride.startPin.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SafarAmber.copy(alpha = 0.14f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (strings.isUrdu) {
                            "سفر شروع کرنے کے لیے مسافر سے 4 ہندسوں کا PIN پوچھ کر درج کریں۔"
                        } else {
                            "Ask the passenger for their 4-digit Trip Start PIN before starting."
                        },
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = SafarLimeInk,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }

    if (showPinDialog) {
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            title = {
                Text(
                    text = if (strings.isUrdu) "4 ہندسوں کا سفر PIN درج کریں" else "Enter 4-Digit Start PIN",
                    fontWeight = FontWeight.ExtraBold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (strings.isUrdu) {
                            "غلط پک اپ سے بچنے کے لیے مسافر کی اسکرین پر موجود 4 ہندسوں کا PIN لکھیں:"
                        } else {
                            "Enter the 4-digit PIN shown on the passenger's screen to start the trip:"
                        },
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { raw ->
                            val digits = raw.filter { it.isDigit() }.take(4)
                            pinInput = digits
                            if (pinError) pinError = false
                        },
                        label = { Text(if (strings.isUrdu) "PIN کوڈ" else "Start PIN") },
                        placeholder = { Text("1234") },
                        singleLine = true,
                        isError = pinError,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().testTag("driver_pin_input")
                    )
                    if (pinError) {
                        Text(
                            text = if (strings.isUrdu) {
                                "غلط PIN! برائے مہربانی مسافر سے دوبارہ چیک کریں۔"
                            } else {
                                "Incorrect PIN! Please double-check with the passenger."
                            },
                            color = SafarRed,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.testTag("driver_pin_error")
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (pinInput == ride.startPin) {
                            showPinDialog = false
                            pinError = false
                            onAdvance(RideStatus.IN_PROGRESS)
                        } else {
                            pinError = true
                        }
                    },
                    enabled = pinInput.length == 4,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SafarEmeraldVibrant),
                    modifier = Modifier.testTag("driver_confirm_pin_button")
                ) {
                    Text(
                        text = if (strings.isUrdu) "تصدیق کریں اور شروع کریں" else "Verify & Start",
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showPinDialog = false }) {
                    Text(if (strings.isUrdu) "بند کریں" else "Cancel")
                }
            }
        )
    }

    if (showDriverSos) {
        ModalBottomSheet(onDismissRequest = { showDriverSos = false }) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Shield, contentDescription = null, tint = SafarRed)
                    Text(strings.safetyTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                }
                Button(
                    onClick = { openPhoneDialer(context, "15") },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SafarRed)
                ) {
                    Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.rescuePolice, fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = { openPhoneDialer(context, "1122") },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SafarEmerald)
                ) {
                    Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.rescueEmergency, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = { showDriverSos = false },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) { Text(strings.closeBtn, fontWeight = FontWeight.Bold) }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun RoutePointBadge(label: String) {
    Surface(shape = CircleShape, color = SafarEmerald) {
        Text(
            text = label,
            color = Color.White,
            fontSize = 10.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun IncomingRideRequestCard(
    ride: RideRequestEntity,
    driver: DriverEntity,
    commissionPercent: Int,
    existingBid: BidEntity?,
    strings: AppStrings,
    onAcceptDirect: () -> Unit,
    onOpenCounter: () -> Unit,
    onOpenDetails: () -> Unit
) {
    val category = VehicleCategory.fromId(ride.vehicleCategory)
    val canAct = driver.isApproved &&
        !driver.isBlocked &&
        category.matchesCategoryId(driver.vehicleCategory) &&
        com.example.model.DriverCommissionRules.canAcceptRide(
        isCityToCity = ride.isCityToCity,
        walletBalancePkr = driver.walletBalancePkr,
        freeIntracityLeft = driver.freeIntracityLeft,
        freeCityToCityLeft = driver.freeCityToCityLeft
    )
    val isFreeTrialRide = com.example.model.DriverCommissionRules.isFreeRide(
        isCityToCity = ride.isCityToCity,
        freeIntracityLeft = driver.freeIntracityLeft,
        freeCityToCityLeft = driver.freeCityToCityLeft
    )
    val commPct = if (isFreeTrialRide) 0 else commissionPercent.coerceIn(0, 35)
    val comm = ((ride.offeredFarePkr * commPct) / 100.0).toInt()

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 2.dp
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier.clip(RoundedCornerShape(50)).clickable(onClick = onOpenDetails),
                    shape = RoundedCornerShape(50),
                    color = SafarLime.copy(alpha = 0.35f)
                ) {
                    Text(
                        text = if (strings.isUrdu) "لائیو درخواست" else "Live request",
                        color = SafarLimeInk,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                if (ride.hospitalPriority) {
                    Surface(shape = RoundedCornerShape(50), color = SafarEmerald) {
                        Text(
                            text = "＋ Hospital",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (ride.passengerPhotoUrl.isNotBlank()) {
                    AsyncImage(
                        model = ride.passengerPhotoUrl,
                        contentDescription = ride.passengerName,
                        modifier = Modifier.size(48.dp).clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceVariant) {
                        Icon(
                            Icons.Rounded.Person,
                            contentDescription = null,
                            modifier = Modifier.padding(12.dp).size(24.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = ride.passengerName.ifBlank { if (strings.isUrdu) "مسافر" else "Passenger" },
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (ride.driverRating > 0) "★ ${ride.driverRating}" else "★ New",
                            color = Color(0xFFB7791F),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        VehicleCategoryIconBadge(category = category, size = 22.dp)
                        Text(
                            text = if (ride.isCityToCity) strings.cityToCityBadge else if (strings.isUrdu) category.nameUr else category.nameEn,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }
                    Text(
                        text = "${ride.distanceKm} ${strings.kmUnit} • ~${category.etaMin} min ETA",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${strings.pkrPrefix} ${ride.offeredFarePkr}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (ride.isCityToCity) {
                        Text(
                            text = "for ${ride.passengerCount} passenger${if (ride.passengerCount == 1) "" else "s"}",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            text = if (commPct == 0) {
                                if (strings.isUrdu) "مفت کمیشن" else "0% commission"
                            } else "-${strings.pkrPrefix} $comm",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (commPct == 0) SafarEmeraldVibrant else SafarRed
                        )
                    }
                }
            }

            if (ride.isCityToCity) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val tags = buildList {
                        if (ride.scheduledAtMillis == null) add("Fast pickup" to SafarEmerald)
                        add((if (ride.passengerCount > 1) "Shared seat" else "Private ride") to Color(0xFFB7791F))
                        add(
                            (when (ride.paymentMethod) {
                                "CASH" -> "Cash"
                                "EASYPAISA" -> "Easypaisa"
                                "JAZZCASH" -> "JazzCash"
                                else -> ride.paymentMethod
                            }) to SafarEmerald
                        )
                        if (ride.returnTripDiscount) add("Return discount" to Color(0xFFB7791F))
                        ride.scheduledAtMillis?.let {
                            add(
                                "Scheduled • ${SimpleDateFormat("d MMM, h:mm a", Locale.getDefault()).format(Date(it))}" to
                                    Color(0xFFB7791F)
                            )
                        }
                    }
                    tags.forEach { (text, color) ->
                        Surface(shape = RoundedCornerShape(50), color = color.copy(alpha = 0.13f)) {
                            Text(
                                text = text,
                                color = color,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 10.sp,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (ride.isCityToCity) RoutePointBadge("A")
                        Text(
                            text = if (strings.isUrdu) "پک اپ: ${ride.pickupAreaUr}" else "Pickup: ${ride.pickupArea}",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (ride.isCityToCity) RoutePointBadge("B")
                        Text(
                            text = if (strings.isUrdu) "منزل: ${ride.dropoffAreaUr}" else "Drop-off: ${ride.dropoffArea}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (ride.note.isNotBlank()) {
                        Text("“${ride.note}”", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            if (existingBid != null) {
                Surface(shape = RoundedCornerShape(10.dp), color = SafarLime.copy(alpha = 0.3f)) {
                    Text(
                        text = "${strings.bidSentBadge}: ${strings.pkrPrefix} ${existingBid.offeredFarePkr}",
                        color = SafarLimeInk,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            if (!canAct && driver.isApproved && !driver.isBlocked) {
                Text(
                    text = if (strings.isUrdu) {
                        val rideType = if (ride.isCityToCity) "شہر سے شہر" else "اندرون شہر"
                        "مفت $rideType ٹرائل مکمل — Rs ${PeshawarData.MIN_DRIVER_WALLET_PKR} ٹاپ اپ کروائیں"
                    } else {
                        val rideType = if (ride.isCityToCity) "City-to-City" else "Inside-City"
                        "$rideType free trial used — top up Rs ${PeshawarData.MIN_DRIVER_WALLET_PKR}+ to accept"
                    },
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = SafarRed
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onOpenCounter,
                    enabled = canAct,
                    modifier = Modifier.weight(1f).testTag("driver_counter_btn_${ride.id}"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        if (strings.isUrdu) "اپنا کرایہ پیش کریں" else "Offer your fare",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
                Button(
                    onClick = onAcceptDirect,
                    enabled = canAct,
                    modifier = Modifier.weight(1.2f).testTag("driver_accept_btn_${ride.id}"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SafarLime, contentColor = SafarLimeInk)
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        if (strings.isUrdu) "Rs ${ride.offeredFarePkr} میں قبول کریں"
                        else "Accept for PKR ${ride.offeredFarePkr}",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun DriverWalletTab(
    strings: AppStrings,
    driver: DriverEntity,
    commissionPercent: Int,
    transactions: List<WalletTransactionEntity>,
    topUpRequests: List<WalletTopUpRequest>,
    onOpenTopUp: () -> Unit,
    modifier: Modifier = Modifier
) {
    val formatter = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }
    var txFilter by remember { mutableStateOf("ALL") }
    val filteredTransactions = remember(transactions, txFilter) {
        when (txFilter) {
            "FARE_EARNED" -> transactions.filter { it.type == "FARE_EARNED" }
            "COMMISSION_DEDUCTED" -> transactions.filter { it.type == "COMMISSION_DEDUCTED" }
            "TOP_UP" -> transactions.filter { it.type == "TOP_UP" }
            else -> transactions
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Digital Wallet Balance Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.linearGradient(listOf(SafarEmerald, Color(0xFF0A3A20)))
                    )
                    .padding(20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null, tint = SafarLime)
                            Text(strings.walletBalance, color = Color.White.copy(alpha = 0.85f), fontWeight = FontWeight.SemiBold)
                        }
                        Surface(shape = RoundedCornerShape(50), color = Color.White.copy(alpha = 0.14f)) {
                            Text(
                                text = if (com.example.model.DriverCommissionRules.hasAnyFreeTrial(driver.freeIntracityLeft, driver.freeCityToCityLeft)) {
                                    if (strings.isUrdu) "ٹرائل: 0%" else "Trial: 0%"
                                } else {
                                    "$commissionPercent% commission"
                                },
                                color = SafarLime,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Text(
                        text = "${strings.pkrPrefix} ${driver.walletBalancePkr}",
                        color = SafarLime,
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.ExtraBold
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = if (strings.isUrdu) "مفت اندرون شہر" else "Free Inside-City",
                                color = Color.White.copy(alpha = 0.7f),
                                fontSize = 10.sp
                            )
                            Text(
                                text = "${driver.freeIntracityLeft} / ${PeshawarData.FREE_INTRACITY_TRIAL_RIDES}",
                                color = SafarLime,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = if (strings.isUrdu) "مفت شہر سے شہر" else "Free City-to-City",
                                color = Color.White.copy(alpha = 0.7f),
                                fontSize = 10.sp
                            )
                            Text(
                                text = "${driver.freeCityToCityLeft} / ${PeshawarData.FREE_CITY_TO_CITY_TRIAL_RIDES}",
                                color = SafarLime,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(strings.tripsWord, color = Color.White.copy(alpha = 0.7f), fontSize = 10.sp)
                            Text("${driver.tripsCount}", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }

                    Button(
                        onClick = onOpenTopUp,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("wallet_topup_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SafarLime, contentColor = SafarLimeInk)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.topUpWallet, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }

        if (driver.walletBalancePkr < PeshawarData.MIN_DRIVER_WALLET_PKR &&
            !com.example.model.DriverCommissionRules.hasAnyFreeTrial(driver.freeIntracityLeft, driver.freeCityToCityLeft)
        ) {
            item {
                AlertBanner(
                    text = if (strings.isUrdu) {
                        "مفت ٹرائل ختم! کم از کم بیلنس Rs ${PeshawarData.MIN_DRIVER_WALLET_PKR} ضروری ہے، EasyPaisa/JazzCash ٹاپ اپ کریں"
                    } else {
                        "Free trial used! Minimum Rs ${PeshawarData.MIN_DRIVER_WALLET_PKR} required to accept rides. Request a top-up below."
                    },
                    icon = Icons.Rounded.Warning,
                    containerColor = SafarRed.copy(alpha = 0.14f),
                    contentColor = SafarRed
                )
            }
        }

        if (topUpRequests.isNotEmpty()) {
            item {
                Text(
                    text = if (strings.isUrdu) "ٹاپ اپ درخواستیں (${topUpRequests.size})" else "Top-Up Requests (${topUpRequests.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            items(topUpRequests.take(5), key = { "topup_${it.docId}" }) { req ->
                TopUpStatusRowCard(request = req, strings = strings)
            }
        }

        // Daily Earnings Goal Progress Card
        item {
            val goalPkr = 3000
            val earnedToday = transactions
                .filter { it.type == "FARE_EARNED" }
                .sumOf { it.amountPkr }
            val progress = (earnedToday.toFloat() / goalPkr.toFloat()).coerceIn(0f, 1f)
            val reached = earnedToday >= goalPkr

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 2.dp
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.Flag, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Text(strings.dailyGoalTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                        }
                        if (reached) {
                            Surface(shape = RoundedCornerShape(50), color = SafarLime) {
                                Text(
                                    text = strings.goalReachedBadge,
                                    color = SafarLimeInk,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 10.sp,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        } else {
                            Text(
                                text = "${(progress * 100).toInt()}%",
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.sp
                            )
                        }
                    }
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(50)),
                        color = if (reached) SafarEmeraldVibrant else MaterialTheme.colorScheme.primary,
                        trackColor = SafarLime.copy(alpha = 0.25f)
                    )
                    Text(
                        text = "${strings.pkrPrefix} $earnedToday / ${strings.pkrPrefix} $goalPkr",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Compact Recent Earnings Bar Chart
        item {
            val earnings = remember(transactions) {
                transactions.filter { it.type == "FARE_EARNED" || it.type == "TOP_UP" }.take(5).reversed()
            }
            if (earnings.isNotEmpty()) {
                val maxVal = (earnings.maxOfOrNull { it.amountPkr } ?: 1).coerceAtLeast(1)
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 2.dp
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(strings.earningsChartTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                        Row(
                            modifier = Modifier.fillMaxWidth().height(92.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            earnings.forEach { tx ->
                                val ratio = (tx.amountPkr.toFloat() / maxVal.toFloat()).coerceIn(0.18f, 1f)
                                Column(
                                    modifier = Modifier.weight(1f),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Bottom
                                ) {
                                    Text(
                                        text = "${tx.amountPkr}",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height((56f * ratio).dp)
                                            .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                                            .background(
                                                if (tx.type == "FARE_EARNED") SafarEmeraldVibrant else SafarLime
                                            )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "${strings.recentTransactions} (${filteredTransactions.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "ALL" to strings.filterAll,
                        "FARE_EARNED" to strings.filterEarnings,
                        "COMMISSION_DEDUCTED" to strings.filterCommission,
                        "TOP_UP" to strings.filterTopUps
                    ).forEach { (key, label) ->
                        FilterChip(
                            selected = txFilter == key,
                            onClick = { txFilter = key },
                            label = { Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SafarEmerald,
                                selectedLabelColor = SafarLime
                            ),
                            modifier = Modifier.testTag("wallet_filter_${key.lowercase()}")
                        )
                    }
                }
            }
        }

        if (filteredTransactions.isEmpty()) {
            item {
                Text(strings.noTransactions, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            items(filteredTransactions, key = { it.id }) { tx ->
                val isPositive = tx.amountPkr >= 0
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 1.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isPositive) SafarEmeraldVibrant.copy(alpha = 0.14f)
                                    else SafarRed.copy(alpha = 0.14f)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isPositive) Icons.Rounded.ArrowDownward else Icons.Rounded.ArrowUpward,
                                contentDescription = null,
                                tint = if (isPositive) SafarEmeraldVibrant else SafarRed,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (strings.isUrdu) tx.descriptionUr else tx.descriptionEn,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                            Text(
                                text = formatter.format(Date(tx.timestamp)),
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "${if (isPositive) "+" else ""}${strings.pkrPrefix} ${tx.amountPkr}",
                            color = if (isPositive) SafarEmeraldVibrant else SafarRed,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopUpRequestBottomSheet(
    strings: AppStrings,
    onSubmit: (amountPkr: Int, method: String, referenceTid: String, proofImageBase64: String?) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedMethod by remember { mutableStateOf("EASYPAISA") }
    var amountText by remember { mutableStateOf("500") }
    var tidText by remember { mutableStateOf("") }
    var errText by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = strings.topUpWallet,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("EASYPAISA" to "EasyPaisa", "JAZZCASH" to "JazzCash").forEach { (key, label) ->
                    FilterChip(
                        selected = selectedMethod == key,
                        onClick = { selectedMethod = key },
                        label = { Text(label, fontWeight = FontWeight.Bold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SafarEmerald,
                            selectedLabelColor = SafarLime
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            OutlinedTextField(
                value = amountText,
                onValueChange = { if (it.all(Char::isDigit) && it.length <= 6) amountText = it },
                label = { Text(if (strings.isUrdu) "رقم (روپے)" else "Amount (PKR)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = tidText,
                onValueChange = { if (it.length <= 36) tidText = it },
                label = { Text(if (strings.isUrdu) "ٹرانزیکشن آئی ڈی (TID)" else "EasyPaisa / JazzCash TID") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            errText?.let {
                Text(it, color = SafarRed, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }

            Button(
                onClick = {
                    val amount = amountText.toIntOrNull() ?: 0
                    val tid = tidText.trim()
                    when {
                        amount < 100 -> errText = if (strings.isUrdu) {
                            "کم از کم Rs 100 درج کریں"
                        } else {
                            "Minimum top-up amount is Rs 100"
                        }
                        tid.length < 4 -> errText = if (strings.isUrdu) {
                            "درست TID درج کریں (کم از کم 4 حروف)"
                        } else {
                            "Enter a valid Transaction ID (min 4 characters)"
                        }
                        else -> {
                            errText = null
                            onSubmit(amount, selectedMethod, tid, null)
                            onDismiss()
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SafarLime, contentColor = SafarLimeInk)
            ) {
                Text(
                    text = if (strings.isUrdu) "ٹاپ اپ درخواست جمع کریں" else "Submit Top-Up Request",
                    fontWeight = FontWeight.ExtraBold
                )
            }
            Spacer(Modifier.height(18.dp))
        }
    }
}

@Composable
fun TopUpStatusRowCard(
    request: WalletTopUpRequest,
    strings: AppStrings
) {
    val (color, label) = when (request.status) {
        "APPROVED" -> SafarEmeraldVibrant to (if (strings.isUrdu) "منظور شدہ" else "Approved")
        "REJECTED" -> SafarRed to (if (strings.isUrdu) "مسترد" else "Rejected")
        else -> SafarAmber to (if (strings.isUrdu) "زیر التواء" else "Pending")
    }
    val methodLabel = if (request.method == "JAZZCASH") "JazzCash" else "EasyPaisa"

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "$methodLabel • ${strings.pkrPrefix} ${request.amountPkr}",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 13.sp
                )
                Text(
                    text = "TID: ${request.referenceTid}",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Surface(shape = RoundedCornerShape(8.dp), color = color.copy(alpha = 0.14f)) {
                Text(
                    text = label,
                    color = color,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}
