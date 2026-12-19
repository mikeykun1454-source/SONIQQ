package com.soniq.music.streaming

import com.soniq.music.domain.model.ProviderResult
import com.soniq.music.domain.model.StreamingHomeFeed
import com.soniq.music.domain.model.StreamingProviderInfo
import com.soniq.music.domain.model.Track

/**
 * Common contract implemented by every legal online streaming provider in SONIQ.
 * Providers must only use official APIs, authorized SDKs, licensed catalogs,
 * or user-authorized HTTPS streams.
 */
interface StreamingProvider {
    val id: String
    val info: StreamingProviderInfo

    fun currentInfo(): StreamingProviderInfo = info

    suspend fun checkAvailability(): Boolean

    suspend fun getHomeFeed(): StreamingHomeFeed

    suspend fun searchTracks(query: String): ProviderResult<List<Track>>

    suspend fun resolveStreamUrl(track: Track): ProviderResult<String>

    fun saveApiKey(apiKey: String) {}

    fun disconnect() {}
}
