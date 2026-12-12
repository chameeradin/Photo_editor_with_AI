package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import androidx.test.core.app.ApplicationProvider
import com.example.imaging.ColorFilterEngine
import com.example.model.AdjustmentParam
import com.example.model.EditState
import com.example.model.FilterPreset
import com.example.model.TextOverlay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name matches Wave Photo`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Wave Photo", appName)
    }

    @Test
    fun `exactly 20 predefined filters are configured and generate thumbnails`() {
        assertEquals(20, FilterPreset.entries.size)
        val src = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        src.eraseColor(Color.rgb(60, 140, 200))
        val thumbs = ColorFilterEngine.generateFilterThumbnails(src)
        assertEquals(20, thumbs.size)
        thumbs.values.forEach { bmp ->
            assertTrue(bmp.width > 0 && bmp.height > 0)
            bmp.recycle()
        }
        src.recycle()
    }

    @Test
    fun `all 19 basic adjustments exist and round-trip through EditState json`() {
        assertEquals(19, AdjustmentParam.entries.size)
        var state = EditState()
        state = state.copy(
            adjustments = state.adjustments
                .set(AdjustmentParam.BRIGHTNESS, 24f)
                .set(AdjustmentParam.VIGNETTE, 40f),
            filter = FilterPreset.GOLDEN_HOUR,
            filterIntensity = 0.75f,
            textOverlays = listOf(TextOverlay(id = 1L, text = "Waves IT"))
        )
        val restored = EditState.fromJsonString(state.toJsonString())
        assertEquals(24f, restored.adjustments.brightness, 0.01f)
        assertEquals(40f, restored.adjustments.vignette, 0.01f)
        assertEquals(FilterPreset.GOLDEN_HOUR, restored.filter)
        assertEquals(0.75f, restored.filterIntensity, 0.01f)
        assertEquals(1, restored.textOverlays.size)
        assertEquals("Waves IT", restored.textOverlays.first().text)
    }

    @Test
    fun `render pipeline processes image without error`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val src = Bitmap.createBitmap(120, 90, Bitmap.Config.ARGB_8888)
        src.eraseColor(Color.rgb(90, 120, 150))
        val state = EditState(filter = FilterPreset.CINEMATIC, filterIntensity = 0.8f)
        val out = ColorFilterEngine.renderFullPipeline(context, src, state, isPreview = true)
        assertNotNull(out)
        assertEquals(120, out.width)
        assertEquals(90, out.height)
        out.recycle()
        src.recycle()
    }
}
