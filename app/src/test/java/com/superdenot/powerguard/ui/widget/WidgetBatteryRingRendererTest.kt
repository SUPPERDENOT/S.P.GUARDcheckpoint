package com.superdenot.powerguard.ui.widget

import android.content.Context
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import androidx.test.core.app.ApplicationProvider
import com.superdenot.powerguard.PowerGuardTestApplication
import com.superdenot.powerguard.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = PowerGuardTestApplication::class, manifest = Config.NONE)
class WidgetBatteryRingRendererTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()

    @Test fun insetIncludesStrokeHalfAndTwoDpAtEveryDensity() {
        val sizePx = 64
        val stroke = (sizePx * 0.105f).coerceAtLeast(2f)
        listOf(1f, 1.5f, 2f, 3f, 4f).forEach { density ->
            assertEquals(
                stroke / 2f + 2f * density,
                WidgetBatteryRingRenderer.calculateInset(sizePx, density),
                0.001f
            )
        }
    }

    @Test fun renderedRingKeepsTheBitmapEdgeClearAndDrawsTheFull360DegreeTrack() {
        val size = 64
        val density = 2f
        val bitmap = WidgetBatteryRingRenderer.render(size, null, Color.WHITE, Color.GRAY, density)
        assertEquals(size, bitmap.width)
        assertEquals(size, bitmap.height)
        assertEquals(0, Color.alpha(bitmap.getPixel(32, 0)))

        // Sample the centreline of the stroke at eight evenly spaced angles.
        // This avoids anti-aliased edge pixels while checking the complete circumference.
        val inset = WidgetBatteryRingRenderer.calculateInset(size, density)
        val radius = size / 2f - inset
        val center = size / 2f
        (0 until 8).forEach { step ->
            val angle = step * (2.0 * PI / 8.0)
            // Bitmap pixel indices address pixel centres at index + 0.5f.
            val x = (center + radius * cos(angle) - 0.5f).roundToInt()
            val y = (center + radius * sin(angle) - 0.5f).roundToInt()
            assertTrue(
                "Expected visible ring stroke at angle ${step * 45}° (pixel $x,$y)",
                Color.alpha(bitmap.getPixel(x, y)) > 0
            )
        }
    }

    @Test fun phoneGlyphIsHiddenFromTheHubLayout() {
        val layout = LayoutInflater.from(context).inflate(R.layout.widget_bento_deck, null)
        assertEquals(View.GONE, layout.findViewById<View>(R.id.hub_phone_icon).visibility)
    }
}
