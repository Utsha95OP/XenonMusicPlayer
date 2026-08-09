package app.symfonik.music.player.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import coil.request.ImageRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

object ArtworkLoader {

    suspend fun loadBitmap(context: Context, uriString: String?): Bitmap? = withContext(Dispatchers.IO) {
        if (uriString == null) return@withContext null
        try {
            when {
                uriString.startsWith("content://") -> {
                    context.contentResolver.openInputStream(Uri.parse(uriString))?.use { input ->
                        BitmapFactory.decodeStream(input)
                    }
                }
                uriString.startsWith("http") -> null // Let Coil handle
                else -> {
                    val file = File(uriString)
                    if (file.exists()) BitmapFactory.decodeFile(file.absolutePath) else null
                }
            }
        } catch (e: Exception) {
            null
        }
    }

    fun buildCoilRequest(context: Context, data: Any?, size: Int = 512): ImageRequest {
        return ImageRequest.Builder(context)
            .data(data)
            .size(size)
            .crossfade(true)
            .build()
    }

    fun extractPalette(bitmap: Bitmap?): androidx.palette.graphics.Palette? {
        if (bitmap == null) return null
        return try {
            androidx.palette.graphics.Palette.from(bitmap).generate()
        } catch (_: Exception) { null }
    }
}
