package com.engemenler.network

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.IBinder
import kotlinx.coroutines.*

class SpeedMonitorService : Service() {
    private val job = SupervisorJob()
    private val scope = CoroutineScope(Dispatchers.Default + job)
    private val channelId = "engemenler_speed"

    override fun onCreate() {
        super.onCreate()
        createChannel()
        startForeground(41, notification("Mesure du débit…"))
        scope.launch {
            while (isActive) {
                val rate = TrafficSpeed.current(this@SpeedMonitorService)
                val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
                manager.notify(41, notification("Débit actuel : $rate"))
                delay(1500)
            }
        }
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(channelId, "Vitesse réseau", NotificationManager.IMPORTANCE_LOW)
            (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(channel)
        }
    }

    private fun notification(text: String): Notification {
        val builder = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(this, channelId) else Notification.Builder(this)
        return builder.setContentTitle("ENGEMENLER")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.stat_notify_sync_noanim)
            .setOngoing(true)
            .build()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY
    override fun onBind(intent: Intent?): IBinder? = null
    override fun onDestroy() { job.cancel(); super.onDestroy() }
}
