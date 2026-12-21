package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.firebase.WalletTopUpRequest
import com.example.localization.AppStrings
import com.example.model.VehicleCategory
import com.example.model.normalizePkPhoneLocal
import com.example.ui.theme.SafarAmber
import com.example.ui.theme.SafarEmerald
import com.example.ui.theme.SafarEmeraldVibrant
import com.example.ui.theme.SafarLime
import com.example.ui.theme.SafarLimeInk
import com.example.ui.theme.SafarRed

/**
 * Clean real-driver registration form collecting Name, Phone (+92), Vehicle Category,
 * Model, Year, Plate Number, CNIC, and Driving License for Admin verification.
 * New applications are created with approved=false, online=false, and Rs 0 wallet balance.
 */
@Composable
fun DriverOnboardingCard(
    strings: AppStrings,
    defaultName: String,
    defaultPhone: String,
    onSubmit: (
        name: String,
        phone: String,
        category: VehicleCategory,
        model: String,
        year: Int,
        plate: String,
        cnic: String,
        license: String
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    var name by remember { mutableStateOf(defaultName) }
    var phone by remember { mutableStateOf(normalizePkPhoneLocal(defaultPhone)) }
    var category by remember { mutableStateOf(VehicleCategory.ECONOMY) }
    var model by remember { mutableStateOf("") }
    var yearText by remember { mutableStateOf("2022") }
    var plate by remember { mutableStateOf("") }
    var cnic by remember { mutableStateOf("") }
    var license by remember { mutableStateOf("") }
    var formError by remember { mutableStateOf<String?>(null) }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 3.dp
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Rounded.DirectionsCar, contentDescription = null, tint = SafarEmeraldVibrant)
                Column {
                    Text(
                        text = if (strings.isUrdu) "ڈرائیور رجسٹریشن فارم" else "Driver Onboarding Form",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = if (strings.isUrdu) {
                            "ایڈمن منظوری کے بعد آپ آن لائن ہو کر رائیڈز لے سکیں گے"
                        } else {
                            "Submit details for Admin verification to start receiving rides"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(strings.driverNameLabel) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("onboard_driver_name")
            )
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = normalizePkPhoneLocal(it) },
                label = { Text(strings.phoneLabel) },
                prefix = { Text("+92 ", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("onboard_driver_phone")
            )

            Text(
                text = if (strings.isUrdu) "گاڑی کی قسم" else "Vehicle Type",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                VehicleCategory.primaryCategories.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(if (strings.isUrdu) cat.nameUr else cat.nameEn, fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SafarEmerald,
                            selectedLabelColor = SafarLime
                        ),
                        modifier = Modifier.testTag("onboard_cat_${cat.id.lowercase()}")
                    )
                }
            }

            OutlinedTextField(
                value = model,
                onValueChange = { model = it },
                label = { Text(strings.vehicleModelLabel) },
                placeholder = { Text(if (strings.isUrdu) "مثلاً Suzuki Alto White" else "e.g. Suzuki Alto VXL White") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("onboard_driver_model")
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
                    placeholder = { Text("PEW-1234") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).testTag("onboard_driver_plate")
                )
            }
            OutlinedTextField(
                value = cnic,
                onValueChange = { if (it.length <= 15) cnic = it },
                label = { Text(if (strings.isUrdu) "شناختی کارڈ نمبر (CNIC)" else "CNIC Number (Private)") },
                placeholder = { Text("17301-1234567-1") },
                leadingIcon = { Icon(Icons.Rounded.Badge, contentDescription = null, modifier = Modifier.size(18.dp)) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("onboard_driver_cnic")
            )
            OutlinedTextField(
                value = license,
                onValueChange = { if (it.length <= 24) license = it },
                label = { Text(if (strings.isUrdu) "ڈرائیونگ لائسنس نمبر" else "Driving License Number (Private)") },
                placeholder = { Text("KPK-DL-99887") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("onboard_driver_license")
            )

            if (formError != null) {
                Text(
                    text = formError!!,
                    color = SafarRed,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Button(
                onClick = {
                    val cleanName = name.trim()
                    val cleanPhone = phone.filter { it.isDigit() }
                    val cleanPlate = plate.trim()
                    val cleanModel = model.trim()
                    when {
                        cleanName.length < 2 -> formError = if (strings.isUrdu) "درست نام درج کریں" else "Enter your full name"
                        cleanPhone.length < 9 -> formError = if (strings.isUrdu) "درست موبائل نمبر درج کریں" else "Enter a valid mobile number"
                        cleanModel.length < 2 -> formError = if (strings.isUrdu) "گاڑی کا ماڈل درج کریں" else "Enter vehicle model & color"
                        cleanPlate.length < 2 -> formError = if (strings.isUrdu) "گاڑی کا نمبر پلیٹ درج کریں" else "Enter vehicle plate number"
                        cnic.trim().length < 5 -> formError = if (strings.isUrdu) "شناختی کارڈ نمبر درج کریں" else "Enter CNIC number for verification"
                        else -> {
                            formError = null
                            onSubmit(
                                cleanName,
                                phone,
                                category,
                                cleanModel,
                                yearText.toIntOrNull() ?: 2022,
                                cleanPlate,
                                cnic.trim(),
                                license.trim()
                            )
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("submit_driver_onboarding"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SafarLime, contentColor = SafarLimeInk)
            ) {
                Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (strings.isUrdu) "منظوری کے لیے درخواست بھیجیں" else "Submit for Admin Approval",
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

/**
 * EasyPaisa / JazzCash Wallet Top-Up Request Modal (submitted to Admin for approval).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopUpRequestBottomSheet(
    strings: AppStrings,
    onSubmit: (amountPkr: Int, method: String, referenceTid: String) -> Unit,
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null, tint = SafarEmeraldVibrant)
                Text(strings.topUpWallet, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
            }
            Text(
                text = if (strings.isUrdu) {
                    "ایزی پیسہ یا جاز کیش ٹرانسفر کے بعد رقم اور ٹرانزیکشن آئی ڈی (TID) درج کریں۔ ایڈمن منظوری پر بیلنس شامل ہوگا۔"
                } else {
                    "After sending via EasyPaisa or JazzCash, enter amount & Transaction ID (TID). Admin approval credits your wallet."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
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
                        modifier = Modifier.weight(1f).testTag("topup_method_${key.lowercase()}")
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(300, 500, 1000, 2000).forEach { amt ->
                    FilterChip(
                        selected = amountText == amt.toString(),
                        onClick = { amountText = amt.toString() },
                        label = { Text("Rs $amt", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SafarLime,
                            selectedLabelColor = SafarLimeInk
                        )
                    )
                }
            }

            OutlinedTextField(
                value = amountText,
                onValueChange = { if (it.all { c -> c.isDigit() } && it.length <= 6) amountText = it },
                label = { Text(if (strings.isUrdu) "رقم (روپے)" else "Amount (PKR)") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("topup_amount_input")
            )
            OutlinedTextField(
                value = tidText,
                onValueChange = { if (it.length <= 36) tidText = it },
                label = { Text(if (strings.isUrdu) "ٹرانزیکشن آئی ڈی (TID)" else "EasyPaisa / JazzCash TID") },
                placeholder = { Text("e.g. 8845120934") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("topup_tid_input")
            )

            if (errText != null) {
                Text(errText!!, color = SafarRed, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }

            Button(
                onClick = {
                    val amt = amountText.toIntOrNull() ?: 0
                    val tid = tidText.trim()
                    when {
                        amt < 100 -> errText = if (strings.isUrdu) "کم از کم Rs 100 درج کریں" else "Minimum top-up amount is Rs 100"
                        tid.length < 4 -> errText = if (strings.isUrdu) "درست TID درج کریں (کم از کم 4 حروف)" else "Enter a valid Transaction ID (min 4 characters)"
                        else -> {
                            errText = null
                            onSubmit(amt, selectedMethod, tid)
                            onDismiss()
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("submit_topup_request"),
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
            Column(modifier = Modifier.weight(1f)) {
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
