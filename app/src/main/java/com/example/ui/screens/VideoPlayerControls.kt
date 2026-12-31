package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.os.BatteryManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.displayCutoutPadding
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.Battery0Bar
import androidx.compose.material.icons.rounded.Battery2Bar
import androidx.compose.material.icons.rounded.Battery4Bar
import androidx.compose.material.icons.rounded.Battery5Bar
import androidx.compose.material.icons.rounded.Battery6Bar
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import com.example.data.AppSettings
import com.example.data.AspectRatioMode
import com.example.data.ControlAnimationStyle
import com.example.data.GlobalMotionStyle
import com.example.data.MediaItemEntity
import com.example.data.formatDuration
import com.example.playback.PlaybackUiState
import com.example.ui.theme.TechMonoStyle
import com.example.ui.theme.TimecodeMonoStyle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal data class BatterySnapshot(val percent: Int, val isCharging: Boolean)

internal fun readBatterySnapshot(context: Context): BatterySnapshot {
    return runCatching {
        val status = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = status?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = status?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val plugged = status?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
        val pct = if (level >= 0 && scale > 0) (level * 100) / scale else 100
        BatterySnapshot(percent = pct.coerceIn(0, 100), isCharging = plugged != 0)
    }.getOrDefault(BatterySnapshot(100, false))
}

internal fun batteryIconFor(snapshot: BatterySnapshot): ImageVector = when {
    snapshot.isCharging -> Icons.Rounded.BatteryChargingFull
    snapshot.percent >= 90 -> Icons.Rounded.BatteryFull
    snapshot.percent >= 75 -> Icons.Rounded.Battery6Bar
    snapshot.percent >= 60 -> Icons.Rounded.Battery5Bar
    snapshot.percent >= 40 -> Icons.Rounded.Battery4Bar
    snapshot.percent >= 15 -> Icons.Rounded.Battery2Bar
    else -> Icons.Rounded.Battery0Bar
}

internal fun currentClockText(): String = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun VideoPlayerControlsOverlay(
    visible: Boolean,
    item: MediaItemEntity?,
    playbackState: PlaybackUiState,
    settings: AppSettings,
    durationMs: Long,
    shownPosMs: Long,
    isScrubbing: Boolean,
    isHorizontalSeeking: Boolean = false,
    seekDeltaMs: Long = 0L,
    scrubPreviewBitmap: Bitmap?,
    clockText: String,
    battery: BatterySnapshot,
    isRotatedFromOriginal: Boolean,
    aspectRatioMode: AspectRatioMode,
    isCustomSizeActive: Boolean = false,
    themePrimary: Color,
    boostAmber: Color,
    onClose: () -> Unit,
    onOpenPopup: (PlayerPopup) -> Unit,
    onLock: () -> Unit,
    onToggleMute: () -> Unit,
    onTogglePlay: () -> Unit,
    onSkipPrev: () -> Unit,
    onSkipNext: () -> Unit,
    onStepFrame: (Boolean) -> Unit,
    onScrubChange: (Float) -> Unit,
    onScrubFinish: () -> Unit,
    onToggleRemainingTime: () -> Unit,
    onCycleRepeat: () -> Unit,
    onEnterPip: () -> Unit,
    onRotate: () -> Unit,
    onCycleAspect: () -> Unit,
    onOpenResizeList: () -> Unit,
    onBumpInteraction: () -> Unit,
) {
    val effectiveAnim = when {
        settings.isLiteMode || settings.globalMotionStyle == GlobalMotionStyle.REDUCED -> ControlAnimationStyle.FADE
        settings.material3Expressive || settings.globalMotionStyle == GlobalMotionStyle.EXPRESSIVE -> ControlAnimationStyle.BOUNCE
        else -> settings.controlAnimationStyle
    }
    val enterAnim = when (effectiveAnim) {
        ControlAnimationStyle.FADE -> fadeIn()
        ControlAnimationStyle.SLIDE -> fadeIn() + slideInVertically { it / 16 }
        ControlAnimationStyle.CINEMATIC -> fadeIn() + scaleIn(initialScale = 1.03f)
        ControlAnimationStyle.BOUNCE -> fadeIn() + scaleIn(
            initialScale = 0.95f,
            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        )
    }
    val exitAnim = when (effectiveAnim) {
        ControlAnimationStyle.FADE -> fadeOut()
        ControlAnimationStyle.SLIDE -> fadeOut() + slideOutVertically { it / 16 }
        ControlAnimationStyle.CINEMATIC -> fadeOut() + scaleOut(targetScale = 1.02f)
        ControlAnimationStyle.BOUNCE -> fadeOut() + scaleOut(targetScale = 0.97f)
    }

    AnimatedVisibility(
        visible = visible,
        enter = enterAnim,
        exit = exitAnim,
        modifier = Modifier.fillMaxSize(),
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isCompact = maxWidth < 520.dp

            // ── Top Bar (hidden during horizontal swipe seek so only the default progress bar shows) ──
            if (!isHorizontalSeeking) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.80f), Color.Transparent)))
                    .statusBarsPadding()
                    .displayCutoutPadding()
                    .padding(start = 4.dp, end = 4.dp, top = 4.dp, bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onClose, modifier = Modifier.testTag("player_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
                    Text(
                        text = item?.title ?: "Video",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (settings.showOsdCodecStrip) {
                        val d = playbackState.diagnostics
                        val strip = listOfNotNull(
                            d.resolution.takeIf { it != "—" && it.isNotBlank() },
                            d.videoCodec.takeIf { it != "—" && it.isNotBlank() },
                            d.frameRate.takeIf { it != "—" && it.isNotBlank() },
                        ).joinToString(" • ")
                        if (strip.isNotBlank()) {
                            Text(
                                text = strip,
                                style = TechMonoStyle,
                                color = Color.White.copy(alpha = 0.68f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                // Dynamic Clock & Battery (landscape / wide screens only)
                if (settings.showClockAndBattery && !isCompact) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(end = 6.dp),
                    ) {
                        Icon(
                            imageVector = batteryIconFor(battery),
                            contentDescription = if (battery.isCharging) "Battery charging ${battery.percent}%" else "Battery ${battery.percent}%",
                            tint = if (battery.percent <= 15 && !battery.isCharging) boostAmber else Color.White.copy(alpha = 0.78f),
                            modifier = Modifier.size(16.dp),
                        )
                        Text("${battery.percent}%", style = TechMonoStyle, color = Color.White.copy(alpha = 0.78f))
                        Text("•", style = TechMonoStyle, color = Color.White.copy(alpha = 0.4f))
                        Text(clockText, style = TechMonoStyle, color = Color.White.copy(alpha = 0.88f))
                    }
                }

                IconButton(onClick = { onOpenPopup(PlayerPopup.AUDIO); onBumpInteraction() }) {
                    Icon(Icons.Rounded.Audiotrack, contentDescription = "Audio track", tint = Color.White)
                }
                IconButton(onClick = { onOpenPopup(PlayerPopup.SUBTITLES); onBumpInteraction() }) {
                    Icon(
                        Icons.Rounded.Subtitles,
                        contentDescription = "Subtitles",
                        tint = if (!playbackState.subtitlesDisabled && playbackState.subtitleTracks.any { it.isSelected }) themePrimary else Color.White,
                    )
                }
                IconButton(
                    onClick = { onOpenPopup(PlayerPopup.MORE); onBumpInteraction() },
                    modifier = Modifier.testTag("player_more_button"),
                ) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = "More options", tint = Color.White)
                }
            }
            }

            // ── Bottom Bar (de-duplicated & responsive for portrait vs landscape) ──
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f))))
                    .navigationBarsPadding()
                    .displayCutoutPadding()
                    .padding(start = 12.dp, end = 12.dp, top = 14.dp, bottom = 6.dp),
            ) {
                AnimatedVisibility(
                    visible = isScrubbing && item != null,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 8.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.Black.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, themePrimary.copy(alpha = 0.65f)),
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            scrubPreviewBitmap?.takeIf { !it.isRecycled }?.let { bmp ->
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = "Seek preview frame",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .width(136.dp)
                                        .height(76.dp)
                                        .clip(RoundedCornerShape(8.dp)),
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(formatDuration(shownPosMs), style = TimecodeMonoStyle, color = Color.White)
                                if (isHorizontalSeeking) {
                                    val deltaSign = if (seekDeltaMs >= 0L) "+" else "-"
                                    Text(
                                        text = "($deltaSign${formatDuration(kotlin.math.abs(seekDeltaMs))})",
                                        style = TimecodeMonoStyle,
                                        color = themePrimary,
                                    )
                                }
                            }
                        }
                    }
                }

                // Seekbar
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(formatDuration(shownPosMs), style = TimecodeMonoStyle, color = Color.White)
                        if (isHorizontalSeeking) {
                            val deltaSign = if (seekDeltaMs >= 0L) "+" else "-"
                            Text(
                                text = "($deltaSign${formatDuration(kotlin.math.abs(seekDeltaMs))})",
                                style = TimecodeMonoStyle,
                                color = themePrimary,
                            )
                        }
                    }
                    Slider(
                        value = shownPosMs.toFloat(),
                        onValueChange = onScrubChange,
                        onValueChangeFinished = onScrubFinish,
                        valueRange = 0f..durationMs.toFloat(),
                        modifier = Modifier.weight(1f).padding(horizontal = 10.dp),
                        colors = SliderDefaults.colors(
                            thumbColor = themePrimary,
                            activeTrackColor = themePrimary,
                            inactiveTrackColor = Color.White.copy(alpha = 0.3f),
                        ),
                    )
                    Surface(
                        onClick = onToggleRemainingTime,
                        shape = RoundedCornerShape(6.dp),
                        color = Color.Transparent,
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        val rightText = if (settings.showRemainingTime) {
                            "-${formatDuration((durationMs - shownPosMs).coerceAtLeast(0L))}"
                        } else {
                            formatDuration(durationMs)
                        }
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)) {
                            Text(rightText, style = TimecodeMonoStyle, color = Color.White.copy(0.85f))
                        }
                    }
                }

                if (!isHorizontalSeeking) {
                    // Utility Row above bottom transport controls
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = onLock) {
                                Icon(Icons.Rounded.Lock, contentDescription = "Lock screen", tint = Color.White)
                            }
                            IconButton(onClick = { onToggleMute(); onBumpInteraction() }) {
                                Icon(
                                    imageVector = if (playbackState.isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = if (playbackState.isMuted) "Unmute" else "Mute",
                                    tint = if (playbackState.isMuted) boostAmber else Color.White,
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (!isCompact) {
                                IconButton(onClick = { onCycleRepeat(); onBumpInteraction() }) {
                                    Icon(
                                        imageVector = if (playbackState.repeatMode == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                                        contentDescription = "Repeat mode",
                                        tint = if (playbackState.repeatMode != Player.REPEAT_MODE_OFF) themePrimary else Color.White,
                                    )
                                }
                            }
                            IconButton(onClick = onEnterPip) {
                                Icon(Icons.Rounded.PictureInPictureAlt, contentDescription = "Picture in picture", tint = Color.White)
                            }
                            IconButton(
                                onClick = onRotate,
                                modifier = Modifier.testTag("player_rotate_button"),
                            ) {
                                Icon(
                                    Icons.Rounded.ScreenRotation,
                                    contentDescription = if (isRotatedFromOriginal) "Return to original orientation" else "Rotate screen",
                                    tint = if (isRotatedFromOriginal) themePrimary else Color.White,
                                )
                            }
                            // Tap to cycle aspect ratio; long-press to open video size list (+ Custom)
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .combinedClickable(
                                        onClick = onCycleAspect,
                                        onLongClick = {
                                            onOpenResizeList()
                                            onBumpInteraction()
                                        },
                                    )
                                    .testTag("player_resize_button"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    Icons.Rounded.AspectRatio,
                                    contentDescription = "Video size (${if (isCustomSizeActive) "Custom" else aspectRatioMode.label}). Long press for options.",
                                    tint = if (aspectRatioMode != AspectRatioMode.FIT || isCustomSizeActive) themePrimary else Color.White,
                                )
                            }
                        }
                    }

                    // Bottom Transport Row (Previous, Play/Pause, Next at very bottom of player screen)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        if (settings.showFrameStepButtons && !playbackState.isPlaying) {
                            IconButton(
                                onClick = { onStepFrame(false); onBumpInteraction() },
                                modifier = Modifier.size(48.dp),
                            ) {
                                Icon(
                                    Icons.Rounded.ChevronLeft,
                                    contentDescription = "Previous frame",
                                    tint = Color.White.copy(0.85f),
                                    modifier = Modifier.size(28.dp),
                                )
                            }
                        }
                        IconButton(
                            onClick = { onSkipPrev(); onBumpInteraction() },
                            modifier = Modifier.size(48.dp),
                        ) {
                            Icon(
                                Icons.Rounded.SkipPrevious,
                                contentDescription = "Previous",
                                tint = Color.White,
                                modifier = Modifier.size(32.dp),
                            )
                        }
                        Surface(
                            onClick = { onTogglePlay(); onBumpInteraction() },
                            shape = if (settings.material3Expressive) RoundedCornerShape(18.dp) else CircleShape,
                            color = Color.Black.copy(alpha = 0.48f),
                            border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .padding(horizontal = if (isCompact) 14.dp else 22.dp)
                                .size(54.dp)
                                .testTag("player_play_pause_button"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (playbackState.isPlaying) "Pause" else "Play",
                                    tint = Color.White,
                                    modifier = Modifier.size(32.dp),
                                )
                            }
                        }
                        IconButton(
                            onClick = { onSkipNext(); onBumpInteraction() },
                            modifier = Modifier.size(48.dp),
                        ) {
                            Icon(
                                Icons.Rounded.SkipNext,
                                contentDescription = "Next",
                                tint = Color.White,
                                modifier = Modifier.size(32.dp),
                            )
                        }
                        if (settings.showFrameStepButtons && !playbackState.isPlaying) {
                            IconButton(
                                onClick = { onStepFrame(true); onBumpInteraction() },
                                modifier = Modifier.size(48.dp),
                            ) {
                                Icon(
                                    Icons.Rounded.ChevronRight,
                                    contentDescription = "Next frame",
                                    tint = Color.White.copy(0.85f),
                                    modifier = Modifier.size(28.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
