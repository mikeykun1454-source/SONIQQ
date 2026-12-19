package com.soniq.music.data.repository

import com.soniq.music.data.local.DuplicateDetector
import com.soniq.music.data.local.MediaStoreScanner
import com.soniq.music.database.SoniqDatabase
import com.soniq.music.database.entity.ExcludedFolderEntity
import com.soniq.music.database.entity.FavoriteEntity
import com.soniq.music.database.entity.MetadataOverrideEntity
import com.soniq.music.database.entity.PlaybackHistoryEntity
import com.soniq.music.database.entity.SearchHistoryEntity
import com.soniq.music.database.entity.toDomain
import com.soniq.music.database.entity.toEntity
import com.soniq.music.domain.model.Album
import com.soniq.music.domain.model.Artist
import com.soniq.music.domain.model.FolderInfo
import com.soniq.music.domain.model.Genre
import com.soniq.music.domain.model.Track
import com.soniq.music.domain.repository.MusicRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MusicRepositoryImpl @Inject constructor(
    private val database: SoniqDatabase,
    private val scanner: MediaStoreScanner
) : MusicRepository {

    private val trackDao = database.trackDao()
    private val favoriteDao = database.favoriteDao()
    private val historyDao = database.historyDao()
    private val searchHistoryDao = database.searchHistoryDao()
    private val folderDao = database.folderDao()
    private val overrideDao = database.metadataOverrideDao()

    override fun observeAllLocalTracks(): Flow<List<Track>> = combine(
        trackDao.observeLocalTracks(),
        favoriteDao.observeFavoriteIds(),
        overrideDao.observeAll()
    ) { entities, favIds, overrides ->
        val favSet = favIds.toSet()
        val overrideMap = overrides.associateBy { it.trackId }
        entities.map { it.toDomain(isFavorite = favSet.contains(it.id), override = overrideMap[it.id]) }
    }

    override fun observeFavoriteTracks(): Flow<List<Track>> = combine(
        trackDao.observeFavoriteTracks(),
        overrideDao.observeAll()
    ) { entities, overrides ->
        val overrideMap = overrides.associateBy { it.trackId }
        entities.map { it.toDomain(isFavorite = true, override = overrideMap[it.id]) }
    }

    override fun observeRecentlyPlayed(limit: Int): Flow<List<Track>> = combine(
        trackDao.observeRecentlyPlayedLocal(limit),
        favoriteDao.observeFavoriteIds(),
        overrideDao.observeAll()
    ) { entities, favIds, overrides ->
        val favSet = favIds.toSet()
        val overrideMap = overrides.associateBy { it.trackId }
        entities.map { it.toDomain(isFavorite = favSet.contains(it.id), override = overrideMap[it.id]) }
    }

    override fun observeRecentlyAdded(limit: Int): Flow<List<Track>> = combine(
        trackDao.observeRecentlyAdded(limit),
        favoriteDao.observeFavoriteIds(),
        overrideDao.observeAll()
    ) { entities, favIds, overrides ->
        val favSet = favIds.toSet()
        val overrideMap = overrides.associateBy { it.trackId }
        entities.map { it.toDomain(isFavorite = favSet.contains(it.id), override = overrideMap[it.id]) }
    }

    override fun observeMostPlayed(limit: Int): Flow<List<Track>> = combine(
        trackDao.observeMostPlayed(limit),
        favoriteDao.observeFavoriteIds(),
        overrideDao.observeAll()
    ) { entities, favIds, overrides ->
        val favSet = favIds.toSet()
        val overrideMap = overrides.associateBy { it.trackId }
        entities.map { it.toDomain(isFavorite = favSet.contains(it.id), override = overrideMap[it.id]) }
    }

    override fun observeExcludedFolders(): Flow<List<String>> = folderDao.observeExcludedPaths()

    override fun observeSearchHistory(limit: Int): Flow<List<String>> =
        searchHistoryDao.observeRecent(limit)

    override suspend fun getTrackById(trackId: String): Track? = withContext(Dispatchers.IO) {
        val entity = trackDao.getTrackById(trackId) ?: return@withContext null
        val isFav = favoriteDao.isFavorite(trackId)
        val override = overrideDao.getForTrack(trackId)
        entity.toDomain(isFavorite = isFav, override = override)
    }

    override suspend fun scanDeviceMusic(minDurationSec: Int): Result<Int> =
        withContext(Dispatchers.IO) {
            runCatching {
                val excluded = folderDao.getAllExcluded().map { it.folderPath }.toSet()
                val scanned = scanner.scanAudioFiles(minDurationSec, excluded)

                val existingMap = trackDao.getAllLocalTracks().associateBy { it.id }
                val merged = scanned.map { fresh ->
                    val existing = existingMap[fresh.id]
                    if (existing != null) {
                        fresh.copy(
                            playCount = existing.playCount,
                            lastPlayedMs = existing.lastPlayedMs,
                            isHidden = existing.isHidden
                        )
                    } else fresh
                }

                if (merged.isEmpty()) {
                    trackDao.deleteAllLocalTracks()
                } else {
                    trackDao.upsertTracks(merged)
                    trackDao.deleteStaleLocalTracks(merged.map { it.id })
                }
                merged.size
            }
        }

    override suspend fun toggleFavorite(track: Track) = withContext(Dispatchers.IO) {
        if (trackDao.getTrackById(track.id) == null) {
            trackDao.upsertTrack(track.toEntity())
        }
        val exists = favoriteDao.isFavorite(track.id)
        if (exists) {
            favoriteDao.delete(track.id)
        } else {
            favoriteDao.insert(FavoriteEntity(trackId = track.id, addedAtMs = System.currentTimeMillis()))
        }
    }

    override suspend fun recordPlay(track: Track) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        if (trackDao.getTrackById(track.id) == null) {
            trackDao.upsertTrack(track.toEntity().copy(playCount = 1, lastPlayedMs = now))
        } else {
            trackDao.incrementPlayCount(track.id, now)
        }
        historyDao.insert(
            PlaybackHistoryEntity(
                trackId = track.id,
                playedAtMs = now,
                source = track.source.name
            )
        )
    }

    override suspend fun setFolderExcluded(folderPath: String, excluded: Boolean) =
        withContext(Dispatchers.IO) {
            if (excluded) {
                folderDao.exclude(ExcludedFolderEntity(folderPath, System.currentTimeMillis()))
            } else {
                folderDao.include(folderPath)
            }
        }

    override suspend fun saveMetadataOverride(
        trackId: String,
        title: String,
        artist: String,
        album: String,
        genre: String,
        customArtworkUri: String?
    ) = withContext(Dispatchers.IO) {
        overrideDao.upsert(
            MetadataOverrideEntity(
                trackId = trackId,
                title = title.trim().ifBlank { null },
                artist = artist.trim().ifBlank { null },
                album = album.trim().ifBlank { null },
                genre = genre.trim().ifBlank { null },
                customArtworkUri = customArtworkUri,
                updatedAtMs = System.currentTimeMillis()
            )
        )
    }

    override suspend fun removeTrackFromLibrary(trackId: String) = withContext(Dispatchers.IO) {
        trackDao.hideTrack(trackId)
    }

    override suspend fun findDuplicates(): List<List<Track>> = withContext(Dispatchers.IO) {
        val all = observeAllLocalTracks().first()
        DuplicateDetector.findDuplicates(all)
    }

    override suspend fun addSearchQuery(query: String) = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.length >= 2) {
            searchHistoryDao.upsert(SearchHistoryEntity(clean, System.currentTimeMillis()))
        }
    }

    override suspend fun clearSearchHistory() = withContext(Dispatchers.IO) {
        searchHistoryDao.clearAll()
    }

    override suspend fun deriveAlbums(tracks: List<Track>): List<Album> =
        withContext(Dispatchers.Default) {
            tracks.groupBy { it.album }
                .map { (albumName, group) ->
                    Album(
                        name = albumName,
                        artist = group.first().artist,
                        artworkUri = group.firstNotNullOfOrNull { it.artworkUri },
                        trackCount = group.size,
                        totalDurationMs = group.sumOf { it.durationMs },
                        year = group.maxOfOrNull { it.year } ?: 0
                    )
                }
                .sortedBy { it.name.lowercase() }
        }

    override suspend fun deriveArtists(tracks: List<Track>): List<Artist> =
        withContext(Dispatchers.Default) {
            tracks.groupBy { it.artist }
                .map { (artistName, group) ->
                    Artist(
                        name = artistName,
                        trackCount = group.size,
                        albumCount = group.map { it.album }.distinct().size,
                        artworkUri = group.firstNotNullOfOrNull { it.artworkUri }
                    )
                }
                .sortedBy { it.name.lowercase() }
        }

    override suspend fun deriveGenres(tracks: List<Track>): List<Genre> =
        withContext(Dispatchers.Default) {
            tracks.groupBy { it.genre.ifBlank { "Unknown" } }
                .map { (genreName, group) ->
                    Genre(
                        name = genreName,
                        trackCount = group.size,
                        artworkUri = group.firstNotNullOfOrNull { it.artworkUri }
                    )
                }
                .sortedBy { it.name.lowercase() }
        }

    override suspend fun deriveFolders(
        tracks: List<Track>,
        excluded: Set<String>
    ): List<FolderInfo> = withContext(Dispatchers.Default) {
        val active = tracks.groupBy { it.folderPath }
            .map { (path, group) ->
                FolderInfo(
                    path = path,
                    name = group.first().folderName.ifBlank { path.substringAfterLast('/') },
                    trackCount = group.size,
                    isExcluded = excluded.contains(path)
                )
            }
        val extraExcluded = excluded
            .filter { path -> active.none { it.path == path } }
            .map { path ->
                FolderInfo(
                    path = path,
                    name = path.substringAfterLast('/').ifBlank { path },
                    trackCount = 0,
                    isExcluded = true
                )
            }
        (active + extraExcluded).sortedBy { it.name.lowercase() }
    }
}
