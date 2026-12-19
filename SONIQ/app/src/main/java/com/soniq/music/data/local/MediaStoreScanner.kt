package com.soniq.music.data.local

import android.content.ContentUris
import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import com.soniq.music.database.entity.TrackEntity
import com.soniq.music.domain.model.TrackSource
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MediaStoreScanner @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val albumArtBaseUri = Uri.parse("content://media/external/audio/albumart")

    suspend fun scanAudioFiles(
        minDurationSec: Int,
        excludedFolders: Set<String>
    ): List<TrackEntity> = withContext(Dispatchers.IO) {
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }

        val projection = buildList {
            add(MediaStore.Audio.Media._ID)
            add(MediaStore.Audio.Media.TITLE)
            add(MediaStore.Audio.Media.ARTIST)
            add(MediaStore.Audio.Media.ALBUM)
            add(MediaStore.Audio.Media.ALBUM_ID)
            add(MediaStore.Audio.Media.DURATION)
            add(MediaStore.Audio.Media.DATA)
            add(MediaStore.Audio.Media.SIZE)
            add(MediaStore.Audio.Media.MIME_TYPE)
            add(MediaStore.Audio.Media.TRACK)
            add(MediaStore.Audio.Media.YEAR)
            add(MediaStore.Audio.Media.DATE_ADDED)
            add(MediaStore.Audio.Media.DATE_MODIFIED)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                add(MediaStore.Audio.Media.GENRE)
                add(MediaStore.Audio.Media.BITRATE)
            }
        }.toTypedArray()

        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} >= ?"
        val selectionArgs = arrayOf((minDurationSec.coerceAtLeast(1) * 1000L).toString())
        val sortOrder = "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"

        val tracks = mutableListOf<TrackEntity>()
        val normalizedExcluded = excludedFolders.map { it.trimEnd('/').lowercase() }.toSet()

        context.contentResolver.query(
            collection,
            projection,
            selection,
            selectionArgs,
            sortOrder
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
            val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val dataCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)
            val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
            val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
            val trackNumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TRACK)
            val yearCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.YEAR)
            val dateAddedCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
            val dateModCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_MODIFIED)
            val genreCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                cursor.getColumnIndex(MediaStore.Audio.Media.GENRE)
            } else -1
            val bitrateCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                cursor.getColumnIndex(MediaStore.Audio.Media.BITRATE)
            } else -1

            while (cursor.moveToNext()) {
                val mediaId = cursor.getLong(idCol)
                val contentUri = ContentUris.withAppendedId(collection, mediaId)
                val rawPath = cursor.getString(dataCol).orEmpty()
                val folderPath = rawPath.substringBeforeLast('/', "").ifBlank { "Internal Storage" }
                val folderName = folderPath.substringAfterLast('/').ifBlank { "Music" }

                if (normalizedExcluded.contains(folderPath.trimEnd('/').lowercase())) {
                    continue
                }

                val fallbackTitle = File(rawPath).nameWithoutExtension.ifBlank { "Unknown Track" }
                val title = cursor.getString(titleCol)?.takeIf { it.isNotBlank() && it != "<unknown>" }
                    ?: fallbackTitle
                val artist = cursor.getString(artistCol)?.takeIf { it.isNotBlank() && it != "<unknown>" }
                    ?: "Unknown Artist"
                val album = cursor.getString(albumCol)?.takeIf { it.isNotBlank() && it != "<unknown>" }
                    ?: "Unknown Album"
                val albumId = cursor.getLong(albumIdCol)
                val artworkUri = if (albumId > 0L) {
                    ContentUris.withAppendedId(albumArtBaseUri, albumId).toString()
                } else null
                val genre = if (genreCol >= 0) {
                    cursor.getString(genreCol)?.takeIf { it.isNotBlank() } ?: "Unknown"
                } else "Unknown"
                val bitrate = if (bitrateCol >= 0) cursor.getInt(bitrateCol) else 0

                tracks.add(
                    TrackEntity(
                        id = "local_$mediaId",
                        title = title.trim(),
                        artist = artist.trim(),
                        album = album.trim(),
                        genre = genre.trim(),
                        durationMs = cursor.getLong(durationCol).coerceAtLeast(0L),
                        contentUri = contentUri.toString(),
                        artworkUri = artworkUri,
                        folderPath = folderPath,
                        folderName = folderName,
                        fileSizeBytes = cursor.getLong(sizeCol).coerceAtLeast(0L),
                        mimeType = cursor.getString(mimeCol).orEmpty(),
                        bitrateBps = bitrate,
                        sampleRateHz = 0,
                        trackNumber = cursor.getInt(trackNumCol),
                        year = cursor.getInt(yearCol),
                        dateAddedSec = cursor.getLong(dateAddedCol),
                        dateModifiedSec = cursor.getLong(dateModCol),
                        source = TrackSource.LOCAL.name,
                        providerId = null,
                        providerName = "Local Device",
                        isPublicDomainDemo = false
                    )
                )
            }
        }
        tracks
    }

    /**
     * Reads embedded audio details (bitrate, sample rate, lyrics) on demand
     * without slowing down full-library scanning.
     */
    suspend fun readExtendedMetadata(contentUriString: String): ExtendedAudioMetadata =
        withContext(Dispatchers.IO) {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, Uri.parse(contentUriString))
                val bitrate = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)
                    ?.toIntOrNull() ?: 0
                val sampleRate = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_SAMPLERATE)
                        ?.toIntOrNull() ?: 0
                } else 0
                val genre = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_GENRE)
                ExtendedAudioMetadata(
                    bitrateBps = bitrate,
                    sampleRateHz = sampleRate,
                    genre = genre?.takeIf { it.isNotBlank() }
                )
            } catch (_: Exception) {
                ExtendedAudioMetadata()
            } finally {
                runCatching { retriever.release() }
            }
        }

    data class ExtendedAudioMetadata(
        val bitrateBps: Int = 0,
        val sampleRateHz: Int = 0,
        val genre: String? = null
    )
}
