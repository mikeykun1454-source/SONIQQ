package com.soniq.music.data.repository

import com.soniq.music.data.local.LyricsParser
import com.soniq.music.database.SoniqDatabase
import com.soniq.music.database.entity.LyricsEntity
import com.soniq.music.domain.model.LyricsData
import com.soniq.music.domain.model.Track
import com.soniq.music.domain.repository.LyricsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
private data class LrcLibResponse(
    val plainLyrics: String? = null,
    val syncedLyrics: String? = null
)

/**
 * Lyrics repository supporting user-added lyrics, LRC synced parsing, and
 * optional lookup via the public community LRCLIB HTTPS API (https://lrclib.net).
 * Respects permissions and never scrapes unauthorized sites.
 */
@Singleton
class LyricsRepositoryImpl @Inject constructor(
    database: SoniqDatabase,
    private val okHttpClient: OkHttpClient,
    private val json: Json
) : LyricsRepository {

    private val lyricsDao = database.lyricsDao()

    override suspend fun getLyrics(track: Track): LyricsData? = withContext(Dispatchers.IO) {
        val stored = lyricsDao.getByTrackId(track.id) ?: return@withContext null
        val synced = LyricsParser.parseLrc(stored.plainText)
        LyricsData(
            trackId = track.id,
            plainText = stored.plainText,
            syncedLines = synced,
            sourceLabel = stored.sourceLabel,
            isSynced = synced.isNotEmpty()
        )
    }

    override suspend fun saveUserLyrics(
        trackId: String,
        plainText: String,
        sourceLabel: String
    ) = withContext(Dispatchers.IO) {
        lyricsDao.upsert(
            LyricsEntity(
                trackId = trackId,
                plainText = plainText.trim(),
                sourceLabel = sourceLabel,
                updatedAtMs = System.currentTimeMillis()
            )
        )
    }

    override suspend fun lookupAuthorizedLyrics(track: Track): Result<LyricsData?> =
        withContext(Dispatchers.IO) {
            runCatching {
                val trackEncoded = URLEncoder.encode(track.title, "UTF-8")
                val artistEncoded = URLEncoder.encode(track.artist, "UTF-8")
                val durationSec = (track.durationMs / 1000L).coerceAtLeast(0L)
                val url = "https://lrclib.net/api/get?track_name=$trackEncoded&artist_name=$artistEncoded&duration=$durationSec"

                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", "SONIQ-Android/1.0.0")
                    .build()

                okHttpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@use null
                    val body = response.body?.string() ?: return@use null
                    val parsed = json.decodeFromString<LrcLibResponse>(body)
                    val chosen = parsed.syncedLyrics?.takeIf { it.isNotBlank() }
                        ?: parsed.plainLyrics?.takeIf { it.isNotBlank() }
                        ?: return@use null

                    saveUserLyrics(track.id, chosen, "LRCLIB")
                    val synced = LyricsParser.parseLrc(chosen)
                    LyricsData(
                        trackId = track.id,
                        plainText = chosen,
                        syncedLines = synced,
                        sourceLabel = "LRCLIB",
                        isSynced = synced.isNotEmpty()
                    )
                }
            }
        }

    override suspend fun deleteLyrics(trackId: String) = withContext(Dispatchers.IO) {
        lyricsDao.delete(trackId)
    }
}
