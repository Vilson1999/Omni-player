package com.example

import com.example.ui.screens.ResizeArrowDirection
import com.example.ui.screens.applyCustomResizeStep
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CustomResizeTest {

    @Test
    fun linkedModeScalesWidthAndHeightTogetherPreservingAspectRatio() {
        val (sxUp, syUp) = applyCustomResizeStep(1.2f, 0.8f, ResizeArrowDirection.UP, linked = true)
        assertEquals(1.2f / 0.8f, sxUp / syUp, 0.001f)
        assertTrue(sxUp > 1.2f && syUp > 0.8f)

        val (sxRight, syRight) = applyCustomResizeStep(1.2f, 0.8f, ResizeArrowDirection.RIGHT, linked = true)
        assertEquals(sxUp, sxRight, 0.001f)
        assertEquals(syUp, syRight, 0.001f)

        val (sxDown, syDown) = applyCustomResizeStep(1.2f, 0.8f, ResizeArrowDirection.DOWN, linked = true)
        assertEquals(1.2f / 0.8f, sxDown / syDown, 0.001f)
        assertTrue(sxDown < 1.2f && syDown < 0.8f)

        val (sxLeft, syLeft) = applyCustomResizeStep(1.2f, 0.8f, ResizeArrowDirection.LEFT, linked = true)
        assertEquals(sxDown, sxLeft, 0.001f)
        assertEquals(syDown, syLeft, 0.001f)
    }

    @Test
    fun unlinkedModeScalesWidthAndHeightSeparately() {
        val (rx, ry) = applyCustomResizeStep(1.0f, 1.0f, ResizeArrowDirection.RIGHT, linked = false)
        assertEquals(1.05f, rx, 0.001f)
        assertEquals(1.0f, ry, 0.001f)

        val (lx, ly) = applyCustomResizeStep(1.0f, 1.0f, ResizeArrowDirection.LEFT, linked = false)
        assertEquals(0.95f, lx, 0.001f)
        assertEquals(1.0f, ly, 0.001f)

        val (ux, uy) = applyCustomResizeStep(1.0f, 1.0f, ResizeArrowDirection.UP, linked = false)
        assertEquals(1.0f, ux, 0.001f)
        assertEquals(1.05f, uy, 0.001f)

        val (dx, dy) = applyCustomResizeStep(1.0f, 1.0f, ResizeArrowDirection.DOWN, linked = false)
        assertEquals(1.0f, dx, 0.001f)
        assertEquals(0.95f, dy, 0.001f)
    }

    @Test
    fun linkedModePreservesRatioAtBounds() {
        val (sx, sy) = applyCustomResizeStep(3.45f, 1.725f, ResizeArrowDirection.UP, linked = true)
        assertEquals(3.50f, sx, 0.001f)
        assertEquals(1.75f, sy, 0.001f)
    }
}
