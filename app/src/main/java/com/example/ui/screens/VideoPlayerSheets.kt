package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import com.example.data.AppSettings
import com.example.data.AspectRatioMode
import com.example.data.BookmarkEntity
import com.example.data.DecoderMode
import com.example.data.EqPreset
import com.example.data.MediaItemEntity
import com.example.data.TrackInfo
import com.example.data.formatDuration
import com.example.playback.FramePreviewHelper
import com.example.playback.PlaybackUiState
import com.example.ui.components.InfoRow
import com.example.ui.theme.TechMonoStyle
import com.example.ui.theme.TimecodeMonoStyle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.util.Locale

internal enum class DoubleTapZone { LEFT, CENTER, RIGHT }

internal enum class PlayerPopup {
    NONE,
    MORE,
    DECODER,
    SYNC,
    SUBTITLES,
    AUDIO,
    SPEED,
    INFO,
    BOOKMARKS,
    EQ,
    DISPLAY,
    SLEEP,
    QUEUE,
}

/**
 * Pure 30% / 40% / 30% horizontal double-tap zone resolver.
 */
internal fun resolveDoubleTapZone(tapX: Float, width: Float): DoubleTapZone {
    if (width <= 0f) return DoubleTapZone.CENTER
    val fraction = tapX / width
    return when {
        fraction < 0.30f -> DoubleTapZone.LEFT
        fraction > 0.70f -> DoubleTapZone.RIGHT
        else -> DoubleTapZone.CENTER
    }
}

/**
 * Narrow floating popup panel anchored near its triggering player menu button.
 */
@Composable
internal fun PlayerAnchoredPopup(
    title: String,
    alignment: Alignment = Alignment.TopEnd,
    topPadding: Dp = 56.dp,
    bottomPadding: Dp = 0.dp,
    endPadding: Dp = 10.dp,
    startPadding: Dp = 10.dp,
    maxWidth: Dp = 292.dp,
    maxHeight: Dp = 420.dp,
    uiBlurEnabled: Boolean = false,
    material3Expressive: Boolean = false,
    testTag: String? = null,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    BackHandler(onBack = onDismiss)

    val useBlur = uiBlurEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val cornerRadius = if (material3Expressive) 24.dp else 16.dp
    val surfaceAlpha = if (uiBlurEnabled) 0.86f else 0.95f

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .let { if (useBlur) it.blur(12.dp) else it }
                .background(Color.Black.copy(alpha = if (uiBlurEnabled) 0.42f else 0.28f)),
        )

        val anchorMod = Modifier
            .align(alignment)
            .let {
                if (alignment == Alignment.TopEnd || alignment == Alignment.TopStart || alignment == Alignment.TopCenter) {
                    it.statusBarsPadding()
                } else {
                    it.navigationBarsPadding()
                }
            }
            .displayCutoutPadding()
            .padding(top = topPadding, bottom = bottomPadding, start = startPadding, end = endPadding)
            .widthIn(min = 236.dp, max = maxWidth)
            .heightIn(max = maxHeight)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            )
            .let { if (testTag != null) it.testTag(testTag) else it }

        val currentScheme = MaterialTheme.colorScheme
        val popupScheme = remember(currentScheme) {
            darkColorScheme(
                primary = currentScheme.primary,
                onPrimary = currentScheme.onPrimary,
                primaryContainer = currentScheme.primary.copy(alpha = 0.26f),
                onPrimaryContainer = Color.White,
                secondary = currentScheme.secondary,
                onSecondary = currentScheme.onSecondary,
                secondaryContainer = currentScheme.secondary.copy(alpha = 0.24f),
                onSecondaryContainer = Color.White,
                tertiary = currentScheme.tertiary,
                surface = Color(0xFF141820),
                surfaceContainer = Color(0xFF1A202B),
                surfaceContainerHigh = Color(0xFF222936),
                surfaceContainerHighest = Color(0xFF2B3444),
                onSurface = Color.White,
                onSurfaceVariant = Color.White.copy(alpha = 0.72f),
                outline = Color.White.copy(alpha = 0.28f),
                outlineVariant = Color.White.copy(alpha = 0.14f),
            )
        }

        MaterialTheme(colorScheme = popupScheme, typography = MaterialTheme.typography) {
            Surface(
                modifier = anchorMod,
                shape = RoundedCornerShape(cornerRadius),
                color = Color(0xFF141820).copy(alpha = surfaceAlpha),
                contentColor = Color.White,
                border = BorderStroke(if (uiBlurEnabled) 1.dp else 0.8.dp, Color.White.copy(alpha = if (uiBlurEnabled) 0.24f else 0.16f)),
                shadowElevation = 12.dp,
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 2.dp, top = 4.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.size(48.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close $title",
                                tint = Color.White.copy(alpha = 0.72f),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        content = content,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PlayerPopupsHost(
    activePopup: PlayerPopup,
    isCompact: Boolean,
    item: MediaItemEntity?,
    isPrivate: Boolean,
    playbackState: PlaybackUiState,
    settings: AppSettings,
    bookmarks: List<BookmarkEntity>,
    aspectRatioMode: AspectRatioMode,
    zoomScale: Float,
    isMirrored: Boolean,
    nightDimStrength: Float,
    warmthTintStrength: Float,
    hasSyncOffset: Boolean,
    hasImageAdjust: Boolean,
    themePrimary: Color,
    themeSecondary: Color,
    context: Context,
    coroutineScope: CoroutineScope,
    onSelectPopup: (PlayerPopup) -> Unit,
    onOpenSubtitlePicker: () -> Unit,
    onCloseToAudio: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onCycleRepeat: () -> Unit,
    onSetAbLoop: () -> Unit,
    onClearAbLoop: () -> Unit,
    onSetSleepMinutes: (Int?) -> Unit,
    onJumpToQueueItem: (MediaItemEntity) -> Unit,
    onMoveQueueItem: (Int, Int) -> Unit,
    onSelectAudioTrack: (TrackInfo) -> Unit,
    onSelectSubtitleTrack: (TrackInfo?) -> Unit,
    onSetSpeedPitch: (Float, Float) -> Unit,
    onUpdateAudioDelay: (Long) -> Unit,
    onUpdateSubtitleDelay: (Long) -> Unit,
    onAddBookmark: (Long, String) -> Unit,
    onDeleteBookmark: (String) -> Unit,
    onAspectRatioChange: (AspectRatioMode) -> Unit,
    onZoomChange: (Float) -> Unit,
    onMirroredChange: (Boolean) -> Unit,
    onNightDimChange: (Float) -> Unit,
    onWarmthChange: (Float) -> Unit,
    onResetTransform: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
) {
    val dismiss = { onSelectPopup(PlayerPopup.NONE) }
    val blur = settings.uiBlurEnabled
    val expressive = settings.material3Expressive

    when (activePopup) {
        PlayerPopup.NONE -> Unit

        PlayerPopup.DECODER -> DecoderPickerPopup(
            currentMode = playbackState.activeDecoderMode,
            themePrimary = themePrimary,
            uiBlurEnabled = blur,
            material3Expressive = expressive,
            onSelectMode = { mode -> onUpdateSettings { it.copy(decoderMode = mode) } },
            onDismiss = dismiss,
        )

        PlayerPopup.SYNC -> SyncOffsetPopup(
            audioDelayMs = playbackState.audioDelayMs,
            subDelayMs = item?.subtitleDelayMs ?: 0L,
            themePrimary = themePrimary,
            themeSecondary = themeSecondary,
            uiBlurEnabled = blur,
            material3Expressive = expressive,
            onUpdateAudioDelay = onUpdateAudioDelay,
            onSaveDefaultAudioDelay = { delay -> onUpdateSettings { it.copy(defaultAudioDelayMs = delay) } },
            onUpdateSubtitleDelay = onUpdateSubtitleDelay,
            onDismiss = dismiss,
        )

        PlayerPopup.MORE -> PlayerAnchoredPopup(
            title = "Options",
            alignment = Alignment.TopEnd,
            topPadding = 56.dp,
            endPadding = 8.dp,
            maxWidth = 264.dp,
            maxHeight = 460.dp,
            uiBlurEnabled = blur,
            material3Expressive = expressive,
            testTag = "player_more_popup",
            onDismiss = dismiss,
        ) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                maxItemsInEachRow = 2,
            ) {
                MoreOptionTile(Icons.Rounded.Sync, "A/V Sync", hasSyncOffset, Modifier.weight(1f)) { onSelectPopup(PlayerPopup.SYNC) }
                MoreOptionTile(Icons.Rounded.GraphicEq, "Equalizer", settings.eqEnabled, Modifier.weight(1f)) { onSelectPopup(PlayerPopup.EQ) }
                if (isCompact) {
                    MoreOptionTile(Icons.Rounded.Speed, "Speed", playbackState.speed != 1f, Modifier.weight(1f)) { onSelectPopup(PlayerPopup.SPEED) }
                    MoreOptionTile(Icons.Rounded.Repeat, "Repeat", playbackState.repeatMode != Player.REPEAT_MODE_OFF, Modifier.weight(1f)) { onCycleRepeat() }
                }
                MoreOptionTile(Icons.Rounded.Tune, "Display", hasImageAdjust, Modifier.weight(1f)) { onSelectPopup(PlayerPopup.DISPLAY) }
                val abActive = playbackState.abLoopAMs != null
                MoreOptionTile(Icons.Rounded.Repeat, if (abActive) "A–B On" else "A–B Loop", abActive, Modifier.weight(1f)) { dismiss(); onSetAbLoop() }
                MoreOptionTile(Icons.Rounded.Bedtime, "Sleep", playbackState.sleepTimerRemainingMs != null, Modifier.weight(1f)) { onSelectPopup(PlayerPopup.SLEEP) }
                MoreOptionTile(Icons.Rounded.BookmarkAdd, "Marks (${bookmarks.size})", bookmarks.isNotEmpty(), Modifier.weight(1f)) { onSelectPopup(PlayerPopup.BOOKMARKS) }
                MoreOptionTile(Icons.AutoMirrored.Rounded.QueueMusic, "Queue (${playbackState.queue.size})", false, Modifier.weight(1f)) { onSelectPopup(PlayerPopup.QUEUE) }
                if (!isPrivate && settings.backgroundVideoAudio) {
                    MoreOptionTile(Icons.Rounded.Headphones, "Play Audio", false, Modifier.weight(1f)) { dismiss(); onCloseToAudio() }
                }
                if (!isPrivate && item != null) {
                    MoreOptionTile(Icons.Rounded.CameraAlt, "Screenshot", false, Modifier.weight(1f)) {
                        dismiss()
                        coroutineScope.launch {
                            val saved = FramePreviewHelper.saveScreenshot(
                                context = context,
                                uriString = item.uriString,
                                title = item.title,
                                positionMs = playbackState.positionMs,
                            )
                            Toast.makeText(
                                context,
                                if (saved) "Screenshot saved to Pictures/VortexPlay" else "Could not capture frame",
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                    }
                }
                MoreOptionTile(Icons.Rounded.Info, "Media Info", false, Modifier.weight(1f)) { onSelectPopup(PlayerPopup.INFO) }
            }
        }

        PlayerPopup.DISPLAY -> PlayerAnchoredPopup(
            title = "Display",
            alignment = Alignment.TopEnd,
            topPadding = 56.dp,
            endPadding = 10.dp,
            maxWidth = 286.dp,
            uiBlurEnabled = blur,
            material3Expressive = expressive,
            testTag = "player_display_popup",
            onDismiss = dismiss,
        ) {
            Text("Aspect / Crop", style = MaterialTheme.typography.labelLarge, color = Color.White)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                AspectRatioMode.entries.forEach { mode ->
                    FilterChip(
                        selected = aspectRatioMode == mode,
                        onClick = { onAspectRatioChange(mode) },
                        label = { Text(mode.label, style = MaterialTheme.typography.labelSmall) },
                    )
                }
            }
            Text("Zoom: ${(zoomScale * 100f).toInt()}%", style = TechMonoStyle, color = Color.White)
            Slider(
                value = zoomScale,
                onValueChange = onZoomChange,
                valueRange = 0.5f..4.0f,
                colors = SliderDefaults.colors(thumbColor = themePrimary, activeTrackColor = themePrimary, inactiveTrackColor = Color.White.copy(alpha = 0.25f)),
            )
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Flip, null, tint = themePrimary, modifier = Modifier.size(18.dp))
                    Text("Mirror Horizontal", style = MaterialTheme.typography.labelLarge, color = Color.White)
                }
                Switch(checked = isMirrored, onCheckedChange = onMirroredChange)
            }
            Text("Night Dim: ${(nightDimStrength * 100).toInt()}%", style = TechMonoStyle, color = Color.White)
            Slider(
                value = nightDimStrength,
                onValueChange = onNightDimChange,
                valueRange = 0f..0.7f,
                colors = SliderDefaults.colors(thumbColor = themePrimary, activeTrackColor = themePrimary, inactiveTrackColor = Color.White.copy(alpha = 0.25f)),
            )
            Text("Warmth Tint: ${(warmthTintStrength * 100).toInt()}%", style = TechMonoStyle, color = Color.White)
            Slider(
                value = warmthTintStrength,
                onValueChange = onWarmthChange,
                valueRange = 0f..1f,
                colors = SliderDefaults.colors(thumbColor = themePrimary, activeTrackColor = themePrimary, inactiveTrackColor = Color.White.copy(alpha = 0.25f)),
            )
            OutlinedButton(onClick = onResetTransform, modifier = Modifier.fillMaxWidth()) {
                Text("Reset Transform", color = Color.White)
            }
        }

        PlayerPopup.SLEEP -> SleepTimerPopup(
            activeRemainingMs = playbackState.sleepTimerRemainingMs,
            uiBlurEnabled = blur,
            material3Expressive = expressive,
            onSetMinutes = onSetSleepMinutes,
            onDismiss = dismiss,
        )

        PlayerPopup.QUEUE -> PlayerAnchoredPopup(
            title = "Queue (${playbackState.queue.size})",
            alignment = Alignment.TopEnd,
            topPadding = 56.dp,
            endPadding = 10.dp,
            maxWidth = 296.dp,
            maxHeight = 400.dp,
            uiBlurEnabled = blur,
            material3Expressive = expressive,
            testTag = "player_queue_popup",
            onDismiss = dismiss,
        ) {
            playbackState.queue.forEachIndexed { idx, qItem ->
                val active = idx == playbackState.queueIndex
                Surface(
                    onClick = { onJumpToQueueItem(qItem); dismiss() },
                    shape = RoundedCornerShape(10.dp),
                    color = if (active) themePrimary.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.06f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(start = 10.dp, top = 4.dp, bottom = 4.dp, end = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            qItem.title,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (active) themePrimary else Color.White,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        IconButton(onClick = { onMoveQueueItem(idx, idx - 1) }, enabled = idx > 0) {
                            Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", tint = Color.White, modifier = Modifier.size(16.dp))
                        }
                        IconButton(onClick = { onMoveQueueItem(idx, idx + 1) }, enabled = idx < playbackState.queue.lastIndex) {
                            Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", tint = Color.White, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        PlayerPopup.SUBTITLES -> PlayerAnchoredPopup(
            title = "Subtitles",
            alignment = Alignment.TopEnd,
            topPadding = 56.dp,
            endPadding = 32.dp,
            maxWidth = 280.dp,
            uiBlurEnabled = blur,
            material3Expressive = expressive,
            testTag = "player_subtitles_popup",
            onDismiss = dismiss,
        ) {
            Button(
                onClick = { onOpenSubtitlePicker(); dismiss() },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Rounded.Subtitles, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Open Subtitle File", style = MaterialTheme.typography.labelLarge)
            }
            TrackRow("Disable subtitles", playbackState.subtitlesDisabled) { onSelectSubtitleTrack(null); dismiss() }
            playbackState.subtitleTracks.forEach { tr ->
                TrackRow(tr.label, !playbackState.subtitlesDisabled && tr.isSelected) { onSelectSubtitleTrack(tr); dismiss() }
            }
            Text("Size: ${settings.subtitleFontSizeSp.toInt()} sp", style = TechMonoStyle, color = Color.White)
            Slider(
                value = settings.subtitleFontSizeSp,
                onValueChange = { v -> onUpdateSettings { it.copy(subtitleFontSizeSp = v) } },
                valueRange = 12f..32f,
                colors = SliderDefaults.colors(thumbColor = themePrimary, activeTrackColor = themePrimary, inactiveTrackColor = Color.White.copy(alpha = 0.25f)),
            )
            OutlinedButton(onClick = { onSelectPopup(PlayerPopup.SYNC) }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.Sync, null, tint = Color.White, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Sync (${item?.subtitleDelayMs ?: 0L} ms)", color = Color.White)
            }
        }

        PlayerPopup.AUDIO -> PlayerAnchoredPopup(
            title = "Audio",
            alignment = Alignment.TopEnd,
            topPadding = 56.dp,
            endPadding = 56.dp,
            maxWidth = 276.dp,
            uiBlurEnabled = blur,
            material3Expressive = expressive,
            testTag = "player_audio_popup",
            onDismiss = dismiss,
        ) {
            if (playbackState.audioTracks.isEmpty()) {
                Text("No alternate audio tracks detected.", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.68f))
            } else {
                playbackState.audioTracks.forEach { tr ->
                    TrackRow(tr.label, tr.isSelected) { onSelectAudioTrack(tr); dismiss() }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = { onSelectPopup(PlayerPopup.SYNC) }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.Sync, null, tint = Color.White, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Sync", color = Color.White, style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(onClick = { onSelectPopup(PlayerPopup.EQ) }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.GraphicEq, null, tint = Color.White, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("EQ", color = Color.White, style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        PlayerPopup.SPEED -> PlayerAnchoredPopup(
            title = "Speed",
            alignment = Alignment.BottomCenter,
            topPadding = 0.dp,
            bottomPadding = 82.dp,
            maxWidth = 280.dp,
            uiBlurEnabled = blur,
            material3Expressive = expressive,
            testTag = "player_speed_popup",
            onDismiss = dismiss,
        ) {
            Text(
                "${String.format(Locale.US, "%.2f×", playbackState.speed)} • Pitch ${String.format(Locale.US, "%.2f×", playbackState.pitch)}",
                style = TechMonoStyle,
                color = Color.White,
            )
            Slider(
                value = playbackState.speed,
                onValueChange = { onSetSpeedPitch(it, playbackState.pitch) },
                valueRange = 0.25f..4.0f,
                colors = SliderDefaults.colors(thumbColor = themePrimary, activeTrackColor = themePrimary, inactiveTrackColor = Color.White.copy(alpha = 0.25f)),
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f, 3.0f).forEach { spd ->
                    FilterChip(
                        selected = kotlin.math.abs(playbackState.speed - spd) < 0.02f,
                        onClick = { onSetSpeedPitch(spd, 1.0f) },
                        label = { Text("${spd}×", style = MaterialTheme.typography.labelSmall) },
                    )
                }
            }
            if (playbackState.abLoopAMs != null) {
                OutlinedButton(onClick = onClearAbLoop, modifier = Modifier.fillMaxWidth()) {
                    Text("Clear A–B Loop", color = Color.White)
                }
            }
        }

        PlayerPopup.INFO -> {
            val d = playbackState.diagnostics
            PlayerAnchoredPopup(
                title = "Media Info",
                alignment = Alignment.TopEnd,
                topPadding = 56.dp,
                endPadding = 10.dp,
                maxWidth = 304.dp,
                maxHeight = 440.dp,
                uiBlurEnabled = blur,
                material3Expressive = expressive,
                testTag = "player_info_popup",
                onDismiss = dismiss,
            ) {
                InfoRow("Engine Mode", settings.performanceMode.label)
                InfoRow("Container", d.container)
                InfoRow("Video Codec", d.videoCodec)
                InfoRow("Video Decoder", d.videoDecoder)
                InfoRow("Accel", when (d.videoIsHardware) { true -> "HW (MediaCodec)"; false -> "SW"; null -> "—" })
                InfoRow("Resolution", d.resolution)
                InfoRow("Frame Rate", d.frameRate)
                InfoRow("Video Bitrate", d.videoBitrate)
                InfoRow("Dropped Frames", d.droppedFrames.toString())
                InfoRow("Audio Codec", d.audioCodec)
                InfoRow("Audio Decoder", d.audioDecoder)
                InfoRow("Channels", d.audioChannels)
                InfoRow("Sample Rate", d.audioSampleRate)
                InfoRow("Audio Bitrate", d.audioBitrate)
                InfoRow("A/V Sync", "${playbackState.audioDelayMs} ms")
                OutlinedButton(
                    onClick = {
                        val summary = buildString {
                            appendLine("VortexPlay Codec Diagnostics")
                            appendLine("Title: ${item?.title ?: "—"}")
                            appendLine("Engine Mode: ${settings.performanceMode.label}")
                            appendLine("Container: ${d.container}")
                            appendLine("Video: ${d.videoCodec} (${d.resolution}, ${d.frameRate}, ${d.videoBitrate})")
                            appendLine("Video Decoder: ${d.videoDecoder}")
                            appendLine("Dropped Frames: ${d.droppedFrames}")
                            appendLine("Audio: ${d.audioCodec} (${d.audioChannels}, ${d.audioSampleRate}, ${d.audioBitrate})")
                            appendLine("Audio Decoder: ${d.audioDecoder}")
                            appendLine("A/V Sync Offset: ${playbackState.audioDelayMs} ms")
                        }
                        val share = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "VortexPlay Media Info")
                            putExtra(Intent.EXTRA_TEXT, summary)
                        }
                        runCatching { context.startActivity(Intent.createChooser(share, "Share Codec Info")) }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("share_codec_info_button"),
                ) {
                    Icon(Icons.Rounded.Share, null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Share Info", color = Color.White)
                }
            }
        }

        PlayerPopup.BOOKMARKS -> {
            var note by remember { mutableStateOf("") }
            PlayerAnchoredPopup(
                title = "Bookmarks",
                alignment = Alignment.TopEnd,
                topPadding = 56.dp,
                endPadding = 10.dp,
                maxWidth = 286.dp,
                uiBlurEnabled = blur,
                material3Expressive = expressive,
                testTag = "player_bookmarks_popup",
                onDismiss = dismiss,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text(formatDuration(playbackState.positionMs)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    Button(onClick = { onAddBookmark(playbackState.positionMs, note); note = "" }) { Text("Add") }
                }
                bookmarks.forEach { bm ->
                    Surface(
                        onClick = { onSeekTo(bm.positionMs); dismiss() },
                        shape = RoundedCornerShape(10.dp),
                        color = Color.White.copy(alpha = 0.08f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 10.dp, top = 6.dp, bottom = 6.dp, end = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(formatDuration(bm.positionMs), style = TimecodeMonoStyle, color = themePrimary)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                bm.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            IconButton(onClick = { onDeleteBookmark(bm.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete bookmark", tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        PlayerPopup.EQ -> PlayerEqualizerPopup(
            settings = settings,
            themePrimary = themePrimary,
            uiBlurEnabled = blur,
            material3Expressive = expressive,
            onUpdateSettings = onUpdateSettings,
            onDismiss = dismiss,
        )
    }
}

@Composable
internal fun DecoderPickerPopup(
    currentMode: DecoderMode,
    themePrimary: Color,
    uiBlurEnabled: Boolean,
    material3Expressive: Boolean,
    onSelectMode: (DecoderMode) -> Unit,
    onDismiss: () -> Unit,
) {
    PlayerAnchoredPopup(
        title = "Decoder / Codec",
        alignment = Alignment.TopEnd,
        topPadding = 56.dp,
        endPadding = 84.dp,
        maxWidth = 276.dp,
        uiBlurEnabled = uiBlurEnabled,
        material3Expressive = material3Expressive,
        testTag = "player_decoder_popup",
        onDismiss = onDismiss,
    ) {
        DecoderMode.entries.forEach { mode ->
            val selected = currentMode == mode
            Surface(
                onClick = { onSelectMode(mode); onDismiss() },
                shape = RoundedCornerShape(12.dp),
                color = if (selected) themePrimary.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.06f),
                border = if (selected) BorderStroke(0.8.dp, themePrimary.copy(alpha = 0.6f)) else null,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            mode.label,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = if (selected) themePrimary else Color.White,
                        )
                        Text(
                            mode.description,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.68f),
                        )
                    }
                    if (selected) {
                        Icon(Icons.Rounded.Check, contentDescription = "Selected", tint = themePrimary, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SyncOffsetPopup(
    audioDelayMs: Long,
    subDelayMs: Long,
    themePrimary: Color,
    themeSecondary: Color,
    uiBlurEnabled: Boolean,
    material3Expressive: Boolean,
    onUpdateAudioDelay: (Long) -> Unit,
    onSaveDefaultAudioDelay: (Long) -> Unit,
    onUpdateSubtitleDelay: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    PlayerAnchoredPopup(
        title = "A/V Sync",
        alignment = Alignment.BottomCenter,
        topPadding = 0.dp,
        bottomPadding = 82.dp,
        maxWidth = 300.dp,
        uiBlurEnabled = uiBlurEnabled,
        material3Expressive = material3Expressive,
        testTag = "player_sync_popup",
        onDismiss = onDismiss,
    ) {
        val audioSign = if (audioDelayMs >= 0) "+" else ""
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("Audio Delay", style = MaterialTheme.typography.labelLarge, color = Color.White)
            Text(
                "${audioSign}${audioDelayMs} ms",
                style = TechMonoStyle,
                color = if (audioDelayMs != 0L) themePrimary else Color.White.copy(alpha = 0.7f),
            )
        }
        Slider(
            value = audioDelayMs.toFloat().coerceIn(-3000f, 3000f),
            onValueChange = { onUpdateAudioDelay((it / 25f).toLong() * 25L) },
            valueRange = -3000f..3000f,
            colors = SliderDefaults.colors(
                thumbColor = themePrimary,
                activeTrackColor = themePrimary,
                inactiveTrackColor = Color.White.copy(alpha = 0.25f),
            ),
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf(-500L to "-500", -100L to "-100", 0L to "0", 100L to "+100", 500L to "+500")
                .forEach { (delta, lbl) ->
                    FilterChip(
                        selected = delta == 0L && audioDelayMs == 0L,
                        onClick = { onUpdateAudioDelay(if (delta == 0L) 0L else audioDelayMs + delta) },
                        label = { Text(lbl, style = MaterialTheme.typography.labelSmall) },
                    )
                }
        }
        OutlinedButton(
            onClick = { onSaveDefaultAudioDelay(audioDelayMs) },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Save ${audioSign}${audioDelayMs} ms Default", color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }

        HorizontalDivider(color = Color.White.copy(alpha = 0.12f))

        val subSign = if (subDelayMs >= 0) "+" else ""
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("Subtitle Delay", style = MaterialTheme.typography.labelLarge, color = Color.White)
            Text(
                "${subSign}${subDelayMs} ms",
                style = TechMonoStyle,
                color = if (subDelayMs != 0L) themeSecondary else Color.White.copy(alpha = 0.7f),
            )
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf(-500L to "-500", -100L to "-100", 0L to "0", 100L to "+100", 500L to "+500")
                .forEach { (delta, lbl) ->
                    FilterChip(
                        selected = delta == 0L && subDelayMs == 0L,
                        onClick = { onUpdateSubtitleDelay(if (delta == 0L) 0L else subDelayMs + delta) },
                        label = { Text(lbl, style = MaterialTheme.typography.labelSmall) },
                    )
                }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SleepTimerPopup(
    activeRemainingMs: Long?,
    uiBlurEnabled: Boolean,
    material3Expressive: Boolean,
    onSetMinutes: (Int?) -> Unit,
    onDismiss: () -> Unit,
) {
    PlayerAnchoredPopup(
        title = "Sleep Timer",
        alignment = Alignment.TopEnd,
        topPadding = 56.dp,
        endPadding = 10.dp,
        maxWidth = 256.dp,
        uiBlurEnabled = uiBlurEnabled,
        material3Expressive = material3Expressive,
        testTag = "player_sleep_popup",
        onDismiss = onDismiss,
    ) {
        Text("10-second fade-out before pausing", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.68f))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            FilterChip(
                selected = activeRemainingMs == null,
                onClick = { onSetMinutes(null); onDismiss() },
                label = { Text("Off") },
            )
            listOf(10, 15, 30, 45, 60, 90).forEach { mins ->
                FilterChip(
                    selected = false,
                    onClick = { onSetMinutes(mins); onDismiss() },
                    label = { Text("${mins}m") },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PlayerEqualizerPopup(
    settings: AppSettings,
    themePrimary: Color,
    uiBlurEnabled: Boolean,
    material3Expressive: Boolean,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onDismiss: () -> Unit,
) {
    val labels = listOf("60Hz", "230Hz", "910Hz", "3.6kHz", "14kHz")

    PlayerAnchoredPopup(
        title = "Equalizer",
        alignment = Alignment.TopEnd,
        topPadding = 56.dp,
        endPadding = 10.dp,
        maxWidth = 296.dp,
        maxHeight = 440.dp,
        uiBlurEnabled = uiBlurEnabled,
        material3Expressive = material3Expressive,
        testTag = "player_eq_popup",
        onDismiss = onDismiss,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = themePrimary, modifier = Modifier.size(18.dp))
                Text("5-Band EQ", style = MaterialTheme.typography.labelLarge, color = Color.White)
            }
            Switch(
                checked = settings.eqEnabled,
                onCheckedChange = { enabled -> onUpdateSettings { it.copy(eqEnabled = enabled) } },
            )
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            EqPreset.entries.forEach { preset ->
                val selected = settings.eqPreset == preset
                FilterChip(
                    selected = selected,
                    onClick = {
                        onUpdateSettings {
                            val targetBands = if (preset == EqPreset.CUSTOM) it.customEqBandGainsMb else preset.gainsMb
                            it.copy(eqEnabled = true, eqPreset = preset, eqBandGainsMb = targetBands)
                        }
                    },
                    label = { Text(preset.label, style = MaterialTheme.typography.labelSmall) },
                )
            }
        }
        labels.forEachIndexed { idx, freq ->
            val gainMb = settings.eqBandGainsMb.getOrElse(idx) { 0 }
            val gainDb = gainMb / 100f
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(freq, style = TechMonoStyle, color = Color.White.copy(alpha = 0.72f), modifier = Modifier.width(44.dp))
                Slider(
                    value = gainMb.toFloat(),
                    onValueChange = { v ->
                        val next = settings.eqBandGainsMb.toMutableList()
                        while (next.size < 5) next.add(0)
                        next[idx] = v.toInt()
                        onUpdateSettings { it.copy(eqEnabled = true, eqPreset = EqPreset.CUSTOM, eqBandGainsMb = next) }
                    },
                    valueRange = -1500f..1500f,
                    enabled = settings.eqEnabled,
                    modifier = Modifier.weight(1f),
                    colors = SliderDefaults.colors(
                        thumbColor = themePrimary,
                        activeTrackColor = themePrimary,
                        inactiveTrackColor = Color.White.copy(alpha = 0.25f),
                    ),
                )
                Text(String.format(Locale.US, "%+.0f", gainDb), style = TimecodeMonoStyle, color = Color.White, modifier = Modifier.width(28.dp))
            }
        }
        Text("Bass Boost ${settings.bassBoostStrength / 10}%", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.85f))
        Slider(
            value = settings.bassBoostStrength.toFloat(),
            onValueChange = { v -> onUpdateSettings { it.copy(eqEnabled = true, bassBoostStrength = v.toInt()) } },
            valueRange = 0f..1000f,
            colors = SliderDefaults.colors(
                thumbColor = themePrimary,
                activeTrackColor = themePrimary,
                inactiveTrackColor = Color.White.copy(alpha = 0.25f),
            ),
        )
    }
}

@Composable
private fun MoreOptionTile(
    icon: ImageVector,
    label: String,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (active) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f) else MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                icon,
                contentDescription = label,
                tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(20.dp),
            )
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun TrackRow(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
            if (selected) Icon(Icons.Rounded.Check, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary)
        }
    }
}
