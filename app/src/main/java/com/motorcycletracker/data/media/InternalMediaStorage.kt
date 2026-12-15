package com.motorcycletracker.data.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

object InternalMediaStorage {
    private const val MEDIA_DIRECTORY = "images"
    private const val MAX_SIZE = 512
    private const val WEBP_QUALITY = 82

    fun saveWebp(context: Context, uri: Uri, prefix: String = "media"): String {
        val input = context.contentResolver.openInputStream(uri)
            ?: throw IllegalArgumentException("Cannot open selected image")
        val source = input.use { BitmapFactory.decodeStream(it) }
            ?: throw IllegalArgumentException("Unsupported image format")
        val scale = minOf(
            MAX_SIZE.toFloat() / source.width,
            MAX_SIZE.toFloat() / source.height,
            1f
        )
        val width = (source.width * scale).toInt().coerceAtLeast(1)
        val height = (source.height * scale).toInt().coerceAtLeast(1)
        val scaled = if (scale < 1f) {
            Bitmap.createScaledBitmap(source, width, height, true)
        } else {
            source
        }
        val dir = File(context.filesDir, MEDIA_DIRECTORY).apply { mkdirs() }
        val safePrefix = prefix.filter { it.isLetterOrDigit() }.ifBlank { "media" }.take(24)
        val name = "${safePrefix}_${UUID.randomUUID()}.webp"
        val file = File(dir, name)
        FileOutputStream(file).use { output ->
            if (!scaled.compress(Bitmap.CompressFormat.WEBP_LOSSY, WEBP_QUALITY, output)) {
                throw IllegalStateException("Cannot compress image")
            }
            output.flush()
        }
        if (scaled !== source) scaled.recycle()
        source.recycle()
        return name
    }

    fun resolve(context: Context, mediaRef: String?): File? {
        if (mediaRef.isNullOrBlank() ||
            mediaRef.contains("..") ||
            mediaRef.contains('/') ||
            mediaRef.contains('\\')
        ) return null
        val file = File(File(context.filesDir, MEDIA_DIRECTORY), mediaRef)
        return file.takeIf { it.isFile }
    }

    fun delete(context: Context, mediaRef: String?) {
        resolve(context, mediaRef)?.delete()
    }
}
