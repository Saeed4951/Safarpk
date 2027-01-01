package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.location.LocationManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.data.firebase.findActivity
import com.example.data.firebase.onGoogleSignInClicked
import com.example.localization.AppStrings
import com.example.model.AppRole
import com.example.model.PakistanData
import com.example.model.formatPkPhone
import com.example.model.isValidPkMobilePhone
import com.example.ui.components.LanguageTogglePill
import com.example.ui.theme.SafarEmerald
import com.example.ui.theme.SafarLime
import com.example.ui.theme.SafarLimeInk
import com.example.ui.theme.SafarRed
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import java.util.concurrent.TimeUnit

private enum class AuthStep {
    PHONE,
    CODE,
    NAME,
    LOCATION,
    ROLE
}

@Composable
fun AuthScreen(
    strings: AppStrings,
    onToggleLanguage: () -> Unit,
    onAuthenticated: (phone: String, role: AppRole, city: String, name: String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val haptics = LocalHapticFeedback.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var step by rememberSaveable { mutableStateOf(AuthStep.PHONE) }
    var phone by rememberSaveable { mutableStateOf("") }
    var verificationId by rememberSaveable { mutableStateOf("") }
    var verificationCode by rememberSaveable { mutableStateOf("") }
    var fullNameInput by rememberSaveable { mutableStateOf("") }
    var selectedCity by rememberSaveable { mutableStateOf("") }
    var selectedRole by rememberSaveable { mutableStateOf(AppRole.PASSENGER) }
    var isLoading by rememberSaveable { mutableStateOf(false) }
    var errorMessage by rememberSaveable { mutableStateOf<String?>(null) }
    var manualLocation by rememberSaveable { mutableStateOf(false) }

    fun finishAuthentication() {
        isLoading = true
        errorMessage = null
        val formattedPhone = FirebaseAuth.getInstance().currentUser?.phoneNumber
            ?.takeIf { it.isNotBlank() }
            ?: formatPkPhone(phone)
        val resolvedName = fullNameInput.trim()
            .ifBlank { FirebaseAuth.getInstance().currentUser?.displayName.orEmpty() }
            .ifBlank { "DrivoPK User" }
        val firebaseUser = FirebaseAuth.getInstance().currentUser

        try {
            context.getSharedPreferences("safar_user_profile_prefs", Context.MODE_PRIVATE)
                .edit()
                .putString("user_name", resolvedName)
                .putString("user_phone", formattedPhone)
                .putBoolean("profile_completed", true)
                .apply()
            context.getSharedPreferences("safar_prefs", Context.MODE_PRIVATE)
                .edit()
                .putString("user_name", resolvedName)
                .putString("passenger_name", resolvedName)
                .putString("user_phone", formattedPhone)
                .putString("active_city", selectedCity.ifBlank { "Peshawar" })
                .putBoolean("profile_completed", true)
                .apply()
        } catch (_: Exception) {
            isLoading = false
            errorMessage = if (strings.isUrdu) "پروفائل محفوظ نہیں ہو سکی" else "Could not save your profile."
            return
        }

        val uid = firebaseUser?.uid
        if (uid.isNullOrBlank()) {
            isLoading = false
            errorMessage = if (strings.isUrdu) "سائن اِن مکمل نہیں ہوا" else "Sign-in did not complete."
            return
        }
        FirebaseFirestore.getInstance()
            .collection("users")
            .document(uid)
            .set(
                mapOf(
                    "userId" to uid,
                    "displayName" to resolvedName,
                    "phone" to formattedPhone,
                    "role" to if (selectedRole == AppRole.DRIVER) "driver" else "customer",
                    "activeRole" to selectedRole.name,
                    "activeCity" to selectedCity.ifBlank { "Peshawar" }
                ),
                SetOptions.merge()
            )
            .addOnSuccessListener {
                isLoading = false
                onAuthenticated(formattedPhone, selectedRole, selectedCity.ifBlank { "Peshawar" }, resolvedName)
            }
            .addOnFailureListener { error ->
                isLoading = false
                errorMessage = error.localizedMessage
                    ?: if (strings.isUrdu) "پروفائل محفوظ نہیں ہو سکی" else "Could not save your profile."
            }
    }

    fun acceptPhoneAuthResult(success: Boolean, message: String?) {
        isLoading = false
        if (success) {
            errorMessage = null
            phone = FirebaseAuth.getInstance().currentUser?.phoneNumber
                ?.removePrefix("+92")
                ?.let { "0$it" }
                ?: phone
            step = AuthStep.NAME
        } else {
            errorMessage = message
                ?: if (strings.isUrdu) "تصدیقی کوڈ درست نہیں" else "The verification code was not accepted."
        }
    }

    fun beginPhoneVerification() {
        if (!isValidPkMobilePhone(phone)) {
            errorMessage = if (strings.isUrdu) {
                "درست پاکستانی نمبر درج کریں (03XX-XXXXXXX)"
            } else {
                "Enter a valid Pakistani mobile number (03XX-XXXXXXX)."
            }
            return
        }
        val activity = context.findActivity()
        if (activity == null) {
            errorMessage = if (strings.isUrdu) "سائن اِن شروع نہیں ہو سکا" else "Unable to start phone verification."
            return
        }
        isLoading = true
        errorMessage = null
        val auth = FirebaseAuth.getInstance()
        val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
            override fun onVerificationCompleted(credential: com.google.firebase.auth.PhoneAuthCredential) {
                auth.signInWithCredential(credential)
                    .addOnCompleteListener { task ->
                        acceptPhoneAuthResult(
                            success = task.isSuccessful,
                            message = task.exception?.localizedMessage
                        )
                    }
            }

            override fun onVerificationFailed(error: com.google.firebase.FirebaseException) {
                isLoading = false
                errorMessage = error.localizedMessage
                    ?: if (strings.isUrdu) "کوڈ نہیں بھیجا جا سکا" else "Could not send the verification code."
            }

            override fun onCodeSent(
                sentVerificationId: String,
                token: PhoneAuthProvider.ForceResendingToken
            ) {
                verificationId = sentVerificationId
                isLoading = false
                step = AuthStep.CODE
            }
        }
        val options = PhoneAuthOptions.newBuilder(auth)
            .setPhoneNumber(formatPkPhone(phone).filterNot(Char::isWhitespace))
            .setTimeout(60L, TimeUnit.SECONDS)
            .setActivity(activity)
            .setCallbacks(callbacks)
            .build()
        PhoneAuthProvider.verifyPhoneNumber(options)
    }

    fun verifyCode() {
        if (verificationId.isBlank() || verificationCode.length != 6) {
            errorMessage = if (strings.isUrdu) "چھ ہندسوں کا کوڈ درج کریں" else "Enter the 6-digit verification code."
            return
        }
        isLoading = true
        errorMessage = null
        val credential = PhoneAuthProvider.getCredential(verificationId, verificationCode)
        FirebaseAuth.getInstance().signInWithCredential(credential)
            .addOnCompleteListener { task ->
                acceptPhoneAuthResult(
                    success = task.isSuccessful,
                    message = task.exception?.localizedMessage
                )
            }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        if (permissions.values.any { it }) {
            context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
        } else {
            errorMessage = if (strings.isUrdu) {
                "لوکیشن کی اجازت دیں یا دستی طور پر مقام منتخب کریں"
            } else {
                "Allow location access or choose your location manually."
            }
            manualLocation = true
        }
    }

    DisposableEffect(lifecycleOwner, context, step) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && step == AuthStep.LOCATION) {
                val locationManager = context.getSystemService(LocationManager::class.java)
                val locationEnabled = locationManager?.let {
                    it.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                        it.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
                } == true
                val hasLocationPermission =
                    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
                        android.content.pm.PackageManager.PERMISSION_GRANTED ||
                        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
                        android.content.pm.PackageManager.PERMISSION_GRANTED
                if (locationEnabled && hasLocationPermission) step = AuthStep.ROLE
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val title = when (step) {
        AuthStep.PHONE -> if (strings.isUrdu) "اپنا فون نمبر درج کریں" else "Enter your phone number"
        AuthStep.CODE -> if (strings.isUrdu) "تصدیقی کوڈ درج کریں" else "Enter verification code"
        AuthStep.NAME -> if (strings.isUrdu) "DrivoPK میں خوش آمدید! اپنا تعارف کروائیں" else "Welcome to DrivoPK! Please introduce yourself"
        AuthStep.LOCATION -> if (strings.isUrdu) "اپنی لوکیشن آن کریں" else "Turn your location on"
        AuthStep.ROLE -> if (strings.isUrdu) "آپ مسافر ہیں یا ڈرائیور؟" else "Are you a passenger or a driver?"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (step != AuthStep.PHONE) {
                Icon(
                    Icons.Rounded.ArrowBack,
                    contentDescription = if (strings.isUrdu) "واپس" else "Back",
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable {
                            step = when (step) {
                                AuthStep.CODE -> AuthStep.PHONE
                                AuthStep.NAME -> if (FirebaseAuth.getInstance().currentUser?.phoneNumber != null) AuthStep.CODE else AuthStep.PHONE
                                AuthStep.LOCATION -> AuthStep.NAME
                                AuthStep.ROLE -> AuthStep.LOCATION
                                AuthStep.PHONE -> AuthStep.PHONE
                            }
                        }
                        .padding(10.dp)
                )
            } else {
                Spacer(Modifier.size(42.dp))
            }
            LanguageTogglePill(strings = strings, onToggle = onToggleLanguage)
        }
        Spacer(Modifier.height(38.dp))
        Image(
            painter = painterResource(R.mipmap.ic_launcher),
            contentDescription = if (strings.isUrdu) "DrivoPK لوگو" else "DrivoPK logo",
            modifier = Modifier.size(82.dp).clip(RoundedCornerShape(22.dp))
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = "DrivoPK",
            color = SafarEmerald,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.ExtraBold
        )
        Spacer(Modifier.height(26.dp))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 3.dp
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)

                when (step) {
                    AuthStep.PHONE -> {
                        Text(
                            if (strings.isUrdu) "ہم آپ کو تصدیقی کوڈ بھیجیں گے" else "We'll send you a verification code",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = phone,
                            onValueChange = { raw -> phone = raw.filter(Char::isDigit).take(11) },
                            label = { Text(if (strings.isUrdu) "موبائل نمبر" else "Mobile number") },
                            leadingIcon = {
                                Text("🇵🇰 +92", fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 4.dp))
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            enabled = !isLoading,
                            modifier = Modifier.fillMaxWidth().testTag("phone_input")
                        )
                    }
                    AuthStep.CODE -> {
                        Text(
                            if (strings.isUrdu) "ہم نے $phone پر کوڈ بھیجا ہے" else "We sent a code to ${formatPkPhone(phone)}",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = verificationCode,
                            onValueChange = { verificationCode = it.filter(Char::isDigit).take(6) },
                            label = { Text(if (strings.isUrdu) "6 ہندسوں کا کوڈ" else "6-digit code") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            singleLine = true,
                            enabled = !isLoading,
                            modifier = Modifier.fillMaxWidth().testTag("verification_code_input")
                        )
                    }
                    AuthStep.NAME -> {
                        OutlinedTextField(
                            value = fullNameInput,
                            onValueChange = { fullNameInput = it },
                            label = { Text(if (strings.isUrdu) "پہلا نام" else "First name") },
                            leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                            singleLine = true,
                            enabled = !isLoading,
                            modifier = Modifier.fillMaxWidth().testTag("first_name_input")
                        )
                    }
                    AuthStep.LOCATION -> {
                        Text(
                            if (strings.isUrdu) "قریب کی سواریوں کے لیے لوکیشن ضروری ہے" else "Location helps us find nearby rides.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = {
                                locationPermissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            },
                            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("turn_on_location"),
                            colors = ButtonDefaults.buttonColors(containerColor = SafarLime, contentColor = SafarLimeInk)
                        ) {
                            Icon(Icons.Rounded.LocationOn, contentDescription = null)
                            Spacer(Modifier.size(8.dp))
                            Text(if (strings.isUrdu) "لوکیشن آن کریں" else "Turn on location", fontWeight = FontWeight.ExtraBold)
                        }
                        Button(
                            onClick = { manualLocation = !manualLocation },
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("choose_location_manually"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = MaterialTheme.colorScheme.onSurface
                            )
                        ) {
                            Text(if (strings.isUrdu) "مقام دستی طور پر منتخب کریں" else "Choose location manually")
                        }
                        if (manualLocation) {
                            PakistanData.majorCityHubs.take(12).forEach { city ->
                                val cityName = if (strings.isUrdu) city.nameUr else city.nameEn
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            selectedCity = city.nameEn
                                            step = AuthStep.ROLE
                                            errorMessage = null
                                        },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selectedCity == city.nameEn) SafarLime.copy(alpha = 0.3f) else MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Text(cityName, modifier = Modifier.padding(12.dp), fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                    AuthStep.ROLE -> {
                        Text(
                            if (strings.isUrdu) "آپ DrivoPK کیسے استعمال کرنا چاہیں گے؟" else "Choose how you want to use DrivoPK.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        listOf(
                            AppRole.PASSENGER to (if (strings.isUrdu) "مسافر" else "Passenger"),
                            AppRole.DRIVER to (if (strings.isUrdu) "ڈرائیور" else "Driver")
                        ).forEach { (role, label) ->
                            val active = role == selectedRole
                            Button(
                                onClick = {
                                    selectedRole = role
                                    finishAuthentication()
                                },
                                enabled = !isLoading,
                                modifier = Modifier.fillMaxWidth().height(56.dp)
                                    .testTag("choose_role_${role.name.lowercase()}"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (active) SafarLime else MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = if (active) SafarLimeInk else MaterialTheme.colorScheme.onSurface
                                )
                            ) {
                                Icon(
                                    if (role == AppRole.PASSENGER) Icons.Rounded.Person else Icons.Rounded.DirectionsCar,
                                    contentDescription = null
                                )
                                Spacer(Modifier.size(8.dp))
                                Text(label, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }

                errorMessage?.let {
                    Text(it, color = SafarRed, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }

                if (step != AuthStep.ROLE && step != AuthStep.LOCATION) {
                    Button(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            when (step) {
                                AuthStep.PHONE -> beginPhoneVerification()
                                AuthStep.CODE -> verifyCode()
                                AuthStep.NAME -> {
                                    if (fullNameInput.trim().length < 2) {
                                        errorMessage = if (strings.isUrdu) "اپنا پہلا نام درج کریں" else "Enter your first name."
                                    } else {
                                        errorMessage = null
                                        step = AuthStep.LOCATION
                                    }
                                }
                                AuthStep.LOCATION, AuthStep.ROLE -> Unit
                            }
                        },
                        enabled = !isLoading,
                        modifier = Modifier.fillMaxWidth().height(54.dp).testTag("auth_next"),
                        colors = ButtonDefaults.buttonColors(containerColor = SafarLime, contentColor = SafarLimeInk),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(if (isLoading) {
                            if (strings.isUrdu) "براہ کرم انتظار کریں..." else "Please wait..."
                        } else {
                            if (strings.isUrdu) "اگلا" else "Next"
                        }, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                    }
                }

                if (step == AuthStep.PHONE) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        HorizontalDivider(Modifier.weight(1f))
                        Text(if (strings.isUrdu) "یا" else "Or", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        HorizontalDivider(Modifier.weight(1f))
                    }
                    Button(
                        onClick = {
                            isLoading = true
                            errorMessage = null
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                scope = scope,
                                onAuthSuccess = {
                                    isLoading = false
                                    val displayName = FirebaseAuth.getInstance().currentUser?.displayName.orEmpty()
                                    if (fullNameInput.isBlank()) fullNameInput = displayName.substringBefore(" ")
                                    step = AuthStep.NAME
                                },
                                onAuthError = { message ->
                                    isLoading = false
                                    errorMessage = message
                                },
                                onAuthCancelled = {
                                    isLoading = false
                                }
                            )
                        },
                        enabled = !isLoading,
                        modifier = Modifier.fillMaxWidth().height(54.dp).testTag("google_signin_button"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        )
                    ) {
                        Text(
                            if (strings.isUrdu) "Google کے ساتھ جاری رکھیں" else "Continue with Google",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}
