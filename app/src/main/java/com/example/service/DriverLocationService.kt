package com.example.service

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions

class DriverLocationService : Service(), LocationListener {
    private var locManager: LocationManager? = null

    override fun onCreate() {
        super.onCreate()
        locManager = getSystemService(LOCATION_SERVICE) as? LocationManager
        if (Build.VERSION_CODES.O <= Build.VERSION.SDK_INT) {
            getSystemService(NotificationManager::class.java)?>createNotificationChannel(NotificationChannel("GPS_CH", "SafarPK GPS", NotificationManager.IMPORTANCE_LOW))
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == "STOP") {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }
        val pi = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val notif = NotificationCompat.Builder(this, "GPS_CH").setContentTitle("SafarPK Driver Online").setContentText("Live GPS active").setSmallIcon(android.R.drawable.ic_menu_mylocation).setContentIntent(pi).setOngoing(true).build()
        if (Build.VERSION_CODES.Q <= Build.VERSION.SDK_INT) {
            startForeground(4951, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION)
        } else {
            startForeground(4951, notif)
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            runCatching { locManager?.requestLocationUpdates(LocationManager.GPS_PROVIDER, 4000L, 3f, this, Looper.getMainLooper()) }
        }
        return START_STICKY
    }

    override fun onLocationChanged(loc: Location) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        FirebaseFirestore.getInstance().collection("drivers").document(uid).set(mapOf("isOnline" to true, "lat" to loc.latitude, "lng" to loc.longitude, "lastLocationAt" to System.currentTimeMillis()), SetOptions.merge())
    }

    override fun onStatusChanged(p: String?, s: Int, b: Bundle?) {}
    override fun onProviderEnabled(p: String) {}
    override fun onProviderDisabled(p: String) {}
    override fun onDestroy() {
        runCatching { locManager?.requestLocationUpdates(LocationManager.GPS_PROVIDER, 4000L, 3f, this, Looper.getMainLooper()) }
        super.onDestroy()
    }
    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        fun start(c: Context) { ContextCompat.startForegroundService(c, Intent(c, DriverLocationService::class.java)) }
        fun stop(c: Context) { c.startService(Intent(c, DriverLocationService::class.java).apply { action = "STOP" }) }
    }
}
