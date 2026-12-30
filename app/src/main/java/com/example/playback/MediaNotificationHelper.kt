package com.example.playback

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

/**
 * Pure policy helper describing runtime & system notification states across API 28–37.
 */
enum class MediaNotificationStatus(val label: String, val detail: String) {
    GRANTED(
        label = "Allowed",
        detail = "Media controls appear in the notification shade & lock screen",
    ),
    NEEDS_PERMISSION(
        label = "Permission Required",
        detail = "Tap Allow to enable Android 13+ playback notifications & lock-screen controls",
    ),
    DISABLED_IN_SETTINGS(
        label = "Blocked in System Settings",
        detail = "Notifications are turned off for VortexPlay — open system settings to re-enable",
    ),
    ALWAYS_ON_LEGACY(
        label = "Enabled",
        detail = "Notifications are enabled automatically on Android 9–12",
    ),
}

object MediaNotificationHelper {
    const val CHANNEL_ID = "vortex_media_playback"
    const val NOTIFICATION_ID = 1001
    const val EXTRA_OPEN_MUSIC_PLAYER = "com.example.EXTRA_OPEN_MUSIC_PLAYER"

    /**
     * Pure status resolver suitable for JVM unit testing.
     */
    fun resolveStatus(
        sdkInt: Int,
        areNotificationsEnabled: Boolean,
        hasPostNotificationsPermission: Boolean,
    ): MediaNotificationStatus {
        if (!areNotificationsEnabled) {
            return MediaNotificationStatus.DISABLED_IN_SETTINGS
        }
        if (sdkInt >= Build.VERSION_CODES.TIRAMISU && !hasPostNotificationsPermission) {
            return MediaNotificationStatus.NEEDS_PERMISSION
        }
        return if (sdkInt >= Build.VERSION_CODES.TIRAMISU) {
            MediaNotificationStatus.GRANTED
        } else {
            MediaNotificationStatus.ALWAYS_ON_LEGACY
        }
    }

    fun isRuntimePermissionRequired(sdkInt: Int = Build.VERSION.SDK_INT): Boolean {
        return sdkInt >= Build.VERSION_CODES.TIRAMISU
    }

    fun getStatus(context: Context): MediaNotificationStatus {
        val enabled = runCatching {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }.getOrDefault(true)
        val hasPerm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        return resolveStatus(
            sdkInt = Build.VERSION.SDK_INT,
            areNotificationsEnabled = enabled,
            hasPostNotificationsPermission = hasPerm,
        )
    }

    fun canPostNotifications(context: Context): Boolean {
        return when (getStatus(context)) {
            MediaNotificationStatus.GRANTED,
            MediaNotificationStatus.ALWAYS_ON_LEGACY,
            -> true
            MediaNotificationStatus.NEEDS_PERMISSION,
            MediaNotificationStatus.DISABLED_IN_SETTINGS,
            -> false
        }
    }

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.media_notification_channel_name),
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = context.getString(R.string.media_notification_channel_description)
            setShowBadge(false)
            enableLights(false)
            enableVibration(false)
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
        }
        manager.createNotificationChannel(channel)
    }

    fun buildSessionActivity(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_MUSIC_PLAYER, true)
        }
        return PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    fun openAppNotificationSettings(context: Context) {
        val intent = Intent().apply {
            action = Settings.ACTION_APP_NOTIFICATION_SETTINGS
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val opened = runCatching { context.startActivity(intent) }.isSuccess
        if (!opened) {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                        data = Uri.fromParts("package", context.packageName, null)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                )
            }
        }
    }
}
