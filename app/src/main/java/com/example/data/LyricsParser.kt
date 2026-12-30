package com.example.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class LyricLine(
    val timestampMs: Long,
    val text: String,
)

/**
 * Parses synced .lrc, .srt, and .vtt lyrics files for real-time audio player sync.
 */
object LyricsParser {
    private val lrcRegex = Regex("""\[(\d{1,2}):(\d{2})(?:[.:](\d{1,3}))?](.*)""")
    private val srtTimeRegex = Regex("""(\d{2}):(\d{2}):(\d{2})[,.](\d{3})\s*-->""")
    private val vttTimeRegex = Regex("""(?:(\d{2}):)?(\d{2}):(\d{2})\.(\d{3})\s*-->""")

    suspend fun loadFromUri(context: Context, uri: Uri): List<LyricLine> = withContext(Dispatchers.IO) {
        val raw = runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
        }.getOrDefault("")
        if (raw.isBlank()) return@withContext emptyList()
        parse(raw)
    }

    fun parse(content: String): List<LyricLine> {
        val lines = content.lines()
        val lrcResults = mutableListOf<LyricLine>()
        for (line in lines) {
            val match = lrcRegex.find(line)
            if (match != null) {
                val min = match.groupValues[1].toLongOrNull() ?: 0L
                val sec = match.groupValues[2].toLongOrNull() ?: 0L
                val fracRaw = match.groupValues[3]
                val ms = when (fracRaw.length) {
                    1 -> (fracRaw.toLongOrNull() ?: 0L) * 100L
                    2 -> (fracRaw.toLongOrNull() ?: 0L) * 10L
                    3 -> fracRaw.toLongOrNull() ?: 0L
                    else -> 0L
                }
                val text = match.groupValues[4].trim()
                if (text.isNotBlank()) {
                    lrcResults.add(LyricLine(min * 60_000L + sec * 1_000L + ms, text))
                }
            }
        }
        if (lrcResults.isNotEmpty()) return lrcResults.sortedBy { it.timestampMs }

        // Fallback: parse SRT / VTT cues
        val cueResults = mutableListOf<LyricLine>()
        var currentTs: Long? = null
        val textBuffer = StringBuilder()

        fun flush() {
            val ts = currentTs
            val txt = textBuffer.toString().replace(Regex("<[^>]+>"), "").trim()
            if (ts != null && txt.isNotBlank()) {
                cueResults.add(LyricLine(ts, txt))
            }
            currentTs = null
            textBuffer.clear()
        }

        for (line in lines) {
            val trimmed = line.trim()
            if (trimmed.isEmpty()) {
                flush()
                continue
            }
            val srtMatch = srtTimeRegex.find(trimmed)
            val vttMatch = if (srtMatch == null) vttTimeRegex.find(trimmed) else null
            if (srtMatch != null) {
                flush()
                val h = srtMatch.groupValues[1].toLongOrNull() ?: 0L
                val m = srtMatch.groupValues[2].toLongOrNull() ?: 0L
                val s = srtMatch.groupValues[3].toLongOrNull() ?: 0L
                val ms = srtMatch.groupValues[4].toLongOrNull() ?: 0L
                currentTs = h * 3_600_000L + m * 60_000L + s * 1_000L + ms
            } else if (vttMatch != null) {
                flush()
                val h = vttMatch.groupValues[1].toLongOrNull() ?: 0L
                val m = vttMatch.groupValues[2].toLongOrNull() ?: 0L
                val s = vttMatch.groupValues[3].toLongOrNull() ?: 0L
                val ms = vttMatch.groupValues[4].toLongOrNull() ?: 0L
                currentTs = h * 3_600_000L + m * 60_000L + s * 1_000L + ms
            } else if (currentTs != null && !trimmed.all(Char::isDigit)) {
                if (textBuffer.isNotEmpty()) textBuffer.append(' ')
                textBuffer.append(trimmed)
            }
        }
        flush()
        return cueResults.sortedBy { it.timestampMs }
    }
}
