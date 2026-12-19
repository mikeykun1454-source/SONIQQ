package com.soniq.music.streaming

import com.soniq.music.database.SoniqDatabase
import com.soniq.music.database.entity.toDomain
import com.soniq.music.domain.model.ProviderResult
import com.soniq.music.domain.model.StreamingHomeFeed
import com.soniq.music.domain.model.StreamingProviderInfo
import com.soniq.music.domain.model.Track
import com.soniq.music.domain.repository.StreamingRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class StreamingRepositoryImpl @Inject constructor(
    audiusProvider: AudiusOpenProvider,
    jamendoProvider: JamendoAuthorizedProvider,
    private val directStreamProvider: DirectStreamProvider,
    database: SoniqDatabase
) : StreamingRepository {

    private val providers: List<StreamingProvider> = listOf(
        audiusProvider,
        jamendoProvider,
        directStreamProvider
    )

    private val trackDao = database.trackDao()
    private val favoriteDao = database.favoriteDao()

    override fun getProviders(): List<StreamingProviderInfo> =
        providers.map { it.currentInfo() }

    private fun findProvider(providerId: String): StreamingProvider =
        providers.firstOrNull { it.id == providerId } ?: providers.first()

    override suspend fun getHomeFeed(providerId: String): StreamingHomeFeed =
        findProvider(providerId).getHomeFeed()

    override suspend fun search(providerId: String, query: String): ProviderResult<List<Track>> =
        findProvider(providerId).searchTracks(query)

    override suspend fun resolveStreamUrl(providerId: String, track: Track): ProviderResult<String> =
        findProvider(providerId).resolveStreamUrl(track)

    override fun saveProviderApiKey(providerId: String, apiKey: String) {
        findProvider(providerId).saveApiKey(apiKey)
    }

    override fun disconnectProvider(providerId: String) {
        findProvider(providerId).disconnect()
    }

    override fun observeRecentlyPlayedOnline(limit: Int): Flow<List<Track>> = combine(
        trackDao.observeRecentlyPlayedOnline(limit),
        favoriteDao.observeFavoriteIds()
    ) { entities, favIds ->
        val favSet = favIds.toSet()
        entities.map { it.toDomain(isFavorite = favSet.contains(it.id)) }
    }

    override fun observeOnlineFavorites(): Flow<List<Track>> =
        combine(
            trackDao.observeFavoriteOnlineTracks(),
            favoriteDao.observeFavoriteIds()
        ) { entities, _ ->
            entities.map { it.toDomain(isFavorite = true) }
        }

    override suspend fun createDirectStreamTrack(title: String, artist: String, url: String): Track? =
        directStreamProvider.buildDirectTrack(title, artist, url)
}
