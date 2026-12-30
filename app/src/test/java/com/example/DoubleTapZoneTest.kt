package com.example

import com.example.ui.screens.DoubleTapZone
import com.example.ui.screens.resolveDoubleTapZone
import org.junit.Assert.assertEquals
import org.junit.Test

class DoubleTapZoneTest {

    @Test
    fun leftZone_isStrictlyBelowThirtyPercent() {
        assertEquals(DoubleTapZone.LEFT, resolveDoubleTapZone(0f, 1000f))
        assertEquals(DoubleTapZone.LEFT, resolveDoubleTapZone(150f, 1000f))
        assertEquals(DoubleTapZone.LEFT, resolveDoubleTapZone(299.9f, 1000f))
    }

    @Test
    fun centerZone_spansMiddleFortyPercentInclusive() {
        assertEquals(DoubleTapZone.CENTER, resolveDoubleTapZone(300f, 1000f))
        assertEquals(DoubleTapZone.CENTER, resolveDoubleTapZone(500f, 1000f))
        assertEquals(DoubleTapZone.CENTER, resolveDoubleTapZone(700f, 1000f))
    }

    @Test
    fun rightZone_isStrictlyAboveSeventyPercent() {
        assertEquals(DoubleTapZone.RIGHT, resolveDoubleTapZone(700.1f, 1000f))
        assertEquals(DoubleTapZone.RIGHT, resolveDoubleTapZone(850f, 1000f))
        assertEquals(DoubleTapZone.RIGHT, resolveDoubleTapZone(1000f, 1000f))
    }

    @Test
    fun invalidOrZeroWidth_defaultsToCenter() {
        assertEquals(DoubleTapZone.CENTER, resolveDoubleTapZone(50f, 0f))
        assertEquals(DoubleTapZone.CENTER, resolveDoubleTapZone(50f, -100f))
    }
}
