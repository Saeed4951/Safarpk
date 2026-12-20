package com.example.ui.screens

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
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Warning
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.db.BidEntity
import com.example.data.db.DriverEntity
import com.example.data.db.RideMessageEntity
import com.example.data.db.RideRequestEntity
import com.example.data.db.WalletTransactionEntity
import com.example.localization.AppStrings
import com.example.model.RideStatus
import com.example.model.VehicleCategory
import com.example.ui.components.DriverAvatar
import com.example.ui.components.RatingChip
import com.example.ui.components.RideChatBottomSheet
import com.example.ui.components.VehicleIllustration
import com.example.ui.components.WhatsAppGreen
import com.example.ui.components.openPhoneDialer
import com.example.ui.components.openWhatsAppChat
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
fun DriverScreen(
    strings: AppStrings,
    drivers: List<DriverEntity>,
    activeDriverId: Long,
    openRides: List<RideRequestEntity>,
    allRides: List<RideRequestEntity>,
    allBids: List<BidEntity>,
    allMessages: List<RideMessageEntity>,
    transactions: List<WalletTransactionEntity>,
    commissionPercent: Int,
    activeTab: Int, // 0 = Requests, 1 = Wallet
    onSelectDriver: (Long) -> Unit,
    onToggleOnline: (DriverEntity, Boolean) -> Unit,
    onAcceptOfferedFare: (RideRequestEntity, DriverEntity) -> Unit,
    onSendCounterOffer: (RideRequestEntity, DriverEntity, Int) -> Unit,
    onAdvanceRide: (Long, RideStatus) -> Unit,
    onTopUpWallet: (Long, Int, String) -> Unit,
    onSendMessage: (Long, DriverEntity, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeDriver = drivers.firstOrNull { it.id == activeDriverId } ?: drivers.firstOrNull()
    if (activeDriver == null) return

    var counterRide by remember { mutableStateOf<RideRequestEntity?>(null) }
    var counterAmount by remember { mutableIntStateOf(0) }
    var showTopUpSheet by remember { mutableStateOf(false) }
    var chatRide by remember { mutableStateOf<RideRequestEntity?>(null) }
    var requestFilter by remember { mutableStateOf("ALL") } // "ALL", "MY_VEHICLE", "INTERCITY"

    val myTransactions = remember(transactions, activeDriver.id) {
        transactions.filter { it.driverId == activeDriver.id }
    }

    if (activeTab == 1) {
        DriverWalletTab(
            strings = strings,
            driver = activeDriver,
            commissionPercent = commissionPercent,
            transactions = myTransactions,
            onOpenTopUp = { showTopUpSheet = true },
            modifier = modifier
        )
    } else {
        val assignedTrip = allRides.firstOrNull {
            it.acceptedDriverId == activeDriver.id &&
                (it.status == RideStatus.ACCEPTED.name ||
                    it.status == RideStatus.ARRIVED.name ||
                    it.status == RideStatus.IN_PROGRESS.name)
        }
        val displayedOpenRides = remember(openRides, requestFilter, activeDriver.vehicleCategory) {
            when (requestFilter) {
                "MY_VEHICLE" -> openRides.filter { it.vehicleCategory == activeDriver.vehicleCategory }
                "INTERCITY" -> openRides.filter { it.isCityToCity }
                else -> openRides
            }
        }

        LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Switch active driver profile (easy demo testing for approved/pending/blocked)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = strings.activeDriverAccount,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        drivers.forEach { d ->
                            val selected = d.id == activeDriver.id
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .border(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) SafarEmeraldVibrant else MaterialTheme.colorScheme.outline,
                                        shape = RoundedCornerShape(50)
                                    )
                                    .clickable { onSelectDriver(d.id) },
                                color = if (selected) SafarEmerald else MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(50)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(
                                                when {
                                                    d.isBlocked -> SafarRed
                                                    !d.isApproved -> SafarAmber
                                                    d.isOnline -> SafarLime
                                                    else -> Color.Gray
                                                }
                                            )
                                    )
                                    Text(
                                        text = d.name.substringBefore(" "),
                                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                }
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
                                borderColor = if (activeDriver.isOnline) SafarLime else MaterialTheme.colorScheme.outline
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
                                    text = "${activeDriver.vehicleModel} • ${activeDriver.vehicleYear}",
                                    color = if (activeDriver.isOnline && !activeDriver.isBlocked) Color.White.copy(alpha = 0.90f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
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
                                VehicleIllustration(
                                    category = VehicleCategory.fromId(activeDriver.vehicleCategory),
                                    width = 104.dp,
                                    height = 62.dp,
                                    cornerRadius = 10.dp
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = activeDriver.vehicleModel,
                                        color = if (activeDriver.isOnline && !activeDriver.isBlocked) Color.White else MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 13.sp
                                    )
                                    Spacer(Modifier.height(3.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Surface(shape = RoundedCornerShape(6.dp), color = SafarLime) {
                                            Text(
                                                text = "${activeDriver.vehicleYear}",
                                                color = SafarLimeInk,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                        Text(
                                            text = activeDriver.vehiclePlate,
                                            color = if (activeDriver.isOnline && !activeDriver.isBlocked) Color.White.copy(alpha = 0.9f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp
                                        )
                                    }
                                }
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
                            AlertBanner(
                                text = strings.driverPendingAlert,
                                icon = Icons.Rounded.Warning,
                                containerColor = SafarAmber.copy(alpha = 0.18f),
                                contentColor = Color(0xFF92400E)
                            )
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
                        commissionPercent = commissionPercent,
                        messageCount = chatCount,
                        strings = strings,
                        onOpenChat = { chatRide = assignedTrip },
                        onAdvance = { status -> onAdvanceRide(assignedTrip.id, status) }
                    )
                }
            }

            // Live Incoming Ride Requests Header + Filter Chips
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${strings.incomingRequestsTitle} (${displayedOpenRides.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Surface(shape = RoundedCornerShape(50), color = SafarLime.copy(alpha = 0.35f)) {
                            Text(
                                text = "${strings.commissionWord}: $commissionPercent%",
                                color = SafarLimeInk,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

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
                }
            }

            if (displayedOpenRides.isEmpty()) {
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
            } else {
                items(displayedOpenRides, key = { it.id }) { ride ->
                    val existingBid = allBids.firstOrNull { it.rideId == ride.id && it.driverId == activeDriver.id }
                    IncomingRideRequestCard(
                        ride = ride,
                        driver = activeDriver,
                        commissionPercent = commissionPercent,
                        existingBid = existingBid,
                        strings = strings,
                        onAcceptDirect = { onAcceptOfferedFare(ride, activeDriver) },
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
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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

    // Wallet Top-Up Bottom Sheet
    if (showTopUpSheet) {
        ModalBottomSheet(onDismissRequest = { showTopUpSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(strings.topUpWallet, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                Text(strings.addAmountPrompt, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf(500, 1000, 2000).forEach { amt ->
                        Button(
                            onClick = {
                                onTopUpWallet(activeDriver.id, amt, "Easypaisa")
                                showTopUpSheet = false
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = SafarEmerald)
                        ) {
                            Text("+Rs $amt", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
                OutlinedButton(
                    onClick = {
                        onTopUpWallet(activeDriver.id, 1500, "JazzCash")
                        showTopUpSheet = false
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("JazzCash +Rs 1500", fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(20.dp))
            }
        }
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
            onDismiss = { chatRide = null }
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
    commissionPercent: Int,
    messageCount: Int,
    strings: AppStrings,
    onOpenChat: () -> Unit,
    onAdvance: (RideStatus) -> Unit
) {
    val fare = ride.acceptedFarePkr ?: ride.offeredFarePkr
    val comm = ((fare * commissionPercent) / 100.0).toInt()
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var copiedPhone by remember { mutableStateOf(false) }
    var showDriverSos by remember { mutableStateOf(false) }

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
            Text(
                text = "${strings.passengerLabel}: ${ride.passengerName} • ${strings.commissionWord}: -${strings.pkrPrefix} $comm ($commissionPercent%)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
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
                            contentDescription = strings.callDriver,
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

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onOpenChat,
                    modifier = Modifier.testTag("open_driver_chat"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.ChatBubbleOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (messageCount > 0) "${strings.chatTitle.substringBefore(" ")} ($messageCount)" else strings.messageDriver, fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = { showDriverSos = true },
                    modifier = Modifier.testTag("driver_sos_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = SafarRed)
                ) {
                    Icon(Icons.Rounded.Shield, contentDescription = strings.safetySosBtn, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(3.dp))
                    Text(strings.safetySosBtn, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                }
                when (ride.status) {
                    RideStatus.ACCEPTED.name -> Button(
                        onClick = { onAdvance(RideStatus.ARRIVED) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SafarEmerald)
                    ) { Text(strings.markArrived, fontWeight = FontWeight.Bold, fontSize = 12.sp) }

                    RideStatus.ARRIVED.name -> Button(
                        onClick = { onAdvance(RideStatus.IN_PROGRESS) },
                        modifier = Modifier.weight(1f),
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
        }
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
private fun IncomingRideRequestCard(
    ride: RideRequestEntity,
    driver: DriverEntity,
    commissionPercent: Int,
    existingBid: BidEntity?,
    strings: AppStrings,
    onAcceptDirect: () -> Unit,
    onOpenCounter: () -> Unit
) {
    val canAct = driver.isApproved && !driver.isBlocked
    val comm = ((ride.offeredFarePkr * commissionPercent) / 100.0).toInt()
    val category = VehicleCategory.fromId(ride.vehicleCategory)

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 2.dp
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                VehicleIllustration(category = category, width = 70.dp, height = 40.dp)
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (strings.isUrdu) category.nameUr else category.nameEn,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp
                        )
                        if (ride.isCityToCity) {
                            Surface(shape = RoundedCornerShape(6.dp), color = SafarLime) {
                                Text(
                                    strings.cityToCityBadge,
                                    color = SafarLimeInk,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = "${ride.passengerName} • ${ride.paymentMethod} • ${ride.distanceKm} ${strings.kmUnit}",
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
                    Text(
                        text = "-${strings.pkrPrefix} $comm ${strings.commissionWord}",
                        fontSize = 10.sp,
                        color = SafarRed
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                    Text(
                        text = if (strings.isUrdu) "پک اپ: ${ride.pickupAreaUr}" else "From: ${ride.pickupArea}",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    )
                    Text(
                        text = if (strings.isUrdu) "منزل: ${ride.dropoffAreaUr}" else "To: ${ride.dropoffArea}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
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

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onOpenCounter,
                    enabled = canAct,
                    modifier = Modifier.weight(1f).testTag("driver_counter_btn_${ride.id}"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(strings.counterOfferBtn, fontWeight = FontWeight.Bold, fontSize = 12.sp)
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
                    Text(strings.acceptFareBtn, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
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
                                text = "${strings.commissionRateLabel}: $commissionPercent%",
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
                            Text(strings.totalCommissionPaid, color = Color.White.copy(alpha = 0.7f), fontSize = 11.sp)
                            Text(
                                text = "${strings.pkrPrefix} ${driver.totalCommissionPaidPkr}",
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(strings.tripsWord, color = Color.White.copy(alpha = 0.7f), fontSize = 11.sp)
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
