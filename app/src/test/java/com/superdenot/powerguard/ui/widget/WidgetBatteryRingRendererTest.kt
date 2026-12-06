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

    @Test fun renderedRingKeepsTheBitmapEdgeClear() {
        val bitmap = WidgetBatteryRingRenderer.render(64, 100, Color.WHITE, Color.GRAY, density = 2f)
        assertEquals(64, bitmap.width)
        assertEquals(64, bitmap.height)
        assertEquals(0, Color.alpha(bitmap.getPixel(32, 0)))
        assertTrue(Color.alpha(bitmap.getPixel(32, 10)) > 0)
    }

    @Test fun phoneGlyphIsHiddenFromTheHubLayout() {
        val layout = LayoutInflater.from(context).inflate(R.layout.widget_bento_deck, null)
        assertEquals(View.GONE, layout.findViewById<View>(R.id.hub_phone_icon).visibility)
    }
}
