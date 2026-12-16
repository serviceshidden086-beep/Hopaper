package com.example.realremoteapp

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat

class ScreenShareService : Service() {

    private var projection: MediaProjection? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val resultCode = intent?.getIntExtra("result_code", Activity.RESULT_CANCELED)
            ?: Activity.RESULT_CANCELED
        val data: Intent? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent?.getParcelableExtra("data", Intent::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent?.getParcelableExtra("data")
        }

        ensureChannel()
        startForeground(2001, buildNotification())

        if (resultCode == Activity.RESULT_OK && data != null) {
            val mgr = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            projection = mgr.getMediaProjection(resultCode, data)
            RecordStorage.saveEvent(this, "SCREEN_SHARE_STARTED", "MediaProjection active")
        } else {
            RecordStorage.saveEvent(this, "SCREEN_SHARE_DENIED", "Permission cancelled")
        }

        return START_STICKY
    }

    override fun onDestroy() {
        projection?.stop()
        projection = null
        RecordStorage.saveEvent(this, "SCREEN_SHARE_STOPPED", "Service stopped")
        super.onDestroy()
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                "cn_remote_channel",
                "远程控制服务",
                NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        return NotificationCompat.Builder(this, "cn_remote_channel")
            .setContentTitle("远程控制服务运行中")
            .setContentText("屏幕与控制记录已启用")
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .build()
    }
}
