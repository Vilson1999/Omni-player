package com.example

import android.os.Build
import com.example.playback.MediaNotificationHelper
import com.example.playback.MediaNotificationStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaNotificationHelperTest {

    @Test
    fun `disabled system notifications always reports DISABLED_IN_SETTINGS`() {
        assertEquals(
            MediaNotificationStatus.DISABLED_IN_SETTINGS,
            MediaNotificationHelper.resolveStatus(
                sdkInt = Build.VERSION_CODES.TIRAMISU,
                areNotificationsEnabled = false,
                hasPostNotificationsPermission = true,
            ),
        )
        assertEquals(
            MediaNotificationStatus.DISABLED_IN_SETTINGS,
            MediaNotificationHelper.resolveStatus(
                sdkInt = Build.VERSION_CODES.P,
                areNotificationsEnabled = false,
                hasPostNotificationsPermission = true,
            ),
        )
    }

    @Test
    fun `api 33 plus requires POST_NOTIFICATIONS runtime permission`() {
        assertTrue(MediaNotificationHelper.isRuntimePermissionRequired(Build.VERSION_CODES.TIRAMISU))
        assertEquals(
            MediaNotificationStatus.NEEDS_PERMISSION,
            MediaNotificationHelper.resolveStatus(
                sdkInt = Build.VERSION_CODES.TIRAMISU,
                areNotificationsEnabled = true,
                hasPostNotificationsPermission = false,
            ),
        )
        assertEquals(
            MediaNotificationStatus.GRANTED,
            MediaNotificationHelper.resolveStatus(
                sdkInt = Build.VERSION_CODES.UPSIDE_DOWN_CAKE,
                areNotificationsEnabled = true,
                hasPostNotificationsPermission = true,
            ),
        )
    }

    @Test
    fun `api 28 to 32 reports ALWAYS_ON_LEGACY when system notifications enabled`() {
        assertFalse(MediaNotificationHelper.isRuntimePermissionRequired(Build.VERSION_CODES.S_V2))
        assertEquals(
            MediaNotificationStatus.ALWAYS_ON_LEGACY,
            MediaNotificationHelper.resolveStatus(
                sdkInt = Build.VERSION_CODES.P,
                areNotificationsEnabled = true,
                hasPostNotificationsPermission = false,
            ),
        )
    }
}
