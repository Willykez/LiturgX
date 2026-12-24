package com.willykez.liturgx.data.sharing

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import android.os.Build
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

/**
 * Safely renders hardware-backed Compose graphics-layer bitmaps to software ARGB_8888 bitmaps,
 * caches high-resolution PNGs, and shares them via a FileProvider content:// URI.
 */
object ImageShareUtils {

    private const val CACHE_DIR = "images"
    private const val FILE_NAME = "reading_card_share.png"

    /** Ensures PNG compression receives a crisp software ARGB_8888 bitmap on every API level. */
    fun toSoftwareBitmap(source: Bitmap): Bitmap {
        val isHardware = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            source.config == Bitmap.Config.HARDWARE
        if (!isHardware && source.config == Bitmap.Config.ARGB_8888) {
            return source
        }
        return source.copy(Bitmap.Config.ARGB_8888, false) ?: run {
            val out = Bitmap.createBitmap(
                source.width.coerceAtLeast(1),
                source.height.coerceAtLeast(1),
                Bitmap.Config.ARGB_8888,
            )
            Canvas(out).drawBitmap(source, 0f, 0f, null)
            out
        }
    }

    /** Reused filename means each share overwrites the previous image cleanly without cache bloat. */
    fun saveBitmapToCache(context: Context, bitmap: Bitmap): Uri? {
        return try {
            val software = toSoftwareBitmap(bitmap)
            val cachePath = File(context.cacheDir, CACHE_DIR).apply { mkdirs() }
            val file = File(cachePath, FILE_NAME)
            FileOutputStream(file).use { out ->
                software.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            if (software !== bitmap) software.recycle()
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        } catch (_: Exception) {
            null
        }
    }

    fun shareImageUri(context: Context, uri: Uri) {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Shiriki Somo kama Picha"))
    }
}
