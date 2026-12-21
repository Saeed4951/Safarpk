package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.ui.util.checkNetworkNow

/**
 * Lightweight Android 14+ compliant Foreground Service (dataSync) that:
 * 1. Keeps SafarPK alive in the background while a driver is Online or a ride is Active.
 * 2. Watches mobile signal drops in Pakistan and updates both the notification & floating icon.
 * 3. Shows the draggable floating SafarPK screen bubble when the user switches to another app.
 */
class SafarBackgroundService : Service() {

    companion object {
        private const val CHANNEL_BG_ID = "safarpk_background_mode"
        private const val NOTIFICATION_ID = 4401

        const val ACTION_START_OR_UPDATE = "com.example.service.ACTION_START_OR_UPDATE"
        const val ACTION_SHOW_BUBBLE = "com.example.service.ACTION_SHOW_BUBBLE"
        const val ACTION_HIDE_BUBBLE = "com.example.service.ACTION_HIDE_BUBBLE"
        const val ACTION_STOP = "com.example.service.ACTION_STOP"

        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_SUBTITLE = "extra_subtitle"
        const val EXTRA_BADGE_COUNT = "extra_badge_count"
        const val EXTRA_IS_URDU = "extra_is_urdu"
        const val EXTRA_ALLOW_BUBBLE = "extra_allow_bubble"

        fun startOrUpdate(
            context: Context,
            title: String,
            subtitle: String,
            badgeCount: Int,
            isUrdu: Boolean,
            showBubbleNow: Boolean
        ) {
            val intent = Intent(context, SafarBackgroundService::class.java).apply {
                action = if (showBubbleNow) ACTION_SHOW_BUBBLE else ACTION_START_OR_UPDATE
                putExtra(EXTRA_TITLE, title)
                putExtra(EXTRA_SUBTITLE, subtitle)
                putExtra(EXTRA_BADGE_COUNT, badgeCount)
                putExtra(EXTRA_IS_URDU, isUrdu)
                putExtra(EXTRA_ALLOW_BUBBLE, showBubbleNow)
            }
            runCatching {
                ContextCompat.startForegroundService(context, intent)
            }
        }

        fun hideBubble(context: Context) {
            val intent = Intent(context, SafarBackgroundService::class.java).apply {
                action = ACTION_HIDE_BUBBLE
            }
            runCatching { context.startService(intent) }
        }

        fun stop(context: Context) {
            val intent = Intent(context, SafarBackgroundService::class.java).apply {
                action = ACTION_STOP
            }
            runCatching { context.startService(intent) }
        }
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    private var bubbleController: FloatingBubbleController? = null
    private var networkCallback: ConnectivityManager.NetworkCallback? = null

    private var currentTitle: String = "SafarPK Active"
    private var currentSubtitle: String = "Running in background — Tap to return"
    private var currentBadgeCount: Int = 0
    private var currentIsUrdu: Boolean = false
    private var isNetworkOnline: Boolean = true

    override fun onCreate() {
        super.onCreate()
        ensureChannel()
        bubbleController = FloatingBubbleController(this)
        isNetworkOnline = checkNetworkNow(this)
        registerSignalMonitor()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action ?: ACTION_START_OR_UPDATE
        when (action) {
            ACTION_STOP -> {
                bubbleController?.hide()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_HIDE_BUBBLE -> {
                bubbleController?.hide()
                return START_STICKY
            }
            ACTION_SHOW_BUBBLE, ACTION_START_OR_UPDATE -> {
                intent?.getStringExtra(EXTRA_TITLE)?.let { currentTitle = it }
                intent?.getStringExtra(EXTRA_SUBTITLE)?.let { currentSubtitle = it }
                intent?.let {
                    currentBadgeCount = it.getIntExtra(EXTRA_BADGE_COUNT, currentBadgeCount)
                    currentIsUrdu = it.getBooleanExtra(EXTRA_IS_URDU, currentIsUrdu)
                }
                startForegroundSafely(buildNotification())
                val allowBubble = intent?.getBooleanExtra(EXTRA_ALLOW_BUBBLE, false) ?: false
                if (action == ACTION_SHOW_BUBBLE && allowBubble) {
                    bubbleController?.show(isNetworkOnline, currentBadgeCount)
                } else if (bubbleController?.isShowing == true) {
                    bubbleController?.updateStatus(isNetworkOnline, currentBadgeCount)
                }
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        mainHandler.removeCallbacksAndMessages(null)
        bubbleController?.hide()
        bubbleController = null
        unregisterSignalMonitor()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun startForegroundSafely(notification: Notification) {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        }.onFailure {
            // Android 14+ may reject FGS launch if invoked while app is already backgrounded
            stopSelf()
        }
    }

    private fun updateNotification() {
        runCatching {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            nm.notify(NOTIFICATION_ID, buildNotification())
        }
    }

    private fun buildNotification(): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            this,
            101,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, SafarBackgroundService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPending = PendingIntent.getService(
            this,
            102,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val signalSuffix = if (isNetworkOnline) {
            ""
        } else {
            if (currentIsUrdu) " • سگنل کمزور، دوبارہ رابطہ..." else " • Reconnecting signal..."
        }
        val fullContent = "$currentSubtitle$signalSuffix"

        return NotificationCompat.Builder(this, CHANNEL_BG_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(currentTitle)
            .setContentText(fullContent)
            .setStyle(NotificationCompat.BigTextStyle().bigText(fullContent))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setContentIntent(openPending)
            .addAction(0, getString(R.string.bg_notif_action_stop), stopPending)
            .build()
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            if (nm.getNotificationChannel(CHANNEL_BG_ID) != null) return
            val channel = NotificationChannel(
                CHANNEL_BG_ID,
                getString(R.string.notif_channel_bg_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notif_channel_bg_desc)
                setShowBadge(false)
                enableVibration(false)
            }
            nm.createNotificationChannel(channel)
        }
    }

    private fun registerSignalMonitor() {
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
        val cb = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                mainHandler.post {
                    isNetworkOnline = true
                    bubbleController?.updateStatus(true, currentBadgeCount)
                    updateNotification()
                }
            }

            override fun onLost(network: Network) {
                mainHandler.post {
                    isNetworkOnline = checkNetworkNow(this@SafarBackgroundService)
                    bubbleController?.updateStatus(isNetworkOnline, currentBadgeCount)
                    updateNotification()
                }
            }

            override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                val hasInternet = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                mainHandler.post {
                    isNetworkOnline = hasInternet
                    bubbleController?.updateStatus(hasInternet, currentBadgeCount)
                    updateNotification()
                }
            }
        }
        val req = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        runCatching {
            cm.registerNetworkCallback(req, cb)
            networkCallback = cb
        }
    }

    private fun unregisterSignalMonitor() {
        val cb = networkCallback ?: return
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
        runCatching { cm.unregisterNetworkCallback(cb) }
        networkCallback = null
    }
}
