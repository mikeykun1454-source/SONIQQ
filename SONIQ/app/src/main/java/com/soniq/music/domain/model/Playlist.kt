package com.soniq.music.domain.model

enum class SmartPlaylistType {
    NONE,
    FAVORITES,
    RECENTLY_ADDED,
    MOST_PLAYED,
    RECENTLY_PLAYED
}

data class Playlist(
    val id: Long,
    val name: String,
    val description: String = "",
    val artworkUri: String? = null,
    val createdAtMs: Long,
    val updatedAtMs: Long,
    val trackCount: Int = 0,
    val isLocal: Boolean = true,
    val providerId: String? = null,
    val smartType: SmartPlaylistType = SmartPlaylistType.NONE
)

data class PlaylistWithTracks(
    val playlist: Playlist,
    val tracks: List<Track>
)
