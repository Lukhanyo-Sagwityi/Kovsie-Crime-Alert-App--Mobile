package com.lsagwityi.kcaa

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource

class SafetyService : Service() {
    private val channelId = "kcaa_safety_channel"
    private val notificationId = 1001
    private var hasShownHotspotWarning = false

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val notification = buildSafetyNotification()
        startForeground(notificationId, notification)

        checkNearbyHotspotsInBackground()

        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? {
        return null
    }

    private fun checkNearbyHotspotsInBackground() {
        val sharedPreferences = getSharedPreferences("KCAA_PREFS", MODE_PRIVATE)
        val isLoggedIn = sharedPreferences.getBoolean("isLoggedIn", false)
        val token = sharedPreferences.getString("authToken", "")

        if (!isLoggedIn || token.isNullOrEmpty()) {
            return
        }

        ApiClient.apiService.getActiveHotspots().enqueue(object : retrofit2.Callback<List<ApiHotspot>> {
            override fun onResponse(
                call: retrofit2.Call<List<ApiHotspot>>,
                response: retrofit2.Response<List<ApiHotspot>>
            ) {
                if (response.isSuccessful) {
                    val hotspots = response.body() ?: emptyList()

                    if (hotspots.isNotEmpty()) {
                        getCurrentLocationAndCheck(hotspots)
                    }
                }
            }

            override fun onFailure(
                call: retrofit2.Call<List<ApiHotspot>>,
                t: Throwable
            ) {
            }
        })
    }

    private fun getCurrentLocationAndCheck(hotspots: List<ApiHotspot>) {
        val fineLocationGranted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val coarseLocationGranted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (!fineLocationGranted && !coarseLocationGranted) {
            return
        }

        val fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        val cancellationTokenSource = CancellationTokenSource()

        fusedLocationClient.getCurrentLocation(
            Priority.PRIORITY_HIGH_ACCURACY,
            cancellationTokenSource.token
        ).addOnSuccessListener { location ->
            if (location != null) {
                checkNearbyHotspots(
                    userLatitude = location.latitude,
                    userLongitude = location.longitude,
                    hotspots = hotspots
                )
            }
        }
    }

    private fun checkNearbyHotspots(
        userLatitude: Double,
        userLongitude: Double,
        hotspots: List<ApiHotspot>
    ) {
        val dangerRadiusMeters = 200.0

        val nearbyHotspot = hotspots.firstOrNull { hotspot ->
            val distance = calculateDistanceInMeters(
                userLatitude = userLatitude,
                userLongitude = userLongitude,
                hotspotLatitude = hotspot.latitude,
                hotspotLongitude = hotspot.longitude
            )

            distance <= dangerRadiusMeters
        }

        if (nearbyHotspot != null && !hasShownHotspotWarning) {
            hasShownHotspotWarning = true

            KcaaNotificationHelper.showHotspotWarningNotification(
                context = this,
                hotspotTitle = nearbyHotspot.title
            )
        }
    }

    private fun calculateDistanceInMeters(
        userLatitude: Double,
        userLongitude: Double,
        hotspotLatitude: Double,
        hotspotLongitude: Double
    ): Float {
        val results = FloatArray(1)

        Location.distanceBetween(
            userLatitude,
            userLongitude,
            hotspotLatitude,
            hotspotLongitude,
            results
        )

        return results[0]
    }

    private fun buildSafetyNotification(): Notification {
        val panicIntent = Intent(this, PanicActivity::class.java)

        val pendingIntent = android.app.PendingIntent.getActivity(
            this,
            0,
            panicIntent,
            android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("KCAA Safety Active")
            .setContentText("Tap here to open the emergency panic button.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "KCAA Safety Service",
                NotificationManager.IMPORTANCE_HIGH
            )

            channel.description = "Keeps KCAA emergency safety features active"

            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }
}