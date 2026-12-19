package com.soniq.music.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class TrackSource {
    LOCAL,
    ONLINE
}

@Serializable
data class Track(
    val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val genre: String = "Unknown",
    val durationMs: Long = 0L,
    val contentUri: String,
    val artworkUri: String? = null,
    val folderPath: String = "",
    val folderName: String = "",
    val fileSizeBytes: Long = 0L,
    val mimeType: String = "",
    val bitrateBps: Int = 0,
    val sampleRateHz: Int = 0,
    val trackNumber: Int = 0,
    val year: Int = 0,
    val dateAddedSec: Long = 0L,
    val dateModifiedSec: Long = 0L,
    val source: TrackSource = TrackSource.LOCAL,
    val providerId: String? = null,
    val providerName: String? = null,
    val isPublicDomainDemo: Boolean = false,
    val playCount: Int = 0,
    val lastPlayedMs: Long = 0L,
    val isFavorite: Boolean = false
)

data class Album(
    val name: String,
    val artist: String,
    val artworkUri: String?,
    val trackCount: Int,
    val totalDurationMs: Long,
    val year: Int
)

data class Artist(
    val name: String,
    val trackCount: Int,
    val albumCount: Int,
    val artworkUri: String?
)

data class Genre(
    val name: String,
    val trackCount: Int,
    val artworkUri: String?
)

data class FolderInfo(
    val path: String,
    val name: String,
    val trackCount: Int,
    val isExcluded: Boolean
)
