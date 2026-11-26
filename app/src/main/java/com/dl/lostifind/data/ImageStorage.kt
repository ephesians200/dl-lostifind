package com.dl.lostifind.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/**
 * Handles turning a picked photo Uri into a small, correctly-oriented JPEG
 * saved on internal storage — instead of dumping the full-resolution bytes
 * into SharedPreferences as base64 (which doesn't scale and slows down every
 * read of the posts list).
 */
object ImageStorage {

    private const val MAX_DIMENSION = 1080
    private const val JPEG_QUALITY  = 80
    private const val IMAGE_DIR     = "post_images"

    /**
     * Reads [uri], downsizes it so its longest side is at most [MAX_DIMENSION]px,
     * fixes its rotation using EXIF data, compresses it to JPEG, and saves it to
     * this app's internal storage. Returns a "file://" path suitable for Coil,
     * or null if anything goes wrong.
     */
    fun saveCompressedImage(context: Context, uri: Uri): String? {
        return try {
            val resolver = context.contentResolver

            // Decode just the bounds first so we can pick an efficient sample size
            // rather than loading the full-resolution bitmap into memory.
            val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, boundsOptions)
            }
            val (w, h) = boundsOptions.outWidth to boundsOptions.outHeight
            if (w <= 0 || h <= 0) return null

            var sampleSize = 1
            while ((w / sampleSize) > MAX_DIMENSION * 2 || (h / sampleSize) > MAX_DIMENSION * 2) {
                sampleSize *= 2
            }

            val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val rawBitmap = resolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOptions)
            } ?: return null

            // Correct orientation using EXIF data (camera photos are frequently
            // stored sideways/upside-down without this).
            val rotationDegrees = resolver.openInputStream(uri)?.use { stream ->
                val exif = ExifInterface(stream)
                when (exif.getAttributeInt(
                    ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL
                )) {
                    ExifInterface.ORIENTATION_ROTATE_90  -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            } ?: 0f

            val rotated = if (rotationDegrees != 0f) {
                val matrix = Matrix().apply { postRotate(rotationDegrees) }
                Bitmap.createBitmap(rawBitmap, 0, 0, rawBitmap.width, rawBitmap.height, matrix, true)
                    .also { if (it !== rawBitmap) rawBitmap.recycle() }
            } else rawBitmap

            // Final downscale to the target max dimension.
            val scale = minOf(1f, MAX_DIMENSION.toFloat() / maxOf(rotated.width, rotated.height))
            val finalBitmap = if (scale < 1f) {
                Bitmap.createScaledBitmap(
                    rotated,
                    (rotated.width * scale).toInt().coerceAtLeast(1),
                    (rotated.height * scale).toInt().coerceAtLeast(1),
                    true
                ).also { if (it !== rotated) rotated.recycle() }
            } else rotated

            val dir = File(context.filesDir, IMAGE_DIR).apply { mkdirs() }
            val file = File(dir, "img_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}.jpg")
            FileOutputStream(file).use { out ->
                finalBitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
            }
            finalBitmap.recycle()

            "file://${file.absolutePath}"
        } catch (e: Exception) {
            null
        }
    }

    /** Deletes a previously-saved image file, if [imagePath] points to one. */
    fun deleteImage(imagePath: String?) {
        if (imagePath == null || !imagePath.startsWith("file://")) return
        try {
            File(Uri.parse(imagePath).path ?: return).let { if (it.exists()) it.delete() }
        } catch (e: Exception) {
            // Best-effort cleanup — not worth surfacing an error for.
        }
    }

    /**
     * Resolves a stored [Post.image] value into a model Coil's AsyncImage can
     * actually load. Coil doesn't reliably fetch a raw "file://" *String* across
     * all versions/configurations — passing a [File] object instead uses Coil's
     * built-in FileFetcher, which works consistently. Falls back to returning the
     * raw string for any older, pre-migration base64 data URIs that may still be
     * saved on a device from before this app moved to file-based image storage.
     */
    fun imageModel(imagePath: String?): Any? {
        if (imagePath.isNullOrBlank()) return null
        return if (imagePath.startsWith("file://")) {
            File(Uri.parse(imagePath).path ?: imagePath.removePrefix("file://"))
        } else {
            imagePath
        }
    }
}
