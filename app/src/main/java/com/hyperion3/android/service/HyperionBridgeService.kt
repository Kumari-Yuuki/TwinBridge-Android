package com.hyperion3.android.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import com.hyperion3.android.MainActivity
import com.hyperion3.android.R
import com.hyperion3.android.i18n.AppLocaleHolder

/**
 * Thin Android Foreground Service shell keeping the BLE & Shizuku bridge alive
 * in the background. All business logic lives in [BridgeRepository].
 */
class HyperionBridgeService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val repo = BridgeRepository.get(this)
        when (intent?.action) {
            ACTION_STOP -> {
                repo.stopBridge()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            else -> {
                val s = AppLocaleHolder.currentStrings()
                val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    s.notifChannelName,
                    NotificationManager.IMPORTANCE_LOW,
                )
                nm.createNotificationChannel(channel)
                val openPi = PendingIntent.getActivity(
                    this,
                    0,
                    Intent(this, MainActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                    },
                    PendingIntent.FLAG_IMMUTABLE,
                )
                val notification = Notification.Builder(this, CHANNEL_ID)
                    .setContentTitle(s.notifTitle)
                    .setContentText(s.notifText)
                    .setSmallIcon(R.mipmap.ic_launcher)
                    .setContentIntent(openPi)
                    .setOngoing(true)
                    .build()
                try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                        startForeground(NOTIF_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE)
                    } else {
                        startForeground(NOTIF_ID, notification)
                    }
                    repo.startBridge()
                } catch (t: Throwable) {
                    repo.appendLog("${s.logServiceStartFailedPrefix}${t.message}")
                    stopSelf()
                    return START_NOT_STICKY
                }
                return START_STICKY
            }
        }
    }

    override fun onDestroy() {
        BridgeRepository.get(this).stopBridge()
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL_ID = "hyperion_bridge_channel"
        private const val NOTIF_ID = 3001
        const val ACTION_START = "com.hyperion3.android.START"
        const val ACTION_STOP = "com.hyperion3.android.STOP"

        fun start(context: Context) {
            val intent = Intent(context, HyperionBridgeService::class.java).apply {
                action = ACTION_START
            }
            context.startForegroundService(intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, HyperionBridgeService::class.java)
            context.stopService(intent)
        }
    }
}
