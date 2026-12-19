package com.soniq.music.core.util

import android.net.Uri
import java.util.Locale
import java.util.concurrent.TimeUnit

object FormatUtils {

    fun formatDuration(durationMs: Long): String {
        val safeMs = durationMs.coerceAtLeast(0L)
        val hours = TimeUnit.MILLISECONDS.toHours(safeMs)
        val minutes = TimeUnit.MILLISECONDS.toMinutes(safeMs) % 60
        val seconds = TimeUnit.MILLISECONDS.toSeconds(safeMs) % 60
        return if (hours > 0) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%d:%02d", minutes, seconds)
        }
    }

    fun formatRemainingTime(positionMs: Long, durationMs: Long): String {
        val remaining = (durationMs - positionMs).coerceAtLeast(0L)
        return "-${formatDuration(remaining)}"
    }

    fun formatFileSize(bytes: Long): String {
        if (bytes <= 0L) return "0 B"
        val kb = 1024.0
        val mb = kb * 1024.0
        val gb = mb * 1024.0
        return when {
            bytes >= gb -> String.format(Locale.US, "%.2f GB", bytes / gb)
            bytes >= mb -> String.format(Locale.US, "%.1f MB", bytes / mb)
            bytes >= kb -> String.format(Locale.US, "%.0f KB", bytes / kb)
            else -> "$bytes B"
        }
    }

    fun formatBitrate(bps: Int): String {
        if (bps <= 0) return "Unknown"
        return "${bps / 1000} kbps"
    }

    fun formatSampleRate(hz: Int): String {
        if (hz <= 0) return "Unknown"
        return String.format(Locale.US, "%.1f kHz", hz / 1000.0)
    }

    fun isValidHttpsUrl(rawUrl: String): Boolean {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty() || trimmed.length > 2048) return false
        return try {
            val uri = Uri.parse(trimmed)
            uri.scheme.equals("https", ignoreCase = true) && !uri.host.isNullOrBlank()
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Pure-JVM URL validator suitable for unit tests without Android Uri mocking.
     */
    fun isValidHttpsUrlString(rawUrl: String): Boolean {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty() || trimmed.length > 2048) return false
        return try {
            val url = java.net.URI(trimmed)
            url.scheme?.equals("https", ignoreCase = true) == true &&
                !url.host.isNullOrBlank() &&
                !trimmed.contains(" ")
        } catch (_: Exception) {
            false
        }
    }

    fun greetingForHour(hourOfDay: Int, isBengali: Boolean): String = if (isBengali) {
        when (hourOfDay) {
            in 5..11 -> "সুপ্রভাত"
            in 12..16 -> "শুভ অপরাহ্ণ"
            in 17..20 -> "শুভ সন্ধ্যা"
            else -> "শুভ রাত্রি"
        }
    } else {
        when (hourOfDay) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            in 17..20 -> "Good evening"
            else -> "Good night"
        }
    }

    fun normalizeSortKey(input: String): String {
        val cleaned = input.trim()
            .removePrefix("The ")
            .removePrefix("the ")
            .removePrefix("A ")
            .removePrefix("a ")
            .removePrefix("An ")
            .removePrefix("an ")
        return cleaned.ifEmpty { "#" }.uppercase(Locale.US)
    }
}
