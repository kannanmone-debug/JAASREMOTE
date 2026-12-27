package com.example.jaasremote.data.protocol.bluetooth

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
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.jaasremote.widget.JaasWidgetHelper

/**
 * Lightweight `connectedDevice` Foreground Service that keeps the Bluetooth HID
 * profile proxy alive while a host is connecting or connected.
 */
class BluetoothHidService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopForegroundCompat()
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_DISCONNECT -> {
                runCatching {
                    JaasWidgetHelper.entryPoint(applicationContext).bluetoothHidManager()
                }
                stopForegroundCompat()
                stopSelf()
                return START_NOT_STICKY
            }
            else -> {
                val hostLabel = intent?.getStringExtra(EXTRA_HOST_NAME)
                val statusLabel = intent?.getStringExtra(EXTRA_STATUS_TEXT)
                ensureChannel()
                val notification = buildNotification(hostLabel, statusLabel)
                startForegroundCompat(notification)
                return START_STICKY
            }
        }
    }

    private fun startForegroundCompat(notification: Notification) {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE,
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        }.onFailure {
            stopSelf()
        }
    }

    private fun stopForegroundCompat() {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                stopForeground(STOP_FOREGROUND_REMOVE)
            } else {
                @Suppress("DEPRECATION")
                stopForeground(true)
            }
        }
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java) ?: return
            val existing = nm.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Bluetooth Remote",
                    NotificationManager.IMPORTANCE_LOW,
                ).apply {
                    description = "Keeps Bluetooth HID remote connected in the background"
                    setShowBadge(false)
                }
                nm.createNotificationChannel(channel)
            }
        }
    }

    private fun buildNotification(hostName: String?, statusText: String?): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val openPi = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val stopIntent = Intent(this, BluetoothHidService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPi = PendingIntent.getService(
            this,
            1,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val contentText = statusText
            ?: hostName?.takeIf { it.isNotBlank() }?.let { "Connected · $it" }
            ?: "Bluetooth HID active"

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_tile_remote)
            .setContentTitle("JAAS Remote")
            .setContentText(contentText)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(openPi)
            .addAction(0, "Stop", stopPi)
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "jaas_bt_hid"
        private const val NOTIFICATION_ID = 4208
        const val ACTION_START = "com.jaas.remote.action.BT_HID_START"
        const val ACTION_STOP = "com.jaas.remote.action.BT_HID_STOP"
        const val ACTION_DISCONNECT = "com.jaas.remote.action.BT_HID_DISCONNECT"
        const val EXTRA_HOST_NAME = "extra_host_name"
        const val EXTRA_STATUS_TEXT = "extra_status_text"

        fun start(context: Context, hostName: String? = null, statusText: String? = null) {
            runCatching {
                val intent = Intent(context, BluetoothHidService::class.java).apply {
                    action = ACTION_START
                    putExtra(EXTRA_HOST_NAME, hostName)
                    putExtra(EXTRA_STATUS_TEXT, statusText)
                }
                ContextCompat.startForegroundService(context, intent)
            }
        }

        fun stop(context: Context) {
            runCatching {
                context.stopService(Intent(context, BluetoothHidService::class.java))
            }
        }
    }
}
