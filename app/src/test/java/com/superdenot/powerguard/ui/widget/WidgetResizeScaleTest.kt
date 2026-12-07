package com.superdenot.powerguard.ui.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import com.superdenot.powerguard.PowerGuardTestApplication
import com.superdenot.powerguard.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.xmlpull.v1.XmlPullParser

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = PowerGuardTestApplication::class, manifest = Config.NONE)
class WidgetResizeScaleTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()

    @Test fun typographyAndGaugeUseTheSmallerAxisAndRespectThe180DpCap() {
        val scale = WidgetResizeScale.Scale(horizontal = 1.8f, vertical = 1.2f, compact = false)
        assertEquals(1.2f, WidgetResizeScale.proportionalFactor(scale, 0.82f, 1.55f), 0.001f)
        assertEquals(1.2f, WidgetResizeScale.proportionalFactor(scale, 1f, 1.8f), 0.001f)
        assertEquals(180f, WidgetResizeScale.scaledDimensionDp(140, 1.8f, 180), 0.001f)
        assertEquals(180f, WidgetResizeScale.scaledDimensionDp(200, 1.8f, 180), 0.001f)
        assertEquals(52f, WidgetResizeScale.scaledDimensionDp(34, 1.8f, 52), 0.001f)
        assertEquals(96f, WidgetResizeScale.scaledDimensionDp(64, 1.8f, 96), 0.001f)
    }

    @Test fun tacticalHudDeclaresFourByOneAndUsesTheRequiredContentGeometry() {
        val parser = context.resources.getXml(R.xml.widget_tactical_hud_info)
        try {
            while (parser.eventType != XmlPullParser.START_TAG && parser.eventType != XmlPullParser.END_DOCUMENT) parser.next()
            val ns = "http://schemas.android.com/apk/res/android"
            assertEquals("4", parser.getAttributeValue(ns, "targetCellWidth"))
            assertEquals("1", parser.getAttributeValue(ns, "targetCellHeight"))
            fun dimensionDp(name: String): Float = parser.getAttributeValue(ns, name)
                .removeSuffix("dip").removeSuffix("dp").toFloat()
            assertEquals(250f, dimensionDp("minWidth"), 0.01f)
            assertEquals(40f, dimensionDp("minHeight"), 0.01f)
            assertEquals(110f, dimensionDp("minResizeWidth"), 0.01f)
            assertEquals(40f, dimensionDp("minResizeHeight"), 0.01f)
            assertEquals(360f, dimensionDp("maxResizeWidth"), 0.01f)
            assertEquals(76f, dimensionDp("maxResizeHeight"), 0.01f)
            assertEquals(1, parser.getAttributeIntValue(ns, "resizeMode", -1))
        } finally {
            parser.close()
        }

        val density = context.resources.displayMetrics.density
        val tactical = LayoutInflater.from(context).inflate(R.layout.widget_tactical_hud, null)
        val tank = tactical.findViewById<ImageView>(R.id.hud_battery_tank)
        assertEquals((14f * density).toInt(), tank.layoutParams.width)
        assertEquals((26f * density).toInt(), tank.layoutParams.height)
        assertEquals(48f * density, tactical.findViewById<View>(R.id.hud_capsule_frame).layoutParams.height.toFloat(), 0.5f)
        assertEquals(24f * density, tactical.findViewById<TextView>(R.id.hud_battery_percent).textSize, 0.5f)
        val capsule = (tactical as android.view.ViewGroup).getChildAt(3) as android.widget.FrameLayout
        val content = capsule.getChildAt(0) as LinearLayout
        assertEquals((6f * density).toInt(), content.paddingTop)
        assertEquals((6f * density).toInt(), content.paddingBottom)
        assertEquals((8f * density).toInt(), content.paddingStart)
        assertEquals((54f * density).toInt(), content.paddingEnd)
        assertEquals(0, tactical.minimumHeight)
    }

    @Test fun precisionTankKeepsBaseGeometryAndHeaderTimestamp() {
        val density = context.resources.displayMetrics.density
        val scaledDensity = context.resources.displayMetrics.scaledDensity
        val precision = LayoutInflater.from(context).inflate(R.layout.widget_precision_telemetry, null)
        val tank = precision.findViewById<ImageView>(R.id.battery_tank)
        assertEquals((34f * density).toInt(), tank.layoutParams.width)
        assertEquals((64f * density).toInt(), tank.layoutParams.height)
        assertEquals(26f * scaledDensity, precision.findViewById<TextView>(R.id.battery_percent).textSize, 0.5f)
        assertTrue(precision.findViewById<View>(R.id.battery_updated_at).parent is LinearLayout)
        assertTrue(WidgetResizeScale.scaledDimensionDp(34, 1.8f, 52) <= 52f)
        assertTrue(WidgetResizeScale.scaledDimensionDp(64, 1.8f, 96) <= 96f)
    }
    @Test fun maxHeightOptionControlsPortraitResizeScale() {
        val options = Bundle().apply {
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 180)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 140)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 280)
        }
        val scale = WidgetResizeScale.from(options, 180, 140)
        assertEquals(1f, scale.horizontal, 0.001f)
        assertEquals(1.8f, scale.vertical, 0.001f)
    }

    @Test fun resizeScaleCoversTwoByOneThroughFourByFourFootprints() {
        data class Case(val name: String, val width: Int, val height: Int, val compact: Boolean)
        val cases = listOf(
            Case("2x1",110,72,true), Case("2x2",180,140,false), Case("3x2",220,140,false),
            Case("4x1",280,72,true), Case("4x2",280,148,false), Case("4x3",280,222,false), Case("4x4",280,296,false)
        )
        cases.forEach { c ->
            val options = Bundle().apply {
                putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH,c.width)
                putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT,c.height)
            }
            val scale=WidgetResizeScale.from(options,280,148)
            assertEquals(c.name,c.compact,scale.compact)
            assertTrue(WidgetResizeScale.proportionalFactor(scale,0.72f,1.55f) in 0.72f..1.55f)
            assertTrue(WidgetResizeScale.dimensionFactor(scale) in 0.72f..1.8f)
        }
    }

    @Test fun verticalGrowthScalesInstrumentDimensionsWithoutExpandingText() {
        val scale=WidgetResizeScale.Scale(1f,1.5f,false)
        assertEquals(1f,WidgetResizeScale.proportionalFactor(scale,0.72f,1.55f),0.001f)
        assertEquals(1.5f,WidgetResizeScale.dimensionFactor(scale),0.001f)
    }


    @Test fun allResizableWidgetMetadataHasTheRequestedHardBounds() {
        data class Bounds(val id: Int, val minWidth: Int, val minHeight: Int, val maxWidth: Int, val maxHeight: Int)
        val cases = listOf(
            Bounds(R.xml.widget_precision_telemetry_info, 110, 110, 360, 146),
            Bounds(R.xml.widget_telemetry_matrix_info, 110, 110, 360, 146),
            Bounds(R.xml.widget_bento_deck_info, 180, 110, 360, 148)
        )
        val ns = "http://schemas.android.com/apk/res/android"
        cases.forEach { c ->
            val parser = context.resources.getXml(c.id)
            try {
                while (parser.eventType != XmlPullParser.START_TAG && parser.eventType != XmlPullParser.END_DOCUMENT) parser.next()
                fun dp(name: String) = parser.getAttributeValue(ns, name).removeSuffix("dip").removeSuffix("dp").toFloat().toInt()
                assertEquals(c.minWidth, dp("minResizeWidth"))
                assertEquals(c.minHeight, dp("minResizeHeight"))
                assertEquals(c.maxWidth, dp("maxResizeWidth"))
                assertEquals(c.maxHeight, dp("maxResizeHeight"))
                assertEquals(3, parser.getAttributeIntValue(ns, "resizeMode", -1))
            } finally { parser.close() }
        }
    }

}
