package com.example.ui.screens.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.AlbumArtStyle
import com.example.data.AppSettings
import com.example.data.BufferProfile
import com.example.data.CodecDiagnostic
import com.example.data.CodecInspector
import com.example.data.DecoderMode
import com.example.data.MusicStartTab
import com.example.ui.components.CodecBadge
import com.example.ui.components.InfoRow
import com.example.ui.theme.TechMonoStyle

internal fun LazyListScope.musicPlayerSettingsItems(
    settings: AppSettings,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
) {
    item {
        SettingsSectionCard("Music Library & Now Playing") {
            ChipChoiceRow(
                label = "Default Music Tab",
                options = MusicStartTab.entries,
                selected = settings.musicStartTab,
                nameOf = { it.label },
            ) { tab ->
                onUpdateSettings { it.copy(musicStartTab = tab) }
            }
            ChipChoiceRow(
                label = "Album Art Style",
                options = AlbumArtStyle.entries,
                selected = settings.albumArtStyle,
                nameOf = { it.label },
            ) { style ->
                onUpdateSettings { it.copy(albumArtStyle = style) }
            }
            SwitchSettingRow(
                title = "Show Codec & Bitrate Badge",
                subtitle = "Display FLAC / Opus / kHz / kbps below Now Playing",
                checked = settings.musicShowCodecBadge,
                onCheckedChange = { v -> onUpdateSettings { it.copy(musicShowCodecBadge = v) } },
            )
            SwitchSettingRow(
                title = "Show Audio Wave Bars",
                subtitle = "Display equalizer waveform accent in Music Player",
                checked = settings.musicShowWaveBars,
                onCheckedChange = { v -> onUpdateSettings { it.copy(musicShowWaveBars = v) } },
            )
            SwitchSettingRow(
                title = "Show Lyrics Controls",
                subtitle = "Enable synced .lrc lyrics display when available",
                checked = settings.musicShowLyricsToggle,
                onCheckedChange = { v -> onUpdateSettings { it.copy(musicShowLyricsToggle = v) } },
            )
            SwitchSettingRow(
                title = "Animate Audio Waveform Bars",
                subtitle = "Live bouncing equalizer bars during music playback",
                checked = settings.animateAudioWaveform,
                onCheckedChange = { v -> onUpdateSettings { it.copy(animateAudioWaveform = v) } },
            )
            SwitchSettingRow(
                title = "Show Mini Player Bar",
                subtitle = "Dock compact music controls above the bottom bar",
                checked = settings.showMiniPlayerOnHome,
                onCheckedChange = { v -> onUpdateSettings { it.copy(showMiniPlayerOnHome = v) } },
            )
        }
    }
    item {
        SettingsSectionCard("Music Playback & Filter") {
            ChipChoiceRow(
                label = "Hide Short Audio Under",
                options = listOf(0, 5, 15, 30, 60),
                selected = settings.minAudioDurationSec,
                nameOf = { if (it == 0) "Show All" else "${it}s" },
            ) { sec ->
                onUpdateSettings { it.copy(minAudioDurationSec = sec) }
            }
            SwitchSettingRow(
                title = "Gapless Audio Playback",
                subtitle = "Seamless album transitions with zero silence between tracks",
                checked = settings.gaplessAudioPlayback,
                onCheckedChange = { v -> onUpdateSettings { it.copy(gaplessAudioPlayback = v) } },
            )
            SwitchSettingRow(
                title = "Pause When Headphones Unplug",
                subtitle = "Auto-pause when Bluetooth or wired audio disconnects",
                checked = settings.pauseOnHeadsetUnplug,
                onCheckedChange = { v -> onUpdateSettings { it.copy(pauseOnHeadsetUnplug = v) } },
            )
            SwitchSettingRow(
                title = "Skip Silence",
                subtitle = "Trim dead air in podcasts, lectures & quiet intros",
                checked = settings.skipSilence,
                onCheckedChange = { v -> onUpdateSettings { it.copy(skipSilence = v) } },
            )
        }
    }
}

internal fun LazyListScope.codecEngineSettingsItems(
    engineTitle: String,
    settings: AppSettings,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onOpenCodecList: () -> Unit,
) {
    item {
        SettingsSectionCard("$engineTitle Status") {
            InfoRow("Engine Edition", engineTitle)
            InfoRow("Media3 Version", BuildConfig.MEDIA3_VERSION)
            InfoRow("Codec Pack", CodecInspector.getCodecEngineLabel())
            InfoRow("Video Decoder", CodecInspector.getVideoDecoderSummary())
            InfoRow(
                "FFmpeg Extension",
                if (CodecInspector.isFfmpegExtensionAvailable()) CodecInspector.getFfmpegVersion() else "Unavailable",
            )
            InfoRow("Fallback Chain", if (settings.decoderFallback) "HW → HW+SW → SW" else "Disabled (Manual)")
            InfoRow("Active Buffer", settings.bufferProfile.label)
        }
    }
    item {
        SettingsSectionCard("Decoder Selection & FFmpeg") {
            Text(
                "Select your preferred starting decoder stage. With Automatic Fallback enabled, failures step down HW → HW+SW → SW automatically.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            DecoderMode.entries.forEach { mode ->
                SelectableOptionRow(
                    title = mode.label,
                    subtitle = mode.description,
                    selected = settings.decoderMode == mode,
                    onClick = { onUpdateSettings { it.copy(decoderMode = mode) } },
                )
            }
            SwitchSettingRow(
                title = "Prefer FFmpeg Audio Extension",
                subtitle = "Prioritizes NextLib / Jellyfin FFmpeg for AC-3, E-AC-3, DTS, TrueHD, ALAC, FLAC & WMA",
                checked = settings.preferFfmpegAudio,
                onCheckedChange = { v -> onUpdateSettings { it.copy(preferFfmpegAudio = v) } },
            )
            SwitchSettingRow(
                title = "Automatic Decoder Fallback",
                subtitle = "Automatically recover via HW → HW+SW → SW on init or format errors",
                checked = settings.decoderFallback,
                onCheckedChange = { v -> onUpdateSettings { it.copy(decoderFallback = v) } },
            )
        }
    }
    item {
        SettingsSectionCard("Media3 Engine Tuning & Buffering") {
            BufferProfile.entries.forEach { profile ->
                SelectableOptionRow(
                    title = profile.label,
                    subtitle = profile.subtitle,
                    selected = settings.bufferProfile == profile,
                    onClick = { onUpdateSettings { it.copy(bufferProfile = profile) } },
                )
            }
            SwitchSettingRow(
                title = "Async MediaCodec Queueing",
                subtitle = "Reduces frame drops on 4K HEVC / AV1 (auto-off in Lite & SW modes)",
                checked = settings.asyncCodecQueueing,
                onCheckedChange = { v -> onUpdateSettings { it.copy(asyncCodecQueueing = v) } },
            )
            SwitchSettingRow(
                title = "32-bit Float PCM Audio Output",
                subtitle = "Higher dynamic range when decoding Hi-Res FLAC/ALAC/Opus via FFmpeg",
                checked = settings.floatAudioOutput,
                onCheckedChange = { v -> onUpdateSettings { it.copy(floatAudioOutput = v) } },
            )
            SwitchSettingRow(
                title = "Seamless Frame-Rate Matching",
                subtitle = "Match display refresh rate on supported TVs & phones to eliminate judder",
                checked = settings.frameRateMatching,
                onCheckedChange = { v -> onUpdateSettings { it.copy(frameRateMatching = v) } },
            )
            SwitchSettingRow(
                title = "Fast Keyframe Seeking",
                subtitle = "Snaps to nearest sync keyframe for instant scrub resume",
                checked = settings.fastKeyframeSeek,
                onCheckedChange = { v -> onUpdateSettings { it.copy(fastKeyframeSeek = v) } },
            )
            SwitchSettingRow(
                title = "TS / M2TS Non-IDR Recovery",
                subtitle = "Improves seeking & decoding on broadcast .ts / .m2ts streams",
                checked = settings.tsNonIdrRecovery,
                onCheckedChange = { v -> onUpdateSettings { it.copy(tsNonIdrRecovery = v) } },
            )
            SwitchSettingRow(
                title = "Hardware Video Tunneling",
                subtitle = "Experimental low-power HDR/4K path (HW mode only; disable if audio drifts)",
                checked = settings.hardwareTunneling,
                onCheckedChange = { v -> onUpdateSettings { it.copy(hardwareTunneling = v) } },
            )
            Button(
                onClick = onOpenCodecList,
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp).testTag("open_codec_inspector"),
            ) {
                Icon(Icons.Rounded.Memory, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Inspect Device Codecs & FFmpeg")
            }
        }
    }
}

private enum class CodecFilter(val label: String) {
    ALL("All"),
    VIDEO("Video"),
    AUDIO("Audio"),
    HW("HW"),
    SW("SW"),
    FFMPEG("FFmpeg"),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CodecInspectorList(codecs: List<CodecDiagnostic>) {
    var filter by remember { mutableStateOf(CodecFilter.ALL) }
    var query by remember { mutableStateOf("") }

    val filtered = remember(codecs, filter, query) {
        val q = query.trim().lowercase()
        codecs.filter { c ->
            val matchesFilter = when (filter) {
                CodecFilter.ALL -> true
                CodecFilter.VIDEO -> c.isVideo
                CodecFilter.AUDIO -> !c.isVideo
                CodecFilter.HW -> c.isHardware
                CodecFilter.SW -> !c.isHardware
                CodecFilter.FFMPEG -> c.name.contains("ffmpeg", ignoreCase = true) || c.name.contains("nextlib", ignoreCase = true) || c.name.contains("jellyfin", ignoreCase = true)
            }
            val matchesQuery = q.isEmpty() ||
                c.name.lowercase().contains(q) ||
                c.category.lowercase().contains(q) ||
                c.mimeType.lowercase().contains(q)
            matchesFilter && matchesQuery
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Filter codecs (HEVC, AV1, DTS, Opus...)") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .testTag("codec_inspector_search"),
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        ) {
            CodecFilter.entries.forEach { f ->
                FilterChip(
                    selected = filter == f,
                    onClick = { filter = f },
                    label = { Text(f.label) },
                )
            }
        }
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(filtered) { codec ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(codec.category, style = MaterialTheme.typography.titleSmall)
                            Text(codec.name, style = TechMonoStyle, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(codec.mimeType, style = TechMonoStyle, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            CodecBadge(if (codec.isVideo) "VIDEO" else "AUDIO", accent = MaterialTheme.colorScheme.secondary)
                            CodecBadge(
                                if (codec.isHardware) "HW" else "SW",
                                accent = if (codec.isHardware) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary,
                            )
                        }
                    }
                }
            }
        }
    }
}
