package com.ashmeet.hyperlauncher.tiktok

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import net.ashmeet.hyperlauncher.R

/** Keeps Hyper Launcher v3 Beta ready in the background during a TikTok LIVE.
 *  No RTMP encoder: streaming itself runs in the TikTok app / LIVE Studio. */
class TikTokLiveService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val manager = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL, "TikTok LIVE", NotificationManager.IMPORTANCE_LOW)
            )
        }
        val notification: Notification = NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_tiktok)
            .setContentTitle("TikTok LIVE ready")
            .setContentText("Hyper Launcher v3 Beta stays ready while you stream.")
            .setOngoing(true)
            .build()
        startForeground(NOTIFICATION_ID, notification)
        return START_STICKY
    }

    companion object {
        private const val CHANNEL = "tiktok_live"
        private const val NOTIFICATION_ID = 7301
        fun start(context: Context) =
            ContextCompat.startForegroundService(context, Intent(context, TikTokLiveService::class.java))
        fun stop(context: Context) = context.stopService(Intent(context, TikTokLiveService::class.java))
    }
}
