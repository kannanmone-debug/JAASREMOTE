package com.example.jaasremote.data.preferences

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Safely copies, auto-orients via EXIF metadata, and downscales a user-picked Photo Picker
 * image into app-private storage (`filesDir/custom_remote_bg.jpg`, max 1440px) with zero
 * storage permissions required.
 */
object CustomBackgroundImageHelper {
    private const val FILE_NAME = "custom_remote_bg.jpg"
    private const val MAX_DIMENSION_PX = 1440

    data class ExifTransform(
        val rotationDegrees: Int = 0,
        val flipHorizontal: Boolean = false,
    )

    /** Pure EXIF orientation-to-rotation/mirror mapping for upright bitmap normalization. */
    fun exifTransformForOrientation(exifOrientation: Int): ExifTransform = when (exifOrientation) {
        ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> ExifTransform(0, flipHorizontal = true)
        ExifInterface.ORIENTATION_ROTATE_180 -> ExifTransform(180, flipHorizontal = false)
        ExifInterface.ORIENTATION_FLIP_VERTICAL -> ExifTransform(180, flipHorizontal = true)
        ExifInterface.ORIENTATION_TRANSPOSE -> ExifTransform(90, flipHorizontal = true)
        ExifInterface.ORIENTATION_ROTATE_90 -> ExifTransform(90, flipHorizontal = false)
        ExifInterface.ORIENTATION_TRANSVERSE -> ExifTransform(270, flipHorizontal = true)
        ExifInterface.ORIENTATION_ROTATE_270 -> ExifTransform(270, flipHorizontal = false)
        else -> ExifTransform(0, flipHorizontal = false)
    }

    suspend fun savePickedPhoto(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver

            // 1. Read EXIF orientation BEFORE decoding/compressing so portrait photos stay upright
            val exifOrientation = runCatching {
                resolver.openInputStream(uri)?.use { stream ->
                    ExifInterface(stream).getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL,
                    )
                }
            }.getOrNull() ?: ExifInterface.ORIENTATION_NORMAL
            val transform = exifTransformForOrientation(exifOrientation)

            // 2. Decode bounds + subsampled bitmap safely
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            val srcW = bounds.outWidth
            val srcH = bounds.outHeight
            if (srcW <= 0 || srcH <= 0) return@runCatching null

            var sampleSize = 1
            val maxSide = max(srcW, srcH)
            while (maxSide / (sampleSize * 2) >= MAX_DIMENSION_PX) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val decoded = resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return@runCatching null

            // 3. Apply EXIF Matrix rotation / horizontal mirror when present
            val oriented = if (transform.rotationDegrees != 0 || transform.flipHorizontal) {
                val matrix = Matrix().apply {
                    if (transform.rotationDegrees != 0) {
                        postRotate(transform.rotationDegrees.toFloat())
                    }
                    if (transform.flipHorizontal) {
                        postScale(-1f, 1f)
                    }
                }
                Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true).also {
                    if (it !== decoded) decoded.recycle()
                }
            } else {
                decoded
            }

            // 4. Downscale smoothly to MAX_DIMENSION_PX max side
            val finalBitmap = if (max(oriented.width, oriented.height) > MAX_DIMENSION_PX) {
                val scale = MAX_DIMENSION_PX.toFloat() / max(oriented.width, oriented.height).toFloat()
                val targetW = (oriented.width * scale).roundToInt().coerceAtLeast(1)
                val targetH = (oriented.height * scale).roundToInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(oriented, targetW, targetH, true).also {
                    if (it !== oriented) oriented.recycle()
                }
            } else {
                oriented
            }

            val outFile = File(context.filesDir, FILE_NAME)
            FileOutputStream(outFile).use { fos ->
                finalBitmap.compress(Bitmap.CompressFormat.JPEG, 90, fos)
            }
            finalBitmap.recycle()
            outFile.absolutePath
        }.getOrNull()
    }

    fun clearSavedPhoto(context: Context) {
        runCatching {
            File(context.filesDir, FILE_NAME).delete()
        }
    }
}
