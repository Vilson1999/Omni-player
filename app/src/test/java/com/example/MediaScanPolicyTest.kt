package com.example

import com.example.data.MediaKind
import com.example.data.MediaScanPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaScanPolicyTest {

    @Test
    fun `inferKindFromExtension maps video and audio correctly`() {
        assertEquals(MediaKind.VIDEO, MediaScanPolicy.inferKindFromExtension("mp4"))
        assertEquals(MediaKind.VIDEO, MediaScanPolicy.inferKindFromExtension(".MKV"))
        assertEquals(MediaKind.VIDEO, MediaScanPolicy.inferKindFromExtension("webm"))
        assertEquals(MediaKind.AUDIO, MediaScanPolicy.inferKindFromExtension("mp3"))
        assertEquals(MediaKind.AUDIO, MediaScanPolicy.inferKindFromExtension(".FLAC"))
        assertEquals(MediaKind.AUDIO, MediaScanPolicy.inferKindFromExtension("opus"))
        assertNull(MediaScanPolicy.inferKindFromExtension("txt"))
        assertNull(MediaScanPolicy.inferKindFromExtension("nomedia"))
    }

    @Test
    fun `isHiddenName handles dotfiles safely`() {
        assertTrue(MediaScanPolicy.isHiddenName(".hidden"))
        assertTrue(MediaScanPolicy.isHiddenName(".secret_videos"))
        assertFalse(MediaScanPolicy.isHiddenName("."))
        assertFalse(MediaScanPolicy.isHiddenName(".."))
        assertFalse(MediaScanPolicy.isHiddenName("Camera"))
    }

    @Test
    fun `shouldSkipDirectory respects showHidden and recognizeNoMedia`() {
        assertTrue(
            MediaScanPolicy.shouldSkipDirectory(
                dirName = ".hidden",
                containsNoMediaFile = false,
                showHidden = false,
                recognizeNoMedia = false,
            ),
        )
        assertFalse(
            MediaScanPolicy.shouldSkipDirectory(
                dirName = ".hidden",
                containsNoMediaFile = false,
                showHidden = true,
                recognizeNoMedia = false,
            ),
        )
        assertTrue(
            MediaScanPolicy.shouldSkipDirectory(
                dirName = "PrivateClips",
                containsNoMediaFile = true,
                showHidden = true,
                recognizeNoMedia = true,
            ),
        )
        assertFalse(
            MediaScanPolicy.shouldSkipDirectory(
                dirName = "PrivateClips",
                containsNoMediaFile = true,
                showHidden = true,
                recognizeNoMedia = false,
            ),
        )
    }

    @Test
    fun `isHiddenPath detects hidden ancestor folder`() {
        assertTrue(MediaScanPolicy.isHiddenPath("/storage/emulated/0/.secret/movie.mp4"))
        assertFalse(MediaScanPolicy.isHiddenPath("/storage/emulated/0/Movies/movie.mp4"))
    }
}
