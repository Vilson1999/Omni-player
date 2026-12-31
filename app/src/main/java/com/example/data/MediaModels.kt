package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.Locale

enum class MediaKind { VIDEO, AUDIO, STREAM }

enum class ThemeMode { DARK, LIGHT, SYSTEM }

enum class PerformanceMode(val label: String, val subtitle: String) {
    NORMAL("Normal", "Full animations, HQ thumbs & 60s buffers (3GB+ RAM)"),
    LITE("Lite", "Low-RAM buffers, compact UI & minimal FX (2–3GB RAM)"),
}

enum class ColorPalettePreset(
    val label: String,
    val primaryHex: Long,
    val primaryContainerHex: Long,
    val secondaryHex: Long,
    val tertiaryHex: Long,
) {
    CYAN_CINEMA("Vortex Cyan", 0xFF22D3EE, 0xFF0C3A47, 0xFFFF9F43, 0xFFA78BFA),
    CATPPUCCIN("Catppuccin", 0xFFCBA6F7, 0xFF332945, 0xFFF9E2AF, 0xFF89DCEB),
    NORD("Nord Frost", 0xFF88C0D0, 0xFF243440, 0xFFEBCB8B, 0xFFB48EAD),
    GRUVBOX("Gruvbox", 0xFFFE8019, 0xFF3C2512, 0xFFFABD2F, 0xFFB8BB26),
    SAKURA("Sakura Rose", 0xFFF472B6, 0xFF421C31, 0xFFFBBF24, 0xFFC084FC),
    EMERALD("Emerald", 0xFF34D399, 0xFF10382B, 0xFF38BDF8, 0xFFA78BFA),
    DRACULA("Dracula", 0xFFBD93F9, 0xFF2E2242, 0xFFFF79C6, 0xFF50FA7B),
    SOLAR("Amber Solar", 0xFFFFB74D, 0xFF3F2B10, 0xFF4DD0E1, 0xFFFF8A65),
}

enum class ControlAnimationStyle(val label: String) {
    FADE("Fade"),
    SLIDE("Slide"),
    CINEMATIC("Cinematic"),
    BOUNCE("Bounce"),
}

enum class DecoderMode(val shortLabel: String, val label: String, val description: String) {
    HW(
        "HW",
        "HW (Hardware First)",
        "GPU/VPU MediaCodec first — auto-falls back to HW+SW, then SW",
    ),
    HW_SW(
        "HW+SW",
        "HW+SW (Hybrid)",
        "Hardware video + FFmpeg/SW fallback — auto-falls back to SW",
    ),
    SW(
        "SW",
        "SW (Software / FFmpeg)",
        "Software video + FFmpeg audio for maximum format compatibility",
    ),
}

enum class AspectRatioMode(val label: String) {
    FIT("Fit"),
    FILL("Fill"),
    ZOOM("Crop"),
    RATIO_16_9("16:9"),
    RATIO_4_3("4:3"),
    RATIO_21_9("21:9"),
}

enum class SubtitleEdgeStyle(val label: String) {
    NONE("None"),
    OUTLINE("Outline"),
    DROP_SHADOW("Shadow"),
    RAISED("Raised"),
}

enum class SubtitleColorPreset(val label: String, val colorHex: Long) {
    WHITE("White", 0xFFFFFFFF),
    YELLOW("Cinema Yellow", 0xFFFFE066),
    CYAN("Electric Cyan", 0xFF67E8F9),
    GREEN("Soft Green", 0xFF86EFAC),
}

enum class SortOrder(val label: String) {
    RECENT("Recently Added"),
    NAME_ASC("Name (A–Z)"),
    DURATION_DESC("Longest First"),
    SIZE_DESC("Largest First"),
    LAST_PLAYED("Last Played"),
}

enum class LibraryViewMode(val label: String) {
    ALL_FOLDERS("All folders"),
    FOLDERS("Folders"),
    FILES("Files"),
}

enum class MediaSortField(val label: String) {
    TITLE("Title"),
    DATE("Date"),
    PLAYED_TIME("Played time"),
    STATUS("Status"),
    LENGTH("Length"),
    SIZE("Size"),
    RESOLUTION("Resolution"),
    PATH("Path"),
    FRAME_RATE("Frame rate"),
    TYPE("Type"),
}

object MediaListSorter {
    fun sort(
        items: List<MediaItemEntity>,
        field: MediaSortField,
        ascending: Boolean,
    ): List<MediaItemEntity> {
        val sorted = when (field) {
            MediaSortField.TITLE -> items.sortedBy { it.title.lowercase(Locale.US) }
            MediaSortField.DATE -> items.sortedBy { it.addedAt }
            MediaSortField.PLAYED_TIME -> items.sortedBy { it.lastPlayedAt }
            MediaSortField.STATUS -> items.sortedWith(
                compareBy<MediaItemEntity> {
                    when {
                        it.lastPositionMs > 0L && it.durationMs > 0L && it.lastPositionMs < it.durationMs - 5_000L -> 0
                        it.lastPlayedAt == 0L -> 1
                        else -> 2
                    }
                }.thenBy { it.title.lowercase(Locale.US) },
            )
            MediaSortField.LENGTH -> items.sortedBy { it.durationMs }
            MediaSortField.SIZE -> items.sortedBy { it.sizeBytes }
            MediaSortField.RESOLUTION -> items.sortedBy { it.width.toLong() * it.height.toLong() }
            MediaSortField.PATH -> items.sortedBy { "${it.folderName}/${it.title}".lowercase(Locale.US) }
            MediaSortField.FRAME_RATE -> items.sortedBy { it.height }
            MediaSortField.TYPE -> items.sortedWith(
                compareBy<MediaItemEntity> { it.containerExt.lowercase(Locale.US) }
                    .thenBy { it.title.lowercase(Locale.US) },
            )
        }
        return if (ascending) sorted else sorted.reversed()
    }
}

enum class EqPreset(val label: String, val gainsMb: List<Int>) {
    FLAT("Flat", listOf(0, 0, 0, 0, 0)),
    CINEMA("Cinema", listOf(300, 150, 0, 200, 400)),
    BASS_BOOST("Bass Boost", listOf(600, 400, 100, 0, 50)),
    VOCAL("Vocal Clarity", listOf(-100, 100, 450, 350, 100)),
    ROCK("Rock", listOf(450, 200, -100, 250, 500)),
    JAZZ("Jazz", listOf(300, 100, 150, 250, 300)),
    CLASSICAL("Classical", listOf(200, 50, -50, 200, 350)),
    CUSTOM("Custom", listOf(0, 0, 0, 0, 0)),
}

enum class BufferProfile(
    val label: String,
    val subtitle: String,
    val minBufferMs: Int,
    val maxBufferMs: Int,
    val backBufferMs: Int,
    val targetBufferMb: Int,
) {
    AUTO("Auto", "Follows Normal / Lite RAM profile", 15_000, 45_000, 15_000, 48),
    LOW_RAM("Low RAM", "5–15s • 12 MB cap (2–3 GB devices)", 5_000, 15_000, 5_000, 12),
    BALANCED("Balanced", "15–45s • 48 MB cap (smooth HD/4K)", 15_000, 45_000, 15_000, 48),
    ULTRA_4K("4K Ultra", "30–90s • 96 MB cap (high-bitrate MKV)", 30_000, 90_000, 20_000, 96),
}

enum class CornerRadiusPreset(
    val label: String,
    val smallDp: Int,
    val mediumDp: Int,
    val largeDp: Int,
    val extraLargeDp: Int,
) {
    COMPACT("Compact", 8, 12, 16, 20),
    DEFAULT("Default", 12, 18, 24, 30),
    ROUNDED("Rounded", 16, 24, 30, 36),
    PILL("Soft Pill", 20, 28, 34, 40),
}

enum class FontScalePreset(val label: String, val scale: Float) {
    SMALL("Small", 0.90f),
    DEFAULT("Default", 1.00f),
    LARGE("Large", 1.12f),
    XLARGE("Extra Large", 1.24f),
}

enum class GlobalMotionStyle(val label: String, val speedMultiplier: Float) {
    SMOOTH("Smooth", 1.0f),
    EXPRESSIVE("Expressive", 1.15f),
    SNAPPY("Snappy", 0.65f),
    REDUCED("Reduced", 0.0f),
}

enum class AlbumArtStyle(val label: String) {
    ROUNDED("Rounded"),
    SQUARE("Sharp"),
    VINYL("Vinyl Disc"),
}

enum class PreferredLanguage(val code: String, val label: String) {
    AUTO("", "Auto"),
    EN("en", "English"),
    HI("hi", "Hindi"),
    JA("ja", "Japanese"),
    ES("es", "Spanish"),
    FR("fr", "French"),
    DE("de", "German"),
    KO("ko", "Korean"),
}

enum class MusicStartTab(val index: Int, val label: String) {
    SONGS(0, "Songs"),
    ALBUMS(1, "Albums"),
    ARTISTS(2, "Artists"),
    PLAYLISTS(3, "Playlists"),
    FOLDERS(4, "Folders"),
}

@Entity(tableName = "media_items")
data class MediaItemEntity(
    @PrimaryKey val id: String,
    val title: String,
    val uriString: String,
    val kind: String = MediaKind.VIDEO.name,
    val folderName: String = "Imported",
    val mimeType: String = "",
    val containerExt: String = "",
    val videoCodec: String = "",
    val audioCodec: String = "",
    val durationMs: Long = 0L,
    val sizeBytes: Long = 0L,
    val width: Int = 0,
    val height: Int = 0,
    val artist: String = "",
    val album: String = "",
    val thumbnailPath: String? = null,
    val subtitleUriString: String? = null,
    val subtitleDelayMs: Long = 0L,
    val lastPositionMs: Long = 0L,
    val lastPlayedAt: Long = 0L,
    val addedAt: Long = System.currentTimeMillis(),
    val isFavorite: Boolean = false,
    val isPrivateVault: Boolean = false,
    val vaultFilePath: String? = null,
    val originalFileName: String? = null,
    val originalFolderName: String? = null,
) {
    val mediaKind: MediaKind
        get() = runCatching { MediaKind.valueOf(kind) }.getOrDefault(MediaKind.VIDEO)

    val resolutionBadge: String
        get() = when {
            height >= 2100 || width >= 3800 -> "4K"
            height >= 1400 -> "2K"
            height >= 1000 -> "1080p"
            height >= 700 -> "720p"
            height > 0 -> "${height}p"
            else -> ""
        }

    val progressFraction: Float
        get() = if (durationMs > 0L && lastPositionMs > 0L) {
            (lastPositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
        } else 0f

    val codecSummary: String
        get() = buildList {
            if (containerExt.isNotBlank()) add(containerExt.uppercase(Locale.US))
            if (resolutionBadge.isNotBlank()) add(resolutionBadge)
            if (videoCodec.isNotBlank()) add(videoCodec)
            if (audioCodec.isNotBlank()) add(audioCodec)
        }.joinToString(" • ")
}

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey val id: String,
    val name: String,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "playlist_entries", primaryKeys = ["playlistId", "mediaId"])
data class PlaylistEntryEntity(
    val playlistId: String,
    val mediaId: String,
    val sortIndex: Int = 0,
)

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
    @PrimaryKey val id: String,
    val mediaId: String,
    val positionMs: Long,
    val label: String,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "linked_folders")
data class LinkedFolderEntity(
    @PrimaryKey val treeUri: String,
    val displayName: String,
    val mediaCount: Int = 0,
    val addedAt: Long = System.currentTimeMillis(),
)

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val amoledBlack: Boolean = false,
    val colorPalette: ColorPalettePreset = ColorPalettePreset.CATPPUCCIN,
    val dynamicColor: Boolean = false,
    val material3Expressive: Boolean = false,
    val uiBlurEnabled: Boolean = false,
    val bottomBarTabs: List<String> = BottomBarConfig.DEFAULT_TABS,
    val performanceMode: PerformanceMode = PerformanceMode.NORMAL,
    val performanceModeAutoApplied: Boolean = false,
    val musicTabFirst: Boolean = false,
    val controlAnimationStyle: ControlAnimationStyle = ControlAnimationStyle.SLIDE,
    val longPressBoostSpeed: Float = 2.0f,
    val showFrameStepButtons: Boolean = true,
    val showOsdCodecStrip: Boolean = true,
    val controlsAutoHideSec: Int = 4,
    val showClockAndBattery: Boolean = true,
    val showRemainingTime: Boolean = false,
    val gridView: Boolean = true,
    val showCodecBadges: Boolean = true,
    val keepScreenOn: Boolean = true,
    val decoderMode: DecoderMode = DecoderMode.HW,
    val preferFfmpegAudio: Boolean = true,
    val decoderFallback: Boolean = true,
    val asyncCodecQueueing: Boolean = true,
    val fastKeyframeSeek: Boolean = true,
    val defaultAspectRatio: AspectRatioMode = AspectRatioMode.FIT,
    val resumePlayback: Boolean = true,
    val autoPlayNext: Boolean = true,
    val gestureControls: Boolean = true,
    val gestureBrightness: Boolean = true,
    val gestureVolume: Boolean = true,
    val gestureSeek: Boolean = true,
    val gesturePinchZoom: Boolean = true,
    val seekSwipeRangeSec: Int = 90,
    val maxVolumeBoostPercent: Int = 200,
    val doubleTapSeekSec: Int = 10,
    val defaultSpeed: Float = 1.0f,
    // Subtitles
    val autoLoadSubtitles: Boolean = true,
    val subtitleFontSizeSp: Float = 18f,
    val subtitleColorPreset: SubtitleColorPreset = SubtitleColorPreset.WHITE,
    val subtitleBgOpacity: Float = 0.65f,
    val subtitleEdgeStyle: SubtitleEdgeStyle = SubtitleEdgeStyle.OUTLINE,
    val defaultSubtitleDelayMs: Long = 0L,
    // Audio & Equalizer
    val audioOffload: Boolean = false,
    val backgroundVideoAudio: Boolean = true,
    val skipSilence: Boolean = false,
    val defaultAudioDelayMs: Long = 0L,
    val loudnessBoostEnabled: Boolean = false,
    val loudnessBoostMb: Int = 0,
    val eqEnabled: Boolean = false,
    val eqPreset: EqPreset = EqPreset.CINEMA,
    val eqBandGainsMb: List<Int> = EqPreset.CINEMA.gainsMb,
    val customEqBandGainsMb: List<Int> = EqPreset.CUSTOM.gainsMb,
    val bassBoostStrength: Int = 0,
    val virtualizerStrength: Int = 0,
    // Vault & Security
    val vaultAutoLockOnExit: Boolean = true,
    val vaultFlagSecure: Boolean = true,
    val vaultBiometricEnabled: Boolean = false,
    val notificationPromptShown: Boolean = false,
    val lastTabRoute: String = "videos",
    val lastSortOrder: SortOrder = SortOrder.RECENT,
    val lastVideoId: String? = null,
    val lastAudioId: String? = null,
    // MX-style Sort, Filter, View Mode & Storage Scan options
    val viewMode: LibraryViewMode = LibraryViewMode.FOLDERS,
    val sortField: MediaSortField = MediaSortField.TITLE,
    val sortAscending: Boolean = true,
    val fieldThumbnail: Boolean = true,
    val fieldLength: Boolean = true,
    val fieldExtension: Boolean = true,
    val fieldPlayedTime: Boolean = false,
    val fieldResolution: Boolean = true,
    val fieldFrameRate: Boolean = false,
    val fieldPath: Boolean = false,
    val fieldSize: Boolean = true,
    val fieldDate: Boolean = true,
    val displayLengthOverThumbnail: Boolean = true,
    val showHiddenFilesAndFolders: Boolean = true,
    val recognizeNoMedia: Boolean = false,
    val autoScanOnLaunch: Boolean = true,
    // Extended Customization: Home & Library
    val startTabRoute: String = BottomBarConfig.TAB_VIDEOS,
    val gridColumns: Int = 2,
    val compactLibraryCards: Boolean = false,
    val showMiniPlayerOnHome: Boolean = true,
    // Theme, Colour & Surface
    val cornerRadiusPreset: CornerRadiusPreset = CornerRadiusPreset.DEFAULT,
    val fontScalePreset: FontScalePreset = FontScalePreset.DEFAULT,
    val highContrastBorders: Boolean = false,
    val uiBlurStrengthDp: Int = 20,
    // Animations & Motion
    val globalMotionStyle: GlobalMotionStyle = GlobalMotionStyle.SMOOTH,
    val animateAudioWaveform: Boolean = true,
    val animateBottomNavIcons: Boolean = true,
    val hapticFeedbackEnabled: Boolean = true,
    // Video Player Extras
    val autoRotateToVideo: Boolean = true,
    val showSeekPreviewThumbnails: Boolean = true,
    val pauseOnExitVideo: Boolean = true,
    val invertGestureSides: Boolean = false,
    // Music Player
    val musicStartTab: MusicStartTab = MusicStartTab.SONGS,
    val albumArtStyle: AlbumArtStyle = AlbumArtStyle.ROUNDED,
    val musicShowCodecBadge: Boolean = true,
    val musicShowWaveBars: Boolean = true,
    val gaplessAudioPlayback: Boolean = true,
    val musicShowLyricsToggle: Boolean = true,
    val pauseOnHeadsetUnplug: Boolean = true,
    // Audio, Subtitles & Languages
    val floatAudioOutput: Boolean = true,
    val preferredAudioLanguage: PreferredLanguage = PreferredLanguage.AUTO,
    val preferredSubtitleLanguage: PreferredLanguage = PreferredLanguage.AUTO,
    val subtitleBoldText: Boolean = false,
    val subtitleBottomMarginFraction: Float = 0.08f,
    // Codec Engine Optimizations
    val bufferProfile: BufferProfile = BufferProfile.AUTO,
    val frameRateMatching: Boolean = true,
    val hardwareTunneling: Boolean = false,
    val tsNonIdrRecovery: Boolean = true,
    // Storage & Folder Filtering
    val excludedFolderNames: List<String> = emptyList(),
    val minVideoDurationSec: Int = 0,
    val minAudioDurationSec: Int = 0,
    val rescanOnResume: Boolean = false,
) {
    val isLiteMode: Boolean get() = performanceMode == PerformanceMode.LITE
}

/**
 * Pure configuration helper for Home bottom navigation bar customization (add, remove, move).
 */
object BottomBarConfig {
    const val TAB_VIDEOS = "videos"
    const val TAB_AUDIO = "audio"
    const val TAB_VAULT = "vault"
    const val TAB_SETTINGS = "settings"

    val ALL_TABS: List<String> = listOf(TAB_VIDEOS, TAB_AUDIO, TAB_VAULT, TAB_SETTINGS)
    val DEFAULT_TABS: List<String> = listOf(TAB_VIDEOS, TAB_AUDIO, TAB_VAULT, TAB_SETTINGS)

    fun labelOf(id: String): String = when (id) {
        TAB_VIDEOS -> "Videos"
        TAB_AUDIO -> "Audio"
        TAB_VAULT -> "Private"
        TAB_SETTINGS -> "Settings"
        else -> id.replaceFirstChar(Char::uppercase)
    }

    fun sanitize(raw: List<String>): List<String> {
        val valid = raw.filter { it in ALL_TABS }.distinct()
        return valid.ifEmpty { listOf(TAB_VIDEOS) }
    }

    fun addTab(current: List<String>, id: String): List<String> {
        val base = sanitize(current)
        if (id !in ALL_TABS || id in base) return base
        return base + id
    }

    fun removeTab(current: List<String>, id: String): List<String> {
        val base = sanitize(current)
        if (base.size <= 1) return base
        return base.filterNot { it == id }.ifEmpty { base }
    }

    fun moveTab(current: List<String>, id: String, delta: Int): List<String> {
        val base = sanitize(current).toMutableList()
        val from = base.indexOf(id)
        if (from == -1) return base
        val to = (from + delta).coerceIn(0, base.lastIndex)
        if (from == to) return base
        val item = base.removeAt(from)
        base.add(to, item)
        return base
    }
}

data class TrackInfo(
    val groupIndex: Int,
    val trackIndex: Int,
    val label: String,
    val language: String,
    val mimeType: String,
    val channels: Int = 0,
    val sampleRate: Int = 0,
    val bitrate: Int = 0,
    val isSelected: Boolean = false,
)

data class CodecDiagnostic(
    val name: String,
    val mimeType: String,
    val category: String,
    val isHardware: Boolean,
    val isVideo: Boolean,
)

data class ActiveMediaDiagnostics(
    val container: String = "—",
    val videoCodec: String = "—",
    val videoDecoder: String = "—",
    val videoIsHardware: Boolean? = null,
    val resolution: String = "—",
    val frameRate: String = "—",
    val videoBitrate: String = "—",
    val audioCodec: String = "—",
    val audioDecoder: String = "—",
    val audioChannels: String = "—",
    val audioSampleRate: String = "—",
    val audioBitrate: String = "—",
    val droppedFrames: Int = 0,
)

fun formatDuration(ms: Long): String {
    if (ms <= 0L) return "0:00"
    val totalSec = ms / 1000L
    val h = totalSec / 3600L
    val m = (totalSec % 3600L) / 60L
    val s = totalSec % 60L
    return if (h > 0L) {
        String.format(Locale.US, "%d:%02d:%02d", h, m, s)
    } else {
        String.format(Locale.US, "%d:%02d", m, s)
    }
}

fun formatFileSize(bytes: Long): String {
    if (bytes <= 0L) return ""
    val kb = 1024.0
    val mb = kb * 1024.0
    val gb = mb * 1024.0
    return when {
        bytes >= gb -> String.format(Locale.US, "%.2f GB", bytes / gb)
        bytes >= mb -> String.format(Locale.US, "%.1f MB", bytes / mb)
        bytes >= kb -> String.format(Locale.US, "%.0f KB", bytes / kb)
        else -> "$bytes B"
    }
}
