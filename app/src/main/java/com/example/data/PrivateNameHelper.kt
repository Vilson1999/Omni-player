package com.example.data

import android.os.Environment
import java.io.File
import java.nio.charset.StandardCharsets
import kotlin.random.Random

/**
 * Generates and recognizes in-place Private Space hidden filenames using the
 * format `.private` followed by 6 random lowercase ASCII letters (no extension).
 */
object PrivateNameHelper {
    const val PREFIX = ".private"
    const val RANDOM_LENGTH = 6
    private const val ALPHABET = "abcdefghijklmnopqrstuvwxyz"
    private const val EXTERNAL_STORAGE_AUTHORITY = "com.android.externalstorage.documents"

    fun generateHiddenName(random: Random = Random.Default): String {
        val suffix = buildString(RANDOM_LENGTH) {
            repeat(RANDOM_LENGTH) {
                append(ALPHABET[random.nextInt(ALPHABET.length)])
            }
        }
        return PREFIX + suffix
    }

    fun isPrivateHiddenName(name: String): Boolean {
        if (!name.startsWith(PREFIX) || name.length != PREFIX.length + RANDOM_LENGTH) {
            return false
        }
        return name.substring(PREFIX.length).all { it in 'a'..'z' }
    }

    fun generateUniqueHiddenFile(parentDir: File, random: Random = Random.Default): File {
        repeat(64) {
            val candidate = File(parentDir, generateHiddenName(random))
            if (!candidate.exists()) return candidate
        }
        return File(parentDir, generateHiddenName(Random(System.nanoTime())))
    }

    fun buildOriginalFileName(
        title: String,
        ext: String,
        storedOriginalName: String? = null,
    ): String {
        val stored = storedOriginalName?.trim().orEmpty()
        if (stored.isNotBlank() && !isPrivateHiddenName(stored)) {
            return sanitizeFileName(stored)
        }
        val cleanTitle = sanitizeFileName(title).ifBlank { "media" }
        val cleanExt = ext.trim().trimStart('.')
        return when {
            cleanExt.isBlank() -> cleanTitle
            cleanTitle.endsWith(".$cleanExt", ignoreCase = true) -> cleanTitle
            else -> "$cleanTitle.$cleanExt"
        }
    }

    fun resolveUniqueRestoreFile(parentDir: File, originalFileName: String): File {
        val safeName = sanitizeFileName(originalFileName).ifBlank { "restored_media" }
        val first = File(parentDir, safeName)
        if (!first.exists()) return first

        val dotIdx = safeName.lastIndexOf('.')
        val base = if (dotIdx > 0) safeName.substring(0, dotIdx) else safeName
        val ext = if (dotIdx > 0) safeName.substring(dotIdx) else ""
        var index = 1
        while (index < 10_000) {
            val candidate = File(parentDir, "$base ($index)$ext")
            if (!candidate.exists()) return candidate
            index++
        }
        return File(parentDir, "${base}_${System.currentTimeMillis()}$ext")
    }

    /**
     * Resolves a primary external storage SAF document URI to its real filesystem path.
     * Example: `content://com.android.externalstorage.documents/document/primary%3AMovies%2Fgobo.mp4`
     * -> `/storage/emulated/0/Movies/gobo.mp4`.
     */
    fun resolvePathFromDocumentUri(
        uriString: String,
        externalStorageRoot: String = runCatching { Environment.getExternalStorageDirectory().absolutePath }
            .getOrDefault("/storage/emulated/0"),
    ): String? {
        val authority = runCatching {
            val withoutScheme = uriString.removePrefix("content://")
            withoutScheme.substringBefore('/')
        }.getOrNull() ?: return null
        if (!authority.equals(EXTERNAL_STORAGE_AUTHORITY, ignoreCase = true)) return null

        val marker = "/document/"
        val idx = uriString.indexOf(marker)
        if (idx < 0) return null
        val encodedDocId = uriString.substring(idx + marker.length).substringBefore('?')
        val docId = percentDecode(encodedDocId)
        if (!docId.startsWith("primary:", ignoreCase = true)) return null

        val relative = docId.substringAfter(':').trimStart('/')
        if (relative.isBlank()) return null
        return File(externalStorageRoot, relative).absolutePath
    }

    private fun percentDecode(encoded: String): String {
        val bytes = java.io.ByteArrayOutputStream(encoded.length)
        var i = 0
        while (i < encoded.length) {
            val c = encoded[i]
            if (c == '%' && i + 2 < encoded.length) {
                val hex = encoded.substring(i + 1, i + 3).toIntOrNull(16)
                if (hex != null) {
                    bytes.write(hex)
                    i += 3
                    continue
                }
            }
            bytes.write(c.code)
            i++
        }
        return String(bytes.toByteArray(), StandardCharsets.UTF_8)
    }

    private fun sanitizeFileName(raw: String): String {
        return raw.replace('/', '_').replace('\\', '_').trim()
    }
}
