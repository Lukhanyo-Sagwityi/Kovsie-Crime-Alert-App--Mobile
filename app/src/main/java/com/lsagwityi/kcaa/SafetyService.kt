package com.lsagwityi.kcaa

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat

class KcaaSafetyService : Service() {
    private val channelId = "kcaa_safety_channel"
    private val notificationId = 1001
    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val notification = buildSafetyNotification()
        startForeground(notificationId, notification)
        return START_STICKY
    }
    override fun onBind(intent: Intent?): IBinder? {
        return null
    }
    private fun buildSafetyNotification(): Notification {
        val panicIntent = Intent(this, PanicActivity::class.java)

        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            panicIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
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