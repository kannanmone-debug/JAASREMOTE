package com.example.jaasremote.data.preferences

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.LruCache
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
    private const val BLUR_MAX_DIMENSION_PX = 420
    private const val BLUR_MAX_RADIUS = 22

    private val blurredBitmapCache = object : LruCache<String, Bitmap>(16 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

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
            blurredBitmapCache.evictAll()
            File(context.filesDir, FILE_NAME).delete()
        }
    }

    fun clearBlurCache() {
        blurredBitmapCache.evictAll()
    }

    /**
     * Loads and blurs the background photo off the main thread on a downsampled copy (~420px max side),
     * cached by `path + lastModified + blurBucket` so dragging the BG Blur slider stays silky smooth
     * on all Android API levels without `Modifier.blur(`.
     */
    suspend fun loadBlurredPhotoBitmap(
        photoFile: File,
        blurPercent: Float,
    ): Bitmap? = withContext(Dispatchers.IO) {
        val safeBlur = blurPercent.coerceIn(0f, 1f)
        if (safeBlur <= 0.01f || !photoFile.exists()) return@withContext null
        val bucket = (safeBlur * 20f).roundToInt().coerceIn(1, 20)
        val cacheKey = "${photoFile.absolutePath}_${photoFile.lastModified()}_b$bucket"
        blurredBitmapCache.get(cacheKey)?.let { cached ->
            if (!cached.isRecycled) return@withContext cached
        }

        runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(photoFile.absolutePath, bounds)
            val srcW = bounds.outWidth
            val srcH = bounds.outHeight
            if (srcW <= 0 || srcH <= 0) return@runCatching null

            var sampleSize = 1
            val maxSide = max(srcW, srcH)
            while (maxSide / (sampleSize * 2) >= BLUR_MAX_DIMENSION_PX) {
                sampleSize *= 2
            }
            val decoded = BitmapFactory.decodeFile(
                photoFile.absolutePath,
                BitmapFactory.Options().apply {
                    inSampleSize = sampleSize
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                },
            ) ?: return@runCatching null

            val scaled = if (max(decoded.width, decoded.height) > BLUR_MAX_DIMENSION_PX) {
                val scale = BLUR_MAX_DIMENSION_PX.toFloat() / max(decoded.width, decoded.height).toFloat()
                val targetW = (decoded.width * scale).roundToInt().coerceAtLeast(1)
                val targetH = (decoded.height * scale).roundToInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(decoded, targetW, targetH, true).also {
                    if (it !== decoded) decoded.recycle()
                }
            } else {
                decoded
            }

            val radius = ((bucket / 20f) * BLUR_MAX_RADIUS).roundToInt().coerceIn(1, BLUR_MAX_RADIUS)
            val blurred = fastBoxBlurBitmap(scaled, radius, passes = 2)
            if (blurred !== scaled) scaled.recycle()
            blurredBitmapCache.put(cacheKey, blurred)
            blurred
        }.getOrNull()
    }

    /**
     * Pure Kotlin O(w * h) separable sliding-window box blur approximating smooth Gaussian blur.
     * Works identically on all Android API levels without RenderScript or `Modifier.blur(`.
     */
    internal fun fastBoxBlurBitmap(src: Bitmap, radius: Int, passes: Int = 2): Bitmap {
        if (radius <= 0) return src
        val w = src.width
        val h = src.height
        if (w <= 1 || h <= 1) return src
        val safeRadius = radius.coerceIn(1, max(1, (minOf(w, h) - 1) / 2).coerceAtMost(BLUR_MAX_RADIUS))
        val pixels = IntArray(w * h)
        val scratch = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)

        val window = safeRadius * 2 + 1
        repeat(passes.coerceIn(1, 3)) {
            // Horizontal pass
            for (y in 0 until h) {
                val rowStart = y * w
                var sumA = 0
                var sumR = 0
                var sumG = 0
                var sumB = 0
                for (dx in -safeRadius..safeRadius) {
                    val px = pixels[rowStart + dx.coerceIn(0, w - 1)]
                    sumA += (px ushr 24) and 0xFF
                    sumR += (px ushr 16) and 0xFF
                    sumG += (px ushr 8) and 0xFF
                    sumB += px and 0xFF
                }
                for (x in 0 until w) {
                    scratch[rowStart + x] =
                        ((sumA / window) shl 24) or
                            ((sumR / window) shl 16) or
                            ((sumG / window) shl 8) or
                            (sumB / window)

                    val removeX = (x - safeRadius).coerceIn(0, w - 1)
                    val addX = (x + safeRadius + 1).coerceIn(0, w - 1)
                    val remPx = pixels[rowStart + removeX]
                    val addPx = pixels[rowStart + addX]
                    sumA += ((addPx ushr 24) and 0xFF) - ((remPx ushr 24) and 0xFF)
                    sumR += ((addPx ushr 16) and 0xFF) - ((remPx ushr 16) and 0xFF)
                    sumG += ((addPx ushr 8) and 0xFF) - ((remPx ushr 8) and 0xFF)
                    sumB += (addPx and 0xFF) - (remPx and 0xFF)
                }
            }
            // Vertical pass
            for (x in 0 until w) {
                var sumA = 0
                var sumR = 0
                var sumG = 0
                var sumB = 0
                for (dy in -safeRadius..safeRadius) {
                    val px = scratch[dy.coerceIn(0, h - 1) * w + x]
                    sumA += (px ushr 24) and 0xFF
                    sumR += (px ushr 16) and 0xFF
                    sumG += (px ushr 8) and 0xFF
                    sumB += px and 0xFF
                }
                for (y in 0 until h) {
                    pixels[y * w + x] =
                        ((sumA / window) shl 24) or
                            ((sumR / window) shl 16) or
                            ((sumG / window) shl 8) or
                            (sumB / window)

                    val removeY = (y - safeRadius).coerceIn(0, h - 1)
                    val addY = (y + safeRadius + 1).coerceIn(0, h - 1)
                    val remPx = scratch[removeY * w + x]
                    val addPx = scratch[addY * w + x]
                    sumA += ((addPx ushr 24) and 0xFF) - ((remPx ushr 24) and 0xFF)
                    sumR += ((addPx ushr 16) and 0xFF) - ((remPx ushr 16) and 0xFF)
                    sumG += ((addPx ushr 8) and 0xFF) - ((remPx ushr 8) and 0xFF)
                    sumB += (addPx and 0xFF) - (remPx and 0xFF)
                }
            }
        }
        return Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
    }
}
