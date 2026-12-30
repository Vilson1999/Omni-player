package com.example

import com.example.data.AlbumArtStyle
import com.example.data.AppSettings
import com.example.data.BottomBarConfig
import com.example.data.BufferProfile
import com.example.data.ColorPalettePreset
import com.example.data.CornerRadiusPreset
import com.example.data.DecoderMode
import com.example.data.EqPreset
import com.example.data.FontScalePreset
import com.example.data.GlobalMotionStyle
import com.example.data.LibraryViewMode
import com.example.data.MediaSortField
import com.example.data.MusicStartTab
import com.example.data.PreferredLanguage
import com.example.data.SettingsBackupHelper
import com.example.data.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SettingsBackupHelperTest {

    @Test
    fun `round trip preserves preferences and excludes pin secrets`() {
        val original = AppSettings(
            themeMode = ThemeMode.LIGHT,
            colorPalette = ColorPalettePreset.EMERALD,
            material3Expressive = true,
            uiBlurEnabled = true,
            uiBlurStrengthDp = 28,
            cornerRadiusPreset = CornerRadiusPreset.PILL,
            fontScalePreset = FontScalePreset.LARGE,
            highContrastBorders = true,
            globalMotionStyle = GlobalMotionStyle.SNAPPY,
            animateAudioWaveform = false,
            animateBottomNavIcons = false,
            startTabRoute = BottomBarConfig.TAB_AUDIO,
            gridColumns = 3,
            compactLibraryCards = true,
            showMiniPlayerOnHome = false,
            musicStartTab = MusicStartTab.ALBUMS,
            albumArtStyle = AlbumArtStyle.VINYL,
            musicShowWaveBars = false,
            gaplessAudioPlayback = false,
            bufferProfile = BufferProfile.ULTRA_4K,
            floatAudioOutput = false,
            frameRateMatching = true,
            hardwareTunneling = true,
            tsNonIdrRecovery = false,
            preferredAudioLanguage = PreferredLanguage.JA,
            preferredSubtitleLanguage = PreferredLanguage.EN,
            subtitleBoldText = true,
            subtitleBottomMarginFraction = 0.14f,
            excludedFolderNames = listOf("WhatsApp Video", "Telegram"),
            minVideoDurationSec = 10,
            minAudioDurationSec = 30,
            rescanOnResume = true,
            bottomBarTabs = listOf(BottomBarConfig.TAB_AUDIO, BottomBarConfig.TAB_VIDEOS),
            decoderMode = DecoderMode.SW,
            maxVolumeBoostPercent = 180,
            defaultAudioDelayMs = -150L,
            eqEnabled = true,
            eqPreset = EqPreset.CUSTOM,
            eqBandGainsMb = listOf(100, 200, -50, 150, 300),
            customEqBandGainsMb = listOf(100, 200, -50, 150, 300),
            vaultBiometricEnabled = true,
            viewMode = LibraryViewMode.ALL_FOLDERS,
            sortField = MediaSortField.DATE,
            sortAscending = false,
            showHiddenFilesAndFolders = false,
            recognizeNoMedia = true,
            autoScanOnLaunch = false,
        )
        val json = SettingsBackupHelper.encodeSettingsJson(original)
        assertFalse(json.contains("pinHash"))
        assertFalse(json.contains("pinSalt"))

        val restored = SettingsBackupHelper.decodeSettingsJson(json, AppSettings())
        requireNotNull(restored)
        assertEquals(ThemeMode.LIGHT, restored.themeMode)
        assertEquals(ColorPalettePreset.EMERALD, restored.colorPalette)
        assertTrue(restored.material3Expressive)
        assertTrue(restored.uiBlurEnabled)
        assertEquals(28, restored.uiBlurStrengthDp)
        assertEquals(CornerRadiusPreset.PILL, restored.cornerRadiusPreset)
        assertEquals(FontScalePreset.LARGE, restored.fontScalePreset)
        assertTrue(restored.highContrastBorders)
        assertEquals(GlobalMotionStyle.SNAPPY, restored.globalMotionStyle)
        assertFalse(restored.animateAudioWaveform)
        assertFalse(restored.animateBottomNavIcons)
        assertEquals(BottomBarConfig.TAB_AUDIO, restored.startTabRoute)
        assertEquals(3, restored.gridColumns)
        assertTrue(restored.compactLibraryCards)
        assertFalse(restored.showMiniPlayerOnHome)
        assertEquals(MusicStartTab.ALBUMS, restored.musicStartTab)
        assertEquals(AlbumArtStyle.VINYL, restored.albumArtStyle)
        assertFalse(restored.musicShowWaveBars)
        assertFalse(restored.gaplessAudioPlayback)
        assertEquals(BufferProfile.ULTRA_4K, restored.bufferProfile)
        assertFalse(restored.floatAudioOutput)
        assertTrue(restored.frameRateMatching)
        assertTrue(restored.hardwareTunneling)
        assertFalse(restored.tsNonIdrRecovery)
        assertEquals(PreferredLanguage.JA, restored.preferredAudioLanguage)
        assertEquals(PreferredLanguage.EN, restored.preferredSubtitleLanguage)
        assertTrue(restored.subtitleBoldText)
        assertEquals(0.14f, restored.subtitleBottomMarginFraction, 0.001f)
        assertEquals(listOf("WhatsApp Video", "Telegram"), restored.excludedFolderNames)
        assertEquals(10, restored.minVideoDurationSec)
        assertEquals(30, restored.minAudioDurationSec)
        assertTrue(restored.rescanOnResume)
        assertEquals(listOf(BottomBarConfig.TAB_AUDIO, BottomBarConfig.TAB_VIDEOS), restored.bottomBarTabs)
        assertEquals(DecoderMode.SW, restored.decoderMode)
        assertEquals(180, restored.maxVolumeBoostPercent)
        assertEquals(-150L, restored.defaultAudioDelayMs)
        assertEquals(listOf(100, 200, -50, 150, 300), restored.customEqBandGainsMb)
        assertTrue(restored.vaultBiometricEnabled)
        assertEquals(LibraryViewMode.ALL_FOLDERS, restored.viewMode)
        assertEquals(MediaSortField.DATE, restored.sortField)
        assertFalse(restored.sortAscending)
        assertFalse(restored.showHiddenFilesAndFolders)
        assertTrue(restored.recognizeNoMedia)
        assertFalse(restored.autoScanOnLaunch)
    }

    @Test
    fun `corrupt json returns null safely`() {
        assertNull(SettingsBackupHelper.decodeSettingsJson("{not valid json", AppSettings()))
    }
}
