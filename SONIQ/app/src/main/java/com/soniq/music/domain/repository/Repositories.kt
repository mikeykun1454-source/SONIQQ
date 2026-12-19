package com.soniq.music.domain.repository

import android.net.Uri
import com.soniq.music.domain.model.Album
import com.soniq.music.domain.model.Artist
import com.soniq.music.domain.model.FolderInfo
import com.soniq.music.domain.model.Genre
import com.soniq.music.domain.model.LyricsData
import com.soniq.music.domain.model.Playlist
import com.soniq.music.domain.model.PlaylistWithTracks
import com.soniq.music.domain.model.ProviderResult
import com.soniq.music.domain.model.StreamingHomeFeed
import com.soniq.music.domain.model.StreamingProviderInfo
import com.soniq.music.domain.model.Track
import com.soniq.music.domain.model.UserPreferences
import kotlinx.coroutines.flow.Flow

interface MusicRepository {
    fun observeAllLocalTracks(): Flow<List<Track>>
    fun observeFavoriteTracks(): Flow<List<Track>>
    fun observeRecentlyPlayed(limit: Int = 25): Flow<List<Track>>
    fun observeRecentlyAdded(limit: Int = 25): Flow<List<Track>>
    fun observeMostPlayed(limit: Int = 25): Flow<List<Track>>
    fun observeExcludedFolders(): Flow<List<String>>
    fun observeSearchHistory(limit: Int = 15): Flow<List<String>>

    suspend fun getTrackById(trackId: String): Track?
    suspend fun scanDeviceMusic(minDurationSec: Int): Result<Int>
    suspend fun toggleFavorite(track: Track)
    suspend fun recordPlay(track: Track)
    suspend fun setFolderExcluded(folderPath: String, excluded: Boolean)
    suspend fun saveMetadataOverride(
        trackId: String,
        title: String,
        artist: String,
        album: String,
        genre: String,
        customArtworkUri: String?
    )
    suspend fun removeTrackFromLibrary(trackId: String)
    suspend fun findDuplicates(): List<List<Track>>
    suspend fun addSearchQuery(query: String)
    suspend fun clearSearchHistory()
    suspend fun deriveAlbums(tracks: List<Track>): List<Album>
    suspend fun deriveArtists(tracks: List<Track>): List<Artist>
    suspend fun deriveGenres(tracks: List<Track>): List<Genre>
    suspend fun deriveFolders(tracks: List<Track>, excluded: Set<String>): List<FolderInfo>
}

interface PlaylistRepository {
    fun observePlaylists(): Flow<List<Playlist>>
    fun observePlaylistWithTracks(playlistId: Long): Flow<PlaylistWithTracks?>
    suspend fun createPlaylist(name: String, description: String = ""): Long
    suspend fun renamePlaylist(playlistId: Long, newName: String, description: String = "")
    suspend fun deletePlaylist(playlistId: Long)
    suspend fun updatePlaylistArtwork(playlistId: Long, artworkUri: String?)
    suspend fun addTrackToPlaylist(playlistId: Long, track: Track)
    suspend fun removeTrackFromPlaylist(playlistId: Long, trackId: String)
    suspend fun reorderPlaylistTracks(playlistId: Long, orderedTrackIds: List<String>)
    suspend fun exportBackup(destinationUri: Uri): Result<String>
    suspend fun importBackup(sourceUri: Uri): Result<String>
}

interface LyricsRepository {
    suspend fun getLyrics(track: Track): LyricsData?
    suspend fun saveUserLyrics(trackId: String, plainText: String, sourceLabel: String = "User")
    suspend fun lookupAuthorizedLyrics(track: Track): Result<LyricsData?>
    suspend fun deleteLyrics(trackId: String)
}

interface SettingsRepository {
    val preferences: Flow<UserPreferences>
    suspend fun update(transform: (UserPreferences) -> UserPreferences)
    suspend fun setLastPlayed(trackId: String, positionMs: Long)
}

interface StreamingRepository {
    fun getProviders(): List<StreamingProviderInfo>
    suspend fun getHomeFeed(providerId: String): StreamingHomeFeed
    suspend fun search(providerId: String, query: String): ProviderResult<List<Track>>
    suspend fun resolveStreamUrl(providerId: String, track: Track): ProviderResult<String>
    fun saveProviderApiKey(providerId: String, apiKey: String)
    fun disconnectProvider(providerId: String)
    fun observeRecentlyPlayedOnline(limit: Int = 20): Flow<List<Track>>
    fun observeOnlineFavorites(): Flow<List<Track>>
    suspend fun createDirectStreamTrack(title: String, artist: String, url: String): Track?
}
