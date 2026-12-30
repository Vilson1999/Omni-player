package com.example

import com.example.data.LyricsParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LyricsParserTest {

    @Test
    fun `parses synced lrc timestamps in order`() {
        val raw = """
            [00:12.50]Second line
            [00:05.10]First line
            [01:02.000]Third line
        """.trimIndent()
        val parsed = LyricsParser.parse(raw)
        assertEquals(3, parsed.size)
        assertEquals(5_100L, parsed[0].timestampMs)
        assertEquals("First line", parsed[0].text)
        assertEquals(12_500L, parsed[1].timestampMs)
        assertEquals(62_000L, parsed[2].timestampMs)
    }

    @Test
    fun `parses srt cues and strips html tags`() {
        val raw = """
            1
            00:00:03,250 --> 00:00:06,000
            <i>Hello</i> world

            2
            00:00:10,000 --> 00:00:12,500
            Next cue
        """.trimIndent()
        val parsed = LyricsParser.parse(raw)
        assertEquals(2, parsed.size)
        assertEquals(3_250L, parsed[0].timestampMs)
        assertEquals("Hello world", parsed[0].text)
        assertEquals(10_000L, parsed[1].timestampMs)
    }

    @Test
    fun `blank input returns empty list`() {
        assertTrue(LyricsParser.parse("   ").isEmpty())
    }
}
