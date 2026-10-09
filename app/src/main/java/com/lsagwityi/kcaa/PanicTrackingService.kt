package com.lsagwityi.kcaa

import android.Manifest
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
import android.os.Bundle
import android.os.IBinder
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class PanicTrackingService : Service(), LocationListener {

    companion object {
        const val EXTRA_PANIC_ALERT_ID = "panicAlertId"

        private const val CHANNEL_ID = "panic_tracking_channel"
        private const val NOTIFICATION_ID = 3002

        private const val LOCATION_UPDATE_INTERVAL_MS = 10_000L
        private const val LOCATION_UPDATE_DISTANCE_METERS = 5f
    }

    private lateinit var locationManager: LocationManager

    private var panicAlertId: Int = -1
    private var authToken: String = ""
    private var isSendingLocation = false

    override fun onCreate() {
        super.onCreate()

        locationManager =
            getSystemService(LOCATION_SERVICE) as LocationManager

        createNotificationChannel()
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int
    ): Int {

        panicAlertId =
            intent?.getIntExtra(EXTRA_PANIC_ALERT_ID, -1) ?: -1

        val sharedPreferences =
            getSharedPreferences("KCAA_PREFS", MODE_PRIVATE)

        authToken =
            sharedPreferences.getString("authToken", "") ?: ""

        if (panicAlertId <= 0 || authToken.isBlank()) {
            stopSelf()
            return START_NOT_STICKY
        }

        startForeground(
            NOTIFICATION_ID,
            buildTrackingNotification()
        )

        startLocationTracking()

        return START_NOT_STICKY
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            val channel = NotificationChannel(
                CHANNEL_ID,
                "Emergency Location Sharing",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description =
                    "Shows when KCAA is sharing your emergency location."
            }

            val notificationManager =
                getSystemService(NotificationManager::class.java)

            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun buildTrackingNotification() =
        NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle("KCAA Emergency Alert")
            .setContentText(
                "Your live location is being shared with campus security."
            )
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(createNotificationPendingIntent())
            .build()

    private fun createNotificationPendingIntent(): PendingIntent {

        val intent = Intent(this, PanicActivity::class.java)

        val flags =
            PendingIntent.FLAG_UPDATE_CURRENT or
                    PendingIntent.FLAG_IMMUTABLE

        return PendingIntent.getActivity(
            this,
            0,
            intent,
            flags
        )
    }

    private fun startLocationTracking() {

        val fineLocationGranted =
            ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED

        val coarseLocationGranted =
            ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED

        if (!fineLocationGranted && !coarseLocationGranted) {
            stopSelf()
            return
        }

        try {

            if (
                fineLocationGranted &&
                locationManager.isProviderEnabled(
                    LocationManager.GPS_PROVIDER
                )
            ) {
                locationManager.requestLocationUpdates(
                    LocationManager.GPS_PROVIDER,
                    LOCATION_UPDATE_INTERVAL_MS,
                    LOCATION_UPDATE_DISTANCE_METERS,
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
                    LOCATION_UPDATE_INTERVAL_MS,
                    LOCATION_UPDATE_DISTANCE_METERS,
                    this
                )
            }

        } catch (exception: Exception) {
            stopSelf()
        }
    }

    override fun onLocationChanged(location: Location) {

        if (panicAlertId <= 0 || authToken.isBlank()) {
            return
        }

        if (isSendingLocation) {
            return
        }

        sendLocationToServer(location)
    }

    private fun sendLocationToServer(location: Location) {

        isSendingLocation = true

        val request = UpdatePanicAlertLocationRequest(
            latitude = location.latitude,
            longitude = location.longitude
        )

        ApiClient.apiService.updatePanicAlertLocation(
            authorizationHeader = "Bearer $authToken",
            panicAlertId = panicAlertId,
            request = request
        ).enqueue(
            object : Callback<UpdatePanicAlertLocationResponse> {

                override fun onResponse(
                    call: Call<UpdatePanicAlertLocationResponse>,
                    response: Response<UpdatePanicAlertLocationResponse>
                ) {
                    isSendingLocation = false

                    when {
                        response.isSuccessful -> {
                        }

                        response.code() == 409 -> {
                            stopSelf()
                        }

                        response.code() == 401 ||
                                response.code() == 403 ||
                                response.code() == 404 -> {
                            stopSelf()
                        }
                    }
                }

                override fun onFailure(
                    call: Call<UpdatePanicAlertLocationResponse>,
                    throwable: Throwable
                ) {
                    isSendingLocation = false

                }
            }
        )
    }

    override fun onProviderEnabled(provider: String) {
        // No additional action required.
    }

    override fun onProviderDisabled(provider: String) {
        // The other available provider may continue supplying locations.
    }

    @Deprecated("Deprecated in Java")
    override fun onStatusChanged(
        provider: String?,
        status: Int,
        extras: Bundle?
    ) {
     //
    }

    override fun onDestroy() {

        try {
            locationManager.removeUpdates(this)
        } catch (_: Exception) {
            //
        }

        isSendingLocation = false

        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? {
        return null
    }
}