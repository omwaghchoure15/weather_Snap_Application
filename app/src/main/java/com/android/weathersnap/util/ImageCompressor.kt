package com.android.weathersnap.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton

data class CompressionResult(
    val compressedFile: File,
    val originalSizeBytes: Long,
    val compressedSizeBytes: Long,
)

@Singleton
class ImageCompressor @Inject constructor(
    @dagger.hilt.android.qualifiers.ApplicationContext private val context: Context,
) {
    /**
     * Compresses [sourceFile] to JPEG at [quality]% and saves it alongside the original.
     * Returns both sizes for display in the UI and saved reports.
     */
    suspend fun compress(
        sourceFile: File,
        quality: Int = 60,
        maxWidthPx: Int = 1280,
    ): CompressionResult = withContext(Dispatchers.IO) {
        val originalSize = sourceFile.length()

        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(sourceFile.absolutePath, options)

        val sampleSize = calculateInSampleSize(options, maxWidthPx, maxWidthPx)
        val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val bitmap = BitmapFactory.decodeFile(sourceFile.absolutePath, decodeOptions)

        val compressedFile = File(
            context.filesDir,
            "compressed_${System.currentTimeMillis()}.jpg"
        )
        FileOutputStream(compressedFile).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
        }
        bitmap.recycle()

        CompressionResult(
            compressedFile      = compressedFile,
            originalSizeBytes   = originalSize,
            compressedSizeBytes = compressedFile.length(),
        )
    }

    private fun calculateInSampleSize(
        options: BitmapFactory.Options,
        reqWidth: Int,
        reqHeight: Int,
    ): Int {
        val (height, width) = options.outHeight to options.outWidth
        var inSampleSize = 1
        if (height > reqHeight || width > reqWidth) {
            val halfHeight = height / 2
            val halfWidth  = width  / 2
            while (halfHeight / inSampleSize >= reqHeight && halfWidth / inSampleSize >= reqWidth) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }
}

fun Long.toReadableSize(): String = when {
    this < 1024            -> "$this B"
    this < 1024 * 1024     -> "${"%.1f".format(this / 1024.0)} KB"
    else                   -> "${"%.2f".format(this / (1024.0 * 1024.0))} MB"
}
