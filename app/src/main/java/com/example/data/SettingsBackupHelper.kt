package com.example.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * Zero-permission SAF JSON backup/restore for VortexPlay preferences.
 * Never exports Vault PIN hashes or salts for security.
 */
object SettingsBackupHelper {

    fun encodeSettingsJson(s: AppSettings): String {
        val json = JSONObject().apply {
            put("app", "VortexPlay")
            put("version", 3)
            put("themeMode", s.themeMode.name)
            put("amoledBlack", s.amoledBlack)
            put("colorPalette", s.colorPalette.name)
            put("dynamicColor", s.dynamicColor)
            put("material3Expressive", s.material3Expressive)
            put("uiBlurEnabled", s.uiBlurEnabled)
            put("bottomBarTabs", JSONArray(BottomBarConfig.sanitize(s.bottomBarTabs)))
            put("performanceMode", s.performanceMode.name)
            put("musicTabFirst", s.musicTabFirst)
            put("controlAnimationStyle", s.controlAnimationStyle.name)
            put("longPressBoostSpeed", s.longPressBoostSpeed.toDouble())
            put("showFrameStepButtons", s.showFrameStepButtons)
            put("showOsdCodecStrip", s.showOsdCodecStrip)
            put("controlsAutoHideSec", s.controlsAutoHideSec)
            put("showClockAndBattery", s.showClockAndBattery)
            put("showRemainingTime", s.showRemainingTime)
            put("gridView", s.gridView)
            put("showCodecBadges", s.showCodecBadges)
            put("keepScreenOn", s.keepScreenOn)
            put("decoderMode", s.decoderMode.name)
            put("preferFfmpegAudio", s.preferFfmpegAudio)
            put("decoderFallback", s.decoderFallback)
            put("asyncCodecQueueing", s.asyncCodecQueueing)
            put("fastKeyframeSeek", s.fastKeyframeSeek)
            put("defaultAspectRatio", s.defaultAspectRatio.name)
            put("resumePlayback", s.resumePlayback)
            put("autoPlayNext", s.autoPlayNext)
            put("gestureControls", s.gestureControls)
            put("gestureBrightness", s.gestureBrightness)
            put("gestureVolume", s.gestureVolume)
            put("gestureSeek", s.gestureSeek)
            put("gesturePinchZoom", s.gesturePinchZoom)
            put("seekSwipeRangeSec", s.seekSwipeRangeSec)
            put("maxVolumeBoostPercent", s.maxVolumeBoostPercent)
            put("doubleTapSeekSec", s.doubleTapSeekSec)
            put("defaultSpeed", s.defaultSpeed.toDouble())
            put("autoLoadSubtitles", s.autoLoadSubtitles)
            put("subtitleFontSizeSp", s.subtitleFontSizeSp.toDouble())
            put("subtitleColorPreset", s.subtitleColorPreset.name)
            put("subtitleBgOpacity", s.subtitleBgOpacity.toDouble())
            put("subtitleEdgeStyle", s.subtitleEdgeStyle.name)
            put("defaultSubtitleDelayMs", s.defaultSubtitleDelayMs)
            put("audioOffload", s.audioOffload)
            put("backgroundVideoAudio", s.backgroundVideoAudio)
            put("skipSilence", s.skipSilence)
            put("defaultAudioDelayMs", s.defaultAudioDelayMs)
            put("loudnessBoostEnabled", s.loudnessBoostEnabled)
            put("loudnessBoostMb", s.loudnessBoostMb)
            put("eqEnabled", s.eqEnabled)
            put("eqPreset", s.eqPreset.name)
            put("eqBandGainsMb", JSONArray(s.eqBandGainsMb))
            put("customEqBandGainsMb", JSONArray(s.customEqBandGainsMb))
            put("bassBoostStrength", s.bassBoostStrength)
            put("virtualizerStrength", s.virtualizerStrength)
            put("vaultAutoLockOnExit", s.vaultAutoLockOnExit)
            put("vaultFlagSecure", s.vaultFlagSecure)
            put("vaultBiometricEnabled", s.vaultBiometricEnabled)
            put("viewMode", s.viewMode.name)
            put("sortField", s.sortField.name)
            put("sortAscending", s.sortAscending)
            put("fieldThumbnail", s.fieldThumbnail)
            put("fieldLength", s.fieldLength)
            put("fieldExtension", s.fieldExtension)
            put("fieldPlayedTime", s.fieldPlayedTime)
            put("fieldResolution", s.fieldResolution)
            put("fieldFrameRate", s.fieldFrameRate)
            put("fieldPath", s.fieldPath)
            put("fieldSize", s.fieldSize)
            put("fieldDate", s.fieldDate)
            put("displayLengthOverThumbnail", s.displayLengthOverThumbnail)
            put("showHiddenFilesAndFolders", s.showHiddenFilesAndFolders)
            put("recognizeNoMedia", s.recognizeNoMedia)
            put("autoScanOnLaunch", s.autoScanOnLaunch)
            put("startTabRoute", s.startTabRoute)
            put("gridColumns", s.gridColumns)
            put("compactLibraryCards", s.compactLibraryCards)
            put("showMiniPlayerOnHome", s.showMiniPlayerOnHome)
            put("cornerRadiusPreset", s.cornerRadiusPreset.name)
            put("fontScalePreset", s.fontScalePreset.name)
            put("highContrastBorders", s.highContrastBorders)
            put("uiBlurStrengthDp", s.uiBlurStrengthDp)
            put("globalMotionStyle", s.globalMotionStyle.name)
            put("animateAudioWaveform", s.animateAudioWaveform)
            put("animateBottomNavIcons", s.animateBottomNavIcons)
            put("hapticFeedbackEnabled", s.hapticFeedbackEnabled)
            put("autoRotateToVideo", s.autoRotateToVideo)
            put("showSeekPreviewThumbnails", s.showSeekPreviewThumbnails)
            put("pauseOnExitVideo", s.pauseOnExitVideo)
            put("invertGestureSides", s.invertGestureSides)
            put("musicStartTab", s.musicStartTab.name)
            put("albumArtStyle", s.albumArtStyle.name)
            put("musicShowCodecBadge", s.musicShowCodecBadge)
            put("musicShowWaveBars", s.musicShowWaveBars)
            put("gaplessAudioPlayback", s.gaplessAudioPlayback)
            put("musicShowLyricsToggle", s.musicShowLyricsToggle)
            put("pauseOnHeadsetUnplug", s.pauseOnHeadsetUnplug)
            put("floatAudioOutput", s.floatAudioOutput)
            put("preferredAudioLanguage", s.preferredAudioLanguage.name)
            put("preferredSubtitleLanguage", s.preferredSubtitleLanguage.name)
            put("subtitleBoldText", s.subtitleBoldText)
            put("subtitleBottomMarginFraction", s.subtitleBottomMarginFraction.toDouble())
            put("bufferProfile", s.bufferProfile.name)
            put("frameRateMatching", s.frameRateMatching)
            put("hardwareTunneling", s.hardwareTunneling)
            put("tsNonIdrRecovery", s.tsNonIdrRecovery)
            put("excludedFolderNames", JSONArray(s.excludedFolderNames))
            put("minVideoDurationSec", s.minVideoDurationSec)
            put("minAudioDurationSec", s.minAudioDurationSec)
            put("rescanOnResume", s.rescanOnResume)
        }
        return json.toString(2)
    }

    fun decodeSettingsJson(raw: String, base: AppSettings): AppSettings? = runCatching {
        val j = JSONObject(raw)
        val bandsArr = j.optJSONArray("eqBandGainsMb")
        val bands = if (bandsArr != null && bandsArr.length() == 5) {
            List(5) { i -> bandsArr.optInt(i, 0) }
        } else base.eqBandGainsMb
        val customArr = j.optJSONArray("customEqBandGainsMb")
        val customBands = if (customArr != null && customArr.length() == 5) {
            List(5) { i -> customArr.optInt(i, 0) }
        } else base.customEqBandGainsMb

        val tabsArr = j.optJSONArray("bottomBarTabs")
        val tabs = if (tabsArr != null && tabsArr.length() > 0) {
            BottomBarConfig.sanitize(List(tabsArr.length()) { i -> tabsArr.optString(i) })
        } else base.bottomBarTabs

        val excludedArr = j.optJSONArray("excludedFolderNames")
        val excludedFolders = if (excludedArr != null) {
            List(excludedArr.length()) { i -> excludedArr.optString(i).trim() }.filter { it.isNotEmpty() }.distinct()
        } else base.excludedFolderNames

        base.copy(
            themeMode = enumOr(j.optString("themeMode"), base.themeMode),
            amoledBlack = j.optBoolean("amoledBlack", base.amoledBlack),
            colorPalette = enumOr(j.optString("colorPalette"), base.colorPalette),
            dynamicColor = j.optBoolean("dynamicColor", base.dynamicColor),
            material3Expressive = j.optBoolean("material3Expressive", base.material3Expressive),
            uiBlurEnabled = j.optBoolean("uiBlurEnabled", base.uiBlurEnabled),
            bottomBarTabs = tabs,
            performanceMode = enumOr(j.optString("performanceMode"), base.performanceMode),
            musicTabFirst = j.optBoolean("musicTabFirst", base.musicTabFirst),
            controlAnimationStyle = enumOr(j.optString("controlAnimationStyle"), base.controlAnimationStyle),
            longPressBoostSpeed = j.optDouble("longPressBoostSpeed", base.longPressBoostSpeed.toDouble()).toFloat().coerceIn(1.25f, 4f),
            showFrameStepButtons = j.optBoolean("showFrameStepButtons", base.showFrameStepButtons),
            showOsdCodecStrip = j.optBoolean("showOsdCodecStrip", base.showOsdCodecStrip),
            controlsAutoHideSec = j.optInt("controlsAutoHideSec", base.controlsAutoHideSec).coerceIn(2, 15),
            showClockAndBattery = j.optBoolean("showClockAndBattery", base.showClockAndBattery),
            showRemainingTime = j.optBoolean("showRemainingTime", base.showRemainingTime),
            gridView = j.optBoolean("gridView", base.gridView),
            showCodecBadges = j.optBoolean("showCodecBadges", base.showCodecBadges),
            keepScreenOn = j.optBoolean("keepScreenOn", base.keepScreenOn),
            decoderMode = enumOr(j.optString("decoderMode"), base.decoderMode),
            preferFfmpegAudio = j.optBoolean("preferFfmpegAudio", base.preferFfmpegAudio),
            decoderFallback = j.optBoolean("decoderFallback", base.decoderFallback),
            asyncCodecQueueing = j.optBoolean("asyncCodecQueueing", base.asyncCodecQueueing),
            fastKeyframeSeek = j.optBoolean("fastKeyframeSeek", base.fastKeyframeSeek),
            defaultAspectRatio = enumOr(j.optString("defaultAspectRatio"), base.defaultAspectRatio),
            resumePlayback = j.optBoolean("resumePlayback", base.resumePlayback),
            autoPlayNext = j.optBoolean("autoPlayNext", base.autoPlayNext),
            gestureControls = j.optBoolean("gestureControls", base.gestureControls),
            gestureBrightness = j.optBoolean("gestureBrightness", base.gestureBrightness),
            gestureVolume = j.optBoolean("gestureVolume", base.gestureVolume),
            gestureSeek = j.optBoolean("gestureSeek", base.gestureSeek),
            gesturePinchZoom = j.optBoolean("gesturePinchZoom", base.gesturePinchZoom),
            seekSwipeRangeSec = j.optInt("seekSwipeRangeSec", base.seekSwipeRangeSec).coerceIn(15, 240),
            maxVolumeBoostPercent = j.optInt("maxVolumeBoostPercent", base.maxVolumeBoostPercent).coerceIn(100, 200),
            doubleTapSeekSec = j.optInt("doubleTapSeekSec", base.doubleTapSeekSec).coerceIn(5, 60),
            defaultSpeed = j.optDouble("defaultSpeed", base.defaultSpeed.toDouble()).toFloat().coerceIn(0.25f, 4f),
            autoLoadSubtitles = j.optBoolean("autoLoadSubtitles", base.autoLoadSubtitles),
            subtitleFontSizeSp = j.optDouble("subtitleFontSizeSp", base.subtitleFontSizeSp.toDouble()).toFloat().coerceIn(12f, 32f),
            subtitleColorPreset = enumOr(j.optString("subtitleColorPreset"), base.subtitleColorPreset),
            subtitleBgOpacity = j.optDouble("subtitleBgOpacity", base.subtitleBgOpacity.toDouble()).toFloat().coerceIn(0f, 1f),
            subtitleEdgeStyle = enumOr(j.optString("subtitleEdgeStyle"), base.subtitleEdgeStyle),
            defaultSubtitleDelayMs = j.optLong("defaultSubtitleDelayMs", base.defaultSubtitleDelayMs).coerceIn(-10_000L, 10_000L),
            audioOffload = j.optBoolean("audioOffload", base.audioOffload),
            backgroundVideoAudio = j.optBoolean("backgroundVideoAudio", base.backgroundVideoAudio),
            skipSilence = j.optBoolean("skipSilence", base.skipSilence),
            defaultAudioDelayMs = j.optLong("defaultAudioDelayMs", base.defaultAudioDelayMs).coerceIn(-5_000L, 5_000L),
            loudnessBoostEnabled = j.optBoolean("loudnessBoostEnabled", base.loudnessBoostEnabled),
            loudnessBoostMb = j.optInt("loudnessBoostMb", base.loudnessBoostMb).coerceIn(0, 1200),
            eqEnabled = j.optBoolean("eqEnabled", base.eqEnabled),
            eqPreset = enumOr(j.optString("eqPreset"), base.eqPreset),
            eqBandGainsMb = bands,
            customEqBandGainsMb = customBands,
            bassBoostStrength = j.optInt("bassBoostStrength", base.bassBoostStrength).coerceIn(0, 1000),
            virtualizerStrength = j.optInt("virtualizerStrength", base.virtualizerStrength).coerceIn(0, 1000),
            vaultAutoLockOnExit = j.optBoolean("vaultAutoLockOnExit", base.vaultAutoLockOnExit),
            vaultFlagSecure = j.optBoolean("vaultFlagSecure", base.vaultFlagSecure),
            vaultBiometricEnabled = j.optBoolean("vaultBiometricEnabled", base.vaultBiometricEnabled),
            viewMode = enumOr(j.optString("viewMode"), base.viewMode),
            sortField = enumOr(j.optString("sortField"), base.sortField),
            sortAscending = j.optBoolean("sortAscending", base.sortAscending),
            fieldThumbnail = j.optBoolean("fieldThumbnail", base.fieldThumbnail),
            fieldLength = j.optBoolean("fieldLength", base.fieldLength),
            fieldExtension = j.optBoolean("fieldExtension", base.fieldExtension),
            fieldPlayedTime = j.optBoolean("fieldPlayedTime", base.fieldPlayedTime),
            fieldResolution = j.optBoolean("fieldResolution", base.fieldResolution),
            fieldFrameRate = j.optBoolean("fieldFrameRate", base.fieldFrameRate),
            fieldPath = j.optBoolean("fieldPath", base.fieldPath),
            fieldSize = j.optBoolean("fieldSize", base.fieldSize),
            fieldDate = j.optBoolean("fieldDate", base.fieldDate),
            displayLengthOverThumbnail = j.optBoolean("displayLengthOverThumbnail", base.displayLengthOverThumbnail),
            showHiddenFilesAndFolders = j.optBoolean("showHiddenFilesAndFolders", base.showHiddenFilesAndFolders),
            recognizeNoMedia = j.optBoolean("recognizeNoMedia", base.recognizeNoMedia),
            autoScanOnLaunch = j.optBoolean("autoScanOnLaunch", base.autoScanOnLaunch),
            startTabRoute = j.optString("startTabRoute", base.startTabRoute).takeIf { it in BottomBarConfig.ALL_TABS } ?: base.startTabRoute,
            gridColumns = j.optInt("gridColumns", base.gridColumns).coerceIn(2, 4),
            compactLibraryCards = j.optBoolean("compactLibraryCards", base.compactLibraryCards),
            showMiniPlayerOnHome = j.optBoolean("showMiniPlayerOnHome", base.showMiniPlayerOnHome),
            cornerRadiusPreset = enumOr(j.optString("cornerRadiusPreset"), base.cornerRadiusPreset),
            fontScalePreset = enumOr(j.optString("fontScalePreset"), base.fontScalePreset),
            highContrastBorders = j.optBoolean("highContrastBorders", base.highContrastBorders),
            uiBlurStrengthDp = j.optInt("uiBlurStrengthDp", base.uiBlurStrengthDp).coerceIn(8, 32),
            globalMotionStyle = enumOr(j.optString("globalMotionStyle"), base.globalMotionStyle),
            animateAudioWaveform = j.optBoolean("animateAudioWaveform", base.animateAudioWaveform),
            animateBottomNavIcons = j.optBoolean("animateBottomNavIcons", base.animateBottomNavIcons),
            hapticFeedbackEnabled = j.optBoolean("hapticFeedbackEnabled", base.hapticFeedbackEnabled),
            autoRotateToVideo = j.optBoolean("autoRotateToVideo", base.autoRotateToVideo),
            showSeekPreviewThumbnails = j.optBoolean("showSeekPreviewThumbnails", base.showSeekPreviewThumbnails),
            pauseOnExitVideo = j.optBoolean("pauseOnExitVideo", base.pauseOnExitVideo),
            invertGestureSides = j.optBoolean("invertGestureSides", base.invertGestureSides),
            musicStartTab = enumOr(j.optString("musicStartTab"), base.musicStartTab),
            albumArtStyle = enumOr(j.optString("albumArtStyle"), base.albumArtStyle),
            musicShowCodecBadge = j.optBoolean("musicShowCodecBadge", base.musicShowCodecBadge),
            musicShowWaveBars = j.optBoolean("musicShowWaveBars", base.musicShowWaveBars),
            gaplessAudioPlayback = j.optBoolean("gaplessAudioPlayback", base.gaplessAudioPlayback),
            musicShowLyricsToggle = j.optBoolean("musicShowLyricsToggle", base.musicShowLyricsToggle),
            pauseOnHeadsetUnplug = j.optBoolean("pauseOnHeadsetUnplug", base.pauseOnHeadsetUnplug),
            floatAudioOutput = j.optBoolean("floatAudioOutput", base.floatAudioOutput),
            preferredAudioLanguage = enumOr(j.optString("preferredAudioLanguage"), base.preferredAudioLanguage),
            preferredSubtitleLanguage = enumOr(j.optString("preferredSubtitleLanguage"), base.preferredSubtitleLanguage),
            subtitleBoldText = j.optBoolean("subtitleBoldText", base.subtitleBoldText),
            subtitleBottomMarginFraction = j.optDouble("subtitleBottomMarginFraction", base.subtitleBottomMarginFraction.toDouble()).toFloat().coerceIn(0.04f, 0.28f),
            bufferProfile = enumOr(j.optString("bufferProfile"), base.bufferProfile),
            frameRateMatching = j.optBoolean("frameRateMatching", base.frameRateMatching),
            hardwareTunneling = j.optBoolean("hardwareTunneling", base.hardwareTunneling),
            tsNonIdrRecovery = j.optBoolean("tsNonIdrRecovery", base.tsNonIdrRecovery),
            excludedFolderNames = excludedFolders,
            minVideoDurationSec = j.optInt("minVideoDurationSec", base.minVideoDurationSec).coerceIn(0, 600),
            minAudioDurationSec = j.optInt("minAudioDurationSec", base.minAudioDurationSec).coerceIn(0, 600),
            rescanOnResume = j.optBoolean("rescanOnResume", base.rescanOnResume),
        )
    }.getOrNull()

    suspend fun exportToUri(context: Context, uri: Uri, s: AppSettings): Boolean =
        withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use {
                    it.write(encodeSettingsJson(s))
                } ?: return@runCatching false
                true
            }.getOrDefault(false)
        }

    suspend fun importFromUri(context: Context, uri: Uri, base: AppSettings): AppSettings? =
        withContext(Dispatchers.IO) {
            runCatching {
                val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: return@runCatching null
                decodeSettingsJson(raw, base)
            }.getOrNull()
        }

    private inline fun <reified T : Enum<T>> enumOr(raw: String?, default: T): T {
        if (raw.isNullOrBlank()) return default
        return runCatching { enumValueOf<T>(raw) }.getOrDefault(default)
    }
}
