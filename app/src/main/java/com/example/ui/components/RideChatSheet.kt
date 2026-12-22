package com.example.ui.components

import android.media.MediaPlayer
import android.media.MediaRecorder
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.db.RideMessageEntity
import com.example.data.db.RIDE_VOICE_MESSAGE_PREFIX
import com.example.localization.AppStrings
import com.example.ui.theme.SafarEmerald
import com.example.ui.theme.SafarLime
import com.example.ui.theme.SafarLimeInk
import com.example.ui.theme.SafarRed
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.io.File
import java.io.IOException

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RideChatBottomSheet(
    strings: AppStrings,
    currentRole: String, // "PASSENGER" or "DRIVER"
    peerName: String,
    messages: List<RideMessageEntity>,
    onSend: (String) -> Unit,
    onDismiss: () -> Unit,
    phoneNumber: String? = null,
    onCall: () -> Unit = {}
) {
    var draft by remember { mutableStateOf("") }
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val listState = rememberLazyListState()
    val timeFormatter = remember { SimpleDateFormat("hh:mm a", Locale.getDefault()) }
    var recorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var recordingFile by remember { mutableStateOf<File?>(null) }
    var playbackPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var playbackFile by remember { mutableStateOf<File?>(null) }
    var recordingError by remember { mutableStateOf<String?>(null) }

    fun finishRecording() {
        val activeRecorder = recorder ?: return
        recorder = null
        val file = recordingFile
        recordingFile = null
        val recorded = try {
            activeRecorder.stop()
            true
        } catch (_: RuntimeException) {
            false
        } finally {
            activeRecorder.release()
        }
        if (recorded && file != null && file.length() in 1L..90_000L) {
            try {
                val encoded = Base64.encodeToString(file.readBytes(), Base64.NO_WRAP)
                if (encoded.length <= 120_000 - RIDE_VOICE_MESSAGE_PREFIX.length) {
                    onSend(RIDE_VOICE_MESSAGE_PREFIX + encoded)
                    recordingError = null
                } else {
                    recordingError = if (strings.isUrdu) "وائس پیغام بہت بڑا ہے" else "Voice message is too large"
                }
            } catch (error: IOException) {
                recordingError = error.localizedMessage ?: if (strings.isUrdu) {
                    "ریکارڈنگ محفوظ نہیں ہو سکی"
                } else {
                    "Could not save voice recording"
                }
            }
        } else {
            recordingError = if (strings.isUrdu) "آواز ریکارڈ نہیں ہو سکی" else "Could not record voice message"
        }
        file?.delete()
    }

    fun startRecording() {
        if (recorder != null) return
        val file = try {
            File.createTempFile("safar_voice_", ".m4a", context.cacheDir)
        } catch (error: IOException) {
            recordingError = error.localizedMessage ?: if (strings.isUrdu) {
                "ریکارڈنگ شروع نہیں ہو سکی"
            } else {
                "Could not start recording"
            }
            return
        }
        val newRecorder = MediaRecorder()
        try {
            newRecorder.setAudioSource(MediaRecorder.AudioSource.MIC)
            newRecorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            newRecorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            newRecorder.setAudioEncodingBitRate(24_000)
            newRecorder.setAudioSamplingRate(22_050)
            newRecorder.setMaxDuration(15_000)
            newRecorder.setOutputFile(file.absolutePath)
            newRecorder.setOnInfoListener { _, what, _ ->
                if (what == MediaRecorder.MEDIA_RECORDER_INFO_MAX_DURATION_REACHED) finishRecording()
            }
            newRecorder.prepare()
            newRecorder.start()
            recordingFile = file
            recorder = newRecorder
            recordingError = null
        } catch (error: IOException) {
            newRecorder.release()
            file.delete()
            recordingError = error.localizedMessage ?: if (strings.isUrdu) {
                "ریکارڈنگ شروع نہیں ہو سکی"
            } else {
                "Could not start recording"
            }
        } catch (error: RuntimeException) {
            newRecorder.release()
            file.delete()
            recordingError = error.localizedMessage ?: if (strings.isUrdu) {
                "ریکارڈنگ شروع نہیں ہو سکی"
            } else {
                "Could not start recording"
            }
        }
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startRecording()
        else recordingError = if (strings.isUrdu) {
            "وائس پیغام کے لیے مائیکروفون کی اجازت درکار ہے"
        } else {
            "Microphone permission is required for voice messages"
        }
    }

    fun toggleRecording() {
        if (recorder != null) {
            finishRecording()
        } else if (
            androidx.core.content.ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.RECORD_AUDIO
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            startRecording()
        } else {
            audioPermissionLauncher.launch(android.Manifest.permission.RECORD_AUDIO)
        }
    }

    fun playVoiceMessage(message: RideMessageEntity) {
        playbackPlayer?.release()
        playbackFile?.delete()
        playbackPlayer = null
        playbackFile = null
        var newFile: File? = null
        try {
            val payload = message.text.removePrefix(RIDE_VOICE_MESSAGE_PREFIX)
            val audio = Base64.decode(payload, Base64.NO_WRAP)
            val file = File.createTempFile("safar_playback_", ".m4a", context.cacheDir)
            newFile = file
            file.writeBytes(audio)
            val player = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                setOnCompletionListener {
                    it.release()
                    if (playbackPlayer === it) playbackPlayer = null
                    file.delete()
                    if (playbackFile == file) playbackFile = null
                }
                prepare()
                start()
            }
            playbackFile = file
            playbackPlayer = player
            recordingError = null
        } catch (error: IOException) {
            newFile?.delete()
            recordingError = error.localizedMessage ?: if (strings.isUrdu) "آڈیو چل نہیں سکی" else "Could not play audio"
        } catch (error: IllegalArgumentException) {
            newFile?.delete()
            recordingError = error.localizedMessage ?: if (strings.isUrdu) "آڈیو چل نہیں سکی" else "Could not play audio"
        } catch (error: IllegalStateException) {
            newFile?.delete()
            recordingError = error.localizedMessage ?: if (strings.isUrdu) "آڈیو چل نہیں سکی" else "Could not play audio"
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            recorder?.let { active ->
                try {
                    active.stop()
                } catch (_: RuntimeException) {
                    // A recording may be too short to finalize when the sheet closes.
                }
                active.release()
            }
            recordingFile?.delete()
            playbackPlayer?.release()
            playbackFile?.delete()
        }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    val quickReplies = if (strings.isUrdu) {
        listOf(
            "میں گیٹ پر باہر ہوں",
            "۲ منٹ میں پہنچ رہا ہوں",
            "چند منٹ میں پہنچ رہا ہوں",
            "۵ منٹ میں پہنچ رہا ہوں",
            "براہِ کرم صحیح نشانِ راہ بتائیں"
        )
    } else {
        listOf(
            "I am outside at the gate",
            "Arriving in 2 mins",
            "Arriving in few minutes",
            "Arriving in 5 minutes",
            "Please share exact landmark"
        )
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = strings.chatTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = peerName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = strings.closeBtn)
                }
            }

            Spacer(Modifier.height(8.dp))

            // Messages list with smooth auto-scroll & timestamps
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 170.dp, max = 290.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (messages.isEmpty()) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 36.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ChatBubbleOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                                modifier = Modifier.size(30.dp)
                            )
                            Text(
                                text = if (strings.isUrdu) "بات چیت شروع کریں..." else "Start chatting live...",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                } else {
                    items(messages, key = { it.id }) { msg ->
                        val isMe = msg.senderRole == currentRole
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = if (isMe) Arrangement.End else Arrangement.Start
                        ) {
                            Surface(
                                shape = RoundedCornerShape(
                                    topStart = 14.dp,
                                    topEnd = 14.dp,
                                    bottomStart = if (isMe) 14.dp else 4.dp,
                                    bottomEnd = if (isMe) 4.dp else 14.dp
                                ),
                                color = if (isMe) SafarEmerald else MaterialTheme.colorScheme.surface,
                                shadowElevation = 1.dp,
                                modifier = Modifier.widthIn(max = 260.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = msg.senderName,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isMe) SafarLime else MaterialTheme.colorScheme.primary
                                    )
                                    if (msg.text.startsWith(RIDE_VOICE_MESSAGE_PREFIX)) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (isMe) SafarLime.copy(alpha = 0.18f)
                                            else MaterialTheme.colorScheme.primaryContainer,
                                            onClick = { playVoiceMessage(msg) }
                                        ) {
                                            Text(
                                                text = "▶ Voice Message",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isMe) Color.White else MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                            )
                                        }
                                    } else {
                                        Text(
                                            text = msg.text,
                                            fontSize = 13.sp,
                                            color = if (isMe) Color.White else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    Text(
                                        text = timeFormatter.format(Date(msg.timestamp)),
                                        fontSize = 9.sp,
                                        color = if (isMe) Color.White.copy(alpha = 0.7f)
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.align(Alignment.End)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            if (!phoneNumber.isNullOrBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Button(
                        onClick = onCall,
                        modifier = Modifier.testTag("ride_chat_call_button")
                    ) {
                        Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(if (strings.isUrdu) "کال" else "Call")
                    }
                }
            }
            recordingError?.let {
                Text(it, color = MaterialTheme.colorScheme.error, fontSize = 11.sp)
            }

            // Quick replies row (dark-mode readable + 48.dp touch target)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                quickReplies.forEach { reply ->
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                                RoundedCornerShape(50)
                            )
                            .clip(RoundedCornerShape(50))
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSend(reply)
                            }
                    ) {
                        Text(
                            text = reply,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = { Text(strings.chatPlaceholder, fontSize = 13.sp) },
                    trailingIcon = {
                        val isRecording = recorder != null
                        val micTransition = rememberInfiniteTransition(label = "chat_mic_pulse")
                        val micScale by micTransition.animateFloat(
                            initialValue = 1f,
                            targetValue = 1.15f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(
                                    durationMillis = if (isRecording) 520 else 1000,
                                    easing = FastOutSlowInEasing
                                ),
                                repeatMode = RepeatMode.Reverse
                            ),
                            label = "chat_mic_scale"
                        )
                        val glowAlpha by micTransition.animateFloat(
                            initialValue = if (isRecording) 0.3f else 0.12f,
                            targetValue = if (isRecording) 0.58f else 0.28f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(
                                    durationMillis = if (isRecording) 520 else 1000,
                                    easing = FastOutSlowInEasing
                                ),
                                repeatMode = RepeatMode.Reverse
                            ),
                            label = "chat_mic_glow"
                        )
                        val micColor = if (isRecording) SafarRed else SafarLime

                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .scale(micScale)
                                .shadow(
                                    elevation = if (isRecording) 12.dp else 7.dp,
                                    shape = CircleShape,
                                    ambientColor = micColor,
                                    spotColor = micColor
                                )
                                .clip(CircleShape)
                                .background(micColor.copy(alpha = glowAlpha))
                                .clickable(
                                    role = Role.Button,
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        toggleRecording()
                                    }
                                )
                                .testTag("voice_record_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(micColor),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Mic,
                                    contentDescription = if (isRecording) {
                                        if (strings.isUrdu) "ریکارڈنگ روکیں" else "Stop recording"
                                    } else {
                                        if (strings.isUrdu) "وائس پیغام ریکارڈ کریں" else "Record voice message"
                                    },
                                    tint = if (isRecording) Color.White else SafarLimeInk,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_message_input")
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SafarLime,
                    shadowElevation = 2.dp,
                    onClick = {
                        if (draft.isNotBlank()) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSend(draft)
                            draft = ""
                        }
                    },
                    modifier = Modifier.size(52.dp).testTag("chat_send_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = strings.sendBtn,
                            tint = SafarLimeInk,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}
