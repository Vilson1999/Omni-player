package com.example.ui.screens

import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.VideoSettings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.data.AppSettings
import com.example.data.AspectRatioMode
import com.example.data.CodecDiagnostic
import com.example.data.CodecInspector
import com.example.data.DeviceRamProfile
import com.example.data.LinkedFolderEntity
import com.example.data.PerformanceMode
import com.example.data.PreferredLanguage
import com.example.data.SettingsBackupHelper
import com.example.data.SubtitleColorPreset
import com.example.data.SubtitleEdgeStyle
import com.example.data.VaultSecurityState
import com.example.data.formatFileSize
import com.example.ui.components.EqualizerBottomSheet
import com.example.ui.components.InfoRow
import com.example.ui.components.MediaNotificationSettingsContent
import com.example.ui.screens.settings.ChipChoiceRow
import com.example.ui.screens.settings.CodecInspectorList
import com.example.ui.screens.settings.SettingsSectionCard
import com.example.ui.screens.settings.SliderSettingRow
import com.example.ui.screens.settings.SwitchSettingRow
import com.example.ui.screens.settings.animationsSettingsItems
import com.example.ui.screens.settings.appearanceThemeSettingsItems
import com.example.ui.screens.settings.codecEngineSettingsItems
import com.example.ui.screens.settings.homeLibrarySettingsItems
import com.example.ui.screens.settings.musicPlayerSettingsItems
import com.example.ui.screens.settings.storageFoldersSettingsItems
import com.example.ui.theme.TechMonoStyle
import kotlinx.coroutines.launch

private val ENGINE_FOLDER_TITLE: String
    get() = if (BuildConfig.CODEC_ENGINE == "nextlib") "Media3 + NextLib" else "Media3 + Jellyfin"

private val ENGINE_FOLDER_SUBTITLE: String
    get() = if (BuildConfig.CODEC_ENGINE == "nextlib") {
        "Media3 ${BuildConfig.MEDIA3_VERSION} • NextLib FFmpeg, buffer & fallback"
    } else {
        "Media3 ${BuildConfig.MEDIA3_VERSION} • Jellyfin FFmpeg, buffer & fallback"
    }

enum class SettingsFolder(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val keywords: String,
) {
    HOME_LIBRARY(
        "Home & Library",
        "Start tab, bottom bar, grid columns, sort & card fields",
        Icons.Rounded.Home,
        "home library tab bottom bar grid list columns sort metadata badge thumbnail compact mini player",
    ),
    APPEARANCE(
        "Theme, Colour & Glass",
        "Dark/Light/AMOLED, palettes, corners, font size & blur",
        Icons.Rounded.Palette,
        "theme color colour palette amoled dark light dynamic material expressive corner radius font size blur glass contrast",
    ),
    ANIMATIONS(
        "Animations & Motion",
        "Transition presets, player motion, waveform & haptics",
        Icons.Rounded.Animation,
        "animation motion transition speed smooth snappy bounce fade slide waveform haptic vibration",
    ),
    PLAYER_SCREEN(
        "Video Player",
        "Controls, OSD, aspect, speed, auto-rotate, preview & PiP",
        Icons.Rounded.VideoSettings,
        "video player osd clock battery remaining frame step aspect crop speed resume auto play next rotate background pip preview",
    ),
    MUSIC_PLAYER(
        "Music Player",
        "Start tab, art style, wave, mini player, skip silence & unplug",
        Icons.Rounded.LibraryMusic,
        "music audio player vinyl album art songs albums artists playlists folders gapless lyrics unplug headphone wave waveform mini player skip silence short duration codec bitrate",
    ),
    GESTURES(
        "Gestures & Controls",
        "Brightness, volume boost, seek, zoom, invert & hold speed",
        Icons.Rounded.TouchApp,
        "gesture touch brightness volume boost seek swipe pinch zoom invert double tap long press hold speed",
    ),
    AUDIO_EQ(
        "Audio & Equalizer",
        "5-band EQ, float PCM, offload, loudness, language & sync",
        Icons.Rounded.GraphicEq,
        "audio equalizer eq bass virtualizer spatial skip silence offload loudness boost bluetooth delay sync language",
    ),
    SUBTITLES(
        "Subtitles & Captions",
        "Font size, bold, color, position, opacity, language & delay",
        Icons.Rounded.Subtitles,
        "subtitle caption srt vtt ass font size bold color edge shadow opacity margin position language delay auto load",
    ),
    ENGINE_CODEC(
        ENGINE_FOLDER_TITLE,
        ENGINE_FOLDER_SUBTITLE,
        Icons.Rounded.Memory,
        "codec media3 nextlib jellyfin ffmpeg hw sw decoder fallback buffer 4k tunneling frame rate ts m2ts async keyframe",
    ),
    STORAGE_FOLDERS(
        "Storage & Folders",
        "Permissions, linked folders, hidden/.nomedia & filters",
        Icons.Rounded.FolderSpecial,
        "storage folder scan hidden nomedia permission saf link unlink exclude ringtones notifications duration cache missing",
    ),
    SECURITY_VAULT(
        "Private Space & Security",
        "4-digit PIN, biometric unlock, auto-lock & screenshot shield",
        Icons.Rounded.Security,
        "private vault security pin biometric fingerprint lock screenshot flag secure history",
    ),
    ABOUT_STORAGE(
        "Backup, Notifications & About",
        "JSON backup/restore, notifications, versions & reset",
        Icons.Rounded.Info,
        "backup export restore json about version abi sdk notification permission privacy reset",
    ),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    ramProfile: DeviceRamProfile,
    vaultSecurity: VaultSecurityState,
    vaultCount: Int,
    vaultBytes: Long,
    cacheBytes: Long,
    codecDiagnostics: List<CodecDiagnostic>,
    activeFolder: SettingsFolder?,
    onSelectFolder: (SettingsFolder?) -> Unit,
    onSetPerformanceMode: (PerformanceMode) -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onLoadCodecs: () -> Unit,
    onClearCache: () -> Unit,
    onCleanupMissing: () -> Unit,
    onClearHistory: () -> Unit,
    onRemoveVaultPin: () -> Unit,
    onResetSettings: () -> Unit,
    linkedFolders: List<LinkedFolderEntity> = emptyList(),
    onLinkFolder: (Uri) -> Unit = {},
    onRescanFolders: () -> Unit = {},
    onRemoveLinkedFolder: (String) -> Unit = {},
    onScanStorage: (AppSettings?) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var showCodecList by remember { mutableStateOf(false) }
    var showEqSheet by remember { mutableStateOf(false) }
    var backupStatusMsg by remember { mutableStateOf<String?>(null) }
    var folderQuery by remember { mutableStateOf("") }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = SettingsBackupHelper.exportToUri(context, uri, settings)
                backupStatusMsg = if (ok) "Settings backup exported successfully." else "Could not export backup."
            }
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val restored = SettingsBackupHelper.importFromUri(context, uri, settings)
                if (restored != null) {
                    onUpdateSettings { restored }
                    backupStatusMsg = "Settings restored from backup."
                } else {
                    backupStatusMsg = "Invalid settings backup file."
                }
            }
        }
    }

    if (activeFolder != null) {
        BackHandler {
            if (showCodecList) showCodecList = false else onSelectFolder(null)
        }
    }

    val filteredFolders = remember(folderQuery) {
        val q = folderQuery.trim().lowercase()
        if (q.isEmpty()) {
            SettingsFolder.entries
        } else {
            SettingsFolder.entries.filter { f ->
                f.title.lowercase().contains(q) ||
                    f.subtitle.lowercase().contains(q) ||
                    f.keywords.contains(q)
            }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = if (activeFolder != null) 4.dp else 16.dp, end = 16.dp, top = 8.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (activeFolder != null) {
                IconButton(
                    onClick = { if (showCodecList) showCodecList = false else onSelectFolder(null) },
                    modifier = Modifier.testTag("settings_back_button"),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to folders")
                }
            }
            Column {
                Text(
                    text = when {
                        showCodecList -> "Device Codecs"
                        activeFolder != null -> activeFolder.title
                        else -> "Settings"
                    },
                    style = MaterialTheme.typography.headlineMedium,
                )
                Text(
                    text = when {
                        showCodecList -> "${codecDiagnostics.size} decoders detected"
                        activeFolder != null -> activeFolder.subtitle
                        else -> "${SettingsFolder.entries.size} folders"
                    },
                    style = TechMonoStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (showCodecList) {
            LaunchedEffect(Unit) { onLoadCodecs() }
            CodecInspectorList(codecDiagnostics)
        } else if (activeFolder == null) {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 120.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_mode_pill_group"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            listOf(
                                PerformanceMode.NORMAL to "Normal",
                                PerformanceMode.LITE to "Lite",
                            ).forEach { (mode, label) ->
                                val selected = settings.performanceMode == mode
                                Surface(
                                    onClick = { onSetPerformanceMode(mode) },
                                    shape = RoundedCornerShape(50),
                                    color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("settings_mode_pill_${mode.name.lowercase()}"),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            ),
                                            color = if (selected) {
                                                MaterialTheme.colorScheme.onPrimary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                item {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_mode_pill_group"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            listOf(
                                PerformanceMode.NORMAL to "Normal",
                                PerformanceMode.LITE to "Lite",
                            ).forEach { (mode, label) ->
                                val selected = settings.performanceMode == mode
                                Surface(
                                    onClick = { onSetPerformanceMode(mode) },
                                    shape = RoundedCornerShape(50),
                                    color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("settings_mode_pill_${mode.name.lowercase()}"),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            ),
                                            color = if (selected) {
                                                MaterialTheme.colorScheme.onPrimary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                item {
                    OutlinedTextField(
                        value = folderQuery,
                        onValueChange = { folderQuery = it },
                        placeholder = { Text("Search settings (codecs, music, theme, blur...)") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (folderQuery.isNotEmpty()) {
                                IconButton(onClick = { folderQuery = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                                }
                            }
                        },
                        singleLine = true,
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier.fillMaxWidth().testTag("settings_search_input"),
                    )
                }

                if (filteredFolders.isEmpty()) {
                    item {
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "No settings folders match \"$folderQuery\".",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(20.dp),
                            )
                        }
                    }
                }

                items(filteredFolders) { folder ->
                    val accent = when (folder) {
                        SettingsFolder.HOME_LIBRARY -> MaterialTheme.colorScheme.primary
                        SettingsFolder.APPEARANCE -> MaterialTheme.colorScheme.tertiary
                        SettingsFolder.ANIMATIONS -> MaterialTheme.colorScheme.secondary
                        SettingsFolder.PLAYER_SCREEN -> MaterialTheme.colorScheme.secondary
                        SettingsFolder.MUSIC_PLAYER -> MaterialTheme.colorScheme.primary
                        SettingsFolder.GESTURES -> MaterialTheme.colorScheme.tertiary
                        SettingsFolder.AUDIO_EQ -> MaterialTheme.colorScheme.primary
                        SettingsFolder.SUBTITLES -> MaterialTheme.colorScheme.secondary
                        SettingsFolder.ENGINE_CODEC -> MaterialTheme.colorScheme.primary
                        SettingsFolder.STORAGE_FOLDERS -> MaterialTheme.colorScheme.secondary
                        SettingsFolder.SECURITY_VAULT -> MaterialTheme.colorScheme.tertiary
                        SettingsFolder.ABOUT_STORAGE -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Surface(
                        onClick = { onSelectFolder(folder) },
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(if (settings.highContrastBorders) 1.dp else 0.6.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth().testTag("settings_folder_${folder.name.lowercase()}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(accent.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(folder.icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Rounded.Folder, null, tint = accent, modifier = Modifier.size(13.dp))
                                    Text(folder.title, style = MaterialTheme.typography.titleMedium)
                                }
                                Text(
                                    folder.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Icon(
                                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = "Open folder",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 120.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                when (activeFolder) {
                    SettingsFolder.HOME_LIBRARY -> homeLibrarySettingsItems(settings, onUpdateSettings)

                    SettingsFolder.APPEARANCE -> appearanceThemeSettingsItems(settings, onUpdateSettings)

                    SettingsFolder.ANIMATIONS -> animationsSettingsItems(settings, onUpdateSettings)

                    SettingsFolder.MUSIC_PLAYER -> musicPlayerSettingsItems(settings, onUpdateSettings)

                    SettingsFolder.ENGINE_CODEC -> codecEngineSettingsItems(
                        engineTitle = ENGINE_FOLDER_TITLE,
                        settings = settings,
                        onUpdateSettings = onUpdateSettings,
                        onOpenCodecList = { showCodecList = true },
                    )

                    SettingsFolder.STORAGE_FOLDERS -> storageFoldersSettingsItems(
                        settings = settings,
                        linkedFolders = linkedFolders,
                        cacheBytes = cacheBytes,
                        onUpdateSettings = onUpdateSettings,
                        onScanStorage = onScanStorage,
                        onLinkFolder = onLinkFolder,
                        onRescanFolders = onRescanFolders,
                        onRemoveLinkedFolder = onRemoveLinkedFolder,
                        onClearCache = onClearCache,
                        onCleanupMissing = onCleanupMissing,
                    )

                    SettingsFolder.PLAYER_SCREEN -> {
                        item {
                            SettingsSectionCard("Video Player Interface & OSD") {
                                ChipChoiceRow(
                                    "Auto-Hide Controls Delay",
                                    listOf(2, 3, 4, 6, 10, 15),
                                    settings.controlsAutoHideSec,
                                    { "${it}s" },
                                ) { sec ->
                                    onUpdateSettings { it.copy(controlsAutoHideSec = sec) }
                                }
                                SwitchSettingRow("Show Clock & Battery", "Display device time & battery level in top bar", settings.showClockAndBattery) { v ->
                                    onUpdateSettings { it.copy(showClockAndBattery = v) }
                                }
                                SwitchSettingRow("Show Remaining Time (-mm:ss)", "Tap total duration in player to toggle anytime", settings.showRemainingTime) { v ->
                                    onUpdateSettings { it.copy(showRemainingTime = v) }
                                }
                                SwitchSettingRow("Frame-Step Buttons (-1 / +1 Frame)", "Show step arrows when paused for precise inspection", settings.showFrameStepButtons) { v ->
                                    onUpdateSettings { it.copy(showFrameStepButtons = v) }
                                }
                                SwitchSettingRow("Show OSD Codec Strip", "Show H.265 / AV1 / HW / SW pill inside top bar", settings.showOsdCodecStrip) { v ->
                                    onUpdateSettings { it.copy(showOsdCodecStrip = v) }
                                }
                                SwitchSettingRow("Seekbar Preview Thumbnails", "Show video frame preview while scrubbing", settings.showSeekPreviewThumbnails) { v ->
                                    onUpdateSettings { it.copy(showSeekPreviewThumbnails = v) }
                                }
                                SwitchSettingRow("Keep Screen On", "Prevent sleep while watching videos", settings.keepScreenOn) { v ->
                                    onUpdateSettings { it.copy(keepScreenOn = v) }
                                }
                            }
                        }
                        item {
                            SettingsSectionCard("Playback Defaults") {
                                ChipChoiceRow("Default Aspect / Crop", AspectRatioMode.entries, settings.defaultAspectRatio, { it.label }) { mode ->
                                    onUpdateSettings { it.copy(defaultAspectRatio = mode) }
                                }
                                ChipChoiceRow(
                                    "Default Playback Speed",
                                    listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f),
                                    settings.defaultSpeed,
                                    { "${it}×" },
                                ) { spd ->
                                    onUpdateSettings { it.copy(defaultSpeed = spd) }
                                }
                                SwitchSettingRow("Auto-Rotate to Video", "Match screen orientation to landscape or portrait videos", settings.autoRotateToVideo) { v ->
                                    onUpdateSettings { it.copy(autoRotateToVideo = v) }
                                }
                                SwitchSettingRow("Resume Playback", "Remember exact position on exit", settings.resumePlayback) { v ->
                                    onUpdateSettings { it.copy(resumePlayback = v) }
                                }
                                SwitchSettingRow("Auto-Play Next Video", "Continue seamlessly through queue", settings.autoPlayNext) { v ->
                                    onUpdateSettings { it.copy(autoPlayNext = v) }
                                }
                                SwitchSettingRow("Background Video Audio", "Keep video soundtrack playing when minimized", settings.backgroundVideoAudio) { v ->
                                    onUpdateSettings { it.copy(backgroundVideoAudio = v) }
                                }
                            }
                        }
                    }

                    SettingsFolder.GESTURES -> {
                        item {
                            SettingsSectionCard("Touch Gestures") {
                                SwitchSettingRow("Enable Touch Gestures", "Master switch for all player touch gestures", settings.gestureControls) { v ->
                                    onUpdateSettings { it.copy(gestureControls = v) }
                                }
                                SwitchSettingRow("Brightness Swipe", "Vertical drag adjusts screen brightness", settings.gestureBrightness) { v ->
                                    onUpdateSettings { it.copy(gestureBrightness = v) }
                                }
                                SwitchSettingRow("Volume & Boost Swipe", "Vertical drag adjusts volume up to boost cap", settings.gestureVolume) { v ->
                                    onUpdateSettings { it.copy(gestureVolume = v) }
                                }
                                SwitchSettingRow("Swap Left / Right Sides", "Flip brightness to right and volume to left", settings.invertGestureSides) { v ->
                                    onUpdateSettings { it.copy(invertGestureSides = v) }
                                }
                                SwitchSettingRow("Horizontal Seek Swipe", "Slide finger left/right anywhere to scrub", settings.gestureSeek) { v ->
                                    onUpdateSettings { it.copy(gestureSeek = v) }
                                }
                                SwitchSettingRow("Pinch-to-Zoom & Pan", "Zoom 50%–400% and pan with fingers", settings.gesturePinchZoom) { v ->
                                    onUpdateSettings { it.copy(gesturePinchZoom = v) }
                                }
                            }
                        }
                        item {
                            SettingsSectionCard("Sensitivity & Limits") {
                                ChipChoiceRow("Double-Tap Seek Step", listOf(5, 10, 15, 30), settings.doubleTapSeekSec, { "${it}s" }) { sec ->
                                    onUpdateSettings { it.copy(doubleTapSeekSec = sec) }
                                }
                                ChipChoiceRow("Swipe Seek Range (Full Screen)", listOf(30, 60, 90, 120, 180), settings.seekSwipeRangeSec, { "${it}s" }) { sec ->
                                    onUpdateSettings { it.copy(seekSwipeRangeSec = sec) }
                                }
                                ChipChoiceRow("Max Volume Boost Limit", listOf(100, 150, 200), settings.maxVolumeBoostPercent, { "${it}%" }) { pct ->
                                    onUpdateSettings { it.copy(maxVolumeBoostPercent = pct) }
                                }
                                ChipChoiceRow("Hold-to-Speed Boost", listOf(1.5f, 2.0f, 2.5f, 3.0f), settings.longPressBoostSpeed, { "${it}×" }) { spd ->
                                    onUpdateSettings { it.copy(longPressBoostSpeed = spd) }
                                }
                            }
                        }
                        item {
                            val bSide = if (settings.invertGestureSides) "Right" else "Left"
                            val vSide = if (settings.invertGestureSides) "Left" else "Right"
                            SettingsSectionCard("Gesture Cheat Sheet") {
                                InfoRow("$bSide vertical swipe", "Brightness bar")
                                InfoRow("$vSide vertical swipe", "Volume / ${settings.maxVolumeBoostPercent}% Boost bar")
                                InfoRow("Horizontal swipe", "Seek (±${settings.seekSwipeRangeSec}s range)")
                                InfoRow("Pinch with 2 fingers", "Zoom 50% – 400% + pan")
                                InfoRow("Hold anywhere", "Temporary ${settings.longPressBoostSpeed}× boost")
                                InfoRow("Double-tap left / right", "Skip ±${settings.doubleTapSeekSec}s")
                                InfoRow("Double-tap center", "Play / Pause")
                            }
                        }
                    }

                    SettingsFolder.SUBTITLES -> {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(104.dp)
                                    .clip(MaterialTheme.shapes.medium)
                                    .background(Color(0xFF101824)),
                                contentAlignment = Alignment.BottomCenter,
                            ) {
                                Surface(
                                    color = Color.Black.copy(alpha = settings.subtitleBgOpacity),
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.padding(bottom = (settings.subtitleBottomMarginFraction * 180f).dp),
                                ) {
                                    Text(
                                        text = "Sample Subtitle Preview • SRT / VTT / ASS",
                                        style = TextStyle(
                                            fontSize = settings.subtitleFontSizeSp.sp,
                                            color = Color(settings.subtitleColorPreset.colorHex),
                                            fontWeight = if (settings.subtitleBoldText) FontWeight.Bold else FontWeight.Medium,
                                            shadow = if (settings.subtitleEdgeStyle == SubtitleEdgeStyle.DROP_SHADOW ||
                                                settings.subtitleEdgeStyle == SubtitleEdgeStyle.OUTLINE
                                            ) {
                                                Shadow(color = Color.Black, blurRadius = 6f)
                                            } else null,
                                        ),
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    )
                                }
                            }
                        }
                        item {
                            SettingsSectionCard("Caption Style & Language") {
                                SwitchSettingRow("Auto-load Subtitles", "Automatically select embedded tracks", settings.autoLoadSubtitles) { v ->
                                    onUpdateSettings { it.copy(autoLoadSubtitles = v) }
                                }
                                SwitchSettingRow("Bold Subtitle Text", "Improve readability over bright scenes", settings.subtitleBoldText) { v ->
                                    onUpdateSettings { it.copy(subtitleBoldText = v) }
                                }
                                ChipChoiceRow("Preferred Language", PreferredLanguage.entries, settings.preferredSubtitleLanguage, { it.label }) { lang ->
                                    onUpdateSettings { it.copy(preferredSubtitleLanguage = lang) }
                                }
                                SliderSettingRow("Font Size: ${settings.subtitleFontSizeSp.toInt()} sp", settings.subtitleFontSizeSp, 12f..36f) { v ->
                                    onUpdateSettings { it.copy(subtitleFontSizeSp = v) }
                                }
                                SliderSettingRow("Background Opacity: ${(settings.subtitleBgOpacity * 100).toInt()}%", settings.subtitleBgOpacity, 0f..1f) { v ->
                                    onUpdateSettings { it.copy(subtitleBgOpacity = v) }
                                }
                                SliderSettingRow("Bottom Margin: ${(settings.subtitleBottomMarginFraction * 100).toInt()}%", settings.subtitleBottomMarginFraction, 0.04f..0.28f) { v ->
                                    onUpdateSettings { it.copy(subtitleBottomMarginFraction = v) }
                                }
                                ChipChoiceRow("Text Color", SubtitleColorPreset.entries, settings.subtitleColorPreset, { it.label }) { c ->
                                    onUpdateSettings { it.copy(subtitleColorPreset = c) }
                                }
                                ChipChoiceRow("Edge Style", SubtitleEdgeStyle.entries, settings.subtitleEdgeStyle, { it.label }) { e ->
                                    onUpdateSettings { it.copy(subtitleEdgeStyle = e) }
                                }
                                val subDelay = settings.defaultSubtitleDelayMs
                                SliderSettingRow(
                                    label = "Default Subtitle Delay: ${if (subDelay >= 0) "+" else ""}${subDelay} ms",
                                    value = subDelay.toFloat(),
                                    valueRange = -2000f..2000f,
                                ) { v ->
                                    onUpdateSettings { it.copy(defaultSubtitleDelayMs = (v / 100f).toLong() * 100L) }
                                }
                            }
                        }
                    }

                    SettingsFolder.AUDIO_EQ -> {
                        item {
                            SettingsSectionCard("Audio Engine & DSP") {
                                Button(onClick = { showEqSheet = true }, modifier = Modifier.fillMaxWidth()) {
                                    Icon(Icons.Rounded.GraphicEq, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Open 5-Band Equalizer & Bass Boost")
                                }
                                ChipChoiceRow("Preferred Audio Language", PreferredLanguage.entries, settings.preferredAudioLanguage, { it.label }) { lang ->
                                    onUpdateSettings { it.copy(preferredAudioLanguage = lang) }
                                }
                                SwitchSettingRow("Audio Offload", "Lower battery usage on supported hardware DSP", settings.audioOffload) { v ->
                                    onUpdateSettings { it.copy(audioOffload = v) }
                                }
                                SwitchSettingRow(
                                    title = "Volume Boost (+${settings.loudnessBoostMb / 100} dB)",
                                    subtitle = "Amplify quiet audio streams up to +12 dB",
                                    checked = settings.loudnessBoostEnabled,
                                ) { v ->
                                    onUpdateSettings {
                                        it.copy(
                                            loudnessBoostEnabled = v,
                                            loudnessBoostMb = if (v && it.loudnessBoostMb == 0) 600 else it.loudnessBoostMb,
                                        )
                                    }
                                }
                                if (settings.loudnessBoostEnabled) {
                                    Slider(
                                        value = settings.loudnessBoostMb.toFloat().coerceIn(0f, 1200f),
                                        onValueChange = { v -> onUpdateSettings { it.copy(loudnessBoostMb = v.toInt()) } },
                                        valueRange = 0f..1200f,
                                    )
                                }
                                val defDelay = settings.defaultAudioDelayMs
                                val delaySign = if (defDelay >= 0L) "+" else ""
                                SliderSettingRow("Default Audio Sync (Bluetooth): $delaySign${defDelay} ms", defDelay.toFloat(), -2000f..2000f) { v ->
                                    onUpdateSettings { it.copy(defaultAudioDelayMs = (v / 50f).toLong() * 50L) }
                                }
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(-500L to "-500", -100L to "-100", 0L to "Reset", 100L to "+100", 500L to "+500").forEach { (delta, lbl) ->
                                        FilterChip(
                                            selected = delta == 0L && defDelay == 0L,
                                            onClick = {
                                                onUpdateSettings {
                                                    it.copy(defaultAudioDelayMs = if (delta == 0L) 0L else (it.defaultAudioDelayMs + delta).coerceIn(-5000L, 5000L))
                                                }
                                            },
                                            label = { Text(lbl) },
                                        )
                                    }
                                }
                            }
                        }
                    }

                    SettingsFolder.SECURITY_VAULT -> {
                        item {
                            SettingsSectionCard("Private Space Protection") {
                                InfoRow("4-Digit PIN", if (vaultSecurity.isPinConfigured) "Active (PBKDF2-SHA256)" else "Not Set")
                                InfoRow("Hidden Media", "$vaultCount item${if (vaultCount == 1) "" else "s"} • ${formatFileSize(vaultBytes).ifBlank { "0 KB" }}")
                                SwitchSettingRow("Auto-Lock on Exit", "Immediately locks Private Space when leaving app", settings.vaultAutoLockOnExit) { v ->
                                    onUpdateSettings { it.copy(vaultAutoLockOnExit = v) }
                                }
                                SwitchSettingRow("Block Screenshots (FLAG_SECURE)", "Hides Private Space in recents & screen captures", settings.vaultFlagSecure) { v ->
                                    onUpdateSettings { it.copy(vaultFlagSecure = v) }
                                }
                                SwitchSettingRow("Fingerprint / Biometric Unlock", "Use device biometrics as a fast alternative to 4-digit PIN", settings.vaultBiometricEnabled) { v ->
                                    onUpdateSettings { it.copy(vaultBiometricEnabled = v) }
                                }
                                OutlinedButton(onClick = onClearHistory, modifier = Modifier.fillMaxWidth()) {
                                    Text("Clear Public Playback History")
                                }
                                if (vaultSecurity.isPinConfigured) {
                                    OutlinedButton(
                                        onClick = onRemoveVaultPin,
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text("Remove Vault PIN")
                                    }
                                }
                            }
                        }
                    }

                    SettingsFolder.ABOUT_STORAGE -> {
                        item {
                            SettingsSectionCard("Media Notifications & Permissions") {
                                MediaNotificationSettingsContent()
                            }
                        }
                        item {
                            SettingsSectionCard("Backup & Restore Preferences") {
                                Text(
                                    "Export all themes, layouts, animations, gestures, decoder, EQ & folder settings to JSON. Vault PIN is never exported.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    Button(
                                        onClick = { exportBackupLauncher.launch("vortexplay-settings.json") },
                                        modifier = Modifier.weight(1f).testTag("export_settings_button"),
                                    ) {
                                        Icon(Icons.Rounded.Upload, null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Export")
                                    }
                                    OutlinedButton(
                                        onClick = { importBackupLauncher.launch(arrayOf("application/json", "*/*")) },
                                        modifier = Modifier.weight(1f).testTag("import_settings_button"),
                                    ) {
                                        Icon(Icons.Rounded.Download, null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Restore")
                                    }
                                }
                                backupStatusMsg?.let { msg ->
                                    Text(msg, style = TechMonoStyle, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                        item {
                            SettingsSectionCard("App & Engine Info") {
                                InfoRow("App Name", "VortexPlay")
                                InfoRow("Version", "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
                                InfoRow("Performance Profile", "${settings.performanceMode.label} (${ramProfile.label})")
                                InfoRow("Media3 Engine", BuildConfig.MEDIA3_VERSION)
                                InfoRow("Codec Engine", CodecInspector.getCodecEngineLabel())
                                InfoRow("Video Decoder", CodecInspector.getVideoDecoderSummary())
                                InfoRow("Audio Extension", if (CodecInspector.isFfmpegExtensionAvailable()) CodecInspector.getFfmpegVersion() else "Unavailable")
                                InfoRow("Supported ABIs", Build.SUPPORTED_ABIS.joinToString(", "))
                                InfoRow("Min / Target SDK", "API 28 / API 37")
                            }
                        }
                        item {
                            SettingsSectionCard("Privacy & Offline Guarantee") {
                                Text(
                                    "100% offline with zero internet permissions, zero ads, zero tracking, zero cloud backups, and no dynamic code loading.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                OutlinedButton(
                                    onClick = onResetSettings,
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text("Reset All Preferences")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEqSheet) {
        EqualizerBottomSheet(
            settings = settings,
            onUpdateSettings = onUpdateSettings,
            onDismiss = { showEqSheet = false },
        )
    }
}
