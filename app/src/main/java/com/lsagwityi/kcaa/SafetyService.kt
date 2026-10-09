package com.lsagwityi.kcaa

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class SafetyService : Service(), LocationListener {

    private val channelId = "kcaa_safety_channel"
    private val notificationId = 1001

    private val handler =
        Handler(Looper.getMainLooper())

    private val hotspotRefreshIntervalMillis =
        30_000L

    private val notificationRefreshIntervalMillis =
        30_000L

    private val locationUpdateIntervalMillis =
        10_000L

    private val minimumDistanceMetres =
        5f

    private lateinit var locationManager:
            LocationManager

    private var activeHotspots:
            List<ApiHotspot> =
        emptyList()

    private var warnedHotspotId:
            Int? =
        null

    private var isHotspotRequestInProgress =
        false

    private var isNotificationRequestInProgress =
        false

    private val hotspotRefreshRunnable =
        object : Runnable {

            override fun run() {

                loadActiveHotspots()

                handler.postDelayed(
                    this,
                    hotspotRefreshIntervalMillis
                )
            }
        }

    private val notificationRefreshRunnable =
        object : Runnable {

            override fun run() {

                loadStudentNotifications()

                handler.postDelayed(
                    this,
                    notificationRefreshIntervalMillis
                )
            }
        }

    override fun onCreate() {
        super.onCreate()

        createNotificationChannel()

        locationManager =
            getSystemService(
                LOCATION_SERVICE
            ) as LocationManager
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int
    ): Int {

        startForeground(
            notificationId,
            buildSafetyNotification()
        )

        startSafetyMonitoring()

        return START_STICKY
    }

    override fun onDestroy() {

        handler.removeCallbacks(
            hotspotRefreshRunnable
        )

        handler.removeCallbacks(
            notificationRefreshRunnable
        )

        stopLocationUpdates()

        super.onDestroy()
    }

    override fun onBind(
        intent: Intent?
    ): IBinder? {
        return null
    }

    private fun startSafetyMonitoring() {

        handler.removeCallbacks(
            hotspotRefreshRunnable
        )

        handler.removeCallbacks(
            notificationRefreshRunnable
        )

        handler.post(
            hotspotRefreshRunnable
        )

        handler.post(
            notificationRefreshRunnable
        )

        startLocationUpdates()
    }

    private fun startLocationUpdates() {

        val fineLocationGranted =
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED

        val coarseLocationGranted =
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED

        if (
            !fineLocationGranted &&
            !coarseLocationGranted
        ) {
            return
        }

        try {

            if (
                locationManager.isProviderEnabled(
                    LocationManager.GPS_PROVIDER
                )
            ) {

                locationManager.requestLocationUpdates(
                    LocationManager.GPS_PROVIDER,
                    locationUpdateIntervalMillis,
                    minimumDistanceMetres,
                    this
                )
            }

            if (
                locationManager.isProviderEnabled(
                    LocationManager.NETWORK_PROVIDER
                )
            ) {

                locationManager.requestLocationUpdates(
                    LocationManager.NETWORK_PROVIDER,
                    locationUpdateIntervalMillis,
                    minimumDistanceMetres,
                    this
                )
            }

        } catch (
            exception: SecurityException
        ) {
        }
    }

    private fun stopLocationUpdates() {

        try {

            locationManager.removeUpdates(
                this
            )

        } catch (
            exception: SecurityException
        ) {
        }
    }

    override fun onLocationChanged(
        location: Location
    ) {

        if (activeHotspots.isEmpty()) {
            return
        }

        checkNearbyHotspots(
            userLatitude =
                location.latitude,

            userLongitude =
                location.longitude,

            hotspots =
                activeHotspots
        )
    }

    private fun loadActiveHotspots() {

        if (isHotspotRequestInProgress) {
            return
        }

        val sharedPreferences =
            getSharedPreferences(
                "KCAA_PREFS",
                MODE_PRIVATE
            )

        val isLoggedIn =
            sharedPreferences.getBoolean(
                "isLoggedIn",
                false
            )

        val token =
            sharedPreferences.getString(
                "authToken",
                ""
            )

        if (
            !isLoggedIn ||
            token.isNullOrEmpty()
        ) {
            return
        }

        isHotspotRequestInProgress =
            true

        ApiClient.apiService
            .getActiveHotspots()
            .enqueue(
                object :
                    Callback<List<ApiHotspot>> {

                    override fun onResponse(
                        call:
                        Call<List<ApiHotspot>>,

                        response:
                        Response<List<ApiHotspot>>
                    ) {

                        isHotspotRequestInProgress =
                            false

                        if (!response.isSuccessful) {
                            return
                        }

                        activeHotspots =
                            response.body()
                                ?: emptyList()
                    }

                    override fun onFailure(
                        call:
                        Call<List<ApiHotspot>>,

                        t:
                        Throwable
                    ) {

                        isHotspotRequestInProgress =
                            false
                    }
                }
            )
    }

    private fun loadStudentNotifications() {

        if (isNotificationRequestInProgress) {
            return
        }

        val sharedPreferences =
            getSharedPreferences(
                "KCAA_PREFS",
                MODE_PRIVATE
            )

        val isLoggedIn =
            sharedPreferences.getBoolean(
                "isLoggedIn",
                false
            )

        val token =
            sharedPreferences.getString(
                "authToken",
                ""
            )

        if (
            !isLoggedIn ||
            token.isNullOrBlank()
        ) {
            return
        }

        isNotificationRequestInProgress =
            true

        ApiClient.apiService
            .getStudentNotifications(
                "Bearer $token"
            )
            .enqueue(
                object :
                    Callback<List<StudentNotification>> {

                    override fun onResponse(
                        call:
                        Call<List<StudentNotification>>,

                        response:
                        Response<List<StudentNotification>>
                    ) {

                        isNotificationRequestInProgress =
                            false

                        if (!response.isSuccessful) {
                            return
                        }

                        val unreadNotifications =
                            response.body()
                                ?.filter {
                                    !it.isRead
                                }
                                ?: emptyList()

                        unreadNotifications.forEach {
                                notification ->

                            KcaaNotificationHelper
                                .showStudentUpdateNotification(
                                    context =
                                        this@SafetyService,

                                    notificationId =
                                        notification
                                            .studentNotificationId,

                                    title =
                                        notification.title,

                                    message =
                                        notification.message
                                )

                            markNotificationAsRead(
                                notificationId =
                                    notification
                                        .studentNotificationId,

                                token =
                                    token
                            )
                        }
                    }

                    override fun onFailure(
                        call:
                        Call<List<StudentNotification>>,

                        t:
                        Throwable
                    ) {

                        isNotificationRequestInProgress =
                            false
                    }
                }
            )
    }

    private fun markNotificationAsRead(
        notificationId: Int,
        token: String
    ) {

        ApiClient.apiService
            .markStudentNotificationAsRead(
                "Bearer $token",
                notificationId
            )
            .enqueue(
                object :
                    Callback<MarkNotificationReadResponse> {

                    override fun onResponse(
                        call:
                        Call<MarkNotificationReadResponse>,

                        response:
                        Response<MarkNotificationReadResponse>
                    ) {
                        // No additional action required.
                    }

                    override fun onFailure(
                        call:
                        Call<MarkNotificationReadResponse>,

                        t:
                        Throwable
                    ) {
                        // If marking fails,
                        // the notification can be checked again later.
                    }
                }
            )
    }

    private fun checkNearbyHotspots(
        userLatitude: Double,
        userLongitude: Double,
        hotspots: List<ApiHotspot>
    ) {

        val nearbyHotspot =
            hotspots.firstOrNull { hotspot ->

                val isHighRisk =
                    hotspot.riskLevel.equals(
                        "HIGH",
                        ignoreCase = true
                    )

                if (!isHighRisk) {
                    return@firstOrNull false
                }

                val distance =
                    calculateDistanceInMeters(
                        userLatitude =
                            userLatitude,

                        userLongitude =
                            userLongitude,

                        hotspotLatitude =
                            hotspot.latitude,

                        hotspotLongitude =
                            hotspot.longitude
                    )

                distance <=
                        hotspot
                            .geofenceRadiusMeters
            }

        if (nearbyHotspot == null) {

            warnedHotspotId =
                null

            return
        }

        if (
            warnedHotspotId ==
            nearbyHotspot.hotspotId
        ) {
            return
        }

        warnedHotspotId =
            nearbyHotspot.hotspotId

        KcaaNotificationHelper
            .showHotspotWarningNotification(
                context =
                    this,

                hotspotTitle =
                    nearbyHotspot.title
            )
    }

    private fun calculateDistanceInMeters(
        userLatitude: Double,
        userLongitude: Double,
        hotspotLatitude: Double,
        hotspotLongitude: Double
    ): Float {

        val results =
            FloatArray(1)

        Location.distanceBetween(
            userLatitude,
            userLongitude,
            hotspotLatitude,
            hotspotLongitude,
            results
        )

        return results[0]
    }

    private fun buildSafetyNotification():
            Notification {

        val panicIntent =
            Intent(
                this,
                PanicActivity::class.java
            )

        val pendingIntent =
            PendingIntent.getActivity(
                this,
                0,
                panicIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or
                        PendingIntent.FLAG_IMMUTABLE
            )

        return NotificationCompat.Builder(
            this,
            channelId
        )
            .setSmallIcon(
                R.mipmap.ic_launcher
            )
            .setContentTitle(
                "KCAA Safety Active"
            )
            .setContentText(
                "KCAA is monitoring nearby safety hotspots."
            )
            .setPriority(
                NotificationCompat.PRIORITY_HIGH
            )
            .setContentIntent(
                pendingIntent
            )
            .setOngoing(true)
            .build()
    }

    private fun createNotificationChannel() {

        if (
            Build.VERSION.SDK_INT >=
            Build.VERSION_CODES.O
        ) {

            val channel =
                NotificationChannel(
                    channelId,
                    "KCAA Safety Service",
                    NotificationManager
                        .IMPORTANCE_HIGH
                )

            channel.description =
                "Keeps KCAA safety monitoring active"

            val manager =
                getSystemService(
                    NotificationManager::class.java
                )

            manager.createNotificationChannel(
                channel
            )
        }
    }
}