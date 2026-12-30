package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AppSettings
import com.example.data.DecoderMode
import com.example.data.EqPreset
import com.example.data.MediaItemEntity
import com.example.data.MediaKind
import com.example.data.formatDuration
import com.example.data.formatFileSize
import com.example.playback.PlaybackUiState
import com.example.ui.theme.TechMonoStyle
import com.example.ui.theme.TimecodeMonoStyle
import java.io.File
import java.util.Locale

@Composable
fun CodecBadge(
    text: String,
    modifier: Modifier = Modifier,
    accent: Color = MaterialTheme.colorScheme.primary,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = accent.copy(alpha = 0.14f),
        border = androidx.compose.foundation.BorderStroke(0.5.dp, accent.copy(alpha = 0.4f)),
    ) {
        Text(
            text = text.uppercase(Locale.US),
            style = TechMonoStyle,
            color = accent,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            maxLines = 1,
        )
    }
}

@Composable
fun PerformanceModePill(
    isLite: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = if (isLite) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
    Surface(
        onClick = onToggle,
        modifier = modifier.testTag("performance_mode_toggle_pill"),
        shape = RoundedCornerShape(50),
        color = accent.copy(alpha = 0.14f),
        border = androidx.compose.foundation.BorderStroke(0.8.dp, accent.copy(alpha = 0.48f)),
    ) {
        Text(
            text = if (isLite) "LITE" else "FULL",
            style = TechMonoStyle,
            color = accent,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
            maxLines = 1,
        )
    }
}

@Composable
fun CodecEnginePill(
    decoderMode: DecoderMode,
    preferFfmpeg: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = when (decoderMode) {
        DecoderMode.HW_SW -> MaterialTheme.colorScheme.primary
        DecoderMode.HW -> MaterialTheme.colorScheme.secondary
        DecoderMode.SW -> MaterialTheme.colorScheme.tertiary
    }
    val label = if (decoderMode == DecoderMode.SW && preferFfmpeg) {
        "SW • FF"
    } else {
        decoderMode.shortLabel
    }
    Surface(
        onClick = onClick,
        modifier = modifier.testTag("codec_engine_pill"),
        shape = RoundedCornerShape(50),
        color = accent.copy(alpha = 0.14f),
        border = androidx.compose.foundation.BorderStroke(0.8.dp, accent.copy(alpha = 0.45f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Memory,
                contentDescription = "Decoder engine",
                tint = accent,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = label,
                style = TechMonoStyle,
                color = accent,
            )
        }
    }
}

@Composable
fun MediaThumbnail(
    item: MediaItemEntity,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 14.dp,
    aspectRatioValue: Float? = null,
) {
    val thumbFile = item.thumbnailPath?.let { File(it) }?.takeIf { it.exists() }
    val fallbackRes = if (item.mediaKind == MediaKind.AUDIO) R.drawable.img_audio_artwork else R.drawable.img_cinema_hero
    val previewPainter = if (LocalInspectionMode.current) painterResource(fallbackRes) else null

    val shape = RoundedCornerShape(cornerRadius)
    val baseModifier = if (aspectRatioValue != null) {
        modifier.aspectRatio(aspectRatioValue).clip(shape)
    } else {
        modifier.clip(shape)
    }

    Box(
        modifier = baseModifier.background(MaterialTheme.colorScheme.surfaceContainerHigh),
        contentAlignment = Alignment.Center,
    ) {
        val context = androidx.compose.ui.platform.LocalContext.current
        val imageLoader = remember(context) { com.example.VortexApp.getImageLoader(context) }
        AsyncImage(
            model = thumbFile ?: fallbackRes,
            contentDescription = item.title,
            imageLoader = imageLoader,
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        if (thumbFile == null && item.mediaKind != MediaKind.AUDIO) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.32f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.VideoLibrary,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(28.dp),
                )
            }
        }
    }
}

@Composable
fun MiniAudioPlayerBar(
    playbackState: PlaybackUiState,
    onOpenFullPlayer: () -> Unit,
    onTogglePlay: () -> Unit,
    onSkipNext: () -> Unit,
    modifier: Modifier = Modifier,
    liteMode: Boolean = false,
    onSkipPrev: (() -> Unit)? = null,
    onClose: (() -> Unit)? = null,
) {
    val item = playbackState.currentItem ?: return
    val progress = if (playbackState.durationMs > 0L) {
        (playbackState.positionMs.toFloat() / playbackState.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    val expressive = LocalVortexExpressive.current
    val blurEnabled = LocalVortexUiBlur.current && !liteMode
    val barShape = RoundedCornerShape(if (expressive) 26.dp else 20.dp)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 4.dp)
            .clip(barShape)
            .clickable(onClick = onOpenFullPlayer)
            .border(
                0.8.dp,
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (expressive) 0.55f else 0.35f),
                barShape,
            )
            .testTag("mini_audio_player_bar"),
        color = if (blurEnabled) Color.Transparent else vortexGlassColor(MaterialTheme.colorScheme.surfaceContainerHigh, false, expressive),
        tonalElevation = if (liteMode || blurEnabled) 0.dp else 4.dp,
    ) {
        FrostedGlassBackdrop(
            enabled = blurEnabled,
            tintPrimary = MaterialTheme.colorScheme.primary,
            tintSecondary = MaterialTheme.colorScheme.secondary,
            surfaceColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 10.dp, end = 2.dp, top = 6.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (item.thumbnailPath != null) {
                            MediaThumbnail(item = item, modifier = Modifier.fillMaxSize(), cornerRadius = 10.dp)
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.MusicNote,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = if (playbackState.isPlaying) {
                                "Playing"
                            } else {
                                item.artist.ifBlank { "Paused" }
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (playbackState.isPlaying) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (onSkipPrev != null) {
                        IconButton(
                            onClick = onSkipPrev,
                            modifier = Modifier.testTag("mini_player_prev"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SkipNext,
                                contentDescription = "Previous",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier
                                    .size(22.dp)
                                    .graphicsLayer { rotationZ = 180f },
                            )
                        }
                    }
                    IconButton(
                        onClick = onTogglePlay,
                        modifier = Modifier.testTag("mini_player_play_pause"),
                    ) {
                        Icon(
                            imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (playbackState.isPlaying) "Pause" else "Play",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    IconButton(
                        onClick = onSkipNext,
                        modifier = Modifier.testTag("mini_player_next"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = "Next",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    if (onClose != null) {
                        IconButton(
                            onClick = onClose,
                            modifier = Modifier.testTag("mini_player_close"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Stop and dismiss mini player",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.5.dp),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f),
                )
            }
        }
    }
}

@Composable
fun AnimatedAudioWaveBars(
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    liteMode: Boolean = false,
    barColor: Color = MaterialTheme.colorScheme.primary,
    secondaryColor: Color = MaterialTheme.colorScheme.secondary,
) {
    val phase = if (liteMode || !isPlaying) {
        0f
    } else {
        val transition = rememberInfiniteTransition(label = "wave")
        val animPhase by transition.animateFloat(
            initialValue = 0f,
            targetValue = (Math.PI * 2).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1600, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "wavePhase",
        )
        animPhase
    }

    Canvas(modifier = modifier) {
        val barCount = if (liteMode) 14 else 24
        val gap = 4.dp.toPx()
        val totalGap = gap * (barCount - 1)
        val barWidth = ((size.width - totalGap) / barCount).coerceAtLeast(2f)
        for (i in 0 until barCount) {
            val amp = if (isPlaying && !liteMode) {
                val s = kotlin.math.sin(phase + i * 0.52f)
                val c = kotlin.math.cos(phase * 1.4f - i * 0.31f)
                ((s * 0.5f + c * 0.5f) * 0.4f + 0.55f).coerceIn(0.15f, 1f)
            } else {
                0.22f + (i % 5) * 0.08f
            }
            val barHeight = size.height * amp
            val x = i * (barWidth + gap)
            val y = (size.height - barHeight) / 2f
            val frac = i.toFloat() / barCount.toFloat()
            val color = if (frac < 0.55f) barColor else secondaryColor
            drawRoundRect(
                color = color.copy(alpha = if (isPlaying) 0.9f else 0.4f),
                topLeft = Offset(x, y),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EqualizerBottomSheet(
    settings: AppSettings,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onDismiss: () -> Unit,
) {
    val labels = listOf("60Hz", "230Hz", "910Hz", "3.6kHz", "14kHz")

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Text("Studio Equalizer", style = MaterialTheme.typography.headlineSmall)
                }
                Switch(
                    checked = settings.eqEnabled,
                    onCheckedChange = { enabled -> onUpdateSettings { it.copy(eqEnabled = enabled) } },
                    modifier = Modifier.testTag("eq_enable_switch"),
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                EqPreset.entries.forEach { preset ->
                    val selected = settings.eqPreset == preset
                    FilterChip(
                        selected = selected,
                        onClick = {
                            onUpdateSettings {
                                val targetBands = if (preset == EqPreset.CUSTOM) it.customEqBandGainsMb else preset.gainsMb
                                it.copy(
                                    eqEnabled = true,
                                    eqPreset = preset,
                                    eqBandGainsMb = targetBands,
                                )
                            }
                        },
                        label = { Text(preset.label, style = MaterialTheme.typography.labelLarge) },
                    )
                }
            }
            TextButton(
                onClick = {
                    onUpdateSettings {
                        it.copy(
                            eqEnabled = true,
                            eqPreset = EqPreset.CUSTOM,
                            customEqBandGainsMb = it.eqBandGainsMb,
                        )
                    }
                },
                modifier = Modifier.testTag("eq_save_custom_button"),
            ) {
                Text("Save Current Curve as Custom Preset")
            }

            // 5-band sliders
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                labels.forEachIndexed { idx, freq ->
                    val gainMb = settings.eqBandGainsMb.getOrElse(idx) { 0 }
                    val gainDb = gainMb / 100f
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = freq,
                            style = TechMonoStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.width(54.dp),
                        )
                        Slider(
                            value = gainMb.toFloat(),
                            onValueChange = { v ->
                                val next = settings.eqBandGainsMb.toMutableList()
                                while (next.size < 5) next.add(0)
                                next[idx] = v.toInt()
                                onUpdateSettings {
                                    it.copy(eqEnabled = true, eqPreset = EqPreset.CUSTOM, eqBandGainsMb = next)
                                }
                            },
                            valueRange = -1500f..1500f,
                            modifier = Modifier.weight(1f),
                            enabled = settings.eqEnabled,
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.primary,
                                activeTrackColor = MaterialTheme.colorScheme.primary,
                            ),
                        )
                        Text(
                            text = String.format(Locale.US, "%+.0fdB", gainDb),
                            style = TimecodeMonoStyle,
                            color = if (settings.eqEnabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.width(50.dp),
                        )
                    }
                }
            }

            // Bass Boost & Virtualizer
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Bass Boost ${settings.bassBoostStrength / 10}%",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                    Slider(
                        value = settings.bassBoostStrength.toFloat(),
                        onValueChange = { v -> onUpdateSettings { it.copy(eqEnabled = true, bassBoostStrength = v.toInt()) } },
                        valueRange = 0f..1000f,
                        enabled = settings.eqEnabled,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Spatial ${settings.virtualizerStrength / 10}%",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                    Slider(
                        value = settings.virtualizerStrength.toFloat(),
                        onValueChange = { v -> onUpdateSettings { it.copy(eqEnabled = true, virtualizerStrength = v.toInt()) } },
                        valueRange = 0f..1000f,
                        enabled = settings.eqEnabled,
                    )
                }
            }

            // Volume Boost / Loudness Enhancer
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Volume Boost (+${settings.loudnessBoostMb / 100} dB)", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Amplify quiet videos & dialogue up to +12 dB",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = settings.loudnessBoostEnabled,
                    onCheckedChange = { on ->
                        onUpdateSettings {
                            it.copy(
                                loudnessBoostEnabled = on,
                                loudnessBoostMb = if (on && it.loudnessBoostMb == 0) 600 else it.loudnessBoostMb,
                            )
                        }
                    },
                )
            }
            if (settings.loudnessBoostEnabled) {
                Slider(
                    value = settings.loudnessBoostMb.toFloat(),
                    onValueChange = { v -> onUpdateSettings { it.copy(loudnessBoostMb = v.toInt()) } },
                    valueRange = 0f..1200f,
                )
            }
        }
    }
}

@Composable
fun RenameMediaDialog(
    currentTitle: String,
    onRename: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var text by remember { mutableStateOf(currentTitle) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Rename Label") },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                singleLine = true,
                label = { Text("Display title") },
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    onRename(text)
                    onDismiss()
                },
                enabled = text.isNotBlank(),
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
fun MediaInfoDialog(
    item: MediaItemEntity,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(item.title, maxLines = 2, overflow = TextOverflow.Ellipsis) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                InfoRow("Container", item.containerExt.uppercase(Locale.US).ifBlank { "Auto" })
                InfoRow("Type", item.mediaKind.name)
                if (item.durationMs > 0L) InfoRow("Duration", formatDuration(item.durationMs))
                if (item.width > 0 && item.height > 0) InfoRow("Resolution", "${item.width} × ${item.height}")
                if (item.sizeBytes > 0L) InfoRow("File Size", formatFileSize(item.sizeBytes))
                if (item.mimeType.isNotBlank()) InfoRow("MIME", item.mimeType)
                if (item.artist.isNotBlank()) InfoRow("Artist", item.artist)
                InfoRow("Folder", item.folderName)
                InfoRow("Private Vault", if (item.isPrivateVault) "Yes (Isolated)" else "No")
                if (!item.subtitleUriString.isNullOrBlank()) InfoRow("External Subtitle", "Attached")
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            ) { Text("Close") }
        },
    )
}

@Composable
fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(12.dp))
        Text(value, style = TechMonoStyle, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
