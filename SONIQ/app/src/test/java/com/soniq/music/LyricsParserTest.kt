package com.soniq.music

import com.soniq.music.data.local.LyricsParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LyricsParserTest {

    @Test
    fun parseLrc_parsesAndSortsTimestamps() {
        val raw = """
            [00:15.50]Second line
            [00:05.00]First line
            [01:02.250]Third line
        """.trimIndent()

        val parsed = LyricsParser.parseLrc(raw)
        assertEquals(3, parsed.size)
        assertEquals(5_000L, parsed[0].timestampMs)
        assertEquals("First line", parsed[0].text)
        assertEquals(15_500L, parsed[1].timestampMs)
        assertEquals(62_250L, parsed[2].timestampMs)
    }

    @Test
    fun findActiveLineIndex_returnsExpectedLine() {
        val lines = LyricsParser.parseLrc(
            """
            [00:05.00]Intro
            [00:12.00]Verse
            [00:25.00]Chorus
            """.trimIndent()
        )
        assertEquals(0, LyricsParser.findActiveLineIndex(lines, 1_000L))
        assertEquals(1, LyricsParser.findActiveLineIndex(lines, 14_000L))
        assertEquals(2, LyricsParser.findActiveLineIndex(lines, 30_000L))
    }

    @Test
    fun parseLrc_plainTextReturnsEmptyList() {
        assertTrue(LyricsParser.parseLrc("Just plain lyric text\nSecond line").isEmpty())
    }
}
