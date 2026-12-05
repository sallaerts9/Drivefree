package be.drivefree.app

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import android.os.SystemClock

class TripTrackingService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var locationManager: LocationManager
    private var listener: LocationListener? = null
    private var startedAt = 0L
    private var startedRealtime = 0L
    private var distanceMeters = 0f
    private var maxSpeedKmh = 0f
    private var previous: Location? = null

    override fun onCreate() {
        super.onCreate()
        locationManager = getSystemService(LOCATION_SERVICE) as LocationManager
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> stopAndSave()
            else -> startTracking()
        }
        return START_NOT_STICKY
    }

    private fun startTracking() {
        if (listener != null) return
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            stopSelf()
            return
        }
        startedAt = System.currentTimeMillis()
        startedRealtime = SystemClock.elapsedRealtime()
        distanceMeters = 0f
        maxSpeedKmh = 0f
        previous = null
        startForeground(NOTIFICATION_ID, buildNotification("Ritregistratie actief"))
        val callback = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                if (location.hasAccuracy() && location.accuracy > 50f) return
                previous?.let { old ->
                    val segment = old.distanceTo(location)
                    if (segment in 0f..500f) distanceMeters += segment
                }
                previous = location
                if (location.hasSpeed()) maxSpeedKmh = maxOf(maxSpeedKmh, location.speed * 3.6f)
            }
        }
        listener = callback
        try {
            val provider = when {
                locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
                locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
                else -> null
            }
            if (provider == null) {
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return
            }
            locationManager.requestLocationUpdates(provider, 1000L, 0f, callback, Looper.getMainLooper())
        } catch (_: SecurityException) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    private fun stopAndSave() {
        listener?.let { try { locationManager.removeUpdates(it) } catch (_: SecurityException) { } }
        listener = null
        if (startedAt > 0L) {
            val ended = System.currentTimeMillis()
            val duration = ((SystemClock.elapsedRealtime() - startedRealtime) / 1000L).coerceAtLeast(0L)
            val average = if (duration > 0) distanceMeters / duration * 3.6f else 0f
            val trip = TripEntity(
                startedAtMillis = startedAt,
                endedAtMillis = ended,
                durationSeconds = duration,
                distanceMeters = distanceMeters,
                averageSpeedKmh = average,
                maxSpeedKmh = maxSpeedKmh
            )
            serviceScope.launch {
                DriveFreeDatabase.get(applicationContext).tripDao().insert(trip)
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        } else {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(CHANNEL_ID, "Ritregistratie", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun buildNotification(text: String): Notification =
        NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("DriveFree")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setOngoing(true)
            .build()

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        listener?.let { try { locationManager.removeUpdates(it) } catch (_: SecurityException) { } }
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "be.drivefree.app.START_TRIP"
        const val ACTION_STOP = "be.drivefree.app.STOP_TRIP"
        private const val CHANNEL_ID = "drivefree_trip_tracking"
        private const val NOTIFICATION_ID = 42
    }
}
