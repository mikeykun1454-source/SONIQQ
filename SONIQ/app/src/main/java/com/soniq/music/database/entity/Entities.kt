package com.soniq.music.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.soniq.music.domain.model.Track
import com.soniq.music.domain.model.TrackSource

@Entity(tableName = "tracks")
data class TrackEntity(
    @PrimaryKey val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val genre: String,
    val durationMs: Long,
    val contentUri: String,
    val artworkUri: String?,
    val folderPath: String,
    val folderName: String,
    val fileSizeBytes: Long,
    val mimeType: String,
    val bitrateBps: Int,
    val sampleRateHz: Int,
    val trackNumber: Int,
    val year: Int,
    val dateAddedSec: Long,
    val dateModifiedSec: Long,
    val source: String,
    val providerId: String?,
    val providerName: String?,
    val isPublicDomainDemo: Boolean,
    val playCount: Int = 0,
    val lastPlayedMs: Long = 0L,
    val isHidden: Boolean = false
)

fun TrackEntity.toDomain(
    isFavorite: Boolean = false,
    override: MetadataOverrideEntity? = null
): Track = Track(
    id = id,
    title = override?.title ?: title,
    artist = override?.artist ?: artist,
    album = override?.album ?: album,
    genre = override?.genre ?: genre,
    durationMs = durationMs,
    contentUri = contentUri,
    artworkUri = override?.customArtworkUri ?: artworkUri,
    folderPath = folderPath,
    folderName = folderName,
    fileSizeBytes = fileSizeBytes,
    mimeType = mimeType,
    bitrateBps = bitrateBps,
    sampleRateHz = sampleRateHz,
    trackNumber = trackNumber,
    year = year,
    dateAddedSec = dateAddedSec,
    dateModifiedSec = dateModifiedSec,
    source = if (source == TrackSource.ONLINE.name) TrackSource.ONLINE else TrackSource.LOCAL,
    providerId = providerId,
    providerName = providerName,
    isPublicDomainDemo = isPublicDomainDemo,
    playCount = playCount,
    lastPlayedMs = lastPlayedMs,
    isFavorite = isFavorite
)

fun Track.toEntity(): TrackEntity = TrackEntity(
    id = id,
    title = title,
    artist = artist,
    album = album,
    genre = genre,
    durationMs = durationMs,
    contentUri = contentUri,
    artworkUri = artworkUri,
    folderPath = folderPath,
    folderName = folderName,
    fileSizeBytes = fileSizeBytes,
    mimeType = mimeType,
    bitrateBps = bitrateBps,
    sampleRateHz = sampleRateHz,
    trackNumber = trackNumber,
    year = year,
    dateAddedSec = dateAddedSec,
    dateModifiedSec = dateModifiedSec,
    source = source.name,
    providerId = providerId,
    providerName = providerName,
    isPublicDomainDemo = isPublicDomainDemo,
    playCount = playCount,
    lastPlayedMs = lastPlayedMs,
    isHidden = false
)

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val description: String = "",
    val artworkUri: String? = null,
    val createdAtMs: Long,
    val updatedAtMs: Long,
    val isLocal: Boolean = true,
    val providerId: String? = null
)

@Entity(
    tableName = "playlist_tracks",
    primaryKeys = ["playlistId", "trackId"],
    foreignKeys = [
        ForeignKey(
            entity = PlaylistEntity::class,
            parentColumns = ["id"],
            childColumns = ["playlistId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("trackId")]
)
data class PlaylistTrackCrossRef(
    val playlistId: Long,
    val trackId: String,
    val position: Int,
    val addedAtMs: Long
)

@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey val trackId: String,
    val addedAtMs: Long
)

@Entity(tableName = "playback_history", indices = [Index("trackId"), Index("playedAtMs")])
data class PlaybackHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val trackId: String,
    val playedAtMs: Long,
    val source: String
)

@Entity(tableName = "search_history")
data class SearchHistoryEntity(
    @PrimaryKey val query: String,
    val searchedAtMs: Long
)

@Entity(tableName = "lyrics")
data class LyricsEntity(
    @PrimaryKey val trackId: String,
    val plainText: String,
    val sourceLabel: String,
    val updatedAtMs: Long
)

@Entity(tableName = "custom_eq_presets")
data class CustomEqPresetEntity(
    @PrimaryKey val id: String,
    val name: String,
    val bandLevelsCsv: String,
    val bassBoostStrength: Int,
    val virtualizerStrength: Int,
    val createdAtMs: Long
)

@Entity(tableName = "excluded_folders")
data class ExcludedFolderEntity(
    @PrimaryKey val folderPath: String,
    val addedAtMs: Long
)

@Entity(tableName = "metadata_overrides")
data class MetadataOverrideEntity(
    @PrimaryKey val trackId: String,
    val title: String?,
    val artist: String?,
    val album: String?,
    val genre: String?,
    val customArtworkUri: String?,
    val updatedAtMs: Long
)
