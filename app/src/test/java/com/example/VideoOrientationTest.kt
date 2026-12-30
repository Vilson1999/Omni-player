package com.example

import com.example.playback.VideoOrientation
import com.example.playback.resolveDisplayedVideoSize
import com.example.playback.resolveVideoOrientation
import com.example.ui.screens.isWithinSystemEdgeMargin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VideoOrientationTest {

    @Test
    fun standardLandscapeAndPortrait() {
        assertEquals(VideoOrientation.LANDSCAPE, resolveVideoOrientation(1920, 1080, 0))
        assertEquals(VideoOrientation.PORTRAIT, resolveVideoOrientation(1080, 1920, 0))
        assertEquals(VideoOrientation.PORTRAIT, resolveVideoOrientation(1080, 1080, 0))
    }

    @Test
    fun rotatedVideosSwapDimensions() {
        assertEquals(VideoOrientation.PORTRAIT, resolveVideoOrientation(1920, 1080, 90))
        assertEquals(VideoOrientation.PORTRAIT, resolveVideoOrientation(1920, 1080, 270))
        assertEquals(VideoOrientation.PORTRAIT, resolveVideoOrientation(1920, 1080, -90))
        assertEquals(VideoOrientation.LANDSCAPE, resolveVideoOrientation(1080, 1920, 90))
        assertEquals(VideoOrientation.LANDSCAPE, resolveVideoOrientation(1920, 1080, 180))
    }

    @Test
    fun resolveDisplayedVideoSize_avoidsDoubleSwapping() {
        // Legacy decoder passes unrotated 1920x1080 matching format 1920x1080 @ 90deg -> swap
        assertEquals(1080 to 1920, resolveDisplayedVideoSize(1920, 1080, 1920, 1080, 90))
        // Modern decoder already rotated output to 1080x1920 -> do NOT swap again
        assertEquals(1080 to 1920, resolveDisplayedVideoSize(1080, 1920, 1920, 1080, 90))
        // 180deg never swaps
        assertEquals(1920 to 1080, resolveDisplayedVideoSize(1920, 1080, 1920, 1080, 180))
    }

    @Test
    fun missingDimensionsReturnUnknown() {
        assertEquals(VideoOrientation.UNKNOWN, resolveVideoOrientation(0, 1080))
        assertEquals(VideoOrientation.UNKNOWN, resolveVideoOrientation(1920, 0))
        assertEquals(VideoOrientation.UNKNOWN, resolveVideoOrientation(-1, -1))
    }

    @Test
    fun systemEdgeMarginDetection() {
        assertTrue(isWithinSystemEdgeMargin(10f, 1000f, 48f))
        assertTrue(isWithinSystemEdgeMargin(960f, 1000f, 48f))
        assertFalse(isWithinSystemEdgeMargin(48f, 1000f, 48f))
        assertFalse(isWithinSystemEdgeMargin(500f, 1000f, 48f))
        assertFalse(isWithinSystemEdgeMargin(952f, 1000f, 48f))
    }
}
