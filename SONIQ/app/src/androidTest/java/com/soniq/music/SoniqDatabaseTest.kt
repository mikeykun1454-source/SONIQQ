package com.soniq.music

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.soniq.music.database.SoniqDatabase
import com.soniq.music.database.entity.FavoriteEntity
import com.soniq.music.database.entity.PlaylistEntity
import com.soniq.music.database.entity.PlaylistTrackCrossRef
import com.soniq.music.database.entity.TrackEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SoniqDatabaseTest {

    private lateinit var db: SoniqDatabase

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, SoniqDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun insertPlaylistAndFavorite_roundTripsProperly() = runBlocking {
        val track = TrackEntity(
            id = "local_1",
            title = "Echo",
            artist = "Test Artist",
            album = "Test Album",
            genre = "Ambient",
            durationMs = 180_000L,
            contentUri = "content://media/external/audio/media/1",
            artworkUri = null,
            folderPath = "/Music",
            folderName = "Music",
            fileSizeBytes = 4_000_000L,
            mimeType = "audio/mpeg",
            bitrateBps = 320_000,
            sampleRateHz = 44_100,
            trackNumber = 1,
            year = 2025,
            dateAddedSec = 100L,
            dateModifiedSec = 100L,
            source = "LOCAL",
            providerId = null,
            providerName = "Local Device",
            isPublicDomainDemo = false
        )
        db.trackDao().upsertTrack(track)
        db.favoriteDao().insert(FavoriteEntity(track.id, 1000L))

        val playlistId = db.playlistDao().insertPlaylist(
            PlaylistEntity(name = "Night Drive", createdAtMs = 1000L, updatedAtMs = 1000L)
        )
        db.playlistDao().insertCrossRef(
            PlaylistTrackCrossRef(playlistId = playlistId, trackId = track.id, position = 0, addedAtMs = 1000L)
        )

        val favorites = db.trackDao().observeFavoriteTracks().first()
        assertTrue(favorites.any { it.id == "local_1" })

        val refs = db.playlistDao().observeCrossRefs(playlistId).first()
        assertEquals(1, refs.size)
        assertEquals("local_1", refs.first().trackId)
    }
}
