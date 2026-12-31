package com.example

import com.example.data.PrivateNameHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files
import kotlin.random.Random

class PrivateNameHelperTest {

    @Test
    fun generatedNameMatchesDotPrivatePlusSixLowercaseLetters() {
        val rng = Random(42)
        repeat(50) {
            val name = PrivateNameHelper.generateHiddenName(rng)
            assertTrue("Expected .private + 6 lowercase letters, got '$name'", name.matches(Regex("^\\.private[a-z]{6}$")))
            assertTrue(PrivateNameHelper.isPrivateHiddenName(name))
        }
    }

    @Test
    fun isPrivateHiddenNameRejectsInvalidNames() {
        assertFalse(PrivateNameHelper.isPrivateHiddenName("gobo.mp4"))
        assertFalse(PrivateNameHelper.isPrivateHiddenName(".private"))
        assertFalse(PrivateNameHelper.isPrivateHiddenName(".privateabcde"))
        assertFalse(PrivateNameHelper.isPrivateHiddenName(".privateabcdefg"))
        assertFalse(PrivateNameHelper.isPrivateHiddenName(".privateabc123"))
        assertFalse(PrivateNameHelper.isPrivateHiddenName(".privateABCdef"))
        assertFalse(PrivateNameHelper.isPrivateHiddenName(".privateabcdef.mp4"))
    }

    @Test
    fun generateUniqueHiddenFileStaysInSameDirectory() {
        val tempDir = Files.createTempDirectory("vortex_private_test").toFile()
        try {
            val hiddenFile = PrivateNameHelper.generateUniqueHiddenFile(tempDir, Random(7))
            assertEquals(tempDir.absolutePath, hiddenFile.parentFile?.absolutePath)
            assertTrue(PrivateNameHelper.isPrivateHiddenName(hiddenFile.name))
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun buildOriginalFileNamePrefersStoredOriginalName() {
        assertEquals(
            "gobo_final.mp4",
            PrivateNameHelper.buildOriginalFileName("gobo final", "mp4", "gobo_final.mp4"),
        )
        assertEquals(
            "gobo.mp4",
            PrivateNameHelper.buildOriginalFileName("gobo", "mp4", null),
        )
        assertEquals(
            "gobo.mp4",
            PrivateNameHelper.buildOriginalFileName("gobo.mp4", "mp4", null),
        )
        assertEquals(
            "gobo.mp4",
            PrivateNameHelper.buildOriginalFileName("gobo", "mp4", ".privateabcdef"),
        )
    }

    @Test
    fun resolveUniqueRestoreFileAvoidsOverwritingExistingFile() {
        val tempDir = Files.createTempDirectory("vortex_restore_test").toFile()
        try {
            File(tempDir, "gobo.mp4").writeText("existing")
            val restored = PrivateNameHelper.resolveUniqueRestoreFile(tempDir, "gobo.mp4")
            assertEquals("gobo (1).mp4", restored.name)
            assertEquals(tempDir.absolutePath, restored.parentFile?.absolutePath)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun resolvePathFromDocumentUriDecodesPrimaryPathsAndPreservesPlus() {
        val uri = "content://com.android.externalstorage.documents/document/primary%3AMovies%2Fgobo%2B1%20clip.mp4"
        val resolved = PrivateNameHelper.resolvePathFromDocumentUri(uri, "/storage/emulated/0")
        assertEquals("/storage/emulated/0/Movies/gobo+1 clip.mp4", resolved)

        val nonPrimary = "content://com.android.externalstorage.documents/document/1234-5678%3AMovies%2Fgobo.mp4"
        assertNull(PrivateNameHelper.resolvePathFromDocumentUri(nonPrimary, "/storage/emulated/0"))
    }
}
