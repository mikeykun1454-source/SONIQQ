package com.soniq.music.data.repository

import android.net.Uri
import com.soniq.music.database.BackupManager
import com.soniq.music.database.SoniqDatabase
import com.soniq.music.database.entity.PlaylistEntity
import com.soniq.music.database.entity.PlaylistTrackCrossRef
import com.soniq.music.database.entity.toDomain
import com.soniq.music.database.entity.toEntity
import com.soniq.music.domain.model.Playlist
import com.soniq.music.domain.model.PlaylistWithTracks
import com.soniq.music.domain.model.Track
import com.soniq.music.domain.repository.PlaylistRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PlaylistRepositoryImpl @Inject constructor(
    private val database: SoniqDatabase,
    private val backupManager: BackupManager
) : PlaylistRepository {

    private val playlistDao = database.playlistDao()
    private val trackDao = database.trackDao()
    private val favoriteDao = database.favoriteDao()
    private val overrideDao = database.metadataOverrideDao()

    override fun observePlaylists(): Flow<List<Playlist>> =
        playlistDao.observePlaylists().map { list ->
            list.map { entity ->
                Playlist(
                    id = entity.id,
                    name = entity.name,
                    description = entity.description,
                    artworkUri = entity.artworkUri,
                    createdAtMs = entity.createdAtMs,
                    updatedAtMs = entity.updatedAtMs,
                    trackCount = 0,
                    isLocal = entity.isLocal,
                    providerId = entity.providerId
                )
            }
        }

    override fun observePlaylistWithTracks(playlistId: Long): Flow<PlaylistWithTracks?> = combine(
        playlistDao.observePlaylist(playlistId),
        playlistDao.observeCrossRefs(playlistId),
        favoriteDao.observeFavoriteIds(),
        overrideDao.observeAll()
    ) { entity, crossRefs, favIds, overrides ->
        if (entity == null) return@combine null
        val trackIds = crossRefs.map { it.trackId }
        val rawTracks = if (trackIds.isNotEmpty()) {
            trackDao.getTracksByIds(trackIds).associateBy { it.id }
        } else emptyMap()
        val favSet = favIds.toSet()
        val overrideMap = overrides.associateBy { it.trackId }
        val ordered = trackIds.mapNotNull { id ->
            rawTracks[id]?.toDomain(isFavorite = favSet.contains(id), override = overrideMap[id])
        }
        PlaylistWithTracks(
            playlist = Playlist(
                id = entity.id,
                name = entity.name,
                description = entity.description,
                artworkUri = entity.artworkUri ?: ordered.firstNotNullOfOrNull { it.artworkUri },
                createdAtMs = entity.createdAtMs,
                updatedAtMs = entity.updatedAtMs,
                trackCount = ordered.size,
                isLocal = entity.isLocal,
                providerId = entity.providerId
            ),
            tracks = ordered
        )
    }

    override suspend fun createPlaylist(name: String, description: String): Long =
        withContext(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            playlistDao.insertPlaylist(
                PlaylistEntity(
                    name = name.trim().ifBlank { "New Playlist" },
                    description = description.trim(),
                    createdAtMs = now,
                    updatedAtMs = now,
                    isLocal = true
                )
            )
        }

    override suspend fun renamePlaylist(playlistId: Long, newName: String, description: String) =
        withContext(Dispatchers.IO) {
            playlistDao.renamePlaylist(
                playlistId = playlistId,
                name = newName.trim().ifBlank { "Playlist" },
                description = description.trim(),
                updatedAtMs = System.currentTimeMillis()
            )
        }

    override suspend fun deletePlaylist(playlistId: Long) = withContext(Dispatchers.IO) {
        playlistDao.deletePlaylist(playlistId)
    }

    override suspend fun updatePlaylistArtwork(playlistId: Long, artworkUri: String?) =
        withContext(Dispatchers.IO) {
            playlistDao.updateArtwork(playlistId, artworkUri, System.currentTimeMillis())
        }

    override suspend fun addTrackToPlaylist(playlistId: Long, track: Track) =
        withContext(Dispatchers.IO) {
            if (trackDao.getTrackById(track.id) == null) {
                trackDao.upsertTrack(track.toEntity())
            }
            val nextPos = playlistDao.getNextPosition(playlistId)
            playlistDao.insertCrossRef(
                PlaylistTrackCrossRef(
                    playlistId = playlistId,
                    trackId = track.id,
                    position = nextPos,
                    addedAtMs = System.currentTimeMillis()
                )
            )
        }

    override suspend fun removeTrackFromPlaylist(playlistId: Long, trackId: String) =
        withContext(Dispatchers.IO) {
            playlistDao.deleteCrossRef(playlistId, trackId)
        }

    override suspend fun reorderPlaylistTracks(playlistId: Long, orderedTrackIds: List<String>) =
        withContext(Dispatchers.IO) {
            playlistDao.reorderTracks(playlistId, orderedTrackIds, System.currentTimeMillis())
        }

    override suspend fun exportBackup(destinationUri: Uri): Result<String> =
        backupManager.exportToUri(destinationUri)

    override suspend fun importBackup(sourceUri: Uri): Result<String> =
        backupManager.importFromUri(sourceUri)
}
