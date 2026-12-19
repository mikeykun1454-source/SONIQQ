package com.soniq.music.player

import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import androidx.compose.ui.graphics.Color
import androidx.palette.graphics.Palette
import coil.ImageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AlbumArtColorExtractor @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val imageLoader = ImageLoader(context)
    private val cache = mutableMapOf<String, Color>()

    suspend fun extractAccentColor(artworkUri: String?): Color? = withContext(Dispatchers.IO) {
        if (artworkUri.isNullOrBlank()) return@withContext null
        cache[artworkUri]?.let { return@withContext it }

        val request = ImageRequest.Builder(context)
            .data(artworkUri)
            .allowHardware(false)
            .size(160)
            .build()

        val result = runCatching { imageLoader.execute(request) }.getOrNull()
        val drawable = (result as? SuccessResult)?.drawable as? BitmapDrawable
        val bitmap: Bitmap = drawable?.bitmap ?: return@withContext null

        val palette = Palette.from(bitmap).generate()
        val swatch = palette.vibrantSwatch
            ?: palette.lightVibrantSwatch
            ?: palette.dominantSwatch
            ?: palette.mutedSwatch

        val color = swatch?.rgb?.let { Color(it) }
        if (color != null) {
            cache[artworkUri] = color
        }
        color
    }
}
