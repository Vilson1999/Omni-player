package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.example.data.ColorPalettePreset
import com.example.data.CornerRadiusPreset
import com.example.data.FontScalePreset
import com.example.ui.components.LocalVortexExpressive
import com.example.ui.components.LocalVortexUiBlur

private fun tintColor(base: Color, accent: Color, amount: Float): Color = Color(
    red = (base.red * (1f - amount) + accent.red * amount).coerceIn(0f, 1f),
    green = (base.green * (1f - amount) + accent.green * amount).coerceIn(0f, 1f),
    blue = (base.blue * (1f - amount) + accent.blue * amount).coerceIn(0f, 1f),
    alpha = 1f,
)

private fun darkenForLight(color: Color, factor: Float = 0.62f): Color = Color(
    red = (color.red * factor).coerceIn(0f, 1f),
    green = (color.green * factor).coerceIn(0f, 1f),
    blue = (color.blue * factor).coerceIn(0f, 1f),
    alpha = 1f,
)

private fun buildDarkPalette(preset: ColorPalettePreset, amoledBlack: Boolean) = run {
    val primary = Color(preset.primaryHex)
    val primaryContainer = Color(preset.primaryContainerHex)
    val secondary = Color(preset.secondaryHex)
    val tertiary = Color(preset.tertiaryHex)

    val bg = if (amoledBlack) Color(0xFF000000) else tintColor(Color(0xFF0B0D12), primary, 0.04f)
    val surfaceLow = if (amoledBlack) Color(0xFF050608) else tintColor(Color(0xFF10131A), primary, 0.05f)
    val surface = if (amoledBlack) Color(0xFF0A0C10) else tintColor(Color(0xFF141822), primary, 0.06f)
    val surfaceHigh = if (amoledBlack) Color(0xFF12151C) else tintColor(Color(0xFF1B202E), primary, 0.07f)
    val surfaceHighest = if (amoledBlack) Color(0xFF1B1F29) else tintColor(Color(0xFF242B3D), primary, 0.08f)
    val outline = if (amoledBlack) Color(0xFF232836) else tintColor(Color(0xFF2D3549), primary, 0.1f)
    val outlineSubtle = if (amoledBlack) Color(0xFF181C26) else tintColor(Color(0xFF202737), primary, 0.08f)

    darkColorScheme(
        primary = primary,
        onPrimary = if (primary.luminance() > 0.45f) Color(0xFF0D0F14) else Color.White,
        primaryContainer = primaryContainer,
        onPrimaryContainer = primary,
        secondary = secondary,
        onSecondary = if (secondary.luminance() > 0.45f) Color(0xFF1A1206) else Color.White,
        secondaryContainer = secondary.copy(alpha = 0.18f),
        onSecondaryContainer = secondary,
        tertiary = tertiary,
        onTertiary = if (tertiary.luminance() > 0.45f) Color(0xFF140D24) else Color.White,
        tertiaryContainer = tertiary.copy(alpha = 0.18f),
        onTertiaryContainer = tertiary,
        background = bg,
        onBackground = Color(0xFFF3F4F8),
        surface = surface,
        onSurface = Color(0xFFF3F4F8),
        surfaceVariant = surfaceHigh,
        onSurfaceVariant = Color(0xFF9CA3B8),
        surfaceContainerLowest = bg,
        surfaceContainerLow = surfaceLow,
        surfaceContainer = surface,
        surfaceContainerHigh = surfaceHigh,
        surfaceContainerHighest = surfaceHighest,
        outline = outline,
        outlineVariant = outlineSubtle,
        error = CinemaRose,
        onError = Color(0xFF2E040C),
    )
}

private fun buildLightPalette(preset: ColorPalettePreset) = run {
    val accent = Color(preset.primaryHex)
    val secAccent = Color(preset.secondaryHex)
    val tertAccent = Color(preset.tertiaryHex)
    val primary = darkenForLight(accent, 0.62f)
    val secondary = darkenForLight(secAccent, 0.62f)
    val tertiary = darkenForLight(tertAccent, 0.62f)
    val tintedBg = tintColor(Color(0xFFF6F7FA), accent, 0.035f)
    val tintedHigh = tintColor(Color(0xFFEBEEF4), accent, 0.055f)
    val tintedHighest = tintColor(Color(0xFFDFE4EE), accent, 0.075f)

    lightColorScheme(
        primary = primary,
        onPrimary = Color.White,
        primaryContainer = accent.copy(alpha = 0.18f),
        onPrimaryContainer = primary,
        secondary = secondary,
        onSecondary = Color.White,
        secondaryContainer = secAccent.copy(alpha = 0.18f),
        onSecondaryContainer = secondary,
        tertiary = tertiary,
        onTertiary = Color.White,
        tertiaryContainer = tertAccent.copy(alpha = 0.18f),
        onTertiaryContainer = tertiary,
        background = tintedBg,
        onBackground = LightOnBg,
        surface = LightSurface,
        onSurface = LightOnBg,
        surfaceVariant = tintedHigh,
        onSurfaceVariant = LightOnSurfaceVariant,
        surfaceContainerLowest = LightSurface,
        surfaceContainerLow = tintedBg,
        surfaceContainer = LightSurface,
        surfaceContainerHigh = tintedHigh,
        surfaceContainerHighest = tintedHighest,
        outline = tintColor(LightOutline, accent, 0.12f),
        outlineVariant = Color(0xFFE2E8F0),
        error = Color(0xFFDC2626),
        onError = Color.White,
    )
}

val VortexShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp),
)

val VortexExpressiveShapes = Shapes(
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(24.dp),
    large = RoundedCornerShape(30.dp),
    extraLarge = RoundedCornerShape(36.dp),
)

private fun buildShapesForPreset(preset: CornerRadiusPreset, expressive: Boolean): Shapes {
    val boost = if (expressive && preset != CornerRadiusPreset.PILL) 2 else 0
    return Shapes(
        small = RoundedCornerShape((preset.smallDp + boost).dp),
        medium = RoundedCornerShape((preset.mediumDp + boost).dp),
        large = RoundedCornerShape((preset.largeDp + boost).dp),
        extraLarge = RoundedCornerShape((preset.extraLargeDp + boost).dp),
    )
}

@Composable
fun VortexPlayTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    amoledBlack: Boolean = false,
    colorPalette: ColorPalettePreset = ColorPalettePreset.CATPPUCCIN,
    dynamicColor: Boolean = false,
    material3Expressive: Boolean = false,
    uiBlurEnabled: Boolean = false,
    cornerRadiusPreset: CornerRadiusPreset = CornerRadiusPreset.DEFAULT,
    fontScalePreset: FontScalePreset = FontScalePreset.DEFAULT,
    highContrastBorders: Boolean = false,
    content: @Composable () -> Unit,
) {
    val baseScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            val base = if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            if (darkTheme && amoledBlack) {
                base.copy(
                    background = Color.Black,
                    surfaceContainerLowest = Color.Black,
                    surfaceContainerLow = Color(0xFF060608),
                    surface = Color(0xFF0B0B0F),
                    surfaceContainer = Color(0xFF0B0B0F),
                    surfaceContainerHigh = Color(0xFF14141A),
                )
            } else base
        }
        darkTheme -> buildDarkPalette(colorPalette, amoledBlack)
        else -> buildLightPalette(colorPalette)
    }

    val expressiveScheme = if (material3Expressive) {
        baseScheme.copy(
            primaryContainer = tintColor(baseScheme.primaryContainer, baseScheme.primary, if (darkTheme) 0.24f else 0.16f),
            secondaryContainer = tintColor(baseScheme.surfaceContainerHigh, baseScheme.secondary, if (darkTheme) 0.28f else 0.20f),
            tertiaryContainer = tintColor(baseScheme.surfaceContainerHigh, baseScheme.tertiary, if (darkTheme) 0.28f else 0.20f),
            surfaceContainerHigh = tintColor(baseScheme.surfaceContainerHigh, baseScheme.primary, if (darkTheme) 0.10f else 0.06f),
            surfaceContainerHighest = tintColor(baseScheme.surfaceContainerHighest, baseScheme.primary, if (darkTheme) 0.14f else 0.08f),
        )
    } else {
        baseScheme
    }

    val colorScheme = if (highContrastBorders) {
        expressiveScheme.copy(
            outline = if (darkTheme) expressiveScheme.primary.copy(alpha = 0.65f) else expressiveScheme.onSurface.copy(alpha = 0.55f),
            outlineVariant = if (darkTheme) expressiveScheme.onSurface.copy(alpha = 0.35f) else expressiveScheme.onSurface.copy(alpha = 0.28f),
        )
    } else {
        expressiveScheme
    }

    val currentDensity = LocalDensity.current
    val scaledDensity = Density(
        density = currentDensity.density,
        fontScale = (currentDensity.fontScale * fontScalePreset.scale).coerceIn(0.75f, 1.6f),
    )

    CompositionLocalProvider(
        LocalVortexExpressive provides material3Expressive,
        LocalVortexUiBlur provides uiBlurEnabled,
        LocalDensity provides scaledDensity,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = if (material3Expressive) ExpressiveTypography else Typography,
            shapes = buildShapesForPreset(cornerRadiusPreset, material3Expressive),
            content = content,
        )
    }
}
