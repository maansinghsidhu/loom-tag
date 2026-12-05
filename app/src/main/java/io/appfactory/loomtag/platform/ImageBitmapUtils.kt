package io.appfactory.loomtag.platform

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.util.Log
import androidx.camera.core.ImageProxy
import androidx.exifinterface.media.ExifInterface
import io.appfactory.loomtag.domain.vision.LumaImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import kotlin.math.max

object ImageBitmapUtils {
    private const val TAG = "ImageBitmapUtils"
    private const val MAX_DECODE_EDGE = 1600
    private const val MAX_URI_BYTES = 24 * 1024 * 1024L

    suspend fun decodeUprightBitmapFromUri(context: Context, uri: Uri): Bitmap? = withContext(Dispatchers.IO) {
        val tempFile = File.createTempFile("loom_uri_", ".img", context.cacheDir)
        var raw: Bitmap? = null
        try {
            val copied =
                context.contentResolver.openInputStream(uri)?.use { input ->
                    copyStreamBounded(input, tempFile, MAX_URI_BYTES)
                } ?: false
            if (!copied) return@withContext null

            val sampleSize = computeSampleSize(tempFile)
            val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            raw = BitmapFactory.decodeFile(tempFile.absolutePath, options) ?: return@withContext null
            val orientation = readExifOrientation(tempFile)
            val upright = applyExifOrientation(raw, orientation)
            if (upright !== raw) raw = null
            upright
        } catch (e: IOException) {
            Log.w(TAG, "Failed to decode bitmap from URI", e)
            null
        } catch (e: SecurityException) {
            Log.w(TAG, "Permission denied reading URI", e)
            null
        } catch (e: IllegalArgumentException) {
            Log.w(TAG, "Invalid URI for bitmap decode", e)
            null
        } catch (e: IllegalStateException) {
            Log.w(TAG, "Invalid bitmap state decoding URI", e)
            null
        } catch (e: OutOfMemoryError) {
            Log.w(TAG, "Out of memory decoding URI", e)
            null
        } finally {
            if (raw != null && !raw.isRecycled) raw.recycle()
            runCatching { tempFile.delete() }
        }
    }

    private fun copyStreamBounded(input: java.io.InputStream, dest: File, maxBytes: Long): Boolean {
        var total = 0L
        val buf = ByteArray(8_192)
        dest.outputStream().use { out ->
            while (true) {
                val read = input.read(buf)
                if (read < 0) break
                total += read
                if (total > maxBytes) return false
                out.write(buf, 0, read)
            }
        }
        return total > 0L
    }

    fun imageProxyToBitmap(image: ImageProxy): Bitmap? = try {
        val raw = image.toBitmap()
        val degrees = image.imageInfo.rotationDegrees
        if (degrees == 0) {
            raw
        } else {
            val matrix = Matrix().apply { postRotate(degrees.toFloat()) }
            val rotated = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
            if (rotated !== raw) raw.recycle()
            rotated
        }
    } catch (e: IllegalStateException) {
        Log.w(TAG, "ImageProxy buffer unavailable", e)
        null
    } catch (e: IllegalArgumentException) {
        Log.w(TAG, "Invalid ImageProxy dimensions", e)
        null
    } catch (e: UnsupportedOperationException) {
        Log.w(TAG, "Unsupported ImageProxy format", e)
        null
    }

    fun bitmapToLuma(bitmap: Bitmap): LumaImage? {
        if (bitmap.isRecycled || bitmap.width <= 0 || bitmap.height <= 0) return null
        val isHardware = bitmap.config == Bitmap.Config.HARDWARE
        val working =
            if (isHardware) {
                bitmap.copy(Bitmap.Config.ARGB_8888, false)
            } else {
                bitmap
            }
        return if (working == null) {
            null
        } else {
            val width = working.width
            val height = working.height
            val argb = IntArray(width * height)
            working.getPixels(argb, 0, width, 0, 0, width, height)
            if (working !== bitmap) working.recycle()
            LumaImage.fromArgb(width, height, argb)
        }
    }

    fun lumaToBitmap(luma: LumaImage): Bitmap {
        val argb = luma.toArgb()
        return Bitmap.createBitmap(argb, luma.width, luma.height, Bitmap.Config.ARGB_8888)
    }

    private fun computeSampleSize(file: File): Int {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        val longest = max(bounds.outWidth, bounds.outHeight)
        var sample = 1
        while (longest / sample > MAX_DECODE_EDGE) {
            sample *= 2
        }
        return sample
    }

    private fun readExifOrientation(file: File): Int = try {
        ExifInterface(file.absolutePath).getAttributeInt(
            ExifInterface.TAG_ORIENTATION,
            ExifInterface.ORIENTATION_NORMAL,
        )
    } catch (e: IOException) {
        Log.w(TAG, "Unable to read EXIF orientation", e)
        ExifInterface.ORIENTATION_NORMAL
    } catch (e: IllegalArgumentException) {
        Log.w(TAG, "Malformed EXIF metadata", e)
        ExifInterface.ORIENTATION_NORMAL
    } catch (e: IllegalStateException) {
        Log.w(TAG, "Unavailable EXIF metadata", e)
        ExifInterface.ORIENTATION_NORMAL
    }

    private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = orientationMatrix(orientation) ?: return bitmap
        val transformed = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        if (transformed !== bitmap) bitmap.recycle()
        return transformed
    }

    private fun orientationMatrix(orientation: Int): Matrix? {
        val matrix = Matrix()
        val applied =
            when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
                ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
                ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
                ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
                ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
                ExifInterface.ORIENTATION_TRANSPOSE -> {
                    matrix.postRotate(90f)
                    matrix.postScale(-1f, 1f)
                }
                ExifInterface.ORIENTATION_TRANSVERSE -> {
                    matrix.postRotate(270f)
                    matrix.postScale(-1f, 1f)
                }
                else -> false
            }
        return if (applied) matrix else null
    }
}
