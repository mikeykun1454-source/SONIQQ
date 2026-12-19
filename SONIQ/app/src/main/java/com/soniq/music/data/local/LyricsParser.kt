package com.soniq.music.data.local

import com.soniq.music.domain.model.LyricLine

object LyricsParser {

    private val lrcLineRegex = Regex("""\[(\d{1,2}):(\d{2})(?:[.:](\d{1,3}))?](.*)""")

    fun parseLrc(rawText: String): List<LyricLine> {
        val lines = mutableListOf<LyricLine>()
        rawText.lineSequence().forEach { line ->
            val trimmed = line.trim()
            if (trimmed.isEmpty()) return@forEach
            val matches = lrcLineRegex.findAll(trimmed).toList()
            if (matches.isEmpty()) return@forEach

            val lastMatch = matches.last()
            val lyricText = lastMatch.groupValues[4].trim()
            matches.forEach { match ->
                val minutes = match.groupValues[1].toLongOrNull() ?: return@forEach
                val seconds = match.groupValues[2].toLongOrNull() ?: return@forEach
                val fractionStr = match.groupValues[3]
                val fractionMs = when (fractionStr.length) {
                    1 -> (fractionStr.toLongOrNull() ?: 0L) * 100L
                    2 -> (fractionStr.toLongOrNull() ?: 0L) * 10L
                    3 -> fractionStr.toLongOrNull() ?: 0L
                    else -> 0L
                }
                val timestampMs = (minutes * 60_000L) + (seconds * 1_000L) + fractionMs
                lines.add(LyricLine(timestampMs = timestampMs, text = lyricText))
            }
        }
        return lines.sortedBy { it.timestampMs }
    }

    fun findActiveLineIndex(lines: List<LyricLine>, positionMs: Long): Int {
        if (lines.isEmpty()) return -1
        var active = 0
        for (i in lines.indices) {
            if (lines[i].timestampMs <= positionMs) {
                active = i
            } else {
                break
            }
        }
        return active
    }
}
