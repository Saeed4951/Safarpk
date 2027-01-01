package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.firebase.FirestoreSafarRepository
import com.example.data.firebase.attemptAutoSignIn
import com.example.data.firebase.signOutFromGoogle
import com.example.localization.EnglishStrings
import com.example.localization.UrduStrings
import com.example.model.AppRole
import com.example.model.BidStatus
import com.example.model.RideStatus
import com.example.ui.SafarViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.maps.LocalMapCache
import com.example.service.SafarBackgroundPrefs
import com.example.service.SafarBackgroundService
import com.example.ui.components.SafarTopHeader
import com.example.ui.components.SignalStatusBanner
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DriverScreen
import com.example.ui.screens.PassengerScreen
import com.example.ui.util.NetworkConnectionState
import com.example.ui.util.RideAlertHelper
import com.example.ui.util.rememberNetworkConnectionState
import com.example.ui.theme.SafarLime
import com.example.ui.theme.SafarLimeInk
import com.example.ui.theme.SafarPKTheme
import com.example.ui.theme.SafarRed
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try { com.example.data.maps.GoogleDirectionsHelper.apiKey = packageManager.getApplicationInfo(packageName, 128).metaData?.getString("com.google.android.geo.API_KEY").orEmpty() } catch (_: Exception) {}
        LocalMapCache.init(applicationContext)
        enableEdgeToEdge()
        setContent {
            SafarPKRoot()
        }
    }
}

@Composable
fun SafarPKRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var authFlowFinished by rememberSaveable { mutableStateOf(Firebase.auth.currentUser != null) }
    var authLanguage by rememberSaveable { mutableStateOf("en") }
    var selectedRoleAfterAuth by rememberSaveable { mutableStateOf(AppRole.PASSENGER) }
    var phoneAfterAuth by rememberSaveable { mutableStateOf("") }
    var nameAfterAuth by rememberSaveable { mutableStateOf("") }
    var cityAfterAuth by rememberSaveable { mutableStateOf("Peshawar") }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            if (authFlowFinished || auth.currentUser == null) {
                currentUser = auth.currentUser
            }
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose {
            Firebase.auth.removeAuthStateListener(listener)
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { /* Gracefully continue even if user declines notification permission */ }

    LaunchedEffect(Unit) {
        RideAlertHelper.ensureChannel(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        if (Firebase.auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                scope = scope,
                onAuthSuccess = {
                    authFlowFinished = true
                    currentUser = Firebase.auth.currentUser
                },
                onUnauthenticated = {}
            )
        }
    }

    val user = currentUser
    if (user == null) {
        val isUrdu = authLanguage == "ur"
        val authStrings = if (isUrdu) UrduStrings else EnglishStrings
        SafarPKTheme(isUrdu = isUrdu, darkTheme = false) {
            Crossfade(
                targetState = false,
                animationSpec = tween(durationMillis = 260),
                label = "auth_gate_out"
            ) {
                if (!it) {
                    AuthScreen(
                        strings = authStrings,
                        onToggleLanguage = {
                            authLanguage = if (authLanguage == "ur") "en" else "ur"
                        },
                        onAuthenticated = { phone, role, city, name ->
                            phoneAfterAuth = phone
                            selectedRoleAfterAuth = role
                            cityAfterAuth = city
                            nameAfterAuth = name
                            authFlowFinished = true
                            currentUser = Firebase.auth.currentUser
                        }
                    )
                }
            }
        }
    } else {
        val uid = user.uid
        key(uid) {
            AuthenticatedSafarApp(
                currentUserId = uid,
                displayName = nameAfterAuth.takeIf { it.isNotBlank() }
                    ?: user.displayName?.takeIf { it.isNotBlank() }
                    ?: user.email?.substringBefore("@")
                    ?: "",
                email = user.email.orEmpty(),
                photoUrl = user.photoUrl?.toString().orEmpty(),
                initialRole = selectedRoleAfterAuth,
                initialPhone = phoneAfterAuth,
                initialCity = cityAfterAuth,
                onSignOut = {
                    signOutFromGoogle(
                        credentialManager = credentialManager,
                        scope = scope,
                        onSignOutComplete = {
                            authFlowFinished = false
                            currentUser = null
                            phoneAfterAuth = ""
                            nameAfterAuth = ""
                            selectedRoleAfterAuth = AppRole.PASSENGER
                            cityAfterAuth = "Peshawar"
                        }
                    )
                }
            )
        }
    }
}

@Composable
private fun AuthenticatedSafarApp(
    currentUserId: String,
    displayName: String,
    email: String,
    photoUrl: String,
    initialRole: AppRole,
    initialPhone: String,
    initialCity: String,
    onSignOut: () -> Unit
) {
    var showAdminPinDialog by rememberSaveable { mutableStateOf(false) }
    var officePin by rememberSaveable { mutableStateOf("") }
    val viewModel: SafarViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                db.firestoreSettings = com.google.firebase.firestore.FirebaseFirestoreSettings.Builder()
                    .setLocalCacheSettings(
                        com.google.firebase.firestore.PersistentCacheSettings.newBuilder().build()
                    )
                    .build()
                SafarViewModel(
                    repository = FirestoreSafarRepository(db),
                    currentUserId = currentUserId,
                    displayName = displayName,
                    email = email,
                    photoUrl = photoUrl,
                    initialRole = initialRole,
                    initialPhone = initialPhone,
                    initialCity = initialCity
                )
            }
        }
    )

    val config by viewModel.config.collectAsStateWithLifecycle()
    val session by viewModel.session.collectAsStateWithLifecycle()
    val draft by viewModel.draft.collectAsStateWithLifecycle()
    val drivers by viewModel.drivers.collectAsStateWithLifecycle()
    val ownedDrivers by viewModel.ownedDrivers.collectAsStateWithLifecycle()
    val allRides by viewModel.allRides.collectAsStateWithLifecycle()
    val passengerRideCount by viewModel.passengerRideCount.collectAsStateWithLifecycle()
    val sessionRideId by viewModel.sessionRideId.collectAsStateWithLifecycle()
    val cancelledRideIds by viewModel.cancelledRideIds.collectAsStateWithLifecycle()
    val openRides by viewModel.openRides.collectAsStateWithLifecycle()
    val allBids by viewModel.allBids.collectAsStateWithLifecycle()
    val transactions by viewModel.allTransactions.collectAsStateWithLifecycle()
    val allMessages by viewModel.allMessages.collectAsStateWithLifecycle()
    val topUpRequests by viewModel.topUpRequests.collectAsStateWithLifecycle()
    val isUserBlocked by viewModel.isCurrentUserBlocked.collectAsStateWithLifecycle()
    val allUsers by viewModel.allUsers.collectAsStateWithLifecycle()
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val profileReady by viewModel.profileReady.collectAsStateWithLifecycle()
    val canAccessAdmin by viewModel.isPrivilegedAdmin.collectAsStateWithLifecycle()
    val isSuperAdmin by viewModel.isSuperAdmin.collectAsStateWithLifecycle()
    val syncError by viewModel.syncError.collectAsStateWithLifecycle()
    val alertBanner by viewModel.alertBanner.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val connectionState by rememberNetworkConnectionState(
        onReconnected = { viewModel.onNetworkReconnected(showFeedbackToast = false) }
    )
    val isNetworkConnected = connectionState != NetworkConnectionState.OFFLINE
    var bgModeEnabled by remember { mutableStateOf(SafarBackgroundPrefs.isBackgroundEnabled(context)) }
    var floatingBubbleEnabled by remember { mutableStateOf(SafarBackgroundPrefs.isFloatingBubbleEnabled(context)) }

    val isUrdu = config.activeLanguage == "ur"
    val strings = remember(isUrdu) { viewModel.stringsFor(config.activeLanguage) }
    val snackbarHostState = remember { SnackbarHostState() }

    var passengerTab by rememberSaveable { mutableIntStateOf(0) }
    var driverTab by rememberSaveable { mutableIntStateOf(0) }
    val darkTheme = config.isDarkMode

    val activeOpenRideId = remember(allRides) {
        allRides.firstOrNull { it.status == RideStatus.OPEN.name }?.id
    }
    val pendingBidCount = remember(activeOpenRideId, allBids) {
        if (activeOpenRideId == null) 0
        else allBids.count { it.rideId == activeOpenRideId && it.status == BidStatus.PENDING.name }
    }
    val openRideCount = openRides.size

    val activeDriver = remember(ownedDrivers, session.activeDriverId) {
        ownedDrivers.firstOrNull { it.id == session.activeDriverId }
    }
    val isDriverCurrentlyOnline = activeDriver != null && activeDriver.isOnline && activeDriver.isApproved && !activeDriver.isBlocked
    val hasActiveTrip = remember(allRides) {
        allRides.any {
            it.status == RideStatus.OPEN.name ||
                it.status == RideStatus.ACCEPTED.name ||
                it.status == RideStatus.ARRIVED.name ||
                it.status == RideStatus.IN_PROGRESS.name
        }
    }
    val shouldKeepAliveInBg = bgModeEnabled && (isDriverCurrentlyOnline || hasActiveTrip)
    val bubbleBadgeCount = if (session.currentRole == AppRole.DRIVER) openRideCount else pendingBidCount

    // Automatically run background service + floating screen icon when switching away from SafarPK,
    // and hide the bubble immediately when returning to the app.
    DisposableEffect(
        lifecycleOwner,
        shouldKeepAliveInBg,
        floatingBubbleEnabled,
        isDriverCurrentlyOnline,
        hasActiveTrip,
        bubbleBadgeCount,
        isUrdu
    ) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    if (shouldKeepAliveInBg) {
                        val title = when {
                            hasActiveTrip && isUrdu -> "سفر پی کے • فعال سفر جاری ہے"
                            hasActiveTrip -> "SafarPK • Active Trip Running"
                            isUrdu -> "سفر پی کے • ڈرائیور آن لائن"
                            else -> "SafarPK • Driver Online"
                        }
                        val subtitle = when {
                            hasActiveTrip && isUrdu -> "واپس آنے کے لیے آئیکن یا نوٹیفکیشن پر ٹیپ کریں"
                            hasActiveTrip -> "Tap bubble or notification to return to your trip"
                            isUrdu -> "نئی رائیڈز کے لیے بیک گراؤنڈ میں منسلک ($bubbleBadgeCount دستیاب)"
                            else -> "Listening for live rides ($bubbleBadgeCount waiting)"
                        }
                        val canShowBubble = floatingBubbleEnabled && SafarBackgroundPrefs.canDrawOverlays(context)
                        SafarBackgroundService.startOrUpdate(
                            context = context,
                            title = title,
                            subtitle = subtitle,
                            badgeCount = bubbleBadgeCount,
                            isUrdu = isUrdu,
                            showBubbleNow = canShowBubble
                        )
                    } else {
                        SafarBackgroundService.stop(context)
                    }
                }
                Lifecycle.Event.ON_START -> {
                    SafarBackgroundService.hideBubble(context)
                    if (!shouldKeepAliveInBg) {
                        SafarBackgroundService.stop(context)
                    }
                    // Nudge Firestore & route sync immediately when returning from another app
                    viewModel.onNetworkReconnected(showFeedbackToast = false)
                }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(session.toastMessage) {
        session.toastMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToast()
        }
    }

    LaunchedEffect(syncError) {
        syncError?.let { msg ->
            snackbarHostState.showSnackbar(
                if (isUrdu) "سنک خرابی: $msg" else "Sync issue: $msg"
            )
            viewModel.clearSyncError()
        }
    }
    LaunchedEffect(canAccessAdmin, session.currentRole) {
        if (session.currentRole == AppRole.ADMIN && !canAccessAdmin) {
            viewModel.switchRole(AppRole.PASSENGER)
        }
    }

    SafarPKTheme(
        isUrdu = isUrdu,
        darkTheme = darkTheme || session.currentRole == AppRole.DRIVER
    ) {
        if (showAdminPinDialog) {
            AlertDialog(
                onDismissRequest = { showAdminPinDialog = false },
                title = { Text(if (isUrdu) "آفس پن کی تصدیق" else "Verify Office PIN") },
                text = {
                    OutlinedTextField(
                        value = officePin,
                        onValueChange = { value ->
                            if (value.length <= 6 && value.all(Char::isDigit)) officePin = value
                        },
                        label = { Text(if (isUrdu) "6 ہندسوں کا پن" else "6-digit Office PIN") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true
                    )
                },
                confirmButton = {
                    TextButton(
                        enabled = officePin.length == 6,
                        onClick = {
                            viewModel.requestAdminAccess(officePin)
                            showAdminPinDialog = false
                            officePin = ""
                        }
                    ) { Text(if (isUrdu) "تصدیق" else "Verify") }
                },
                dismissButton = {
                    TextButton(onClick = { showAdminPinDialog = false }) {
                        Text(if (isUrdu) "منسوخ" else "Cancel")
                    }
                }
            )
        }
        BackHandler(enabled = passengerTab != 0 || driverTab != 0 || session.currentRole != AppRole.PASSENGER) {
            when {
                session.currentRole == AppRole.PASSENGER && passengerTab != 0 -> passengerTab = 0
                session.currentRole == AppRole.DRIVER && driverTab != 0 -> driverTab = 0
                else -> viewModel.switchRole(AppRole.PASSENGER)
            }
        }

        val navItemColors = NavigationBarItemDefaults.colors(
            selectedIconColor = SafarLimeInk,
            selectedTextColor = MaterialTheme.colorScheme.primary,
            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
            indicatorColor = SafarLime
        )

        val useFullBleedPassengerHome = session.currentRole == AppRole.PASSENGER && passengerTab == 0
        val selectRole: (AppRole) -> Unit = { role ->
            if (role == AppRole.ADMIN) {
                if (canAccessAdmin) {
                    officePin = ""
                    showAdminPinDialog = true
                }
            } else {
                viewModel.switchRole(role)
            }
        }

        Box(modifier = Modifier.fillMaxSize()) {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.navigationBars,
            topBar = {
                if (!useFullBleedPassengerHome) {
                    Column(modifier = Modifier.statusBarsPadding()) {
                        SafarTopHeader(
                            strings = strings,
                            currentRole = session.currentRole,
                            onRoleSelected = selectRole,
                            canAccessAdmin = canAccessAdmin,
                            onToggleLanguage = viewModel::toggleLanguage,
                            darkTheme = darkTheme,
                            onToggleDarkTheme = viewModel::toggleDarkMode,
                            onLogout = onSignOut
                        )
                        SignalStatusBanner(
                            connectionState = connectionState,
                            isUrdu = isUrdu,
                            onRetryClick = { viewModel.onNetworkReconnected(showFeedbackToast = true) },
                            rounded = false
                        )
                    }
                }
            },
            bottomBar = {
                Column {
                    HorizontalDivider(
                        thickness = 0.75.dp,
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp
                    ) {
                        when (session.currentRole) {
                            AppRole.PASSENGER -> {
                                NavigationBarItem(
                                    selected = passengerTab == 0,
                                    onClick = { passengerTab = 0 },
                                    icon = {
                                        BadgedBox(
                                            badge = {
                                                if (pendingBidCount > 0) {
                                                    Badge(
                                                        containerColor = SafarRed,
                                                        contentColor = Color.White
                                                    ) {
                                                        Text("$pendingBidCount")
                                                    }
                                                }
                                            }
                                        ) {
                                            Icon(
                                                Icons.Rounded.DirectionsCar,
                                                contentDescription = strings.navRide
                                            )
                                        }
                                    },
                                    label = { Text(strings.navRide, fontWeight = FontWeight.Bold) },
                                    colors = navItemColors
                                )
                                NavigationBarItem(
                                    selected = passengerTab == 1,
                                    onClick = { passengerTab = 1 },
                                    icon = {
                                        Icon(
                                            Icons.Rounded.History,
                                            contentDescription = strings.navTrips
                                        )
                                    },
                                    label = { Text(strings.navTrips, fontWeight = FontWeight.Bold) },
                                    colors = navItemColors
                                )
                            }

                            AppRole.DRIVER -> {
                                NavigationBarItem(
                                    selected = driverTab == 0,
                                    onClick = { driverTab = 0 },
                                    icon = {
                                        BadgedBox(
                                            badge = {
                                                if (openRideCount > 0) {
                                                    Badge(
                                                        containerColor = SafarRed,
                                                        contentColor = Color.White
                                                    ) {
                                                        Text("$openRideCount")
                                                    }
                                                }
                                            }
                                        ) {
                                            Icon(
                                                Icons.Rounded.NotificationsActive,
                                                contentDescription = strings.navRequest
                                            )
                                        }
                                    },
                                    label = { Text(strings.navRequest, fontWeight = FontWeight.Bold) },
                                    colors = navItemColors
                                )
                                NavigationBarItem(
                                    selected = driverTab == 1,
                                    onClick = { driverTab = 1 },
                                    icon = {
                                        Icon(
                                            Icons.Rounded.AccountBalanceWallet,
                                            contentDescription = strings.navWallet
                                        )
                                    },
                                    label = { Text(strings.navWallet, fontWeight = FontWeight.Bold) },
                                    colors = navItemColors
                                )
                            }

                            AppRole.ADMIN -> {
                                NavigationBarItem(
                                    selected = true,
                                    onClick = {},
                                    icon = {
                                        Icon(
                                            Icons.Rounded.AdminPanelSettings,
                                            contentDescription = strings.navAdmin
                                        )
                                    },
                                    label = { Text(strings.navAdmin, fontWeight = FontWeight.Bold) },
                                    colors = navItemColors
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            AnimatedContent(
                targetState = Triple(session.currentRole, passengerTab, driverTab),
                transitionSpec = {
                    (fadeIn(tween(200)) + slideInVertically(tween(200)) { it / 28 }) togetherWith
                        fadeOut(tween(140))
                },
                label = "main_role_transition"
            ) { (role, pTab, dTab) ->
                when (role) {
                    AppRole.PASSENGER -> PassengerScreen(
                        strings = strings,
                        draft = draft,
                        drivers = drivers,
                        rides = allRides,
                        sessionRideId = sessionRideId,
                        cancelledRideIds = cancelledRideIds,
                        allBids = allBids,
                        allMessages = allMessages,
                        activeTab = pTab,
                        onSetCityToCity = viewModel::setCityToCityMode,
                        onSetPickup = viewModel::setPickup,
                        onSetDropoff = viewModel::setDropoff,
                        onSwapLocations = viewModel::swapLocations,
                        onSetCityRoute = viewModel::setCityRoute,
                        onSelectCategory = viewModel::selectVehicleCategory,
                        onSelectRouteAlternative = viewModel::selectRouteAlternative,
                        onAdjustFare = viewModel::adjustOfferedFare,
                        onSetFare = viewModel::setOfferedFare,
                        onSetPayment = viewModel::setPaymentMethod,
                        onSetNote = viewModel::setNote,
                        onSetSchedule = viewModel::setSchedule,
                        onSetPassengerCount = viewModel::setPassengerCount,
                        onSetReturnTripDiscount = viewModel::setReturnTripDiscount,
                        onSetHospitalPriority = viewModel::setHospitalPriority,
                        onApplyPromo = viewModel::applyPromoCode,
                        onClearPromo = viewModel::clearPromoCode,
                        onRequestRide = viewModel::requestRide,
                        onAcceptBid = viewModel::acceptBid,
                        onDeclineBid = viewModel::declineBid,
                        onCancelRide = viewModel::cancelRide,
                        onRateRide = viewModel::rateCompletedRide,
                        onBookAgain = { ride ->
                            viewModel.loadRideIntoDraft(ride)
                            passengerTab = 0
                        },
                        onSendMessage = { rideId, text ->
                            viewModel.sendRideMessage(rideId, "PASSENGER", session.userName, text)
                        },
                        isAccountSuspended = isUserBlocked,
                        currentRole = session.currentRole,
                        darkTheme = darkTheme,
                        isNetworkConnected = isNetworkConnected,
                        connectionState = connectionState,
                        onRetryNetwork = { viewModel.onNetworkReconnected(showFeedbackToast = true) },
                        onRoleSelected = selectRole,
                        canAccessAdmin = canAccessAdmin,
                        userProfile = userProfile,
                        profileReady = profileReady,
                        totalPassengerRides = passengerRideCount,
                        onUpdateProfile = viewModel::updateProfile,
                        onLoadDriverPhoto = viewModel::loadDriverPhoto,
                        onToggleLanguage = viewModel::toggleLanguage,
                        onToggleDarkTheme = viewModel::toggleDarkMode,
                        onLogout = onSignOut,
                        onSelectCity = { city -> viewModel.selectActiveCity(city) },
                        onShowAlertBanner = viewModel::showAlertBanner,
                        modifier = Modifier.padding(innerPadding)
                    )

                    AppRole.DRIVER -> DriverScreen(
                        strings = strings,
                        drivers = ownedDrivers,
                        activeDriverId = session.activeDriverId,
                        openRides = openRides,
                        allRides = allRides,
                        allBids = allBids,
                        allMessages = allMessages,
                        transactions = transactions,
                        topUpRequests = topUpRequests,
                        defaultUserName = session.userName,
                        defaultUserPhone = session.phoneNumber,
                        commissionPercent = config.commissionPercent,
                        activeTab = dTab,
                        connectionState = connectionState,
                        bgModeEnabled = bgModeEnabled,
                        floatingBubbleEnabled = floatingBubbleEnabled,
                        onToggleBgMode = { enabled ->
                            bgModeEnabled = enabled
                            SafarBackgroundPrefs.setBackgroundEnabled(context, enabled)
                            if (!enabled) SafarBackgroundService.stop(context)
                        },
                        onToggleFloatingBubble = { enabled ->
                            floatingBubbleEnabled = enabled
                            SafarBackgroundPrefs.setFloatingBubbleEnabled(context, enabled)
                            if (!enabled) SafarBackgroundService.hideBubble(context)
                        },
                        onRetryNetwork = { viewModel.onNetworkReconnected(showFeedbackToast = true) },
                        onToggleOnline = viewModel::toggleDriverOnline,
                        onAcceptOfferedFare = viewModel::driverAcceptOfferedFare,
                        onSendCounterOffer = viewModel::driverSendCounterOffer,
                        onAdvanceRide = viewModel::advanceRide,
                        onCancelRide = viewModel::cancelRide,
                        onUpdateDriverLocation = viewModel::updateDriverLocation,
                        onRatePassenger = viewModel::rateCompletedRideAsDriver,
                        onSubmitTopUpRequest = viewModel::submitTopUpRequest,
                        onSwitchToPassenger = { viewModel.switchRole(AppRole.PASSENGER) },
                        onOpenWallet = { driverTab = 1 },
                        onLoadDriverPhoto = viewModel::loadDriverPhoto,
                        onRegisterDriver = { name, phone, cat, model, year, plate, cnic, license, licenseExpiryDate, dateOfBirth, serviceType, city, documents, onResult ->
                            viewModel.registerDriver(
                                name = name,
                                phone = phone,
                                category = cat,
                                model = model,
                                year = year,
                                plate = plate,
                                cnicNumber = cnic,
                                licenseNumber = license,
                                licenseExpiryDate = licenseExpiryDate,
                                dateOfBirth = dateOfBirth,
                                serviceType = serviceType,
                                verificationDocuments = documents,
                                autoApproveIfAdmin = false,
                                city = city,
                                onResult = onResult
                            )
                        },
                        onSendMessage = { rideId, driver, text ->
                            viewModel.sendRideMessage(rideId, "DRIVER", driver.name, text)
                        },
                        onShowAlertBanner = viewModel::showAlertBanner,
                        modifier = Modifier.padding(innerPadding)
                    )

                    AppRole.ADMIN -> AdminScreen(
                        strings = strings,
                        rides = allRides,
                        drivers = drivers,
                        users = allUsers,
                        isSuperAdmin = isSuperAdmin,
                        topUpRequests = topUpRequests,
                        commissionPercent = config.commissionPercent,
                        baseFaresPkr = mapOf(
                            "ECONOMY_CAR" to config.economyBaseFarePkr,
                            "ECONOMY" to config.miniBaseFarePkr,
                            "AC_RIDE" to config.acRideBaseFarePkr,
                            "CITY_TO_CITY" to config.cityToCityBaseFarePkr,
                            "RICKSHAW" to config.rickshawBaseFarePkr,
                            "MOTO" to config.motoBaseFarePkr
                        ),
                        onUpdateCommission = viewModel::updateCommissionRate,
                        onUpdateBaseFare = viewModel::updateBaseFare,
                        onApproveDriver = viewModel::approveDriver,
                        onToggleBlockDriver = viewModel::toggleBlockDriver,
                        onToggleBlockUser = viewModel::toggleBlockUser,
                        onSetUserRole = viewModel::updateUserRole,
                        onReviewTopUp = viewModel::reviewTopUpRequest,
                        onLoadDriverPrivateInfo = viewModel::loadDriverPrivateInfo,
                        onAddDriver = { name, phone, cat, model, year, plate, cnic, license, city, documents ->
                            viewModel.registerDriver(
                                name = name,
                                phone = phone,
                                category = cat,
                                model = model,
                                year = year,
                                plate = plate,
                                cnicNumber = cnic,
                                licenseNumber = license,
                                verificationDocuments = documents,
                                autoApproveIfAdmin = true,
                                city = city
                            )
                        },
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }

            // Top floating in-app alert banner (new ride / new bid / driver arrived)
            AnimatedVisibility(
                visible = alertBanner != null,
                enter = fadeIn(tween(180)) + slideInVertically(tween(220)) { -it },
                exit = fadeOut(tween(160)),
                modifier = Modifier.align(Alignment.TopCenter)
            ) {
                val banner = alertBanner
                if (banner != null) {
                    val accentColor = when (banner.kind) {
                        "ARRIVED" -> com.example.ui.theme.SafarEmeraldVibrant
                        "BID" -> Color(0xFF0284C7)
                        "RIDE" -> Color(0xFF15803D)
                        else -> Color(0xFF111827)
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                    Surface(
                        onClick = viewModel::dismissAlertBanner,
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
                        color = accentColor,
                        shadowElevation = 10.dp,
                        modifier = Modifier.fillMaxWidth().testTag("in_app_alert_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                tint = SafarLime,
                                modifier = Modifier.size(22.dp)
                            )
                            androidx.compose.foundation.layout.Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = banner.title,
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.sp
                                )
                                Text(
                                    text = banner.subtitle,
                                    color = Color.White.copy(alpha = 0.92f),
                                    fontSize = 11.5.sp,
                                    maxLines = 2
                                )
                            }
                        }
                    }
                }
            }
        }
        }
    }
}
