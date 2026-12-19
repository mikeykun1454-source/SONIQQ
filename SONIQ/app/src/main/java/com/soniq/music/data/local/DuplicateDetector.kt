package com.soniq.music.data.local

import com.soniq.music.domain.model.Track
import java.util.Locale

object DuplicateDetector {

    /**
     * Groups likely duplicate local tracks based on normalized title, artist,
     * and duration within a 2-second tolerance.
     */
    fun findDuplicates(tracks: List<Track>): List<List<Track>> {
        if (tracks.size < 2) return emptyList()

        val groups = mutableMapOf<String, MutableList<Track>>()
        for (track in tracks) {
            val normTitle = track.title.lowercase(Locale.US)
                .replace(Regex("[^a-z0-9]"), "")
            val normArtist = track.artist.lowercase(Locale.US)
                .replace(Regex("[^a-z0-9]"), "")
            val durationBucket = (track.durationMs / 2000L)
            val key = "$normTitle|$normArtist|$durationBucket"
            if (normTitle.isNotBlank()) {
                groups.getOrPut(key) { mutableListOf() }.add(track)
            }
        }

        return groups.values
            .filter { it.size > 1 }
            .sortedByDescending { it.size }
    }
}
