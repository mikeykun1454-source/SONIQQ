package com.soniq.music.domain.model

enum class ProviderAuthState {
    NO_AUTH_REQUIRED,
    CONFIGURED,
    NEEDS_SETUP,
    UNAVAILABLE
}

data class StreamingProviderInfo(
    val id: String,
    val name: String,
    val subtitle: String,
    val websiteUrl: String,
    val requiresCredentials: Boolean,
    val authState: ProviderAuthState,
    val isLegalOpenCatalog: Boolean,
    val setupSteps: List<String> = emptyList()
)

data class OnlineArtistCard(
    val id: String,
    val name: String,
    val followerCount: Int = 0,
    val artworkUrl: String? = null,
    val providerId: String
)

data class OnlinePlaylistCard(
    val id: String,
    val title: String,
    val owner: String,
    val trackCount: Int,
    val artworkUrl: String? = null,
    val providerId: String
)

data class StreamingHomeFeed(
    val provider: StreamingProviderInfo,
    val trendingTracks: List<Track> = emptyList(),
    val featuredArtists: List<OnlineArtistCard> = emptyList(),
    val popularAlbums: List<Album> = emptyList(),
    val featuredPlaylists: List<OnlinePlaylistCard> = emptyList(),
    val notice: String? = null,
    val error: String? = null
)

sealed interface ProviderResult<out T> {
    data class Success<T>(val data: T, val notice: String? = null) : ProviderResult<T>
    data class NeedsSetup(val message: String, val setupSteps: List<String>) : ProviderResult<Nothing>
    data class Error(val message: String) : ProviderResult<Nothing>
}

data class SearchResults(
    val query: String,
    val localTracks: List<Track> = emptyList(),
    val localAlbums: List<Album> = emptyList(),
    val localArtists: List<Artist> = emptyList(),
    val localGenres: List<Genre> = emptyList(),
    val localFolders: List<FolderInfo> = emptyList(),
    val matchingPlaylists: List<Playlist> = emptyList(),
    val onlineTracks: List<Track> = emptyList(),
    val onlineError: String? = null
)
