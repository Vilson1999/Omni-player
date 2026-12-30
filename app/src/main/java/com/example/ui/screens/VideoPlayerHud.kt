package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AppSettings
import com.example.data.AspectRatioMode
import com.example.data.DecoderMode
import com.example.data.formatDuration
import com.example.playback.PlaybackUiState
import com.example.ui.theme.TechMonoStyle
import com.example.ui.theme.TimecodeMonoStyle

internal enum class HudMode {
    NONE,
    BRIGHTNESS,
    VOLUME,
    SEEK,
    SKIP_BACK,
    SKIP_FWD,
    PLAY_PAUSE_FLASH,
    BOOST,
    ZOOM,
    ASPECT,
}

@Composable
internal fun BoxScope.VideoPlayerHudOverlays(
    hudMode: HudMode,
    hudValue: Float,
    hudSeekDeltaMs: Long,
    hudSeekTargetMs: Long,
    doubleTapAccumulatedSec: Int,
    doubleTapFlashIsPlaying: Boolean,
    durationMs: Long,
    isBoostActive: Boolean,
    isLocked: Boolean,
    controlsVisible: Boolean,
    isInPipMode: Boolean,
    showDelayedBuffering: Boolean,
    zoomScale: Float,
    aspectRatioMode: AspectRatioMode,
    gesturePreviewBitmap: Bitmap?,
    settings: AppSettings,
    playbackState: PlaybackUiState,
    themePrimary: Color,
    boostAmber: Color,
    onResetZoom: () -> Unit,
    onUnlock: () -> Unit,
    onTryDecoder: (DecoderMode) -> Unit,
    onClose: () -> Unit,
) {
    if (isInPipMode) return

    // Long-press Speed Boost chip
    AnimatedVisibility(
        visible = isBoostActive,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier
            .align(Alignment.TopCenter)
            .statusBarsPadding()
            .displayCutoutPadding()
            .padding(top = 18.dp),
    ) {
        Surface(shape = RoundedCornerShape(50), color = Color.Black.copy(alpha = 0.78f)) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(Icons.Rounded.FastForward, null, tint = themePrimary, modifier = Modifier.size(16.dp))
                Text(
                    "${settings.longPressBoostSpeed}×",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }

    // Pinch-to-Zoom Reset Pill (48dp touch target)
    if (kotlin.math.abs(zoomScale - 1f) > 0.05f) {
        Surface(
            onClick = onResetZoom,
            shape = RoundedCornerShape(50),
            color = Color.Black.copy(alpha = 0.72f),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .displayCutoutPadding()
                .padding(top = 58.dp, end = 14.dp)
                .minimumInteractiveComponentSize(),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(Icons.Rounded.ZoomIn, contentDescription = "Reset zoom", tint = Color.White, modifier = Modifier.size(16.dp))
                Text("${(zoomScale * 100f).toInt()}% Reset", style = TechMonoStyle, color = Color.White)
            }
        }
    }

    // Left Brightness Bar
    AnimatedVisibility(
        visible = hudMode == HudMode.BRIGHTNESS,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier.align(Alignment.CenterStart).displayCutoutPadding().padding(start = 28.dp),
    ) {
        CleanVerticalHud(
            icon = Icons.Rounded.Brightness6,
            fraction = hudValue.coerceIn(0f, 1f),
            label = "${(hudValue * 100).toInt()}%",
            accent = Color.White,
        )
    }

    // Right Volume / 200% Boost Bar
    AnimatedVisibility(
        visible = hudMode == HudMode.VOLUME,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier.align(Alignment.CenterEnd).displayCutoutPadding().padding(end = 28.dp),
    ) {
        val isBoosted = hudValue > 1.01f
        CleanVerticalHud(
            icon = Icons.AutoMirrored.Rounded.VolumeUp,
            fraction = (hudValue / 2f).coerceIn(0f, 1f),
            label = "${(hudValue * 100).toInt()}%",
            accent = if (isBoosted) boostAmber else Color.White,
            subLabel = if (isBoosted) "BOOST" else null,
        )
    }

    // Left 30% Zone Subtle Highlight + Cumulative Rewind Indicator
    AnimatedVisibility(
        visible = hudMode == HudMode.SKIP_BACK,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier.align(Alignment.CenterStart).fillMaxWidth(0.30f).fillMaxHeight(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(Color.White.copy(alpha = 0.14f), Color.Transparent),
                    ),
                ),
            contentAlignment = Alignment.Center,
        ) {
            val sec = doubleTapAccumulatedSec.takeIf { it > 0 } ?: (settings.doubleTapSeekSec.takeIf { it > 0 } ?: 10)
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color.Black.copy(alpha = 0.68f))
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    Icons.Rounded.Replay10,
                    contentDescription = "Rewind $sec seconds",
                    tint = Color.White,
                    modifier = Modifier.size(22.dp),
                )
                Text("-${sec}s", style = MaterialTheme.typography.titleSmall, color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    }

    // Right 30% Zone Subtle Highlight + Cumulative Forward Indicator
    AnimatedVisibility(
        visible = hudMode == HudMode.SKIP_FWD,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier.align(Alignment.CenterEnd).fillMaxWidth(0.30f).fillMaxHeight(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(Color.Transparent, Color.White.copy(alpha = 0.14f)),
                    ),
                ),
            contentAlignment = Alignment.Center,
        ) {
            val sec = doubleTapAccumulatedSec.takeIf { it > 0 } ?: (settings.doubleTapSeekSec.takeIf { it > 0 } ?: 10)
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color.Black.copy(alpha = 0.68f))
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text("+${sec}s", style = MaterialTheme.typography.titleSmall, color = Color.White, fontWeight = FontWeight.Bold)
                Icon(
                    Icons.Rounded.Forward10,
                    contentDescription = "Forward $sec seconds",
                    tint = Color.White,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }

    // Center 40% Double-Tap Play / Pause Flash Confirmation
    AnimatedVisibility(
        visible = hudMode == HudMode.PLAY_PAUSE_FLASH,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier.align(Alignment.Center),
    ) {
        Surface(
            shape = CircleShape,
            color = Color.Black.copy(alpha = 0.62f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
            modifier = Modifier.size(72.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (doubleTapFlashIsPlaying) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                    contentDescription = if (doubleTapFlashIsPlaying) "Playing" else "Paused",
                    tint = Color.White,
                    modifier = Modifier.size(38.dp),
                )
            }
        }
    }

    // Bottom Progress Bar for Horizontal Gesture Seek (with cached thumbnail preview)
    AnimatedVisibility(
        visible = hudMode == HudMode.SEEK,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f))))
            .navigationBarsPadding()
            .displayCutoutPadding()
            .padding(horizontal = 18.dp, vertical = 18.dp),
    ) {
        val sign = if (hudSeekDeltaMs >= 0) "+" else "-"
        val progress = (hudSeekTargetMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
        Column(
            modifier = Modifier.fillMaxWidth().testTag("gesture_seek_progressbar"),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            gesturePreviewBitmap?.takeIf { !it.isRecycled }?.let { bmp ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color.Black.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, themePrimary.copy(alpha = 0.65f)),
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                ) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Gesture seek preview frame",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .width(136.dp)
                            .height(76.dp)
                            .clip(RoundedCornerShape(10.dp)),
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "${formatDuration(hudSeekTargetMs)}  ($sign${formatDuration(kotlin.math.abs(hudSeekDeltaMs))})",
                    style = TimecodeMonoStyle.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                )
                Text(
                    text = formatDuration(durationMs),
                    style = TimecodeMonoStyle,
                    color = Color.White.copy(alpha = 0.8f),
                )
            }
            LinearProgressIndicator(
                progress = { progress },
                color = themePrimary,
                trackColor = Color.White.copy(alpha = 0.30f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(50)),
            )
        }
    }

    // Compact Center Zoom / Aspect Indicator
    AnimatedVisibility(
        visible = hudMode == HudMode.ZOOM || hudMode == HudMode.ASPECT,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier.align(Alignment.Center),
    ) {
        Surface(shape = RoundedCornerShape(16.dp), color = Color.Black.copy(alpha = 0.72f)) {
            when (hudMode) {
                HudMode.ZOOM -> {
                    Column(
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text("${(hudValue * 100f).toInt()}%", style = MaterialTheme.typography.headlineMedium, color = Color.White, fontWeight = FontWeight.Bold)
                        Text(
                            if (hudValue > 1.02f) "ZOOM / PAN" else if (hudValue < 0.98f) "SHRUNK" else "ORIGINAL",
                            style = TechMonoStyle,
                            color = themePrimary,
                        )
                    }
                }
                HudMode.ASPECT -> {
                    Column(
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(Icons.Rounded.AspectRatio, null, tint = themePrimary, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.height(4.dp))
                        Text(aspectRatioMode.label, style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
                else -> Unit
            }
        }
    }

    // Delayed buffering spinner (avoids single-frame flashes on fast keyframe seeks)
    if (showDelayedBuffering) {
        CircularProgressIndicator(
            color = Color.White,
            strokeWidth = 3.dp,
            modifier = Modifier.align(Alignment.Center).size(44.dp),
        )
    }

    // Playback Error Card
    if (playbackState.errorMessage != null) {
        Surface(
            modifier = Modifier.align(Alignment.Center).padding(24.dp),
            shape = RoundedCornerShape(if (settings.material3Expressive) 24.dp else 18.dp),
            color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.96f),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    "Playback Error (${playbackState.activeDecoderMode.shortLabel})",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.error,
                )
                Text(playbackState.errorMessage, style = MaterialTheme.typography.bodySmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (playbackState.activeDecoderMode != DecoderMode.HW_SW) {
                        Button(onClick = { onTryDecoder(DecoderMode.HW_SW) }) { Text("Try HW+SW") }
                    }
                    if (playbackState.activeDecoderMode != DecoderMode.SW) {
                        OutlinedButton(onClick = { onTryDecoder(DecoderMode.SW) }) { Text("Try SW") }
                    }
                }
                OutlinedButton(onClick = onClose) { Text("Back") }
            }
        }
    }

    // Automatic Decoder Fallback Notice
    val fallbackNotice = playbackState.decoderFallbackNotice
    if (fallbackNotice != null) {
        Surface(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .displayCutoutPadding()
                .padding(top = 68.dp),
            shape = RoundedCornerShape(10.dp),
            color = Color.Black.copy(alpha = 0.80f),
            border = BorderStroke(0.75.dp, themePrimary.copy(alpha = 0.55f)),
        ) {
            Text(
                text = fallbackNotice,
                style = TechMonoStyle,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }
    }

    // Screen Lock Floating Unlock Button (48dp touch target)
    if (isLocked && controlsVisible) {
        Surface(
            onClick = onUnlock,
            shape = CircleShape,
            color = Color.Black.copy(alpha = 0.7f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .displayCutoutPadding()
                .padding(top = 18.dp, start = 18.dp)
                .minimumInteractiveComponentSize()
                .testTag("player_unlock_button"),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(Icons.Rounded.LockOpen, contentDescription = "Unlock", tint = Color.White, modifier = Modifier.size(18.dp))
                Text("Unlock", style = MaterialTheme.typography.labelLarge, color = Color.White)
            }
        }
    }
}

@Composable
private fun CleanVerticalHud(
    icon: ImageVector,
    fraction: Float,
    label: String,
    accent: Color,
    subLabel: String? = null,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.Black.copy(alpha = 0.65f),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(label, style = TechMonoStyle, color = accent, fontWeight = FontWeight.Bold)
            if (subLabel != null) {
                Text(subLabel, style = TechMonoStyle, color = accent)
            }
            Box(
                modifier = Modifier
                    .width(6.dp)
                    .height(110.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.25f)),
                contentAlignment = Alignment.BottomCenter,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(fraction.coerceIn(0.02f, 1f))
                        .clip(RoundedCornerShape(50))
                        .background(accent),
                )
            }
            Icon(icon, null, tint = accent, modifier = Modifier.size(18.dp))
        }
    }
}
