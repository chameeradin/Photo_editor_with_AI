package com.example.imaging

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.data.prefs.ExportFormat
import com.example.data.prefs.ExportResolution
import com.example.model.EditState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.roundToLong

data class ExportConfig(
    val fileName: String,
    val format: ExportFormat,
    val qualityPercent: Int,
    val resolution: ExportResolution,
    val customWidth: Int? = null,
    val customHeight: Int? = null,
    val folderPath: String = "Pictures/WavePhoto"
)

data class ExportResult(
    val outputUri: Uri,
    val width: Int,
    val height: Int,
    val fileSizeBytes: Long,
    val displayName: String
)

object PhotoExporter {

    suspend fun renderFinalBitmap(
        context: Context,
        sourcePathOrUri: String,
        state: EditState,
        resolution: ExportResolution,
        customWidth: Int?,
        customHeight: Int?
    ): Bitmap? = withContext(Dispatchers.Default) {
        val targetMaxEdge = when (resolution) {
            ExportResolution.ORIGINAL -> 4096
            ExportResolution.RES_4K -> 3840
            ExportResolution.RES_2K -> 2560
            ExportResolution.RES_1080P -> 1920
            ExportResolution.RES_720P -> 1280
            ExportResolution.CUSTOM -> max(customWidth ?: 1920, customHeight ?: 1920).coerceIn(64, 4096)
        }
        val activeSource = state.aiBaseImagePath ?: sourcePathOrUri
        val decoded = ImageDecoder.decodeSampledBitmap(
            context = context,
            source = activeSource,
            maxEdgePx = targetMaxEdge,
            preferLowMemConfig = false
        ) ?: return@withContext null

        val rendered = ColorFilterEngine.renderFullPipeline(
            context = context,
            baseBitmap = decoded,
            state = state,
            isPreview = false
        )
        if (rendered !== decoded) decoded.recycle()

        if (resolution == ExportResolution.CUSTOM && customWidth != null && customHeight != null &&
            customWidth in 32..4096 && customHeight in 32..4096 &&
            (rendered.width != customWidth || rendered.height != customHeight)
        ) {
            val resized = Bitmap.createScaledBitmap(rendered, customWidth, customHeight, true)
            if (resized !== rendered) rendered.recycle()
            resized
        } else if (resolution.maxLongEdge != null) {
            val maxEdge = resolution.maxLongEdge
            val currentLong = max(rendered.width, rendered.height)
            // Never upscale beyond source capabilities silently; only downscale or match up to source
            if (currentLong > maxEdge) {
                val scale = maxEdge.toFloat() / currentLong.toFloat()
                val nw = (rendered.width * scale).roundToInt().coerceAtLeast(1)
                val nh = (rendered.height * scale).roundToInt().coerceAtLeast(1)
                val scaled = Bitmap.createScaledBitmap(rendered, nw, nh, true)
                if (scaled !== rendered) rendered.recycle()
                scaled
            } else rendered
        } else {
            rendered
        }
    }

    suspend fun estimateEncodedSizeBytes(
        bitmap: Bitmap,
        format: ExportFormat,
        qualityPercent: Int
    ): Long = withContext(Dispatchers.Default) {
        val sample = if (max(bitmap.width, bitmap.height) > 720) {
            val scale = 720f / max(bitmap.width, bitmap.height)
            Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * scale).roundToInt().coerceAtLeast(1),
                (bitmap.height * scale).roundToInt().coerceAtLeast(1),
                true
            )
        } else bitmap

        val baos = ByteArrayOutputStream()
        compressBitmap(sample, format, qualityPercent, baos)
        val ratio = (bitmap.width.toDouble() * bitmap.height.toDouble()) /
            (sample.width.toDouble() * sample.height.toDouble()).coerceAtLeast(1.0)
        if (sample !== bitmap) sample.recycle()
        (baos.size() * ratio).roundToLong()
    }

    suspend fun saveToGallery(
        context: Context,
        bitmap: Bitmap,
        config: ExportConfig
    ): ExportResult = withContext(Dispatchers.IO) {
        val sanitized = config.fileName.replace(Regex("[^A-Za-z0-9_\\-]"), "_")
            .ifBlank { "WavePhoto_${System.currentTimeMillis()}" }
        val fullName = "$sanitized.${config.format.extension}"

        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fullName)
            put(MediaStore.Images.Media.MIME_TYPE, config.format.mimeType)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, config.folderPath.ifBlank { "Pictures/WavePhoto" })
                put(MediaStore.Images.Media.IS_PENDING, 1)
            } else {
                val dir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                    "WavePhoto"
                ).apply { mkdirs() }
                put(MediaStore.Images.Media.DATA, File(dir, fullName).absolutePath)
            }
        }

        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: throw IllegalStateException("Could not create MediaStore entry for export")

        var byteCount = 0L
        resolver.openOutputStream(uri)?.use { out ->
            val baos = ByteArrayOutputStream()
            compressBitmap(bitmap, config.format, config.qualityPercent, baos)
            val bytes = baos.toByteArray()
            byteCount = bytes.size.toLong()
            out.write(bytes)
            out.flush()
        } ?: throw IllegalStateException("Unable to open output stream for $uri")

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        }

        ExportResult(
            outputUri = uri,
            width = bitmap.width,
            height = bitmap.height,
            fileSizeBytes = byteCount,
            displayName = fullName
        )
    }

    suspend fun saveToCustomUri(
        context: Context,
        bitmap: Bitmap,
        destinationUri: Uri,
        config: ExportConfig
    ): ExportResult = withContext(Dispatchers.IO) {
        var byteCount = 0L
        context.contentResolver.openOutputStream(destinationUri)?.use { out ->
            val baos = ByteArrayOutputStream()
            compressBitmap(bitmap, config.format, config.qualityPercent, baos)
            val bytes = baos.toByteArray()
            byteCount = bytes.size.toLong()
            out.write(bytes)
            out.flush()
        } ?: throw IllegalStateException("Cannot write to selected file location")

        ExportResult(
            outputUri = destinationUri,
            width = bitmap.width,
            height = bitmap.height,
            fileSizeBytes = byteCount,
            displayName = "${config.fileName}.${config.format.extension}"
        )
    }

    suspend fun createShareableUri(
        context: Context,
        bitmap: Bitmap,
        format: ExportFormat,
        qualityPercent: Int,
        fileName: String
    ): Uri = withContext(Dispatchers.IO) {
        val shareDir = File(context.cacheDir, "shared").apply { mkdirs() }
        val file = File(shareDir, "${fileName.ifBlank { "wave_share" }}.${format.extension}")
        FileOutputStream(file).use { out ->
            compressBitmap(bitmap, format, qualityPercent, out)
        }
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    fun launchShareSheet(context: Context, uri: Uri, mimeType: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share Wave Photo"))
    }

    fun copyImageToClipboard(context: Context, uri: Uri) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newUri(context.contentResolver, "Wave Photo", uri)
        clipboard.setPrimaryClip(clip)
    }

    private fun compressBitmap(
        bitmap: Bitmap,
        format: ExportFormat,
        quality: Int,
        out: java.io.OutputStream
    ) {
        val compressFormat = when (format) {
            ExportFormat.JPEG -> Bitmap.CompressFormat.JPEG
            ExportFormat.PNG -> Bitmap.CompressFormat.PNG
            ExportFormat.WEBP -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Bitmap.CompressFormat.WEBP_LOSSY
            } else {
                @Suppress("DEPRECATION")
                Bitmap.CompressFormat.WEBP
            }
        }
        bitmap.compress(compressFormat, quality.coerceIn(10, 100), out)
    }
}
