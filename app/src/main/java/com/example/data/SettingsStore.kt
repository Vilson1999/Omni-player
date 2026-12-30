package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.vortexDataStore: DataStore<Preferences> by preferencesDataStore(name = "vortex_settings")

data class VaultSecurityState(
    val isPinConfigured: Boolean = false,
    val recoveryHint: String = "",
    val failedAttempts: Int = 0,
    val lockoutUntilEpochMs: Long = 0L,
)

class SettingsStore(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val AMOLED_BLACK = booleanPreferencesKey("amoled_black")
        val COLOR_PALETTE = stringPreferencesKey("color_palette")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val M3_EXPRESSIVE = booleanPreferencesKey("m3_expressive")
        val UI_BLUR_ENABLED = booleanPreferencesKey("ui_blur_enabled")
        val BOTTOM_BAR_TABS = stringPreferencesKey("bottom_bar_tabs")
        val PERFORMANCE_MODE = stringPreferencesKey("performance_mode")
        val PERF_AUTO_APPLIED = booleanPreferencesKey("perf_auto_applied")
        val MUSIC_TAB_FIRST = booleanPreferencesKey("music_tab_first")
        val CONTROL_ANIM = stringPreferencesKey("control_anim")
        val LONG_PRESS_SPEED = floatPreferencesKey("long_press_speed")
        val SHOW_FRAME_STEP = booleanPreferencesKey("show_frame_step")
        val SHOW_OSD_CODEC = booleanPreferencesKey("show_osd_codec")
        val CONTROLS_AUTO_HIDE_SEC = intPreferencesKey("controls_auto_hide_sec")
        val SHOW_CLOCK_BATTERY = booleanPreferencesKey("show_clock_battery")
        val SHOW_REMAINING_TIME = booleanPreferencesKey("show_remaining_time")
        val GRID_VIEW = booleanPreferencesKey("grid_view")
        val SHOW_CODEC_BADGES = booleanPreferencesKey("show_codec_badges")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val DECODER_MODE = stringPreferencesKey("decoder_mode")
        val PREFER_FFMPEG = booleanPreferencesKey("prefer_ffmpeg")
        val DECODER_FALLBACK = booleanPreferencesKey("decoder_fallback")
        val ASYNC_CODEC_QUEUE = booleanPreferencesKey("async_codec_queue")
        val FAST_KEYFRAME_SEEK = booleanPreferencesKey("fast_keyframe_seek")
        val DEFAULT_ASPECT = stringPreferencesKey("default_aspect")
        val RESUME_PLAYBACK = booleanPreferencesKey("resume_playback")
        val AUTO_PLAY_NEXT = booleanPreferencesKey("auto_play_next")
        val GESTURE_CONTROLS = booleanPreferencesKey("gesture_controls")
        val GESTURE_BRIGHTNESS = booleanPreferencesKey("gesture_brightness")
        val GESTURE_VOLUME = booleanPreferencesKey("gesture_volume")
        val GESTURE_SEEK = booleanPreferencesKey("gesture_seek")
        val GESTURE_PINCH_ZOOM = booleanPreferencesKey("gesture_pinch_zoom")
        val SEEK_SWIPE_RANGE_SEC = intPreferencesKey("seek_swipe_range_sec")
        val MAX_VOLUME_BOOST = intPreferencesKey("max_volume_boost")
        val DOUBLE_TAP_SEC = intPreferencesKey("double_tap_sec")
        val DEFAULT_SPEED = floatPreferencesKey("default_speed")
        // Subtitles
        val AUTO_LOAD_SUBS = booleanPreferencesKey("auto_load_subs")
        val SUB_FONT_SIZE = floatPreferencesKey("sub_font_size")
        val SUB_COLOR = stringPreferencesKey("sub_color")
        val SUB_BG_OPACITY = floatPreferencesKey("sub_bg_opacity")
        val SUB_EDGE = stringPreferencesKey("sub_edge")
        val SUB_DELAY_MS = longPreferencesKey("sub_delay_ms")
        // Audio & EQ
        val AUDIO_OFFLOAD = booleanPreferencesKey("audio_offload")
        val BG_VIDEO_AUDIO = booleanPreferencesKey("bg_video_audio")
        val SKIP_SILENCE = booleanPreferencesKey("skip_silence")
        val AUDIO_DELAY_MS = longPreferencesKey("audio_delay_ms")
        val LOUDNESS_ENABLED = booleanPreferencesKey("loudness_enabled")
        val LOUDNESS_MB = intPreferencesKey("loudness_mb")
        val EQ_ENABLED = booleanPreferencesKey("eq_enabled")
        val EQ_PRESET = stringPreferencesKey("eq_preset")
        val EQ_BANDS = stringPreferencesKey("eq_bands")
        val CUSTOM_EQ_BANDS = stringPreferencesKey("custom_eq_bands")
        val BASS_BOOST = intPreferencesKey("bass_boost")
        val VIRTUALIZER = intPreferencesKey("virtualizer")
        // Vault & Persistence
        val VAULT_AUTO_LOCK = booleanPreferencesKey("vault_auto_lock")
        val VAULT_FLAG_SECURE = booleanPreferencesKey("vault_flag_secure")
        val VAULT_BIOMETRIC = booleanPreferencesKey("vault_biometric")
        val NOTIF_PROMPT_SHOWN = booleanPreferencesKey("notif_prompt_shown")
        val VAULT_PIN_HASH = stringPreferencesKey("vault_pin_hash")
        val VAULT_PIN_SALT = stringPreferencesKey("vault_pin_salt")
        val VAULT_HINT = stringPreferencesKey("vault_hint")
        val VAULT_FAILED = intPreferencesKey("vault_failed")
        val VAULT_LOCKOUT_UNTIL = longPreferencesKey("vault_lockout_until")
        val VAULT_LOCKOUT_COUNT = intPreferencesKey("vault_lockout_count")
        val LAST_TAB_ROUTE = stringPreferencesKey("last_tab_route")
        val LAST_SORT_ORDER = stringPreferencesKey("last_sort_order")
        val LAST_VIDEO_ID = stringPreferencesKey("last_video_id")
        val LAST_AUDIO_ID = stringPreferencesKey("last_audio_id")
    }

    val settingsFlow: Flow<AppSettings> = context.vortexDataStore.data.map { prefs ->
        val bandsRaw = prefs[Keys.EQ_BANDS]
        val parsedBands = bandsRaw
            ?.split(",")
            ?.mapNotNull { it.trim().toIntOrNull() }
            ?.takeIf { it.size == 5 }
            ?: EqPreset.CINEMA.gainsMb
        val customBands = prefs[Keys.CUSTOM_EQ_BANDS]
            ?.split(",")
            ?.mapNotNull { it.trim().toIntOrNull() }
            ?.takeIf { it.size == 5 }
            ?: EqPreset.CUSTOM.gainsMb

        AppSettings(
            themeMode = parseEnum(prefs[Keys.THEME_MODE], ThemeMode.DARK),
            amoledBlack = prefs[Keys.AMOLED_BLACK] ?: false,
            colorPalette = parseEnum(prefs[Keys.COLOR_PALETTE], ColorPalettePreset.CATPPUCCIN),
            dynamicColor = prefs[Keys.DYNAMIC_COLOR] ?: false,
            material3Expressive = prefs[Keys.M3_EXPRESSIVE] ?: false,
            uiBlurEnabled = prefs[Keys.UI_BLUR_ENABLED] ?: false,
            bottomBarTabs = prefs[Keys.BOTTOM_BAR_TABS]
                ?.split(",")
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() }
                ?.let { BottomBarConfig.sanitize(it) }
                ?: run {
                    if (prefs[Keys.MUSIC_TAB_FIRST] == true) {
                        listOf(BottomBarConfig.TAB_AUDIO, BottomBarConfig.TAB_VIDEOS, BottomBarConfig.TAB_VAULT, BottomBarConfig.TAB_SETTINGS)
                    } else {
                        BottomBarConfig.DEFAULT_TABS
                    }
                },
            performanceMode = parseEnum(prefs[Keys.PERFORMANCE_MODE], PerformanceMode.NORMAL),
            performanceModeAutoApplied = prefs[Keys.PERF_AUTO_APPLIED] ?: false,
            musicTabFirst = prefs[Keys.MUSIC_TAB_FIRST] ?: false,
            controlAnimationStyle = parseEnum(prefs[Keys.CONTROL_ANIM], ControlAnimationStyle.SLIDE),
            longPressBoostSpeed = prefs[Keys.LONG_PRESS_SPEED] ?: 2.0f,
            showFrameStepButtons = prefs[Keys.SHOW_FRAME_STEP] ?: true,
            showOsdCodecStrip = prefs[Keys.SHOW_OSD_CODEC] ?: true,
            controlsAutoHideSec = prefs[Keys.CONTROLS_AUTO_HIDE_SEC] ?: 4,
            showClockAndBattery = prefs[Keys.SHOW_CLOCK_BATTERY] ?: true,
            showRemainingTime = prefs[Keys.SHOW_REMAINING_TIME] ?: false,
            gridView = prefs[Keys.GRID_VIEW] ?: true,
            showCodecBadges = prefs[Keys.SHOW_CODEC_BADGES] ?: true,
            keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: true,
            decoderMode = when (prefs[Keys.DECODER_MODE]) {
                "HW_SW", "HYBRID" -> DecoderMode.HW_SW
                "SOFTWARE", "SW" -> DecoderMode.SW
                else -> DecoderMode.HW
            },
            preferFfmpegAudio = prefs[Keys.PREFER_FFMPEG] ?: true,
            decoderFallback = prefs[Keys.DECODER_FALLBACK] ?: true,
            asyncCodecQueueing = prefs[Keys.ASYNC_CODEC_QUEUE] ?: true,
            fastKeyframeSeek = prefs[Keys.FAST_KEYFRAME_SEEK] ?: false,
            defaultAspectRatio = parseEnum(prefs[Keys.DEFAULT_ASPECT], AspectRatioMode.FIT),
            resumePlayback = prefs[Keys.RESUME_PLAYBACK] ?: true,
            autoPlayNext = prefs[Keys.AUTO_PLAY_NEXT] ?: true,
            gestureControls = prefs[Keys.GESTURE_CONTROLS] ?: true,
            gestureBrightness = prefs[Keys.GESTURE_BRIGHTNESS] ?: true,
            gestureVolume = prefs[Keys.GESTURE_VOLUME] ?: true,
            gestureSeek = prefs[Keys.GESTURE_SEEK] ?: true,
            gesturePinchZoom = prefs[Keys.GESTURE_PINCH_ZOOM] ?: true,
            seekSwipeRangeSec = prefs[Keys.SEEK_SWIPE_RANGE_SEC] ?: 90,
            maxVolumeBoostPercent = prefs[Keys.MAX_VOLUME_BOOST] ?: 200,
            doubleTapSeekSec = prefs[Keys.DOUBLE_TAP_SEC] ?: 10,
            defaultSpeed = prefs[Keys.DEFAULT_SPEED] ?: 1.0f,
            autoLoadSubtitles = prefs[Keys.AUTO_LOAD_SUBS] ?: true,
            subtitleFontSizeSp = prefs[Keys.SUB_FONT_SIZE] ?: 18f,
            subtitleColorPreset = parseEnum(prefs[Keys.SUB_COLOR], SubtitleColorPreset.WHITE),
            subtitleBgOpacity = prefs[Keys.SUB_BG_OPACITY] ?: 0.65f,
            subtitleEdgeStyle = parseEnum(prefs[Keys.SUB_EDGE], SubtitleEdgeStyle.OUTLINE),
            defaultSubtitleDelayMs = prefs[Keys.SUB_DELAY_MS] ?: 0L,
            audioOffload = prefs[Keys.AUDIO_OFFLOAD] ?: false,
            backgroundVideoAudio = prefs[Keys.BG_VIDEO_AUDIO] ?: true,
            skipSilence = prefs[Keys.SKIP_SILENCE] ?: false,
            defaultAudioDelayMs = prefs[Keys.AUDIO_DELAY_MS] ?: 0L,
            loudnessBoostEnabled = prefs[Keys.LOUDNESS_ENABLED] ?: false,
            loudnessBoostMb = prefs[Keys.LOUDNESS_MB] ?: 0,
            eqEnabled = prefs[Keys.EQ_ENABLED] ?: false,
            eqPreset = parseEnum(prefs[Keys.EQ_PRESET], EqPreset.CINEMA),
            eqBandGainsMb = parsedBands,
            customEqBandGainsMb = customBands,
            bassBoostStrength = prefs[Keys.BASS_BOOST] ?: 0,
            virtualizerStrength = prefs[Keys.VIRTUALIZER] ?: 0,
            vaultAutoLockOnExit = prefs[Keys.VAULT_AUTO_LOCK] ?: true,
            vaultFlagSecure = prefs[Keys.VAULT_FLAG_SECURE] ?: true,
            vaultBiometricEnabled = prefs[Keys.VAULT_BIOMETRIC] ?: false,
            notificationPromptShown = prefs[Keys.NOTIF_PROMPT_SHOWN] ?: false,
            lastTabRoute = prefs[Keys.LAST_TAB_ROUTE] ?: "videos",
            lastSortOrder = parseEnum(prefs[Keys.LAST_SORT_ORDER], SortOrder.RECENT),
            lastVideoId = prefs[Keys.LAST_VIDEO_ID],
            lastAudioId = prefs[Keys.LAST_AUDIO_ID],
        )
    }

    val vaultSecurityFlow: Flow<VaultSecurityState> = context.vortexDataStore.data.map { prefs ->
        val hash = prefs[Keys.VAULT_PIN_HASH].orEmpty()
        val salt = prefs[Keys.VAULT_PIN_SALT].orEmpty()
        VaultSecurityState(
            isPinConfigured = hash.isNotBlank() && salt.isNotBlank(),
            recoveryHint = prefs[Keys.VAULT_HINT].orEmpty(),
            failedAttempts = prefs[Keys.VAULT_FAILED] ?: 0,
            lockoutUntilEpochMs = prefs[Keys.VAULT_LOCKOUT_UNTIL] ?: 0L,
        )
    }

    suspend fun saveSettings(s: AppSettings) {
        context.vortexDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = s.themeMode.name
            prefs[Keys.AMOLED_BLACK] = s.amoledBlack
            prefs[Keys.COLOR_PALETTE] = s.colorPalette.name
            prefs[Keys.DYNAMIC_COLOR] = s.dynamicColor
            prefs[Keys.M3_EXPRESSIVE] = s.material3Expressive
            prefs[Keys.UI_BLUR_ENABLED] = s.uiBlurEnabled
            prefs[Keys.BOTTOM_BAR_TABS] = BottomBarConfig.sanitize(s.bottomBarTabs).joinToString(",")
            prefs[Keys.PERFORMANCE_MODE] = s.performanceMode.name
            prefs[Keys.PERF_AUTO_APPLIED] = s.performanceModeAutoApplied
            prefs[Keys.MUSIC_TAB_FIRST] = s.musicTabFirst
            prefs[Keys.CONTROL_ANIM] = s.controlAnimationStyle.name
            prefs[Keys.LONG_PRESS_SPEED] = s.longPressBoostSpeed
            prefs[Keys.SHOW_FRAME_STEP] = s.showFrameStepButtons
            prefs[Keys.SHOW_OSD_CODEC] = s.showOsdCodecStrip
            prefs[Keys.CONTROLS_AUTO_HIDE_SEC] = s.controlsAutoHideSec
            prefs[Keys.SHOW_CLOCK_BATTERY] = s.showClockAndBattery
            prefs[Keys.SHOW_REMAINING_TIME] = s.showRemainingTime
            prefs[Keys.GRID_VIEW] = s.gridView
            prefs[Keys.SHOW_CODEC_BADGES] = s.showCodecBadges
            prefs[Keys.KEEP_SCREEN_ON] = s.keepScreenOn
            prefs[Keys.DECODER_MODE] = s.decoderMode.name
            prefs[Keys.PREFER_FFMPEG] = s.preferFfmpegAudio
            prefs[Keys.DECODER_FALLBACK] = s.decoderFallback
            prefs[Keys.ASYNC_CODEC_QUEUE] = s.asyncCodecQueueing
            prefs[Keys.FAST_KEYFRAME_SEEK] = s.fastKeyframeSeek
            prefs[Keys.DEFAULT_ASPECT] = s.defaultAspectRatio.name
            prefs[Keys.RESUME_PLAYBACK] = s.resumePlayback
            prefs[Keys.AUTO_PLAY_NEXT] = s.autoPlayNext
            prefs[Keys.GESTURE_CONTROLS] = s.gestureControls
            prefs[Keys.GESTURE_BRIGHTNESS] = s.gestureBrightness
            prefs[Keys.GESTURE_VOLUME] = s.gestureVolume
            prefs[Keys.GESTURE_SEEK] = s.gestureSeek
            prefs[Keys.GESTURE_PINCH_ZOOM] = s.gesturePinchZoom
            prefs[Keys.SEEK_SWIPE_RANGE_SEC] = s.seekSwipeRangeSec
            prefs[Keys.MAX_VOLUME_BOOST] = s.maxVolumeBoostPercent
            prefs[Keys.DOUBLE_TAP_SEC] = s.doubleTapSeekSec
            prefs[Keys.DEFAULT_SPEED] = s.defaultSpeed
            prefs[Keys.AUTO_LOAD_SUBS] = s.autoLoadSubtitles
            prefs[Keys.SUB_FONT_SIZE] = s.subtitleFontSizeSp
            prefs[Keys.SUB_COLOR] = s.subtitleColorPreset.name
            prefs[Keys.SUB_BG_OPACITY] = s.subtitleBgOpacity
            prefs[Keys.SUB_EDGE] = s.subtitleEdgeStyle.name
            prefs[Keys.SUB_DELAY_MS] = s.defaultSubtitleDelayMs
            prefs[Keys.AUDIO_OFFLOAD] = s.audioOffload
            prefs[Keys.BG_VIDEO_AUDIO] = s.backgroundVideoAudio
            prefs[Keys.SKIP_SILENCE] = s.skipSilence
            prefs[Keys.AUDIO_DELAY_MS] = s.defaultAudioDelayMs
            prefs[Keys.LOUDNESS_ENABLED] = s.loudnessBoostEnabled
            prefs[Keys.LOUDNESS_MB] = s.loudnessBoostMb
            prefs[Keys.EQ_ENABLED] = s.eqEnabled
            prefs[Keys.EQ_PRESET] = s.eqPreset.name
            prefs[Keys.EQ_BANDS] = s.eqBandGainsMb.joinToString(",")
            prefs[Keys.CUSTOM_EQ_BANDS] = s.customEqBandGainsMb.joinToString(",")
            prefs[Keys.BASS_BOOST] = s.bassBoostStrength
            prefs[Keys.VIRTUALIZER] = s.virtualizerStrength
            prefs[Keys.VAULT_AUTO_LOCK] = s.vaultAutoLockOnExit
            prefs[Keys.VAULT_FLAG_SECURE] = s.vaultFlagSecure
            prefs[Keys.VAULT_BIOMETRIC] = s.vaultBiometricEnabled
            prefs[Keys.NOTIF_PROMPT_SHOWN] = s.notificationPromptShown
            prefs[Keys.LAST_TAB_ROUTE] = s.lastTabRoute
            prefs[Keys.LAST_SORT_ORDER] = s.lastSortOrder.name
            if (s.lastVideoId != null) prefs[Keys.LAST_VIDEO_ID] = s.lastVideoId else prefs.remove(Keys.LAST_VIDEO_ID)
            if (s.lastAudioId != null) prefs[Keys.LAST_AUDIO_ID] = s.lastAudioId else prefs.remove(Keys.LAST_AUDIO_ID)
        }
    }

    suspend fun resetSettingsPreservingPin() {
        val current = settingsFlow.first()
        saveSettings(
            AppSettings(
                lastTabRoute = current.lastTabRoute,
                lastVideoId = current.lastVideoId,
                lastAudioId = current.lastAudioId,
            )
        )
    }

    suspend fun setVaultPin(pin: String, hint: String) {
        val salt = PinCrypto.generateSaltBase64()
        val hash = PinCrypto.hashPin(pin, salt)
        context.vortexDataStore.edit { prefs ->
            prefs[Keys.VAULT_PIN_SALT] = salt
            prefs[Keys.VAULT_PIN_HASH] = hash
            prefs[Keys.VAULT_HINT] = hint.trim()
            prefs[Keys.VAULT_FAILED] = 0
            prefs[Keys.VAULT_LOCKOUT_UNTIL] = 0L
        }
    }

    suspend fun removeVaultPin() {
        context.vortexDataStore.edit { prefs ->
            prefs.remove(Keys.VAULT_PIN_SALT)
            prefs.remove(Keys.VAULT_PIN_HASH)
            prefs.remove(Keys.VAULT_HINT)
            prefs[Keys.VAULT_FAILED] = 0
            prefs[Keys.VAULT_LOCKOUT_UNTIL] = 0L
        }
    }

    suspend fun verifyVaultPin(pin: String): Boolean {
        val prefs = context.vortexDataStore.data.first()
        val now = System.currentTimeMillis()
        val lockoutUntil = prefs[Keys.VAULT_LOCKOUT_UNTIL] ?: 0L
        if (now < lockoutUntil) return false

        val salt = prefs[Keys.VAULT_PIN_SALT].orEmpty()
        val expected = prefs[Keys.VAULT_PIN_HASH].orEmpty()
        val ok = PinCrypto.verifyPin(pin, salt, expected)
        context.vortexDataStore.edit { p ->
            if (ok) {
                p[Keys.VAULT_FAILED] = 0
                p[Keys.VAULT_LOCKOUT_UNTIL] = 0L
                p[Keys.VAULT_LOCKOUT_COUNT] = 0
            } else {
                val fails = (p[Keys.VAULT_FAILED] ?: 0) + 1
                p[Keys.VAULT_FAILED] = fails
                if (fails >= 5) {
                    val strikes = (p[Keys.VAULT_LOCKOUT_COUNT] ?: 0) + 1
                    val cooldownMs = when {
                        strikes >= 3 -> 120_000L
                        strikes == 2 -> 60_000L
                        else -> 30_000L
                    }
                    p[Keys.VAULT_LOCKOUT_UNTIL] = now + cooldownMs
                    p[Keys.VAULT_LOCKOUT_COUNT] = strikes
                    p[Keys.VAULT_FAILED] = 0
                }
            }
        }
        return ok
    }

    private inline fun <reified T : Enum<T>> parseEnum(raw: String?, default: T): T {
        if (raw.isNullOrBlank()) return default
        return runCatching { enumValueOf<T>(raw) }.getOrDefault(default)
    }
}
