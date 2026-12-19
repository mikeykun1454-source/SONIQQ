package com.soniq.music.database

import android.content.Context
import android.net.Uri
import com.soniq.music.database.entity.CustomEqPresetEntity
import com.soniq.music.database.entity.ExcludedFolderEntity
import com.soniq.music.database.entity.FavoriteEntity
import com.soniq.music.database.entity.LyricsEntity
import com.soniq.music.database.entity.PlaylistEntity
import com.soniq.music.database.entity.PlaylistTrackCrossRef
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class BackupPlaylist(
    val name: String,
    val description: String = "",
    val artworkUri: String? = null,
    val createdAtMs: Long,
    val trackIds: List<String> = emptyList()
)

@Serializable
data class BackupEqPreset(
    val id: String,
    val name: String,
    val bandLevelsCsv: String,
    val bassBoostStrength: Int,
    val virtualizerStrength: Int
)

@Serializable
data class BackupLyrics(
    val trackId: String,
    val plainText: String,
    val sourceLabel: String
)

@Serializable
data class SoniqBackupPayload(
    val schemaVersion: Int = 1,
    val exportedAtMs: Long,
    val appVersion: String = "1.0.0",
    val favorites: List<String> = emptyList(),
    val playlists: List<BackupPlaylist> = emptyList(),
    val excludedFolders: List<String> = emptyList(),
    val customEqPresets: List<BackupEqPreset> = emptyList(),
    val lyrics: List<BackupLyrics> = emptyList()
)

@Singleton
class BackupManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val database: SoniqDatabase,
    private val json: Json
) {

    suspend fun exportToUri(destinationUri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val favorites = database.favoriteDao().getAllFavorites().map { it.trackId }
            val playlists = database.playlistDao().getAllPlaylists()
            val crossRefs = database.playlistDao().getAllCrossRefs()
                .groupBy { it.playlistId }
                .mapValues { entry -> entry.value.sortedBy { it.position }.map { it.trackId } }
            val excludedFolders = database.folderDao().getAllExcluded().map { it.folderPath }
            val eqPresets = database.eqPresetDao().getAll().map {
                BackupEqPreset(
                    id = it.id,
                    name = it.name,
                    bandLevelsCsv = it.bandLevelsCsv,
                    bassBoostStrength = it.bassBoostStrength,
                    virtualizerStrength = it.virtualizerStrength
                )
            }
            val lyrics = database.lyricsDao().getAll().map {
                BackupLyrics(it.trackId, it.plainText, it.sourceLabel)
            }

            val payload = SoniqBackupPayload(
                exportedAtMs = System.currentTimeMillis(),
                favorites = favorites,
                playlists = playlists.map {
                    BackupPlaylist(
                        name = it.name,
                        description = it.description,
                        artworkUri = it.artworkUri,
                        createdAtMs = it.createdAtMs,
                        trackIds = crossRefs[it.id].orEmpty()
                    )
                },
                excludedFolders = excludedFolders,
                customEqPresets = eqPresets,
                lyrics = lyrics
            )

            val serialized = json.encodeToString(payload)
            context.contentResolver.openOutputStream(destinationUri)?.use { stream ->
                stream.write(serialized.toByteArray(Charsets.UTF_8))
                stream.flush()
            } ?: error("Unable to open destination file for writing.")

            "Exported ${playlists.size} playlists, ${favorites.size} favorites, and ${eqPresets.size} EQ presets."
        }
    }

    suspend fun importFromUri(sourceUri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val raw = context.contentResolver.openInputStream(sourceUri)?.use { stream ->
                stream.bufferedReader(Charsets.UTF_8).readText()
            } ?: error("Unable to open backup file for reading.")

            require(raw.length < 20_000_000) { "Backup file exceeds safe size limit." }
            val payload = json.decodeFromString<SoniqBackupPayload>(raw)
            val now = System.currentTimeMillis()

            payload.favorites.forEach { trackId ->
                if (trackId.isNotBlank()) {
                    database.favoriteDao().insert(FavoriteEntity(trackId = trackId, addedAtMs = now))
                }
            }

            payload.excludedFolders.forEach { path ->
                if (path.isNotBlank()) {
                    database.folderDao().exclude(ExcludedFolderEntity(folderPath = path, addedAtMs = now))
                }
            }

            payload.customEqPresets.forEach { preset ->
                database.eqPresetDao().upsert(
                    CustomEqPresetEntity(
                        id = preset.id,
                        name = preset.name,
                        bandLevelsCsv = preset.bandLevelsCsv,
                        bassBoostStrength = preset.bassBoostStrength,
                        virtualizerStrength = preset.virtualizerStrength,
                        createdAtMs = now
                    )
                )
            }

            payload.lyrics.forEach { lyric ->
                database.lyricsDao().upsert(
                    LyricsEntity(
                        trackId = lyric.trackId,
                        plainText = lyric.plainText,
                        sourceLabel = lyric.sourceLabel,
                        updatedAtMs = now
                    )
                )
            }

            var restoredPlaylists = 0
            payload.playlists.forEach { bp ->
                val newId = database.playlistDao().insertPlaylist(
                    PlaylistEntity(
                        name = bp.name.ifBlank { "Imported Playlist" },
                        description = bp.description,
                        artworkUri = bp.artworkUri,
                        createdAtMs = bp.createdAtMs,
                        updatedAtMs = now,
                        isLocal = true
                    )
                )
                bp.trackIds.forEachIndexed { idx, trackId ->
                    database.playlistDao().insertCrossRef(
                        PlaylistTrackCrossRef(
                            playlistId = newId,
                            trackId = trackId,
                            position = idx,
                            addedAtMs = now
                        )
                    )
                }
                restoredPlaylists++
            }

            "Restored $restoredPlaylists playlists, ${payload.favorites.size} favorites, and ${payload.customEqPresets.size} EQ presets."
        }
    }
}
