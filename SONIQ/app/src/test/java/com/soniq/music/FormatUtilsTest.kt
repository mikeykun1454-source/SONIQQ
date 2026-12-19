package com.soniq.music

import com.soniq.music.core.util.FormatUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FormatUtilsTest {

    @Test
    fun formatDuration_formatsMinutesAndSeconds() {
        assertEquals("0:00", FormatUtils.formatDuration(0L))
        assertEquals("0:09", FormatUtils.formatDuration(9_000L))
        assertEquals("3:45", FormatUtils.formatDuration(225_000L))
        assertEquals("1:02:03", FormatUtils.formatDuration(3_723_000L))
    }

    @Test
    fun formatRemainingTime_clampsNegativeValues() {
        assertEquals("-1:30", FormatUtils.formatRemainingTime(60_000L, 150_000L))
        assertEquals("-0:00", FormatUtils.formatRemainingTime(200_000L, 150_000L))
    }

    @Test
    fun formatFileSize_formatsHumanUnits() {
        assertEquals("0 B", FormatUtils.formatFileSize(0L))
        assertEquals("512 B", FormatUtils.formatFileSize(512L))
        assertEquals("2 KB", FormatUtils.formatFileSize(2048L))
        assertEquals("5.0 MB", FormatUtils.formatFileSize(5L * 1024L * 1024L))
    }

    @Test
    fun isValidHttpsUrlString_enforcesHttpsOnly() {
        assertTrue(FormatUtils.isValidHttpsUrlString("https://example.com/audio.mp3"))
        assertFalse(FormatUtils.isValidHttpsUrlString("http://example.com/audio.mp3"))
        assertFalse(FormatUtils.isValidHttpsUrlString("ftp://example.com/audio.mp3"))
        assertFalse(FormatUtils.isValidHttpsUrlString("not a url"))
        assertFalse(FormatUtils.isValidHttpsUrlString(""))
    }

    @Test
    fun greetingForHour_supportsEnglishAndBengali() {
        assertEquals("Good morning", FormatUtils.greetingForHour(8, false))
        assertEquals("সুপ্রভাত", FormatUtils.greetingForHour(8, true))
        assertEquals("Good evening", FormatUtils.greetingForHour(18, false))
        assertEquals("শুভ সন্ধ্যা", FormatUtils.greetingForHour(18, true))
    }
}
