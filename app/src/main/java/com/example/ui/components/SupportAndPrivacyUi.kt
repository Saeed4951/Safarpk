package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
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
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.SafarEmerald
import com.example.ui.theme.SafarLime
import com.example.ui.theme.SafarLimeInk
import java.net.URLEncoder

const val SAFARPK_SUPPORT_EMAIL = "saeedlkurram@gmail.com"

/**
 * Opens WhatsApp Customer Support with a pre-filled SafarPK message.
 * Uses `support_whatsapp_number` from strings.xml if configured (digits only, e.g. 923001234567),
 * otherwise lets the user send the message via WhatsApp chooser cleanly.
 */
fun openWhatsAppSupport(context: Context, isUrdu: Boolean) {
    val rawNumber = runCatching {
        context.getString(R.string.support_whatsapp_number).filter { it.isDigit() }
    }.getOrDefault("")
    val msg = if (isUrdu) {
        "السلام علیکم SafarPK سپورٹ! مجھے اپنی رائیڈ / اکاؤنٹ کے بارے میں مدد درکار ہے۔"
    } else {
        "Assalam-o-Alaikum SafarPK Support! I need help with my ride or account."
    }
    val encoded = URLEncoder.encode(msg, "UTF-8")
    val url = if (rawNumber.length >= 10) {
        "https://wa.me/$rawNumber?text=$encoded"
    } else {
        "https://wa.me/?text=$encoded"
    }
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK
    }
    runCatching { context.startActivity(intent) }.onFailure {
        Toast.makeText(
            context,
            if (isUrdu) "WhatsApp دستیاب نہیں ہے • ای میل سے رابطہ کریں"
            else "WhatsApp not installed — please email $SAFARPK_SUPPORT_EMAIL",
            Toast.LENGTH_LONG
        ).show()
    }
}

fun openSupportEmail(context: Context) {
    val intent = Intent(Intent.ACTION_SENDTO).apply {
        data = Uri.parse("mailto:$SAFARPK_SUPPORT_EMAIL")
        putExtra(Intent.EXTRA_SUBJECT, "SafarPK Support Request")
        flags = Intent.FLAG_ACTIVITY_NEW_TASK
    }
    runCatching { context.startActivity(intent) }
}

/**
 * Clean bilingual Privacy Policy modal required for commercial launch & Play Store compliance.
 */
@Composable
fun PrivacyPolicyDialog(
    isUrdu: Boolean,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.PrivacyTip,
                contentDescription = null,
                tint = SafarEmerald,
                modifier = Modifier.size(28.dp)
            )
        },
        title = {
            Text(
                text = if (isUrdu) "رازداری کی پالیسی (Privacy Policy)" else "SafarPK Privacy Policy",
                fontWeight = FontWeight.ExtraBold,
                fontSize = 17.sp
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (isUrdu) {
                    PolicySection(
                        title = "1. کون سا ڈیٹا محفوظ ہوتا ہے؟",
                        body = "سفر پی کے صرف ضروری معلومات محفوظ کرتا ہے: گوگل سائن ان کا نام/ای میل، موبائل نمبر، پک اپ اور منزل کی لوکیشن، اور ڈرائیور رجسٹریشن کی تصدیقی تفصیلات (گاڑی نمبر، لائسنس اور شناختی کارڈ نمبر صرف ایڈمن کی منظوری کے لیے خفیہ رکھے جاتے ہیں)۔"
                    )
                    PolicySection(
                        title = "2. لوکیشن اور بیک گراؤنڈ سروس",
                        body = "لوکیشن صرف قریب کے ڈرائیورز تلاش کرنے اور درست کرایہ نکالنے کے لیے استعمال ہوتی ہے۔ بیک گراؤنڈ سروس اور چھوٹا فلوٹنگ آئیکن صرف آپ کی اجازت اور فعال سفر یا آن لائن ڈرائیور موڈ کے دوران ہی چلتا ہے۔"
                    )
                    PolicySection(
                        title = "3. تصاویر اور رسیدیں",
                        body = "EasyPaisa / JazzCash رسید کی تصویر صرف اینڈرائیڈ Photo Picker سے آپ کی مرضی سے لی جاتی ہے اور ایڈمن کے والیٹ منظوری کے لیے محفوظ کی جاتی ہے۔ ہم آپ کی گیلری تک خودکار رسائی نہیں مانگتے۔"
                    )
                    PolicySection(
                        title = "4. ڈیٹا تحفظ اور رابطہ",
                        body = "آپ کا ڈیٹا کبھی بھی کسی اشتہاری کمپنی کو فروخت نہیں کیا جاتا۔ اکاؤنٹ یا ڈیٹا ڈیلیٹ کروانے یا شکایت کے لیے نیچے سپورٹ بٹن سے رابطہ کریں: $SAFARPK_SUPPORT_EMAIL"
                    )
                } else {
                    PolicySection(
                        title = "1. Information We Collect",
                        body = "SafarPK collects only what is needed to run rides safely: Google account name/email, Pakistani mobile number, pickup/drop-off locations, and trip messages. Driver CNIC and license numbers are stored in a restricted private record visible only to verified Admin staff."
                    )
                    PolicySection(
                        title = "2. Location & Background Mode",
                        body = "Location is used solely to match riders with nearby drivers and calculate fair PKR fares. The foreground background service and optional floating shortcut bubble run only while a driver is Online or a ride is active, and you can stop them anytime."
                    )
                    PolicySection(
                        title = "3. Top-Up Receipt Images",
                        body = "Wallet top-up screenshots are picked strictly through the zero-permission Android Photo Picker, compressed automatically on your device, and used only to verify EasyPaisa / JazzCash payments."
                    )
                    PolicySection(
                        title = "4. Security & Data Deletion",
                        body = "We never sell personal data to third-party advertisers. All data transfers are encrypted via Firebase. To request account or data deletion, contact $SAFARPK_SUPPORT_EMAIL or reach WhatsApp Customer Support below."
                    )
                }

                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { openWhatsAppSupport(context, isUrdu) },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF16A34A),
                            contentColor = Color.White
                        ),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("privacy_whatsapp_btn")
                    ) {
                        Icon(Icons.Rounded.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = if (isUrdu) "WhatsApp" else "WhatsApp",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    OutlinedButton(
                        onClick = { openSupportEmail(context) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("privacy_email_btn")
                    ) {
                        Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = if (isUrdu) "ای میل" else "Email",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SafarLime,
                    contentColor = SafarLimeInk
                ),
                modifier = Modifier.testTag("privacy_close_btn")
            ) {
                Text(
                    text = if (isUrdu) "سمجھ گیا" else "Got It",
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    )
}

@Composable
private fun PolicySection(title: String, body: String) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
            text = title,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 12.5.sp,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = body,
            fontSize = 11.5.sp,
            lineHeight = 16.5.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
