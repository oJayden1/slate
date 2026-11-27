package com.cartridge.hub.data.service

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.cartridge.hub.R
import com.cartridge.hub.domain.service.ProfileNotificationManager
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProfileNotificationController @Inject constructor(
    @ApplicationContext private val context: Context
) : ProfileNotificationManager {

    private val notificationManager: NotificationManager? by lazy {
        context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
    }

    override fun hasNotificationPermission(): Boolean {
        val postGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        return postGranted && NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    override fun showActiveProfileNotification(gameTitle: String) {
        if (!hasNotificationPermission()) return
        ensureChannelExists()

        val restoreIntent = Intent(context, RestoreProfileReceiver::class.java).apply {
            action = RestoreProfileReceiver.ACTION_RESTORE_PROFILE
        }
        val restorePendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_RESTORE,
            restoreIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Slate profile active for $gameTitle")
            .setContentText("Tap to restore original system settings")
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setContentIntent(restorePendingIntent)
            .addAction(0, "Restore Settings", restorePendingIntent)
            .setAutoCancel(true)
            .setOngoing(false)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
            // Permission may have been revoked; fail safely without blocking game launch
        }
    }

    override fun dismissActiveProfileNotification() {
        NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
    }

    private fun ensureChannelExists() {
        val nm = notificationManager ?: return
        if (nm.getNotificationChannel(CHANNEL_ID) != null) return

        val channel = NotificationChannel(
            CHANNEL_ID,
            "Active Game Profile",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Shows a quick action to restore volume, DND, and brightness after exiting a game."
            setShowBadge(false)
        }
        nm.createNotificationChannel(channel)
    }

    companion object {
        const val CHANNEL_ID = "active_game_profile"
        const val NOTIFICATION_ID = 4101
        private const val REQUEST_CODE_RESTORE = 4102
    }
}
