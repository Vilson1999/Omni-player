package com.example.ui.components

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Ambient Compose locals exposing active Material 3 Expressive and UI Blur modes.
 */
val LocalVortexExpressive = compositionLocalOf { false }
val LocalVortexUiBlur = compositionLocalOf { false }

/**
 * Returns a translucent frosted glass surface color when UI Blur is enabled, or an opaque surface when disabled.
 */
fun vortexGlassColor(baseColor: Color, blurEnabled: Boolean, expressive: Boolean): Color {
    return when {
        blurEnabled && expressive -> baseColor.copy(alpha = 0.68f)
        blurEnabled -> baseColor.copy(alpha = 0.76f)
        expressive -> baseColor.copy(alpha = 0.96f)
        else -> baseColor
    }
}

/**
 * Draws a soft GPU-blurred ambient glass backdrop behind sharp foreground content on Android 12+
 * (API 31+), with a graceful translucent frosted gradient fallback on API 28–30.
 */
@Composable
fun FrostedGlassBackdrop(
    enabled: Boolean,
    tintPrimary: Color,
    tintSecondary: Color,
    surfaceColor: Color,
    modifier: Modifier = Modifier,
    blurRadius: Dp = 20.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(modifier = modifier) {
        if (enabled) {
            val blurMod = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Modifier.blur(blurRadius)
            } else {
                Modifier
            }
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .then(blurMod)
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                surfaceColor.copy(alpha = 0.62f),
                                tintPrimary.copy(alpha = 0.22f),
                                tintSecondary.copy(alpha = 0.18f),
                                surfaceColor.copy(alpha = 0.62f),
                            )
                        )
                    ),
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(surfaceColor.copy(alpha = 0.56f)),
            )
        }
        content()
    }
}
