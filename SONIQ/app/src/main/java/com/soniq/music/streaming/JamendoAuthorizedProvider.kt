package com.soniq.music.streaming

import com.soniq.music.BuildConfig
import com.soniq.music.core.security.SecureCredentialStore
import com.soniq.music.core.util.FormatUtils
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
private data class JamendoResponse(val results: List<JamendoTrackDto> = emptyList())

@Serializable
private data class JamendoTrackDto(
    val id: String,
    val name: String = "Untitled",
    val duration: Long = 0L,
    @SerialName("artist_name") val artistName: String = "Unknown Artist",
    @SerialName("album_name") val albumName: String = "Jamendo Album",
    @SerialName("album_image") val albumImage: String? = null,
    val image: String? = null,
    val audio: String = ""
)

/**
 * Official Jamendo API v3.0 provider for Creative Commons licensed music.
 * Requires the user's own Jamendo Client ID (never hardcoded in source).
 */
@Singleton
class JamendoAuthorizedProvider @Inject constructor(
    private val okHttpClient: OkHttpClient,
    private val json: Json,
    private val credentialStore: SecureCredentialStore
) : StreamingProvider {

    override val id: String = PROVIDER_ID

    private val setupSteps = listOf(
        "Create a free developer account at https://developer.jamendo.com.",
        "Register an application to receive your official Client ID.",
        "Open Provider Setup in SONIQ and paste your Client ID (stored encrypted via Android Keystore)."
    )

    override val info: StreamingProviderInfo
        get() = currentInfo()

    private fun resolveClientId(): String? {
        return credentialStore.getApiKey(PROVIDER_ID)
            ?: BuildConfig.JAMENDO_CLIENT_ID.takeIf { it.isNotBlank() }
    }

    override fun currentInfo(): StreamingProviderInfo {
        val configured = !resolveClientId().isNullOrBlank()
        return StreamingProviderInfo(
            id = PROVIDER_ID,
            name = "Jamendo (Licensed API v3.0)",
            subtitle = "Creative Commons catalog requiring your official Jamendo Client ID.",
            websiteUrl = "https://developer.jamendo.com",
            requiresCredentials = true,
            authState = if (configured) ProviderAuthState.CONFIGURED else ProviderAuthState.NEEDS_SETUP,
            isLegalOpenCatalog = true,
            setupSteps = setupSteps
        )
    }

    override suspend fun checkAvailability(): Boolean = !resolveClientId().isNullOrBlank()

    override suspend fun getHomeFeed(): StreamingHomeFeed = withContext(Dispatchers.IO) {
        val clientId = resolveClientId()
        if (clientId.isNullOrBlank()) {
            return@withContext StreamingHomeFeed(
                provider = currentInfo(),
                error = "Jamendo Client ID is not configured yet. Follow Provider Setup to connect your developer key."
            )
        }
        try {
            val encodedId = URLEncoder.encode(clientId, "UTF-8")
            val url = "https://api.jamendo.com/v3.0/tracks/?client_id=$encodedId&format=json&limit=20&order=popularity_week"
            val tracks = fetchTracks(url)
            StreamingHomeFeed(
                provider = currentInfo(),
                trendingTracks = tracks,
                notice = "Loaded licensed Creative Commons tracks from Jamendo API v3.0."
            )
        } catch (e: Exception) {
            StreamingHomeFeed(
                provider = currentInfo(),
                error = "Failed to load Jamendo catalog: ${e.message ?: "Network error"}"
            )
        }
    }

    override suspend fun searchTracks(query: String): ProviderResult<List<Track>> =
        withContext(Dispatchers.IO) {
            val clientId = resolveClientId()
            if (clientId.isNullOrBlank()) {
                return@withContext ProviderResult.NeedsSetup(
                    message = "Configure your Jamendo Client ID in Provider Setup to search.",
                    setupSteps = setupSteps
                )
            }
            val clean = query.trim()
            if (clean.isEmpty()) return@withContext ProviderResult.Success(emptyList())
            try {
                val encodedId = URLEncoder.encode(clientId, "UTF-8")
                val encodedQuery = URLEncoder.encode(clean, "UTF-8")
                val url = "https://api.jamendo.com/v3.0/tracks/?client_id=$encodedId&format=json&limit=25&search=$encodedQuery"
                ProviderResult.Success(fetchTracks(url))
            } catch (e: Exception) {
                ProviderResult.Error("Jamendo search failed: ${e.message ?: "Network error"}")
            }
        }

    override suspend fun resolveStreamUrl(track: Track): ProviderResult<String> {
        return if (FormatUtils.isValidHttpsUrl(track.contentUri)) {
            ProviderResult.Success(track.contentUri)
        } else {
            ProviderResult.Error("Invalid or non-HTTPS Jamendo stream URL.")
        }
    }

    override fun saveApiKey(apiKey: String) {
        credentialStore.saveApiKey(PROVIDER_ID, apiKey)
    }

    override fun disconnect() {
        credentialStore.clearProvider(PROVIDER_ID)
    }

    private fun fetchTracks(url: String): List<Track> {
        val request = Request.Builder().url(url).build()
        okHttpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("HTTP ${response.code}")
            val body = response.body?.string() ?: return emptyList()
            val parsed = json.decodeFromString<JamendoResponse>(body)
            return parsed.results
                .filter { FormatUtils.isValidHttpsUrl(it.audio) }
                .map { dto ->
                    Track(
                        id = "jamendo_${dto.id}",
                        title = dto.name,
                        artist = dto.artistName,
                        album = dto.albumName,
                        genre = "Creative Commons",
                        durationMs = dto.duration.coerceAtLeast(0L) * 1000L,
                        contentUri = dto.audio,
                        artworkUri = dto.albumImage ?: dto.image,
                        source = TrackSource.ONLINE,
                        providerId = PROVIDER_ID,
                        providerName = "Jamendo",
                        isPublicDomainDemo = false
                    )
                }
        }
    }

    companion object {
        const val PROVIDER_ID = "jamendo_api"
    }
}
