package com.example.ai

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import com.example.imaging.ImageDecoder
import com.example.imaging.MemoryManager
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlin.math.max
import kotlin.math.roundToInt

private const val TAG = "AiPhotoRepository"
private const val IMAGE_EDIT_TIMEOUT_MS = 60_000L

enum class AiToolPreset(
    val title: String,
    val subtitle: String,
    val basePrompt: String,
    val needsDetailInput: Boolean = false,
    val detailHint: String = ""
) {
    AI_ENHANCE(
        title = "AI Enhance",
        subtitle = "Sharpen details, balance tone & clarity",
        basePrompt = "Enhance this photo naturally: improve sharpness, dynamic range, tonal balance, and fine detail while keeping the subject and scene completely authentic."
    ),
    AI_BG_REMOVE(
        title = "AI Background Removal",
        subtitle = "Isolate subject on a clean studio backdrop",
        basePrompt = "Remove the entire background cleanly around the main subject, preserving fine hair and edge details, and place the isolated subject on a crisp pure white studio background."
    ),
    AI_BG_REPLACE(
        title = "AI Background Replacement",
        subtitle = "Swap scene while matching lighting",
        basePrompt = "Replace the background with a scenic natural setting while keeping the main subject intact and realistically matching lighting and shadows.",
        needsDetailInput = true,
        detailHint = "Describe the new background (e.g., serene tropical beach at sunset)"
    ),
    AI_OBJECT_REMOVE(
        title = "AI Object Removal",
        subtitle = "Cleanly erase distractions",
        basePrompt = "Remove unwanted background distractions and clutter cleanly, seamlessly reconstructing the area behind them.",
        needsDetailInput = true,
        detailHint = "What should be removed? (e.g., trash bin on the left, people in background)"
    ),
    AI_OBJECT_ADD(
        title = "AI Object Addition",
        subtitle = "Insert realistic elements into the scene",
        basePrompt = "Realistically add the requested element into the photo with matching perspective, scale, shadows, and lighting.",
        needsDetailInput = true,
        detailHint = "Describe what to add (e.g., a bouquet of wildflowers on the table)"
    ),
    AI_IMAGE_RESTORE(
        title = "AI Image Restoration",
        subtitle = "Fix blur, compression & noise",
        basePrompt = "Restore this image by reducing noise, compression artifacts, and motion blur while reconstructing crisp natural textures."
    ),
    AI_PORTRAIT_ENHANCE(
        title = "AI Portrait Enhancement",
        subtitle = "Studio portrait lighting & natural skin",
        basePrompt = "Transform this into a refined studio-quality portrait with flattering soft key lighting, natural skin texture, crisp eyes, and gentle background depth-of-field."
    ),
    AI_LIGHTING_CORRECTION(
        title = "AI Lighting Correction",
        subtitle = "Fix harsh shadows or underexposure",
        basePrompt = "Correct uneven lighting in this photo: lift dark shadows, recover blown highlights, and apply balanced natural illumination across the subject."
    ),
    AI_COLOR_CORRECTION(
        title = "AI Colour Correction",
        subtitle = "True-to-life white balance & rich hues",
        basePrompt = "Perform professional color grading and white-balance correction so skin tones, whites, and natural colors look vibrant, accurate, and balanced."
    ),
    AI_PHOTO_EXPANSION(
        title = "AI Photo Expansion",
        subtitle = "Widen framing & extend surroundings",
        basePrompt = "Zoom out slightly and naturally outpaint and extend the surrounding environment around all edges of this photograph seamlessly."
    ),
    AI_STYLE_TRANSFORM(
        title = "AI Style Transformation",
        subtitle = "Cinematic, DSLR, or artistic style",
        basePrompt = "Reimagine this photo with the requested artistic or photographic style while preserving the core composition and subject identity.",
        needsDetailInput = true,
        detailHint = "Style (e.g., cinematic 35mm film, watercolor illustration)"
    ),
    AI_OLD_PHOTO_RESTORE(
        title = "AI Old Photo Restoration",
        subtitle = "Repair scratches, creases & colorize",
        basePrompt = "Restore this vintage or damaged photograph: remove scratches, dust, creases, and fading, sharpen facial details, and apply realistic natural colorization if monochrome."
    ),
    AI_UPSCALING(
        title = "AI Image Upscaling",
        subtitle = "Enhance fine detail & clarity",
        basePrompt = "Upscale and refine this image with crisp edges, clean micro-textures, and high-resolution photographic clarity without introducing artifacts."
    )
}

object AiPromptCatalog {
    val examples: List<String> = listOf(
        "Change the background to a beautiful garden.",
        "Make this photo look like a professional studio portrait.",
        "Change the person's clothes to a formal suit.",
        "Make the image look like a cinematic photograph.",
        "Improve lighting and make the photo brighter.",
        "Remove unwanted objects from the background.",
        "Add a beautiful sunset background.",
        "Turn this picture into a professional passport-style photo.",
        "Make the photo look like a high-quality DSLR photograph.",
        "Change the background to a beach.",
        "Make the image look like a beautiful wedding photograph.",
        "Convert the picture into an artistic illustration."
    )
}

sealed interface AiEditResult {
    data class Success(val bitmap: Bitmap) : AiEditResult
    data class Error(val message: String, val isRecoverable: Boolean = true) : AiEditResult
}

class AiPhotoRepository(private val context: Context) {

    // Lazy initialization per Firebase AI Logic best practices
    private val imageEditModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-nano-banana-2.1",
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
            }
        )
    }

    suspend fun editPhotoWithPrompt(
        sourcePathOrUri: String?,
        preloadedBitmap: Bitmap?,
        instruction: String,
        targetResolutionLabel: String = "1K"
    ): AiEditResult {
        if (instruction.isBlank()) {
            return AiEditResult.Error("Please enter an editing instruction or select an AI tool.")
        }

        val inputBitmap = withContext(Dispatchers.IO) {
            val profile = MemoryManager.getMemoryProfile(context)
            when {
                preloadedBitmap != null && !preloadedBitmap.isRecycled -> {
                    scaleDownForAi(preloadedBitmap, profile.maxAiUploadEdgePx)
                }
                !sourcePathOrUri.isNullOrBlank() -> {
                    ImageDecoder.decodeSampledBitmap(
                        context = context,
                        source = sourcePathOrUri,
                        maxEdgePx = profile.maxAiUploadEdgePx,
                        preferLowMemConfig = false
                    )
                }
                else -> null
            }
        } ?: return AiEditResult.Error("Please select or capture a photo first.")

        val fullPrompt = buildString {
            append(instruction.trim())
            if (targetResolutionLabel == "2K") {
                append(" Render with crisp, high-resolution photographic detail.")
            }
        }

        return try {
            val outputBitmap = withTimeout(IMAGE_EDIT_TIMEOUT_MS) {
                val promptContent = content {
                    image(inputBitmap)
                    text(fullPrompt)
                }
                val response = imageEditModel.generateContent(promptContent)
                val imagePart = response.candidates.firstOrNull()
                    ?.content?.parts?.filterIsInstance<ImagePart>()
                    ?.firstOrNull()
                imagePart?.image
            }

            if (outputBitmap != null) {
                AiEditResult.Success(outputBitmap)
            } else {
                AiEditResult.Error("The AI model did not return an edited image. Please adjust your prompt and retry.")
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI image edit timed out", e)
            AiEditResult.Error("AI image editing timed out after 60 seconds. Please check your connection and try again.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: QuotaExceededException) {
            Log.e(TAG, "AI quota exceeded", e)
            AiEditResult.Error("AI service rate limit or quota exceeded. Please try again shortly.")
        } catch (e: RequestTimeoutException) {
            Log.e(TAG, "AI request timeout", e)
            AiEditResult.Error("Request timed out while contacting the AI service.")
        } catch (e: ServerException) {
            Log.e(TAG, "AI server error", e)
            val msg = e.localizedMessage.orEmpty()
            val friendly = when {
                "403" in msg || "app check" in msg.lowercase() ->
                    "AI service authorization failed (App Check / Firebase configuration). Verify Firebase provisioning and Blaze billing plan."
                "429" in msg || "quota" in msg.lowercase() ->
                    "AI service is temporarily busy (rate limit). Please wait a moment and retry."
                "503" in msg || "unavailable" in msg.lowercase() ->
                    "AI editing service is temporarily unavailable. All local editing tools continue to work normally."
                else -> msg.ifBlank { "AI editing service returned an error." }
            }
            AiEditResult.Error(friendly)
        } catch (e: Exception) {
            Log.e(TAG, "Unexpected AI edit failure", e)
            AiEditResult.Error(
                e.localizedMessage ?: "Unable to connect to the AI editing service. Check your internet connection."
            )
        } finally {
            if (inputBitmap !== preloadedBitmap && !inputBitmap.isRecycled) {
                inputBitmap.recycle()
            }
        }
    }

    private fun scaleDownForAi(source: Bitmap, maxEdge: Int): Bitmap {
        val longest = max(source.width, source.height)
        if (longest <= maxEdge) return source.copy(Bitmap.Config.ARGB_8888, false)
        val scale = maxEdge.toFloat() / longest.toFloat()
        return Bitmap.createScaledBitmap(
            source,
            (source.width * scale).roundToInt().coerceAtLeast(64),
            (source.height * scale).roundToInt().coerceAtLeast(64),
            true
        )
    }
}
