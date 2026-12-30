package com.example

import com.example.playback.isLocalMediaUri
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LocalOnlyDataSourceTest {

    @Test
    fun `local schemes are allowed`() {
        assertTrue(isLocalMediaUri("content://media/external/video/123"))
        assertTrue(isLocalMediaUri("file:///storage/emulated/0/Movies/demo.mkv"))
        assertTrue(isLocalMediaUri("asset:///sample.mp4"))
        assertTrue(isLocalMediaUri("android.resource://com.example/raw/clip"))
        assertTrue(isLocalMediaUri("/data/user/0/com.example/files/vault/a.mp4"))
    }

    @Test
    fun `network schemes are strictly rejected`() {
        assertFalse(isLocalMediaUri("https://example.com/video.mp4"))
        assertFalse(isLocalMediaUri("http://example.com/stream.m3u8"))
        assertFalse(isLocalMediaUri("rtsp://cam.local/live"))
        assertFalse(isLocalMediaUri("rtmp://live.example.com/app"))
        assertFalse(isLocalMediaUri(""))
    }
}
