package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.db.DriverEntity
import com.example.data.db.RideRequestEntity
import com.example.localization.AppStrings
import com.example.model.RideStatus
import com.example.model.VehicleCategory
import com.example.ui.components.DriverAvatar
import com.example.ui.components.RatingChip
import com.example.ui.components.VehicleIllustration
import com.example.ui.theme.SafarAmber
import com.example.ui.theme.SafarEmerald
import com.example.ui.theme.SafarEmeraldVibrant
import com.example.ui.theme.SafarLime
import com.example.ui.theme.SafarLimeInk
import com.example.ui.theme.SafarRed
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminScreen(
    strings: AppStrings,
    rides: List<RideRequestEntity>,
    drivers: List<DriverEntity>,
    commissionPercent: Int,
    onUpdateCommission: (Int) -> Unit,
    onApproveDriver: (Long) -> Unit,
    onToggleBlockDriver: (DriverEntity) -> Unit,
    onAddDriver: (name: String, phone: String, category: VehicleCategory, model: String, year: Int, plate: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var sliderValue by remember(commissionPercent) { mutableFloatStateOf(commissionPercent.toFloat()) }
    var rideFilter by remember { mutableStateOf("ALL") }
    var searchQuery by remember { mutableStateOf("") }
    var driverFilter by remember { mutableStateOf("ALL") }
    var driverSearchQuery by remember { mutableStateOf("") }
    var showAddDriverSheet by remember { mutableStateOf(false) }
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

    val filteredRides = remember(rides, rideFilter, searchQuery) {
        val byStatus = when (rideFilter) {
            "OPEN" -> rides.filter { it.status == RideStatus.OPEN.name }
            "ACTIVE" -> rides.filter {
                it.status == RideStatus.ACCEPTED.name ||
                    it.status == RideStatus.ARRIVED.name ||
                    it.status == RideStatus.IN_PROGRESS.name
            }
            "DONE" -> rides.filter { it.status == RideStatus.COMPLETED.name }
            else -> rides
        }
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) byStatus
        else byStatus.filter {
            it.pickupArea.lowercase().contains(q) ||
                it.dropoffArea.lowercase().contains(q) ||
                it.pickupAreaUr.contains(q) ||
                it.dropoffAreaUr.contains(q) ||
                it.passengerName.lowercase().contains(q) ||
                (it.acceptedDriverName?.lowercase()?.contains(q) == true)
        }
    }

    val filteredDrivers = remember(drivers, driverFilter, driverSearchQuery) {
        val byStatus = when (driverFilter) {
            "ONLINE" -> drivers.filter { it.isOnline && it.isApproved && !it.isBlocked }
            "PENDING" -> drivers.filter { !it.isApproved && !it.isBlocked }
            "BLOCKED" -> drivers.filter { it.isBlocked }
            else -> drivers
        }
        val q = driverSearchQuery.trim().lowercase()
        if (q.isEmpty()) byStatus
        else byStatus.filter {
            it.name.lowercase().contains(q) ||
                it.vehicleModel.lowercase().contains(q) ||
                it.vehiclePlate.lowercase().contains(q)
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
                    OutlinedButton(
                        onClick = {
                            val approvedCount = drivers.count { it.isApproved && !it.isBlocked }
                            val report = buildString {
                                appendLine("SafarPK Admin Report")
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

        // Fleet Breakdown Card (real photo + driver count per category)
        item {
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
                        VehicleCategory.entries.forEach { cat ->
                            val totalInCat = drivers.count { it.vehicleCategory == cat.id }
                            val onlineInCat = drivers.count {
                                it.vehicleCategory == cat.id && it.isOnline && it.isApproved && !it.isBlocked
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
                                    VehicleIllustration(
                                        category = cat,
                                        width = 96.dp,
                                        height = 54.dp,
                                        cornerRadius = 8.dp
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
            val estComm = if (ride.commissionPkr > 0) ride.commissionPkr else ((fare * commissionPercent) / 100.0).toInt()
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 1.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    VehicleIllustration(
                        category = VehicleCategory.fromId(ride.vehicleCategory),
                        width = 62.dp,
                        height = 36.dp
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
                            text = "${ride.passengerName} • ${ride.acceptedDriverName ?: "Waiting"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("${strings.pkrPrefix} $fare", fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                        Text("${strings.commissionWord}: $estComm", fontSize = 10.sp, color = SafarAmber, fontWeight = FontWeight.Bold)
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
                    Button(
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
                    onApprove = { onApproveDriver(driver.id) },
                    onToggleBlock = { onToggleBlockDriver(driver) }
                )
            }
        }
    }

    // Add New Driver Bottom Sheet
    if (showAddDriverSheet) {
        var name by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("300 5566778") }
        var model by remember { mutableStateOf("Suzuki Alto VXL (White)") }
        var yearText by remember { mutableStateOf("2023") }
        var plate by remember { mutableStateOf("PEW-5590") }
        var category by remember { mutableStateOf(VehicleCategory.ECONOMY) }

        ModalBottomSheet(onDismissRequest = { showAddDriverSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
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
                    onValueChange = { phone = it },
                    label = { Text(strings.phoneLabel) },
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
                        onValueChange = { plate = it },
                        label = { Text(strings.plateNumberLabel) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    VehicleCategory.entries.forEach { cat ->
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
                Button(
                    onClick = {
                        if (name.isNotBlank() && plate.isNotBlank()) {
                            onAddDriver(name, phone, category, model, yearText.toIntOrNull() ?: 2023, plate)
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
    onApprove: () -> Unit,
    onToggleBlock: () -> Unit
) {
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
                    Text(
                        text = "${strings.walletBalance}: ${strings.pkrPrefix} ${driver.walletBalancePkr}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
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
            // Driver Original Car Photo + Model + Year + Plate
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    VehicleIllustration(
                        category = VehicleCategory.fromId(driver.vehicleCategory),
                        width = 86.dp,
                        height = 52.dp,
                        cornerRadius = 8.dp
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
                                text = driver.vehiclePlate,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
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
