package com.example.ui.screens

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.firebase.WalletTopUpRequest
import com.example.data.firebase.DriverVerificationDocuments
import com.example.localization.AppStrings
import com.example.model.PakistanData
import com.example.model.VehicleCategory
import com.example.model.isValidPkMobilePhone
import com.example.model.normalizePkPhoneLocal
import com.example.ui.theme.SafarAmber
import com.example.ui.theme.SafarEmerald
import com.example.ui.theme.SafarEmeraldVibrant
import com.example.ui.theme.SafarLime
import com.example.ui.theme.SafarLimeInk
import com.example.ui.theme.SafarRed
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Quick real-driver registration form collecting the minimum profile and KYC details.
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
        license: String,
        city: String,
        documents: DriverVerificationDocuments
    ) -> Unit,
    requireVerificationDocuments: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf(defaultName) }
    var phone by remember { mutableStateOf(normalizePkPhoneLocal(defaultPhone)) }
    var category by remember { mutableStateOf(VehicleCategory.ECONOMY) }
    var selectedCity by remember { mutableStateOf("Peshawar") }
    var model by remember { mutableStateOf("") }
    var modelYear by remember { mutableStateOf("") }
    var plate by remember { mutableStateOf("") }
    var formError by remember { mutableStateOf<String?>(null) }
    var onboardingStep by remember { mutableIntStateOf(1) }
    var pendingDocumentKey by remember { mutableStateOf<String?>(null) }
    var isProcessingDocument by remember { mutableStateOf(false) }
    var selectedDocuments by remember { mutableStateOf<Map<String, Pair<String, ImageBitmap>>>(emptyMap()) }
    val verificationDocumentPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        val key = pendingDocumentKey
        pendingDocumentKey = null
        if (uri != null && key != null) {
            isProcessingDocument = true
            formError = null
            scope.launch {
                val result = compressProofImage(context, uri)
                isProcessingDocument = false
                if (result != null) {
                    selectedDocuments = selectedDocuments + (key to result)
                } else {
                    formError = if (strings.isUrdu) {
                        "تصویر لوڈ نہیں ہو سکی، براہ کرم دوبارہ منتخب کریں"
                    } else {
                        "Could not process image. Please select another photo."
                    }
                }
            }
        }
    }
    val cameraPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap: Bitmap? ->
        val key = pendingDocumentKey
        pendingDocumentKey = null
        if (bitmap != null && key != null) {
            isProcessingDocument = true
            formError = null
            scope.launch {
                val result = compressCameraPhoto(bitmap)
                isProcessingDocument = false
                if (result != null) {
                    selectedDocuments = selectedDocuments + (key to result)
                } else {
                    formError = if (strings.isUrdu) {
                        "تصویر لوڈ نہیں ہو سکی، براہ کرم دوبارہ تصویر لیں"
                    } else {
                        "Could not process photo. Please try taking it again."
                    }
                }
            }
        }
    }
    val verificationDocumentLabels = listOf(
        "driverPhoto" to (if (strings.isUrdu) "ڈرائیور کی تصویر / سیلفی" else "Driver Picture (Selfie)"),
        "cnicPhoto" to (if (strings.isUrdu) "شناختی کارڈ کی تصویر" else "CNIC Picture"),
        "carRegistrationPhoto" to (if (strings.isUrdu) "گاڑی کی رجسٹریشن کی تصویر" else "Car Registration Picture"),
        "licensePhoto" to (if (strings.isUrdu) "ڈرائیونگ لائسنس کی تصویر" else "Driver License Picture")
    )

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
                            "تین آسان مراحل • 10 مفت ٹرائل رائیڈز"
                        } else {
                            "3 quick steps • 10 free-trial rides included"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                text = if (strings.isUrdu) "مرحلہ $onboardingStep / 3" else "Step $onboardingStep of 3",
                fontWeight = FontWeight.ExtraBold,
                color = SafarEmeraldVibrant,
                modifier = Modifier.testTag("driver_onboarding_step")
            )
            androidx.compose.material3.LinearProgressIndicator(
                progress = { onboardingStep / 3f },
                modifier = Modifier.fillMaxWidth()
            )

            if (onboardingStep == 1) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(if (strings.isUrdu) "پورا نام" else "Full Name") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("onboard_driver_name")
            )
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it.filter { c -> c.isDigit() }.take(11) },
                label = { Text(strings.phoneLabel) },
                prefix = { Text("+92 ", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary) }, keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Phone),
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

            var cityQuery by remember { mutableStateOf("") }
            val filteredHubs = remember(cityQuery) {
                val q = cityQuery.trim().lowercase()
                if (q.isEmpty()) PakistanData.majorCityHubs
                else PakistanData.majorCityHubs.filter { hub ->
                    hub.nameEn.lowercase().contains(q) ||
                        hub.nameUr.contains(q) ||
                        hub.province.lowercase().contains(q) ||
                        hub.landmarks.any { it.nameEn.lowercase().contains(q) || it.nameUr.contains(q) }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.LocationCity, contentDescription = null, tint = SafarEmeraldVibrant, modifier = Modifier.size(16.dp))
                Text(
                    text = if (strings.isUrdu) "آپ کا ضلع / شہر (آل KPK اور پاکستان)" else "Operating District / City (All KPK & PK)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            OutlinedTextField(
                value = cityQuery,
                onValueChange = { cityQuery = it },
                placeholder = {
                    Text(
                        text = if (strings.isUrdu) "ضلع یا گاؤں تلاش کریں (مثلاً کرم، ہنگو، دیر، چترال)..." else "Search district / town (Kurram, Hangu, Dir, Chitral...)",
                        fontSize = 11.5.sp
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("onboard_city_search")
            )
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                filteredHubs.forEach { hub ->
                    FilterChip(
                        selected = selectedCity.equals(hub.nameEn, ignoreCase = true),
                        onClick = { selectedCity = hub.nameEn },
                        label = { Text(if (strings.isUrdu) hub.nameUr else hub.nameEn, fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SafarEmerald,
                            selectedLabelColor = SafarLime
                        ),
                        modifier = Modifier.testTag("onboard_city_${hub.id}")
                    )
                }
            }
formError?.let { androidx.compose.material3.Text(it, color=androidx.compose.ui.graphics.Color.Red, modifier=androidx.compose.ui.Modifier.padding(bottom=6.dp)) }

                Button(
                    onClick = {
                        when {
                            name.trim().length < 2 -> formError = "Enter your full name"
                            phone.filter { it.isDigit() }.length < 10 -> formError = "Enter a valid Pakistan mobile number"
                            else -> {
                                formError = null
                                onboardingStep = 2
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("onboard_step_one_next")
                ) { Text(if (strings.isUrdu) "اگلا مرحلہ" else "Next: Vehicle") }
            }

            if (onboardingStep == 2) {
            OutlinedTextField(
                value = model,
                onValueChange = { model = it },
                label = { Text(strings.vehicleModelLabel) },
                placeholder = { Text(if (strings.isUrdu) "مثلاً Suzuki Alto White" else "e.g. Suzuki Alto VXL White") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("onboard_driver_model")
            )
            OutlinedTextField(
                                value = modelYear,
                                onValueChange = { modelYear = it.filter { c -> c.isDigit() }.take(4) },
                                label = { Text(if (strings.isUrdu) "ماڈل کا سال (مثلاً 2005)" else "Model Year (e.g. 2005)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = plate,
                onValueChange = { plate = it.uppercase() },
                label = { Text(strings.plateNumberLabel) },
                placeholder = { Text("PEW-1234") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("onboard_driver_plate")
            )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { onboardingStep = 1 },
                        modifier = Modifier.weight(1f)
                    ) { Text(if (strings.isUrdu) "واپس" else "Back") }
                    Button(
                        onClick = {
                            if (model.trim().length < 2 || plate.trim().length < 2) {
                                formError = "Enter vehicle model and plate"
                            } else {
                                formError = null
                                onboardingStep = 3
                            }
                        },
                        modifier = Modifier.weight(1f).testTag("onboard_step_two_next")
                    ) { Text(if (strings.isUrdu) "اگلا مرحلہ" else "Next: Photos") }
                }
            }

            if (onboardingStep == 3) {
            Text(
                text = if (strings.isUrdu) "تصدیقی دستاویزات" else "Verification Documents",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = if (strings.isUrdu) "چاروں تصاویر شامل کریں؛ 10 مفت ٹرائل رائیڈز KYC منظوری کے بعد دستیاب ہوں گی۔"
                else "Add all four photos. Your 10 free-trial rides become available after KYC approval.",
                style = MaterialTheme.typography.bodySmall,
                color = SafarEmeraldVibrant
            )
            val kycDocs = if (strings.isUrdu) listOf(
                            "selfie" to "ڈرائیور کی لائیو سیلفی",
                            "car_photo" to "اصل گاڑی کی واضح تصویر",
                            "cnic_front" to "شناختی کارڈ (سامنے سے)",
                            "cnic_back" to "شناختی کارڈ (پیچھے سے)",
                            "license_front" to "ڈرائیونگ لائسنس (سامنے سے)",
                            "license_back" to "ڈرائیونگ لائسنس (پیچھے سے)",
                            "registration" to "گاڑی کے کاغذات / رجسٹریشن"
                        ) else listOf(
                            "selfie" to "Driver Live Selfie",
                            "car_photo" to "Original Car Picture",
                            "cnic_front" to "CNIC Front Picture",
                            "cnic_back" to "CNIC Back Picture",
                            "license_front" to "Driver License Front",
                            "license_back" to "Driver License Back",
                            "registration" to "Car Registration Picture"
                        )
                        kycDocs.forEach { (key, label) ->
                val selected = selectedDocuments[key]
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (selected != null) {
                            Image(
                                bitmap = selected.second,
                                contentDescription = label,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(44.dp).clip(RoundedCornerShape(8.dp))
                            )
                        } else {
                            Icon(
                                Icons.Rounded.AddPhotoAlternate,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp).padding(2.dp)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                label,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (selected != null) {
                                    if (strings.isUrdu) "تصویر شامل ہے" else "Photo added"
                                } else {
                                    if (strings.isUrdu) "تصویر درکار ہے" else "Photo required"
                                },
                                color = if (selected != null) SafarEmeraldVibrant else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 10.sp,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        Row(
                            modifier = Modifier.width(132.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    pendingDocumentKey = key
                                    cameraPicker.launch(null)
                                },
                                enabled = !isProcessingDocument,
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                                modifier = Modifier.weight(1f).height(36.dp).testTag("onboard_kyc_camera_$key")
                            ) {
                                Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(14.dp))
                                Text(
                                    if (strings.isUrdu) "کیمرہ" else "Cam",
                                    fontSize = 9.sp,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    pendingDocumentKey = key
                                    verificationDocumentPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                enabled = !isProcessingDocument,
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                                modifier = Modifier.weight(1f).height(36.dp).testTag("onboard_kyc_pick_$key")
                            ) {
                                if (selected != null) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(14.dp))
                                }
                                Text(
                                    text = if (selected != null) {
                                        if (strings.isUrdu) "بدلیں" else "Gallery"
                                    } else if (key == "selfie") {
                                        if (strings.isUrdu) "لائیو" else "Live"
                                    } else {
                                        if (strings.isUrdu) "گیلری" else "Gallery"
                                    },
                                    fontSize = 9.sp,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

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
                    val cleanPlate = plate.trim()
                    val cleanModel = if (modelYear.isNotBlank()) "${model.trim()} (${modelYear.trim()})" else model.trim()
                    when {
                        cleanName.length < 2 -> formError = if (strings.isUrdu) "درست نام درج کریں" else "Enter your full name"
                        phone.filter { it.isDigit() }.length < 10 -> formError = if (strings.isUrdu) "درست پاکستانی نمبر درج کریں (03XX-XXXXXXX)" else "Enter valid Pakistan mobile (03XX-XXXXXXX)"
                        cleanModel.length < 2 -> formError = if (strings.isUrdu) "گاڑی کا ماڈل درج کریں" else "Enter vehicle model & color"
                        cleanPlate.length < 2 -> formError = if (strings.isUrdu) "گاڑی کا نمبر پلیٹ درج کریں" else "Enter vehicle plate number"
                            listOf("selfie","car_photo","cnic_front","cnic_back","license_front","license_back","registration").any { selectedDocuments[it]?.first.isNullOrBlank() } -> formError = if (strings.isUrdu) "تمام 7 تصدیقی تصاویر منتخب کریں" else "Please upload all 7 verification photos"
                        else -> {
                            formError = null
                            onSubmit(
                                cleanName,
                                phone,
                                category,
                                cleanModel,
                                2022,
                                cleanPlate,
                                "",
                                "",
                                selectedCity,
                                DriverVerificationDocuments(
                                    driverPhotoBase64 = selectedDocuments["selfie"]?.first.orEmpty(),
                                    cnicPhotoBase64 = selectedDocuments["cnic_front"]?.first.orEmpty(),
                                    carRegistrationPhotoBase64 = selectedDocuments["car_photo"]?.first.orEmpty().ifBlank { selectedDocuments["registration"]?.first.orEmpty() },
                                    licensePhotoBase64 = selectedDocuments["license_front"]?.first.orEmpty()
                                )
                            )
                        }
                    }
                },
                enabled = !isProcessingDocument,
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("submit_driver_onboarding"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SafarLime, contentColor = SafarLimeInk)
            ) {
                Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (strings.isUrdu) "منظوری کے لیے درخواست بھیجیں" else "Complete Driver Registration",
                    fontWeight = FontWeight.ExtraBold
                )
            }
            OutlinedButton(
                onClick = { onboardingStep = 2 },
                modifier = Modifier.fillMaxWidth()
            ) { Text(if (strings.isUrdu) "واپس" else "Back") }
        }
    }
}

/**
 * EasyPaisa / JazzCash Wallet Top-Up Request Modal (submitted to Admin for approval).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopUpRequestBottomSheetInOnboarding(
    strings: AppStrings,
    onSubmit: (amountPkr: Int, method: String, referenceTid: String, proofImageBase64: String?) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedMethod by remember { mutableStateOf("EASYPAISA") }
    var amountText by remember { mutableStateOf("500") }
    var tidText by remember { mutableStateOf("") }
    var proofBase64 by remember { mutableStateOf<String?>(null) }
    var proofPreview by remember { mutableStateOf<ImageBitmap?>(null) }
    var isProcessingProof by remember { mutableStateOf(false) }
    var errText by remember { mutableStateOf<String?>(null) }

    val proofPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            isProcessingProof = true
            errText = null
            scope.launch {
                val result = compressProofImage(context, uri)
                isProcessingProof = false
                if (result != null) {
                    proofBase64 = result.first
                    proofPreview = result.second
                } else {
                    errText = if (strings.isUrdu) {
                        "اسکرین شاٹ لوڈ نہیں ہو سکا، براہ کرم دوبارہ منتخب کریں"
                    } else {
                        "Could not process screenshot. Please select another image."
                    }
                }
            }
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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

            // Zero-permission Android Photo Picker for payment receipt screenshot proof
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.ReceiptLong, contentDescription = null, tint = SafarEmeraldVibrant, modifier = Modifier.size(18.dp))
                            Text(
                                text = if (strings.isUrdu) "ادائیگی اسکرین شاٹ (اختیاری)" else "Payment Screenshot Proof (Optional)",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                        if (proofPreview != null) {
                            IconButton(
                                onClick = {
                                    proofBase64 = null
                                    proofPreview = null
                                },
                                modifier = Modifier.testTag("remove_topup_proof")
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Remove screenshot", tint = SafarRed)
                            }
                        }
                    }

                    if (isProcessingProof) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = SafarEmeraldVibrant)
                            Text(
                                text = if (strings.isUrdu) "تصویر کمپریس ہو رہی ہے..." else "Optimizing receipt image...",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else if (proofPreview != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Image(
                                bitmap = proofPreview!!,
                                contentDescription = "Selected payment receipt screenshot",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                            Text(
                                text = if (strings.isUrdu) "اسکرین شاٹ منسلک ہو گیا ✓" else "Screenshot attached ✓",
                                color = SafarEmeraldVibrant,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            proofPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        enabled = !isProcessingProof,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pick_topup_proof")
                    ) {
                        Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (proofPreview == null) {
                                if (strings.isUrdu) "رسید کا اسکرین شاٹ شامل کریں" else "Attach Screenshot Proof"
                            } else {
                                if (strings.isUrdu) "اسکرین شاٹ تبدیل کریں" else "Change Screenshot"
                            },
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
            }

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
                            onSubmit(amt, selectedMethod, tid, proofBase64)
                            onDismiss()
                        }
                    }
                },
                enabled = !isProcessingProof,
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
fun TopUpStatusRowCardInOnboarding(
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "TID: ${request.referenceTid}",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (!request.proofImageBase64.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = SafarEmeraldVibrant.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = if (strings.isUrdu) "اسکرین شاٹ ✓" else "Proof ✓",
                                color = SafarEmeraldVibrant,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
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

}

private suspend fun compressProofImage(context: Context, uri: Uri): Pair<String, ImageBitmap>? =
    withContext(Dispatchers.IO) {
        try {
            val resolver = context.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null

            var sampleSize = 1
            while (bounds.outWidth / sampleSize > 1600 || bounds.outHeight / sampleSize > 2560) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            val decoded = resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return@withContext null

            // Primary target: max 800px width (proportional height) at 0.6 (60%) JPEG quality
            val maxW = 800
            val maxH = 1280
            val scale = minOf(
                1f,
                maxW.toFloat() / decoded.width.toFloat(),
                maxH.toFloat() / decoded.height.toFloat()
            )
            var current = if (scale < 1f) {
                val targetW = (decoded.width * scale).toInt().coerceAtLeast(1)
                val targetH = (decoded.height * scale).toInt().coerceAtLeast(1)
                val out = Bitmap.createScaledBitmap(decoded, targetW, targetH, true)
                if (out !== decoded) decoded.recycle()
                out
            } else {
                decoded
            }

            val baos = ByteArrayOutputStream()
            var base64 = ""
            // Try 800px @ 60% first; only step down if dense screenshot exceeds Firestore's safe field cap
            for (q in listOf(60, 48, 36)) {
                baos.reset()
                current.compress(Bitmap.CompressFormat.JPEG, q, baos)
                val encoded = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
                if (encoded.length <= 125_000) {
                    base64 = encoded
                    break
                }
            }

            if (base64.isEmpty()) {
                val fallbackW = (current.width * 0.62f).toInt().coerceAtLeast(1)
                val fallbackH = (current.height * 0.62f).toInt().coerceAtLeast(1)
                val smaller = Bitmap.createScaledBitmap(current, fallbackW, fallbackH, true)
                if (smaller !== current) current.recycle()
                current = smaller
                for (q in listOf(55, 42, 30)) {
                    baos.reset()
                    current.compress(Bitmap.CompressFormat.JPEG, q, baos)
                    val encoded = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
                    if (encoded.length <= 125_000) {
                        base64 = encoded
                        break
                    }
                }
            }
            if (base64.isEmpty()) {
                current.recycle()
                return@withContext null
            }
            Pair(base64, current.asImageBitmap())
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            null
        }
    }

private suspend fun compressCameraPhoto(bitmap: Bitmap): Pair<String, ImageBitmap>? =
    withContext(Dispatchers.IO) {
        var image = bitmap
        try {
            val scale = minOf(
                1f,
                800f / bitmap.width.toFloat(),
                1280f / bitmap.height.toFloat()
            )
            if (scale < 1f) {
                image = Bitmap.createScaledBitmap(
                    bitmap,
                    (bitmap.width * scale).toInt().coerceAtLeast(1),
                    (bitmap.height * scale).toInt().coerceAtLeast(1),
                    true
                )
                if (image !== bitmap) bitmap.recycle()
            }

            val output = ByteArrayOutputStream()
            var compressed: ByteArray? = null
            for (quality in listOf(80, 68, 56, 44, 32)) {
                output.reset()
                image.compress(Bitmap.CompressFormat.JPEG, quality, output)
                if (output.size() <= 93_000) {
                    compressed = output.toByteArray()
                    break
                }
            }
            val bytes = compressed ?: return@withContext null
            Pair(
                Base64.encodeToString(bytes, Base64.NO_WRAP),
                image.asImageBitmap()
            )
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            null
        }
    }

private fun verifyLiveFace(bitmap: Bitmap, onResult: (Boolean) -> Unit) {
    try {
        val opts = com.google.mlkit.vision.face.FaceDetectorOptions.Builder()
            .setPerformanceMode(com.google.mlkit.vision.face.FaceDetectorOptions.PERFORMANCE_MODE_FAST)
            .build()
        val detector = com.google.mlkit.vision.face.FaceDetection.getClient(opts)
        val image = com.google.mlkit.vision.common.InputImage.fromBitmap(bitmap, 0)
        detector.process(image)
            .addOnSuccessListener { faces -> onResult(faces.isNotEmpty()); detector.close() }
            .addOnFailureListener { onResult(true); detector.close() }
    } catch (_: Exception) { onResult(true) }
}
