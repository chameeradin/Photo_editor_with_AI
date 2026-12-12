package com.example.imaging

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class CollageCell(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
)

enum class CollageLayout(
    val title: String,
    val slotCount: Int,
    val cells: List<CollageCell>
) {
    TWO_VERTICAL(
        title = "2 Split",
        slotCount = 2,
        cells = listOf(
            CollageCell(0f, 0f, 0.5f, 1f),
            CollageCell(0.5f, 0f, 1f, 1f)
        )
    ),
    TWO_HORIZONTAL(
        title = "2 Stack",
        slotCount = 2,
        cells = listOf(
            CollageCell(0f, 0f, 1f, 0.5f),
            CollageCell(0f, 0.5f, 1f, 1f)
        )
    ),
    THREE_FEATURE(
        title = "3 Feature",
        slotCount = 3,
        cells = listOf(
            CollageCell(0f, 0f, 0.58f, 1f),
            CollageCell(0.58f, 0f, 1f, 0.5f),
            CollageCell(0.58f, 0.5f, 1f, 1f)
        )
    ),
    FOUR_GRID(
        title = "4 Grid",
        slotCount = 4,
        cells = listOf(
            CollageCell(0f, 0f, 0.5f, 0.5f),
            CollageCell(0.5f, 0f, 1f, 0.5f),
            CollageCell(0f, 0.5f, 0.5f, 1f),
            CollageCell(0.5f, 0.5f, 1f, 1f)
        )
    ),
    FOUR_EDITORIAL(
        title = "4 Strip",
        slotCount = 4,
        cells = listOf(
            CollageCell(0f, 0f, 1f, 0.45f),
            CollageCell(0f, 0.45f, 0.333f, 1f),
            CollageCell(0.333f, 0.45f, 0.666f, 1f),
            CollageCell(0.666f, 0.45f, 1f, 1f)
        )
    ),
    SIX_GRID(
        title = "6 Grid",
        slotCount = 6,
        cells = listOf(
            CollageCell(0f, 0f, 0.5f, 0.333f),
            CollageCell(0.5f, 0f, 1f, 0.333f),
            CollageCell(0f, 0.333f, 0.5f, 0.666f),
            CollageCell(0.5f, 0.333f, 1f, 0.666f),
            CollageCell(0f, 0.666f, 0.5f, 1f),
            CollageCell(0.5f, 0.666f, 1f, 1f)
        )
    )
}

enum class CollageAspect(val label: String, val ratio: Float) {
    SQUARE("1:1", 1f),
    PORTRAIT("4:5", 4f / 5f),
    STORY("9:16", 9f / 16f),
    LANDSCAPE("16:9", 16f / 9f)
}

object CollageRenderer {

    suspend fun renderCollage(
        context: Context,
        layout: CollageLayout,
        aspect: CollageAspect,
        photoUris: List<String?>,
        spacingRatio: Float,
        cornerRadiusRatio: Float,
        backgroundColorArgb: Int,
        maxEdgePx: Int
    ): Bitmap = withContext(Dispatchers.Default) {
        val outW: Int
        val outH: Int
        if (aspect.ratio >= 1f) {
            outW = maxEdgePx
            outH = (maxEdgePx / aspect.ratio).roundToInt()
        } else {
            outH = maxEdgePx
            outW = (maxEdgePx * aspect.ratio).roundToInt()
        }

        val out = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawColor(backgroundColorArgb)

        val pad = min(outW, outH) * spacingRatio.coerceIn(0f, 0.08f)
        val innerW = (outW - pad * 2f).coerceAtLeast(10f)
        val innerH = (outH - pad * 2f).coerceAtLeast(10f)
        val radius = min(outW, outH) * cornerRadiusRatio.coerceIn(0f, 0.08f)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val placeholderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(40, 56, 201, 231)
        }

        layout.cells.forEachIndexed { index, cell ->
            val left = pad + cell.left * innerW + pad * 0.5f
            val top = pad + cell.top * innerH + pad * 0.5f
            val right = pad + cell.right * innerW - pad * 0.5f
            val bottom = pad + cell.bottom * innerH - pad * 0.5f
            val rect = RectF(left, top, max(left + 4f, right), max(top + 4f, bottom))

            val uri = photoUris.getOrNull(index)
            if (!uri.isNullOrBlank()) {
                val cellMax = max(rect.width(), rect.height()).roundToInt().coerceAtLeast(240)
                val bmp = ImageDecoder.decodeSampledBitmap(
                    context = context,
                    source = uri,
                    maxEdgePx = cellMax,
                    preferLowMemConfig = false
                )
                if (bmp != null) {
                    val clipPath = Path().apply {
                        addRoundRect(rect, radius, radius, Path.Direction.CW)
                    }
                    canvas.save()
                    canvas.clipPath(clipPath)
                    drawCenterCrop(canvas, bmp, rect, paint)
                    canvas.restore()
                    bmp.recycle()
                } else {
                    canvas.drawRoundRect(rect, radius, radius, placeholderPaint)
                }
            } else {
                canvas.drawRoundRect(rect, radius, radius, placeholderPaint)
            }
        }
        out
    }

    private fun drawCenterCrop(canvas: Canvas, bmp: Bitmap, dst: RectF, paint: Paint) {
        val srcRatio = bmp.width.toFloat() / bmp.height.coerceAtLeast(1)
        val dstRatio = dst.width() / dst.height().coerceAtLeast(1f)
        val srcRect = if (srcRatio > dstRatio) {
            val newW = (bmp.height * dstRatio).roundToInt()
            val xOff = (bmp.width - newW) / 2
            android.graphics.Rect(xOff, 0, xOff + newW, bmp.height)
        } else {
            val newH = (bmp.width / dstRatio).roundToInt()
            val yOff = (bmp.height - newH) / 2
            android.graphics.Rect(0, yOff, bmp.width, yOff + newH)
        }
        canvas.drawBitmap(bmp, srcRect, dst, paint)
    }
}
