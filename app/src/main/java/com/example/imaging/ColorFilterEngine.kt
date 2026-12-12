package com.example.imaging

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.model.BasicAdjustments
import com.example.model.BrushStyle
import com.example.model.EditState
import com.example.model.EditorFont
import com.example.model.FilterPreset
import com.example.model.FrameStyle
import com.example.model.RetouchSpotType
import com.example.model.ShapeType
import com.example.model.TextAlignOption
import com.example.model.TransformState
import com.example.model.WatermarkPosition
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

object ColorFilterEngine {

    /**
     * Generates a fast ColorMatrix for any of the 20 predefined filters, blended by intensity [0f..1f].
     */
    fun buildFilterColorMatrix(preset: FilterPreset, intensity: Float): ColorMatrix {
        val t = intensity.coerceIn(0f, 1f)
        if (preset == FilterPreset.ORIGINAL || t <= 0.001f) return ColorMatrix()

        val target = ColorMatrix()
        when (preset) {
            FilterPreset.ORIGINAL -> Unit
            FilterPreset.NATURAL -> {
                target.setSaturation(1.12f)
                concatContrast(target, 1.06f, 4f)
            }
            FilterPreset.VIVID -> {
                target.setSaturation(1.42f)
                concatContrast(target, 1.15f, 3f)
            }
            FilterPreset.WARM -> {
                target.setScale(1.10f, 1.02f, 0.90f, 1f)
                concatSaturation(target, 1.10f)
            }
            FilterPreset.COOL -> {
                target.setScale(0.90f, 1.01f, 1.14f, 1f)
                concatSaturation(target, 1.05f)
            }
            FilterPreset.VINTAGE -> {
                target.setSaturation(0.65f)
                concatScaleAndBias(target, 1.04f, 0.96f, 0.84f, 8f, 4f, -4f)
            }
            FilterPreset.RETRO -> {
                target.setSaturation(0.82f)
                concatScaleAndBias(target, 1.08f, 1.02f, 0.80f, 10f, -2f, 14f)
            }
            FilterPreset.CINEMATIC -> {
                target.setSaturation(0.88f)
                concatContrast(target, 1.20f, -6f)
                concatScaleAndBias(target, 0.95f, 1.02f, 1.08f, 2f, 2f, 6f)
            }
            FilterPreset.PORTRAIT -> {
                target.setSaturation(0.95f)
                concatScaleAndBias(target, 1.05f, 1.01f, 0.96f, 8f, 6f, 4f)
            }
            FilterPreset.BEAUTY -> {
                target.setSaturation(1.04f)
                concatScaleAndBias(target, 1.06f, 1.03f, 1.01f, 12f, 10f, 10f)
            }
            FilterPreset.SOFT_GLOW -> {
                target.setSaturation(0.92f)
                concatContrast(target, 0.94f, 16f)
            }
            FilterPreset.GOLDEN_HOUR -> {
                target.setSaturation(1.18f)
                concatScaleAndBias(target, 1.16f, 1.05f, 0.82f, 10f, 4f, -8f)
            }
            FilterPreset.BLACK_WHITE -> {
                target.setSaturation(0f)
                concatContrast(target, 1.12f, 0f)
            }
            FilterPreset.CLASSIC_MONO -> {
                target.setSaturation(0f)
                concatContrast(target, 1.32f, -10f)
            }
            FilterPreset.DRAMATIC -> {
                target.setSaturation(0.72f)
                concatContrast(target, 1.36f, -14f)
            }
            FilterPreset.MATTE -> {
                target.setSaturation(0.86f)
                concatContrast(target, 0.88f, 20f)
            }
            FilterPreset.FADE -> {
                target.setSaturation(0.78f)
                concatContrast(target, 0.82f, 26f)
            }
            FilterPreset.FILM -> {
                target.setSaturation(0.92f)
                concatContrast(target, 1.14f, 4f)
                concatScaleAndBias(target, 1.03f, 1.01f, 0.94f, 4f, 6f, 8f)
            }
            FilterPreset.SUMMER -> {
                target.setSaturation(1.26f)
                concatScaleAndBias(target, 1.08f, 1.06f, 0.95f, 8f, 6f, 2f)
            }
            FilterPreset.NIGHT -> {
                target.setSaturation(0.88f)
                concatContrast(target, 1.18f, -14f)
                concatScaleAndBias(target, 0.84f, 0.94f, 1.16f, -4f, 0f, 14f)
            }
        }

        if (t >= 0.999f) return target

        // Linearly interpolate target ColorMatrix with identity
        val identity = ColorMatrix().array
        val dst = target.array
        val blended = FloatArray(20) { idx ->
            identity[idx] + (dst[idx] - identity[idx]) * t
        }
        return ColorMatrix(blended)
    }

    /**
     * Generates lightweight thumbnail bitmaps for all 20 filters in one quick pass.
     */
    fun generateFilterThumbnails(source: Bitmap): Map<FilterPreset, Bitmap> {
        val thumbSize = 112
        val aspect = source.width.toFloat() / source.height.coerceAtLeast(1)
        val w = if (aspect >= 1f) thumbSize else (thumbSize * aspect).roundToInt().coerceAtLeast(48)
        val h = if (aspect >= 1f) (thumbSize / aspect).roundToInt().coerceAtLeast(48) else thumbSize
        val baseThumb = Bitmap.createScaledBitmap(source, w, h, true)

        val result = LinkedHashMap<FilterPreset, Bitmap>(FilterPreset.entries.size)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        for (preset in FilterPreset.entries) {
            val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(out)
            paint.colorFilter = ColorMatrixColorFilter(buildFilterColorMatrix(preset, 1f))
            canvas.drawBitmap(baseThumb, 0f, 0f, paint)
            result[preset] = out
        }
        if (baseThumb !== source) baseThumb.recycle()
        return result
    }

    /**
     * Renders the complete non-destructive EditState onto a Bitmap.
     * Optimized for low-RAM devices: avoids holding extra full-size intermediate copies.
     */
    fun renderFullPipeline(
        context: Context,
        baseBitmap: Bitmap,
        state: EditState,
        isPreview: Boolean
    ): Bitmap {
        // 1. Apply geometric transforms (rotate, flip, straighten, perspective, crop, resize)
        var working = applyTransform(baseBitmap, state.transform)

        // 2. Apply double exposure if selected
        val doubleExpUri = state.selective.doubleExposureUri
        if (!doubleExpUri.isNullOrBlank() && state.selective.doubleExposureOpacity > 0.01f) {
            val overlay = ImageDecoder.decodeSampledBitmap(
                context = context,
                source = doubleExpUri,
                maxEdgePx = max(working.width, working.height),
                preferLowMemConfig = false
            )
            if (overlay != null) {
                val canvas = Canvas(working)
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    alpha = (state.selective.doubleExposureOpacity.coerceIn(0f, 1f) * 255).roundToInt()
                    xfermode = PorterDuffXfermode(PorterDuff.Mode.SCREEN)
                }
                val dst = RectF(0f, 0f, working.width.toFloat(), working.height.toFloat())
                canvas.drawBitmap(overlay, null, dst, p)
                overlay.recycle()
            }
        }

        // 3. Apply background color replacement / tint if active
        val bgColor = state.selective.bgReplaceColorArgb
        if (bgColor != null && state.selective.bgReplaceStrength > 0.01f) {
            applyEdgeAwareBackdropReplacement(
                working,
                bgColor.toInt(),
                state.selective.bgReplaceStrength
            )
        }

        // 4. Apply ColorMatrix (Filter + basic linear color adjustments)
        val matrix = buildFilterColorMatrix(state.filter, state.filterIntensity)
        applyAdjustmentsToMatrix(matrix, state.adjustments)
        val matrixPainted = Bitmap.createBitmap(working.width, working.height, Bitmap.Config.ARGB_8888)
        Canvas(matrixPainted).drawBitmap(
            working,
            0f,
            0f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { colorFilter = ColorMatrixColorFilter(matrix) }
        )
        if (working !== baseBitmap) working.recycle()
        working = matrixPainted

        // 5. Apply LUT-based tonal adjustments (Highlights, Shadows, Whites, Blacks, Gamma, Vibrance)
        if (needsTonalLutPass(state.adjustments) || state.retouch.teethWhitenStrength > 0.01f) {
            applyTonalAndVibrancePass(working, state.adjustments, state.retouch.teethWhitenStrength)
        }

        // 6. Apply Retouch spots (Blemish, Red-Eye, Whiten, Brighten)
        if (state.retouch.spots.isNotEmpty()) {
            applyRetouchSpots(working, state.retouch.spots)
        }

        // 7. Apply Blur, Skin Smoothing, Soft Glow, Sharpness, Clarity, Background/Selective Blur
        val totalBlur = state.adjustments.blur
        val skinSmooth = state.retouch.skinSmoothStrength * 100f
        val selectiveBlur = state.selective.backgroundBlurStrength * 100f
        val softGlow = if (state.filter == FilterPreset.SOFT_GLOW) 35f * state.filterIntensity else 0f
        val clarity = state.adjustments.clarity + (state.retouch.portraitEnhanceStrength * 28f)

        if (totalBlur > 1f) {
            val radius = ((totalBlur / 100f) * 18f).roundToInt().coerceIn(1, 20)
            val blurred = fastDownscaledBlur(working, radius)
            val c = Canvas(working)
            c.drawBitmap(blurred, 0f, 0f, Paint(Paint.ANTI_ALIAS_FLAG))
            blurred.recycle()
        }

        if (selectiveBlur > 1f) {
            val radius = ((selectiveBlur / 100f) * 18f).roundToInt().coerceIn(2, 20)
            val blurred = fastDownscaledBlur(working, radius)
            applyRadialSelectiveBlur(
                sharpTarget = working,
                blurredSource = blurred,
                centerX = state.selective.focusCenterX,
                centerY = state.selective.focusCenterY,
                focusRadius = state.selective.focusRadius
            )
            blurred.recycle()
        }

        if (skinSmooth > 1f) {
            val blurred = fastDownscaledBlur(working, 5)
            applySkinSmoothBlend(working, blurred, (skinSmooth / 100f).coerceIn(0f, 1f))
            blurred.recycle()
        }

        if (softGlow > 1f) {
            val blurred = fastDownscaledBlur(working, 8)
            val c = Canvas(working)
            c.drawBitmap(
                blurred,
                0f,
                0f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    alpha = ((softGlow / 100f) * 110f).roundToInt().coerceIn(0, 140)
                    xfermode = PorterDuffXfermode(PorterDuff.Mode.SCREEN)
                }
            )
            blurred.recycle()
        }

        if (abs(clarity) > 1f) {
            val blurred = fastDownscaledBlur(working, 4)
            applyUnsharpOverlay(working, blurred, amount = (clarity / 100f) * 0.65f)
            blurred.recycle()
        }

        if (state.adjustments.sharpness > 1f) {
            val blurred = fastDownscaledBlur(working, 2)
            applyUnsharpOverlay(working, blurred, amount = (state.adjustments.sharpness / 100f) * 0.95f)
            blurred.recycle()
        }

        // 8. Portrait Enhance warm glow + subtle framing
        if (state.retouch.portraitEnhanceStrength > 0.01f) {
            drawVignette(working, state.retouch.portraitEnhanceStrength * 28f)
        }

        // 9. Vignette & Grain
        if (state.adjustments.vignette > 0.5f) {
            drawVignette(working, state.adjustments.vignette)
        }
        if (state.adjustments.grain > 0.5f) {
            applyFilmGrain(working, state.adjustments.grain, step = if (isPreview) 1 else 1)
        }

        // 10. Draw Strokes, Shapes, Text, Stickers, Watermark
        drawVectorOverlays(context, working, state)

        // 11. Frames & Borders (applied around or over final canvas)
        if (state.frame.style != FrameStyle.NONE) {
            val framed = applyFrame(working, state.frame.style, state.frame.borderWidthRatio, state.frame.colorArgb.toInt())
            if (framed !== working) {
                working.recycle()
                working = framed
            }
        }

        return working
    }

    private fun applyTransform(source: Bitmap, t: TransformState): Bitmap {
        var current = source
        val needsMatrix = t.rotationDegrees != 0 ||
            t.flipHorizontal || t.flipVertical ||
            abs(t.straightenDegrees) > 0.1f ||
            abs(t.perspectiveX) > 0.005f || abs(t.perspectiveY) > 0.005f

        if (needsMatrix) {
            val m = Matrix()
            val w = current.width.toFloat()
            val h = current.height.toFloat()
            val cx = w / 2f
            val cy = h / 2f
            if (t.flipHorizontal || t.flipVertical) {
                m.postScale(if (t.flipHorizontal) -1f else 1f, if (t.flipVertical) -1f else 1f, cx, cy)
            }
            val totalAngle = t.rotationDegrees.toFloat() + t.straightenDegrees
            if (abs(totalAngle) > 0.05f) {
                m.postRotate(totalAngle, cx, cy)
            }
            val transformed = Bitmap.createBitmap(current, 0, 0, current.width, current.height, m, true)
            current = transformed

            // Apply perspective warp using setPolyToPoly if requested
            if (abs(t.perspectiveX) > 0.005f || abs(t.perspectiveY) > 0.005f) {
                val pw = current.width.toFloat()
                val ph = current.height.toFloat()
                val dx = (t.perspectiveX.coerceIn(-0.35f, 0.35f)) * pw * 0.45f
                val dy = (t.perspectiveY.coerceIn(-0.35f, 0.35f)) * ph * 0.45f
                val srcPts = floatArrayOf(0f, 0f, pw, 0f, pw, ph, 0f, ph)
                val dstPts = floatArrayOf(
                    max(0f, dx), max(0f, dy),
                    pw - max(0f, -dx), max(0f, -dy),
                    pw - max(0f, dx), ph - max(0f, -dy),
                    max(0f, -dx), ph - max(0f, dy)
                )
                val pMatrix = Matrix()
                pMatrix.setPolyToPoly(srcPts, 0, dstPts, 0, 4)
                val warped = Bitmap.createBitmap(current.width, current.height, Bitmap.Config.ARGB_8888)
                Canvas(warped).drawBitmap(current, pMatrix, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
                if (current !== source) current.recycle()
                current = warped
            }
        }

        // Crop
        if (t.hasCrop()) {
            val l = (t.cropLeft.coerceIn(0f, 0.95f) * current.width).roundToInt()
            val top = (t.cropTop.coerceIn(0f, 0.95f) * current.height).roundToInt()
            val r = (t.cropRight.coerceIn(0.05f, 1f) * current.width).roundToInt()
            val b = (t.cropBottom.coerceIn(0.05f, 1f) * current.height).roundToInt()
            val cw = (r - l).coerceAtLeast(16).coerceAtMost(current.width - l)
            val ch = (b - top).coerceAtLeast(16).coerceAtMost(current.height - top)
            val cropped = Bitmap.createBitmap(current, l, top, cw, ch)
            if (current !== source) current.recycle()
            current = cropped
        }

        // Resize if custom dimensions requested and valid
        val rw = t.resizeWidth
        val rh = t.resizeHeight
        if (rw != null && rh != null && rw in 32..4096 && rh in 32..4096 &&
            (rw != current.width || rh != current.height)
        ) {
            val resized = Bitmap.createScaledBitmap(current, rw, rh, true)
            if (current !== source) current.recycle()
            current = resized
        }

        // Ensure mutable copy if still pointing to original
        if (current === source) {
            current = source.copy(Bitmap.Config.ARGB_8888, true)
        }
        return current
    }

    private fun applyAdjustmentsToMatrix(matrix: ColorMatrix, adj: BasicAdjustments) {
        // Exposure + Brightness
        val exposureScale = 2.0.pow((adj.exposure / 100.0) * 1.15).toFloat()
        val brightBias = (adj.brightness / 100f) * 95f
        val fadeScale = 1f - (adj.fade / 100f) * 0.24f
        val fadeOffset = (adj.fade / 100f) * 34f

        // Contrast
        val contrastFactor = ((adj.contrast + 100f) / 100f).coerceIn(0.2f, 2.5f) * fadeScale
        val contrastTranslate = 128f * (1f - contrastFactor) + brightBias + fadeOffset

        // Temperature (Warm/Cool) & Tint (Green/Magenta)
        val temp = (adj.temperature / 100f) * 0.24f
        val tint = (adj.tint / 100f) * 0.20f

        val toneMatrix = ColorMatrix(
            floatArrayOf(
                contrastFactor * exposureScale * (1f + temp), 0f, 0f, 0f, contrastTranslate,
                0f, contrastFactor * exposureScale * (1f - tint), 0f, 0f, contrastTranslate,
                0f, 0f, contrastFactor * exposureScale * (1f - temp), 0f, contrastTranslate,
                0f, 0f, 0f, 1f, 0f
            )
        )
        matrix.postConcat(toneMatrix)

        // Saturation
        if (abs(adj.saturation) > 0.1f) {
            val sat = (1f + adj.saturation / 100f).coerceIn(0f, 2.2f)
            val satMatrix = ColorMatrix().apply { setSaturation(sat) }
            matrix.postConcat(satMatrix)
        }

        // Hue rotation
        if (abs(adj.hue) > 0.5f) {
            val hueMatrix = createHueRotationMatrix(adj.hue)
            matrix.postConcat(hueMatrix)
        }
    }

    private fun createHueRotationMatrix(degrees: Float): ColorMatrix {
        val rad = (degrees / 180f) * PI.toFloat()
        val cosVal = cos(rad)
        val sinVal = sin(rad)
        val lumR = 0.213f
        val lumG = 0.715f
        val lumB = 0.072f
        val mat = floatArrayOf(
            lumR + cosVal * (1 - lumR) + sinVal * (-lumR),
            lumG + cosVal * (-lumG) + sinVal * (-lumG),
            lumB + cosVal * (-lumB) + sinVal * (1 - lumB), 0f, 0f,

            lumR + cosVal * (-lumR) + sinVal * 0.143f,
            lumG + cosVal * (1 - lumG) + sinVal * 0.140f,
            lumB + cosVal * (-lumB) + sinVal * (-0.283f), 0f, 0f,

            lumR + cosVal * (-lumR) + sinVal * (-(1 - lumR)),
            lumG + cosVal * (-lumG) + sinVal * lumG,
            lumB + cosVal * (1 - lumB) + sinVal * lumB, 0f, 0f,

            0f, 0f, 0f, 1f, 0f
        )
        return ColorMatrix(mat)
    }

    private fun needsTonalLutPass(adj: BasicAdjustments): Boolean =
        abs(adj.highlights) > 0.5f || abs(adj.shadows) > 0.5f ||
            abs(adj.whites) > 0.5f || abs(adj.blacks) > 0.5f ||
            abs(adj.gamma) > 0.5f || abs(adj.vibrance) > 0.5f

    private fun applyTonalAndVibrancePass(
        bitmap: Bitmap,
        adj: BasicAdjustments,
        teethWhitenStrength: Float
    ) {
        val w = bitmap.width
        val h = bitmap.height
        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)

        val gammaExp = (1.0 - (adj.gamma / 100.0) * 0.55).coerceIn(0.45, 2.1)
        val hl = adj.highlights / 100f
        val sh = adj.shadows / 100f
        val wh = adj.whites / 100f
        val bl = adj.blacks / 100f

        val lut = IntArray(256)
        for (i in 0..255) {
            var v = i / 255f
            if (abs(gammaExp - 1.0) > 0.005) {
                v = v.toDouble().pow(gammaExp).toFloat()
            }
            // Shadows affect lower tones smoothly
            if (abs(sh) > 0.005f) {
                val shadowWeight = (1f - v) * (1f - v)
                v += sh * 0.35f * shadowWeight
            }
            // Highlights affect upper tones smoothly
            if (abs(hl) > 0.005f) {
                val hlWeight = v * v
                v += hl * 0.35f * hlWeight
            }
            // Blacks & Whites pivot endpoints
            if (abs(bl) > 0.005f) {
                v += bl * 0.20f * (1f - v).pow(3)
            }
            if (abs(wh) > 0.005f) {
                v += wh * 0.20f * v.pow(3)
            }
            lut[i] = (v * 255f).roundToInt().coerceIn(0, 255)
        }

        val vib = adj.vibrance / 100f
        val doVib = abs(vib) > 0.01f
        val doTeeth = teethWhitenStrength > 0.01f

        for (idx in pixels.indices) {
            val px = pixels[idx]
            val a = px and -0x1000000
            var r = lut[(px ushr 16) and 0xFF]
            var g = lut[(px ushr 8) and 0xFF]
            var b = lut[px and 0xFF]

            if (doVib) {
                val maxC = max(r, max(g, b))
                val minC = min(r, min(g, b))
                val avg = (r + g + b) / 3f
                val curSat = if (maxC > 0) (maxC - minC) / 255f else 0f
                val boost = vib * (1f - curSat) * 1.15f
                r = (r + (r - avg) * boost).roundToInt().coerceIn(0, 255)
                g = (g + (g - avg) * boost).roundToInt().coerceIn(0, 255)
                b = (b + (b - avg) * boost).roundToInt().coerceIn(0, 255)
            }

            if (doTeeth) {
                val lum = (r * 0.3f + g * 0.59f + b * 0.11f)
                // Target bright ivory/yellowish teeth tones (high luminance, R & G > B)
                if (lum > 145f && r > b && g > b && (r - b) < 75) {
                    val avg = (r + g + b) / 3f
                    val targetLum = (avg + teethWhitenStrength * 26f).coerceAtMost(250f)
                    val desat = teethWhitenStrength * 0.65f
                    r = (r + (targetLum - r) * desat).roundToInt().coerceIn(0, 255)
                    g = (g + (targetLum - g) * desat).roundToInt().coerceIn(0, 255)
                    b = (b + (targetLum - b) * desat).roundToInt().coerceIn(0, 255)
                }
            }

            pixels[idx] = a or (r shl 16) or (g shl 8) or b
        }
        bitmap.setPixels(pixels, 0, w, 0, 0, w, h)
    }

    private fun applyRetouchSpots(bitmap: Bitmap, spots: List<com.example.model.RetouchSpot>) {
        val w = bitmap.width
        val h = bitmap.height
        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
        val minDim = min(w, h).toFloat()

        for (spot in spots) {
            val cx = (spot.x * w).roundToInt()
            val cy = (spot.y * h).roundToInt()
            val rad = (spot.radiusNormalized * minDim).roundToInt().coerceIn(6, 120)
            val radSq = rad * rad

            // Sample clean surrounding ring for blemish healing
            var ringR = 0L
            var ringG = 0L
            var ringB = 0L
            var ringCount = 0
            if (spot.type == RetouchSpotType.BLEMISH_HEAL) {
                val outerR = rad + 5
                for (angleStep in 0 until 16) {
                    val ang = (angleStep / 16.0) * 2.0 * PI
                    val sx = (cx + cos(ang) * outerR).roundToInt().coerceIn(0, w - 1)
                    val sy = (cy + sin(ang) * outerR).roundToInt().coerceIn(0, h - 1)
                    val sp = pixels[sy * w + sx]
                    ringR += (sp ushr 16) and 0xFF
                    ringG += (sp ushr 8) and 0xFF
                    ringB += sp and 0xFF
                    ringCount++
                }
            }
            val avgR = if (ringCount > 0) (ringR / ringCount).toInt() else 128
            val avgG = if (ringCount > 0) (ringG / ringCount).toInt() else 128
            val avgB = if (ringCount > 0) (ringB / ringCount).toInt() else 128

            val y0 = (cy - rad).coerceAtLeast(0)
            val y1 = (cy + rad).coerceAtMost(h - 1)
            val x0 = (cx - rad).coerceAtLeast(0)
            val x1 = (cx + rad).coerceAtMost(w - 1)

            for (y in y0..y1) {
                for (x in x0..x1) {
                    val dx = x - cx
                    val dy = y - cy
                    val distSq = dx * dx + dy * dy
                    if (distSq <= radSq) {
                        val falloff = 1f - sqrt(distSq.toFloat()) / rad.toFloat()
                        val idx = y * w + x
                        val px = pixels[idx]
                        val a = px and -0x1000000
                        var r = (px ushr 16) and 0xFF
                        var g = (px ushr 8) and 0xFF
                        var b = px and 0xFF

                        when (spot.type) {
                            RetouchSpotType.BLEMISH_HEAL -> {
                                val blend = falloff * 0.85f
                                r = (r + (avgR - r) * blend).roundToInt().coerceIn(0, 255)
                                g = (g + (avgG - g) * blend).roundToInt().coerceIn(0, 255)
                                b = (b + (avgB - b) * blend).roundToInt().coerceIn(0, 255)
                            }
                            RetouchSpotType.RED_EYE_FIX -> {
                                val gbAvg = (g + b) * 0.5f
                                if (r > gbAvg * 1.25f) {
                                    val neutral = ((g + b) * 0.35f).roundToInt().coerceIn(0, 255)
                                    r = (r + (neutral - r) * falloff).roundToInt().coerceIn(0, 255)
                                }
                            }
                            RetouchSpotType.TEETH_WHITEN -> {
                                val avg = (r + g + b) / 3f
                                val boost = (avg + 24f * falloff).coerceAtMost(252f)
                                r = (r + (boost - r) * 0.6f * falloff).roundToInt().coerceIn(0, 255)
                                g = (g + (boost - g) * 0.6f * falloff).roundToInt().coerceIn(0, 255)
                                b = (b + (boost - b) * 0.6f * falloff).roundToInt().coerceIn(0, 255)
                            }
                            RetouchSpotType.BRIGHTEN -> {
                                val delta = (28f * falloff).roundToInt()
                                r = (r + delta).coerceIn(0, 255)
                                g = (g + delta).coerceIn(0, 255)
                                b = (b + delta).coerceIn(0, 255)
                            }
                        }
                        pixels[idx] = a or (r shl 16) or (g shl 8) or b
                    }
                }
            }
        }
        bitmap.setPixels(pixels, 0, w, 0, 0, w, h)
    }

    /**
     * Memory-efficient separable box blur at 1/3 resolution, upscaled smoothly.
     */
    fun fastDownscaledBlur(source: Bitmap, radius: Int): Bitmap {
        val scale = 0.33f
        val sw = (source.width * scale).roundToInt().coerceAtLeast(16)
        val sh = (source.height * scale).roundToInt().coerceAtLeast(16)
        val small = Bitmap.createScaledBitmap(source, sw, sh, true)
        val r = (radius * scale).roundToInt().coerceIn(1, 14)

        val pixels = IntArray(sw * sh)
        small.getPixels(pixels, 0, sw, 0, 0, sw, sh)
        val temp = IntArray(sw * sh)
        val div = r * 2 + 1

        // Horizontal pass
        for (y in 0 until sh) {
            val rowOff = y * sw
            for (x in 0 until sw) {
                var sr = 0; var sg = 0; var sb = 0
                for (k in -r..r) {
                    val sx = (x + k).coerceIn(0, sw - 1)
                    val p = pixels[rowOff + sx]
                    sr += (p ushr 16) and 0xFF
                    sg += (p ushr 8) and 0xFF
                    sb += p and 0xFF
                }
                temp[rowOff + x] = -0x1000000 or ((sr / div) shl 16) or ((sg / div) shl 8) or (sb / div)
            }
        }
        // Vertical pass
        for (x in 0 until sw) {
            for (y in 0 until sh) {
                var sr = 0; var sg = 0; var sb = 0
                for (k in -r..r) {
                    val sy = (y + k).coerceIn(0, sh - 1)
                    val p = temp[sy * sw + x]
                    sr += (p ushr 16) and 0xFF
                    sg += (p ushr 8) and 0xFF
                    sb += p and 0xFF
                }
                pixels[y * sw + x] = -0x1000000 or ((sr / div) shl 16) or ((sg / div) shl 8) or (sb / div)
            }
        }
        small.setPixels(pixels, 0, sw, 0, 0, sw, sh)
        val upscaled = Bitmap.createScaledBitmap(small, source.width, source.height, true)
        small.recycle()
        return upscaled
    }

    private fun applyUnsharpOverlay(target: Bitmap, blurred: Bitmap, amount: Float) {
        val w = target.width
        val h = target.height
        val src = IntArray(w * h)
        val blr = IntArray(w * h)
        target.getPixels(src, 0, w, 0, 0, w, h)
        blurred.getPixels(blr, 0, w, 0, 0, w, h)

        for (i in src.indices) {
            val p = src[i]
            val q = blr[i]
            val a = p and -0x1000000
            val r = (((p ushr 16) and 0xFF) + (((p ushr 16) and 0xFF) - ((q ushr 16) and 0xFF)) * amount)
                .roundToInt().coerceIn(0, 255)
            val g = (((p ushr 8) and 0xFF) + (((p ushr 8) and 0xFF) - ((q ushr 8) and 0xFF)) * amount)
                .roundToInt().coerceIn(0, 255)
            val b = ((p and 0xFF) + ((p and 0xFF) - (q and 0xFF)) * amount)
                .roundToInt().coerceIn(0, 255)
            src[i] = a or (r shl 16) or (g shl 8) or b
        }
        target.setPixels(src, 0, w, 0, 0, w, h)
    }

    private fun applySkinSmoothBlend(target: Bitmap, blurred: Bitmap, strength: Float) {
        val w = target.width
        val h = target.height
        val src = IntArray(w * h)
        val blr = IntArray(w * h)
        target.getPixels(src, 0, w, 0, 0, w, h)
        blurred.getPixels(blr, 0, w, 0, 0, w, h)

        for (i in src.indices) {
            val p = src[i]
            val q = blr[i]
            val r = (p ushr 16) and 0xFF
            val g = (p ushr 8) and 0xFF
            val b = p and 0xFF
            // Heuristic skin-tone band + detail preservation
            val isSkin = r > 70 && g > 40 && b > 20 && r > g && r > b && abs(r - g) > 12
            val diff = (abs(r - ((q ushr 16) and 0xFF)) + abs(g - ((q ushr 8) and 0xFF))) / 2f
            if (isSkin && diff < 38f) {
                val blend = strength * 0.72f * (1f - diff / 42f)
                val nr = (r + (((q ushr 16) and 0xFF) - r) * blend).roundToInt().coerceIn(0, 255)
                val ng = (g + (((q ushr 8) and 0xFF) - g) * blend).roundToInt().coerceIn(0, 255)
                val nb = (b + ((q and 0xFF) - b) * blend).roundToInt().coerceIn(0, 255)
                src[i] = (p and -0x1000000) or (nr shl 16) or (ng shl 8) or nb
            }
        }
        target.setPixels(src, 0, w, 0, 0, w, h)
    }

    private fun applyRadialSelectiveBlur(
        sharpTarget: Bitmap,
        blurredSource: Bitmap,
        centerX: Float,
        centerY: Float,
        focusRadius: Float
    ) {
        val w = sharpTarget.width
        val h = sharpTarget.height
        val sharpPx = IntArray(w * h)
        val blurPx = IntArray(w * h)
        sharpTarget.getPixels(sharpPx, 0, w, 0, 0, w, h)
        blurredSource.getPixels(blurPx, 0, w, 0, 0, w, h)

        val cx = centerX * w
        val cy = centerY * h
        val minDim = min(w, h).toFloat()
        val innerR = focusRadius.coerceIn(0.08f, 0.7f) * minDim * 0.65f
        val outerR = innerR + minDim * 0.32f
        val span = (outerR - innerR).coerceAtLeast(1f)

        for (y in 0 until h) {
            val dy = y - cy
            val rowOff = y * w
            for (x in 0 until w) {
                val dx = x - cx
                val dist = sqrt(dx * dx + dy * dy)
                if (dist > innerR) {
                    val t = ((dist - innerR) / span).coerceIn(0f, 1f)
                    val p = sharpPx[rowOff + x]
                    val q = blurPx[rowOff + x]
                    val nr = (((p ushr 16) and 0xFF) * (1f - t) + ((q ushr 16) and 0xFF) * t).roundToInt()
                    val ng = (((p ushr 8) and 0xFF) * (1f - t) + ((q ushr 8) and 0xFF) * t).roundToInt()
                    val nb = ((p and 0xFF) * (1f - t) + (q and 0xFF) * t).roundToInt()
                    sharpPx[rowOff + x] = (p and -0x1000000) or (nr shl 16) or (ng shl 8) or nb
                }
            }
        }
        sharpTarget.setPixels(sharpPx, 0, w, 0, 0, w, h)
    }

    private fun applyEdgeAwareBackdropReplacement(
        bitmap: Bitmap,
        bgColor: Int,
        strength: Float
    ) {
        val w = bitmap.width
        val h = bitmap.height
        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
        // Sample border pixels to estimate backdrop color
        var sr = 0L; var sg = 0L; var sb = 0L; var count = 0
        for (x in 0 until w step max(1, w / 20)) {
            val top = pixels[x]
            val bot = pixels[(h - 1) * w + x]
            sr += ((top ushr 16) and 0xFF) + ((bot ushr 16) and 0xFF)
            sg += ((top ushr 8) and 0xFF) + ((bot ushr 8) and 0xFF)
            sb += (top and 0xFF) + (bot and 0xFF)
            count += 2
        }
        val refR = (sr / max(1, count)).toInt()
        val refG = (sg / max(1, count)).toInt()
        val refB = (sb / max(1, count)).toInt()

        val targetR = Color.red(bgColor)
        val targetG = Color.green(bgColor)
        val targetB = Color.blue(bgColor)
        val maxColorDist = 95f

        for (y in 0 until h) {
            val ny = abs((y / h.toFloat()) - 0.5f) * 2f
            for (x in 0 until w) {
                val nx = abs((x / w.toFloat()) - 0.5f) * 2f
                val edgeFactor = ((nx * nx + ny * ny) * 0.65f).coerceIn(0.15f, 1f)
                val idx = y * w + x
                val p = pixels[idx]
                val r = (p ushr 16) and 0xFF
                val g = (p ushr 8) and 0xFF
                val b = p and 0xFF
                val colorDist = sqrt(
                    ((r - refR) * (r - refR) + (g - refG) * (g - refG) + (b - refB) * (b - refB)).toFloat()
                )
                if (colorDist < maxColorDist) {
                    val sim = 1f - (colorDist / maxColorDist)
                    val blend = (sim * edgeFactor * strength).coerceIn(0f, 0.92f)
                    val nr = (r + (targetR - r) * blend).roundToInt().coerceIn(0, 255)
                    val ng = (g + (targetG - g) * blend).roundToInt().coerceIn(0, 255)
                    val nb = (b + (targetB - b) * blend).roundToInt().coerceIn(0, 255)
                    pixels[idx] = (p and -0x1000000) or (nr shl 16) or (ng shl 8) or nb
                }
            }
        }
        bitmap.setPixels(pixels, 0, w, 0, 0, w, h)
    }

    private fun drawVignette(bitmap: Bitmap, strength: Float) {
        val canvas = Canvas(bitmap)
        val w = bitmap.width.toFloat()
        val h = bitmap.height.toFloat()
        val radius = max(w, h) * 0.72f
        val alpha = ((strength / 100f) * 210f).roundToInt().coerceIn(0, 220)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                w / 2f,
                h / 2f,
                radius,
                intArrayOf(Color.TRANSPARENT, Color.TRANSPARENT, Color.argb(alpha, 8, 12, 18)),
                floatArrayOf(0f, 0.48f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w, h, paint)
    }

    private fun applyFilmGrain(bitmap: Bitmap, strength: Float, step: Int) {
        val w = bitmap.width
        val h = bitmap.height
        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
        val amp = (strength / 100f) * 42f
        var seed = 0x5DEECE66DL

        for (i in pixels.indices step step) {
            seed = (seed * 0x5DEECE66DL + 0xBL) and ((1L shl 48) - 1)
            val noise = ((((seed ushr 16) and 0xFF).toFloat() / 255f) - 0.5f) * 2f * amp
            val p = pixels[i]
            val r = (((p ushr 16) and 0xFF) + noise).roundToInt().coerceIn(0, 255)
            val g = (((p ushr 8) and 0xFF) + noise).roundToInt().coerceIn(0, 255)
            val b = ((p and 0xFF) + noise).roundToInt().coerceIn(0, 255)
            pixels[i] = (p and -0x1000000) or (r shl 16) or (g shl 8) or b
        }
        bitmap.setPixels(pixels, 0, w, 0, 0, w, h)
    }

    private fun drawVectorOverlays(context: Context, bitmap: Bitmap, state: EditState) {
        val canvas = Canvas(bitmap)
        val w = bitmap.width.toFloat()
        val h = bitmap.height.toFloat()
        val minDim = min(w, h)

        // Draw Strokes
        for (stroke in state.strokes) {
            if (stroke.points.size < 2) continue
            val path = Path().apply {
                moveTo(stroke.points.first().x * w, stroke.points.first().y * h)
                for (i in 1 until stroke.points.size) {
                    lineTo(stroke.points[i].x * w, stroke.points[i].y * h)
                }
            }
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
                color = stroke.colorArgb.toInt()
                strokeWidth = (stroke.widthNormalized * minDim).coerceAtLeast(3f)
                when (stroke.style) {
                    BrushStyle.PEN -> alpha = 255
                    BrushStyle.MARKER -> {
                        alpha = 185
                        strokeCap = Paint.Cap.SQUARE
                    }
                    BrushStyle.NEON -> {
                        setShadowLayer(strokeWidth * 0.9f, 0f, 0f, stroke.colorArgb.toInt())
                    }
                    BrushStyle.ERASER -> alpha = 105
                }
            }
            canvas.drawPath(path, paint)
        }

        // Draw Shapes
        for (shape in state.shapeOverlays) {
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = shape.colorArgb.toInt()
                style = if (shape.filled) Paint.Style.FILL else Paint.Style.STROKE
                strokeWidth = (shape.strokeWidthNormalized * minDim).coerceAtLeast(3f)
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            }
            val cx = shape.x * w
            val cy = shape.y * h
            val sw = shape.widthNormalized * minDim
            val sh = shape.heightNormalized * minDim
            val rect = RectF(cx - sw / 2f, cy - sh / 2f, cx + sw / 2f, cy + sh / 2f)

            when (shape.type) {
                ShapeType.CIRCLE -> canvas.drawOval(rect, paint)
                ShapeType.RECTANGLE -> canvas.drawRect(rect, paint)
                ShapeType.ROUNDED_RECT -> canvas.drawRoundRect(rect, sw * 0.18f, sw * 0.18f, paint)
                ShapeType.LINE -> canvas.drawLine(rect.left, rect.centerY(), rect.right, rect.centerY(), paint)
                ShapeType.ARROW -> {
                    canvas.drawLine(rect.left, rect.centerY(), rect.right, rect.centerY(), paint)
                    val head = sw * 0.22f
                    canvas.drawLine(rect.right - head, rect.centerY() - head, rect.right, rect.centerY(), paint)
                    canvas.drawLine(rect.right - head, rect.centerY() + head, rect.right, rect.centerY(), paint)
                }
                ShapeType.STAR -> {
                    val path = buildStarPath(cx, cy, sw * 0.5f, sw * 0.22f, 5)
                    canvas.drawPath(path, paint)
                }
                ShapeType.HEART -> {
                    val path = buildHeartPath(rect)
                    canvas.drawPath(path, paint)
                }
            }
        }

        // Draw Stickers
        for (sticker in state.stickerOverlays) {
            val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = minDim * 0.11f * sticker.scale
                textAlign = Paint.Align.CENTER
            }
            canvas.save()
            canvas.translate(sticker.x * w, sticker.y * h)
            canvas.rotate(sticker.rotation)
            val fm = paint.fontMetrics
            canvas.drawText(sticker.glyph, 0f, -(fm.ascent + fm.descent) / 2f, paint)
            canvas.restore()
        }

        // Draw Text Overlays
        for (item in state.textOverlays) {
            if (item.text.isBlank()) continue
            val typeface = resolveTypeface(context, item.font)
            val scaledTextSize = (item.sizeSp / 360f) * minDim
            val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = item.colorArgb.toInt()
                textSize = scaledTextSize.coerceAtLeast(16f)
                this.typeface = typeface
            }
            val align = when (item.alignment) {
                TextAlignOption.LEFT -> Layout.Alignment.ALIGN_NORMAL
                TextAlignOption.CENTER -> Layout.Alignment.ALIGN_CENTER
                TextAlignOption.RIGHT -> Layout.Alignment.ALIGN_OPPOSITE
            }
            val maxBoxW = (w * 0.82f).roundToInt().coerceAtLeast(60)
            val layout = StaticLayout.Builder.obtain(item.text, 0, item.text.length, tp, maxBoxW)
                .setAlignment(align)
                .build()
            val textW = (0 until layout.lineCount).maxOfOrNull { layout.getLineWidth(it) } ?: maxBoxW.toFloat()
            val textH = layout.height.toFloat()

            canvas.save()
            canvas.translate(item.x * w, item.y * h)
            canvas.rotate(item.rotation)
            if (item.hasBackgroundPill) {
                val padX = scaledTextSize * 0.45f
                val padY = scaledTextSize * 0.25f
                val pillRect = RectF(-textW / 2f - padX, -textH / 2f - padY, textW / 2f + padX, textH / 2f + padY)
                val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = item.backgroundColorArgb.toInt()
                }
                canvas.drawRoundRect(pillRect, scaledTextSize * 0.4f, scaledTextSize * 0.4f, pillPaint)
            }
            canvas.translate(-maxBoxW / 2f, -textH / 2f)
            layout.draw(canvas)
            canvas.restore()
        }

        // Watermark
        if (state.watermark.enabled && state.watermark.text.isNotBlank()) {
            val wmSize = (minDim * 0.036f).coerceAtLeast(16f)
            val wmPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                alpha = (state.watermark.opacity.coerceIn(0.1f, 1f) * 255).roundToInt()
                textSize = wmSize
                typeface = resolveTypeface(context, EditorFont.OUTFIT)
                setShadowLayer(4f, 1f, 2f, Color.argb(140, 0, 0, 0))
            }
            val margin = minDim * 0.04f
            when (state.watermark.position) {
                WatermarkPosition.BOTTOM_RIGHT -> {
                    wmPaint.textAlign = Paint.Align.RIGHT
                    canvas.drawText(state.watermark.text, w - margin, h - margin, wmPaint)
                }
                WatermarkPosition.BOTTOM_LEFT -> {
                    wmPaint.textAlign = Paint.Align.LEFT
                    canvas.drawText(state.watermark.text, margin, h - margin, wmPaint)
                }
                WatermarkPosition.TOP_RIGHT -> {
                    wmPaint.textAlign = Paint.Align.RIGHT
                    canvas.drawText(state.watermark.text, w - margin, margin + wmSize, wmPaint)
                }
                WatermarkPosition.CENTER -> {
                    wmPaint.textAlign = Paint.Align.CENTER
                    canvas.drawText(state.watermark.text, w / 2f, h / 2f, wmPaint)
                }
            }
        }
    }

    private fun applyFrame(
        source: Bitmap,
        style: FrameStyle,
        borderRatio: Float,
        customColor: Int
    ): Bitmap {
        val w = source.width
        val h = source.height
        val border = (min(w, h) * borderRatio.coerceIn(0.02f, 0.14f)).roundToInt().coerceAtLeast(8)
        val bottomExtra = if (style == FrameStyle.POLAROID) (border * 2.4f).roundToInt() else border

        val outW = w + border * 2
        val outH = h + border + bottomExtra
        val out = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        when (style) {
            FrameStyle.NONE -> return source
            FrameStyle.CLASSIC_WHITE, FrameStyle.POLAROID -> bgPaint.color = customColor
            FrameStyle.DARK_MATTE, FrameStyle.FILM_STRIP -> bgPaint.color = Color.parseColor("#101820")
            FrameStyle.OCEAN_GRADIENT -> {
                bgPaint.shader = LinearGradient(
                    0f, 0f, outW.toFloat(), outH.toFloat(),
                    intArrayOf(
                        Color.parseColor("#123B5D"),
                        Color.parseColor("#00A6A6"),
                        Color.parseColor("#38C9E7")
                    ),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
            FrameStyle.ROUNDED_CARD -> bgPaint.color = customColor
        }
        canvas.drawRect(0f, 0f, outW.toFloat(), outH.toFloat(), bgPaint)

        if (style == FrameStyle.ROUNDED_CARD) {
            val path = Path().apply {
                addRoundRect(
                    RectF(border.toFloat(), border.toFloat(), (border + w).toFloat(), (border + h).toFloat()),
                    border * 0.9f,
                    border * 0.9f,
                    Path.Direction.CW
                )
            }
            canvas.save()
            canvas.clipPath(path)
            canvas.drawBitmap(source, border.toFloat(), border.toFloat(), Paint(Paint.ANTI_ALIAS_FLAG))
            canvas.restore()
        } else {
            canvas.drawBitmap(source, border.toFloat(), border.toFloat(), Paint(Paint.ANTI_ALIAS_FLAG))
        }

        if (style == FrameStyle.FILM_STRIP) {
            val holePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E8EFF5") }
            val holeW = border * 0.55f
            val holeH = border * 0.42f
            val step = (holeW * 2.1f).coerceAtLeast(16f)
            var x = border.toFloat()
            while (x < outW - border) {
                canvas.drawRoundRect(
                    RectF(x, border * 0.28f, x + holeW, border * 0.28f + holeH),
                    4f, 4f, holePaint
                )
                canvas.drawRoundRect(
                    RectF(x, outH - border * 0.7f, x + holeW, outH - border * 0.7f + holeH),
                    4f, 4f, holePaint
                )
                x += step
            }
        }
        return out
    }

    private fun resolveTypeface(context: Context, font: EditorFont): Typeface {
        val resId = when (font) {
            EditorFont.OUTFIT -> R.font.outfit
            EditorFont.PLUS_JAKARTA -> R.font.plus_jakarta_sans
            EditorFont.PLAYFAIR -> R.font.playfair_display
            EditorFont.PACIFICO -> R.font.pacifico
            EditorFont.OSWALD -> R.font.oswald
            EditorFont.JETBRAINS_MONO -> R.font.jetbrains_mono
        }
        return runCatching { ResourcesCompat.getFont(context, resId) }.getOrNull() ?: Typeface.DEFAULT_BOLD
    }

    private fun buildStarPath(cx: Float, cy: Float, outerR: Float, innerR: Float, points: Int): Path {
        val path = Path()
        val step = PI / points
        for (i in 0 until points * 2) {
            val r = if (i % 2 == 0) outerR else innerR
            val angle = i * step - PI / 2.0
            val px = (cx + cos(angle) * r).toFloat()
            val py = (cy + sin(angle) * r).toFloat()
            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        path.close()
        return path
    }

    private fun buildHeartPath(rect: RectF): Path {
        val path = Path()
        val w = rect.width()
        val h = rect.height()
        val x = rect.left
        val y = rect.top
        path.moveTo(x + w / 2f, y + h * 0.88f)
        path.cubicTo(x + w * 0.05f, y + h * 0.56f, x + w * 0.02f, y + h * 0.16f, x + w * 0.28f, y + h * 0.12f)
        path.cubicTo(x + w * 0.42f, y + h * 0.10f, x + w * 0.5f, y + h * 0.24f, x + w * 0.5f, y + h * 0.28f)
        path.cubicTo(x + w * 0.5f, y + h * 0.24f, x + w * 0.58f, y + h * 0.10f, x + w * 0.72f, y + h * 0.12f)
        path.cubicTo(x + w * 0.98f, y + h * 0.16f, x + w * 0.95f, y + h * 0.56f, x + w / 2f, y + h * 0.88f)
        path.close()
        return path
    }

    private fun concatContrast(cm: ColorMatrix, scale: Float, translate: Float) {
        cm.postConcat(
            ColorMatrix(
                floatArrayOf(
                    scale, 0f, 0f, 0f, translate,
                    0f, scale, 0f, 0f, translate,
                    0f, 0f, scale, 0f, translate,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
    }

    private fun concatSaturation(cm: ColorMatrix, sat: Float) {
        cm.postConcat(ColorMatrix().apply { setSaturation(sat) })
    }

    private fun concatScaleAndBias(
        cm: ColorMatrix,
        rScale: Float,
        gScale: Float,
        bScale: Float,
        rBias: Float,
        gBias: Float,
        bBias: Float
    ) {
        cm.postConcat(
            ColorMatrix(
                floatArrayOf(
                    rScale, 0f, 0f, 0f, rBias,
                    0f, gScale, 0f, 0f, gBias,
                    0f, 0f, bScale, 0f, bBias,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
    }
}
