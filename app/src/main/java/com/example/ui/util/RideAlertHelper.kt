package com.example.ui.util

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.RingtoneManager
import android.media.ToneGenerator
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

/**
 * Lightweight zero-asset notification sound & system notification bar helper
 * for real-time ride requests and driver counter-offer bids.
 * Works offline on budget Android phones and fails gracefully if permission or audio is disabled.
 */
object RideAlertHelper {
    private const val CHANNEL_RIDES_ID = "safarpk_rides_alerts"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            if (nm.getNotificationChannel(CHANNEL_RIDES_ID) != null) return
            val channel = NotificationChannel(
                CHANNEL_RIDES_ID,
                context.getString(R.string.notif_channel_rides_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.notif_channel_rides_desc)
                enableVibration(true)
            }
            nm.createNotificationChannel(channel)
        }
    }

    fun showRideRequestNotification(
        context: Context,
        title: String,
        body: String,
        rideId: Long
    ) {
        postNotification(context, title, body, (rideId.toInt() and 0x7FFF) + 1000)
    }

    fun showNewBidNotification(
        context: Context,
        title: String,
        body: String,
        bidId: Long
    ) {
        postNotification(context, title, body, (bidId.toInt() and 0x7FFF) + 50000)
    }

    fun showDriverArrivedNotification(
        context: Context,
        title: String,
        body: String,
        rideId: Long
    ) {
        postNotification(context, title, body, (rideId.toInt() and 0x7FFF) + 90000)
    }

    private fun postNotification(
        context: Context,
        title: String,
        body: String,
        notificationId: Int
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }
        runCatching {
            ensureChannel(context)
            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                notificationId,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val notif = NotificationCompat.Builder(context, CHANNEL_RIDES_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .build()
            NotificationManagerCompat.from(context).notify(notificationId, notif)
        }
    }

    fun playNewRideAlert(context: Context) {
        val playedRingtone = runCatching {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                ?: return@runCatching false
            val ringtone = RingtoneManager.getRingtone(context, uri) ?: return@runCatching false
            ringtone.play()
            true
        }.getOrDefault(false)

        if (!playedRingtone) {
            playShortTone(ToneGenerator.TONE_PROP_BEEP2, 260)
        }
    }

    fun playNewBidPing() {
        playShortTone(ToneGenerator.TONE_PROP_ACK, 160)
    }

    fun playDriverArrivedChime() {
        playShortTone(ToneGenerator.TONE_PROP_BEEP2, 300)
    }

    private fun playShortTone(toneType: Int, durationMs: Int) {
        runCatching {
            val tone = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 70)
            tone.startTone(toneType, durationMs)
            // Release after tone completes off the main thread
            Thread {
                runCatching {
                    Thread.sleep((durationMs + 80).toLong())
                    tone.release()
                }
            }.start()
        }
    }
}
