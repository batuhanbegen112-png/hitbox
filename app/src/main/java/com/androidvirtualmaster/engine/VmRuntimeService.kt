package com.androidvirtualmaster.engine

import android.app.*
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.androidvirtualmaster.R

/**
 * Kullanici VM'i baslattiktan sonra uygulamayi arka plana alsa bile
 * QEMU alt surecinin sistem tarafindan oldurulmemesi icin on plan servisi.
 * Baska hicbir sey yapmiyor -- veri toplamiyor, agla kendi basina konusmuyor.
 */
class VmRuntimeService : Service() {

    companion object {
        private const val CHANNEL_ID = "vm_runtime"
        private const val NOTIFICATION_ID = 1001
    }

    override fun onBind(intent: android.content.Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createChannelIfNeeded()
    }

    override fun onStartCommand(intent: android.content.Intent?, flags: Int, startId: Int): Int {
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Android Virtual Master")
            .setContentText("Sanal Android çalışıyor")
            .setSmallIcon(R.drawable.ic_vm_notification)
            .setOngoing(true)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
        return START_STICKY
    }

    private fun createChannelIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID, "Sanal Makine Çalışma Durumu", NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }
}
