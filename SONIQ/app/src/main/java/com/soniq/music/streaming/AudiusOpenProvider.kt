package com.soniq.music.streaming

import com.soniq.music.core.util.FormatUtils
import com.soniq.music.domain.model.Album
import com.soniq.music.domain.model.OnlineArtistCard
import com.soniq.music.domain.model.OnlinePlaylistCard
import com.soniq.music.domain.model.ProviderAuthState
import com.soniq.music.domain.model.ProviderResult
import com.soniq.music.domain.model.StreamingHomeFeed
import com.soniq.music.domain.model.StreamingProviderInfo
import com.soniq.music.domain.model.Track
import com.soniq.music.domain.model.TrackSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
private data class AudiusDiscoveryResponse(val data: List<String> = emptyList())

@Serializable
private data class AudiusTracksResponse(val data: List<AudiusTrackDto> = emptyList())

@Serializable
private data class AudiusPlaylistsResponse(val data: List<AudiusPlaylistDto> = emptyList())

@Serializable
private data class AudiusTrackDto(
    val id: String,
    val title: String = "Untitled",
    val genre: String? = null,
    val duration: Long = 0L,
    val user: AudiusUserDto? = null,
    val artwork: AudiusArtworkDto? = null,
    @SerialName("play_count") val playCount: Int = 0
)

@Serializable
private data class AudiusUserDto(
    val id: String = "",
    val name: String = "Unknown Artist",
    @SerialName("follower_count") val followerCount: Int = 0,
    @SerialName("profile_picture") val profilePicture: AudiusArtworkDto? = null
)

@Serializable
private data class AudiusArtworkDto(
    @SerialName("150x150") val small: String? = null,
    @SerialName("480x480") val medium: String? = null,
    @SerialName("1000x1000") val large: String? = null
)

@Serializable
private data class AudiusPlaylistDto(
    val id: String,
    @SerialName("playlist_name") val playlistName: String = "Playlist",
    val user: AudiusUserDto? = null,
    val artwork: AudiusArtworkDto? = null,
    @SerialName("total_play_count") val totalPlayCount: Int = 0
)

/**
 * Integrates the official public Audius Discovery API (https://api.audius.co).
 * No scraping or DRM circumvention; uses Audius's documented public streaming endpoint.
 */
@Singleton
class AudiusOpenProvider @Inject constructor(
    private val okHttpClient: OkHttpClient,
    private val json: Json
) : StreamingProvider {

    override val id: String = PROVIDER_ID

    override val info: StreamingProviderInfo = StreamingProviderInfo(
        id = PROVIDER_ID,
        name = "Audius Open Catalog",
        subtitle = "Independent artist streaming via the official public Audius API.",
        websiteUrl = "https://audius.co",
        requiresCredentials = false,
        authState = ProviderAuthState.NO_AUTH_REQUIRED,
        isLegalOpenCatalog = true,
        setupSteps = listOf(
            "No API key required for public discovery and streaming.",
            "Requires an active internet connection using HTTPS."
        )
    )

    @Volatile
    private var cachedHost: String? = null

    private suspend fun discoverHost(): String = withContext(Dispatchers.IO) {
        cachedHost?.let { return@withContext it }
        val request = Request.Builder()
            .url("https://api.audius.co")
            .header("Accept", "application/json")
            .build()
        okHttpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("Audius discovery unavailable (HTTP ${response.code})")
            val body = response.body?.string() ?: error("Empty Audius discovery response")
            val hosts = json.decodeFromString<AudiusDiscoveryResponse>(body).data
            val selected = hosts.firstOrNull { FormatUtils.isValidHttpsUrl(it) }
                ?: error("No valid HTTPS Audius discovery host returned")
            cachedHost = selected.trimEnd('/')
            cachedHost!!
        }
    }

    override suspend fun checkAvailability(): Boolean = runCatching {
        discoverHost().isNotBlank()
    }.getOrDefault(false)

    override suspend fun getHomeFeed(): StreamingHomeFeed = withContext(Dispatchers.IO) {
        try {
            val host = discoverHost()
            val trendingTracks = fetchTracks("$host/v1/tracks/trending?app_name=$APP_NAME&limit=20", host)
            val playlists = fetchPlaylists("$host/v1/playlists/trending?app_name=$APP_NAME&limit=10")
            val artists = trendingTracks
                .distinctBy { it.artist }
                .take(10)
                .mapIndexed { idx, t ->
                    OnlineArtistCard(
                        id = "audius_artist_$idx",
                        name = t.artist,
                        artworkUrl = t.artworkUri,
                        providerId = PROVIDER_ID
                    )
                }
            val albums = trendingTracks
                .take(8)
                .map { t ->
                    Album(
                        name = t.title,
                        artist = t.artist,
                        artworkUri = t.artworkUri,
                        trackCount = 1,
                        totalDurationMs = t.durationMs,
                        year = 0
                    )
                }

            StreamingHomeFeed(
                provider = currentInfo(),
                trendingTracks = trendingTracks,
                featuredArtists = artists,
                popularAlbums = albums,
                featuredPlaylists = playlists,
                notice = "Streaming live from the public Audius Open Discovery network."
            )
        } catch (e: Exception) {
            cachedHost = null
            StreamingHomeFeed(
                provider = currentInfo().copy(authState = ProviderAuthState.UNAVAILABLE),
                error = "Could not reach Audius Open Catalog. Check your internet connection and retry. (${e.message ?: "Network error"})"
            )
        }
    }

    override suspend fun searchTracks(query: String): ProviderResult<List<Track>> =
        withContext(Dispatchers.IO) {
            val clean = query.trim()
            if (clean.isEmpty()) return@withContext ProviderResult.Success(emptyList())
            try {
                val host = discoverHost()
                val encoded = URLEncoder.encode(clean, "UTF-8")
                val tracks = fetchTracks(
                    "$host/v1/tracks/search?query=$encoded&app_name=$APP_NAME&limit=25",
                    host
                )
                ProviderResult.Success(tracks)
            } catch (e: Exception) {
                cachedHost = null
                ProviderResult.Error("Audius search failed: ${e.message ?: "Network unavailable"}")
            }
        }

    override suspend fun resolveStreamUrl(track: Track): ProviderResult<String> {
        return if (FormatUtils.isValidHttpsUrl(track.contentUri)) {
            ProviderResult.Success(track.contentUri)
        } else {
            val rawId = track.id.removePrefix("audius_")
            runCatching {
                val host = discoverHost()
                "$host/v1/tracks/$rawId/stream?app_name=$APP_NAME"
            }.fold(
                onSuccess = { ProviderResult.Success(it) },
                onFailure = { ProviderResult.Error("Unable to resolve Audius stream URL.") }
            )
        }
    }

    private fun fetchTracks(url: String, host: String): List<Track> {
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .build()
        okHttpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("HTTP ${response.code}")
            val body = response.body?.string() ?: return emptyList()
            val decoded = json.decodeFromString<AudiusTracksResponse>(body)
            return decoded.data.map { dto ->
                val artwork = dto.artwork?.large ?: dto.artwork?.medium ?: dto.artwork?.small
                Track(
                    id = "audius_${dto.id}",
                    title = dto.title.ifBlank { "Untitled" },
                    artist = dto.user?.name?.ifBlank { "Independent Artist" } ?: "Independent Artist",
                    album = "Audius Single",
                    genre = dto.genre?.ifBlank { "Electronic" } ?: "Unknown",
                    durationMs = dto.duration.coerceAtLeast(0L) * 1000L,
                    contentUri = "$host/v1/tracks/${dto.id}/stream?app_name=$APP_NAME",
                    artworkUri = artwork,
                    source = TrackSource.ONLINE,
                    providerId = PROVIDER_ID,
                    providerName = "Audius",
                    isPublicDomainDemo = false,
                    playCount = dto.playCount
                )
            }
        }
    }

    private fun fetchPlaylists(url: String): List<OnlinePlaylistCard> {
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .build()
        return runCatching {
            okHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use emptyList()
                val body = response.body?.string() ?: return@use emptyList()
                json.decodeFromString<AudiusPlaylistsResponse>(body).data.map { dto ->
                    OnlinePlaylistCard(
                        id = dto.id,
                        title = dto.playlistName,
                        owner = dto.user?.name ?: "Audius Creator",
                        trackCount = 0,
                        artworkUrl = dto.artwork?.medium ?: dto.artwork?.small,
                        providerId = PROVIDER_ID
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    companion object {
        const val PROVIDER_ID = "audius_open"
        private const val APP_NAME = "SONIQAndroid"
    }
}
