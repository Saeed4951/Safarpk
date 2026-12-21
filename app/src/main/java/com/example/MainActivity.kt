package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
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
import com.example.ui.components.SafarTopHeader
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DriverScreen
import com.example.ui.screens.PassengerScreen
import com.example.ui.util.rememberIsNetworkConnected
import com.example.ui.theme.SafarLime
import com.example.ui.theme.SafarLimeInk
import com.example.ui.theme.SafarPKTheme
import com.example.ui.theme.SafarRed
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private const val ADMIN_EMAIL = "saeedlkurram@gmail.com"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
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
    var authLanguage by rememberSaveable { mutableStateOf("en") }
    var selectedRoleAfterAuth by rememberSaveable { mutableStateOf(AppRole.PASSENGER) }
    var phoneAfterAuth by rememberSaveable { mutableStateOf("") }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose {
            Firebase.auth.removeAuthStateListener(listener)
        }
    }

    LaunchedEffect(Unit) {
        if (Firebase.auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                scope = scope,
                onAuthSuccess = { currentUser = Firebase.auth.currentUser },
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
                        onAuthenticated = { phone, role ->
                            phoneAfterAuth = phone
                            selectedRoleAfterAuth = role
                            currentUser = Firebase.auth.currentUser
                        }
                    )
                }
            }
        }
    } else {
        val uid = user.uid
        val isAdminUser = user.email.equals(ADMIN_EMAIL, ignoreCase = true) && user.isEmailVerified
        key(uid) {
            AuthenticatedSafarApp(
                currentUserId = uid,
                displayName = user.displayName ?: user.email?.substringBefore("@") ?: "SafarPK User",
                email = user.email.orEmpty(),
                isAdmin = isAdminUser,
                initialRole = selectedRoleAfterAuth,
                initialPhone = phoneAfterAuth,
                onSignOut = {
                    signOutFromGoogle(
                        credentialManager = credentialManager,
                        scope = scope,
                        onSignOutComplete = {
                            currentUser = null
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
    isAdmin: Boolean,
    initialRole: AppRole,
    initialPhone: String,
    onSignOut: () -> Unit
) {
    val viewModel: SafarViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                SafarViewModel(
                    repository = FirestoreSafarRepository(db),
                    currentUserId = currentUserId,
                    displayName = displayName,
                    email = email,
                    isAdmin = isAdmin,
                    initialRole = initialRole,
                    initialPhone = initialPhone
                )
            }
        }
    )

    val config by viewModel.config.collectAsStateWithLifecycle()
    val session by viewModel.session.collectAsStateWithLifecycle()
    val draft by viewModel.draft.collectAsStateWithLifecycle()
    val drivers by viewModel.drivers.collectAsStateWithLifecycle()
    val allRides by viewModel.allRides.collectAsStateWithLifecycle()
    val openRides by viewModel.openRides.collectAsStateWithLifecycle()
    val allBids by viewModel.allBids.collectAsStateWithLifecycle()
    val transactions by viewModel.allTransactions.collectAsStateWithLifecycle()
    val allMessages by viewModel.allMessages.collectAsStateWithLifecycle()
    val topUpRequests by viewModel.topUpRequests.collectAsStateWithLifecycle()
    val isUserBlocked by viewModel.isCurrentUserBlocked.collectAsStateWithLifecycle()
    val allUsers by viewModel.allUsers.collectAsStateWithLifecycle()
    val syncError by viewModel.syncError.collectAsStateWithLifecycle()
    val isNetworkConnected by rememberIsNetworkConnected()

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

    SafarPKTheme(isUrdu = isUrdu, darkTheme = darkTheme) {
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
                            onRoleSelected = viewModel::switchRole,
                            onToggleLanguage = viewModel::toggleLanguage,
                            darkTheme = darkTheme,
                            onToggleDarkTheme = viewModel::toggleDarkMode,
                            onLogout = onSignOut
                        )
                        AnimatedVisibility(visible = !isNetworkConnected) {
                            Surface(
                                color = Color(0xFF92400E),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.WifiOff,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = if (isUrdu) "انٹرنیٹ سگنل کمزور ہے • دوبارہ رابطہ ہو رہا ہے..." else "Weak 3G/4G • Reconnecting...",
                                            color = Color.White,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    LinearProgressIndicator(
                                        modifier = Modifier.fillMaxWidth(),
                                        color = SafarLime,
                                        trackColor = Color(0xFF78350F)
                                    )
                                }
                            }
                        }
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
                        allBids = allBids,
                        allMessages = allMessages,
                        activeTab = pTab,
                        onSetCityToCity = viewModel::setCityToCityMode,
                        onSetPickup = viewModel::setPickup,
                        onSetDropoff = viewModel::setDropoff,
                        onSwapLocations = viewModel::swapLocations,
                        onSetCityRoute = viewModel::setCityRoute,
                        onSelectCategory = viewModel::selectVehicleCategory,
                        onAdjustFare = viewModel::adjustOfferedFare,
                        onSetFare = viewModel::setOfferedFare,
                        onSetPayment = viewModel::setPaymentMethod,
                        onSetNote = viewModel::setNote,
                        onApplyPromo = viewModel::applyPromoCode,
                        onClearPromo = viewModel::clearPromoCode,
                        onRequestRide = viewModel::requestRide,
                        onAcceptBid = viewModel::acceptBid,
                        onDeclineBid = viewModel::declineBid,
                        onCancelRide = viewModel::cancelRide,
                        onCompleteRide = { id -> viewModel.advanceRide(id, RideStatus.COMPLETED) },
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
                        onRoleSelected = viewModel::switchRole,
                        onToggleLanguage = viewModel::toggleLanguage,
                        onToggleDarkTheme = viewModel::toggleDarkMode,
                        onLogout = onSignOut,
                        modifier = Modifier.padding(innerPadding)
                    )

                    AppRole.DRIVER -> DriverScreen(
                        strings = strings,
                        drivers = drivers,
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
                        onSelectDriver = viewModel::selectActiveDriver,
                        onToggleOnline = viewModel::toggleDriverOnline,
                        onAcceptOfferedFare = viewModel::driverAcceptOfferedFare,
                        onSendCounterOffer = viewModel::driverSendCounterOffer,
                        onAdvanceRide = viewModel::advanceRide,
                        onRatePassenger = viewModel::rateCompletedRideAsDriver,
                        onSubmitTopUpRequest = viewModel::submitTopUpRequest,
                        onRegisterDriver = { name, phone, cat, model, year, plate, cnic, license ->
                            viewModel.registerDriver(
                                name = name,
                                phone = phone,
                                category = cat,
                                model = model,
                                year = year,
                                plate = plate,
                                cnicNumber = cnic,
                                licenseNumber = license,
                                autoApproveIfAdmin = false
                            )
                        },
                        onSendMessage = { rideId, driver, text ->
                            viewModel.sendRideMessage(rideId, "DRIVER", driver.name, text)
                        },
                        modifier = Modifier.padding(innerPadding)
                    )

                    AppRole.ADMIN -> AdminScreen(
                        strings = strings,
                        rides = allRides,
                        drivers = drivers,
                        users = allUsers,
                        topUpRequests = topUpRequests,
                        commissionPercent = config.commissionPercent,
                        onUpdateCommission = viewModel::updateCommissionRate,
                        onApproveDriver = viewModel::approveDriver,
                        onToggleBlockDriver = viewModel::toggleBlockDriver,
                        onToggleBlockUser = viewModel::toggleBlockUser,
                        onReviewTopUp = viewModel::reviewTopUpRequest,
                        onLoadDriverPrivateInfo = viewModel::loadDriverPrivateInfo,
                        onAddDriver = { name, phone, cat, model, year, plate, cnic, license ->
                            viewModel.registerDriver(
                                name = name,
                                phone = phone,
                                category = cat,
                                model = model,
                                year = year,
                                plate = plate,
                                cnicNumber = cnic,
                                licenseNumber = license,
                                autoApproveIfAdmin = true
                            )
                        },
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}
