package com.example.model

import org.json.JSONArray
import org.json.JSONObject

enum class FilterPreset(val id: String, val displayName: String) {
    ORIGINAL("original", "Original"),
    NATURAL("natural", "Natural"),
    VIVID("vivid", "Vivid"),
    WARM("warm", "Warm"),
    COOL("cool", "Cool"),
    VINTAGE("vintage", "Vintage"),
    RETRO("retro", "Retro"),
    CINEMATIC("cinematic", "Cinematic"),
    PORTRAIT("portrait", "Portrait"),
    BEAUTY("beauty", "Beauty"),
    SOFT_GLOW("soft_glow", "Soft Glow"),
    GOLDEN_HOUR("golden_hour", "Golden Hour"),
    BLACK_WHITE("black_white", "Black & White"),
    CLASSIC_MONO("classic_mono", "Classic Mono"),
    DRAMATIC("dramatic", "Dramatic"),
    MATTE("matte", "Matte"),
    FADE("fade", "Fade"),
    FILM("film", "Film"),
    SUMMER("summer", "Summer"),
    NIGHT("night", "Night");

    companion object {
        fun fromId(id: String): FilterPreset = entries.firstOrNull { it.id == id } ?: ORIGINAL
    }
}

enum class AdjustmentParam(
    val label: String,
    val min: Float,
    val max: Float,
    val defaultValue: Float = 0f
) {
    BRIGHTNESS("Brightness", -100f, 100f),
    CONTRAST("Contrast", -100f, 100f),
    SATURATION("Saturation", -100f, 100f),
    EXPOSURE("Exposure", -100f, 100f),
    TEMPERATURE("Temperature", -100f, 100f),
    TINT("Tint", -100f, 100f),
    HIGHLIGHTS("Highlights", -100f, 100f),
    SHADOWS("Shadows", -100f, 100f),
    WHITES("Whites", -100f, 100f),
    BLACKS("Blacks", -100f, 100f),
    SHARPNESS("Sharpness", 0f, 100f),
    CLARITY("Clarity", -100f, 100f),
    VIBRANCE("Vibrance", -100f, 100f),
    FADE("Fade", 0f, 100f),
    VIGNETTE("Vignette", 0f, 100f),
    GRAIN("Grain", 0f, 100f),
    BLUR("Blur", 0f, 100f),
    HUE("Hue", -180f, 180f),
    GAMMA("Gamma", -100f, 100f)
}

data class BasicAdjustments(
    val brightness: Float = 0f,
    val contrast: Float = 0f,
    val saturation: Float = 0f,
    val exposure: Float = 0f,
    val temperature: Float = 0f,
    val tint: Float = 0f,
    val highlights: Float = 0f,
    val shadows: Float = 0f,
    val whites: Float = 0f,
    val blacks: Float = 0f,
    val sharpness: Float = 0f,
    val clarity: Float = 0f,
    val vibrance: Float = 0f,
    val fade: Float = 0f,
    val vignette: Float = 0f,
    val grain: Float = 0f,
    val blur: Float = 0f,
    val hue: Float = 0f,
    val gamma: Float = 0f
) {
    fun get(param: AdjustmentParam): Float = when (param) {
        AdjustmentParam.BRIGHTNESS -> brightness
        AdjustmentParam.CONTRAST -> contrast
        AdjustmentParam.SATURATION -> saturation
        AdjustmentParam.EXPOSURE -> exposure
        AdjustmentParam.TEMPERATURE -> temperature
        AdjustmentParam.TINT -> tint
        AdjustmentParam.HIGHLIGHTS -> highlights
        AdjustmentParam.SHADOWS -> shadows
        AdjustmentParam.WHITES -> whites
        AdjustmentParam.BLACKS -> blacks
        AdjustmentParam.SHARPNESS -> sharpness
        AdjustmentParam.CLARITY -> clarity
        AdjustmentParam.VIBRANCE -> vibrance
        AdjustmentParam.FADE -> fade
        AdjustmentParam.VIGNETTE -> vignette
        AdjustmentParam.GRAIN -> grain
        AdjustmentParam.BLUR -> blur
        AdjustmentParam.HUE -> hue
        AdjustmentParam.GAMMA -> gamma
    }

    fun set(param: AdjustmentParam, value: Float): BasicAdjustments = when (param) {
        AdjustmentParam.BRIGHTNESS -> copy(brightness = value)
        AdjustmentParam.CONTRAST -> copy(contrast = value)
        AdjustmentParam.SATURATION -> copy(saturation = value)
        AdjustmentParam.EXPOSURE -> copy(exposure = value)
        AdjustmentParam.TEMPERATURE -> copy(temperature = value)
        AdjustmentParam.TINT -> copy(tint = value)
        AdjustmentParam.HIGHLIGHTS -> copy(highlights = value)
        AdjustmentParam.SHADOWS -> copy(shadows = value)
        AdjustmentParam.WHITES -> copy(whites = value)
        AdjustmentParam.BLACKS -> copy(blacks = value)
        AdjustmentParam.SHARPNESS -> copy(sharpness = value)
        AdjustmentParam.CLARITY -> copy(clarity = value)
        AdjustmentParam.VIBRANCE -> copy(vibrance = value)
        AdjustmentParam.FADE -> copy(fade = value)
        AdjustmentParam.VIGNETTE -> copy(vignette = value)
        AdjustmentParam.GRAIN -> copy(grain = value)
        AdjustmentParam.BLUR -> copy(blur = value)
        AdjustmentParam.HUE -> copy(hue = value)
        AdjustmentParam.GAMMA -> copy(gamma = value)
    }

    fun isIdentity(): Boolean =
        brightness == 0f && contrast == 0f && saturation == 0f && exposure == 0f &&
            temperature == 0f && tint == 0f && highlights == 0f && shadows == 0f &&
            whites == 0f && blacks == 0f && sharpness == 0f && clarity == 0f &&
            vibrance == 0f && fade == 0f && vignette == 0f && grain == 0f &&
            blur == 0f && hue == 0f && gamma == 0f

    fun toJson(): JSONObject = JSONObject().apply {
        put("brightness", brightness.toDouble())
        put("contrast", contrast.toDouble())
        put("saturation", saturation.toDouble())
        put("exposure", exposure.toDouble())
        put("temperature", temperature.toDouble())
        put("tint", tint.toDouble())
        put("highlights", highlights.toDouble())
        put("shadows", shadows.toDouble())
        put("whites", whites.toDouble())
        put("blacks", blacks.toDouble())
        put("sharpness", sharpness.toDouble())
        put("clarity", clarity.toDouble())
        put("vibrance", vibrance.toDouble())
        put("fade", fade.toDouble())
        put("vignette", vignette.toDouble())
        put("grain", grain.toDouble())
        put("blur", blur.toDouble())
        put("hue", hue.toDouble())
        put("gamma", gamma.toDouble())
    }

    companion object {
        fun fromJson(obj: JSONObject?): BasicAdjustments {
            if (obj == null) return BasicAdjustments()
            return BasicAdjustments(
                brightness = obj.optDouble("brightness", 0.0).toFloat(),
                contrast = obj.optDouble("contrast", 0.0).toFloat(),
                saturation = obj.optDouble("saturation", 0.0).toFloat(),
                exposure = obj.optDouble("exposure", 0.0).toFloat(),
                temperature = obj.optDouble("temperature", 0.0).toFloat(),
                tint = obj.optDouble("tint", 0.0).toFloat(),
                highlights = obj.optDouble("highlights", 0.0).toFloat(),
                shadows = obj.optDouble("shadows", 0.0).toFloat(),
                whites = obj.optDouble("whites", 0.0).toFloat(),
                blacks = obj.optDouble("blacks", 0.0).toFloat(),
                sharpness = obj.optDouble("sharpness", 0.0).toFloat(),
                clarity = obj.optDouble("clarity", 0.0).toFloat(),
                vibrance = obj.optDouble("vibrance", 0.0).toFloat(),
                fade = obj.optDouble("fade", 0.0).toFloat(),
                vignette = obj.optDouble("vignette", 0.0).toFloat(),
                grain = obj.optDouble("grain", 0.0).toFloat(),
                blur = obj.optDouble("blur", 0.0).toFloat(),
                hue = obj.optDouble("hue", 0.0).toFloat(),
                gamma = obj.optDouble("gamma", 0.0).toFloat()
            )
        }
    }
}

enum class CropPreset(val label: String, val aspectRatio: Float?) {
    FREE("Free", null),
    SQUARE_1_1("1:1", 1f),
    RATIO_4_3("4:3", 4f / 3f),
    RATIO_3_4("3:4", 3f / 4f),
    RATIO_16_9("16:9", 16f / 9f),
    RATIO_9_16("9:16", 9f / 16f),
    IG_POST("IG Post", 4f / 5f),
    IG_STORY("IG Story", 9f / 16f)
}

data class TransformState(
    val cropPreset: CropPreset = CropPreset.FREE,
    val cropLeft: Float = 0f,
    val cropTop: Float = 0f,
    val cropRight: Float = 1f,
    val cropBottom: Float = 1f,
    val rotationDegrees: Int = 0,
    val straightenDegrees: Float = 0f,
    val flipHorizontal: Boolean = false,
    val flipVertical: Boolean = false,
    val perspectiveX: Float = 0f,
    val perspectiveY: Float = 0f,
    val resizeWidth: Int? = null,
    val resizeHeight: Int? = null
) {
    fun hasCrop(): Boolean =
        cropLeft > 0.005f || cropTop > 0.005f || cropRight < 0.995f || cropBottom < 0.995f

    fun toJson(): JSONObject = JSONObject().apply {
        put("cropPreset", cropPreset.name)
        put("cropLeft", cropLeft.toDouble())
        put("cropTop", cropTop.toDouble())
        put("cropRight", cropRight.toDouble())
        put("cropBottom", cropBottom.toDouble())
        put("rotationDegrees", rotationDegrees)
        put("straightenDegrees", straightenDegrees.toDouble())
        put("flipHorizontal", flipHorizontal)
        put("flipVertical", flipVertical)
        put("perspectiveX", perspectiveX.toDouble())
        put("perspectiveY", perspectiveY.toDouble())
        resizeWidth?.let { put("resizeWidth", it) }
        resizeHeight?.let { put("resizeHeight", it) }
    }

    companion object {
        fun fromJson(obj: JSONObject?): TransformState {
            if (obj == null) return TransformState()
            val preset = runCatching { CropPreset.valueOf(obj.optString("cropPreset", "FREE")) }
                .getOrDefault(CropPreset.FREE)
            return TransformState(
                cropPreset = preset,
                cropLeft = obj.optDouble("cropLeft", 0.0).toFloat().coerceIn(0f, 0.95f),
                cropTop = obj.optDouble("cropTop", 0.0).toFloat().coerceIn(0f, 0.95f),
                cropRight = obj.optDouble("cropRight", 1.0).toFloat().coerceIn(0.05f, 1f),
                cropBottom = obj.optDouble("cropBottom", 1.0).toFloat().coerceIn(0.05f, 1f),
                rotationDegrees = obj.optInt("rotationDegrees", 0),
                straightenDegrees = obj.optDouble("straightenDegrees", 0.0).toFloat(),
                flipHorizontal = obj.optBoolean("flipHorizontal", false),
                flipVertical = obj.optBoolean("flipVertical", false),
                perspectiveX = obj.optDouble("perspectiveX", 0.0).toFloat(),
                perspectiveY = obj.optDouble("perspectiveY", 0.0).toFloat(),
                resizeWidth = if (obj.has("resizeWidth")) obj.optInt("resizeWidth") else null,
                resizeHeight = if (obj.has("resizeHeight")) obj.optInt("resizeHeight") else null
            )
        }
    }
}

data class NormalizedPoint(val x: Float, val y: Float)

enum class BrushStyle(val label: String) {
    PEN("Pen"),
    MARKER("Marker"),
    NEON("Neon"),
    ERASER("Highlighter")
}

data class DrawStroke(
    val id: Long,
    val points: List<NormalizedPoint>,
    val colorArgb: Long,
    val widthNormalized: Float,
    val style: BrushStyle = BrushStyle.PEN
)

enum class EditorFont(val id: String, val displayName: String) {
    OUTFIT("outfit", "Outfit"),
    PLUS_JAKARTA("jakarta", "Jakarta"),
    PLAYFAIR("playfair", "Playfair"),
    PACIFICO("pacifico", "Pacifico"),
    OSWALD("oswald", "Oswald"),
    JETBRAINS_MONO("mono", "Mono")
}

enum class TextAlignOption(val label: String) {
    LEFT("Left"),
    CENTER("Center"),
    RIGHT("Right")
}

data class TextOverlay(
    val id: Long,
    val text: String,
    val font: EditorFont = EditorFont.OUTFIT,
    val sizeSp: Float = 28f,
    val colorArgb: Long = 0xFFFFFFFF,
    val alignment: TextAlignOption = TextAlignOption.CENTER,
    val x: Float = 0.5f,
    val y: Float = 0.5f,
    val rotation: Float = 0f,
    val hasBackgroundPill: Boolean = false,
    val backgroundColorArgb: Long = 0x99123B5D
)

data class StickerOverlay(
    val id: Long,
    val glyph: String,
    val scale: Float = 1f,
    val x: Float = 0.5f,
    val y: Float = 0.5f,
    val rotation: Float = 0f
)

enum class ShapeType(val label: String) {
    CIRCLE("Circle"),
    RECTANGLE("Box"),
    ROUNDED_RECT("Rounded"),
    STAR("Star"),
    HEART("Heart"),
    ARROW("Arrow"),
    LINE("Line")
}

data class ShapeOverlay(
    val id: Long,
    val type: ShapeType,
    val colorArgb: Long = 0xFF38C9E7,
    val strokeWidthNormalized: Float = 0.008f,
    val filled: Boolean = false,
    val x: Float = 0.5f,
    val y: Float = 0.5f,
    val widthNormalized: Float = 0.28f,
    val heightNormalized: Float = 0.28f
)

enum class FrameStyle(val label: String) {
    NONE("None"),
    CLASSIC_WHITE("Classic"),
    DARK_MATTE("Matte"),
    OCEAN_GRADIENT("Ocean"),
    POLAROID("Polaroid"),
    FILM_STRIP("Film"),
    ROUNDED_CARD("Rounded")
}

data class FrameConfig(
    val style: FrameStyle = FrameStyle.NONE,
    val borderWidthRatio: Float = 0.05f,
    val colorArgb: Long = 0xFFFFFFFF
)

enum class WatermarkPosition(val label: String) {
    BOTTOM_RIGHT("Bottom Right"),
    BOTTOM_LEFT("Bottom Left"),
    TOP_RIGHT("Top Right"),
    CENTER("Center")
}

data class WatermarkConfig(
    val enabled: Boolean = false,
    val text: String = "Wave Photo",
    val opacity: Float = 0.65f,
    val position: WatermarkPosition = WatermarkPosition.BOTTOM_RIGHT
)

data class SelectiveEffects(
    val backgroundBlurStrength: Float = 0f,
    val focusCenterX: Float = 0.5f,
    val focusCenterY: Float = 0.5f,
    val focusRadius: Float = 0.34f,
    val doubleExposureUri: String? = null,
    val doubleExposureOpacity: Float = 0.45f,
    val bgReplaceColorArgb: Long? = null,
    val bgReplaceStrength: Float = 0f
)

enum class RetouchSpotType(val label: String) {
    BLEMISH_HEAL("Blemish"),
    RED_EYE_FIX("Red-Eye"),
    TEETH_WHITEN("Whiten"),
    BRIGHTEN("Brighten")
}

data class RetouchSpot(
    val id: Long,
    val x: Float,
    val y: Float,
    val radiusNormalized: Float = 0.035f,
    val type: RetouchSpotType = RetouchSpotType.BLEMISH_HEAL
)

data class RetouchConfig(
    val skinSmoothStrength: Float = 0f,
    val portraitEnhanceStrength: Float = 0f,
    val teethWhitenStrength: Float = 0f,
    val spots: List<RetouchSpot> = emptyList()
)

data class EditState(
    val adjustments: BasicAdjustments = BasicAdjustments(),
    val filter: FilterPreset = FilterPreset.ORIGINAL,
    val filterIntensity: Float = 1f,
    val transform: TransformState = TransformState(),
    val strokes: List<DrawStroke> = emptyList(),
    val textOverlays: List<TextOverlay> = emptyList(),
    val stickerOverlays: List<StickerOverlay> = emptyList(),
    val shapeOverlays: List<ShapeOverlay> = emptyList(),
    val frame: FrameConfig = FrameConfig(),
    val watermark: WatermarkConfig = WatermarkConfig(),
    val selective: SelectiveEffects = SelectiveEffects(),
    val retouch: RetouchConfig = RetouchConfig(),
    val aiBaseImagePath: String? = null
) {
    fun toJsonString(): String {
        val root = JSONObject()
        root.put("adjustments", adjustments.toJson())
        root.put("filter", filter.id)
        root.put("filterIntensity", filterIntensity.toDouble())
        root.put("transform", transform.toJson())

        val strokeArr = JSONArray()
        strokes.forEach { s ->
            val obj = JSONObject()
            obj.put("id", s.id)
            obj.put("colorArgb", s.colorArgb)
            obj.put("widthNormalized", s.widthNormalized.toDouble())
            obj.put("style", s.style.name)
            val pts = JSONArray()
            s.points.forEach { p ->
                pts.put(JSONObject().put("x", p.x.toDouble()).put("y", p.y.toDouble()))
            }
            obj.put("points", pts)
            strokeArr.put(obj)
        }
        root.put("strokes", strokeArr)

        val textArr = JSONArray()
        textOverlays.forEach { t ->
            textArr.put(
                JSONObject()
                    .put("id", t.id)
                    .put("text", t.text)
                    .put("font", t.font.name)
                    .put("sizeSp", t.sizeSp.toDouble())
                    .put("colorArgb", t.colorArgb)
                    .put("alignment", t.alignment.name)
                    .put("x", t.x.toDouble())
                    .put("y", t.y.toDouble())
                    .put("rotation", t.rotation.toDouble())
                    .put("hasBackgroundPill", t.hasBackgroundPill)
                    .put("backgroundColorArgb", t.backgroundColorArgb)
            )
        }
        root.put("textOverlays", textArr)

        val stickerArr = JSONArray()
        stickerOverlays.forEach { st ->
            stickerArr.put(
                JSONObject()
                    .put("id", st.id)
                    .put("glyph", st.glyph)
                    .put("scale", st.scale.toDouble())
                    .put("x", st.x.toDouble())
                    .put("y", st.y.toDouble())
                    .put("rotation", st.rotation.toDouble())
            )
        }
        root.put("stickerOverlays", stickerArr)

        val shapeArr = JSONArray()
        shapeOverlays.forEach { sh ->
            shapeArr.put(
                JSONObject()
                    .put("id", sh.id)
                    .put("type", sh.type.name)
                    .put("colorArgb", sh.colorArgb)
                    .put("strokeWidthNormalized", sh.strokeWidthNormalized.toDouble())
                    .put("filled", sh.filled)
                    .put("x", sh.x.toDouble())
                    .put("y", sh.y.toDouble())
                    .put("widthNormalized", sh.widthNormalized.toDouble())
                    .put("heightNormalized", sh.heightNormalized.toDouble())
            )
        }
        root.put("shapeOverlays", shapeArr)

        root.put(
            "frame",
            JSONObject()
                .put("style", frame.style.name)
                .put("borderWidthRatio", frame.borderWidthRatio.toDouble())
                .put("colorArgb", frame.colorArgb)
        )
        root.put(
            "watermark",
            JSONObject()
                .put("enabled", watermark.enabled)
                .put("text", watermark.text)
                .put("opacity", watermark.opacity.toDouble())
                .put("position", watermark.position.name)
        )
        root.put(
            "selective",
            JSONObject()
                .put("backgroundBlurStrength", selective.backgroundBlurStrength.toDouble())
                .put("focusCenterX", selective.focusCenterX.toDouble())
                .put("focusCenterY", selective.focusCenterY.toDouble())
                .put("focusRadius", selective.focusRadius.toDouble())
                .put("doubleExposureOpacity", selective.doubleExposureOpacity.toDouble())
                .put("bgReplaceStrength", selective.bgReplaceStrength.toDouble())
                .apply {
                    selective.doubleExposureUri?.let { put("doubleExposureUri", it) }
                    selective.bgReplaceColorArgb?.let { put("bgReplaceColorArgb", it) }
                }
        )
        val spotArr = JSONArray()
        retouch.spots.forEach { sp ->
            spotArr.put(
                JSONObject()
                    .put("id", sp.id)
                    .put("x", sp.x.toDouble())
                    .put("y", sp.y.toDouble())
                    .put("radiusNormalized", sp.radiusNormalized.toDouble())
                    .put("type", sp.type.name)
            )
        }
        root.put(
            "retouch",
            JSONObject()
                .put("skinSmoothStrength", retouch.skinSmoothStrength.toDouble())
                .put("portraitEnhanceStrength", retouch.portraitEnhanceStrength.toDouble())
                .put("teethWhitenStrength", retouch.teethWhitenStrength.toDouble())
                .put("spots", spotArr)
        )
        aiBaseImagePath?.let { root.put("aiBaseImagePath", it) }
        return root.toString()
    }

    companion object {
        fun fromJsonString(json: String?): EditState {
            if (json.isNullOrBlank()) return EditState()
            return runCatching {
                val root = JSONObject(json)
                val adjustments = BasicAdjustments.fromJson(root.optJSONObject("adjustments"))
                val filter = FilterPreset.fromId(root.optString("filter", "original"))
                val filterIntensity = root.optDouble("filterIntensity", 1.0).toFloat()
                val transform = TransformState.fromJson(root.optJSONObject("transform"))

                val strokes = mutableListOf<DrawStroke>()
                val strokeArr = root.optJSONArray("strokes")
                if (strokeArr != null) {
                    for (i in 0 until strokeArr.length()) {
                        val obj = strokeArr.getJSONObject(i)
                        val ptsArr = obj.optJSONArray("points") ?: JSONArray()
                        val pts = buildList {
                            for (j in 0 until ptsArr.length()) {
                                val p = ptsArr.getJSONObject(j)
                                add(
                                    NormalizedPoint(
                                        p.optDouble("x", 0.0).toFloat(),
                                        p.optDouble("y", 0.0).toFloat()
                                    )
                                )
                            }
                        }
                        strokes.add(
                            DrawStroke(
                                id = obj.optLong("id", i.toLong()),
                                points = pts,
                                colorArgb = obj.optLong("colorArgb", 0xFF38C9E7),
                                widthNormalized = obj.optDouble("widthNormalized", 0.012).toFloat(),
                                style = runCatching {
                                    BrushStyle.valueOf(obj.optString("style", "PEN"))
                                }.getOrDefault(BrushStyle.PEN)
                            )
                        )
                    }
                }

                val textOverlays = mutableListOf<TextOverlay>()
                val textArr = root.optJSONArray("textOverlays")
                if (textArr != null) {
                    for (i in 0 until textArr.length()) {
                        val obj = textArr.getJSONObject(i)
                        textOverlays.add(
                            TextOverlay(
                                id = obj.optLong("id", i.toLong()),
                                text = obj.optString("text", ""),
                                font = runCatching {
                                    EditorFont.valueOf(obj.optString("font", "OUTFIT"))
                                }.getOrDefault(EditorFont.OUTFIT),
                                sizeSp = obj.optDouble("sizeSp", 28.0).toFloat(),
                                colorArgb = obj.optLong("colorArgb", 0xFFFFFFFF),
                                alignment = runCatching {
                                    TextAlignOption.valueOf(obj.optString("alignment", "CENTER"))
                                }.getOrDefault(TextAlignOption.CENTER),
                                x = obj.optDouble("x", 0.5).toFloat(),
                                y = obj.optDouble("y", 0.5).toFloat(),
                                rotation = obj.optDouble("rotation", 0.0).toFloat(),
                                hasBackgroundPill = obj.optBoolean("hasBackgroundPill", false),
                                backgroundColorArgb = obj.optLong("backgroundColorArgb", 0x99123B5D)
                            )
                        )
                    }
                }

                val stickerOverlays = mutableListOf<StickerOverlay>()
                val stickerArr = root.optJSONArray("stickerOverlays")
                if (stickerArr != null) {
                    for (i in 0 until stickerArr.length()) {
                        val obj = stickerArr.getJSONObject(i)
                        stickerOverlays.add(
                            StickerOverlay(
                                id = obj.optLong("id", i.toLong()),
                                glyph = obj.optString("glyph", "✨"),
                                scale = obj.optDouble("scale", 1.0).toFloat(),
                                x = obj.optDouble("x", 0.5).toFloat(),
                                y = obj.optDouble("y", 0.5).toFloat(),
                                rotation = obj.optDouble("rotation", 0.0).toFloat()
                            )
                        )
                    }
                }

                val shapeOverlays = mutableListOf<ShapeOverlay>()
                val shapeArr = root.optJSONArray("shapeOverlays")
                if (shapeArr != null) {
                    for (i in 0 until shapeArr.length()) {
                        val obj = shapeArr.getJSONObject(i)
                        shapeOverlays.add(
                            ShapeOverlay(
                                id = obj.optLong("id", i.toLong()),
                                type = runCatching {
                                    ShapeType.valueOf(obj.optString("type", "CIRCLE"))
                                }.getOrDefault(ShapeType.CIRCLE),
                                colorArgb = obj.optLong("colorArgb", 0xFF38C9E7),
                                strokeWidthNormalized = obj.optDouble("strokeWidthNormalized", 0.008).toFloat(),
                                filled = obj.optBoolean("filled", false),
                                x = obj.optDouble("x", 0.5).toFloat(),
                                y = obj.optDouble("y", 0.5).toFloat(),
                                widthNormalized = obj.optDouble("widthNormalized", 0.28).toFloat(),
                                heightNormalized = obj.optDouble("heightNormalized", 0.28).toFloat()
                            )
                        )
                    }
                }

                val frameObj = root.optJSONObject("frame")
                val frame = if (frameObj != null) {
                    FrameConfig(
                        style = runCatching {
                            FrameStyle.valueOf(frameObj.optString("style", "NONE"))
                        }.getOrDefault(FrameStyle.NONE),
                        borderWidthRatio = frameObj.optDouble("borderWidthRatio", 0.05).toFloat(),
                        colorArgb = frameObj.optLong("colorArgb", 0xFFFFFFFF)
                    )
                } else FrameConfig()

                val wmObj = root.optJSONObject("watermark")
                val watermark = if (wmObj != null) {
                    WatermarkConfig(
                        enabled = wmObj.optBoolean("enabled", false),
                        text = wmObj.optString("text", "Wave Photo"),
                        opacity = wmObj.optDouble("opacity", 0.65).toFloat(),
                        position = runCatching {
                            WatermarkPosition.valueOf(wmObj.optString("position", "BOTTOM_RIGHT"))
                        }.getOrDefault(WatermarkPosition.BOTTOM_RIGHT)
                    )
                } else WatermarkConfig()

                val selObj = root.optJSONObject("selective")
                val selective = if (selObj != null) {
                    SelectiveEffects(
                        backgroundBlurStrength = selObj.optDouble("backgroundBlurStrength", 0.0).toFloat(),
                        focusCenterX = selObj.optDouble("focusCenterX", 0.5).toFloat(),
                        focusCenterY = selObj.optDouble("focusCenterY", 0.5).toFloat(),
                        focusRadius = selObj.optDouble("focusRadius", 0.34).toFloat(),
                        doubleExposureUri = if (selObj.has("doubleExposureUri")) selObj.optString("doubleExposureUri") else null,
                        doubleExposureOpacity = selObj.optDouble("doubleExposureOpacity", 0.45).toFloat(),
                        bgReplaceColorArgb = if (selObj.has("bgReplaceColorArgb")) selObj.optLong("bgReplaceColorArgb") else null,
                        bgReplaceStrength = selObj.optDouble("bgReplaceStrength", 0.0).toFloat()
                    )
                } else SelectiveEffects()

                val retObj = root.optJSONObject("retouch")
                val spots = mutableListOf<RetouchSpot>()
                val spotArr = retObj?.optJSONArray("spots")
                if (spotArr != null) {
                    for (i in 0 until spotArr.length()) {
                        val sp = spotArr.getJSONObject(i)
                        spots.add(
                            RetouchSpot(
                                id = sp.optLong("id", i.toLong()),
                                x = sp.optDouble("x", 0.5).toFloat(),
                                y = sp.optDouble("y", 0.5).toFloat(),
                                radiusNormalized = sp.optDouble("radiusNormalized", 0.035).toFloat(),
                                type = runCatching {
                                    RetouchSpotType.valueOf(sp.optString("type", "BLEMISH_HEAL"))
                                }.getOrDefault(RetouchSpotType.BLEMISH_HEAL)
                            )
                        )
                    }
                }
                val retouch = if (retObj != null) {
                    RetouchConfig(
                        skinSmoothStrength = retObj.optDouble("skinSmoothStrength", 0.0).toFloat(),
                        portraitEnhanceStrength = retObj.optDouble("portraitEnhanceStrength", 0.0).toFloat(),
                        teethWhitenStrength = retObj.optDouble("teethWhitenStrength", 0.0).toFloat(),
                        spots = spots
                    )
                } else RetouchConfig()

                val aiPath = if (root.has("aiBaseImagePath")) root.optString("aiBaseImagePath") else null

                EditState(
                    adjustments = adjustments,
                    filter = filter,
                    filterIntensity = filterIntensity,
                    transform = transform,
                    strokes = strokes,
                    textOverlays = textOverlays,
                    stickerOverlays = stickerOverlays,
                    shapeOverlays = shapeOverlays,
                    frame = frame,
                    watermark = watermark,
                    selective = selective,
                    retouch = retouch,
                    aiBaseImagePath = aiPath
                )
            }.getOrDefault(EditState())
        }
    }
}
