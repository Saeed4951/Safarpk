package com.example.ui.screens

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.db.DriverEntity
import com.example.data.db.RideRequestEntity
import com.example.data.firebase.DriverPrivateInfo
import com.example.data.firebase.DriverVerificationDocuments
import com.example.data.firebase.UserProfileDoc
import com.example.data.firebase.WalletTopUpRequest
import com.example.localization.AppStrings
import com.example.model.PakistanData
import com.example.model.PeshawarData
import com.example.model.RideStatus
import com.example.model.VehicleCategory
import com.example.model.normalizePkPhoneLocal
import com.example.ui.components.DriverAvatar
import com.example.ui.components.RatingChip
import com.example.ui.components.VehicleCategoryIconBadge
import com.example.ui.theme.SafarAmber
import com.example.ui.theme.SafarEmerald
import com.example.ui.theme.SafarEmeraldVibrant
import com.example.ui.theme.SafarLime
import com.example.ui.theme.SafarLimeInk
import com.example.ui.theme.SafarRed
import java.util.Calendar
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminScreen(
    strings: AppStrings,
    rides: List<RideRequestEntity>,
    drivers: List<DriverEntity>,
    users: List<UserProfileDoc> = emptyList(),
    isSuperAdmin: Boolean = false,
    topUpRequests: List<WalletTopUpRequest>,
    commissionPercent: Int,
    baseFaresPkr: Map<String, Int> = emptyMap(),
    onUpdateCommission: (Int) -> Unit,
    onUpdateBaseFare: (String, Int) -> Unit = { _, _ -> },
    onApproveDriver: (Long) -> Unit,
    onToggleBlockDriver: (DriverEntity) -> Unit,
    onToggleBlockUser: (UserProfileDoc) -> Unit = {},
    onSetUserRole: (UserProfileDoc, String) -> Unit = { _, _ -> },
    onReviewTopUp: (WalletTopUpRequest, Boolean) -> Unit,
    onLoadDriverPrivateInfo: suspend (Long) -> DriverPrivateInfo?,
    onAddDriver: (name: String, phone: String, category: VehicleCategory, model: String, year: Int, plate: String, cnic: String, license: String, city: String, documents: DriverVerificationDocuments) -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    var sliderValue by remember(commissionPercent) { mutableFloatStateOf(commissionPercent.toFloat()) }
    var selectedCityFilter by remember { mutableStateOf("ALL") }
    var rideFilter by remember { mutableStateOf("ALL") }
    var searchQuery by remember { mutableStateOf("") }
    var driverFilter by remember { mutableStateOf("ALL") }
    var driverSearchQuery by remember { mutableStateOf("") }
    var fareInputs by remember(baseFaresPkr) {
        mutableStateOf(baseFaresPkr.mapValues { it.value.toString() })
    }
    var showAddDriverSheet by remember { mutableStateOf(false) }
    var previewProofRequest by remember { mutableStateOf<WalletTopUpRequest?>(null) }
    var reportCopied by remember { mutableStateOf(false) }
    val clipboard = LocalClipboardManager.current

    val activeRidesCount = rides.count {
        it.status == RideStatus.OPEN.name ||
            it.status == RideStatus.ACCEPTED.name ||
            it.status == RideStatus.ARRIVED.name ||
            it.status == RideStatus.IN_PROGRESS.name
    }
    val completedCount = rides.count { it.status == RideStatus.COMPLETED.name }
    val totalRevenue = rides.filter { it.status == RideStatus.COMPLETED.name }.sumOf { it.commissionPkr }
    val onlineDriversCount = drivers.count { it.isOnline && it.isApproved && !it.isBlocked }

    val filteredRides = remember(rides, rideFilter, searchQuery, selectedCityFilter) {
        val byCity = if (selectedCityFilter == "ALL") rides else rides.filter {
            it.city.ifBlank { "Peshawar" }.equals(selectedCityFilter, ignoreCase = true)
        }
        val byStatus = when (rideFilter) {
            "OPEN" -> byCity.filter { it.status == RideStatus.OPEN.name }
            "ACTIVE" -> byCity.filter {
                it.status == RideStatus.ACCEPTED.name ||
                    it.status == RideStatus.ARRIVED.name ||
                    it.status == RideStatus.IN_PROGRESS.name
            }
            "DONE" -> byCity.filter { it.status == RideStatus.COMPLETED.name }
            else -> byCity
        }
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) byStatus
        else byStatus.filter {
            it.pickupArea.lowercase().contains(q) ||
                it.dropoffArea.lowercase().contains(q) ||
                it.pickupAreaUr.contains(q) ||
                it.dropoffAreaUr.contains(q) ||
                it.city.lowercase().contains(q) ||
                it.passengerName.lowercase().contains(q) ||
                (it.acceptedDriverName?.lowercase()?.contains(q) == true)
        }
    }

    val filteredDrivers = remember(drivers, driverFilter, driverSearchQuery, selectedCityFilter) {
        val byCity = if (selectedCityFilter == "ALL") drivers else drivers.filter {
            it.city.ifBlank { "Peshawar" }.equals(selectedCityFilter, ignoreCase = true)
        }
        val byStatus = when (driverFilter) {
            "ONLINE" -> byCity.filter { it.isOnline && it.isApproved && !it.isBlocked }
            "PENDING" -> byCity.filter { !it.isApproved && !it.isBlocked }
            "BLOCKED" -> byCity.filter { it.isBlocked }
            else -> byCity
        }
        val q = driverSearchQuery.trim().lowercase()
        if (q.isEmpty()) byStatus
        else byStatus.filter {
            it.name.lowercase().contains(q) ||
                it.vehicleModel.lowercase().contains(q) ||
                it.vehiclePlate.lowercase().contains(q) ||
                it.city.lowercase().contains(q)
        }
    }

    val pendingTopUps = remember(topUpRequests, selectedCityFilter) {
        topUpRequests.filter { req ->
            req.status == "PENDING" && (
                selectedCityFilter == "ALL" ||
                    req.driverCity.ifBlank { "Peshawar" }.equals(selectedCityFilter, ignoreCase = true)
                )
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.adminTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                    if (isSuperAdmin) OutlinedButton(
                        onClick = {
                            val approvedCount = drivers.count { it.isApproved && !it.isBlocked }
                            val report = buildString {
                                appendLine("DrivoPK Admin Report")
                                appendLine("Active Rides: $activeRidesCount")
                                appendLine("Completed Rides: $completedCount")
                                appendLine("Total Commission: Rs $totalRevenue ($commissionPercent%)")
                                appendLine("Online Drivers: $onlineDriversCount / ${drivers.size} (Approved: $approvedCount)")
                            }
                            clipboard.setText(AnnotatedString(report))
                            reportCopied = true
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("admin_copy_report_button")
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(strings.copyReportBtn, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
                if (reportCopied) {
                    Text(
                        text = strings.reportCopiedMsg,
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // KPI Executive Grid
        item {
            if (!isSuperAdmin) return@item
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AdminKpiCard(
                        label = strings.kpiActiveRides,
                        value = "$activeRidesCount",
                        icon = Icons.Rounded.DirectionsCar,
                        accent = SafarEmeraldVibrant,
                        modifier = Modifier.weight(1f)
                    )
                    AdminKpiCard(
                        label = strings.kpiRevenue,
                        value = "${strings.pkrPrefix} $totalRevenue",
                        icon = Icons.Rounded.MonetizationOn,
                        accent = SafarAmber,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AdminKpiCard(
                        label = strings.kpiCompleted,
                        value = "$completedCount",
                        icon = Icons.Rounded.TaskAlt,
                        accent = SafarEmerald,
                        modifier = Modifier.weight(1f)
                    )
                    AdminKpiCard(
                        label = strings.kpiOnlineDrivers,
                        value = "$onlineDriversCount/${drivers.size}",
                        icon = Icons.Rounded.CheckCircle,
                        accent = SafarEmeraldVibrant,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // All-Pakistan City-Wise Filter Bar (applies to Rides, Pending Top-Ups & Drivers)
        item {
            if (!isSuperAdmin) return@item
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 1.dp
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.LocationCity, contentDescription = null, tint = SafarEmeraldVibrant, modifier = Modifier.size(18.dp))
                        Text(
                            text = if (strings.isUrdu) "شہر کے لحاظ سے فلٹر (آل پاکستان)" else "Filter by City (All Pakistan)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = selectedCityFilter == "ALL",
                            onClick = { selectedCityFilter = "ALL" },
                            label = {
                                Text(
                                    text = if (strings.isUrdu) "تمام شہر" else "All Cities",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SafarEmerald,
                                selectedLabelColor = SafarLime
                            ),
                            modifier = Modifier.testTag("admin_city_filter_all")
                        )
                        PakistanData.majorCityHubs.forEach { hub ->
                            FilterChip(
                                selected = selectedCityFilter.equals(hub.nameEn, ignoreCase = true),
                                onClick = { selectedCityFilter = hub.nameEn },
                                label = {
                                    Text(
                                        text = if (strings.isUrdu) hub.nameUr else hub.nameEn,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = SafarEmerald,
                                    selectedLabelColor = SafarLime
                                ),
                                modifier = Modifier.testTag("admin_city_filter_${hub.id}")
                            )
                        }
                    }
                }
            }
        }

        // Fleet Breakdown Card (real photo + driver count per category)
        item {
            if (!isSuperAdmin) return@item
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 2.dp
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = strings.fleetBreakdownTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        VehicleCategory.primaryCategories.forEach { cat ->
                            val totalInCat = drivers.count { cat.matchesCategoryId(it.vehicleCategory) }
                            val onlineInCat = drivers.count {
                                cat.matchesCategoryId(it.vehicleCategory) && it.isOnline && it.isApproved && !it.isBlocked
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                modifier = Modifier.width(114.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    VehicleCategoryIconBadge(
                                        category = cat,
                                        size = 46.dp
                                    )
                                    Text(
                                        text = if (strings.isUrdu) cat.nameUr else cat.nameEn,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        maxLines = 1
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (onlineInCat > 0) SafarLime else MaterialTheme.colorScheme.outlineVariant
                                    ) {
                                        Text(
                                            text = "$onlineInCat/$totalInCat",
                                            color = if (onlineInCat > 0) SafarLimeInk else MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 10.sp,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Live Commission % Adjuster
        item {
            if (!isSuperAdmin) return@item
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 2.dp
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.Percent, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(strings.commissionControlTitle, fontWeight = FontWeight.ExtraBold)
                        }
                        Surface(shape = RoundedCornerShape(10.dp), color = SafarLime) {
                            Text(
                                text = "${sliderValue.roundToInt()}%",
                                color = SafarLimeInk,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Text(
                        text = strings.commissionDesc,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Slider(
                        value = sliderValue,
                        onValueChange = { sliderValue = it },
                        valueRange = 2f..25f,
                        steps = 22,
                        colors = SliderDefaults.colors(
                            thumbColor = SafarEmerald,
                            activeTrackColor = SafarEmeraldVibrant
                        ),
                        modifier = Modifier.testTag("commission_slider")
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(5, 8, 10, 12, 15, 20).forEach { preset ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (sliderValue.roundToInt() == preset) SafarEmerald else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    sliderValue = preset.toFloat()
                                    onUpdateCommission(preset)
                                }
                            ) {
                                Box(modifier = Modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "$preset%",
                                        color = if (sliderValue.roundToInt() == preset) SafarLime else MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }

                    Button(
                        onClick = { onUpdateCommission(sliderValue.roundToInt()) },
                        modifier = Modifier.fillMaxWidth().testTag("save_commission_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SafarEmerald)
                    ) {
                        Text(strings.applyCommission, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Live Rides Monitor
        item {
            if (!isSuperAdmin) return@item
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 2.dp
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (strings.isUrdu) "بنیادی کرایوں کا کنٹرول" else "Base Fare Controls",
                        fontWeight = FontWeight.ExtraBold,
                        style = MaterialTheme.typography.titleMedium
                    )
                    listOf(
                        "ECONOMY_CAR" to "Economy",
                        "ECONOMY" to "Mini",
                        "AC_RIDE" to "AC Ride",
                        "CITY_TO_CITY" to "City to City",
                        "RICKSHAW" to "Rickshaw",
                        "MOTO" to "Moto"
                    ).forEach { (category, label) ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(label, modifier = Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                            OutlinedTextField(
                                value = fareInputs[category].orEmpty(),
                                onValueChange = { value ->
                                    if (value.length <= 6 && value.all(Char::isDigit)) {
                                        fareInputs = fareInputs + (category to value)
                                    }
                                },
                                label = { Text("PKR") },
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("admin_base_fare_$category")
                            )
                            Button(
                                onClick = {
                                    fareInputs[category]?.toIntOrNull()?.let { onUpdateBaseFare(category, it) }
                                },
                                enabled = !fareInputs[category].isNullOrBlank(),
                                modifier = Modifier.testTag("save_base_fare_$category")
                            ) { Text(if (strings.isUrdu) "محفوظ" else "Save") }
                        }
                    }
                }
            }
        }

        // Live Rides Monitor
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(strings.activeRidesMonitor, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(strings.searchRidesHint, fontSize = 13.sp) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("admin_ride_search")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val filters = listOf(
                        "ALL" to strings.filterAll,
                        "OPEN" to strings.filterOpen,
                        "ACTIVE" to strings.filterActive,
                        "DONE" to strings.filterDone
                    )
                    filters.forEach { (key, label) ->
                        FilterChip(
                            selected = rideFilter == key,
                            onClick = { rideFilter = key },
                            label = { Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SafarEmerald,
                                selectedLabelColor = SafarLime
                            )
                        )
                    }
                }
            }
        }

        items(filteredRides, key = { "ride_${it.id}" }) { ride ->
            val fare = ride.acceptedFarePkr ?: ride.offeredFarePkr
            val estComm = if (ride.status == RideStatus.COMPLETED.name) {
                ride.commissionPkr
            } else if (ride.commissionPkr > 0) {
                ride.commissionPkr
            } else {
                val pct = if (ride.isCityToCity) PeshawarData.CITY_TO_CITY_COMMISSION_PERCENT else PeshawarData.INTRACITY_COMMISSION_PERCENT
                ((fare * pct) / 100.0).toInt()
            }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 1.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    VehicleCategoryIconBadge(
                        category = VehicleCategory.fromId(ride.vehicleCategory),
                        size = 42.dp
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (strings.isUrdu) "${ride.pickupAreaUr} ← ${ride.dropoffAreaUr}"
                            else "${ride.pickupArea} → ${ride.dropoffArea}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                        Text(
                            text = "${ride.city.ifBlank { "Peshawar" }} • ${ride.passengerName} • ${ride.acceptedDriverName ?: "Waiting"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("${strings.pkrPrefix} $fare", fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                        if (isSuperAdmin) {
                            Text("${strings.commissionWord}: $estComm", fontSize = 10.sp, color = SafarAmber, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        if (isSuperAdmin && pendingTopUps.isNotEmpty()) {
            item {
                Text(
                    text = if (strings.isUrdu) "زیر التواء والیٹ ٹاپ اپ (${pendingTopUps.size})" else "Pending Wallet Top-Ups (${pendingTopUps.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = SafarAmber
                )
            }
            items(pendingTopUps, key = { "admin_topup_${it.docId}" }) { req ->
                val methodLabel = if (req.method == "JAZZCASH") "JazzCash" else "EasyPaisa"
                val proofBitmap = remember(req.proofImageBase64) { decodeProofBase64(req.proofImageBase64) }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(req.driverName, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                                Text(
                                    text = "${req.driverCity.ifBlank { "Peshawar" }} • $methodLabel • TID: ${req.referenceTid}",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "${strings.pkrPrefix} ${req.amountPkr}",
                                fontWeight = FontWeight.ExtraBold,
                                color = SafarEmeraldVibrant,
                                fontSize = 16.sp
                            )
                        }
                        if (proofBitmap != null) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                                    .clickable { previewProofRequest = req }
                                    .padding(8.dp)
                                    .testTag("inspect_topup_proof_${req.docId}"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Image(
                                    bitmap = proofBitmap,
                                    contentDescription = "Payment screenshot proof",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Rounded.ReceiptLong, contentDescription = null, tint = SafarEmeraldVibrant, modifier = Modifier.size(16.dp))
                                        Text(
                                            text = if (strings.isUrdu) "رسید کا اسکرین شاٹ منسلک" else "Screenshot proof attached",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp
                                        )
                                    }
                                    Text(
                                        text = if (strings.isUrdu) "بڑی تصویر دیکھنے کے لیے ٹیپ کریں" else "Tap to inspect full receipt",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { onReviewTopUp(req, false) },
                                modifier = Modifier.weight(1f).height(48.dp).testTag("reject_topup_${req.docId}"),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = SafarRed)
                            ) {
                                Text(if (strings.isUrdu) "مسترد" else "Reject", fontWeight = FontWeight.Bold)
                            }
                            if (isSuperAdmin) Button(
                                onClick = { onReviewTopUp(req, true) },
                                modifier = Modifier.weight(1.2f).height(48.dp).testTag("approve_topup_${req.docId}"),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = SafarLime, contentColor = SafarLimeInk)
                            ) {
                                Text(if (strings.isUrdu) "منظور کریں" else "Approve & Credit", fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }
            }
        }

        // Driver Management & Approvals
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${strings.driversPanelTitle} (${filteredDrivers.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                    if (isSuperAdmin) Button(
                        onClick = { showAddDriverSheet = true },
                        modifier = Modifier.testTag("admin_add_driver_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SafarLime, contentColor = SafarLimeInk)
                    ) {
                        Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.addDriverBtn, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                    }
                }
                OutlinedTextField(
                    value = driverSearchQuery,
                    onValueChange = { driverSearchQuery = it },
                    placeholder = { Text(strings.searchDriversHint, fontSize = 13.sp) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("admin_driver_search")
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "ALL" to strings.filterAll,
                        "ONLINE" to strings.filterOnline,
                        "PENDING" to strings.filterPending,
                        "BLOCKED" to strings.filterBlocked
                    ).forEach { (key, label) ->
                        FilterChip(
                            selected = driverFilter == key,
                            onClick = { driverFilter = key },
                            label = { Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SafarEmerald,
                                selectedLabelColor = SafarLime
                            ),
                            modifier = Modifier.testTag("admin_driver_filter_${key.lowercase()}")
                        )
                    }
                }
            }
        }

        if (filteredDrivers.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.padding(20.dp), contentAlignment = Alignment.Center) {
                        Text(
                            text = strings.noDriversMatch,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(filteredDrivers, key = { "driver_${it.id}" }) { driver ->
                DriverAdminCard(
                    driver = driver,
                    strings = strings,
                    isSuperAdmin = isSuperAdmin,
                    onApprove = { onApproveDriver(driver.id) },
                    onToggleBlock = { onToggleBlockDriver(driver) },
                    onLoadPrivateInfo = { onLoadDriverPrivateInfo(driver.id) }
                )
            }
        }

        // Driver Daily Earnings & Commission Summary
        item {
            if (!isSuperAdmin) return@item
            val todayStartMillis = remember {
                Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }.timeInMillis
            }
            val todayCompletedRides = remember(rides, todayStartMillis) {
                rides.filter { it.status == RideStatus.COMPLETED.name && it.createdAt >= todayStartMillis }
            }
            val todayTotalFare = todayCompletedRides.sumOf { it.acceptedFarePkr ?: it.offeredFarePkr }
            val todayTotalCommission = todayCompletedRides.sumOf { it.commissionPkr }
            val driverStats = remember(todayCompletedRides, drivers) {
                val grouped = todayCompletedRides.groupBy { it.acceptedDriverId }
                drivers.mapNotNull { d ->
                    val dRides = grouped[d.id].orEmpty()
                    if (dRides.isEmpty() && d.tripsCount == 0) null
                    else Triple(
                        d,
                        dRides.size,
                        dRides.sumOf { it.acceptedFarePkr ?: it.offeredFarePkr } to dRides.sumOf { it.commissionPkr }
                    )
                }.sortedByDescending { it.third.first }
            }

            Spacer(Modifier.height(6.dp))
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth().testTag("admin_daily_earnings_card")
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.MonetizationOn, contentDescription = null, tint = SafarEmeraldVibrant)
                            Text(
                                text = if (strings.isUrdu) "ڈرائیورز کی یومیہ کمائی اور کمیشن" else "Driver Daily Earnings & Commission",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SafarEmerald.copy(alpha = 0.08f),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = if (strings.isUrdu) "آج کے سفر" else "Trips Today",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${todayCompletedRides.size}",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 16.sp
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SafarEmeraldVibrant.copy(alpha = 0.1f),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = if (strings.isUrdu) "آج کا کرایہ" else "Gross Fare",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${strings.pkrPrefix} $todayTotalFare",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 15.sp,
                                    color = SafarEmeraldVibrant
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SafarLime.copy(alpha = 0.35f),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = if (strings.isUrdu) "آج کا کمیشن" else "Commission",
                                    fontSize = 11.sp,
                                    color = SafarLimeInk
                                )
                                Text(
                                    text = "${strings.pkrPrefix} $todayTotalCommission",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 15.sp,
                                    color = SafarLimeInk
                                )
                            }
                        }
                    }

                    if (driverStats.isEmpty()) {
                        Text(
                            text = if (strings.isUrdu) "آج ابھی تک کوئی مکمل شدہ سفر نہیں۔" else "No completed driver trips recorded today yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        HorizontalDivider()
                        driverStats.forEach { (drv, tripsToday, money) ->
                            val (gross, comm) = money
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(drv.name, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Text(
                                        text = if (strings.isUrdu) {
                                            "آج: $tripsToday سفر • مفت باقی: ${drv.freeIntracityLeft}/${drv.freeCityToCityLeft} • والیٹ: Rs ${drv.walletBalancePkr}"
                                        } else {
                                            "Today: $tripsToday trips • Free left: ${drv.freeIntracityLeft}/${drv.freeCityToCityLeft} • Wallet: Rs ${drv.walletBalancePkr}"
                                        },
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "${strings.pkrPrefix} $gross",
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 13.sp,
                                        color = SafarEmeraldVibrant
                                    )
                                    Text(
                                        text = if (strings.isUrdu) "کمیشن: Rs $comm" else "Comm: Rs $comm",
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Users / Passengers Management (Suspend / Restore for fake booking protection)
        item {
            if (!isSuperAdmin) return@item
            Spacer(Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Rounded.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    text = if (strings.isUrdu) "مسافر اور صارفین (${users.size})" else "Users & Passengers (${users.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
        if (isSuperAdmin && users.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.padding(18.dp), contentAlignment = Alignment.Center) {
                        Text(
                            text = if (strings.isUrdu) "ابھی کوئی صارف پروفائل نہیں ملا۔" else "No registered users found yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else if (isSuperAdmin) {
            items(users, key = { "user_${it.userId}" }) { user ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth().testTag("admin_user_card_${user.userId}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = user.displayName.ifBlank { "" },
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.sp
                                )
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (user.blocked) SafarRed.copy(alpha = 0.14f) else SafarEmeraldVibrant.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = if (user.blocked) {
                                            if (strings.isUrdu) "معطل" else "Suspended"
                                        } else {
                                            if (strings.isUrdu) "فعال" else "Active"
                                        },
                                        color = if (user.blocked) SafarRed else SafarEmeraldVibrant,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = listOf(user.role, user.activeRole, user.phone, user.email)
                                    .filter { it.isNotBlank() }
                                    .joinToString(" • "),
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                val nextRole = when (user.role) {
                                    "customer", "driver" -> "office_staff"
                                    "office_staff" -> "super_admin"
                                    else -> "customer"
                                }
                                onSetUserRole(user, nextRole)
                            },
                            modifier = Modifier.height(48.dp).testTag("admin_set_user_role_${user.userId}")
                        ) {
                            Text(if (strings.isUrdu) "کردار بدلیں" else "Change role", fontSize = 11.sp)
                        }
                        OutlinedButton(
                            onClick = { onToggleBlockUser(user) },
                            modifier = Modifier.height(48.dp).testTag("admin_toggle_block_user_${user.userId}"),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = if (user.blocked) SafarEmeraldVibrant else SafarRed
                            )
                        ) {
                            Icon(
                                imageVector = if (user.blocked) Icons.Rounded.CheckCircle else Icons.Rounded.Block,
                                contentDescription = if (user.blocked) "Restore user" else "Suspend user",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (user.blocked) {
                                    if (strings.isUrdu) "بحال" else "Restore"
                                } else {
                                    if (strings.isUrdu) "بلاک" else "Block"
                                },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }

    // Full-size Top-Up Proof Preview Dialog
    val inspectReq = previewProofRequest
    if (inspectReq != null) {
        val fullBitmap = remember(inspectReq.proofImageBase64) { decodeProofBase64(inspectReq.proofImageBase64) }
        val methodLabel = if (inspectReq.method == "JAZZCASH") "JazzCash" else "EasyPaisa"
        Dialog(onDismissRequest = { previewProofRequest = null }) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(inspectReq.driverName, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                            Text(
                                text = "${inspectReq.driverCity.ifBlank { "Peshawar" }} • $methodLabel • Rs ${inspectReq.amountPkr}",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "TID: ${inspectReq.referenceTid}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = SafarEmeraldVibrant
                            )
                        }
                        IconButton(onClick = { previewProofRequest = null }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close receipt preview")
                        }
                    }
                    if (fullBitmap != null) {
                        Image(
                            bitmap = fullBitmap,
                            contentDescription = "Full payment proof screenshot",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 180.dp, max = 380.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.Black.copy(alpha = 0.06f))
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                onReviewTopUp(inspectReq, false)
                                previewProofRequest = null
                            },
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = SafarRed)
                        ) {
                            Text(if (strings.isUrdu) "مسترد" else "Reject", fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = {
                                onReviewTopUp(inspectReq, true)
                                previewProofRequest = null
                            },
                            modifier = Modifier.weight(1.2f).height(48.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = SafarLime, contentColor = SafarLimeInk)
                        ) {
                            Text(if (strings.isUrdu) "منظور کریں" else "Approve & Credit", fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }
    }

    // Add New Driver Bottom Sheet
    if (showAddDriverSheet) {
        var name by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var model by remember { mutableStateOf("") }
        var yearText by remember { mutableStateOf("2023") }
        var plate by remember { mutableStateOf("") }
        var cnic by remember { mutableStateOf("") }
        var license by remember { mutableStateOf("") }
        var category by remember { mutableStateOf(VehicleCategory.ECONOMY_CAR) }
        var selectedCity by remember { mutableStateOf(if (selectedCityFilter == "ALL") "Peshawar" else selectedCityFilter) }

        ModalBottomSheet(onDismissRequest = { showAddDriverSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(strings.addDriverBtn, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(strings.driverNameLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("new_driver_name")
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it.filter { c -> c.isDigit() }.take(11) },
                    label = { Text(strings.phoneLabel) },
                    prefix = {
                        Text(
                            text = "+92 ",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = model,
                    onValueChange = { model = it },
                    label = { Text(strings.vehicleModelLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = yearText,
                        onValueChange = { if (it.length <= 4 && it.all { c -> c.isDigit() }) yearText = it },
                        label = { Text(strings.modelYearLabel) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = plate,
                        onValueChange = { plate = it.uppercase() },
                        label = { Text(strings.plateNumberLabel) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = cnic,
                        onValueChange = { if (it.length <= 15) cnic = it },
                        label = { Text("CNIC") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = license,
                        onValueChange = { if (it.length <= 24) license = it },
                        label = { Text("License") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    VehicleCategory.primaryCategories.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(if (strings.isUrdu) cat.nameUr else cat.nameEn, fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SafarEmerald,
                                selectedLabelColor = SafarLime
                            )
                        )
                    }
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PakistanData.majorCityHubs.forEach { hub ->
                        FilterChip(
                            selected = selectedCity.equals(hub.nameEn, ignoreCase = true),
                            onClick = { selectedCity = hub.nameEn },
                            label = { Text(if (strings.isUrdu) hub.nameUr else hub.nameEn, fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SafarEmerald,
                                selectedLabelColor = SafarLime
                            )
                        )
                    }
                }
                Button(
                    onClick = {
                        if (name.isNotBlank() && plate.isNotBlank() && model.isNotBlank()) {
                            onAddDriver(
                                name,
                                phone,
                                category,
                                model,
                                yearText.toIntOrNull() ?: 2023,
                                plate,
                                cnic,
                                license,
                                selectedCity,
                                DriverVerificationDocuments()
                            )
                            showAddDriverSheet = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("submit_new_driver"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SafarLime, contentColor = SafarLimeInk)
                ) {
                    Text(strings.confirmBtn, fontWeight = FontWeight.ExtraBold)
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

private fun decodeProofBase64(encoded: String?): ImageBitmap? {
    if (encoded.isNullOrBlank()) return null
    return try {
        val bytes = Base64.decode(encoded, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
    } catch (_: Throwable) {
        null
    }
}

@Composable
private fun AdminKpiCard(
    label: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 2.dp
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun DriverAdminCard(
    driver: DriverEntity,
    strings: AppStrings,
    isSuperAdmin: Boolean,
    onApprove: () -> Unit,
    onToggleBlock: () -> Unit,
    onLoadPrivateInfo: suspend () -> DriverPrivateInfo?
) {
    val scope = rememberCoroutineScope()
    var privateInfo by remember(driver.id) { mutableStateOf<DriverPrivateInfo?>(null) }
    var checkedPrivate by remember(driver.id) { mutableStateOf(false) }

    val badgeColor = when {
        driver.isBlocked -> SafarRed
        !driver.isApproved -> SafarAmber
        else -> SafarEmeraldVibrant
    }
    val badgeText = when {
        driver.isBlocked -> strings.statusBlocked
        !driver.isApproved -> strings.statusPending
        else -> strings.statusApproved
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                DriverAvatar(avatarKey = driver.avatarKey, size = 46.dp, borderColor = badgeColor.copy(alpha = 0.6f))
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(driver.name, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                        RatingChip(rating = driver.rating)
                    }
                    val needsTopUp = driver.walletBalancePkr < PeshawarData.MIN_DRIVER_WALLET_PKR &&
                        !com.example.model.DriverCommissionRules.hasAnyFreeTrial(driver.freeIntracityLeft, driver.freeCityToCityLeft)
                    if (isSuperAdmin) Text(
                        text = "${strings.walletBalance}: ${strings.pkrPrefix} ${driver.walletBalancePkr}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (needsTopUp) SafarRed else MaterialTheme.colorScheme.primary
                    )
                    if (isSuperAdmin) Text(
                        text = if (strings.isUrdu) {
                            "ٹرائل باقی: ${driver.freeIntracityLeft} شہر | ${driver.freeCityToCityLeft} انٹرسٹی"
                        } else {
                            "Free Trial: ${driver.freeIntracityLeft} City | ${driver.freeCityToCityLeft} Intercity"
                        },
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = SafarEmeraldVibrant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = badgeColor.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = badgeText,
                        color = badgeColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
            // Lightweight vector badge for smooth scrolling on 2GB/3GB RAM phones
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    VehicleCategoryIconBadge(
                        category = VehicleCategory.fromId(driver.vehicleCategory),
                        size = 44.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(driver.vehicleModel, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Surface(shape = RoundedCornerShape(5.dp), color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)) {
                                Text(
                                    text = "${driver.vehicleYear}",
                                    color = MaterialTheme.colorScheme.primary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                )
                            }
                            Text(
                                text = "${driver.vehiclePlate} • ${driver.city.ifBlank { "Peshawar" }}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (checkedPrivate && privateInfo != null) {
                val info = privateInfo!!
                if (isSuperAdmin) Text(
                    text = "Phone: ${info.phone.ifBlank { "—" }} • CNIC: ${info.cnicNumber.ifBlank { "—" }} • License: ${info.licenseNumber.ifBlank { "—" }} • Expires: ${info.licenseExpiryDate.ifBlank { "—" }} • DOB: ${info.dateOfBirth.ifBlank { "—" }} • ${info.serviceType}",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val documents = info.verificationDocuments
                val documentStatus = listOf(
                    (if (strings.isUrdu) "ڈرائیور تصویر" else "Driver picture") to documents.driverPhotoBase64,
                    (if (strings.isUrdu) "CNIC سامنے" else "CNIC front") to documents.cnicPhotoBase64,
                    (if (strings.isUrdu) "CNIC پیچھے" else "CNIC back") to documents.cnicBackPhotoBase64,
                    (if (strings.isUrdu) "لائسنس سامنے" else "License front") to documents.licensePhotoBase64,
                    (if (strings.isUrdu) "لائسنس پیچھے" else "License back") to documents.licenseBackPhotoBase64,
                    (if (strings.isUrdu) "گاڑی تصویر" else "Vehicle photo") to documents.vehiclePhotoBase64,
                    (if (strings.isUrdu) "رجسٹریشن سامنے" else "Registration front") to documents.carRegistrationPhotoBase64,
                    (if (strings.isUrdu) "رجسٹریشن پیچھے" else "Registration back") to documents.registrationBackPhotoBase64
                ).joinToString(" • ") { (label, image) ->
                    "$label ${if (image.isNotBlank()) "✓" else "—"}"
                }
                Text(
                    text = if (strings.isUrdu) "تصدیقی تصاویر: $documentStatus" else "Verification photos: $documentStatus",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val verificationPhotos = listOf(
                    (if (strings.isUrdu) "ڈرائیور تصویر" else "Driver picture") to documents.driverPhotoBase64,
                    (if (strings.isUrdu) "CNIC سامنے" else "CNIC front") to documents.cnicPhotoBase64,
                    (if (strings.isUrdu) "CNIC پیچھے" else "CNIC back") to documents.cnicBackPhotoBase64,
                    (if (strings.isUrdu) "لائسنس سامنے" else "License front") to documents.licensePhotoBase64,
                    (if (strings.isUrdu) "لائسنس پیچھے" else "License back") to documents.licenseBackPhotoBase64,
                    (if (strings.isUrdu) "گاڑی تصویر" else "Vehicle photo") to documents.vehiclePhotoBase64,
                    (if (strings.isUrdu) "رجسٹریشن سامنے" else "Registration front") to documents.carRegistrationPhotoBase64,
                    (if (strings.isUrdu) "رجسٹریشن پیچھے" else "Registration back") to documents.registrationBackPhotoBase64
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    verificationPhotos.forEach { (label, encodedImage) ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(label, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            val preview = remember(encodedImage) { decodeProofBase64(encodedImage) }
                            if (preview != null) {
                                Image(
                                    bitmap = preview,
                                    contentDescription = label,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(88.dp).clip(RoundedCornerShape(8.dp))
                                )
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Text(
                                        text = if (strings.isUrdu) "غائب" else "Missing",
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(88.dp).padding(8.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            } else if (isSuperAdmin || !driver.isApproved) {
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            privateInfo = onLoadPrivateInfo()
                            checkedPrivate = true
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_view_docs_${driver.id}"),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = if (strings.isUrdu) "دستاویزات دیکھیں" else "View KYC Documents",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!driver.isApproved) {
                    Button(
                        onClick = onApprove,
                        modifier = Modifier.weight(1f).testTag("approve_driver_${driver.id}"),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SafarLime, contentColor = SafarLimeInk)
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.approveBtn, fontWeight = FontWeight.ExtraBold)
                    }
                }
                if (isSuperAdmin) {
                    OutlinedButton(
                        onClick = onToggleBlock,
                        modifier = Modifier.weight(1f).testTag("block_driver_${driver.id}"),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = if (driver.isBlocked) SafarEmeraldVibrant else SafarRed
                        )
                    ) {
                        Icon(
                            imageVector = if (driver.isBlocked) Icons.Rounded.CheckCircle else Icons.Rounded.Block,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (driver.isBlocked) strings.unblockBtn else strings.blockBtn,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
