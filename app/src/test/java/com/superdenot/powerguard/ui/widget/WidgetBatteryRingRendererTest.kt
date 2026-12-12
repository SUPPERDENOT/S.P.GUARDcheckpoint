package com.superdenot.powerguard.ui.widget

import android.content.Context
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import androidx.test.core.app.ApplicationProvider
import com.superdenot.powerguard.PowerGuardTestApplication
import com.superdenot.powerguard.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.sqrt
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = PowerGuardTestApplication::class, manifest = Config.NONE)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WidgetBatteryRingRendererTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()

    @Test fun insetIncludesStrokeHalfAndTwoDpAtEveryDensity() {
        val sizePx = 64
        listOf(1f, 1.5f, 2f, 3f, 4f).forEach { density ->
            val stroke = 1.5f * density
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

        // Count only visible pixels in the safe middle band of the stroke.
        // Eight angular sectors verify the complete 360° circumference without
        // relying on a single rasterized edge pixel or a guessed pixel coordinate.
        val inset = WidgetBatteryRingRenderer.calculateInset(size, density)
        val radius = size / 2f - inset
        val center = size / 2f
        val visiblePixelsPerSector = IntArray(8)
        for (y in 0 until size) {
            for (x in 0 until size) {
                if (Color.alpha(bitmap.getPixel(x, y)) == 0) continue
                val dx = x + 0.5f - center
                val dy = y + 0.5f - center
                val distance = sqrt(dx * dx + dy * dy)
                if (abs(distance - radius) > 1.5f) continue
                val angle = (atan2(dy, dx) + 2.0 * PI) % (2.0 * PI)
                val sector = (angle * 8.0 / (2.0 * PI)).toInt().coerceIn(0, 7)
                visiblePixelsPerSector[sector]++
            }
        }
        visiblePixelsPerSector.forEachIndexed { sector, count ->
            assertTrue("Expected stroke pixels in 360° sector ${sector * 45}°–${(sector + 1) * 45}°", count > 0)
        }
    }

    @Test fun bentoDeckContainsBluetoothAccessoryContentWithoutHostPhoneTelemetry() {
        val layout = LayoutInflater.from(context).inflate(R.layout.widget_bento_deck, null)
        assertNotNull(layout.findViewById<View>(R.id.hub_accessory_single))
        assertNotNull(layout.findViewById<View>(R.id.hub_accessory_list))
        assertEquals(
            0,
            context.resources.getIdentifier("hub_phone_icon", "id", context.packageName)
        )
    }
}
