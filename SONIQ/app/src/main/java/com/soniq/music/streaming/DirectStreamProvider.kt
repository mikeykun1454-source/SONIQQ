package com.soniq.music.streaming

import com.soniq.music.core.util.FormatUtils
import com.soniq.music.domain.model.ProviderAuthState
import com.soniq.music.domain.model.ProviderResult
import com.soniq.music.domain.model.StreamingHomeFeed
import com.soniq.music.domain.model.StreamingProviderInfo
import com.soniq.music.domain.model.Track
import com.soniq.music.domain.model.TrackSource
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Transparently labeled direct-stream / public-domain demo catalog placeholder.
 * Never fakes commercial streaming tracks; allows playing user-authorized direct HTTPS
 * audio streams (e.g. MP3/AAC/FLAC/OGG streams or internet radio stations).
 */
@Singleton
class DirectStreamProvider @Inject constructor() : StreamingProvider {

    override val id: String = PROVIDER_ID

    override val info: StreamingProviderInfo = StreamingProviderInfo(
        id = PROVIDER_ID,
        name = "Direct HTTPS Streams",
        subtitle = "Play your own authorized HTTPS audio URLs or public-domain test feeds.",
        websiteUrl = "https://github.com",
        requiresCredentials = false,
        authState = ProviderAuthState.NO_AUTH_REQUIRED,
        isLegalOpenCatalog = true,
        setupSteps = listOf(
            "Paste any legal, direct HTTPS audio stream URL (.mp3, .aac, .ogg, .flac, or .m3u8).",
            "SONIQ validates HTTPS before playback and never downloads or bypasses DRM."
        )
    )

    override suspend fun checkAvailability(): Boolean = true

    override suspend fun getHomeFeed(): StreamingHomeFeed {
        return StreamingHomeFeed(
            provider = info,
            trendingTracks = emptyList(),
            notice = "Use 'Play Direct HTTPS URL' below to stream your own licensed audio URLs, Icecast stations, or public-domain recordings. No fabricated catalog entries are displayed."
        )
    }

    override suspend fun searchTracks(query: String): ProviderResult<List<Track>> {
        return ProviderResult.Success(
            data = emptyList(),
            notice = "Direct HTTPS Streams plays user-supplied URLs only."
        )
    }

    override suspend fun resolveStreamUrl(track: Track): ProviderResult<String> {
        return if (FormatUtils.isValidHttpsUrl(track.contentUri)) {
            ProviderResult.Success(track.contentUri)
        } else {
            ProviderResult.Error("Only valid HTTPS stream URLs are permitted.")
        }
    }

    fun buildDirectTrack(title: String, artist: String, url: String): Track? {
        if (!FormatUtils.isValidHttpsUrl(url)) return null
        val safeUrl = url.trim()
        return Track(
            id = "direct_${safeUrl.hashCode()}",
            title = title.trim().ifBlank { "Direct Stream" },
            artist = artist.trim().ifBlank { "Custom HTTPS Source" },
            album = "Direct Stream",
            genre = "Stream",
            durationMs = 0L,
            contentUri = safeUrl,
            source = TrackSource.ONLINE,
            providerId = PROVIDER_ID,
            providerName = "Direct HTTPS",
            isPublicDomainDemo = true
        )
    }

    companion object {
        const val PROVIDER_ID = "direct_https"
    }
}
