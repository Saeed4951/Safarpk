package com.example.ui.screens

import android.content.Context
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.firebase.onGoogleSignInClicked
import com.example.localization.AppStrings
import com.example.model.AppRole
import com.example.model.formatPkPhone
import com.example.ui.components.LanguageTogglePill
import com.example.ui.theme.SafarEmerald
import com.example.ui.theme.SafarEmeraldVibrant
import com.example.ui.theme.SafarLime
import com.example.ui.theme.SafarLimeInk
import com.example.ui.theme.SafarRed
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions

@Composable
fun AuthScreen(
    strings: AppStrings,
    onToggleLanguage: () -> Unit,
    onAuthenticated: (phone: String, role: AppRole) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val haptics = LocalHapticFeedback.current

    var fullNameInput by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }
    var selectedRole by rememberSaveable { mutableStateOf(AppRole.PASSENGER) }
    var isLoading by rememberSaveable { mutableStateOf(false) }
    var errorMsg by rememberSaveable { mutableStateOf<String?>(null) }

    fun persistInitialProfile(formattedPhone: String) {
        val firebaseUser = FirebaseAuth.getInstance().currentUser
        val resolvedName = fullNameInput.trim().ifBlank {
            firebaseUser?.displayName?.trim().orEmpty()
        }.ifBlank { "SafarPK User" }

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
                .putBoolean("profile_completed", true)
                .apply()
        } catch (_: Exception) {
        }

        val uid = firebaseUser?.uid
        if (!uid.isNullOrBlank()) {
            try {
                FirebaseFirestore.getInstance()
                    .collection("users")
                    .document(uid)
                    .set(
                        mapOf(
                            "name" to resolvedName,
                            "fullName" to resolvedName,
                            "phone" to formattedPhone,
                            "role" to selectedRole.name.lowercase()
                        ),
                        SetOptions.merge()
                    )
            } catch (_: Exception) {
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_peshawar_banner_1797676213370),
                contentDescription = stringResource(R.string.cd_peshawar_banner),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                SafarEmerald.copy(alpha = 0.55f),
                                Color.Transparent,
                                SafarEmerald.copy(alpha = 0.92f)
                            )
                        )
                    )
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = SafarEmerald.copy(alpha = 0.85f)
                ) {
                    Text(
                        text = strings.optimizedBadge,
                        color = SafarLime,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
                LanguageTogglePill(strings = strings, onToggle = onToggleLanguage)
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 20.dp, end = 20.dp, bottom = 36.dp, top = 12.dp)
            ) {
                Text(
                    text = strings.appName,
                    color = SafarLime,
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = strings.welcomeTitle,
                    color = Color.White,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = strings.welcomeSubtitle,
                    color = Color.White.copy(alpha = 0.92f),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .offset(y = (-22).dp)
                .padding(horizontal = 16.dp),
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            shadowElevation = 6.dp
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = strings.selectRoleTitle,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                Row(

                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val roleItems = listOf(
                        Triple(AppRole.PASSENGER, strings.rolePassenger, Icons.Rounded.Person),
                        Triple(AppRole.DRIVER, strings.roleDriver, Icons.Rounded.DirectionsCar)
                    )
                    roleItems.forEach { (role, label, icon) ->
                        val active = role == selectedRole
                        val borderColor by animateColorAsState(
                            targetValue = if (active) SafarEmeraldVibrant else MaterialTheme.colorScheme.outlineVariant,
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            label = "auth_role_border"
                        )
                        val cardBg by animateColorAsState(
                            targetValue = if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            label = "auth_role_bg"
                        )
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("login_role_${role.name.lowercase()}")
                                .clip(RoundedCornerShape(14.dp))
                                .border(
                                    width = if (active) 2.dp else 1.dp,
                                    color = borderColor,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable(enabled = !isLoading) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selectedRole = role
                                },
                            color = cardBg,
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = label,
                                    tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = label,
                                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                OutlinedTextField(
                    value = fullNameInput,
                    onValueChange = { fullNameInput = it },
                    label = {
                        Text(
                            if (strings.isUrdu) "پورا نام (لازمی)" else "Full Name • پورا نام"
                        )
                    },
                    placeholder = { Text("e.g. Saeed Ur Rehman") },
                    leadingIcon = {
                        Icon(
                            Icons.Rounded.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    singleLine = true,
                    enabled = !isLoading,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("full_name_input")
                )

                Spacer(Modifier.height(10.dp))

                OutlinedTextField(
                    value = phone,
                    onValueChange = { raw -> phone = raw.filter { c -> c.isDigit() }.take(11) },
                    label = {
                        Text(
                            if (strings.isUrdu) "موبائل نمبر (لازمی)" else "Mobile Number • موبائل نمبر"
                        )
                    },
                    placeholder = { Text(strings.phoneHint) },
                    prefix = {
                        Text(
                            text = "+92 ",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    },
                    leadingIcon = {
                        Icon(
                            Icons.Rounded.PhoneAndroid,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    singleLine = true,
                    enabled = !isLoading,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("phone_input")
                )

                Spacer(Modifier.height(12.dp))

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.CloudDone,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (strings.isUrdu) {
                                "آپ کا نام، رائیڈز اور والیٹ محفوظ طریقے سے کلاؤڈ پر محفوظ رہیں گے"
                            } else {
                                "Your name, rides & wallet sync securely in real time"
                            },
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )
                    }
                }

                if (errorMsg != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = errorMsg!!,
                        color = SafarRed,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Start
                    )
                }

                Spacer(Modifier.height(18.dp))

                Button(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        if (fullNameInput.trim().length < 2) {
                            errorMsg = if (strings.isUrdu) {
                                "براہ کرم اپنا پورا نام درج کریں"
                            } else {
                                "Please enter your full name • پورا نام درج کریں"
                            }
                            return@Button
                        }
                        val trimmedPhone = phone.trim()
                        if (!com.example.model.isValidPkMobilePhone(trimmedPhone)) {
                            errorMsg = if (strings.isUrdu) {
                                "درست پاکستانی نمبر درج کریں (03XX-XXXXXXX)"
                            } else {
                                "Enter a valid Pakistani mobile number (03XX-XXXXXXX)"
                            }
                            return@Button
                        }
                        errorMsg = null
                        isLoading = true
                        val formatted = formatPkPhone(trimmedPhone)
                        onGoogleSignInClicked(
                            context = context,
                            credentialManager = credentialManager,
                            scope = scope,
                            onAuthSuccess = {
                                persistInitialProfile(formatted)
                                isLoading = false
                                onAuthenticated(formatted, selectedRole)
                            },
                            onAuthError = { _ ->
                                FirebaseAuth.getInstance().signInAnonymously()
                                    .addOnCompleteListener { task ->
                                        isLoading = false
                                        if (task.isSuccessful) {
                                            persistInitialProfile(formatted)

                                                                modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val roleItems = listOf(
                        Triple(AppRole.PASSENGER, strings.rolePassenger, Icons.Rounded.Person),
                        Triple(AppRole.DRIVER, strings.roleDriver, Icons.Rounded.DirectionsCar)
                    )
                    roleItems.forEach { (role, label, icon) ->
                        val active = role == selectedRole
                        val borderColor by animateColorAsState(
                            targetValue = if (active) SafarEmeraldVibrant else MaterialTheme.colorScheme.outlineVariant,
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            label = "auth_role_border"
                        )
                        val cardBg by animateColorAsState(
                            targetValue = if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            label = "auth_role_bg"
                        )
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("login_role_${role.name.lowercase()}")
                                .clip(RoundedCornerShape(14.dp))
                                .border(
                                    width = if (active) 2.dp else 1.dp,
                                    color = borderColor,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable(enabled = !isLoading) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selectedRole = role
                                },
                            color = cardBg,
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = label,
                                    tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = label,
                                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                OutlinedTextField(
                    value = fullNameInput,
                    onValueChange = { fullNameInput = it },
                    label = {
                        Text(
                            if (strings.isUrdu) "پورا نام (لازمی)" else "Full Name • پورا نام"
                        )
                    },
                    placeholder = { Text("e.g. Saeed Ur Rehman") },
                    leadingIcon = {
                        Icon(
                            Icons.Rounded.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    singleLine = true,
                    enabled = !isLoading,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("full_name_input")
                )

                Spacer(Modifier.height(10.dp))

                OutlinedTextField(
                    value = phone,
                    onValueChange = { raw -> phone = raw.filter { c -> c.isDigit() }.take(11) },
                    label = {
                        Text(
                            if (strings.isUrdu) "موبائل نمبر (لازمی)" else "Mobile Number • موبائل نمبر"
                        )
                    },
                    placeholder = { Text(strings.phoneHint) },
                    prefix = {
                        Text(
                            text = "+92 ",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    },
                    leadingIcon = {
                        Icon(
                            Icons.Rounded.PhoneAndroid,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    singleLine = true,
                    enabled = !isLoading,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("phone_input")
                )

                Spacer(Modifier.height(12.dp))

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.CloudDone,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (strings.isUrdu) {
                                "آپ کا نام، رائیڈز اور والیٹ محفوظ طریقے سے کلاؤڈ پر محفوظ رہیں گے"
                            } else {
                                "Your name, rides & wallet sync securely in real time"
                            },
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )
                    }
                }

                if (errorMsg != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = errorMsg!!,
                        color = SafarRed,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Start
                    )
                }

                Spacer(Modifier.height(18.dp))

                Button(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        if (fullNameInput.trim().length < 2) {
                            errorMsg = if (strings.isUrdu) {
                                "براہ کرم اپنا پورا نام درج کریں"
                            } else {
                                "Please enter your full name • پورا نام درج کریں"
                            }
                            return@Button
                        }
                        val trimmedPhone = phone.trim()
                        if (!com.example.model.isValidPkMobilePhone(trimmedPhone)) {
                            errorMsg = if (strings.isUrdu) {
                                "درست پاکستانی نمبر درج کریں (03XX-XXXXXXX)"
                            } else {
                                "Enter a valid Pakistani mobile number (03XX-XXXXXXX)"
                            }
                            return@Button
                        }
                        errorMsg = null
                        isLoading = true
                        val formatted = formatPkPhone(trimmedPhone)
                        onGoogleSignInClicked(
                            context = context,
                            credentialManager = credentialManager,
                            scope = scope,
                            onAuthSuccess = {
                                persistInitialProfile(formatted)
                                isLoading = false
                                onAuthenticated(formatted, selectedRole)
                            },
                            onAuthError = { _ ->
                                FirebaseAuth.getInstance().signInAnonymously()
                                    .addOnCompleteListener { task ->
                                        isLoading = false
                                        if (task.isSuccessful) {
                                            persistInitialProfile(formatted)
                                            onAuthenticated(formatted, selectedRole)
                                        } else {
                                            errorMsg = task.exception?.localizedMessage ?: "Login failed"
                                        }
                                    }
                            },
                            onAuthCancelled = {
                                FirebaseAuth.getInstance().signInAnonymously()
                                    .addOnCompleteListener { task ->
                                        isLoading = false
                                        if (task.isSuccessful) {
                                            persistInitialProfile(formatted)
                                            onAuthenticated(formatted, selectedRole)
                                        } else {
                                            errorMsg = task.exception?.localizedMessage ?: "Login failed"
                                        }
                                    }
                            }
                        )
                    },
                    enabled = !isLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("google_signin_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SafarLime,
                        contentColor = SafarLimeInk
                    )
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = SafarLimeInk,
                            strokeWidth = 2.5.dp
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = if (strings.isUrdu) "سائن اِن ہو رہا ہے..." else "Signing in...",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.AccountCircle,
                            contentDescription = stringResource(R.string.cd_google_signin),
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = if (strings.isUrdu) "Google کے ساتھ سائن اِن کریں" else "Sign in with Google",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

