package com.superdenot.powerguard.ui.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.ImageView
import android.widget.FrameLayout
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
            assertEquals(260f, dimensionDp("minWidth"), 0.01f)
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
        assertEquals(9, (tactical as android.view.ViewGroup).childCount)
        val gear = tactical.findViewById<TextView>(R.id.widget_settings_button)
        val contentRow = tactical.findViewById<View>(R.id.hud_content_row)
        assertEquals(48f * density, gear.layoutParams.width.toFloat(), 0.5f)
        assertEquals(48f * density, gear.layoutParams.height.toFloat(), 0.5f)
        assertEquals(48f * density, contentRow.paddingEnd.toFloat(), 0.5f)

        val content = tactical.findViewById<LinearLayout>(R.id.hud_content_row)
        assertEquals((8f * density).toInt(), content.paddingStart)
        assertEquals((48f * density).toInt(), content.paddingEnd)
        assertEquals(48f * density, content.layoutParams.height.toFloat(), 0.5f)
        assertEquals(View.VISIBLE, tactical.findViewById<View>(R.id.widget_settings_button).visibility)
        assertEquals(0, tactical.minimumHeight)
    }

    @Test fun telemetryMatrixThreeByTwoAt210DpUsesResponsiveCompactGeometry() {
        val widgetId = 24_921
        val manager = AppWidgetManager.getInstance(context)
        manager.bindAppWidgetIdIfAllowed(widgetId, android.content.ComponentName(context, TelemetryMatrixWidgetProvider::class.java))
        manager.updateAppWidgetOptions(widgetId, Bundle().apply {
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 210)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 110)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 280)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 110)
        })
        val metrics = listOf(
            WidgetMetric.BATTERY_STATUS,
            WidgetMetric.DEEP_SLEEP_PERCENT,
            WidgetMetric.CHARGING_ETA,
            WidgetMetric.CURRENT_MA
        )
        val config = WidgetConfig(metricOrder = metrics, visibleMetrics = metrics.toSet())
        val snapshot = WidgetSnapshotStore(context).readSnapshot()
        val view = TelemetryMatrixWidgetProvider().createRemoteViews(context, snapshot, widgetId, config)
            .apply(context, FrameLayout(context))
        val density = context.resources.displayMetrics.density
        assertEquals(10f, view.findViewById<View>(R.id.matrix_content).paddingStart / density, 0.5f)
        assertEquals(10f, view.findViewById<View>(R.id.matrix_content).paddingEnd / density, 0.5f)
        val left = view.findViewById<LinearLayout>(R.id.matrix_metric_cell_1)
        val right = view.findViewById<LinearLayout>(R.id.matrix_metric_cell_2)
        val leftParams = left.layoutParams as LinearLayout.LayoutParams
        val rightParams = right.layoutParams as LinearLayout.LayoutParams
        assertEquals(0, leftParams.width)
        assertEquals(0, rightParams.width)
        assertEquals(1f, leftParams.weight, 0f)
        assertEquals(1f, rightParams.weight, 0f)
        assertEquals(6f, (leftParams.marginEnd + rightParams.marginStart) / density, 0.5f)
        assertEquals(9f, view.findViewById<TextView>(R.id.matrix_metric_1_label).textSize / density, 0.1f)
        assertEquals(9f, view.findViewById<TextView>(R.id.matrix_metric_3_label).textSize / density, 0.1f)
        assertEquals(14.5f, view.findViewById<TextView>(R.id.matrix_metric_1_value).textSize / density, 0.1f)
        val rightEtaValue = view.findViewById<TextView>(R.id.matrix_metric_3_value)
        assertEquals(13.5f, rightEtaValue.textSize / density, 0.1f)
        assertEquals(1, rightEtaValue.maxLines)
        assertEquals(android.text.TextUtils.TruncateAt.END, rightEtaValue.ellipsize)
    }

    @Test fun precisionTankKeepsBaseGeometryAndHeaderTimestamp() {
        val density = context.resources.displayMetrics.density
        val precision = LayoutInflater.from(context).inflate(R.layout.widget_precision_telemetry, null)
        val tank = precision.findViewById<ImageView>(R.id.battery_tank)
        assertEquals((32f * density).toInt(), tank.layoutParams.width)
        assertEquals((64f * density).toInt(), tank.layoutParams.height)
        assertEquals(34f * density, precision.findViewById<TextView>(R.id.battery_percent).textSize, 0.5f)
        val root = precision.findViewById<View>(R.id.widget_root)
        assertTrue(precision.findViewById<View>(R.id.precision_header_row).parent === precision.findViewById<View>(R.id.precision_content_stack))
        assertTrue(precision.findViewById<View>(R.id.battery_updated_at).parent === precision.findViewById<View>(R.id.precision_content_stack))
        val rootRow = precision.findViewById<LinearLayout>(R.id.precision_content_row)
        assertEquals(LinearLayout.HORIZONTAL, rootRow.orientation)
        val tankContainer = rootRow.getChildAt(1) as android.widget.FrameLayout
        val tankParams = tank.layoutParams as android.widget.FrameLayout.LayoutParams
        assertTrue(tankParams.gravity and android.view.Gravity.CENTER_VERTICAL != 0)
        assertEquals(R.id.battery_tank_container, tankContainer.id)
        assertEquals(tankContainer.id, (tank.parent as View).id)
        assertEquals(60f, WidgetResizeScale.scaledDimensionDp(42, 1.8f, 60), 0.001f)
        assertEquals(118f, WidgetResizeScale.scaledDimensionDp(74, 1.8f, 118), 0.001f)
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

}
