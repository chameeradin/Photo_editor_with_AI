package com.example.imaging

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.Log
import java.io.File
import java.io.FileInputStream
import java.io.InputStream
import kotlin.math.max
import kotlin.math.roundToInt

private const val TAG = "WaveImageDecoder"

data class ImageBounds(val width: Int, val height: Int)

object ImageDecoder {

    fun readImageBounds(context: Context, source: String): ImageBounds? {
        return runCatching {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            openStream(context, source)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, opts)
            }
            val orientation = readExifOrientation(context, source)
            val rotated = orientation == ExifInterface.ORIENTATION_ROTATE_90 ||
                orientation == ExifInterface.ORIENTATION_ROTATE_270 ||
                orientation == ExifInterface.ORIENTATION_TRANSPOSE ||
                orientation == ExifInterface.ORIENTATION_TRANSVERSE
            if (opts.outWidth > 0 && opts.outHeight > 0) {
                if (rotated) ImageBounds(opts.outHeight, opts.outWidth)
                else ImageBounds(opts.outWidth, opts.outHeight)
            } else null
        }.getOrNull()
    }

    fun decodeSampledBitmap(
        context: Context,
        source: String,
        maxEdgePx: Int,
        preferLowMemConfig: Boolean = false
    ): Bitmap? {
        return try {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            openStream(context, source)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            val rawW = boundsOpts.outWidth
            val rawH = boundsOpts.outHeight
            if (rawW <= 0 || rawH <= 0) return null

            var inSampleSize = 1
            val longest = max(rawW, rawH)
            if (maxEdgePx > 0 && longest > maxEdgePx) {
                while ((longest / (inSampleSize * 2)) >= maxEdgePx) {
                    inSampleSize *= 2
                }
            }

            val decodeOpts = BitmapFactory.Options().apply {
                this.inSampleSize = inSampleSize
                this.inPreferredConfig = if (preferLowMemConfig) {
                    Bitmap.Config.RGB_565
                } else {
                    Bitmap.Config.ARGB_8888
                }
                this.inMutable = false
            }

            var decoded = openStream(context, source)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return null

            val orientation = readExifOrientation(context, source)
            val exifMatrix = orientationMatrix(orientation)
            if (!exifMatrix.isIdentity) {
                val oriented = Bitmap.createBitmap(
                    decoded, 0, 0, decoded.width, decoded.height, exifMatrix, true
                )
                if (oriented !== decoded) {
                    decoded.recycle()
                }
                decoded = oriented
            }

            val currentLongest = max(decoded.width, decoded.height)
            if (maxEdgePx > 0 && currentLongest > maxEdgePx) {
                val scale = maxEdgePx.toFloat() / currentLongest.toFloat()
                val targetW = (decoded.width * scale).roundToInt().coerceAtLeast(1)
                val targetH = (decoded.height * scale).roundToInt().coerceAtLeast(1)
                val scaled = Bitmap.createScaledBitmap(decoded, targetW, targetH, true)
                if (scaled !== decoded) {
                    decoded.recycle()
                }
                decoded = scaled
            }

            if (decoded.config != Bitmap.Config.ARGB_8888 && !preferLowMemConfig) {
                val argb = decoded.copy(Bitmap.Config.ARGB_8888, false)
                decoded.recycle()
                decoded = argb
            }
            decoded
        } catch (oom: OutOfMemoryError) {
            Log.e(TAG, "OOM decoding $source at maxEdge=$maxEdgePx, retrying smaller", oom)
            if (maxEdgePx > 640) {
                decodeSampledBitmap(context, source, maxEdgePx / 2, preferLowMemConfig = true)
            } else {
                null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to decode $source", e)
            null
        }
    }

    private fun openStream(context: Context, source: String): InputStream? {
        return when {
            source.startsWith("content://") || source.startsWith("file://") -> {
                context.contentResolver.openInputStream(Uri.parse(source))
            }
            source.startsWith("/") -> {
                val file = File(source)
                if (file.exists()) FileInputStream(file) else null
            }
            else -> context.contentResolver.openInputStream(Uri.parse(source))
        }
    }

    private fun readExifOrientation(context: Context, source: String): Int {
        return runCatching {
            openStream(context, source)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } ?: ExifInterface.ORIENTATION_NORMAL
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
    }

    private fun orientationMatrix(orientation: Int): Matrix {
        val m = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> m.setScale(-1f, 1f)
            ExifInterface.ORIENTATION_ROTATE_180 -> m.setRotate(180f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> {
                m.setRotate(180f)
                m.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                m.setRotate(90f)
                m.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_90 -> m.setRotate(90f)
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                m.setRotate(-90f)
                m.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_270 -> m.setRotate(-90f)
        }
        return m
    }
}
