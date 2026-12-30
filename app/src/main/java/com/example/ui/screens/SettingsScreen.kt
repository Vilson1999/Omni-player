package com.example.ui.screens

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.VideoSettings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.example.data.ColorPalettePreset
import com.example.data.ControlAnimationStyle
import com.example.data.DecoderMode
import com.example.data.DeviceRamProfile
import androidx.compose.runtime.DisposableEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.MediaPermissionsHelper
import com.example.data.PerformanceMode
import com.example.data.SettingsBackupHelper
import com.example.data.SubtitleColorPreset
import com.example.data.SubtitleEdgeStyle
import com.example.data.ThemeMode
import com.example.data.VaultSecurityState
import com.example.data.formatFileSize
import com.example.ui.components.BottomBarCustomizationContent
import com.example.ui.components.CodecBadge
import com.example.ui.components.EqualizerBottomSheet
import com.example.ui.components.InfoRow
import com.example.ui.components.MediaNotificationSettingsContent
import com.example.ui.theme.TechMonoStyle

private val ENGINE_FOLDER_TITLE: String
    get() = if (BuildConfig.CODEC_ENGINE == "nextlib") "Media3 + NextLib" else "Media3 + Jellyfin"

private val ENGINE_FOLDER_SUBTITLE: String
    get() = if (BuildConfig.CODEC_ENGINE == "nextlib") {
        "Media3 ${BuildConfig.MEDIA3_VERSION} • NextLib FFmpeg, decoder & fallback"
    } else {
        "Media3 ${BuildConfig.MEDIA3_VERSION} • Jellyfin FFmpeg, decoder & fallback"
    }

enum class SettingsFolder(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
) {
    PERFORMANCE("Performance (Normal / Lite)", "2–3 GB RAM Lite mode vs 3 GB+ Normal mode", Icons.Rounded.Bolt),
    APPEARANCE("Themes & Colors", "M3 Expressive, UI blur, bottom bar & color palettes", Icons.Rounded.Palette),
    ENGINE_CODEC(
        ENGINE_FOLDER_TITLE,
        ENGINE_FOLDER_SUBTITLE,
        Icons.Rounded.Memory,
    ),
    PLAYER_SCREEN(
        "Player Screen",
        "Controls, OSD, aspect ratio, speed, resume & notifications",
        Icons.Rounded.VideoSettings,
    ),
    GESTURES("Gestures & Controls", "Brightness, volume boost, seek & pinch zoom", Icons.Rounded.TouchApp),
    SUBTITLES("Subtitles & Captions", "Font size, color, shadow, opacity & delay", Icons.Rounded.Subtitles),
    AUDIO_EQ("Audio & Equalizer", "Offload, skip silence, loudness, BT sync & EQ", Icons.Rounded.GraphicEq),
    SECURITY_VAULT("Private Space & Security", "4-digit PIN, auto-lock, screenshot shield", Icons.Rounded.Security),
    ABOUT_STORAGE("Storage, Permissions & About", "Auto-scan, hidden/.nomedia, backup & ABI info", Icons.Rounded.Info),
}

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
    onScanStorage: (AppSettings?) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var showCodecList by remember { mutableStateOf(false) }
    var showEqSheet by remember { mutableStateOf(false) }
    var backupStatusMsg by remember { mutableStateOf<String?>(null) }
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
                        else -> "${SettingsFolder.entries.size} folders • ${settings.performanceMode.label} (${ramProfile.label})"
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
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 120.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Quick Normal / Lite Switcher Card right at the top of Settings
                item {
                    PerformanceToggleBanner(
                        currentMode = settings.performanceMode,
                        ramProfile = ramProfile,
                        onSelectMode = onSetPerformanceMode,
                    )
                }

                // Quick Theme & Color Switcher right on Settings home
                item {
                    SettingsSectionCard("Theme & Color") {
                        ChipChoiceRow(
                            "Mode",
                            ThemeMode.entries,
                            settings.themeMode,
                            { it.name.lowercase().replaceFirstChar(Char::uppercase) },
                        ) { mode ->
                            onUpdateSettings { it.copy(themeMode = mode) }
                        }
                        ThemePalettePicker(
                            selected = settings.colorPalette,
                            onSelect = { palette ->
                                onUpdateSettings { it.copy(colorPalette = palette, dynamicColor = false) }
                            },
                        )
                    }
                }

                items(SettingsFolder.entries) { folder ->
                    val accent = when (folder) {
                        SettingsFolder.PERFORMANCE -> MaterialTheme.colorScheme.secondary
                        SettingsFolder.APPEARANCE -> MaterialTheme.colorScheme.primary
                        SettingsFolder.ENGINE_CODEC -> MaterialTheme.colorScheme.primary
                        SettingsFolder.PLAYER_SCREEN -> MaterialTheme.colorScheme.secondary
                        SettingsFolder.GESTURES -> MaterialTheme.colorScheme.tertiary
                        SettingsFolder.SUBTITLES -> MaterialTheme.colorScheme.secondary
                        SettingsFolder.AUDIO_EQ -> MaterialTheme.colorScheme.primary
                        SettingsFolder.SECURITY_VAULT -> MaterialTheme.colorScheme.tertiary
                        SettingsFolder.ABOUT_STORAGE -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Surface(
                        onClick = { onSelectFolder(folder) },
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth().testTag("settings_folder_${folder.name.lowercase()}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(15.dp),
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
                    SettingsFolder.PERFORMANCE -> {
                        item {
                            PerformanceToggleBanner(
                                currentMode = settings.performanceMode,
                                ramProfile = ramProfile,
                                onSelectMode = onSetPerformanceMode,
                            )
                        }
                        item {
                            SettingsSectionCard("RAM Profile Comparison") {
                                InfoRow("Detected Device RAM", ramProfile.label)
                                InfoRow("Recommended Mode", if (ramProfile.recommendedLite) "Lite (2–3 GB RAM)" else "Normal (3 GB+ RAM)")
                                InfoRow("Video Buffer Window", if (settings.isLiteMode) "5s – 15s (12 MB cap)" else "15s – 60s + 10s back")
                                InfoRow("Async MediaCodec", if (settings.isLiteMode) "Off (Low RAM)" else if (settings.asyncCodecQueueing) "On" else "Off")
                                InfoRow("UI Visual Effects", if (settings.isLiteMode) "Minimal / Static wave" else "Full expressive motion")
                                InfoRow("Default Library View", if (settings.gridView) "Grid" else "Compact List")
                            }
                        }
                    }

                    SettingsFolder.APPEARANCE -> {
                        item {
                            SettingsSectionCard("mpvRx Color Palettes") {
                                ThemePalettePicker(
                                    selected = settings.colorPalette,
                                    onSelect = { palette ->
                                        onUpdateSettings { it.copy(colorPalette = palette, dynamicColor = false) }
                                    },
                                )
                                SwitchSettingRow(
                                    title = "AMOLED Pure Black",
                                    subtitle = "Uses #000000 background on dark themes to save OLED battery",
                                    checked = settings.amoledBlack,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(amoledBlack = v) } },
                                )
                                ChipChoiceRow(
                                    "Theme Mode",
                                    ThemeMode.entries,
                                    settings.themeMode,
                                    { it.name.lowercase().replaceFirstChar(Char::uppercase) },
                                ) { mode ->
                                    onUpdateSettings { it.copy(themeMode = mode) }
                                }
                                SwitchSettingRow(
                                    title = "Material You Dynamic Color",
                                    subtitle = "Adapt palette from Android wallpaper (Android 12+)",
                                    checked = settings.dynamicColor,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(dynamicColor = v) } },
                                )
                                SwitchSettingRow(
                                    title = "Material 3 Expressive (UI & Theme)",
                                    subtitle = "Bolder Outfit display type, springy pill navigation & richer tinted containers",
                                    checked = settings.material3Expressive,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(material3Expressive = v) } },
                                )
                                SwitchSettingRow(
                                    title = "UI Blur (Frosted Glass)",
                                    subtitle = "Blur backdrops behind bottom bar & mini player (Android 12+; translucent fallback on API 28–30; auto-off in Lite mode)",
                                    checked = settings.uiBlurEnabled,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(uiBlurEnabled = v) } },
                                )
                            }
                        }
                        item {
                            SettingsSectionCard("Home Bottom Bar (Add, Remove, Move)") {
                                BottomBarCustomizationContent(
                                    currentTabs = settings.bottomBarTabs,
                                    onTabsChange = { updated ->
                                        onUpdateSettings { it.copy(bottomBarTabs = updated) }
                                    },
                                )
                            }
                        }
                        item {
                            SettingsSectionCard("Library Display") {
                                SwitchSettingRow(
                                    title = "Grid Library View",
                                    subtitle = "Show folders & thumbnails in adaptive grid",
                                    checked = settings.gridView,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(gridView = v) } },
                                )
                                SwitchSettingRow(
                                    title = "Show Codec Badges",
                                    subtitle = "Display MKV / MP4 / 4K pills on cards",
                                    checked = settings.showCodecBadges,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(showCodecBadges = v) } },
                                )
                            }
                        }
                    }

                    SettingsFolder.ENGINE_CODEC -> {
                        item {
                            SettingsSectionCard("$ENGINE_FOLDER_TITLE Status") {
                                InfoRow("Engine Edition", ENGINE_FOLDER_TITLE)
                                InfoRow("Media3 Version", BuildConfig.MEDIA3_VERSION)
                                InfoRow("Codec Pack", CodecInspector.getCodecEngineLabel())
                                InfoRow("Video Decoder", CodecInspector.getVideoDecoderSummary())
                                InfoRow(
                                    "FFmpeg Audio",
                                    if (CodecInspector.isFfmpegExtensionAvailable()) CodecInspector.getFfmpegVersion() else "Unavailable",
                                )
                                InfoRow("Auto Fallback Order", "HW → HW+SW → SW")
                            }
                        }
                        item {
                            SettingsSectionCard("Decoder & FFmpeg Options") {
                                Text(
                                    "Both NextLib and Jellyfin builds always start with HW decoding first, then auto-switch to HW+SW, then SW if a format or decoder fails.",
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
                                    subtitle = "Uses native FFmpeg for AC-3, E-AC-3, DTS, TrueHD, ALAC & Opus in HW+SW / SW stages",
                                    checked = settings.preferFfmpegAudio,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(preferFfmpegAudio = v) } },
                                )
                                SwitchSettingRow(
                                    title = "Automatic Decoder Fallback",
                                    subtitle = "Always enabled: HW → HW+SW → SW",
                                    checked = true,
                                    onCheckedChange = { _ -> onUpdateSettings { it.copy(decoderFallback = true) } },
                                )
                                SwitchSettingRow(
                                    title = "Async MediaCodec Queueing",
                                    subtitle = "Reduces frame drops on 4K HEVC / AV1 (auto-off in Lite mode)",
                                    checked = settings.asyncCodecQueueing,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(asyncCodecQueueing = v) } },
                                )
                                SwitchSettingRow(
                                    title = "Fast Keyframe Seeking",
                                    subtitle = "Recommended: snaps to nearest keyframe so video resumes immediately without freezing",
                                    checked = settings.fastKeyframeSeek,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(fastKeyframeSeek = v) } },
                                )
                                Button(
                                    onClick = { showCodecList = true },
                                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp).testTag("open_codec_inspector"),
                                ) {
                                    Icon(Icons.Rounded.Memory, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Inspect Device Codecs & FFmpeg")
                                }
                            }
                        }
                    }

                    SettingsFolder.PLAYER_SCREEN -> {
                        item {
                            SettingsSectionCard("Player Screen Interface & OSD") {
                                ChipChoiceRow(
                                    "Auto-Hide Controls Delay",
                                    listOf(2, 3, 4, 6, 10),
                                    settings.controlsAutoHideSec,
                                    { "${it}s" },
                                ) { sec ->
                                    onUpdateSettings { it.copy(controlsAutoHideSec = sec) }
                                }
                                ChipChoiceRow(
                                    "Control Animation Style",
                                    ControlAnimationStyle.entries,
                                    settings.controlAnimationStyle,
                                    { it.label },
                                ) { anim ->
                                    onUpdateSettings { it.copy(controlAnimationStyle = anim) }
                                }
                                SwitchSettingRow(
                                    title = "Show Clock & Battery",
                                    subtitle = "Display device time & battery level in top bar",
                                    checked = settings.showClockAndBattery,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(showClockAndBattery = v) } },
                                )
                                SwitchSettingRow(
                                    title = "Show Remaining Time (-mm:ss)",
                                    subtitle = "Tap total duration in player to toggle anytime",
                                    checked = settings.showRemainingTime,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(showRemainingTime = v) } },
                                )
                                SwitchSettingRow(
                                    title = "Frame-Step Buttons (-1 / +1 Frame)",
                                    subtitle = "Show step arrows when paused for precise inspection",
                                    checked = settings.showFrameStepButtons,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(showFrameStepButtons = v) } },
                                )
                                SwitchSettingRow(
                                    title = "Show OSD Codec Strip",
                                    subtitle = "Show H.265 / AV1 / HW / SW pill inside top bar",
                                    checked = settings.showOsdCodecStrip,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(showOsdCodecStrip = v) } },
                                )
                                SwitchSettingRow(
                                    title = "Keep Screen On",
                                    subtitle = "Prevent sleep while watching videos",
                                    checked = settings.keepScreenOn,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(keepScreenOn = v) } },
                                )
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
                                SwitchSettingRow(
                                    title = "Resume Playback",
                                    subtitle = "Remember exact position on exit",
                                    checked = settings.resumePlayback,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(resumePlayback = v) } },
                                )
                                SwitchSettingRow(
                                    title = "Auto-Play Next Video",
                                    subtitle = "Continue seamlessly through queue",
                                    checked = settings.autoPlayNext,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(autoPlayNext = v) } },
                                )
                                SwitchSettingRow(
                                    title = "Background Video Audio",
                                    subtitle = "Keep video soundtrack playing when minimized",
                                    checked = settings.backgroundVideoAudio,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(backgroundVideoAudio = v) } },
                                )
                            }
                        }
                        item {
                            SettingsSectionCard("Media Notifications & Permissions") {
                                MediaNotificationSettingsContent()
                            }
                        }
                    }

                    SettingsFolder.GESTURES -> {
                        item {
                            SettingsSectionCard("Touch Gestures") {
                                SwitchSettingRow(
                                    title = "Enable Touch Gestures",
                                    subtitle = "Master switch for all player touch gestures",
                                    checked = settings.gestureControls,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(gestureControls = v) } },
                                )
                                SwitchSettingRow(
                                    title = "Brightness Swipe (Left Edge)",
                                    subtitle = "Vertical drag on left adjusts screen brightness",
                                    checked = settings.gestureBrightness,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(gestureBrightness = v) } },
                                )
                                SwitchSettingRow(
                                    title = "Volume & Boost Swipe (Right Edge)",
                                    subtitle = "Vertical drag on right adjusts volume up to boost cap",
                                    checked = settings.gestureVolume,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(gestureVolume = v) } },
                                )
                                SwitchSettingRow(
                                    title = "Horizontal Seek Swipe",
                                    subtitle = "Slide finger left/right anywhere to scrub",
                                    checked = settings.gestureSeek,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(gestureSeek = v) } },
                                )
                                SwitchSettingRow(
                                    title = "Pinch-to-Zoom & Pan",
                                    subtitle = "Zoom 50%–400% and pan with two/one fingers",
                                    checked = settings.gesturePinchZoom,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(gesturePinchZoom = v) } },
                                )
                            }
                        }
                        item {
                            SettingsSectionCard("Sensitivity & Limits") {
                                ChipChoiceRow(
                                    "Double-Tap Seek Step",
                                    listOf(5, 10, 15, 30),
                                    settings.doubleTapSeekSec,
                                    { "${it}s" },
                                ) { sec ->
                                    onUpdateSettings { it.copy(doubleTapSeekSec = sec) }
                                }
                                ChipChoiceRow(
                                    "Swipe Seek Range (Full Screen)",
                                    listOf(30, 60, 90, 120, 180),
                                    settings.seekSwipeRangeSec,
                                    { "${it}s" },
                                ) { sec ->
                                    onUpdateSettings { it.copy(seekSwipeRangeSec = sec) }
                                }
                                ChipChoiceRow(
                                    "Max Volume Boost Limit",
                                    listOf(100, 150, 200),
                                    settings.maxVolumeBoostPercent,
                                    { "${it}%" },
                                ) { pct ->
                                    onUpdateSettings { it.copy(maxVolumeBoostPercent = pct) }
                                }
                                ChipChoiceRow(
                                    "Hold-to-Speed Boost",
                                    listOf(1.5f, 2.0f, 2.5f, 3.0f),
                                    settings.longPressBoostSpeed,
                                    { "${it}×" },
                                ) { spd ->
                                    onUpdateSettings { it.copy(longPressBoostSpeed = spd) }
                                }
                            }
                        }
                        item {
                            SettingsSectionCard("Gesture Cheat Sheet") {
                                InfoRow("Left vertical swipe", "Brightness bar")
                                InfoRow("Right vertical swipe", "Volume / ${settings.maxVolumeBoostPercent}% Boost bar")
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
                                    .height(92.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(Color(0xFF101824)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Surface(
                                    color = Color.Black.copy(alpha = settings.subtitleBgOpacity),
                                    shape = RoundedCornerShape(6.dp),
                                ) {
                                    Text(
                                        text = "Sample Subtitle Preview • SRT / VTT / ASS",
                                        style = TextStyle(
                                            fontSize = settings.subtitleFontSizeSp.sp,
                                            color = Color(settings.subtitleColorPreset.colorHex),
                                            fontWeight = FontWeight.SemiBold,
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
                            SettingsSectionCard("Caption Style") {
                                SwitchSettingRow(
                                    title = "Auto-load Subtitles",
                                    subtitle = "Automatically select embedded tracks",
                                    checked = settings.autoLoadSubtitles,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(autoLoadSubtitles = v) } },
                                )
                                Text("Font Size: ${settings.subtitleFontSizeSp.toInt()} sp", style = TechMonoStyle)
                                Slider(
                                    value = settings.subtitleFontSizeSp,
                                    onValueChange = { v -> onUpdateSettings { it.copy(subtitleFontSizeSp = v) } },
                                    valueRange = 12f..32f,
                                )
                                Text("Background Opacity: ${(settings.subtitleBgOpacity * 100).toInt()}%", style = TechMonoStyle)
                                Slider(
                                    value = settings.subtitleBgOpacity,
                                    onValueChange = { v -> onUpdateSettings { it.copy(subtitleBgOpacity = v) } },
                                    valueRange = 0f..1f,
                                )
                                ChipChoiceRow("Text Color", SubtitleColorPreset.entries, settings.subtitleColorPreset, { it.label }) { c ->
                                    onUpdateSettings { it.copy(subtitleColorPreset = c) }
                                }
                                ChipChoiceRow("Edge Style", SubtitleEdgeStyle.entries, settings.subtitleEdgeStyle, { it.label }) { e ->
                                    onUpdateSettings { it.copy(subtitleEdgeStyle = e) }
                                }
                                val subDelay = settings.defaultSubtitleDelayMs
                                Text("Default Subtitle Delay: ${if (subDelay >= 0) "+" else ""}${subDelay} ms", style = TechMonoStyle)
                                Slider(
                                    value = subDelay.toFloat().coerceIn(-2000f, 2000f),
                                    onValueChange = { v ->
                                        onUpdateSettings { it.copy(defaultSubtitleDelayMs = (v / 100f).toLong() * 100L) }
                                    },
                                    valueRange = -2000f..2000f,
                                )
                            }
                        }
                    }

                    SettingsFolder.AUDIO_EQ -> {
                        item {
                            SettingsSectionCard("Audio Engine") {
                                Button(
                                    onClick = { showEqSheet = true },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Icon(Icons.Rounded.GraphicEq, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Open 5-Band Equalizer & Bass Boost")
                                }
                                SwitchSettingRow(
                                    title = "Skip Silence",
                                    subtitle = "Trim dead air in podcasts & lectures",
                                    checked = settings.skipSilence,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(skipSilence = v) } },
                                )
                                SwitchSettingRow(
                                    title = "Audio Offload",
                                    subtitle = "Lower battery usage on supported hardware DSP",
                                    checked = settings.audioOffload,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(audioOffload = v) } },
                                )
                                SwitchSettingRow(
                                    title = "Volume Boost (+${settings.loudnessBoostMb / 100} dB)",
                                    subtitle = "Amplify quiet audio streams up to +12 dB",
                                    checked = settings.loudnessBoostEnabled,
                                    onCheckedChange = { v ->
                                        onUpdateSettings {
                                            it.copy(
                                                loudnessBoostEnabled = v,
                                                loudnessBoostMb = if (v && it.loudnessBoostMb == 0) 600 else it.loudnessBoostMb,
                                            )
                                        }
                                    },
                                )
                                if (settings.loudnessBoostEnabled) {
                                    Slider(
                                        value = settings.loudnessBoostMb.toFloat().coerceIn(0f, 1200f),
                                        onValueChange = { v -> onUpdateSettings { it.copy(loudnessBoostMb = v.toInt()) } },
                                        valueRange = 0f..1200f,
                                    )
                                }
                                val defDelay = settings.defaultAudioDelayMs
                                val delaySign = if (defDelay >= 0L) "+" else ""
                                Text("Default Audio Sync (Bluetooth): $delaySign${defDelay} ms", style = TechMonoStyle)
                                Slider(
                                    value = defDelay.toFloat().coerceIn(-2000f, 2000f),
                                    onValueChange = { v ->
                                        val snapped = (v / 50f).toLong() * 50L
                                        onUpdateSettings { it.copy(defaultAudioDelayMs = snapped) }
                                    },
                                    valueRange = -2000f..2000f,
                                )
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
                                SwitchSettingRow(
                                    title = "Auto-Lock on Exit",
                                    subtitle = "Immediately locks Private Space when leaving app",
                                    checked = settings.vaultAutoLockOnExit,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(vaultAutoLockOnExit = v) } },
                                )
                                SwitchSettingRow(
                                    title = "Block Screenshots (FLAG_SECURE)",
                                    subtitle = "Hides Private Space in recents & screen captures",
                                    checked = settings.vaultFlagSecure,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(vaultFlagSecure = v) } },
                                )
                                SwitchSettingRow(
                                    title = "Fingerprint / Biometric Unlock",
                                    subtitle = "Use device biometrics as a fast alternative to 4-digit PIN",
                                    checked = settings.vaultBiometricEnabled,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(vaultBiometricEnabled = v) } },
                                )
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
                            StoragePermissionsAndScanCard(
                                settings = settings,
                                onUpdateSettings = onUpdateSettings,
                                onScanStorage = onScanStorage,
                            )
                        }
                        item {
                            SettingsSectionCard("Backup & Restore Preferences") {
                                Text(
                                    "Export all themes, gestures, decoder, EQ & sync settings to a JSON file. Vault PIN is never exported.",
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
                                InfoRow("Version", BuildConfig.VERSION_NAME)
                                InfoRow("Performance Profile", "${settings.performanceMode.label} (${ramProfile.label})")
                                InfoRow("Media3 Engine", BuildConfig.MEDIA3_VERSION)
                                InfoRow("Codec Engine", CodecInspector.getCodecEngineLabel())
                                InfoRow("Video Decoder", CodecInspector.getVideoDecoderSummary())
                                InfoRow("Audio Extension", if (CodecInspector.isFfmpegExtensionAvailable()) CodecInspector.getFfmpegVersion() else "Unavailable")
                                InfoRow("Supported ABIs", Build.SUPPORTED_ABIS.joinToString(", "))
                                InfoRow("Min / Target SDK", "API 28 / API 37")
                                InfoRow("Thumbnail Cache", formatFileSize(cacheBytes).ifBlank { "0 KB" })
                            }
                        }
                        item {
                            SettingsSectionCard("Privacy & Offline Guarantee") {
                                Text(
                                    "100% offline with zero internet permissions, zero ads, zero tracking, zero cloud backups, and no dynamic code loading. Storage permissions are used strictly on-device to scan your local videos and music (including hidden & .nomedia folders when All Files Access is granted).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                OutlinedButton(
                                    onClick = onCleanupMissing,
                                    modifier = Modifier.fillMaxWidth().testTag("cleanup_missing_files_button"),
                                ) {
                                    Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Remove Missing Library Files")
                                }
                                OutlinedButton(onClick = onClearCache, modifier = Modifier.fillMaxWidth()) {
                                    Icon(Icons.Rounded.DeleteSweep, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Clear Thumbnail Cache")
                                }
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

@Composable
private fun PerformanceToggleBanner(
    currentMode: PerformanceMode,
    ramProfile: DeviceRamProfile,
    onSelectMode: (PerformanceMode) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Bolt, null, tint = MaterialTheme.colorScheme.secondary)
                    Text("Engine Mode", style = MaterialTheme.typography.titleMedium)
                }
                CodecBadge(ramProfile.label, accent = MaterialTheme.colorScheme.secondary)
            }
            Text(
                text = if (ramProfile.recommendedLite) {
                    "Lite mode recommended for 2–3 GB RAM devices (low buffers, compact UI)."
                } else {
                    "Normal mode recommended for 3 GB+ RAM devices (full animations, 60s buffers)."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                PerformanceMode.entries.forEach { mode ->
                    val selected = mode == currentMode
                    Surface(
                        onClick = { onSelectMode(mode) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.weight(1f).testTag("perf_mode_${mode.name.lowercase()}"),
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 12.dp, horizontal = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = if (mode == PerformanceMode.LITE) "Lite (2–3 GB)" else "Normal (3 GB+)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ThemePalettePicker(
    selected: ColorPalettePreset,
    onSelect: (ColorPalettePreset) -> Unit,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ColorPalettePreset.entries.forEach { palette ->
            val isSelected = palette == selected
            val swatch = Color(palette.primaryHex)
            Surface(
                onClick = { onSelect(palette) },
                shape = RoundedCornerShape(50),
                color = if (isSelected) swatch.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(
                    width = if (isSelected) 1.5.dp else 0.6.dp,
                    color = if (isSelected) swatch else MaterialTheme.colorScheme.outlineVariant,
                ),
                modifier = Modifier.testTag("palette_${palette.name.lowercase()}"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(swatch)
                            .border(1.dp, Color.White.copy(alpha = 0.4f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isSelected) {
                            Icon(Icons.Rounded.Check, null, tint = Color.Black, modifier = Modifier.size(11.dp))
                        }
                    }
                    Text(
                        palette.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isSelected) swatch else MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            content()
        }
    }
}

@Composable
private fun SwitchSettingRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SelectableOptionRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.5f),
        border = BorderStroke(if (selected) 1.dp else 0.5.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> ChipChoiceRow(
    label: String,
    options: List<T>,
    selected: T,
    nameOf: (T) -> String,
    onSelect: (T) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            options.forEach { opt ->
                FilterChip(
                    selected = opt == selected,
                    onClick = { onSelect(opt) },
                    label = { Text(nameOf(opt), style = MaterialTheme.typography.labelLarge) },
                )
            }
        }
    }
}

@Composable
private fun CodecInspectorList(codecs: List<CodecDiagnostic>) {
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(codecs) { codec ->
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

@Composable
private fun StoragePermissionsAndScanCard(
    settings: AppSettings,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onScanStorage: (AppSettings?) -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var perms by remember { mutableStateOf(MediaPermissionsHelper.inspect(context)) }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                perms = MediaPermissionsHelper.inspect(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val mediaPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        perms = MediaPermissionsHelper.inspect(context)
        if (perms.hasAnyMediaAccess) {
            onScanStorage(null)
        }
    }

    SettingsSectionCard("Media & Storage Permissions") {
        InfoRow("Video Access", if (perms.hasVideoAccess) "Granted" else "Not Granted")
        InfoRow("Audio Access", if (perms.hasAudioAccess) "Granted" else "Not Granted")
        InfoRow(
            "All Files Access (Hidden / .nomedia)",
            if (perms.hasAllFilesAccess) "Granted" else "Not Granted",
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Button(
                onClick = {
                    mediaPermissionLauncher.launch(MediaPermissionsHelper.requiredRuntimePermissions())
                },
                modifier = Modifier.weight(1f).testTag("settings_grant_media_button"),
            ) {
                Text("Grant Media")
            }
            OutlinedButton(
                onClick = { MediaPermissionsHelper.openAllFilesAccessSettings(context) },
                modifier = Modifier.weight(1f).testTag("settings_all_files_button"),
            ) {
                Text("All Files")
            }
        }
        OutlinedButton(
            onClick = { onScanStorage(null) },
            modifier = Modifier.fillMaxWidth().testTag("settings_scan_now_button"),
        ) {
            Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Scan Storage Now")
        }
        SwitchSettingRow(
            title = "Auto-Scan on Launch",
            subtitle = "Automatically scan all storage volumes when app opens",
            checked = settings.autoScanOnLaunch,
            onCheckedChange = { v -> onUpdateSettings { it.copy(autoScanOnLaunch = v) } },
        )
        SwitchSettingRow(
            title = "Show Hidden Files and Folders",
            subtitle = "Include dot-prefixed folders like .hidden or .secret",
            checked = settings.showHiddenFilesAndFolders,
            onCheckedChange = { v ->
                val next = settings.copy(showHiddenFilesAndFolders = v)
                onUpdateSettings { next }
                onScanStorage(next)
            },
        )
        SwitchSettingRow(
            title = "Recognize .nomedia",
            subtitle = "When OFF, scans inside folders containing .nomedia files",
            checked = settings.recognizeNoMedia,
            onCheckedChange = { v ->
                val next = settings.copy(recognizeNoMedia = v)
                onUpdateSettings { next }
                onScanStorage(next)
            },
        )
    }
}

