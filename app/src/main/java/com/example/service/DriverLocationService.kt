package com.example.service
import android.Manifest
import android.app.*
import android.content.*
import android.content.pm.*
import android.location.*
import android.os.*
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions

class DriverLocationService : Service(), LocationListener {
    private var lm: LocationManager? = null
    override fun onCreate() {
        super.onCreate()
        lm = getSystemService(LOCATION_SERVICE) as? LocationManager
        if (Build.VERSION.SDK_INT >= 26) {
            getSystemService(NotificationManager::class.java)?.createNotificationChannel(NotificationChannel("GPS_CH", "SafarPK GPS", NotificationManager.IMPORTANCE_LOW))
        }
    }
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == "STOP") { stopForeground(STOP_FOREGROUND_REMOVE); stopSelf(); return START_NOT_STICKY }
        val pi = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val n = NotificationCompat.Builder(this, "GPS_CH").setContentTitle("SafarPK Driver Online").setContentText("Live GPS active").setSmallIcon(android.R.drawable.ic_menu_mylocation).setContentIntent(pi).setOngoing(true).build()
        if (Build.VERSION.SDK_INT >= 29) startForeground(4951, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION) else startForeground(4951, n)
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            runCatching { lm?.requestLocationUpdates(LocationManager.GPS_PROVIDER, 4000L, 3f, this, Looper.getMainLooper()) }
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
    override fun onDestroy() { runCatching { lm?.removeUpdates(this) }; super.onDestroy() }
    override fun onBind(intent: Intent?): IBinder? = null
    companion object {
        fun start(c: Context) { ContextCompat.startForegroundService(c, Intent(c, DriverLocationService::class.java)) }
        fun stop(c: Context) { c.startService(Intent(c, DriverLocationService::class.java).apply { action = "STOP" }) }
    }
}
