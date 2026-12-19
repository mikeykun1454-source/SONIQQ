package com.soniq.music.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.soniq.music.database.entity.CustomEqPresetEntity
import com.soniq.music.database.entity.ExcludedFolderEntity
import com.soniq.music.database.entity.FavoriteEntity
import com.soniq.music.database.entity.LyricsEntity
import com.soniq.music.database.entity.MetadataOverrideEntity
import com.soniq.music.database.entity.PlaybackHistoryEntity
import com.soniq.music.database.entity.PlaylistEntity
import com.soniq.music.database.entity.PlaylistTrackCrossRef
import com.soniq.music.database.entity.SearchHistoryEntity
import com.soniq.music.database.entity.TrackEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TrackDao {
    @Query("SELECT * FROM tracks WHERE source = 'LOCAL' AND isHidden = 0 ORDER BY title COLLATE NOCASE ASC")
    fun observeLocalTracks(): Flow<List<TrackEntity>>

    @Query("SELECT * FROM tracks WHERE source = 'LOCAL' AND isHidden = 0")
    suspend fun getAllLocalTracks(): List<TrackEntity>

    @Query("SELECT * FROM tracks WHERE id = :trackId LIMIT 1")
    suspend fun getTrackById(trackId: String): TrackEntity?

    @Query("SELECT * FROM tracks WHERE id IN (:ids)")
    suspend fun getTracksByIds(ids: List<String>): List<TrackEntity>

    @Query("SELECT * FROM tracks WHERE source = 'LOCAL' AND isHidden = 0 ORDER BY dateAddedSec DESC LIMIT :limit")
    fun observeRecentlyAdded(limit: Int): Flow<List<TrackEntity>>

    @Query("SELECT * FROM tracks WHERE source = 'LOCAL' AND isHidden = 0 AND playCount > 0 ORDER BY playCount DESC, lastPlayedMs DESC LIMIT :limit")
    fun observeMostPlayed(limit: Int): Flow<List<TrackEntity>>

    @Query("SELECT * FROM tracks WHERE source = 'LOCAL' AND isHidden = 0 AND lastPlayedMs > 0 ORDER BY lastPlayedMs DESC LIMIT :limit")
    fun observeRecentlyPlayedLocal(limit: Int): Flow<List<TrackEntity>>

    @Query("SELECT * FROM tracks WHERE source = 'ONLINE' AND lastPlayedMs > 0 ORDER BY lastPlayedMs DESC LIMIT :limit")
    fun observeRecentlyPlayedOnline(limit: Int): Flow<List<TrackEntity>>

    @Query("SELECT t.* FROM tracks t INNER JOIN favorites f ON t.id = f.trackId WHERE t.isHidden = 0 ORDER BY f.addedAtMs DESC")
    fun observeFavoriteTracks(): Flow<List<TrackEntity>>

    @Query("SELECT t.* FROM tracks t INNER JOIN favorites f ON t.id = f.trackId WHERE t.source = 'ONLINE' ORDER BY f.addedAtMs DESC")
    fun observeFavoriteOnlineTracks(): Flow<List<TrackEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTracks(tracks: List<TrackEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTrack(track: TrackEntity)

    @Query("UPDATE tracks SET playCount = playCount + 1, lastPlayedMs = :timestampMs WHERE id = :trackId")
    suspend fun incrementPlayCount(trackId: String, timestampMs: Long)

    @Query("UPDATE tracks SET isHidden = 1 WHERE id = :trackId")
    suspend fun hideTrack(trackId: String)

    @Query("DELETE FROM tracks WHERE source = 'LOCAL' AND id NOT IN (:activeIds) AND isHidden = 0")
    suspend fun deleteStaleLocalTracks(activeIds: List<String>)

    @Query("DELETE FROM tracks WHERE source = 'LOCAL' AND isHidden = 0")
    suspend fun deleteAllLocalTracks()
}

@Dao
interface FavoriteDao {
    @Query("SELECT trackId FROM favorites")
    fun observeFavoriteIds(): Flow<List<String>>

    @Query("SELECT * FROM favorites")
    suspend fun getAllFavorites(): List<FavoriteEntity>

    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE trackId = :trackId)")
    suspend fun isFavorite(trackId: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE trackId = :trackId")
    suspend fun delete(trackId: String)
}

@Dao
interface PlaylistDao {
    @Query("SELECT * FROM playlists ORDER BY updatedAtMs DESC")
    fun observePlaylists(): Flow<List<PlaylistEntity>>

    @Query("SELECT * FROM playlists")
    suspend fun getAllPlaylists(): List<PlaylistEntity>

    @Query("SELECT * FROM playlists WHERE id = :playlistId LIMIT 1")
    fun observePlaylist(playlistId: Long): Flow<PlaylistEntity?>

    @Query("SELECT * FROM playlist_tracks WHERE playlistId = :playlistId ORDER BY position ASC")
    fun observeCrossRefs(playlistId: Long): Flow<List<PlaylistTrackCrossRef>>

    @Query("SELECT * FROM playlist_tracks")
    suspend fun getAllCrossRefs(): List<PlaylistTrackCrossRef>

    @Query("SELECT COUNT(*) FROM playlist_tracks WHERE playlistId = :playlistId")
    fun observeTrackCount(playlistId: Long): Flow<Int>

    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM playlist_tracks WHERE playlistId = :playlistId")
    suspend fun getNextPosition(playlistId: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Update
    suspend fun updatePlaylist(playlist: PlaylistEntity)

    @Query("UPDATE playlists SET name = :name, description = :description, updatedAtMs = :updatedAtMs WHERE id = :playlistId")
    suspend fun renamePlaylist(playlistId: Long, name: String, description: String, updatedAtMs: Long)

    @Query("UPDATE playlists SET artworkUri = :artworkUri, updatedAtMs = :updatedAtMs WHERE id = :playlistId")
    suspend fun updateArtwork(playlistId: Long, artworkUri: String?, updatedAtMs: Long)

    @Query("DELETE FROM playlists WHERE id = :playlistId")
    suspend fun deletePlaylist(playlistId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCrossRef(ref: PlaylistTrackCrossRef)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId AND trackId = :trackId")
    suspend fun deleteCrossRef(playlistId: Long, trackId: String)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId")
    suspend fun clearPlaylistTracks(playlistId: Long)

    @Transaction
    suspend fun reorderTracks(playlistId: Long, orderedTrackIds: List<String>, nowMs: Long) {
        clearPlaylistTracks(playlistId)
        orderedTrackIds.forEachIndexed { index, trackId ->
            insertCrossRef(
                PlaylistTrackCrossRef(
                    playlistId = playlistId,
                    trackId = trackId,
                    position = index,
                    addedAtMs = nowMs
                )
            )
        }
    }
}

@Dao
interface HistoryDao {
    @Insert
    suspend fun insert(entry: PlaybackHistoryEntity)

    @Query("SELECT * FROM playback_history ORDER BY playedAtMs DESC LIMIT :limit")
    suspend fun getRecent(limit: Int): List<PlaybackHistoryEntity>

    @Query("DELETE FROM playback_history")
    suspend fun clearAll()
}

@Dao
interface SearchHistoryDao {
    @Query("SELECT `query` FROM search_history ORDER BY searchedAtMs DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: SearchHistoryEntity)

    @Query("DELETE FROM search_history")
    suspend fun clearAll()
}

@Dao
interface LyricsDao {
    @Query("SELECT * FROM lyrics WHERE trackId = :trackId LIMIT 1")
    suspend fun getByTrackId(trackId: String): LyricsEntity?

    @Query("SELECT * FROM lyrics")
    suspend fun getAll(): List<LyricsEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: LyricsEntity)

    @Query("DELETE FROM lyrics WHERE trackId = :trackId")
    suspend fun delete(trackId: String)
}

@Dao
interface EqPresetDao {
    @Query("SELECT * FROM custom_eq_presets ORDER BY createdAtMs DESC")
    fun observeAll(): Flow<List<CustomEqPresetEntity>>

    @Query("SELECT * FROM custom_eq_presets")
    suspend fun getAll(): List<CustomEqPresetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: CustomEqPresetEntity)

    @Query("DELETE FROM custom_eq_presets WHERE id = :id")
    suspend fun delete(id: String)
}

@Dao
interface FolderDao {
    @Query("SELECT folderPath FROM excluded_folders")
    fun observeExcludedPaths(): Flow<List<String>>

    @Query("SELECT * FROM excluded_folders")
    suspend fun getAllExcluded(): List<ExcludedFolderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun exclude(entity: ExcludedFolderEntity)

    @Query("DELETE FROM excluded_folders WHERE folderPath = :folderPath")
    suspend fun include(folderPath: String)
}

@Dao
interface MetadataOverrideDao {
    @Query("SELECT * FROM metadata_overrides")
    fun observeAll(): Flow<List<MetadataOverrideEntity>>

    @Query("SELECT * FROM metadata_overrides WHERE trackId = :trackId LIMIT 1")
    suspend fun getForTrack(trackId: String): MetadataOverrideEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: MetadataOverrideEntity)

    @Query("DELETE FROM metadata_overrides WHERE trackId = :trackId")
    suspend fun delete(trackId: String)
}
