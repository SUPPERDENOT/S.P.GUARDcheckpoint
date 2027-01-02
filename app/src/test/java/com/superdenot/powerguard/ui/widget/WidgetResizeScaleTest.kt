package com.superdenot.powerguard.ui.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.os.Bundle
import android.util.SizeF
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import com.superdenot.powerguard.PowerGuardTestApplication
import com.superdenot.powerguard.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
            assertEquals(140f, dimensionDp("minResizeWidth"), 0.01f)
            assertEquals(40f, dimensionDp("minResizeHeight"), 0.01f)
            assertEquals(360f, dimensionDp("maxResizeWidth"), 0.01f)
            assertEquals(56f, dimensionDp("maxResizeHeight"), 0.01f)
            assertEquals(1, parser.getAttributeIntValue(ns, "resizeMode", -1))
        } finally {
            parser.close()
        }

        val density = context.resources.displayMetrics.density
        val tactical = LayoutInflater.from(context).inflate(R.layout.widget_tactical_hud, android.widget.FrameLayout(context), false)
        val tank = tactical.findViewById<ImageView>(R.id.hud_battery_tank)
        assertEquals((14f * density).toInt(), tank.layoutParams.width)
        assertEquals((26f * density).toInt(), tank.layoutParams.height)
        assertEquals(48f * density, tactical.layoutParams.height.toFloat(), 0.5f)
        assertEquals(21f * density, tactical.findViewById<TextView>(R.id.hud_battery_percent).textSize, 0.5f)
        assertTrue(tactical is android.widget.FrameLayout)
        assertEquals(5, (tactical as android.view.ViewGroup).childCount)
        val content = tactical.findViewById<LinearLayout>(R.id.hud_content_row)
        assertEquals((8f * density).toInt(), content.paddingStart)
        assertEquals((48f * density).toInt(), content.paddingEnd)
        assertEquals(48f * density, content.layoutParams.height.toFloat(), 0.5f)
        assertEquals(View.VISIBLE, tactical.findViewById<View>(R.id.widget_settings_button).visibility)
        assertEquals(0, tactical.minimumHeight)
    }

    @Test fun precisionTankKeepsBaseGeometryAndHeaderTimestamp() {
        val density = context.resources.displayMetrics.density
        val precision = LayoutInflater.from(context).inflate(R.layout.widget_precision_telemetry, null)
        val tank = precision.findViewById<ImageView>(R.id.battery_tank)
        assertEquals(ViewGroup.LayoutParams.WRAP_CONTENT, tank.layoutParams.width)
        assertEquals(ViewGroup.LayoutParams.WRAP_CONTENT, tank.layoutParams.height)
        assertEquals((60f * density).toInt(), tank.maxWidth)
        assertEquals((112f * density).toInt(), tank.maxHeight)
        assertTrue(tank.adjustViewBounds)
        val footer = precision.findViewById<TextView>(R.id.battery_updated_at)
        assertEquals(14f * density, footer.layoutParams.height.toFloat(), 0.5f)
        assertTrue(!footer.includeFontPadding)
        assertEquals(18f * density, precision.findViewById<TextView>(R.id.battery_percent).textSize, 0.5f)
        val precisionPercentRow = precision.findViewById<android.widget.LinearLayout>(R.id.battery_percent_row)
        assertEquals(ViewGroup.LayoutParams.WRAP_CONTENT, precisionPercentRow.layoutParams.width)
        assertFalse(precisionPercentRow.isBaselineAligned)
        assertEquals(18f * density, precision.findViewById<TextView>(R.id.battery_percent).textSize, 0.5f)
        assertEquals(6.5f * density, precision.findViewById<TextView>(R.id.battery_percent_symbol).textSize, 0.5f)
        assertEquals(1.15f, precision.findViewById<TextView>(R.id.battery_percent).scaleY, 0f)
        assertEquals(1.0f, precision.findViewById<TextView>(R.id.battery_percent_symbol).scaleY, 0f)
        assertEquals(android.graphics.Typeface.create("sans-serif-condensed", android.graphics.Typeface.NORMAL), precision.findViewById<TextView>(R.id.metric_line_eta).typeface)
        val contentRow = precision.findViewById<LinearLayout>(R.id.precision_content_row)
        assertEquals(5f * density, contentRow.paddingStart.toFloat(), 0.5f)
        val mainColumn = precision.findViewById<LinearLayout>(R.id.precision_main_row)
        assertEquals(4f * density, mainColumn.paddingTop.toFloat(), 0.5f)
        assertEquals(4f * density, mainColumn.paddingBottom.toFloat(), 0.5f)
        assertEquals(12, mainColumn.childCount)
        val divider = precision.findViewById<View>(R.id.precision_status_divider)
        assertEquals(1f * density, divider.layoutParams.height.toFloat(), 0.5f)
        assertEquals(3f * density, (divider.layoutParams as LinearLayout.LayoutParams).topMargin.toFloat(), 0.5f)
        assertEquals(mainColumn.indexOfChild(precision.findViewById(R.id.battery_status_line)) + 1, mainColumn.indexOfChild(divider))
        listOf(R.id.precision_middle_spacer, R.id.precision_bottom_spacer).forEach { id ->
            val spacer = precision.findViewById<View>(id)
            assertTrue(spacer is android.widget.FrameLayout)
            val params = spacer.layoutParams as LinearLayout.LayoutParams
            assertEquals(0, params.height)
            assertEquals(if (id == R.id.precision_middle_spacer) 0.8f else 1.2f, params.weight, 0f)
        }
        val header = precision.findViewById<View>(R.id.precision_header_row)
        assertEquals(34f * density, header.layoutParams.height.toFloat(), 0.5f)
        assertEquals(10f * density, header.paddingStart.toFloat(), 0.5f)
        assertEquals(6f * density, header.paddingTop.toFloat(), 0.5f)
        val gear = precision.findViewById<View>(R.id.widget_settings_button)
        assertEquals(28f * density, gear.layoutParams.width.toFloat(), 0.5f)
        assertEquals(28f * density, gear.layoutParams.height.toFloat(), 0.5f)
        assertEquals(2f * density, footer.paddingBottom.toFloat(), 0.5f)
        assertEquals(-3f * density, footer.translationY, 0.5f)
        val root = precision.findViewById<View>(R.id.widget_root)
        assertTrue(precision.findViewById<View>(R.id.precision_header_row).parent === precision.findViewById<View>(R.id.precision_content_stack))
        assertTrue(precision.findViewById<View>(R.id.battery_updated_at).parent === precision.findViewById<View>(R.id.precision_content_stack))
        val rootRow = precision.findViewById<LinearLayout>(R.id.precision_content_row)
        assertEquals(LinearLayout.HORIZONTAL, rootRow.orientation)
        val tankContainer = rootRow.getChildAt(1) as android.widget.FrameLayout
        val tankParams = tank.layoutParams as android.widget.FrameLayout.LayoutParams
        assertTrue(tankParams.gravity and android.view.Gravity.CENTER != 0)
        assertEquals(ViewGroup.LayoutParams.MATCH_PARENT, tankContainer.layoutParams.height)
        assertEquals((4f * density).toInt(), (tankContainer.layoutParams as android.widget.LinearLayout.LayoutParams).topMargin)
        assertEquals((4f * density).toInt(), (tankContainer.layoutParams as android.widget.LinearLayout.LayoutParams).bottomMargin)
        assertEquals(R.id.battery_tank_container, tankContainer.id)
        assertEquals(tankContainer.id, (tank.parent as View).id)
        assertEquals(60f, WidgetResizeScale.scaledDimensionDp(42, 1.8f, 60), 0.001f)
        assertEquals(118f, WidgetResizeScale.scaledDimensionDp(74, 1.8f, 118), 0.001f)
    }
    @Test fun precisionGaugeDimensionsStayWithinHostAwareEnvelope() {
        val portraitFallback = precisionGaugeDimensions(Bundle().apply {
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 104)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 122)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 110)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 135)
        }, sdkInt = 30)
        assertEquals(PrecisionGaugeDimensions(42, 76), portraitFallback)
        listOf(104 to 110, 180 to 164, 180 to 185, 180 to 260, 220 to 300).forEach { (width, height) ->
            val size = precisionGaugeDimensions(Bundle().apply {
                putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, width)
                putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, width)
                putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, height)
                putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, height)
            }, sdkInt = 30)
            assertTrue(size.widthDp in 42..60)
            assertTrue(size.heightDp in 76..112)
            assertTrue(size.widthDp.toFloat() / size.heightDp in 0.50f..0.60f)
            assertTrue(size.widthDp * 4 <= 512 && size.heightDp * 4 <= 512)
        }
    }

    @Test fun precisionGaugeApi30UsesMaxHeightForPortraitAndKeepsSafeFallback() {
        val portrait = Bundle().apply {
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 180)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 220)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 110)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 185)
        }
        assertEquals(PrecisionGaugeDimensions(60, 112), precisionGaugeDimensions(portrait, sdkInt = 30))

        val compact = Bundle().apply {
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 104)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 135)
        }
        assertEquals(PrecisionGaugeDimensions(42, 76), precisionGaugeDimensions(compact, sdkInt = 30))
        assertEquals(PrecisionGaugeDimensions(42, 76), precisionGaugeDimensions(Bundle(), sdkInt = 30))
    }

    @Test fun precisionGaugeApi31PrefersPortraitSizeOverLargerLandscapeArea() {
        val options = Bundle().apply {
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 104)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 135)
            putParcelableArrayList(
                AppWidgetManager.OPTION_APPWIDGET_SIZES,
                arrayListOf(SizeF(280f, 180f), SizeF(180f, 185f))
            )
        }
        assertEquals(PrecisionGaugeDimensions(60, 112), precisionGaugeDimensions(options, sdkInt = 31))
    }

    @Test fun precisionGaugeApi31UsesReportedWidgetSize() {
        val size = precisionGaugeDimensions(Bundle().apply {
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 104)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 110)
            putParcelableArrayList(AppWidgetManager.OPTION_APPWIDGET_SIZES, arrayListOf(SizeF(180f, 164f)))
        }, sdkInt = 31)
        assertEquals(PrecisionGaugeDimensions(51, 94), size)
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
                putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT,c.height)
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


    @Test fun allWidgetMetadataMatchesTheLockedFootprintsAndResizePolicies() {
        data class Contract(
            val id: Int,
            val targetWidth: Int,
            val targetHeight: Int,
            val minWidth: Int,
            val minHeight: Int,
            val maxWidth: Int,
            val maxHeight: Int,
            val resizeMode: Int
        )
        val contracts = listOf(
            Contract(R.xml.widget_tactical_hud_info, 4, 1, 140, 40, 360, 56, 1),
            Contract(R.xml.widget_precision_telemetry_info, 2, 2, 104, 110, 122, 135, 0),
            Contract(R.xml.widget_telemetry_matrix_info, 3, 2, 180, 110, 360, 134, 1),
            Contract(R.xml.widget_bento_deck_info, 2, 3, 126, 185, 168, 225, 0)
        )
        val ns = "http://schemas.android.com/apk/res/android"
        contracts.forEach { c ->
            val parser = context.resources.getXml(c.id)
            try {
                while (parser.eventType != XmlPullParser.START_TAG && parser.eventType != XmlPullParser.END_DOCUMENT) parser.next()
                fun dp(name: String) = parser.getAttributeValue(ns, name)
                    .removeSuffix("dip").removeSuffix("dp").toFloat().toInt()
                assertEquals(c.targetWidth.toString(), parser.getAttributeValue(ns, "targetCellWidth"))
                assertEquals(c.targetHeight.toString(), parser.getAttributeValue(ns, "targetCellHeight"))
                assertEquals(c.minWidth, dp("minResizeWidth"))
                assertEquals(c.minHeight, dp("minResizeHeight"))
                assertEquals(c.maxWidth, dp("maxResizeWidth"))
                assertEquals(c.maxHeight, dp("maxResizeHeight"))
                assertEquals(c.resizeMode, parser.getAttributeIntValue(ns, "resizeMode", -1))
            } finally { parser.close() }
        }
    }

    @Test fun tacticalHudApi31SingleSizeIsUsedDirectly() {
        val options = Bundle().apply {
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 140)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 320)
            putParcelableArrayList(
                AppWidgetManager.OPTION_APPWIDGET_SIZES,
                arrayListOf(SizeF(212f, 48f))
            )
        }
        assertEquals(212, TacticalHudTierResolver.resolveWidthDp(options, isLandscape = false, sdkInt = 31))
    }

    @Test fun tacticalHudApi31MultipleSizesSelectCurrentOrientationDeterministically() {
        val options = Bundle().apply {
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 140)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 320)
            putParcelableArrayList(
                AppWidgetManager.OPTION_APPWIDGET_SIZES,
                arrayListOf(SizeF(110f, 140f), SizeF(150f, 180f), SizeF(320f, 48f), SizeF(200f, 48f))
            )
        }
        assertEquals(150, TacticalHudTierResolver.resolveWidthDp(options, isLandscape = false, sdkInt = 31))
        assertEquals(320, TacticalHudTierResolver.resolveWidthDp(options, isLandscape = true, sdkInt = 31))
    }

    @Test fun tacticalHudApi31EmptyOrNullSizeListFallsBackToOrientationOptions() {
        val empty = Bundle().apply {
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 188)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 302)
            putParcelableArrayList(AppWidgetManager.OPTION_APPWIDGET_SIZES, arrayListOf<SizeF>())
        }
        assertEquals(188, TacticalHudTierResolver.resolveWidthDp(empty, isLandscape = false, sdkInt = 31))
        assertEquals(302, TacticalHudTierResolver.resolveWidthDp(empty, isLandscape = true, sdkInt = 31))
        val missing = Bundle().apply {
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 177)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 299)
        }
        assertEquals(177, TacticalHudTierResolver.resolveWidthDp(missing, isLandscape = false, sdkInt = 31))
        assertEquals(299, TacticalHudTierResolver.resolveWidthDp(missing, isLandscape = true, sdkInt = 31))
    }

    @Test
    fun tacticalHudPre31FallbackUsesMinWidthPortraitAndMaxWidthLandscape() {
        val options = Bundle().apply {
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 199)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 295)
            putParcelableArrayList(
                AppWidgetManager.OPTION_APPWIDGET_SIZES,
                arrayListOf(SizeF(999f, 999f))
            )
        }
        assertEquals(199, TacticalHudTierResolver.resolveWidthDp(options, isLandscape = false, sdkInt = 30))
        assertEquals(295, TacticalHudTierResolver.resolveWidthDp(options, isLandscape = true, sdkInt = 30))
    }

    @Test fun tacticalHudTierBandsUseCandidate200And295DpBoundaries() {
        assertEquals(TacticalHudTier.COMPACT_2X1, TacticalHudTierResolver.resolve(199))
        assertEquals(TacticalHudTier.MEDIUM_3X1, TacticalHudTierResolver.resolve(200))
        assertEquals(TacticalHudTier.MEDIUM_3X1, TacticalHudTierResolver.resolve(294))
        assertEquals(TacticalHudTier.FULL_4X1, TacticalHudTierResolver.resolve(295))
    }

}
