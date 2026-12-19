package com.soniq.music.domain.model

import kotlinx.serialization.Serializable

enum class RepeatMode {
    OFF,
    ALL,
    ONE
}

data class SleepTimerState(
    val isActive: Boolean = false,
    val remainingMs: Long = 0L,
    val totalMs: Long = 0L
)

data class PlaybackSnapshot(
    val currentTrack: Track? = null,
    val queue: List<Track> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val playbackSpeed: Float = 1.0f,
    val sleepTimer: SleepTimerState = SleepTimerState(),
    val errorMessage: String? = null
)

@Serializable
data class LyricLine(
    val timestampMs: Long,
    val text: String
)

data class LyricsData(
    val trackId: String,
    val plainText: String,
    val syncedLines: List<LyricLine> = emptyList(),
    val sourceLabel: String = "User",
    val isSynced: Boolean = syncedLines.isNotEmpty()
)
