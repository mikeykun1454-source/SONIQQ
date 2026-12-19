package com.soniq.music

import com.soniq.music.data.local.DuplicateDetector
import com.soniq.music.domain.model.Track
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DuplicateDetectorTest {

    @Test
    fun findDuplicates_groupsMatchingNormalizedTracks() {
        val tracks = listOf(
            Track("1", "Midnight Echo", "Aria", "Night", durationMs = 210_000L, contentUri = "content://1"),
            Track("2", "midnight echo!", "Aria", "Night Deluxe", durationMs = 211_000L, contentUri = "content://2"),
            Track("3", "Sunrise", "Aria", "Morning", durationMs = 195_000L, contentUri = "content://3")
        )
        val groups = DuplicateDetector.findDuplicates(tracks)
        assertEquals(1, groups.size)
        assertEquals(2, groups.first().size)
    }

    @Test
    fun findDuplicates_returnsEmptyWhenUnique() {
        val tracks = listOf(
            Track("1", "Track One", "Artist A", "Album", durationMs = 180_000L, contentUri = "content://1"),
            Track("2", "Track Two", "Artist B", "Album", durationMs = 220_000L, contentUri = "content://2")
        )
        assertTrue(DuplicateDetector.findDuplicates(tracks).isEmpty())
    }
}
