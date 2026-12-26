package com.example.ui.components
import androidx.compose.animation.core.*
import androidx.compose.ui.graphics.graphicsLayer

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BubbleChart
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.localization.AppStrings
import com.example.service.SafarBackgroundPrefs
import com.example.ui.theme.SafarEmerald
import com.example.ui.theme.SafarEmeraldVibrant
import com.example.ui.theme.SafarLime
import com.example.ui.theme.SafarLimeInk
import com.example.ui.util.NetworkConnectionState

/**
 * Reusable live signal banner for Pakistan 3G/4G drops:
 * - Shows amber auto-reconnecting bar + instant Retry action when OFFLINE
 * - Shows brief green "Signal restored • Synced" confirmation when RECONNECTED
 */
@Composable
fun SignalStatusBanner(
    connectionState: NetworkConnectionState,
    isUrdu: Boolean,
    onRetryClick: () -> Unit,
    rounded: Boolean = false,
    modifier: Modifier = Modifier
) {
    val visible = connectionState != NetworkConnectionState.ONLINE
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
        modifier = modifier
    ) {
        val isOffline = connectionState == NetworkConnectionState.OFFLINE
        val bgColor = if (isOffline) Color(0xFF92400E) else Color(0xFF15803D)
        val shape = if (rounded) RoundedCornerShape(12.dp) else RoundedCornerShape(0.dp)

        Surface(
            color = bgColor,
            shape = shape,
            shadowElevation = if (rounded) 4.dp else 0.dp,
            modifier = Modifier.fillMaxWidth().testTag(
                if (isOffline) "signal_offline_banner" else "signal_reconnected_banner"
            )
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (isOffline) Icons.Rounded.WifiOff else Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = if (isOffline) {
                            if (isUrdu) "سگنل کمزور • خودکار دوبارہ رابطہ ہو رہا ہے..."
                            else "Signal lost • Auto-reconnecting..."
                        } else {
                            if (isUrdu) "سگنل بحال ہو گیا • ڈیٹا سنک ہو گیا!"
                            else "Back online • Synced!"
                        },
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    if (isOffline) {
                        Surface(
                            color = Color.White.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onRetryClick() }
                                .testTag("network_retry_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = stringResource(R.string.cd_retry_connection),
                                    tint = Color.White,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = if (isUrdu) "کوشش" else "Retry",
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }
                if (isOffline) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth().height(2.dp),
                        color = SafarLime,
                        trackColor = Color(0xFF78350F)
                    )
                }
            }
        }
    }
}

/**
 * Compact settings card allowing drivers (and passengers on active trips) to keep SafarPK
 * alive in the background and show a small draggable SafarPK floating icon on screen
 * when switching to WhatsApp, Maps, or the phone home screen.
 */
@Composable
fun BackgroundAndBubbleCard(
    strings: AppStrings,
    connectionState: NetworkConnectionState,
    bgEnabled: Boolean,
    bubbleEnabled: Boolean,
    onToggleBg: (Boolean) -> Unit,
    onToggleBubble: (Boolean) -> Unit,
    onRetryNetwork: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasOverlayPermission by remember {
        mutableStateOf(SafarBackgroundPrefs.canDrawOverlays(context))
    }
    var showOverlayDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }

    // Refresh permission badge immediately when returning from Android Settings
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasOverlayPermission = SafarBackgroundPrefs.canDrawOverlays(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val isOnline = connectionState != NetworkConnectionState.OFFLINE
    val signalDotColor = when (connectionState) {
        NetworkConnectionState.ONLINE -> SafarEmeraldVibrant
        NetworkConnectionState.RECONNECTED -> Color(0xFF16A34A)
        NetworkConnectionState.OFFLINE -> Color(0xFFD97706)
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
            .testTag("background_bubble_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header + Live Signal pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(SafarEmerald.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BubbleChart,
                            contentDescription = null,
                            tint = SafarEmerald,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Column {
                        Text(
                            text = if (strings.isUrdu) "بیک گراؤنڈ اور فلوٹنگ آئیکن" else "Background & Floating Icon",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp
                        )
                        Text(
                            text = if (strings.isUrdu) "سگنل خودکار بحالی اور اسکرین ببل" else "Auto-reconnect & screen shortcut",
                            fontSize = 10.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Live Signal Badge
                Surface(
                    shape = RoundedCornerShape(50),
                    color = signalDotColor.copy(alpha = 0.14f),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { if (!isOnline) onRetryNetwork() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (isOnline) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                            contentDescription = null,
                            tint = signalDotColor,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = when (connectionState) {
                                NetworkConnectionState.ONLINE -> if (strings.isUrdu) "آن لائن" else "Live"
                                NetworkConnectionState.RECONNECTED -> if (strings.isUrdu) "بحال!" else "Synced"
                                NetworkConnectionState.OFFLINE -> if (strings.isUrdu) "دوبارہ..." else "Retry"
                            },
                            color = signalDotColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            // Toggle 1: Background Active Mode
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = if (strings.isUrdu) "بیک گراؤنڈ میں آن لائن رکھیں" else "Keep running in background",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                    Text(
                        text = if (strings.isUrdu) {
                            "ایپ بدلنے یا اسکرین بند ہونے پر بھی سگنل اور رائیڈز جڑے رہیں"
                        } else {
                            "Stay connected to rides & auto-reconnect when switching apps"
                        },
                        fontSize = 10.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 14.sp
                    )
                }
                Switch(
                    checked = bgEnabled,
                    onCheckedChange = onToggleBg,
                    modifier = Modifier.testTag("bg_mode_switch"),
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = SafarLimeInk,
                        checkedTrackColor = SafarLime
                    )
                )
            }

            // Toggle 2: Floating Quick-Return Bubble Icon
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = if (strings.isUrdu) "اسکرین پر چھوٹا آئیکن دکھائیں" else "Show floating icon on screen",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                    Text(
                        text = if (hasOverlayPermission) {
                            if (strings.isUrdu) {
                                "اجازت فعال ہے • دوسری ایپ کھولنے پر چھوٹا ببل نظر آئے گا"
                            } else {
                                "Allowed • Small SafarPK bubble appears when you switch apps"
                            }
                        } else {
                            if (strings.isUrdu) {
                                "اجازت درکار ہے • آن کریں اور 'Display over other apps' کی اجازت دیں"
                            } else {
                                "Permission needed • Tap to allow 'Display over other apps'"
                            }
                        },
                        fontSize = 10.5.sp,
                        color = if (hasOverlayPermission) SafarEmeraldVibrant else Color(0xFFD97706),
                        lineHeight = 14.sp
                    )
                }
                Switch(
                    checked = bubbleEnabled && hasOverlayPermission,
                    onCheckedChange = { wantOn ->
                        if (wantOn && !SafarBackgroundPrefs.canDrawOverlays(context)) {
                            showOverlayDialog = true
                        } else {
                            onToggleBubble(wantOn)
                        }
                    },
                    modifier = Modifier.testTag("floating_bubble_switch"),
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = SafarLimeInk,
                        checkedTrackColor = SafarLime
                    )
                )
            }

            if (!hasOverlayPermission) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SafarLime.copy(alpha = 0.25f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { showOverlayDialog = true }
                        .testTag("floating_bubble_allow_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = null,
                            tint = SafarLimeInk,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (strings.isUrdu) "فلوٹنگ آئیکن کی اجازت دیں" else "Allow Floating Bubble Icon",
                            color = SafarLimeInk,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            // Compact Support & Privacy Row for Drivers
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF16A34A).copy(alpha = 0.12f),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { openWhatsAppSupport(context, strings.isUrdu) }
                        .testTag("driver_whatsapp_support_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Chat,
                            contentDescription = null,
                            tint = Color(0xFF16A34A),
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = if (strings.isUrdu) "واٹس ایپ سپورٹ" else "WhatsApp Support",
                            color = Color(0xFF15803D),
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { showPrivacyDialog = true }
                        .testTag("driver_privacy_policy_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PrivacyTip,
                            contentDescription = null,
                            tint = SafarEmerald,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = if (strings.isUrdu) "رازداری پالیسی" else "Privacy Policy",
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }
    }

    if (showPrivacyDialog) {
        PrivacyPolicyDialog(
            isUrdu = strings.isUrdu,
            onDismiss = { showPrivacyDialog = false }
        )
    }

    if (showOverlayDialog) {
        AlertDialog(
            onDismissRequest = { showOverlayDialog = false },
            title = {
                Text(
                    text = if (strings.isUrdu) "فلوٹنگ آئیکن کی اجازت" else "Enable Floating SafarPK Icon",
                    fontWeight = FontWeight.ExtraBold
                )
            },
            text = {
                Text(
                    text = if (strings.isUrdu) {
                        "جب آپ ڈرائیور آن لائن یا سفر کے دوران WhatsApp یا دوسری ایپ کھولتے ہیں، تو اسکرین پر SafarPK کا ایک چھوٹا گول آئیکن کھل جاتا ہے۔ اسے دبا کر فوراً واپس آ سکتے ہیں۔ اگلی سیٹنگ میں 'SafarPK' کے سامنے اجازت آن کر دیں۔"
                    } else {
                        "When you switch to WhatsApp, Maps, or another app while online or on a trip, a small draggable SafarPK icon stays on your screen so you can tap back in one second. Turn on 'Allow display over other apps' for SafarPK in Settings."
                    },
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showOverlayDialog = false
                        onToggleBubble(true)
                        openOverlayPermissionSettings(context)
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SafarLime,
                        contentColor = SafarLimeInk
                    )
                ) {
                    Text(
                        text = if (strings.isUrdu) "سیٹنگز کھولیں" else "Open Settings",
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showOverlayDialog = false }) {
                    Text(if (strings.isUrdu) "بعد میں" else "Not now")
                }
            }
        )
    }
}

fun openOverlayPermissionSettings(context: Context) {
    runCatching {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}")
        ).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(intent)
    }.onFailure {
        runCatching {
            val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:${context.packageName}")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(fallback)
        }
    }
}
