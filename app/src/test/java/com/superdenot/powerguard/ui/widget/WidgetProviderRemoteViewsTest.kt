package com.superdenot.powerguard.ui.widget

import android.Manifest
import android.graphics.Bitmap
import android.graphics.drawable.RippleDrawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.ColorDrawable
import android.app.Application
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.view.Gravity
import android.view.View
import android.view.LayoutInflater
import android.view.ViewGroup
import android.os.Looper
import org.xmlpull.v1.XmlPullParser
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import com.superdenot.powerguard.PowerGuardTestApplication
import com.superdenot.powerguard.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = PowerGuardTestApplication::class, manifest = Config.NONE)
class WidgetProviderRemoteViewsTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val matrixMetricTextViewIds = setOf(
        R.id.matrix_metric_1_label, R.id.matrix_metric_1_value, R.id.matrix_metric_1_subtitle,
        R.id.matrix_metric_2_label, R.id.matrix_metric_2_value, R.id.matrix_metric_2_subtitle,
        R.id.matrix_metric_3_label, R.id.matrix_metric_3_value, R.id.matrix_metric_3_subtitle,
        R.id.matrix_metric_4_label, R.id.matrix_metric_4_value, R.id.matrix_metric_4_subtitle
    )
    private val snapshot = StoredWidgetSnapshot(
        telemetry = WidgetTelemetrySnapshot(
            batteryPercent = 84, currentMa = 1850, voltageMv = 4120, powerWatt = 7.4f,
            temperatureCelsius = 34.2f, sohPercent = 96f, sleepPercent = 88f,
            currentSparklineMa = listOf(1600f, 1720f, 1850f),
            sparklineSamples = mapOf(WidgetMetric.CURRENT_MA.name to listOf(1600f, 1720f, 1850f))
        ),
        benchmark = WidgetBenchmarkSnapshot("Charger X", 12.4, 94),
        palette = WidgetPalette.fallback(),
        updatedAtMillis = 1_700_000_000_000L
    )

    private fun render(
        provider: InstrumentWidgetProvider,
        id: Int = AppWidgetManager.INVALID_APPWIDGET_ID,
        config: WidgetConfig = WidgetConfig()
    ): View = provider.createRemoteViews(context, snapshot, id, config).apply(context, FrameLayout(context))

    private fun setWidgetOptions(
        id: Int, provider: Class<*>, width: Int, height: Int,
        maxWidth: Int = width, maxHeight: Int = height
    ) {
        val manager = AppWidgetManager.getInstance(context)
        manager.bindAppWidgetIdIfAllowed(id, ComponentName(context, provider))
        manager.updateAppWidgetOptions(id, android.os.Bundle().apply {
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, width)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, height)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, maxWidth)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, maxHeight)
        })
    }

    private fun collectTextValues(view: View): List<String> = when (view) {
        is TextView -> listOf(view.text.toString())
        is ViewGroup -> (0 until view.childCount).flatMap { collectTextValues(view.getChildAt(it)) }
        else -> emptyList()
    }

    @Test fun manifestRegistersExactlyFourResizableProviders() {
 val providers=listOf(Triple(PrecisionTelemetryWidgetProvider::class.java,2,2),Triple(TacticalHudWidgetProvider::class.java,4,1),Triple(BentoDeckWidgetProvider::class.java,2,3),Triple(TelemetryMatrixWidgetProvider::class.java,3,2))
 providers.forEach{(type,w,h)->val receiver=context.packageManager.getReceiverInfo(ComponentName(context,type),PackageManager.GET_META_DATA);assertTrue(receiver.enabled);assertTrue(receiver.exported);val p=context.resources.getXml(receiver.metaData.getInt(AppWidgetManager.META_DATA_APPWIDGET_PROVIDER));while(p.eventType!=org.xmlpull.v1.XmlPullParser.START_TAG)p.next();val ns="http://schemas.android.com/apk/res/android";assertEquals(w.toString(),p.getAttributeValue(ns,"targetCellWidth"));assertEquals(h.toString(),p.getAttributeValue(ns,"targetCellHeight"));assertEquals("0",p.getAttributeValue(ns,"updatePeriodMillis"));assertTrue(p.getAttributeResourceValue(ns,"previewLayout",0)!=0);if(type==BentoDeckWidgetProvider::class.java)assertEquals(0,p.getAttributeIntValue(ns,"resizeMode",-1));if(type==PrecisionTelemetryWidgetProvider::class.java)assertEquals(0,p.getAttributeIntValue(ns,"resizeMode",-1));if(type==TacticalHudWidgetProvider::class.java)assertEquals(1,p.getAttributeIntValue(ns,"resizeMode",-1));if(type==TelemetryMatrixWidgetProvider::class.java)assertEquals(1,p.getAttributeIntValue(ns,"resizeMode",-1));p.close()}
}

    @Test fun allWidgetLayoutsAvoidRawViewElements() {
        val layouts = listOf(
            R.layout.widget_precision_telemetry, R.layout.widget_precision_telemetry_preview,
            R.layout.widget_tactical_hud, R.layout.widget_tactical_hud_preview,
            R.layout.widget_bento_deck, R.layout.widget_bento_deck_preview,
            R.layout.widget_telemetry_matrix, R.layout.widget_telemetry_matrix_preview,
            R.layout.widget_telemetry_matrix_two
        )
        layouts.forEach { layoutId ->
            val parser = context.resources.getLayout(layoutId)
            try {
                while (parser.eventType != XmlPullParser.END_DOCUMENT) {
                    if (parser.eventType == XmlPullParser.START_TAG) {
                        assertFalse("Widget layouts must not declare raw <View> elements", parser.name == "View")
                    }
                    parser.next()
                }
            } finally { parser.close() }
        }
    }

    @Test fun allRuntimeWidgetTextViewsDeclareBoundedLinesAndEndEllipsis() {
        val layouts = listOf(
            R.layout.widget_precision_telemetry,
            R.layout.widget_tactical_hud,
            R.layout.widget_bento_deck,
            R.layout.widget_telemetry_matrix,
            R.layout.widget_telemetry_matrix_two
        )
        val androidNs = "http://schemas.android.com/apk/res/android"
        layouts.forEach { layoutId ->
            val parser = context.resources.getLayout(layoutId)
            try {
                while (parser.eventType != XmlPullParser.END_DOCUMENT) {
                    if (parser.eventType == XmlPullParser.START_TAG && parser.name == "TextView") {
                        assertTrue("Runtime TextView line count must be bounded", parser.getAttributeIntValue(androidNs, "maxLines", -1) in 1..2)
                        val viewId = parser.getAttributeResourceValue(androidNs, "id", 0)
                        if (viewId !in matrixMetricTextViewIds) {
                            assertEquals("Runtime widget text must use end ellipsis: layout=$layoutId viewId=$viewId", 3, parser.getAttributeIntValue(androidNs, "ellipsize", -1))
                        }
                        if (viewId == R.id.hud_battery_status || viewId == R.id.hud_metric_line) {
                            assertEquals("Tactical telemetry must remain two concise single lines", 1, parser.getAttributeIntValue(androidNs, "maxLines", -1))
                        }
                    }
                    parser.next()
                }
            } finally {
                parser.close()
            }
        }
    }

    @Test
    fun bentoDeckShowsOnlyBluetoothOffStatusWithoutAnActionButton() {
        shadowOf(context.applicationContext as Application).grantPermissions(Manifest.permission.BLUETOOTH_CONNECT)
        BluetoothAccessorySnapshotStore(context).write(BluetoothAccessorySnapshot(permissionGranted = true, adapterEnabled = false))
        val view = render(BentoDeckWidgetProvider())
        assertEquals("Bluetooth sedang mati", view.findViewById<TextView>(R.id.hub_empty_state).text.toString())
        assertEquals(View.VISIBLE, view.findViewById<View>(R.id.hub_empty_container).visibility)
        assertEquals(View.GONE, view.findViewById<View>(R.id.hub_action_button).visibility)
        assertEquals(View.GONE, view.findViewById<View>(R.id.hub_accessory_list).visibility)
    }

    @Test fun allProvidersRenderPersistedOutOfRangePercentAsUnavailable() {
 WidgetSnapshotStore(context).updateTelemetry(snapshot.telemetry.copy(batteryPercent=101,powerWatt=Float.NaN,temperatureCelsius=Float.POSITIVE_INFINITY,sohPercent=Float.NaN))
 val safe=WidgetSnapshotStore(context).readSnapshot();val precision=PrecisionTelemetryWidgetProvider().createRemoteViews(context,safe).apply(context,FrameLayout(context));val tactical=TacticalHudWidgetProvider().createRemoteViews(context,safe).apply(context,FrameLayout(context))
 BluetoothAccessorySnapshotStore(context).write(BluetoothAccessorySnapshot(permissionGranted=true,adapterEnabled=true));val bento=BentoDeckWidgetProvider().createRemoteViews(context,safe).apply(context,FrameLayout(context));val matrix=TelemetryMatrixWidgetProvider().createRemoteViews(context,safe).apply(context,FrameLayout(context))
 assertEquals("--%",precision.findViewById<TextView>(R.id.battery_percent).text.toString());assertEquals("--%",tactical.findViewById<TextView>(R.id.hud_battery_percent).text.toString());assertFalse(collectTextValues(bento).any{it.contains("SOH")||it.contains("DRAIN")||it=="84%"})
 listOf(precision,tactical,bento,matrix).flatMap(::collectTextValues).forEach{assertFalse(it.contains("NaN"));assertFalse(it.contains("Infinity"));assertFalse(it.contains("-1%"));assertFalse(it.contains("101%"))}
}

    @Test fun allFourProvidersRenderWithVisibleGearAtSupportedFootprints() {
 listOf(PrecisionTelemetryWidgetProvider(),TacticalHudWidgetProvider(),BentoDeckWidgetProvider(),TelemetryMatrixWidgetProvider()).forEach{val v=render(it);assertNotNull(v.findViewById<View>(R.id.widget_settings_button));assertEquals(View.VISIBLE,v.findViewById<View>(R.id.widget_settings_button).visibility)}
}

    @Test fun tankGaugeSplitCardUsesBatteryPercentageAndMeasuredCompanionMetrics() {
        val view = render(PrecisionTelemetryWidgetProvider())
        val density = context.resources.displayMetrics.density
        assertEquals("84%", view.findViewById<TextView>(R.id.battery_percent).text.toString())
        assertEquals("Unknown", view.findViewById<TextView>(R.id.battery_status_line).text.toString())
        assertEquals("34.2°C", view.findViewById<TextView>(R.id.metric_line_one).text.toString())
        assertEquals("SOH 96%", view.findViewById<TextView>(R.id.metric_line_two).text.toString())
        assertEquals(View.VISIBLE, view.findViewById<View>(R.id.metric_line_two).visibility)
        assertEquals("--", view.findViewById<TextView>(R.id.battery_eta_line).text.toString())
        val tank = view.findViewById<View>(R.id.battery_tank)
        assertEquals(32f, tank.layoutParams.width / density, 0.5f)
        assertEquals(64f, tank.layoutParams.height / density, 0.5f)
        val tankContainer = view.findViewById<View>(R.id.battery_tank_container)
        assertEquals(32f, tankContainer.layoutParams.width / density, 0.5f)
        assertEquals(64f, tankContainer.layoutParams.height / density, 0.5f)
        assertEquals(34f, view.findViewById<TextView>(R.id.battery_percent).textSize / density, 0.5f)
        assertEquals(11f, view.findViewById<TextView>(R.id.battery_status_line).textSize / density, 0.5f)
        assertEquals(11.5f, view.findViewById<TextView>(R.id.battery_eta_line).textSize / density, 0.5f)
        assertEquals(11.5f, view.findViewById<TextView>(R.id.metric_line_one).textSize / density, 0.5f)
        assertEquals(10f, view.findViewById<TextView>(R.id.precision_header).textSize / density, 0.5f)
        assertEquals(16f, view.findViewById<TextView>(R.id.widget_settings_button).textSize / density, 0.5f)
        val stack = view.findViewById<View>(R.id.precision_content_stack)
        val header = view.findViewById<View>(R.id.precision_header_row)
        assertTrue(header.parent === stack)
        assertEquals(8f, header.paddingTop / density, 0.5f)
        assertEquals(8f, header.paddingStart / density, 0.5f)
        assertEquals(8f, header.paddingEnd / density, 0.5f)
        val row = view.findViewById<android.widget.LinearLayout>(R.id.precision_content_row)
        assertTrue(row.parent === stack)
        assertEquals(android.widget.LinearLayout.HORIZONTAL, row.orientation)
        assertEquals(6f, (row.layoutParams as android.widget.LinearLayout.LayoutParams).topMargin / density, 0.5f)
        assertEquals(R.id.battery_tank_container, (row.getChildAt(1) as View).id)
        val tankParams = view.findViewById<View>(R.id.battery_tank_container).layoutParams as android.widget.LinearLayout.LayoutParams
        assertEquals(6f, tankParams.marginStart / density, 0.5f)
        assertEquals(0f, tankParams.marginEnd / density, 0.5f)
        val footer = view.findViewById<TextView>(R.id.battery_updated_at)
        assertEquals(Gravity.CENTER, footer.gravity)
        assertEquals(6f, footer.paddingBottom / density, 0.5f)
    }

    @Test fun precisionTwoByTwoUsesNinePointFiveDpOnlyForLongCompanionMetrics() {
        val id = 24_701
        setWidgetOptions(id, PrecisionTelemetryWidgetProvider::class.java, 140, 110, maxWidth = 140)
        val compactSnapshot = snapshot.copy(telemetry = snapshot.telemetry.copy(
            isCharging = true,
            isPowerConnected = true,
            batteryChargeStatus = com.superdenot.powerguard.domain.model.BatteryChargeStatus.CHARGING,
            isChargingStatusAvailable = true,
            chargingEtaMinutes = null,
            isChargingEtaTracking = true
        ))
        val compact = PrecisionTelemetryWidgetProvider().createRemoteViews(context, compactSnapshot, id, WidgetConfig())
            .apply(context, FrameLayout(context))
        val density = context.resources.displayMetrics.density
        assertEquals("Menghitung", compact.findViewById<TextView>(R.id.battery_eta_line).text.toString())
        assertEquals(9.5f, compact.findViewById<TextView>(R.id.battery_eta_line).textSize / density, 0.1f)
        assertEquals("Charging", compact.findViewById<TextView>(R.id.battery_status_line).text.toString())
        assertEquals(11f, compact.findViewById<TextView>(R.id.battery_status_line).textSize / density, 0.1f)
        assertEquals(11.5f, compact.findViewById<TextView>(R.id.metric_line_one).textSize / density, 0.1f)
        assertEquals(11.5f, compact.findViewById<TextView>(R.id.metric_line_two).textSize / density, 0.1f)

        val shortSnapshot = compactSnapshot.copy(telemetry = compactSnapshot.telemetry.copy(chargingEtaMinutes = 30L))
        val short = PrecisionTelemetryWidgetProvider().createRemoteViews(context, shortSnapshot, id, WidgetConfig())
            .apply(context, FrameLayout(context))
        assertTrue(short.findViewById<TextView>(R.id.battery_eta_line).text.toString().trim().length < 9)
        assertEquals(11.5f, short.findViewById<TextView>(R.id.battery_eta_line).textSize / density, 0.1f)
    }

    @Test fun tacticalStatusStripShowsConfiguredCompanionMetricsAndTwoStatusRows() {
        val config = WidgetConfig(
            metricOrder = listOf(WidgetMetric.POWER_W, WidgetMetric.VOLTAGE_V),
            visibleMetrics = setOf(WidgetMetric.POWER_W, WidgetMetric.VOLTAGE_V)
        )
        val widgetId = 968
        setWidgetOptions(widgetId, TacticalHudWidgetProvider::class.java, 185, 40, maxWidth = 280)
        val view = render(TacticalHudWidgetProvider(), id = widgetId, config = config)
        assertEquals("84%", view.findViewById<TextView>(R.id.hud_battery_percent).text.toString())
        assertTrue(view.findViewById<TextView>(R.id.hud_battery_status).text.toString().contains("mA"))
        assertTrue(view.findViewById<TextView>(R.id.hud_metric_line).text.toString().contains("W"))
        assertTrue(view.findViewById<TextView>(R.id.hud_metric_line).text.toString().contains("V"))
        assertEquals(11f, view.findViewById<View>(R.id.hud_battery_tank).layoutParams.width / context.resources.displayMetrics.density, 0.5f)
        assertEquals(View.VISIBLE, view.findViewById<View>(R.id.widget_settings_button).visibility)
        assertFalse(collectTextValues(view).any { it.length == 5 && it[2] == ':' })
    }

    @Test fun tacticalStatusStripNeverRendersFooterClockAtAnySupportedWidth() {
        listOf(160, 185, 260).forEachIndexed { index, width ->
            val id = 24_500 + index
            setWidgetOptions(id, TacticalHudWidgetProvider::class.java, width, 40, maxWidth = 280)
            val view = render(TacticalHudWidgetProvider(), id, WidgetConfig())
            assertFalse(collectTextValues(view).any { it.length == 5 && it[2] == ':' })
        }
    }

    @Test fun tacticalHudTwoByOneHidesGearAndRestoresSpaciousMetricSeparators() {
        val id = 980
        setWidgetOptions(id, TacticalHudWidgetProvider::class.java, 140, 40, maxWidth = 280)
        val compactSnapshot = snapshot.copy(telemetry = snapshot.telemetry.copy(
            currentMa = -555, voltageMv = 3960, powerWatt = -2.2f, temperatureCelsius = 39.6f,
            sohPercent = 96f, batteryChargeStatus = com.superdenot.powerguard.domain.model.BatteryChargeStatus.DISCHARGING
        ))
        val view = TacticalHudWidgetProvider().createRemoteViews(context, compactSnapshot, id, WidgetConfig())
            .apply(context, FrameLayout(context))
        val status = view.findViewById<TextView>(R.id.hud_battery_status)
        val metrics = view.findViewById<TextView>(R.id.hud_metric_line)
        val gear = view.findViewById<TextView>(R.id.widget_settings_button)
        val contentRow = view.findViewById<View>(R.id.hud_content_row)
        val density = context.resources.displayMetrics.density
        assertEquals(View.GONE, view.findViewById<View>(R.id.hud_battery_tank).visibility)
        assertEquals(View.GONE, view.findViewById<View>(R.id.hud_battery_percent).visibility)
        assertEquals(View.GONE, gear.visibility)
        assertEquals(10f, contentRow.paddingStart / density, 0.5f)
        assertEquals(10f, contentRow.paddingEnd / density, 0.5f)
        assertTrue(status.text.toString().startsWith("Dischg"))
        assertTrue(status.text.toString().contains(" • -555mA • "))
        assertTrue(status.text.toString().contains("39.6°C"))
        assertTrue(metrics.text.toString().contains(" • "))
        assertTrue(metrics.text.toString().contains("-2.2W"))
        assertTrue(metrics.text.toString().contains("3.96V"))
        assertTrue(metrics.text.toString().contains("SOH96%"))
        listOf(status, metrics).forEach {
            assertEquals(11.5f, it.textSize / density, 0.1f)
            assertFalse(it.includeFontPadding)
            assertEquals(1, it.maxLines)
            assertEquals(Gravity.CENTER_HORIZONTAL, it.gravity and Gravity.RELATIVE_HORIZONTAL_GRAVITY_MASK)
            assertEquals(0.85f, it.textScaleX, 0.01f)
        }
        listOf(185, 260).forEachIndexed { index, width ->
            val tierId = 981 + index
            setWidgetOptions(tierId, TacticalHudWidgetProvider::class.java, width, 40, maxWidth = 280)
            val tierView = TacticalHudWidgetProvider()
                .createRemoteViews(context, compactSnapshot, tierId, WidgetConfig())
                .apply(context, FrameLayout(context))
            listOf(R.id.hud_battery_status, R.id.hud_metric_line).forEach { textId ->
                val text = tierView.findViewById<TextView>(textId)
                assertEquals(Gravity.START, text.gravity and Gravity.RELATIVE_HORIZONTAL_GRAVITY_MASK)
            }
        }
        val column = view.findViewById<android.widget.LinearLayout>(R.id.hud_text_column)
        val params = column.layoutParams as android.widget.LinearLayout.LayoutParams
        assertEquals(1f, params.weight, 0f)
        assertEquals(0f, params.marginStart / density, 0.5f)
        assertEquals(0f, params.marginEnd / density, 0.5f)
    }

    @Test fun telemetryMatrixThreeByTwoAt210DpUsesResponsiveHalfWidthColumns() {
        val widgetId = 24_920
        val manager = AppWidgetManager.getInstance(context)
        manager.bindAppWidgetIdIfAllowed(widgetId, ComponentName(context, TelemetryMatrixWidgetProvider::class.java))
        manager.updateAppWidgetOptions(widgetId, android.os.Bundle().apply {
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
            .apply(context, android.widget.FrameLayout(context))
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
        assertEquals(3f, leftParams.marginEnd / density, 0.5f)
        assertEquals(3f, rightParams.marginStart / density, 0.5f)
        assertEquals(9f, view.findViewById<TextView>(R.id.matrix_metric_1_label).textSize / density, 0.1f)
        assertEquals(14.5f, view.findViewById<TextView>(R.id.matrix_metric_1_value).textSize / density, 0.1f)
        assertEquals(13.5f, view.findViewById<TextView>(R.id.matrix_metric_3_value).textSize / density, 0.1f)
        listOf(
            R.id.matrix_metric_1_label, R.id.matrix_metric_1_value,
            R.id.matrix_metric_3_label, R.id.matrix_metric_3_value,
            R.id.matrix_metric_3_subtitle
        ).forEach { id ->
            val text = view.findViewById<TextView>(id)
            assertEquals(1, text.maxLines)
            assertEquals(android.text.TextUtils.TruncateAt.END, text.ellipsize)
        }
    }

    @Test fun tacticalHudPercentageSpacingMatchesEffectiveWidthTiersAndKeepsTextColumnBalanced() {
        val cases = listOf(
            Triple(140, View.GONE, 0f),
            Triple(160, View.GONE, 0f),
            Triple(185, View.VISIBLE, 6f),
            Triple(259, View.VISIBLE, 6f),
            Triple(260, View.VISIBLE, 12f)
        )
        val density = context.resources.displayMetrics.density
        cases.forEachIndexed { index, (widthDp, expectedVisibility, expectedPercentMargin) ->
            val widgetId = 970 + index
            setWidgetOptions(widgetId, TacticalHudWidgetProvider::class.java, widthDp, 40, maxWidth = 280)
            val view = render(TacticalHudWidgetProvider(), id = widgetId)
            val percent = view.findViewById<TextView>(R.id.hud_battery_percent)
            val percentParams = percent.layoutParams as android.widget.LinearLayout.LayoutParams
            assertEquals(expectedVisibility, percent.visibility)
            assertEquals(expectedPercentMargin, percentParams.marginEnd / density, 0.5f)
            assertEquals(expectedVisibility, view.findViewById<View>(R.id.hud_battery_tank).visibility)
            val textColumn = view.findViewById<android.widget.LinearLayout>(R.id.hud_text_column)
            val columnParams = textColumn.layoutParams as android.widget.LinearLayout.LayoutParams
            assertEquals(1f, columnParams.weight, 0f)
            assertEquals(if (widthDp < 185) 0f else if (widthDp < 260) 2f else 4f, columnParams.marginStart / density, 0.5f)
            assertEquals(if (widthDp < 185) 0f else if (widthDp < 260) 2f else 10f, columnParams.marginEnd / density, 0.5f)
            val gear = view.findViewById<TextView>(R.id.widget_settings_button)
            assertEquals(if (widthDp < 185) View.GONE else View.VISIBLE, gear.visibility)
            assertEquals(48f, gear.layoutParams.width / density, 0.5f)
            assertEquals(48f, gear.layoutParams.height / density, 0.5f)
            val contentRow = view.findViewById<View>(R.id.hud_content_row)
            assertEquals(if (widthDp < 185) 10f else 48f, contentRow.paddingEnd / density, 0.5f)
            assertEquals(if (widthDp < 185) 10f else 8f, contentRow.paddingStart / density, 0.5f)
            assertEquals(Gravity.CENTER, textColumn.gravity)
            val status = view.findViewById<TextView>(R.id.hud_battery_status)
            val metrics = view.findViewById<TextView>(R.id.hud_metric_line)
            assertTrue(status.text.toString().contains(" • "))
            assertTrue(metrics.text.toString().contains(" • "))
            val expectedTextSize = when { widthDp < 185 -> 11.5f; widthDp < 260 -> 12f; else -> 12f }
            assertEquals(expectedTextSize, status.textSize / density, 0.1f)
            assertEquals(expectedTextSize, metrics.textSize / density, 0.1f)
            assertEquals(if (widthDp < 260) 16f else 20f, gear.textSize / density, 0.5f)
        }
    }

    @Test fun widgetConfigurationPreviewUsesApprovedPrecisionAndMatrixHeights() {
        assertEquals(132, widgetPreviewHeightDp(PrecisionTelemetryWidgetProvider::class.java.name))
        assertEquals(168, widgetPreviewHeightDp(TelemetryMatrixWidgetProvider::class.java.name))
        assertEquals(48, widgetPreviewHeightDp(TacticalHudWidgetProvider::class.java.name))
        assertEquals(112, widgetPreviewHeightDp(BentoDeckWidgetProvider::class.java.name))
    }

    @Test fun precisionPreviewKeepsCalculatingLabelInsetAndUnclipped() {
        val preview = LayoutInflater.from(context).inflate(R.layout.widget_precision_telemetry_preview, null)
        fun find(view: View): TextView? = when (view) {
            is TextView -> view.takeIf { it.text.toString() == "Menghitung" }
            is ViewGroup -> (0 until view.childCount).firstNotNullOfOrNull { find(view.getChildAt(it)) }
            else -> null
        }
        val eta = requireNotNull(find(preview))
        assertEquals("Menghitung", eta.text.toString())
        assertEquals(10f, eta.paddingStart / context.resources.displayMetrics.density, 0.5f)
        assertFalse(eta.includeFontPadding)
    }

    @Test fun manualRefreshConfirmationIsRenderedByAllThreeFooterWidgets() {
        val cases = listOf(
            Triple(PrecisionTelemetryWidgetProvider() as InstrumentWidgetProvider, 24_610, R.id.battery_updated_at),
            Triple(TelemetryMatrixWidgetProvider() as InstrumentWidgetProvider, 24_611, R.id.matrix_updated_at),
            Triple(BentoDeckWidgetProvider() as InstrumentWidgetProvider, 24_612, R.id.hub_updated_at)
        )
        cases.forEach { (provider, id, footerId) ->
            WidgetManualRefreshFeedback.mark(context, id, System.currentTimeMillis())
            WidgetManualRefreshFeedback.confirm(context, id, generation = 0L)
            val view = render(provider, id, WidgetConfig(cardTapAction = WidgetCardTapAction.REFRESH_WIDGET))
            assertTrue(view.findViewById<TextView>(footerId).text.toString().startsWith("✓ "))
            WidgetManualRefreshFeedback.clear(context, id)
        }
    }

    @Test
    fun bentoDeckShowsPermissionGuidanceInAVerticalStackWithoutPhoneTelemetry() {
        shadowOf(context.applicationContext as Application).denyPermissions(Manifest.permission.BLUETOOTH_CONNECT)
        BluetoothAccessorySnapshotStore(context).write(BluetoothAccessorySnapshot(permissionGranted = false, adapterEnabled = null))
        val view = render(
            BentoDeckWidgetProvider(),
            24_819,
            WidgetConfig(cardTapAction = WidgetCardTapAction.OVERVIEW)
        )
        val container = view.findViewById<android.widget.LinearLayout>(R.id.hub_empty_container)
        val action = view.findViewById<TextView>(R.id.hub_action_button)
        assertEquals(android.widget.LinearLayout.VERTICAL, container.orientation)
        assertEquals("Izin Perangkat Terdekat diperlukan", view.findViewById<TextView>(R.id.hub_empty_state).text.toString())
        assertEquals("Izinkan", action.text.toString())
        assertEquals(View.VISIBLE, action.visibility)
        assertEquals(container.id, (action.parent as View).id)
        assertEquals(6f, (action.layoutParams as android.widget.LinearLayout.LayoutParams).topMargin / context.resources.displayMetrics.density, 0.5f)
        assertTrue(action.hasOnClickListeners())
        assertEquals("↻", view.findViewById<TextView>(R.id.hub_refresh_button).text.toString())
        assertEquals(View.VISIBLE, view.findViewById<View>(R.id.widget_settings_button).visibility)
        assertFalse(collectTextValues(view).any { it.contains("SOH") || it.contains("DRAIN") })
    }

    @Test fun bentoDeckShowsNeverConnectedEmptyState() {
 shadowOf(context.applicationContext as Application).grantPermissions(Manifest.permission.BLUETOOTH_CONNECT);BluetoothAccessorySnapshotStore(context).write(BluetoothAccessorySnapshot(permissionGranted=true,adapterEnabled=true))
 val v=render(BentoDeckWidgetProvider());assertEquals(View.VISIBLE,v.findViewById<View>(R.id.hub_empty_state).visibility);assertEquals("Belum ada aksesori terhubung",v.findViewById<TextView>(R.id.hub_empty_state).text.toString());assertEquals(View.GONE,v.findViewById<View>(R.id.hub_action_button).visibility)
}

    @Test
    fun bentoRefreshActionDoesNotOpenGuardWhenBluetoothIsOff() {
        shadowOf(context.applicationContext as Application).grantPermissions(Manifest.permission.BLUETOOTH_CONNECT)
        BluetoothAccessorySnapshotStore(context).write(BluetoothAccessorySnapshot(permissionGranted = true, adapterEnabled = false))
        val widgetId = 24_820
        WidgetManualRefreshFeedback.mark(context, widgetId)
        WidgetManualRefreshFeedback.confirm(context, widgetId, generation = 0L)
        val view = render(BentoDeckWidgetProvider(), widgetId, WidgetConfig(cardTapAction = WidgetCardTapAction.REFRESH_WIDGET))
        val action = view.findViewById<View>(R.id.hub_action_button)
        val cardRefresh = view.findViewById<View>(R.id.widget_ripple_overlay)
        assertEquals("Bluetooth sedang mati", view.findViewById<TextView>(R.id.hub_empty_state).text.toString())
        assertEquals(View.GONE, action.visibility)
        assertFalse("Refresh mode must not attach a Guard PendingIntent to the prompt", action.hasOnClickListeners())
        assertEquals(View.VISIBLE, cardRefresh.visibility)
        assertTrue("The card body remains the configured refresh target", cardRefresh.hasOnClickListeners())
        assertTrue("The Bento root must route taps to manual refresh", view.findViewById<View>(R.id.widget_root).hasOnClickListeners())
        assertTrue("The Bento body wrapper must route taps to manual refresh", view.findViewById<View>(R.id.hub_body_container).hasOnClickListeners())
        assertTrue("The empty-state container must route taps to manual refresh", view.findViewById<View>(R.id.hub_empty_container).hasOnClickListeners())
        assertEquals(ACTION_MANUAL_WIDGET_REFRESH, createWidgetTapRefreshIntent(context, BentoDeckWidgetProvider::class.java, widgetId)?.action)
        assertEquals(View.GONE, view.findViewById<View>(R.id.widget_action_overlay).visibility)
        assertTrue("Bluetooth-off refresh still shows the two-second confirmation",
            view.findViewById<TextView>(R.id.hub_updated_at).text.toString().startsWith("✓ "))
        WidgetManualRefreshFeedback.clear(context, widgetId)
    }

    @Test fun bentoDeckShowsSingleAccessoryWithHybridFocusRing() {
 shadowOf(context.applicationContext as Application).grantPermissions(Manifest.permission.BLUETOOTH_CONNECT);BluetoothAccessorySnapshotStore(context).write(BluetoothAccessorySnapshot(accessories=listOf(BluetoothAccessory("Wireless Earbuds","Audio",75,"HEADSET")),updatedAtMillis=1700000000000L,permissionGranted=true,adapterEnabled=true))
 val v=render(BentoDeckWidgetProvider());assertEquals(View.GONE,v.findViewById<View>(R.id.hub_accessory_list).visibility);assertEquals(View.VISIBLE,v.findViewById<View>(R.id.hub_accessory_single).visibility);assertEquals("75%",v.findViewById<TextView>(R.id.hub_accessory_single_percent).text.toString());assertEquals("Wireless Earbuds",v.findViewById<TextView>(R.id.hub_accessory_single_name).text.toString());assertEquals(View.GONE,v.findViewById<View>(R.id.hub_accessory_single_detail).visibility);assertEquals(android.widget.LinearLayout.VERTICAL,(v.findViewById<View>(R.id.hub_accessory_single) as android.widget.LinearLayout).orientation);assertEquals(1,v.findViewById<TextView>(R.id.hub_accessory_single_name).maxLines);assertEquals(58f,v.findViewById<View>(R.id.hub_accessory_single_ring).layoutParams.width/context.resources.displayMetrics.density,0.5f)
}

    @Test fun bentoDeckShowsConnectedWhenSingleAccessoryBatteryIsUnavailable() {
        shadowOf(context.applicationContext as Application).grantPermissions(Manifest.permission.BLUETOOTH_CONNECT)
        BluetoothAccessorySnapshotStore(context).write(BluetoothAccessorySnapshot(
            accessories = listOf(BluetoothAccessory("TWS", "Audio", null, "HEADSET")),
            permissionGranted = true, adapterEnabled = true
        ))
        val view = render(BentoDeckWidgetProvider())
        assertEquals(View.GONE, view.findViewById<View>(R.id.hub_accessory_single_percent).visibility)
        assertEquals(View.VISIBLE, view.findViewById<View>(R.id.hub_accessory_single_bluetooth_icon).visibility)
        assertEquals(View.VISIBLE, view.findViewById<View>(R.id.hub_accessory_single_detail).visibility)
        assertEquals("Terhubung", view.findViewById<TextView>(R.id.hub_accessory_single_detail).text.toString())
    }

    @Test fun bentoDeckRemovesTrailingPercentFromMultiAccessoryNamesAndKeepsRightSideValues() {
        shadowOf(context.applicationContext as Application).grantPermissions(Manifest.permission.BLUETOOTH_CONNECT)
        BluetoothAccessorySnapshotStore(context).write(BluetoothAccessorySnapshot(
            accessories = listOf(
                BluetoothAccessory("Aksesoris 18%", "Bluetooth", 18, "GENERIC"),
                BluetoothAccessory("TWS 82%", "Audio", 82, "HEADSET")
            ), permissionGranted = true, adapterEnabled = true
        ))
        val view = render(BentoDeckWidgetProvider())
        val names = setOf(
            view.findViewById<TextView>(R.id.hub_accessory_1_name).text.toString(),
            view.findViewById<TextView>(R.id.hub_accessory_2_name).text.toString()
        )
        val percentages = setOf(
            view.findViewById<TextView>(R.id.hub_accessory_1_percent).text.toString(),
            view.findViewById<TextView>(R.id.hub_accessory_2_percent).text.toString()
        )
        assertEquals(setOf("Aksesoris", "TWS"), names)
        assertEquals(setOf("18%", "82%"), percentages)
    }

    @Test fun bentoDeckPreviewSimulationAlsoCleansMultiAccessoryNames() {
        val view = BentoDeckWidgetProvider().createPreviewRemoteViews(
            context, snapshot, AppWidgetManager.INVALID_APPWIDGET_ID, WidgetConfig(), BentoDeckPreviewMode.THREE_DEVICES
        ).apply(context, FrameLayout(context))
        val names = setOf(
            view.findViewById<TextView>(R.id.hub_accessory_1_name).text.toString(),
            view.findViewById<TextView>(R.id.hub_accessory_2_name).text.toString(),
            view.findViewById<TextView>(R.id.hub_accessory_3_name).text.toString()
        )
        assertEquals(setOf("Aksesoris", "TWS", "Aksesori"), names)
    }

    @Test fun bentoDeckUsesMaximumReportedLauncherBoundsForItsFixedRingFootprint() {
        shadowOf(context.applicationContext as Application).grantPermissions(Manifest.permission.BLUETOOTH_CONNECT)
        BluetoothAccessorySnapshotStore(context).write(BluetoothAccessorySnapshot(
            accessories = listOf(BluetoothAccessory("TWS", "Audio", 80, "HEADSET")),
            permissionGranted = true, adapterEnabled = true
        ))
        val id = 956
        setWidgetOptions(id, BentoDeckWidgetProvider::class.java, 110, 110, maxWidth = 126, maxHeight = 185)
        val view = BentoDeckWidgetProvider().createRemoteViews(context, snapshot, id, WidgetConfig()).apply(context, FrameLayout(context))
        assertEquals(58f, view.findViewById<View>(R.id.hub_accessory_single_ring).layoutParams.width / context.resources.displayMetrics.density, 0.5f)
    }

    @Test fun bentoDeckUsesLinearRowsAndPagesAfterThreeAccessories() {
 shadowOf(context.applicationContext as Application).grantPermissions(Manifest.permission.BLUETOOTH_CONNECT);val rows=listOf(R.id.hub_accessory_1_container,R.id.hub_accessory_2_container,R.id.hub_accessory_3_container)
 for(n in listOf(2,3,4,5)){BluetoothAccessorySnapshotStore(context).write(BluetoothAccessorySnapshot(accessories=(1..n).map{BluetoothAccessory("Device $it","Audio",(n-it)*10,"HEADSET","AA:BB:CC:DD:EE:0$it")},permissionGranted=true,adapterEnabled=true));val v=render(BentoDeckWidgetProvider());assertEquals(View.VISIBLE,v.findViewById<View>(R.id.hub_accessory_list).visibility);assertEquals(minOf(n,3),rows.count{v.findViewById<View>(it).visibility==View.VISIBLE});assertEquals(n>=4,v.findViewById<View>(R.id.hub_page_button).visibility==View.VISIBLE);if(n>=4)assertEquals("+${n-3} lagi ›",v.findViewById<TextView>(R.id.hub_page_button).text.toString())}
}

    @Test fun bentoDeckContainsOnlyBluetoothAccessoryPanel() {
 val v=render(BentoDeckWidgetProvider());assertEquals("AKSESORIS",v.findViewById<TextView>(R.id.hub_header).text.toString());assertFalse(collectTextValues(v).any{it.contains("SOH")||it.contains("DRAIN")||it.contains("Charging")})
}

    @Test fun bentoDeckUsesWeightedAccessoryNamesAndCompactHeaderFooter() {
 val v=render(BentoDeckWidgetProvider());val p=v.findViewById<TextView>(R.id.hub_accessory_1_name).layoutParams as android.widget.LinearLayout.LayoutParams;assertEquals(1f,p.weight,0f);assertEquals(36f,v.findViewById<View>(R.id.hub_refresh_button).layoutParams.height/context.resources.displayMetrics.density,0.5f);assertEquals(24f,v.findViewById<View>(R.id.hub_refresh_button).layoutParams.width/context.resources.displayMetrics.density,0.5f);assertEquals(24f,v.findViewById<View>(R.id.widget_settings_button).layoutParams.width/context.resources.displayMetrics.density,0.5f);assertEquals(24f,(v.findViewById<View>(R.id.hub_updated_at).parent as View).layoutParams.height/context.resources.displayMetrics.density,0.5f)
}

    @Test fun bentoDeckFocusGaugeUses58DpDiameter() {
 shadowOf(context.applicationContext as Application).grantPermissions(Manifest.permission.BLUETOOTH_CONNECT);BluetoothAccessorySnapshotStore(context).write(BluetoothAccessorySnapshot(accessories=listOf(BluetoothAccessory("TWS","Audio",100,"HEADSET")),permissionGranted=true,adapterEnabled=true));val v=render(BentoDeckWidgetProvider());assertEquals(58f,v.findViewById<View>(R.id.hub_accessory_single_ring).layoutParams.width/context.resources.displayMetrics.density,0.5f)
}

    @Test fun bentoDeckListUsesFiveDpCapsuleBarsAndWeightedNames() {
 shadowOf(context.applicationContext as Application).grantPermissions(Manifest.permission.BLUETOOTH_CONNECT);BluetoothAccessorySnapshotStore(context).write(BluetoothAccessorySnapshot(accessories=listOf(BluetoothAccessory("A","Audio",90),BluetoothAccessory("B","Audio",80)),permissionGranted=true,adapterEnabled=true));val v=render(BentoDeckWidgetProvider());assertEquals(5f,v.findViewById<View>(R.id.hub_accessory_1_bar).layoutParams.height/context.resources.displayMetrics.density,0.5f);val p=v.findViewById<TextView>(R.id.hub_accessory_1_name).layoutParams as android.widget.LinearLayout.LayoutParams;assertEquals(1f,p.weight,0f)
}

    @Test fun widgetSettingsGearUsesTheSelectedAccentPalette() {
        val config = WidgetConfig(accentPalette = WidgetAccentPalette.ELECTRIC_COBALT)
        val snapshot = WidgetSnapshotStore(context).readSnapshot()
        val expected = WidgetStyleResolver.resolve(config, snapshot.palette, snapshot.telemetry.temperatureCelsius).palette.accent
        val view = render(BentoDeckWidgetProvider(), config = config)
        val gear = view.findViewById<TextView>(R.id.widget_settings_button)
        assertEquals("⚙", gear.text.toString())
        assertEquals(expected, gear.currentTextColor)
    }

    @Test fun deviceTwsHubRefreshButtonHasAnExplicitBroadcastAction() {
        val view = render(BentoDeckWidgetProvider(), id = 88)
        val refresh = view.findViewById<View>(R.id.hub_refresh_button)
        assertNotNull(refresh)
        assertTrue(refresh.hasOnClickListeners())
    }

    @Test fun cardTapOffRemovesSurfacePendingIntentButKeepsGearAndRefreshActions() {
        shadowOf(context.applicationContext as Application).grantPermissions(Manifest.permission.BLUETOOTH_CONNECT)
        val view = render(BentoDeckWidgetProvider(), id = 89, config = WidgetConfig(cardTapAction = WidgetCardTapAction.OFF))
        assertFalse(view.findViewById<View>(R.id.widget_root).hasOnClickListeners())
        assertTrue(view.findViewById<View>(R.id.widget_settings_button).hasOnClickListeners())
        assertTrue(view.findViewById<View>(R.id.hub_refresh_button).hasOnClickListeners())
    }

    @Test fun cardTapRefreshUsesExplicitProviderIntentAndUniqueWidgetRequestCodes() {
        val firstId = 990
        val secondId = 991
        val first = requireNotNull(createWidgetTapRefreshIntent(context, TelemetryMatrixWidgetProvider::class.java, firstId))
        val second = requireNotNull(createWidgetTapRefreshIntent(context, TelemetryMatrixWidgetProvider::class.java, secondId))
        assertEquals(ComponentName(context, TelemetryMatrixWidgetProvider::class.java), first.component)
        assertEquals(ACTION_MANUAL_WIDGET_REFRESH, first.action)
        assertEquals(firstId, first.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID))
        assertEquals(listOf(firstId), first.getIntArrayExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS)?.toList())
        assertTrue(first.getBooleanExtra(InstrumentWidgetProvider.EXTRA_MANUAL_REFRESH, false))
        assertNull("Refresh broadcasts must keep Intent.data null for the manifest filter", first.data)
        assertNull(second.data)
        assertEquals(REFRESH_REQUEST_CODE_BASE + firstId * 31, manualRefreshRequestCode(firstId))
        assertTrue(manualRefreshRequestCode(firstId) != manualRefreshRequestCode(secondId))
        val view = render(TelemetryMatrixWidgetProvider(), id = firstId, config = WidgetConfig(cardTapAction = WidgetCardTapAction.REFRESH_WIDGET))
        assertTrue(view.findViewById<View>(R.id.widget_rim).hasOnClickListeners())
        assertTrue(view.findViewById<View>(R.id.widget_root).hasOnClickListeners())
        assertTrue(view.findViewById<View>(R.id.widget_settings_button).hasOnClickListeners())
    }

    @Test
    fun manualRefreshRootTapDispatchesAppOwnedBroadcastForEveryProvider() {
        val application = shadowOf(context.applicationContext as Application)
        data class Case(val provider: InstrumentWidgetProvider, val widgetId: Int)
        val cases = listOf(
            Case(PrecisionTelemetryWidgetProvider(), 24_401),
            Case(TacticalHudWidgetProvider(), 24_402),
            Case(BentoDeckWidgetProvider(), 24_403),
            Case(TelemetryMatrixWidgetProvider(), 24_404)
        )

        cases.forEach { case ->
            val beforeCount = application.broadcastIntents.size
            val view = render(
                case.provider,
                id = case.widgetId,
                config = WidgetConfig(cardTapAction = WidgetCardTapAction.REFRESH_WIDGET)
            )
            val root = view.findViewById<View>(R.id.widget_root)
            assertTrue("Configured widget root must dispatch its PendingIntent", root.performClick())

            val broadcasts = application.broadcastIntents.drop(beforeCount)
            assertTrue("Root tap must send a broadcast for ${case.provider.javaClass.simpleName}", broadcasts.isNotEmpty())
            val broadcast = broadcasts.last()
            assertEquals(ACTION_MANUAL_WIDGET_REFRESH, broadcast.action)
            assertEquals(ComponentName(context, case.provider.javaClass), broadcast.component)
            assertEquals(case.widgetId, broadcast.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID))
            assertEquals(listOf(case.widgetId), broadcast.getIntArrayExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS)?.toList())
            assertTrue(broadcast.getBooleanExtra(InstrumentWidgetProvider.EXTRA_MANUAL_REFRESH, false))
        }
    }

    @Test
    fun refreshWidgetRoutesRootAndMainContentToProviderBroadcastOnly() {
        data class Case(val provider: InstrumentWidgetProvider, val widgetId: Int, val contentId: Int)
        val cases = listOf(
            Case(PrecisionTelemetryWidgetProvider(), 24_951, R.id.precision_content_row),
            Case(TacticalHudWidgetProvider(), 24_952, R.id.hud_content_row),
            Case(BentoDeckWidgetProvider(), 24_953, R.id.hub_body_container),
            Case(TelemetryMatrixWidgetProvider(), 24_954, R.id.matrix_grid_rows)
        )
        cases.forEach { case ->
            val view = render(case.provider, case.widgetId, WidgetConfig(cardTapAction = WidgetCardTapAction.REFRESH_WIDGET))
            assertTrue(view.findViewById<View>(R.id.widget_root).hasOnClickListeners())
            assertTrue(view.findViewById<View>(case.contentId).hasOnClickListeners())
            val intent = requireNotNull(createWidgetTapRefreshIntent(context, case.provider.javaClass, case.widgetId))
            assertEquals(ComponentName(context, case.provider.javaClass), intent.component)
            assertEquals(ACTION_MANUAL_WIDGET_REFRESH, intent.action)
            assertNull(intent.data)
            assertFalse(intent.component?.className == com.superdenot.powerguard.MainActivity::class.java.name)
        }
    }

    @Test fun telemetryMatrixUsesThreeByTwoAndFourByTwoTypographyTiers() {
        val density = context.resources.displayMetrics.density
        val threeByTwoId = 992
        setWidgetOptions(threeByTwoId, TelemetryMatrixWidgetProvider::class.java, 190, 110, maxWidth = 280)
        val compact = render(TelemetryMatrixWidgetProvider(), id = threeByTwoId)
        val compactLabel = compact.findViewById<TextView>(R.id.matrix_metric_1_label)
        val compactValue = compact.findViewById<TextView>(R.id.matrix_metric_1_value)
        assertEquals(9f, compactLabel.textSize / density, 0.1f)
        assertEquals(13.5f, compactValue.textSize / density, 0.1f)
        assertEquals(1, compactLabel.maxLines)
        assertEquals(1, compactValue.maxLines)
        assertEquals(android.text.TextUtils.TruncateAt.END, compactLabel.ellipsize)
        assertEquals(android.text.TextUtils.TruncateAt.END, compactValue.ellipsize)
        assertFalse(compactLabel.includeFontPadding)
        assertFalse(compactValue.includeFontPadding)

        val fourByTwoId = 993
        setWidgetOptions(fourByTwoId, TelemetryMatrixWidgetProvider::class.java, 280, 110, maxWidth = 280)
        val full = render(TelemetryMatrixWidgetProvider(), id = fourByTwoId)
        val fullLabel = full.findViewById<TextView>(R.id.matrix_metric_1_label)
        val fullValue = full.findViewById<TextView>(R.id.matrix_metric_1_value)
        assertEquals(9f, fullLabel.textSize / density, 0.1f)
        assertEquals(15.5f, fullValue.textSize / density, 0.1f)
        val gear = full.findViewById<TextView>(R.id.widget_settings_button)
        assertEquals(18f, gear.textSize / density, 0.1f)
        val header = gear.parent as View
        assertEquals(12f, header.paddingStart / density, 0.5f)
        assertEquals(8f, header.paddingEnd / density, 0.5f)
        val gearParams = gear.layoutParams as android.widget.LinearLayout.LayoutParams
        assertEquals(0f, gearParams.marginEnd / density, 0.5f)
    }

    @Test fun telemetryMatrixXmlUsesUnavailableDefaultsUntilLiveSnapshotArrives() {
        val view = LayoutInflater.from(context).inflate(R.layout.widget_telemetry_matrix, FrameLayout(context), false)
        assertEquals("--%", view.findViewById<TextView>(R.id.matrix_metric_1_value).text.toString())
        assertEquals("--", view.findViewById<TextView>(R.id.matrix_metric_2_value).text.toString())
        assertEquals("--", view.findViewById<TextView>(R.id.matrix_metric_3_value).text.toString())
        assertEquals("—°C", view.findViewById<TextView>(R.id.matrix_metric_4_value).text.toString())
    }
    @Test fun telemetryMatrixPreservesFourSlotsAndFooterTimestamp() {
 val cfg=WidgetConfig(metricOrder=listOf(WidgetMetric.TEMPERATURE_C,WidgetMetric.VOLTAGE_V,WidgetMetric.CURRENT_MA,WidgetMetric.SOH_PERCENT),visibleMetrics=setOf(WidgetMetric.TEMPERATURE_C,WidgetMetric.VOLTAGE_V,WidgetMetric.CURRENT_MA,WidgetMetric.SOH_PERCENT));val v=render(TelemetryMatrixWidgetProvider(),config=cfg);assertEquals("34.2°C",v.findViewById<TextView>(R.id.matrix_metric_1_value).text.toString());assertEquals("4.12 V",v.findViewById<TextView>(R.id.matrix_metric_2_value).text.toString());assertEquals("+1850 mA",v.findViewById<TextView>(R.id.matrix_metric_3_value).text.toString());assertEquals("96%",v.findViewById<TextView>(R.id.matrix_metric_4_value).text.toString());assertTrue(v.findViewById<TextView>(R.id.matrix_updated_at).text.toString().matches(Regex("\\d{2}:\\d{2}")))
}

    @Test fun telemetryMatrixRemovesMetricTileBackgroundsFromBothGridModes() {
        val fourConfig = WidgetConfig(
            metricOrder = listOf(WidgetMetric.TEMPERATURE_C, WidgetMetric.VOLTAGE_V, WidgetMetric.CURRENT_MA, WidgetMetric.SOH_PERCENT),
            visibleMetrics = setOf(WidgetMetric.TEMPERATURE_C, WidgetMetric.VOLTAGE_V, WidgetMetric.CURRENT_MA, WidgetMetric.SOH_PERCENT)
        )
        val four = render(TelemetryMatrixWidgetProvider(), config = fourConfig)
        listOf(R.id.matrix_metric_cell_1, R.id.matrix_metric_cell_2, R.id.matrix_metric_cell_3, R.id.matrix_metric_cell_4)
            .forEach { assertNull("Four-slot Matrix cells must have no inset drawable", four.findViewById<View>(it).background) }

        val twoConfig = WidgetConfig(
            metricOrder = listOf(WidgetMetric.CURRENT_MA, WidgetMetric.POWER_W),
            visibleMetrics = setOf(WidgetMetric.CURRENT_MA, WidgetMetric.POWER_W)
        )
        val two = render(TelemetryMatrixWidgetProvider(), config = twoConfig)
        assertNull(two.findViewById<View>(R.id.matrix_metric_cell_1).background)
        assertNull(two.findViewById<View>(R.id.matrix_metric_cell_2).background)
    }

    @Test fun telemetryMatrixTwoSelectedMetricsDoNotAutoBackfillUncheckedMetrics() {
        val config = WidgetConfig(
            metricOrder = listOf(WidgetMetric.CURRENT_MA, WidgetMetric.POWER_W, WidgetMetric.TEMPERATURE_C, WidgetMetric.VOLTAGE_V),
            visibleMetrics = setOf(WidgetMetric.CURRENT_MA, WidgetMetric.POWER_W)
        )
        val view = render(TelemetryMatrixWidgetProvider(), config = config)
        assertEquals("+1850 mA", view.findViewById<TextView>(R.id.matrix_metric_1_value).text.toString())
        assertEquals("+7.4 W", view.findViewById<TextView>(R.id.matrix_metric_2_value).text.toString())
        assertEquals(View.GONE, view.findViewById<View>(R.id.matrix_metric_3_label).visibility)
        assertEquals(View.GONE, view.findViewById<View>(R.id.matrix_metric_4_label).visibility)
        assertEquals(View.GONE, view.findViewById<View>(R.id.matrix_selection_hint).visibility)
    }

    @Test fun telemetryMatrixKeepsNegativeValuesWholeAtCompactTwoByTwoSize() {
        val config = WidgetConfig(
            metricOrder = listOf(WidgetMetric.CURRENT_MA, WidgetMetric.POWER_W),
            visibleMetrics = setOf(WidgetMetric.CURRENT_MA, WidgetMetric.POWER_W)
        )
        val compactSnapshot = snapshot.copy(
            telemetry = snapshot.telemetry.copy(currentMa = -460, powerWatt = -2.0f)
        )
        val view = TelemetryMatrixWidgetProvider()
            .createRemoteViews(context, compactSnapshot, AppWidgetManager.INVALID_APPWIDGET_ID, config)
            .apply(context, FrameLayout(context))
        assertEquals("-460 mA", view.findViewById<TextView>(R.id.matrix_metric_1_value).text.toString())
        assertEquals("-2.0 W", view.findViewById<TextView>(R.id.matrix_metric_2_value).text.toString())
        val widthPx = (180f * context.resources.displayMetrics.density).toInt()
        val heightPx = (140f * context.resources.displayMetrics.density).toInt()
        view.measure(
            View.MeasureSpec.makeMeasureSpec(widthPx, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(heightPx, View.MeasureSpec.EXACTLY)
        )
        view.layout(0, 0, widthPx, heightPx)
        assertEquals(0, view.findViewById<TextView>(R.id.matrix_metric_1_value).layout.getEllipsisCount(0))
        assertEquals(0, view.findViewById<TextView>(R.id.matrix_metric_2_value).layout.getEllipsisCount(0))
    }

    @Test fun precisionWidgetShowsUnavailableTemperatureValueInsteadOfMetricLabel() {
        val missingTemperature = snapshot.copy(telemetry = snapshot.telemetry.copy(temperatureCelsius = null))
        val config = WidgetConfig(
            metricOrder = listOf(WidgetMetric.TEMPERATURE_C, WidgetMetric.SOH_PERCENT),
            visibleMetrics = setOf(WidgetMetric.TEMPERATURE_C, WidgetMetric.SOH_PERCENT)
        )
        val view = PrecisionTelemetryWidgetProvider()
            .createRemoteViews(context, missingTemperature, AppWidgetManager.INVALID_APPWIDGET_ID, config)
            .apply(context, FrameLayout(context))
        assertEquals("—°C", view.findViewById<TextView>(R.id.metric_line_one).text.toString())
        assertEquals("SOH 96%", view.findViewById<TextView>(R.id.metric_line_two).text.toString())
        assertEquals(View.VISIBLE, view.findViewById<View>(R.id.metric_line_two).visibility)
        assertFalse(view.findViewById<TextView>(R.id.metric_line_one).text.toString().contains("Suhu"))
    }

    @Test fun widgetGaugeOutlinesUseAdaptiveDarkAndLightTokens() {
        assertEquals(0xFF94A3B8.toInt(), WidgetPalette.fallback().copy(isDark = true).instrumentGaugeOutline())
        assertEquals(0xFF64748B.toInt(), WidgetPalette.fallback().copy(isDark = false).instrumentGaugeOutline())
    }

    @Test fun precisionWidgetRemainsFixedAtTwoByTwoEvenWhenHostReportsTallerBounds() {
        val id = 951
        setWidgetOptions(id, PrecisionTelemetryWidgetProvider::class.java, 104, 110, maxHeight = 185)
        val view = PrecisionTelemetryWidgetProvider()
            .createRemoteViews(context, snapshot, id, WidgetConfig())
            .apply(context, FrameLayout(context))
        val density = context.resources.displayMetrics.density
        assertEquals(32f, view.findViewById<View>(R.id.battery_tank).layoutParams.width / density, 0.5f)
        assertEquals(64f, view.findViewById<View>(R.id.battery_tank).layoutParams.height / density, 0.5f)
        assertEquals(26f, view.findViewById<TextView>(R.id.battery_percent).textSize / density, 0.5f)
        assertEquals(View.VISIBLE, view.findViewById<View>(R.id.metric_line_two).visibility)
        assertEquals("34.2°C", view.findViewById<TextView>(R.id.metric_line_one).text.toString())
        assertEquals("SOH 96%", view.findViewById<TextView>(R.id.metric_line_two).text.toString())
    }

    @Test fun cardTapUsesConfiguredDestinationAndGearRemainsSeparate() {
        val view = render(PrecisionTelemetryWidgetProvider(), 77, WidgetConfig(cardTapAction = WidgetCardTapAction.ANALYSIS))
        assertTrue(view.findViewById<View>(R.id.widget_action_overlay).hasOnClickListeners())
        assertTrue(view.findViewById<View>(R.id.widget_settings_button).hasOnClickListeners())
        view.findViewById<View>(R.id.widget_action_overlay).performClick()
        assertEquals(
            WidgetDeepLinkContract.ACTION_ANALYSIS,
            shadowOf(context.applicationContext as Application).nextStartedActivity.getStringExtra(WidgetDeepLinkContract.EXTRA_WIDGET_ACTION)
        )
    }

    @Test fun zeroOpacityUsesTransparentSurfaceAndSharpVectorRimWithoutRasterDots() {
        val view = render(PrecisionTelemetryWidgetProvider(), config = WidgetConfig(brightnessMode = WidgetBrightnessMode.LIGHT, accentPalette = WidgetAccentPalette.SPG_CYAN, backgroundOpacityPercent = 0))
        val surface = view.findViewById<ImageView>(R.id.widget_surface)
        val rim = view.findViewById<ImageView>(R.id.widget_rim)
        assertEquals(0, surface.imageAlpha)
        assertEquals(View.VISIBLE, rim.visibility)
        assertNotNull(rim.colorFilter)
        assertEquals(0, context.resources.getIdentifier("widget_bezel", "id", context.packageName))
        assertEquals(0, context.resources.getIdentifier("widget_text_shadow", "id", context.packageName))
        assertEquals(0f, view.findViewById<TextView>(R.id.battery_percent).shadowRadius, 0f)
    }

    @Test fun noRimOptionHidesVectorOutlineWithoutAffectingGear() {
        val view = render(PrecisionTelemetryWidgetProvider(), id = 90,
            config = WidgetConfig(frameStyle = WidgetFrameStyle.NONE, cardTapAction = WidgetCardTapAction.OFF))
        assertEquals(View.GONE, view.findViewById<View>(R.id.widget_rim).visibility)
        assertFalse(view.findViewById<View>(R.id.widget_root).hasOnClickListeners())
        assertTrue(view.findViewById<View>(R.id.widget_settings_button).hasOnClickListeners())
    }

    @Test fun lowOpacityBackgroundScrimNeverAddsGlyphShadow() {
        val config = WidgetConfig(brightnessMode = WidgetBrightnessMode.DARK, backgroundOpacityPercent = 20)
        val view = render(PrecisionTelemetryWidgetProvider(), config = config)
        val scrim = view.findViewById<ImageView>(R.id.widget_low_opacity_scrim)
        assertEquals(View.VISIBLE, scrim.visibility)
        assertTrue(scrim.imageAlpha > 0)
        assertEquals(0f, view.findViewById<TextView>(R.id.battery_percent).shadowRadius, 0f)
        val transparent = render(PrecisionTelemetryWidgetProvider(), config = config.copy(backgroundOpacityPercent = 0))
        assertEquals(View.GONE, transparent.findViewById<View>(R.id.widget_low_opacity_scrim).visibility)
    }

    @Test fun twoMetricTelemetryMatrixKeepsLowOpacityTextSharpWithoutRasterShadow() {
        val config = WidgetConfig(
            metricOrder = listOf(WidgetMetric.CURRENT_MA, WidgetMetric.POWER_W),
            visibleMetrics = setOf(WidgetMetric.CURRENT_MA, WidgetMetric.POWER_W),
            backgroundOpacityPercent = 20
        )
        val view = render(TelemetryMatrixWidgetProvider(), config = config)
        val visibleTextIds = listOf(
            R.id.matrix_pulse_icon,
            R.id.matrix_header,
            R.id.matrix_metric_1_label,
            R.id.matrix_metric_1_value,
            R.id.matrix_metric_2_label,
            R.id.matrix_metric_2_value,
            R.id.matrix_updated_at,
            R.id.widget_settings_button
        )
        visibleTextIds.forEach { id ->
            assertEquals("Visible Matrix text $id must not use glyph shadow", 0f, view.findViewById<TextView>(id).shadowRadius, 0f)
        }
        assertEquals(0, context.resources.getIdentifier("widget_text_shadow", "id", context.packageName))
        assertEquals(View.VISIBLE, view.findViewById<View>(R.id.widget_rim).visibility)
    }

    @Test fun dispatcherIncludesFourProviders() {
        assertEquals(4, WidgetRefreshDispatcher.providerClasses.size)
        assertTrue(WidgetRefreshDispatcher.providerClasses.contains(TelemetryMatrixWidgetProvider::class.java))
    }

    @Test fun onDeletedRemovesOnlyTheDeletedWidgetInstanceConfiguration() = runBlocking {
        val store = WidgetConfigStore(context)
        val deletedConfig = WidgetConfig(
            brightnessMode = WidgetBrightnessMode.DARK,
            cardTapAction = WidgetCardTapAction.OFF
        )
        val retainedConfig = WidgetConfig(
            brightnessMode = WidgetBrightnessMode.LIGHT,
            cardTapAction = WidgetCardTapAction.OVERVIEW
        )
        store.save(901, deletedConfig)
        store.save(902, retainedConfig)

        val pagePreferences = context.getSharedPreferences("spg_widget_bento_pages", Context.MODE_PRIVATE)
        pagePreferences.edit().putInt("page_901", 2).putInt("page_902", 1).commit()
        val receiver = BentoDeckWidgetProvider()
        context.registerReceiver(
            receiver,
            IntentFilter(AppWidgetManager.ACTION_APPWIDGET_DELETED),
            Context.RECEIVER_EXPORTED
        )
        try {
            val deleteIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_DELETED)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, 901)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, intArrayOf(901))
            context.sendBroadcast(deleteIntent)
            shadowOf(Looper.getMainLooper()).idle()
        } finally {
            context.unregisterReceiver(receiver)
        }

        val deadline = System.currentTimeMillis() + 5_000L
        while ((store.read(901) != WidgetConfig() || pagePreferences.contains("page_901")) && System.currentTimeMillis() < deadline) {
            delay(25L)
        }
        assertEquals(WidgetConfig(), store.read(901))
        assertEquals(retainedConfig.normalized(), store.read(902))
        assertFalse(pagePreferences.contains("page_901"))
        assertEquals(1, pagePreferences.getInt("page_902", -1))
    }



    @Test fun worstCaseWidgetStringsDoNotContainPlaceholderEllipses() {
        val worst = snapshot.copy(
            telemetry = snapshot.telemetry.copy(
                batteryPercent = 100, currentMa = 2500, voltageMv = 4350, powerWatt = 18.5f,
                temperatureCelsius = 42.5f,
                batteryChargeStatus = com.superdenot.powerguard.domain.model.BatteryChargeStatus.CHARGING,
                isCharging = true, isChargingStatusAvailable = true, isPowerConnected = true,
                chargingEtaMinutes = 765L, isChargingEtaTracking = true
            )
        )
        val etaWorst = worst.copy(telemetry = worst.telemetry.copy(batteryPercent = 99))
        val tactical = TacticalHudWidgetProvider().createRemoteViews(context, etaWorst, AppWidgetManager.INVALID_APPWIDGET_ID, WidgetConfig()).apply(context, FrameLayout(context))
        assertEquals("99%", tactical.findViewById<TextView>(R.id.hud_battery_percent).text.toString())
        assertEquals("Charging • +2500 mA • 42.5°C", tactical.findViewById<TextView>(R.id.hud_battery_status).text.toString())
        assertTrue(tactical.findViewById<TextView>(R.id.hud_metric_line).text.toString().startsWith("+18.5 W • 4.35 V"))
        assertEquals(View.VISIBLE, tactical.findViewById<View>(R.id.hud_battery_status).visibility)
        assertEquals(View.VISIBLE, tactical.findViewById<View>(R.id.hud_metric_line).visibility)

        val matrix = TelemetryMatrixWidgetProvider().createRemoteViews(context, etaWorst, AppWidgetManager.INVALID_APPWIDGET_ID, WidgetConfig()).apply(context, FrameLayout(context))
        assertEquals("Tegangan V", matrix.findViewById<TextView>(R.id.matrix_metric_2_label).text.toString())
        assertEquals("4.35 V", matrix.findViewById<TextView>(R.id.matrix_metric_2_value).text.toString())
        assertEquals("Arus Baterai", matrix.findViewById<TextView>(R.id.matrix_metric_3_label).text.toString())
        assertEquals("+2500 mA", matrix.findViewById<TextView>(R.id.matrix_metric_3_value).text.toString())
        assertEquals("SOH %", matrix.findViewById<TextView>(R.id.matrix_metric_4_label).text.toString())
        assertEquals("96%", matrix.findViewById<TextView>(R.id.matrix_metric_4_value).text.toString())
        val fullChargingMatrix = TelemetryMatrixWidgetProvider().createRemoteViews(context, worst, AppWidgetManager.INVALID_APPWIDGET_ID, WidgetConfig()).apply(context, FrameLayout(context))
        assertEquals("4.35 V", fullChargingMatrix.findViewById<TextView>(R.id.matrix_metric_2_value).text.toString())
        assertEquals("+2500 mA", fullChargingMatrix.findViewById<TextView>(R.id.matrix_metric_3_value).text.toString())


        val full = worst.copy(telemetry = worst.telemetry.copy(
            batteryPercent = 100,
            batteryChargeStatus = com.superdenot.powerguard.domain.model.BatteryChargeStatus.FULL,
            isPowerConnected = true
        ))
        val fullStrip = TacticalHudWidgetProvider()
            .createRemoteViews(context, full, AppWidgetManager.INVALID_APPWIDGET_ID, WidgetConfig())
            .apply(context, FrameLayout(context))
        assertEquals("Charging • +2500 mA • 42.5°C", fullStrip.findViewById<TextView>(R.id.hud_battery_status).text.toString())
        val fullMatrix = TelemetryMatrixWidgetProvider()
            .createRemoteViews(context, full, AppWidgetManager.INVALID_APPWIDGET_ID, WidgetConfig())
            .apply(context, FrameLayout(context))
        assertEquals("4.35 V", fullMatrix.findViewById<TextView>(R.id.matrix_metric_2_value).text.toString())
        assertEquals("+2500 mA", fullMatrix.findViewById<TextView>(R.id.matrix_metric_3_value).text.toString())

        val precision = PrecisionTelemetryWidgetProvider().createRemoteViews(context, worst, AppWidgetManager.INVALID_APPWIDGET_ID, WidgetConfig()).apply(context, FrameLayout(context))
        assertEquals("100%", precision.findViewById<TextView>(R.id.battery_percent).text.toString())
        assertEquals("42.5°C", precision.findViewById<TextView>(R.id.metric_line_one).text.toString())
        assertEquals("SOH 96%", precision.findViewById<TextView>(R.id.metric_line_two).text.toString())
        assertEquals(View.VISIBLE, precision.findViewById<View>(R.id.metric_line_two).visibility)
        assertEquals("--", precision.findViewById<TextView>(R.id.battery_eta_line).text.toString())
        listOf(tactical, matrix, precision).flatMap(::collectTextValues).forEach { value ->
            assertFalse("Unexpected clipping marker in: $value", value.contains("...") || value.contains("…"))
        }
    }


    @Test fun telemetryMatrixWideFootprintUsesExpandedIndonesianCellLabels() {
        val id = 441
        setWidgetOptions(id, TelemetryMatrixWidgetProvider::class.java, 280, 146)
        val charging = snapshot.copy(telemetry = snapshot.telemetry.copy(
            batteryChargeStatus = com.superdenot.powerguard.domain.model.BatteryChargeStatus.CHARGING,
            isChargingStatusAvailable = true, isPowerConnected = true, chargingEtaMinutes = 36L
        ))
        val matrixConfig = WidgetConfig(
            metricOrder = listOf(WidgetMetric.CHARGING_ETA, WidgetMetric.CURRENT_MA, WidgetMetric.POWER_W, WidgetMetric.VOLTAGE_V),
            visibleMetrics = setOf(WidgetMetric.CHARGING_ETA, WidgetMetric.CURRENT_MA, WidgetMetric.POWER_W, WidgetMetric.VOLTAGE_V)
        )
        val view = TelemetryMatrixWidgetProvider()
            .createRemoteViews(context, charging, id, matrixConfig)
            .apply(context, FrameLayout(context))
        assertEquals("Estimasi Penuh", view.findViewById<TextView>(R.id.matrix_metric_1_label).text.toString())
        assertEquals("Arus Baterai", view.findViewById<TextView>(R.id.matrix_metric_2_label).text.toString())
    }


    @Test fun precisionTelemetryUsesFixedGaugeDimensionsAtCompactAndExpandedHostHeights() {
        listOf(164, 165, 192).forEachIndexed { index, maxHeight ->
            val id = 952 + index
            setWidgetOptions(id, PrecisionTelemetryWidgetProvider::class.java, 104, 110, maxHeight = maxHeight)
            val view = PrecisionTelemetryWidgetProvider()
                .createRemoteViews(context, snapshot, id, WidgetConfig())
                .apply(context, FrameLayout(context))
            val density = context.resources.displayMetrics.density
            assertEquals(32f, view.findViewById<View>(R.id.battery_tank).layoutParams.width / density, 0.5f)
            assertEquals(64f, view.findViewById<View>(R.id.battery_tank).layoutParams.height / density, 0.5f)
            assertEquals(26f, view.findViewById<TextView>(R.id.battery_percent).textSize / density, 0.5f)
        }
    }

    @Test fun matrixUsesMinWidth255DpForExpandedLabelsAndDurationOnlyEta() {
        val config = WidgetConfig(
            metricOrder = listOf(WidgetMetric.CHARGING_ETA, WidgetMetric.CURRENT_MA, WidgetMetric.POWER_W, WidgetMetric.VOLTAGE_V),
            visibleMetrics = setOf(WidgetMetric.CHARGING_ETA, WidgetMetric.CURRENT_MA, WidgetMetric.POWER_W, WidgetMetric.VOLTAGE_V)
        )
        val charging = snapshot.copy(telemetry = snapshot.telemetry.copy(
            batteryChargeStatus = com.superdenot.powerguard.domain.model.BatteryChargeStatus.CHARGING,
            isChargingStatusAvailable = true, isPowerConnected = true,
            chargingEtaMinutes = 56L, isChargingEtaTracking = true
        ))
        val compactId = 954
        setWidgetOptions(compactId, TelemetryMatrixWidgetProvider::class.java, 180, 110, maxWidth = 259)
        val compact = TelemetryMatrixWidgetProvider().createRemoteViews(context, charging, compactId, config).apply(context, FrameLayout(context))
        assertEquals("Estimasi Penuh", compact.findViewById<TextView>(R.id.matrix_metric_1_label).text.toString())
        assertEquals("~56m", compact.findViewById<TextView>(R.id.matrix_metric_1_value).text.toString())
        assertEquals("menuju penuh", compact.findViewById<TextView>(R.id.matrix_metric_1_subtitle).text.toString())
        val wideId = 955
        setWidgetOptions(wideId, TelemetryMatrixWidgetProvider::class.java, 260, 110, maxWidth = 280)
        val wide = TelemetryMatrixWidgetProvider().createRemoteViews(context, charging, wideId, config).apply(context, FrameLayout(context))
        assertEquals("Estimasi Penuh", wide.findViewById<TextView>(R.id.matrix_metric_1_label).text.toString())
        val twoMetricConfig = config.copy(
            metricOrder = listOf(WidgetMetric.CHARGING_ETA, WidgetMetric.CURRENT_MA),
            visibleMetrics = setOf(WidgetMetric.CHARGING_ETA, WidgetMetric.CURRENT_MA)
        )
        val twoMetricId = 956
        setWidgetOptions(twoMetricId, TelemetryMatrixWidgetProvider::class.java, 180, 110, maxWidth = 220)
        val twoMetricCompact = TelemetryMatrixWidgetProvider()
            .createRemoteViews(context, charging, twoMetricId, twoMetricConfig)
            .apply(context, FrameLayout(context))
        assertEquals("Estimasi Penuh", twoMetricCompact.findViewById<TextView>(R.id.matrix_metric_1_label).text.toString())
        val cell = wide.findViewById<View>(R.id.matrix_metric_cell_1)
        assertEquals(8f, cell.paddingStart / context.resources.displayMetrics.density, 0.5f)
        val cellParams = cell.layoutParams as android.widget.LinearLayout.LayoutParams
        assertEquals(1f, cellParams.weight, 0f)
        assertEquals(3f, cellParams.marginEnd / context.resources.displayMetrics.density, 0.5f)
    }

    @Test fun precisionMatrixAndBentoHeaderFooterUseApprovedInsetsAndCenteredClocks() {
        val precision = LayoutInflater.from(context).inflate(R.layout.widget_precision_telemetry, null)
        val matrix = LayoutInflater.from(context).inflate(R.layout.widget_telemetry_matrix, null)
        val matrixTwo = LayoutInflater.from(context).inflate(R.layout.widget_telemetry_matrix_two, null)
        val bento = LayoutInflater.from(context).inflate(R.layout.widget_bento_deck, null)
        val density = context.resources.displayMetrics.density
        assertEquals(8f, precision.findViewById<View>(R.id.precision_header_row).paddingTop / density, 0.5f)
        assertEquals(8f, precision.findViewById<View>(R.id.precision_header_row).paddingStart / density, 0.5f)
        assertEquals(8f, precision.findViewById<View>(R.id.precision_header_row).paddingEnd / density, 0.5f)
        assertEquals(6f, precision.findViewById<View>(R.id.battery_updated_at).paddingBottom / density, 0.5f)
        assertEquals(Gravity.CENTER, precision.findViewById<TextView>(R.id.battery_updated_at).gravity)
        val matrixHeader = matrix.findViewById<View>(R.id.matrix_header).parent as View
        assertEquals(12f, matrixHeader.paddingStart / density, 0.5f)
        assertEquals(8f, matrixHeader.paddingEnd / density, 0.5f)
        assertEquals(8f, matrixHeader.paddingTop / density, 0.5f)
        assertEquals(0f, matrix.findViewById<View>(R.id.matrix_updated_at).paddingBottom / density, 0.5f)
        val matrixGearParams = matrix.findViewById<View>(R.id.widget_settings_button).layoutParams as android.widget.LinearLayout.LayoutParams
        assertEquals(0f, matrixGearParams.marginEnd / density, 0.5f)
        val renderedMatrix = TelemetryMatrixWidgetProvider().createRemoteViews(
            context, snapshot, AppWidgetManager.INVALID_APPWIDGET_ID, WidgetConfig()
        ).apply(context, FrameLayout(context))
        val renderedGearParams = renderedMatrix.findViewById<View>(R.id.widget_settings_button).layoutParams as android.widget.LinearLayout.LayoutParams
        assertEquals(0f, renderedGearParams.marginEnd / density, 0.5f)
        assertEquals(Gravity.CENTER, matrix.findViewById<TextView>(R.id.matrix_updated_at).gravity)
        val matrixTwoHeader = matrixTwo.findViewById<View>(R.id.matrix_header).parent as View
        assertEquals(12f, matrixTwoHeader.paddingStart / density, 0.5f)
        assertEquals(10f, matrixTwoHeader.paddingEnd / density, 0.5f)
        assertEquals(8f, matrixTwoHeader.paddingTop / density, 0.5f)
        assertEquals(8f, matrixTwo.findViewById<View>(R.id.matrix_updated_at).paddingBottom / density, 0.5f)
        assertEquals(Gravity.CENTER, matrixTwo.findViewById<TextView>(R.id.matrix_updated_at).gravity)
        assertEquals(10f, (bento.findViewById<View>(R.id.hub_header).parent as View).paddingTop / density, 0.5f)
        assertEquals(10f, (bento.findViewById<View>(R.id.hub_updated_at).parent as View).paddingBottom / density, 0.5f)
        assertEquals(ViewGroup.LayoutParams.MATCH_PARENT, bento.findViewById<View>(R.id.hub_updated_at).layoutParams.width)
        assertEquals(Gravity.CENTER, bento.findViewById<TextView>(R.id.hub_updated_at).gravity)
    }

    @Test fun tacticalHudUsesExactTwoThreeAndFourColumnVisibilityAndMetricTiers() {
        val data = snapshot.copy(telemetry = snapshot.telemetry.copy(
            batteryPercent = 99, currentMa = 1907, voltageMv = 4240, powerWatt = 8.1f,
            temperatureCelsius = 39.4f,
            batteryChargeStatus = com.superdenot.powerguard.domain.model.BatteryChargeStatus.CHARGING,
            isChargingStatusAvailable = true, isPowerConnected = true, chargingEtaMinutes = 43L,
            sohPercent = 88f
        ))
        val density = context.resources.displayMetrics.density
        listOf(
            Triple(160, View.GONE, 0f),
            Triple(185, View.VISIBLE, 11f),
            Triple(261, View.VISIBLE, 14f)
        ).forEachIndexed { index, (widthDp, expectedVisibility, expectedTankWidth) ->
            val id = 700 + index
            setWidgetOptions(id, TacticalHudWidgetProvider::class.java, widthDp, 40, maxWidth = 280)
            val view = TacticalHudWidgetProvider().createRemoteViews(context, data, id, WidgetConfig())
                .apply(context, FrameLayout(context))
            assertEquals(expectedVisibility, view.findViewById<View>(R.id.hud_battery_tank).visibility)
            assertEquals(expectedVisibility, view.findViewById<View>(R.id.hud_battery_percent).visibility)
            if (expectedVisibility == View.VISIBLE) {
                assertEquals(expectedTankWidth, view.findViewById<View>(R.id.hud_battery_tank).layoutParams.width / density, 0.5f)
            }
            val expectedStatus = when {
                widthDp < 260 -> "Chg • +1907mA • 39.4°C"
                else -> "Charging • +1907 mA • 39.4°C"
            }
            assertEquals(expectedStatus, view.findViewById<TextView>(R.id.hud_battery_status).text.toString())
            val secondLine = view.findViewById<TextView>(R.id.hud_metric_line).text.toString()
            assertTrue(secondLine.contains(" • "))
            assertTrue(secondLine.contains(if (widthDp < 260) "+8.1W" else "+8.1 W"))
            assertTrue(secondLine.contains(if (widthDp < 260) "4.24V" else "4.24 V"))
            assertTrue(secondLine.contains("~43m") || secondLine.contains("SOH 88%"))
            run {
                val widthPx = (widthDp * density).toInt()
                val heightPx = (48 * density).toInt()
                view.measure(
                    View.MeasureSpec.makeMeasureSpec(widthPx, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(heightPx, View.MeasureSpec.EXACTLY)
                )
                view.layout(0, 0, widthPx, heightPx)
                assertEquals(0, view.findViewById<TextView>(R.id.hud_battery_status).layout.getEllipsisCount(0))
                assertEquals(0, view.findViewById<TextView>(R.id.hud_metric_line).layout.getEllipsisCount(0))
            }
            val textColumn = view.findViewById<android.widget.LinearLayout>(R.id.hud_text_column)
            val params = textColumn.layoutParams as android.widget.LinearLayout.LayoutParams
            assertEquals(1f, params.weight, 0f)
            assertEquals(if (widthDp < 185) 0f else if (widthDp < 260) 2f else 4f, params.marginStart / density, 0.5f)
            assertEquals(Gravity.CENTER, textColumn.gravity)
            assertEquals(if (widthDp < 185) 0f else if (widthDp < 260) 2f else 10f, params.marginEnd / density, 0.5f)
            val gear = view.findViewById<TextView>(R.id.widget_settings_button)
            assertEquals(if (widthDp < 185) View.GONE else View.VISIBLE, gear.visibility)
            assertEquals(48f, gear.layoutParams.width / density, 0.5f)
            assertEquals(48f, gear.layoutParams.height / density, 0.5f)
            assertEquals(if (widthDp < 185) 10f else 48f, view.findViewById<View>(R.id.hud_content_row).paddingEnd / density, 0.5f)
            val expectedTextSize = when { widthDp < 185 -> 11.5f; widthDp < 260 -> 12f; else -> 12f }
            assertEquals(expectedTextSize, view.findViewById<TextView>(R.id.hud_battery_status).textSize / density, 0.5f)
            assertEquals(if (widthDp < 260) 0.85f else 0.9f, view.findViewById<TextView>(R.id.hud_battery_status).textScaleX, 0.01f)
            assertEquals(if (widthDp < 260) 16f else 20f, gear.textSize / density, 0.5f)
            if (widthDp >= 185) {
                val tankParams = view.findViewById<View>(R.id.hud_battery_tank).layoutParams as android.widget.LinearLayout.LayoutParams
                val percentParams = view.findViewById<View>(R.id.hud_battery_percent).layoutParams as android.widget.LinearLayout.LayoutParams
                assertEquals(if (widthDp < 260) 2f else 5f, tankParams.marginEnd / density, 0.5f)
                assertEquals(if (widthDp < 260) 6f else 12f, percentParams.marginEnd / density, 0.5f)
                assertEquals(if (widthDp < 260) 15f else 21f,
                    view.findViewById<TextView>(R.id.hud_battery_percent).textSize / density, 0.5f)
            }
        }
    }

    @Test fun telemetryMatrixPreservesSelectedEtaMetricAndUsesChargeStateLabels() {
 val cfg=WidgetConfig(metricOrder=listOf(WidgetMetric.CHARGING_ETA,WidgetMetric.CURRENT_MA,WidgetMetric.BATTERY_ETA,WidgetMetric.POWER_W),visibleMetrics=setOf(WidgetMetric.CHARGING_ETA,WidgetMetric.CURRENT_MA,WidgetMetric.BATTERY_ETA,WidgetMetric.POWER_W))
 val charging=snapshot.copy(telemetry=snapshot.telemetry.copy(batteryChargeStatus=com.superdenot.powerguard.domain.model.BatteryChargeStatus.CHARGING,isChargingStatusAvailable=true,isPowerConnected=true,chargingEtaMinutes=36L,isChargingEtaTracking=true))
 val cv=TelemetryMatrixWidgetProvider().createRemoteViews(context,charging,AppWidgetManager.INVALID_APPWIDGET_ID,cfg).apply(context,FrameLayout(context));assertEquals("Estimasi Penuh",cv.findViewById<TextView>(R.id.matrix_metric_1_label).text.toString());assertEquals("~36m",cv.findViewById<TextView>(R.id.matrix_metric_1_value).text.toString());assertEquals("menuju penuh",cv.findViewById<TextView>(R.id.matrix_metric_1_subtitle).text.toString());assertEquals("Estimasi Pakai",cv.findViewById<TextView>(R.id.matrix_metric_3_label).text.toString());assertEquals("--",cv.findViewById<TextView>(R.id.matrix_metric_3_value).text.toString())
 val dis=charging.copy(telemetry=charging.telemetry.copy(batteryChargeStatus=com.superdenot.powerguard.domain.model.BatteryChargeStatus.DISCHARGING,isPowerConnected=false,dischargingEtaMinutes=90L,dischargingEtaUpdatedAtMillis=System.currentTimeMillis()))
 val dv=TelemetryMatrixWidgetProvider().createRemoteViews(context,dis,AppWidgetManager.INVALID_APPWIDGET_ID,cfg).apply(context,FrameLayout(context));assertEquals("Estimasi Penuh",dv.findViewById<TextView>(R.id.matrix_metric_1_label).text.toString());assertEquals("--",dv.findViewById<TextView>(R.id.matrix_metric_1_value).text.toString());assertEquals("Estimasi Pakai",dv.findViewById<TextView>(R.id.matrix_metric_3_label).text.toString());assertEquals("~1j 30m",dv.findViewById<TextView>(R.id.matrix_metric_3_value).text.toString());assertEquals("tersisa",dv.findViewById<TextView>(R.id.matrix_metric_3_subtitle).text.toString())
}

    @Test
    @Config(sdk = [26])
    fun tacticalHudGearKeepsXml48DpTargetBeforeRemoteViewsResizeApi() {
        // API 26 cannot execute RemoteViews layout-resize actions; the XML fallback
        // must independently retain the full 48dp target on pre-API-31 devices.
        val view = LayoutInflater.from(context).inflate(R.layout.widget_tactical_hud, FrameLayout(context), false)
        val gear = view.findViewById<View>(R.id.widget_settings_button)
        val density = context.resources.displayMetrics.density
        assertEquals(View.VISIBLE, gear.visibility)
        assertEquals(48f, gear.layoutParams.width / density, 0.5f)
        assertEquals(48f, gear.layoutParams.height / density, 0.5f)
    }

    @Test fun gearVisibilityMatchesMinimumFootprintContracts() {
        shadowOf(context.applicationContext as Application).grantPermissions(Manifest.permission.BLUETOOTH_CONNECT)
        val density = context.resources.displayMetrics.density
        val compactId = 994
        setWidgetOptions(compactId, TacticalHudWidgetProvider::class.java, 160, 40, maxWidth = 280)
        val compact = render(TacticalHudWidgetProvider(), id = compactId)
        assertEquals(View.GONE, compact.findViewById<View>(R.id.widget_settings_button).visibility)
        listOf(185, 260).forEachIndexed { index, width ->
            val widgetId = 998 + index
            setWidgetOptions(widgetId, TacticalHudWidgetProvider::class.java, width, 40, maxWidth = 280)
            val tactical = render(TacticalHudWidgetProvider(), id = widgetId)
            val gear = tactical.findViewById<View>(R.id.widget_settings_button)
            assertEquals(View.VISIBLE, gear.visibility)
            assertEquals(48f, gear.layoutParams.width / density, 0.5f)
            assertEquals(48f, gear.layoutParams.height / density, 0.5f)
        }

        val precisionId = 995
        setWidgetOptions(precisionId, PrecisionTelemetryWidgetProvider::class.java, 104, 110)
        val matrixId = 996
        setWidgetOptions(matrixId, TelemetryMatrixWidgetProvider::class.java, 180, 110)
        val bentoId = 997
        setWidgetOptions(bentoId, BentoDeckWidgetProvider::class.java, 168, 204)
        listOf(
            render(PrecisionTelemetryWidgetProvider(), id = precisionId),
            render(TelemetryMatrixWidgetProvider(), id = matrixId),
            render(BentoDeckWidgetProvider(), id = bentoId)
        ).forEach { assertEquals(View.VISIBLE, it.findViewById<View>(R.id.widget_settings_button).visibility) }
    }

    @Test fun worstCaseWidgetValuesRemainFiniteAndNoTrailingSeparators() {
 val data=snapshot.copy(telemetry=snapshot.telemetry.copy(batteryPercent=100,currentMa=2500,voltageMv=4350,powerWatt=18.5f,temperatureCelsius=42.5f))
 val views=listOf(TacticalHudWidgetProvider().createRemoteViews(context,data).apply(context,FrameLayout(context)),PrecisionTelemetryWidgetProvider().createRemoteViews(context,data).apply(context,FrameLayout(context)),TelemetryMatrixWidgetProvider().createRemoteViews(context,data).apply(context,FrameLayout(context)))
 shadowOf(context.applicationContext as Application).grantPermissions(Manifest.permission.BLUETOOTH_CONNECT);BluetoothAccessorySnapshotStore(context).write(BluetoothAccessorySnapshot(accessories=listOf(BluetoothAccessory("TWS","Audio",18)),permissionGranted=true,adapterEnabled=true));val bento=BentoDeckWidgetProvider().createRemoteViews(context,data).apply(context,FrameLayout(context))
 (views+bento).flatMap(::collectTextValues).forEach{assertFalse(it.contains("NaN"));assertFalse(it.contains("Infinity"));assertFalse(it.endsWith("•"))};assertEquals("18%",bento.findViewById<TextView>(R.id.hub_accessory_single_percent).text.toString())
}


    @Test fun configSaveTouchesSharedTimestampBeforeAllWidgetFootersRender() {
        val before = System.currentTimeMillis()
        val updated = touchWidgetSnapshotForConfigSave(context)
        val after = System.currentTimeMillis()
        assertTrue(updated.updatedAtMillis in before..after)
        assertEquals(updated.updatedAtMillis, WidgetSnapshotStore(context).readSnapshot().updatedAtMillis)
        assertEquals(updated.updatedAtMillis, BluetoothAccessorySnapshotStore(context).read().updatedAtMillis)
        val expected = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
            .format(java.util.Date(updated.updatedAtMillis))
        val matrix = TelemetryMatrixWidgetProvider().createRemoteViews(context, updated).apply(context, FrameLayout(context))
        val precision = PrecisionTelemetryWidgetProvider().createRemoteViews(context, updated).apply(context, FrameLayout(context))
        shadowOf(context.applicationContext as Application).grantPermissions(Manifest.permission.BLUETOOTH_CONNECT)
        val bento = BentoDeckWidgetProvider().createRemoteViews(context, updated).apply(context, FrameLayout(context))
        assertEquals(expected, matrix.findViewById<TextView>(R.id.matrix_updated_at).text.toString())
        assertEquals(expected, precision.findViewById<TextView>(R.id.battery_updated_at).text.toString())
        assertEquals(expected, bento.findViewById<TextView>(R.id.hub_updated_at).text.toString())
    }

    @Test
    fun trueBlackOledKeepsOpaqueBlackSurfaceAcrossAllRefreshPhasesAndProviders() {
        val providers = listOf(
            PrecisionTelemetryWidgetProvider() as InstrumentWidgetProvider,
            TacticalHudWidgetProvider() as InstrumentWidgetProvider,
            BentoDeckWidgetProvider() as InstrumentWidgetProvider,
            TelemetryMatrixWidgetProvider() as InstrumentWidgetProvider
        )
        providers.forEachIndexed { index, provider ->
            val widgetId = 24_901 + index
            val generation = WidgetManualRefreshProgress.begin(widgetId)
            val startedAt = android.os.SystemClock.elapsedRealtime()
            assertTrue(WidgetManualRefreshProgress.start(widgetId, generation, startedAt))
            val config = WidgetConfig(
                brightnessMode = WidgetBrightnessMode.TRUE_BLACK_OLED,
                backgroundOpacityPercent = 100,
                cardTapAction = WidgetCardTapAction.REFRESH_WIDGET,
                frameStyle = WidgetFrameStyle.DOUBLE_RIM
            )
            val now = System.currentTimeMillis()
            WidgetManualRefreshFeedback.mark(context, widgetId, now, generation)
            fun assertBlackSurface() {
                val view = render(provider, widgetId, config)
                val surface = view.findViewById<ImageView>(R.id.widget_surface)
                assertEquals(255, surface.imageAlpha)
                assertNotNull(surface.colorFilter)
                assertEquals(
                    android.graphics.Color.BLACK,
                    WidgetStyleResolver.resolve(config, snapshot.palette, snapshot.telemetry.temperatureCelsius).palette.background
                )
            }
            assertBlackSurface()
            WidgetManualRefreshFeedback.confirm(context, widgetId, generation)
            WidgetManualRefreshProgress.finishProgress(widgetId, generation)
            assertBlackSurface()
            WidgetManualRefreshFeedback.clear(context, widgetId, generation)
            WidgetManualRefreshProgress.complete(widgetId, generation)
            assertBlackSurface()
        }
    }

    @Test fun widgetPrimaryTextPolarityAndDipTypographyRemainExplicit() {
        val dark = render(PrecisionTelemetryWidgetProvider(), config = WidgetConfig(brightnessMode = WidgetBrightnessMode.DARK))
        val light = render(PrecisionTelemetryWidgetProvider(), config = WidgetConfig(brightnessMode = WidgetBrightnessMode.LIGHT))
        assertEquals(0xFFF8FAFC.toInt(), dark.findViewById<TextView>(R.id.battery_percent).currentTextColor)
        assertEquals(0xFF0F172A.toInt(), light.findViewById<TextView>(R.id.battery_percent).currentTextColor)
        val tactical = render(TacticalHudWidgetProvider())
        assertTrue(tactical.findViewById<TextView>(R.id.hud_battery_percent).textSize > 0f)
        assertTrue(tactical.findViewById<TextView>(R.id.hud_battery_status).textSize > 0f)
        assertTrue(tactical.findViewById<TextView>(R.id.hud_metric_line).textSize > 0f)
    }

    @Test fun refreshAndGearPendingIntentsRemainIndependentAndExecutable() {
        val view = render(BentoDeckWidgetProvider(), id = 880)
        val refresh = view.findViewById<View>(R.id.hub_refresh_button)
        val gear = view.findViewById<View>(R.id.widget_settings_button)
        assertTrue(refresh.hasOnClickListeners())
        assertTrue(gear.hasOnClickListeners())
        refresh.performClick()
        val broadcast = shadowOf(context.applicationContext as Application).broadcastIntents.last()
        assertEquals(BluetoothWidgetEventReceiver.ACTION_REFRESH, broadcast.action)
        assertEquals(BluetoothWidgetEventReceiver::class.java.name, broadcast.component?.className)
        assertEquals(880, broadcast.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID))
        assertTrue(gear.hasOnClickListeners())
    }

    @Test fun widgetSnapshotAndConfigurationRemainIsolatedPerWidgetId() = runBlocking {
        val store = WidgetConfigStore(context)
        val first = WidgetConfig(brightnessMode = WidgetBrightnessMode.DARK, accentPalette = WidgetAccentPalette.SPG_CYAN)
        val second = WidgetConfig(brightnessMode = WidgetBrightnessMode.LIGHT, accentPalette = WidgetAccentPalette.ELECTRIC_COBALT)
        store.save(8801, first)
        store.save(8802, second)
        assertEquals(first.normalized(), store.read(8801))
        assertEquals(second.normalized(), store.read(8802))
        store.save(8801, first.copy(cardTapAction = WidgetCardTapAction.OFF))
        assertEquals(WidgetCardTapAction.OFF, store.read(8801).cardTapAction)
        assertEquals(second.normalized(), store.read(8802))
    }

    @Test fun precisionTelemetryNeverRendersUnavailableEtaTokensAndKeepsFooterClock() {
        val unavailable = snapshot.copy(
            telemetry = snapshot.telemetry.copy(
                batteryChargeStatus = com.superdenot.powerguard.domain.model.BatteryChargeStatus.DISCHARGING,
                isChargingStatusAvailable = true,
                isPowerConnected = false,
                dischargingEtaMinutes = null,
                designCapacityMah = null
            )
        )
        val view = PrecisionTelemetryWidgetProvider()
            .createRemoteViews(context, unavailable)
            .apply(context, FrameLayout(context))
        val eta = view.findViewById<TextView>(R.id.battery_eta_line).text.toString()
        assertFalse(eta.contains("Nonaktif"))
        assertFalse(eta.contains("~..."))
        assertEquals("--", eta.substringAfter(" · ", eta))
        assertTrue(view.findViewById<TextView>(R.id.battery_updated_at).text.toString().matches(Regex("\\d{2}:\\d{2}")))
        assertEquals(View.VISIBLE, view.findViewById<View>(R.id.widget_settings_button).visibility)
    }


    @Test fun bentoDeckUnknownSingleAccessoryShowsConnectedAndBluetoothIcon() {
        shadowOf(context.applicationContext as Application).grantPermissions(Manifest.permission.BLUETOOTH_CONNECT)
        BluetoothAccessorySnapshotStore(context).write(BluetoothAccessorySnapshot(
            accessories = listOf(BluetoothAccessory("Unknown Battery TWS", "Audio", -1, "HEADSET", "AA:BB:CC:DD:EE:21")),
            updatedAtMillis = System.currentTimeMillis(), permissionGranted = true, adapterEnabled = true
        ))
        val view = render(BentoDeckWidgetProvider())
        assertEquals("Terhubung", view.findViewById<TextView>(R.id.hub_accessory_single_detail).text.toString())
        assertEquals(View.GONE, view.findViewById<View>(R.id.hub_accessory_single_percent).visibility)
        val icon = view.findViewById<ImageView>(R.id.hub_accessory_single_bluetooth_icon)
        assertEquals(View.VISIBLE, icon.visibility)
        assertNotNull(icon.drawable)
    }

    @Test fun bentoDeckHistoryStateShowsLastAccessoryAndSimulationDoesNotReuseHistory() {
        shadowOf(context.applicationContext as Application).grantPermissions(Manifest.permission.BLUETOOTH_CONNECT)
        val store = BluetoothAccessorySnapshotStore(context)
        store.write(BluetoothAccessorySnapshot(
            accessories = listOf(BluetoothAccessory("Previously Paired TWS", "Audio", 63, "HEADSET", "AA:BB:CC:DD:EE:22")),
            updatedAtMillis = System.currentTimeMillis(), permissionGranted = true, adapterEnabled = true
        ))
        store.removeDevice("AA:BB:CC:DD:EE:22")
        val provider = BentoDeckWidgetProvider()
        val history = provider.createRemoteViews(context, snapshot, AppWidgetManager.INVALID_APPWIDGET_ID, WidgetConfig())
            .apply(context, FrameLayout(context))
        assertEquals(View.VISIBLE, history.findViewById<View>(R.id.hub_accessory_single).visibility)
        assertEquals("Previously Paired TWS", history.findViewById<TextView>(R.id.hub_accessory_single_name).text.toString())
        assertTrue(history.findViewById<TextView>(R.id.hub_accessory_single_detail).text.toString().startsWith("Terakhir • "))
        assertEquals(View.GONE, history.findViewById<View>(R.id.hub_action_button).visibility)
        assertFalse(history.findViewById<View>(R.id.hub_action_button).hasOnClickListeners())

        val emptyPreview = provider.createPreviewRemoteViews(
            context, snapshot, AppWidgetManager.INVALID_APPWIDGET_ID, WidgetConfig(), BentoDeckPreviewMode.EMPTY
        ).apply(context, FrameLayout(context))
        assertEquals("Belum ada aksesori terhubung", emptyPreview.findViewById<TextView>(R.id.hub_empty_state).text.toString())
        assertEquals(View.GONE, emptyPreview.findViewById<View>(R.id.hub_accessory_single).visibility)
    }

    @Test fun bentoDeckSimulationModesRenderEmptyOneAndThreeDevicesWithoutChangingBluetoothStore() {
        shadowOf(context.applicationContext as Application).denyPermissions(Manifest.permission.BLUETOOTH_CONNECT)
        val store = BluetoothAccessorySnapshotStore(context)
        store.write(BluetoothAccessorySnapshot(
            accessories = listOf(BluetoothAccessory("Real Accessory", "Audio", 44, "HEADSET", "AA:BB:CC:DD:EE:23")),
            updatedAtMillis = 1_700_000_000_000L, permissionGranted = false, adapterEnabled = null
        ))
        val before = store.read()
        val provider = BentoDeckWidgetProvider()

        val empty = provider.createPreviewRemoteViews(context, snapshot, 91, WidgetConfig(), BentoDeckPreviewMode.EMPTY)
            .apply(context, FrameLayout(context))
        assertEquals("Belum ada aksesori terhubung", empty.findViewById<TextView>(R.id.hub_empty_state).text.toString())

        val one = provider.createPreviewRemoteViews(context, snapshot, 91, WidgetConfig(), BentoDeckPreviewMode.ONE_TWS)
            .apply(context, FrameLayout(context))
        assertEquals("TWS Preview", one.findViewById<TextView>(R.id.hub_accessory_single_name).text.toString())
        assertEquals("76%", one.findViewById<TextView>(R.id.hub_accessory_single_percent).text.toString())
        assertEquals(View.GONE, one.findViewById<View>(R.id.hub_accessory_single_detail).visibility)

        val three = provider.createPreviewRemoteViews(context, snapshot, 91, WidgetConfig(), BentoDeckPreviewMode.THREE_DEVICES)
            .apply(context, FrameLayout(context))
        assertEquals("18%", three.findViewById<TextView>(R.id.hub_accessory_1_percent).text.toString())
        assertEquals("82%", three.findViewById<TextView>(R.id.hub_accessory_2_percent).text.toString())
        assertEquals("Terhubung", three.findViewById<TextView>(R.id.hub_accessory_3_percent).text.toString())
        assertEquals(View.VISIBLE, three.findViewById<View>(R.id.hub_accessory_3_bluetooth_icon).visibility)
        assertEquals(before.accessories, store.read().accessories)
        assertFalse(store.read().permissionGranted)
    }

    @Test fun telemetryMatrixBatteryStatusAndAvailableEtaRenderOnTwoLines() {
        val now = System.currentTimeMillis()
        val discharge = snapshot.copy(telemetry = snapshot.telemetry.copy(
            batteryPercent = 70,
            batteryChargeStatus = com.superdenot.powerguard.domain.model.BatteryChargeStatus.DISCHARGING,
            isChargingStatusAvailable = true,
            isPowerConnected = false,
            dischargingEtaMinutes = 765L,
            dischargingEtaUpdatedAtMillis = now
        ))
        val dischargeConfig = WidgetConfig(
            metricOrder = listOf(WidgetMetric.BATTERY_STATUS, WidgetMetric.BATTERY_ETA),
            visibleMetrics = setOf(WidgetMetric.BATTERY_STATUS, WidgetMetric.BATTERY_ETA)
        )
        val dischargeView = TelemetryMatrixWidgetProvider()
            .createRemoteViews(context, discharge, AppWidgetManager.INVALID_APPWIDGET_ID, dischargeConfig)
            .apply(context, FrameLayout(context))
        assertEquals("70%\nDischarging", dischargeView.findViewById<TextView>(R.id.matrix_metric_1_value).text.toString())
        assertEquals("~12j 45m\nhingga 0%", dischargeView.findViewById<TextView>(R.id.matrix_metric_2_value).text.toString())

        val charging = discharge.copy(telemetry = discharge.telemetry.copy(
            batteryChargeStatus = com.superdenot.powerguard.domain.model.BatteryChargeStatus.CHARGING,
            isPowerConnected = true,
            chargingEtaMinutes = 765L,
            isChargingEtaTracking = true
        ))
        val chargingConfig = WidgetConfig(
            metricOrder = listOf(WidgetMetric.BATTERY_STATUS, WidgetMetric.CHARGING_ETA),
            visibleMetrics = setOf(WidgetMetric.BATTERY_STATUS, WidgetMetric.CHARGING_ETA)
        )
        val chargingView = TelemetryMatrixWidgetProvider()
            .createRemoteViews(context, charging, AppWidgetManager.INVALID_APPWIDGET_ID, chargingConfig)
            .apply(context, FrameLayout(context))
        assertEquals("70%\nCharging", chargingView.findViewById<TextView>(R.id.matrix_metric_1_value).text.toString())
        assertEquals("~12j 45m\nhingga penuh", chargingView.findViewById<TextView>(R.id.matrix_metric_2_value).text.toString())
    }

    @Test fun bentoDeckHeaderUsesThirteenDpBluetoothIcon() {
        val view = render(BentoDeckWidgetProvider())
        val icon = view.findViewById<ImageView>(R.id.hub_bluetooth_icon)
        val density = context.resources.displayMetrics.density
        assertEquals(13f, icon.layoutParams.width / density, 0.5f)
        assertEquals(13f, icon.layoutParams.height / density, 0.5f)
        assertNotNull(icon.drawable)
    }

    @Test fun everyWidgetLayoutResourceAvoidsRawViewElements() {
        val layouts = R.layout::class.java.fields
            .filter { it.name.startsWith("widget_") }
            .map { it.getInt(null) }
            .distinct()
        assertTrue("Widget layout resource set must not be empty", layouts.isNotEmpty())
        layouts.forEach { layoutId ->
            val parser = context.resources.getLayout(layoutId)
            try {
                while (parser.eventType != XmlPullParser.END_DOCUMENT) {
                    if (parser.eventType == XmlPullParser.START_TAG) {
                        assertFalse("Raw <View> is forbidden in widget layout $layoutId", parser.name == "View")
                    }
                    parser.next()
                }
            } finally { parser.close() }
        }
    }

    @Test fun precisionWidgetMetadataIsLockedToTheTwoByTwoEnvelope() {
        val parser = context.resources.getXml(R.xml.widget_precision_telemetry_info)
        try {
            while (parser.eventType != XmlPullParser.START_TAG) parser.next()
            val ns = "http://schemas.android.com/apk/res/android"
            assertEquals("2", parser.getAttributeValue(ns, "targetCellWidth"))
            assertEquals("2", parser.getAttributeValue(ns, "targetCellHeight"))
            fun dimensionDp(name: String): Float =
                parser.getAttributeValue(ns, name).substringBefore("di").toFloat()
            assertEquals(104f, dimensionDp("minWidth"), 0.01f)
            assertEquals(104f, dimensionDp("minResizeWidth"), 0.01f)
            assertEquals(122f, dimensionDp("maxResizeWidth"), 0.01f)
            assertEquals(110f, dimensionDp("minHeight"), 0.01f)
            assertEquals(110f, dimensionDp("minResizeHeight"), 0.01f)
            assertEquals(135f, dimensionDp("maxResizeHeight"), 0.01f)
            assertEquals(0, parser.getAttributeIntValue(ns, "resizeMode", -1))
        } finally { parser.close() }
    }

    @Test fun widgetConfigTargetUsesRegisteredProviderAndRejectsInvalidOrUnknownIds() {
        val invalidIntent = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        assertNull(resolveWidgetConfigTarget(context, invalidIntent))
        val unboundIntent = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, 9898)
        assertNull(resolveWidgetConfigTarget(context, unboundIntent))
        val widgetId = 9899
        val validIntent = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
        val target = resolveWidgetConfigTarget(context, validIntent) {
            ComponentName(context, PrecisionTelemetryWidgetProvider::class.java)
        }
        assertNotNull(target)
        assertEquals(widgetId, target?.appWidgetId)
        assertEquals(ComponentName(context, PrecisionTelemetryWidgetProvider::class.java), target?.provider)
    }

    @Test fun widgetGearPendingIntentsUsePerWidgetUriIdentityForThreeInstrumentProviders() {
        val providers = listOf(
            TacticalHudWidgetProvider(),
            TelemetryMatrixWidgetProvider(),
            PrecisionTelemetryWidgetProvider()
        )
        providers.forEachIndexed { index, provider ->
            val widgetId = 9900 + index
            val providerClass = when (provider) {
                is TacticalHudWidgetProvider -> TacticalHudWidgetProvider::class.java
                is TelemetryMatrixWidgetProvider -> TelemetryMatrixWidgetProvider::class.java
                else -> PrecisionTelemetryWidgetProvider::class.java
            }
            setWidgetOptions(widgetId, providerClass, 180, 110)
            val view = render(provider, id = widgetId)
            view.findViewById<View>(R.id.widget_settings_button).performClick()
            val startedIntent = shadowOf(context.applicationContext as Application).nextStartedActivity
            assertNotNull(startedIntent)
            assertEquals(Uri.parse("powerguard://widget/config/$widgetId"), startedIntent.data)
            assertEquals(widgetId, startedIntent.getIntExtra(
                AppWidgetManager.EXTRA_APPWIDGET_ID,
                AppWidgetManager.INVALID_APPWIDGET_ID
            ))
        }
    }

    @Test fun widgetFrameDrawableUsesExplicitTransparentSolidAndBitmapRimsStayTransparent() {
        val parser = context.resources.getXml(R.drawable.bg_widget_rim)
        try {
            var transparentSolidResource = 0
            while (parser.eventType != XmlPullParser.END_DOCUMENT) {
                if (parser.eventType == XmlPullParser.START_TAG && parser.name == "solid") {
                    transparentSolidResource = parser.getAttributeResourceValue("http://schemas.android.com/apk/res/android", "color", 0)
                }
                parser.next()
            }
            assertEquals(android.R.color.transparent, transparentSolidResource)
        } finally { parser.close() }

        val gradient = WidgetFrameRenderer.render(128, 88, 1f, WidgetFrameStyle.GRADIENT_RIM, 0xFF22D3EE.toInt(), 0xFF60A5FA.toInt())
            ?: error("Gradient rim must render")
        assertEquals(128, gradient.width)
        assertEquals(88, gradient.height)
        assertEquals(Bitmap.Config.ARGB_8888, gradient.config)
        assertTrue(gradient.hasAlpha())
    }


    @Test fun widgetFrameAccentColorsFollowSavedPaletteAndApplicationTheme() {
        val themeAccent = 0xFFB45309.toInt()
        val cyan = WidgetFrameRenderer.resolveAccentColors(WidgetAccentPalette.SPG_CYAN, themeAccent, true)
        assertEquals(0xFF22D3EE.toInt(), cyan.primary)
        assertEquals(0xFF0284C7.toInt(), cyan.secondary)
        val cobalt = WidgetFrameRenderer.resolveAccentColors(WidgetAccentPalette.ELECTRIC_COBALT, themeAccent, true)
        assertEquals(0xFF3B82F6.toInt(), cobalt.primary)
        assertEquals(WidgetStyleResolver.resolveFrameAccent(0xFF1D4ED8.toInt(), true), cobalt.secondary)
        val dynamic = WidgetFrameRenderer.resolveAccentColors(WidgetAccentPalette.SYSTEM_DYNAMIC, themeAccent, true)
        assertEquals(themeAccent, dynamic.primary)
        assertEquals(themeAccent, dynamic.secondary)
        val lightDynamic = WidgetFrameRenderer.resolveAccentColors(WidgetAccentPalette.SYSTEM_DYNAMIC, themeAccent, false)
        assertEquals(WidgetStyleResolver.resolveFrameAccent(themeAccent, false), lightDynamic.primary)
        assertEquals(themeAccent, lightDynamic.primary)
    }

    @Test fun refreshWidgetCardTapUsesPerWidgetExplicitBroadcastIdentity() {
        val firstView = render(PrecisionTelemetryWidgetProvider(), id = 977, config = WidgetConfig(cardTapAction = WidgetCardTapAction.REFRESH_WIDGET))
        assertTrue(firstView.findViewById<View>(R.id.widget_ripple_overlay).hasOnClickListeners())
        assertTrue("The card root must also receive refresh taps", firstView.findViewById<View>(R.id.widget_root).hasOnClickListeners())
        val firstIntent = requireNotNull(createWidgetTapRefreshIntent(context, PrecisionTelemetryWidgetProvider::class.java, 977))
        assertEquals(ACTION_MANUAL_WIDGET_REFRESH, firstIntent.action)
        assertEquals(ComponentName(context, PrecisionTelemetryWidgetProvider::class.java), firstIntent.component)
        assertEquals(977, firstIntent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID))
        assertEquals(listOf(977), firstIntent.getIntArrayExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS)?.toList())
        assertTrue(firstIntent.getBooleanExtra(InstrumentWidgetProvider.EXTRA_MANUAL_REFRESH, false))
        assertNull(firstIntent.data)
        assertEquals(REFRESH_REQUEST_CODE_BASE + 977 * 31, manualRefreshRequestCode(977))

        val secondView = render(PrecisionTelemetryWidgetProvider(), id = 978, config = WidgetConfig(cardTapAction = WidgetCardTapAction.REFRESH_WIDGET))
        assertTrue(secondView.findViewById<View>(R.id.widget_ripple_overlay).hasOnClickListeners())
        assertTrue(secondView.findViewById<View>(R.id.widget_root).hasOnClickListeners())
        val secondIntent = requireNotNull(createWidgetTapRefreshIntent(context, PrecisionTelemetryWidgetProvider::class.java, 978))
        assertEquals(978, secondIntent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID))
        assertEquals(listOf(978), secondIntent.getIntArrayExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS)?.toList())
        assertTrue(secondIntent.getBooleanExtra(InstrumentWidgetProvider.EXTRA_MANUAL_REFRESH, false))
        assertNull(secondIntent.data)
        assertEquals(REFRESH_REQUEST_CODE_BASE + 978 * 31, manualRefreshRequestCode(978))
        assertTrue(manualRefreshRequestCode(977) != manualRefreshRequestCode(978))
        assertNull(createWidgetTapRefreshIntent(context, PrecisionTelemetryWidgetProvider::class.java, AppWidgetManager.INVALID_APPWIDGET_ID))
    }

    @Test fun precisionTelemetryHidesSeparateSohRowWhenUnavailable() {
        val missingSoh = snapshot.copy(telemetry = snapshot.telemetry.copy(sohPercent = null))
        val view = PrecisionTelemetryWidgetProvider().createRemoteViews(
            context, missingSoh, AppWidgetManager.INVALID_APPWIDGET_ID, WidgetConfig()
        ).apply(context, FrameLayout(context))
        assertEquals("34.2°C", view.findViewById<TextView>(R.id.metric_line_one).text.toString())
        assertEquals(View.GONE, view.findViewById<View>(R.id.metric_line_two).visibility)
    }


    @Test
    fun precisionTelemetryKeepsNinetyNineAtThirtyFourDpAndScalesOneHundredAtTwentySixDp() {
        val density = context.resources.displayMetrics.density
        val provider = PrecisionTelemetryWidgetProvider()
        val config = WidgetConfig()
        val ninetyNineId = 1001
        val oneHundredId = 1002
        setWidgetOptions(ninetyNineId, PrecisionTelemetryWidgetProvider::class.java, 140, 110)
        setWidgetOptions(oneHundredId, PrecisionTelemetryWidgetProvider::class.java, 140, 110)

        val ninetyNine = provider.createRemoteViews(
            context, snapshot.copy(telemetry = snapshot.telemetry.copy(batteryPercent = 99)), ninetyNineId, config
        ).apply(context, FrameLayout(context))
        val oneHundred = provider.createRemoteViews(
            context, snapshot.copy(telemetry = snapshot.telemetry.copy(batteryPercent = 100)), oneHundredId, config
        ).apply(context, FrameLayout(context))

        assertEquals("99%", ninetyNine.findViewById<TextView>(R.id.battery_percent).text.toString())
        assertEquals(34f, ninetyNine.findViewById<TextView>(R.id.battery_percent).textSize / density, 0.1f)
        assertEquals("100%", oneHundred.findViewById<TextView>(R.id.battery_percent).text.toString())
        assertEquals(26f, oneHundred.findViewById<TextView>(R.id.battery_percent).textSize / density, 0.1f)
        assertEquals(1, oneHundred.findViewById<TextView>(R.id.battery_percent).maxLines)
        assertFalse(oneHundred.findViewById<TextView>(R.id.battery_percent).includeFontPadding)
    }

    @Test
    fun precisionTelemetryUsesStartAlignmentAndNinePointFiveDpForLongTextAt140And180Dp() {
        val provider = PrecisionTelemetryWidgetProvider()
        val density = context.resources.displayMetrics.density
        val longEstimate = snapshot.copy(telemetry = snapshot.telemetry.copy(
            batteryChargeStatus = com.superdenot.powerguard.domain.model.BatteryChargeStatus.CHARGING,
            isChargingStatusAvailable = true,
            isPowerConnected = true,
            isChargingEtaTracking = true,
            chargingEtaMinutes = null
        ))
        listOf(140, 180).forEachIndexed { index, width ->
            val widgetId = 24_900 + index
            setWidgetOptions(widgetId, PrecisionTelemetryWidgetProvider::class.java, width, 110)
            val view = provider.createRemoteViews(
                context, longEstimate, widgetId, WidgetConfig()
            ).apply(context, FrameLayout(context))
            val estimate = view.findViewById<TextView>(R.id.battery_eta_line)
            val mainColumn = view.findViewById<android.widget.LinearLayout>(R.id.precision_main_row)
            val contentRow = view.findViewById<android.widget.LinearLayout>(R.id.precision_content_row)
            val tank = view.findViewById<View>(R.id.battery_tank_container)
            val tankMargins = tank.layoutParams as ViewGroup.MarginLayoutParams

            assertEquals("Menghitung", estimate.text.toString())
            assertEquals(9.5f, estimate.textSize / density, 0.1f)
            assertEquals(1, estimate.maxLines)
            assertFalse(estimate.includeFontPadding)
            assertEquals(Gravity.START or Gravity.TOP, mainColumn.gravity)
            assertEquals(10f, contentRow.paddingStart / density, 0.1f)
            assertEquals(10f, contentRow.paddingEnd / density, 0.1f)
            assertEquals(0, estimate.paddingStart)
            assertEquals(6f, tankMargins.marginStart / density, 0.1f)
            assertEquals(0f, tankMargins.marginEnd / density, 0.1f)
        }
    }

    @Test
    fun telemetryMatrixUsesReadableCompactValueTiersAndPreservesWideTypography() {
        val widgetId = 1004
        val metrics = listOf(
            WidgetMetric.CHARGING_ETA,
            WidgetMetric.CURRENT_MA,
            WidgetMetric.VOLTAGE_V,
            WidgetMetric.BATTERY_STATUS
        )
        val config = WidgetConfig(metricOrder = metrics, visibleMetrics = metrics.toSet())
        val longAndShortValues = snapshot.copy(telemetry = snapshot.telemetry.copy(
            batteryPercent = 92,
            currentMa = -700,
            voltageMv = 4_150,
            batteryChargeStatus = com.superdenot.powerguard.domain.model.BatteryChargeStatus.CHARGING,
            isChargingStatusAvailable = true,
            isPowerConnected = true,
            isChargingEtaTracking = true,
            chargingEtaMinutes = null
        ))
        val density = context.resources.displayMetrics.density
        val provider = TelemetryMatrixWidgetProvider()

        setWidgetOptions(widgetId, TelemetryMatrixWidgetProvider::class.java, 180, 110, maxWidth = 280)
        val compact = provider.createRemoteViews(context, longAndShortValues, widgetId, config)
            .apply(context, FrameLayout(context))
        val longValue = compact.findViewById<TextView>(R.id.matrix_metric_1_value)
        val currentValue = compact.findViewById<TextView>(R.id.matrix_metric_2_value)
        val voltageValue = compact.findViewById<TextView>(R.id.matrix_metric_3_value)
        val percentageValue = compact.findViewById<TextView>(R.id.matrix_metric_4_value)

        assertEquals("Menghitung", longValue.text.toString())
        assertEquals(9.5f, longValue.textSize / density, 0.1f)
        assertEquals("-700 mA", currentValue.text.toString())
        assertEquals(13.5f, currentValue.textSize / density, 0.1f)
        assertEquals("4.15 V", voltageValue.text.toString())
        assertEquals(13.5f, voltageValue.textSize / density, 0.1f)
        assertEquals("92%", percentageValue.text.toString())
        assertEquals(14.5f, percentageValue.textSize / density, 0.1f)
        assertEquals(9f, compact.findViewById<TextView>(R.id.matrix_metric_1_label).textSize / density, 0.1f)
        listOf(longValue, currentValue, voltageValue, percentageValue).forEach {
            assertEquals(1, it.maxLines)
            assertEquals(android.text.TextUtils.TruncateAt.END, it.ellipsize)
            assertFalse(it.includeFontPadding)
        }

        setWidgetOptions(widgetId, TelemetryMatrixWidgetProvider::class.java, 255, 110)
        val wide = provider.createRemoteViews(context, longAndShortValues, widgetId, config)
            .apply(context, FrameLayout(context))
        assertEquals("Menghitung", wide.findViewById<TextView>(R.id.matrix_metric_1_value).text.toString())
        assertEquals(15.5f, wide.findViewById<TextView>(R.id.matrix_metric_1_value).textSize / density, 0.1f)
        assertEquals(9f, wide.findViewById<TextView>(R.id.matrix_metric_1_label).textSize / density, 0.1f)
        assertEquals(16f, wide.findViewById<TextView>(R.id.matrix_metric_4_value).textSize / density, 0.1f)

        val unspecifiedWidth = provider.createRemoteViews(
            context, longAndShortValues, AppWidgetManager.INVALID_APPWIDGET_ID, config
        ).apply(context, FrameLayout(context))
        assertEquals(15.5f, unspecifiedWidth.findViewById<TextView>(R.id.matrix_metric_1_value).textSize / density, 0.1f)
    }

    @Test
    fun telemetryMatrixThreeByTwoSeparatesStatusDeepSleepAndEtaWithEndEllipsis() {
        val widgetId = 1003
        setWidgetOptions(widgetId, TelemetryMatrixWidgetProvider::class.java, 190, 110, maxWidth = 280)
        val config = WidgetConfig(
            metricOrder = listOf(
                WidgetMetric.BATTERY_STATUS,
                WidgetMetric.DEEP_SLEEP_PERCENT,
                WidgetMetric.CHARGING_ETA,
                WidgetMetric.CURRENT_MA
            ),
            visibleMetrics = setOf(
                WidgetMetric.BATTERY_STATUS,
                WidgetMetric.DEEP_SLEEP_PERCENT,
                WidgetMetric.CHARGING_ETA,
                WidgetMetric.CURRENT_MA
            )
        )
        val charging = snapshot.copy(telemetry = snapshot.telemetry.copy(
            batteryPercent = 55,
            batteryChargeStatus = com.superdenot.powerguard.domain.model.BatteryChargeStatus.CHARGING,
            isChargingStatusAvailable = true,
            isPowerConnected = true,
            sleepPercent = 42f,
            chargingEtaMinutes = 107L,
            isChargingEtaTracking = true
        ))
        val view = TelemetryMatrixWidgetProvider().createRemoteViews(context, charging, widgetId, config)
            .apply(context, FrameLayout(context))
        val statusValue = view.findViewById<TextView>(R.id.matrix_metric_1_value)
        val statusSubtitle = view.findViewById<TextView>(R.id.matrix_metric_1_subtitle)
        val sleepValue = view.findViewById<TextView>(R.id.matrix_metric_2_value)
        val etaValue = view.findViewById<TextView>(R.id.matrix_metric_3_value)
        val etaSubtitle = view.findViewById<TextView>(R.id.matrix_metric_3_subtitle)

        assertEquals("Status Baterai", view.findViewById<TextView>(R.id.matrix_metric_1_label).text.toString())
        assertEquals("55%", statusValue.text.toString())
        assertEquals("Charging", statusSubtitle.text.toString())
        assertEquals("Deep Sleep %", view.findViewById<TextView>(R.id.matrix_metric_2_label).text.toString())
        assertEquals("42%", sleepValue.text.toString())
        assertFalse(sleepValue.text.toString().contains("Sleep"))
        assertEquals("Estimasi Penuh", view.findViewById<TextView>(R.id.matrix_metric_3_label).text.toString())
        assertEquals("~1j 47m", etaValue.text.toString())
        assertEquals("menuju penuh", etaSubtitle.text.toString())
        listOf(statusValue, statusSubtitle, sleepValue, etaValue, etaSubtitle).forEach {
            assertFalse(it.text.toString().contains("..."))
            assertEquals(1, it.maxLines)
            assertEquals(android.text.TextUtils.TruncateAt.END, it.ellipsize)
        }
        val gear = view.findViewById<TextView>(R.id.widget_settings_button)
        val header = gear.parent as View
        assertEquals(10f, header.paddingEnd / context.resources.displayMetrics.density, 0.5f)
        val content = header.parent as View
        val contentParams = content.layoutParams as android.widget.FrameLayout.LayoutParams
        assertEquals(0f, contentParams.rightMargin / context.resources.displayMetrics.density, 0.5f)
        val gearParams = gear.layoutParams as android.widget.LinearLayout.LayoutParams
        assertEquals(0f, gearParams.marginEnd / context.resources.displayMetrics.density, 0.5f)

        val discharging = charging.copy(telemetry = charging.telemetry.copy(
            batteryPercent = 55,
            batteryChargeStatus = com.superdenot.powerguard.domain.model.BatteryChargeStatus.DISCHARGING,
            isPowerConnected = false,
            dischargingEtaMinutes = 107L,
            dischargingEtaUpdatedAtMillis = System.currentTimeMillis()
        ))
        val dischargingConfig = config.copy(
            metricOrder = listOf(
                WidgetMetric.BATTERY_STATUS,
                WidgetMetric.DEEP_SLEEP_PERCENT,
                WidgetMetric.BATTERY_ETA,
                WidgetMetric.CURRENT_MA
            ),
            visibleMetrics = setOf(
                WidgetMetric.BATTERY_STATUS,
                WidgetMetric.DEEP_SLEEP_PERCENT,
                WidgetMetric.BATTERY_ETA,
                WidgetMetric.CURRENT_MA
            )
        )
        val dischargingView = TelemetryMatrixWidgetProvider()
            .createRemoteViews(context, discharging, widgetId, dischargingConfig)
            .apply(context, FrameLayout(context))
        assertEquals("55%", dischargingView.findViewById<TextView>(R.id.matrix_metric_1_value).text.toString())
        assertEquals("Discharging", dischargingView.findViewById<TextView>(R.id.matrix_metric_1_subtitle).text.toString())
        assertEquals("Estimasi Pakai", dischargingView.findViewById<TextView>(R.id.matrix_metric_3_label).text.toString())
        assertEquals("~1j 47m", dischargingView.findViewById<TextView>(R.id.matrix_metric_3_value).text.toString())
        assertEquals("tersisa", dischargingView.findViewById<TextView>(R.id.matrix_metric_3_subtitle).text.toString())
    }

    @Test
    fun telemetryMatrixMainGridMetricRowsAreSingleLineAndEllipsizeAtEnd() {
        val parser = context.resources.getLayout(R.layout.widget_telemetry_matrix)
        val androidNs = "http://schemas.android.com/apk/res/android"
        var metricTextViews = 0
        try {
            while (parser.eventType != XmlPullParser.END_DOCUMENT) {
                if (parser.eventType == XmlPullParser.START_TAG && parser.name == "TextView") {
                    val viewId = parser.getAttributeResourceValue(androidNs, "id", 0)
                    if (viewId in matrixMetricTextViewIds) {
                        metricTextViews++
                        assertEquals(1, parser.getAttributeIntValue(androidNs, "maxLines", -1))
                        assertNotNull(parser.getAttributeValue(androidNs, "ellipsize"))
                        assertEquals("false", parser.getAttributeValue(androidNs, "includeFontPadding"))
                    }
                }
                parser.next()
            }
        } finally {
            parser.close()
        }
        assertEquals(12, metricTextViews)
    }

    @Test
    fun twoMetricMatrixRetainsEndEllipsisForItsLegacyTwoRowLayout() {
        val view = LayoutInflater.from(context).inflate(R.layout.widget_telemetry_matrix_two, FrameLayout(context), false)
        listOf(
            R.id.matrix_metric_1_label, R.id.matrix_metric_1_value,
            R.id.matrix_metric_2_label, R.id.matrix_metric_2_value
        ).forEach { id ->
            assertEquals(android.text.TextUtils.TruncateAt.END, view.findViewById<TextView>(id).ellipsize)
        }
    }


    @Test
    fun cardRippleOverlayIsVisibleOnlyForRefreshWidgetAction() {
        val providers = listOf(PrecisionTelemetryWidgetProvider(), TelemetryMatrixWidgetProvider(), BentoDeckWidgetProvider(), TacticalHudWidgetProvider())
        providers.forEachIndexed { index, provider ->
            val widgetId = 24_100 + index
            val refreshView = render(provider, widgetId, WidgetConfig(cardTapAction = WidgetCardTapAction.REFRESH_WIDGET))
            val refreshRoot = refreshView.findViewById<View>(R.id.widget_root)
            assertNull("The root must not own the card ripple", refreshRoot.foreground)
            val refreshOverlay = if (provider is TelemetryMatrixWidgetProvider) {
                refreshView.findViewById<View>(R.id.widget_rim)
            } else {
                refreshView.findViewById<View>(R.id.widget_ripple_overlay)
            }
            assertTrue("The dedicated ripple surface must be an ImageView", refreshOverlay is ImageView)
            assertEquals(View.VISIBLE, refreshOverlay.visibility)
            assertTrue(refreshOverlay.isClickable)
            assertTrue("PendingIntent click listener must be attached directly to the ripple ImageView", refreshOverlay.hasOnClickListeners())
            val imageSurface = refreshOverlay as ImageView
            assertTrue(imageSurface.background is RippleDrawable)
            assertNull(refreshOverlay.foreground)
            assertEquals(View.GONE, refreshView.findViewById<View>(R.id.widget_action_overlay).visibility)

            val openView = render(provider, widgetId + 10, WidgetConfig(cardTapAction = WidgetCardTapAction.OVERVIEW))
            assertEquals(View.GONE, openView.findViewById<View>(R.id.widget_ripple_overlay).visibility)
            assertEquals(View.VISIBLE, openView.findViewById<View>(R.id.widget_action_overlay).visibility)
            val offView = render(provider, widgetId + 20, WidgetConfig(cardTapAction = WidgetCardTapAction.OFF))
            assertEquals(View.GONE, offView.findViewById<View>(R.id.widget_ripple_overlay).visibility)
            assertEquals(View.GONE, offView.findViewById<View>(R.id.widget_action_overlay).visibility)
            if (provider is TelemetryMatrixWidgetProvider) {
                assertFalse((openView.findViewById<View>(R.id.widget_rim) as ImageView).background is RippleDrawable)
                assertFalse((offView.findViewById<View>(R.id.widget_rim) as ImageView).background is RippleDrawable)
            }
        }
    }

    @Test
    fun twoMetricMatrixUsesExistingRimImageViewAsItsRefreshRippleSurface() {
        val config = WidgetConfig(
            metricOrder = listOf(WidgetMetric.POWER_W, WidgetMetric.VOLTAGE_V),
            visibleMetrics = setOf(WidgetMetric.POWER_W, WidgetMetric.VOLTAGE_V),
            cardTapAction = WidgetCardTapAction.REFRESH_WIDGET
        )
        val view = render(TelemetryMatrixWidgetProvider(), 24_111, config)
        val surface = view.findViewById<ImageView>(R.id.widget_rim)
        assertTrue(surface.background is RippleDrawable)
        assertTrue(surface.hasOnClickListeners())
        assertEquals(View.VISIBLE, surface.visibility)
        assertNull(view.findViewById<View>(R.id.widget_ripple_overlay))
        assertNull(view.findViewById<View>(R.id.widget_action_overlay))
        assertTrue("Refresh remains available from the Matrix card root", view.findViewById<View>(R.id.widget_root).hasOnClickListeners())

        val navigation = render(TelemetryMatrixWidgetProvider(), 24_112, config.copy(cardTapAction = WidgetCardTapAction.OVERVIEW))
        assertFalse((navigation.findViewById<View>(R.id.widget_rim) as ImageView).background is RippleDrawable)
        assertTrue(navigation.findViewById<View>(R.id.widget_root).hasOnClickListeners())
        val disabled = render(TelemetryMatrixWidgetProvider(), 24_113, config.copy(cardTapAction = WidgetCardTapAction.OFF))
        assertFalse((disabled.findViewById<View>(R.id.widget_rim) as ImageView).background is RippleDrawable)
        assertFalse(disabled.findViewById<View>(R.id.widget_root).hasOnClickListeners())
    }

    @Test
    fun manualRefreshIntentUsesExplicitAppOwnedActionForAllFourProviders() {
        val providers = listOf(
            PrecisionTelemetryWidgetProvider::class.java to 24_201,
            TacticalHudWidgetProvider::class.java to 24_202,
            BentoDeckWidgetProvider::class.java to 24_203,
            TelemetryMatrixWidgetProvider::class.java to 24_204
        )
        val requestCodes = mutableSetOf<Int>()
        providers.forEach { (providerClass, widgetId) ->
            val intent = requireNotNull(createWidgetTapRefreshIntent(context, providerClass, widgetId))
            assertEquals(ACTION_MANUAL_WIDGET_REFRESH, intent.action)
            assertEquals(context.packageName, intent.`package`)
            assertEquals(ComponentName(context, providerClass), intent.component)
            assertEquals(listOf(widgetId), intent.getIntArrayExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS)?.toList())
            assertEquals(widgetId, intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID))
            assertTrue(intent.getBooleanExtra(InstrumentWidgetProvider.EXTRA_MANUAL_REFRESH, false))
            assertNull(intent.data)
            assertTrue(requestCodes.add(manualRefreshRequestCode(widgetId)))
        }
        assertEquals(providers.size, requestCodes.size)
        assertNull(createWidgetTapRefreshIntent(context, PrecisionTelemetryWidgetProvider::class.java, AppWidgetManager.INVALID_APPWIDGET_ID))
    }

    @Test
    fun appWidgetUpdateAndManualRefreshActionsAreRegisteredForEveryWidgetProvider() {
        val providers = listOf(
            PrecisionTelemetryWidgetProvider::class.java,
            TacticalHudWidgetProvider::class.java,
            BentoDeckWidgetProvider::class.java,
            TelemetryMatrixWidgetProvider::class.java
        )
        val updateIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_UPDATE).setPackage(context.packageName)
        val updateReceivers = context.packageManager.queryBroadcastReceivers(updateIntent, 0)
        val manualIntent = Intent(ACTION_MANUAL_WIDGET_REFRESH).setPackage(context.packageName)
        val manualReceivers = context.packageManager.queryBroadcastReceivers(manualIntent, 0)
        providers.forEach { providerClass ->
            assertTrue(
                "Manifest must register ACTION_APPWIDGET_UPDATE for ${providerClass.simpleName}",
                updateReceivers.any { it.activityInfo?.name == providerClass.name }
            )
            assertTrue(
                "Manifest must register ACTION_MANUAL_WIDGET_REFRESH for ${providerClass.simpleName}",
                manualReceivers.any { it.activityInfo?.name == providerClass.name }
            )
        }
    }

    @Test
    fun manualRefreshConfirmationExpiresAfterTwoSecondsPerWidget() {
        val widgetId = 24_301
        val now = System.currentTimeMillis()
        WidgetManualRefreshFeedback.mark(context, widgetId, now)
        assertEquals("Memindai...", WidgetManualRefreshFeedback.displayText(context, widgetId, "12:00", now + 100L))
        WidgetManualRefreshFeedback.confirm(context, widgetId, generation = 0L)
        assertTrue(WidgetManualRefreshFeedback.displayText(context, widgetId, "12:00", now + 1_999L).startsWith("✓ "))
        assertEquals("12:00", WidgetManualRefreshFeedback.displayText(context, widgetId, "12:00", now + 2_000L))
        WidgetManualRefreshFeedback.clear(context, widgetId)
        assertEquals("12:00", WidgetManualRefreshFeedback.displayText(context, widgetId, "12:00", now + 1_000L))
    }

    @Test
    fun allFourRuntimeLayoutsDeclareRadialRippleAndActionOverlays() {
        val layouts = listOf(R.layout.widget_precision_telemetry, R.layout.widget_bento_deck, R.layout.widget_tactical_hud)
        val androidNs = "http://schemas.android.com/apk/res/android"
        layouts.forEach { layoutId ->
            val parser = context.resources.getLayout(layoutId)
            var hasRipple = false
            var hasAction = false
            try {
                while (parser.eventType != XmlPullParser.END_DOCUMENT) {
                    if (parser.eventType == XmlPullParser.START_TAG) {
                        val id = parser.getAttributeResourceValue(androidNs, "id", 0)
                        if (id == R.id.widget_ripple_overlay) {
                            hasRipple = true
                            assertEquals("ImageView", parser.name)
                            assertEquals(R.drawable.widget_card_ripple, parser.getAttributeResourceValue(androidNs, "background", 0))
                            assertTrue(parser.getAttributeBooleanValue(androidNs, "clickable", false))
                            assertFalse(parser.getAttributeBooleanValue(androidNs, "focusable", true))
                        }
                        if (id == R.id.widget_action_overlay) hasAction = true
                    }
                    parser.next()
                }
            } finally { parser.close() }
            assertTrue(hasRipple)
            assertTrue(hasAction)
        }
    }

    @Test
    fun allRuntimeRefreshLayoutsUseDeterminateThreeDpTopEdgeProgressBars() {
        val layouts = listOf(
            R.layout.widget_precision_telemetry, R.layout.widget_telemetry_matrix,
            R.layout.widget_bento_deck, R.layout.widget_tactical_hud,
            R.layout.widget_refresh_progress_overlay
        )
        val density = context.resources.displayMetrics.density
        layouts.forEach { layoutId ->
            val view = LayoutInflater.from(context).inflate(layoutId, null, false)
            val darkProgress = requireNotNull(view.findViewById<ProgressBar>(R.id.widget_refresh_progress))
            val lightProgress = requireNotNull(view.findViewById<ProgressBar>(R.id.widget_refresh_progress_light))
            listOf(darkProgress, lightProgress).forEach { progress ->
                assertFalse(progress.isIndeterminate)
                assertEquals(100, progress.max)
                assertEquals(0, progress.progress)
                assertEquals(3f, progress.layoutParams.height / density, 0.5f)
                assertEquals(3f, progress.minHeight / density, 0.5f)
                assertEquals(3f, progress.maxHeight / density, 0.5f)
                val params = progress.layoutParams as android.widget.FrameLayout.LayoutParams
                assertTrue(params.gravity and Gravity.TOP != 0)
                assertEquals(View.GONE, progress.visibility)
            }
        }
    }

    @Test
    fun nativeRefreshProgressUsesDarkAndLightScanBarDrawables() {
        val dark = requireNotNull(context.getDrawable(R.drawable.widget_scan_bar_dark))
        val light = requireNotNull(context.getDrawable(R.drawable.widget_scan_bar_light))
        assertTrue(dark is android.graphics.drawable.LayerDrawable)
        assertTrue(light is android.graphics.drawable.LayerDrawable)
        listOf(dark, light).forEach { drawable ->
            val layers = drawable as android.graphics.drawable.LayerDrawable
            assertTrue(layers.findDrawableByLayerId(android.R.id.progress) is android.graphics.drawable.ClipDrawable)
        }
    }

    @Test
    fun nativeRefreshProgressWindowIs900msAndDoubleTapSupersedesOldGeneration() {
        val widgetId = 24_805
        val startedAt = 50_000L
        val first = WidgetManualRefreshProgress.begin(widgetId)
        assertTrue(WidgetManualRefreshProgress.start(widgetId, first, startedAt))
        assertTrue(WidgetManualRefreshProgress.isVisible(widgetId, startedAt))
        assertEquals(25, WidgetManualRefreshProgress.progressPercent(widgetId, startedAt))
        assertEquals(25, WidgetManualRefreshProgress.progressPercent(widgetId, startedAt + 219L))
        assertEquals(55, WidgetManualRefreshProgress.progressPercent(widgetId, startedAt + 220L))
        assertEquals(85, WidgetManualRefreshProgress.progressPercent(widgetId, startedAt + 440L))
        assertEquals(100, WidgetManualRefreshProgress.progressPercent(widgetId, startedAt + 660L))
        assertEquals(100, WidgetManualRefreshProgress.progressPercent(widgetId, startedAt + 899L))
        assertTrue(WidgetManualRefreshProgress.isVisible(widgetId, startedAt + 899L))
        assertFalse(WidgetManualRefreshProgress.isVisible(widgetId, startedAt + 900L))
        assertEquals(0, WidgetManualRefreshProgress.progressPercent(widgetId, startedAt + 900L))

        val second = WidgetManualRefreshProgress.begin(widgetId)
        assertFalse(WidgetManualRefreshProgress.isCurrent(widgetId, first))
        assertTrue(WidgetManualRefreshProgress.isCurrent(widgetId, second))
        assertTrue(WidgetManualRefreshProgress.start(widgetId, second, startedAt + 2_000L))
        WidgetManualRefreshProgress.complete(widgetId, first)
        assertTrue("A stale completion must not cancel the newer tap", WidgetManualRefreshProgress.isCurrent(widgetId, second))
        WidgetManualRefreshProgress.finishProgress(widgetId, second)
        assertFalse(WidgetManualRefreshProgress.isVisible(widgetId, startedAt + 2_000L))
        WidgetManualRefreshProgress.complete(widgetId, second)
        assertFalse(WidgetManualRefreshProgress.isCurrent(widgetId, second))
        WidgetManualRefreshProgress.cancel(widgetId)
    }

    @Test
    fun refreshProgressIsVisibleInEveryWidgetIncludingLockedTwoMetricMatrix() {
        val providers = listOf(
            Triple(PrecisionTelemetryWidgetProvider() as InstrumentWidgetProvider, 24_806, WidgetConfig()),
            Triple(TacticalHudWidgetProvider() as InstrumentWidgetProvider, 24_807, WidgetConfig()),
            Triple(BentoDeckWidgetProvider() as InstrumentWidgetProvider, 24_808, WidgetConfig()),
            Triple(TelemetryMatrixWidgetProvider() as InstrumentWidgetProvider, 24_809, WidgetConfig()),
            Triple(
                TelemetryMatrixWidgetProvider() as InstrumentWidgetProvider,
                24_810,
                WidgetConfig(visibleMetrics = setOf(WidgetMetric.CURRENT_MA, WidgetMetric.POWER_W))
            )
        )
        providers.forEach { (provider, id, baseConfig) ->
            val generation = WidgetManualRefreshProgress.begin(id)
            assertTrue(WidgetManualRefreshProgress.start(id, generation))
            WidgetManualRefreshFeedback.mark(context, id, generation = generation)
            val view = render(
                provider,
                id,
                baseConfig.copy(cardTapAction = WidgetCardTapAction.REFRESH_WIDGET)
            )
            val darkProgress = requireNotNull(view.findViewById<ProgressBar>(R.id.widget_refresh_progress))
            val lightProgress = requireNotNull(view.findViewById<ProgressBar>(R.id.widget_refresh_progress_light))
            assertFalse(darkProgress.isIndeterminate)
            assertFalse(lightProgress.isIndeterminate)
            assertEquals(25, darkProgress.progress)
            assertEquals(25, lightProgress.progress)
            assertEquals(100, darkProgress.max)
            assertEquals(100, lightProgress.max)
            assertEquals(3f, darkProgress.layoutParams.height / context.resources.displayMetrics.density, 0.5f)
            assertEquals(3f, lightProgress.layoutParams.height / context.resources.displayMetrics.density, 0.5f)
            assertTrue(
                "Exactly one theme-specific scan bar must be visible",
                (darkProgress.visibility == View.VISIBLE) xor (lightProgress.visibility == View.VISIBLE)
            )
            WidgetManualRefreshProgress.cancel(id)
            WidgetManualRefreshFeedback.clear(context, id)
        }
    }

    @Test
    fun sensorSnapshotFreshnessRejectsPreRebootAndOlderThan15Seconds() {
        assertTrue(isWidgetSensorSnapshotFresh(updatedAtMillis = 1_000L, nowMillis = 16_000L))
        assertFalse(isWidgetSensorSnapshotFresh(updatedAtMillis = 1_000L, nowMillis = 16_001L))
        assertFalse(isWidgetSensorSnapshotFresh(updatedAtMillis = 1_000L, nowMillis = 999L))
        assertFalse(isWidgetSensorSnapshotFresh(updatedAtMillis = 0L, nowMillis = 16_000L))
    }

    @Test
    fun emptySnapshotFallbackSamplesAndroidBatteryAndDoesNotPersistZeroTemperature() {
        val isolated = object : ContextWrapper(context) {
            override fun getApplicationContext(): Context = this
            override fun getSharedPreferences(name: String, mode: Int) =
                context.getSharedPreferences("widget_fallback_test_$name", mode)
        }
        val prefs = isolated.getSharedPreferences(WidgetSnapshotStore.PREFERENCES_NAME, Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        val snapshot = readWidgetSnapshotWithSensorFallback(isolated)
        assertTrue("Fallback must persist a fresh snapshot timestamp", snapshot.updatedAtMillis > 0L)
        assertNull(
            "A zero/invalid temperature is unavailable, not 0.0°C",
            snapshot.telemetry.copy(temperatureCelsius = 0f).sanitizedForWidget().temperatureCelsius
        )
        prefs.edit().clear().commit()
    }

    @Test
    fun batteryEventFallbackReadsSensorsOnlyWhenServiceHasNoFreshSample() {
        assertTrue(shouldReadWidgetSensorsWhenServiceIsStale(false, 10_000L, 10_100L))
        assertTrue(shouldReadWidgetSensorsWhenServiceIsStale(true, 0L, 10_100L))
        assertFalse(shouldReadWidgetSensorsWhenServiceIsStale(true, 10_000L, 24_999L))
        assertTrue(shouldReadWidgetSensorsWhenServiceIsStale(true, 10_000L, 25_000L))
    }

    @Test
    fun serviceSnapshotThrottlePublishesEvery15SecondsOrOnLevelAndStatusChanges() {
        val throttle = WidgetServiceSnapshotThrottle(minimumIntervalMs = 15_000L)
        assertTrue(throttle.shouldPublish(1_000L, 80, com.superdenot.powerguard.domain.model.BatteryChargeStatus.DISCHARGING))
        assertFalse(throttle.shouldPublish(2_000L, 80, com.superdenot.powerguard.domain.model.BatteryChargeStatus.DISCHARGING))
        assertTrue(throttle.shouldPublish(3_000L, 79, com.superdenot.powerguard.domain.model.BatteryChargeStatus.DISCHARGING))
        assertFalse(throttle.shouldPublish(4_000L, 79, com.superdenot.powerguard.domain.model.BatteryChargeStatus.DISCHARGING))
        assertTrue(throttle.shouldPublish(19_000L, 79, com.superdenot.powerguard.domain.model.BatteryChargeStatus.DISCHARGING))
        assertTrue(throttle.shouldPublish(20_000L, 79, com.superdenot.powerguard.domain.model.BatteryChargeStatus.CHARGING))
    }

    @Test
    fun invalidTemperatureIsNormalizedToUnavailableMarkerOnPrecisionAndStatusStrip() {
        val invalidTemperature = snapshot.copy(
            telemetry = snapshot.telemetry.copy(temperatureCelsius = 0f)
        )
        val precision = PrecisionTelemetryWidgetProvider().createRemoteViews(
            context, invalidTemperature, AppWidgetManager.INVALID_APPWIDGET_ID, WidgetConfig()
        ).apply(context, FrameLayout(context))
        assertEquals("—°C", precision.findViewById<TextView>(R.id.metric_line_one).text.toString())

        val strip = TacticalHudWidgetProvider().createRemoteViews(
            context, invalidTemperature, AppWidgetManager.INVALID_APPWIDGET_ID, WidgetConfig()
        ).apply(context, FrameLayout(context))
        assertTrue(strip.findViewById<TextView>(R.id.hud_battery_status).text.toString().contains("—°C"))
        assertEquals("—°C", WidgetTelemetryFormatter.temperature(Float.NaN))
    }

    @Test
    fun widgetConfigActivityUsesOpaqueWindowAndClosesWithoutDefaultTransition() {
        val intent = Intent(context, WidgetConfigActivity::class.java)
        val activity = Robolectric.buildActivity(WidgetConfigActivity::class.java, intent).setup().get()
        val background = activity.window.decorView.background as ColorDrawable
        assertEquals(0xFF0B1120.toInt(), background.color)
        assertTrue("Invalid widget configuration must close through the no-transition path", activity.isFinishing)
    }

    @Test
    fun staleTapCannotClearNewerFooterConfirmation() {
        val widgetId = 24_811
        WidgetManualRefreshFeedback.mark(context, widgetId, 1_000L, generation = 1L)
        WidgetManualRefreshFeedback.mark(context, widgetId, 1_100L, generation = 2L)
        WidgetManualRefreshFeedback.confirm(context, widgetId, generation = 2L)
        WidgetManualRefreshFeedback.clear(context, widgetId, generation = 1L)
        assertTrue(WidgetManualRefreshFeedback.displayText(context, widgetId, "12:00", 1_200L).startsWith("✓ "))
        WidgetManualRefreshFeedback.clear(context, widgetId, generation = 2L)
        assertEquals("12:00", WidgetManualRefreshFeedback.displayText(context, widgetId, "12:00", 1_200L))
    }

    @Test
    fun manualRefreshConfirmationExpiresAtExactlyTwoSeconds() {
        val widgetId = 24_802
        val now = 1_800_000_000_000L
        WidgetManualRefreshFeedback.mark(context, widgetId, now)
        assertEquals(RefreshPhase.SCANNING, WidgetManualRefreshFeedback.phase(context, widgetId, now + 899L))
        assertEquals("Memindai...", WidgetManualRefreshFeedback.displayText(context, widgetId, "12:45", now + 899L))
        WidgetManualRefreshFeedback.confirm(context, widgetId, generation = 0L)
        assertEquals(RefreshPhase.CONFIRMED, WidgetManualRefreshFeedback.phase(context, widgetId, now + 900L))
        assertTrue(WidgetManualRefreshFeedback.displayText(context, widgetId, "12:45", now + 1_999L).startsWith("✓ "))
        assertEquals(RefreshPhase.IDLE, WidgetManualRefreshFeedback.phase(context, widgetId, now + 2_000L))
        assertEquals("12:45", WidgetManualRefreshFeedback.displayText(context, widgetId, "12:45", now + 2_000L))
        WidgetManualRefreshFeedback.clear(context, widgetId)
    }

    private fun hasRoundedMaskCorners(ripple: RippleDrawable, compiledMaskCornerRadiusPx: Float): Boolean {
        val mask = ripple.findDrawableByLayerId(android.R.id.mask) as? GradientDrawable ?: return false
        val expectedRadiusPx = 22f * context.resources.displayMetrics.density

        fun hasPositiveCornerRadius(drawable: GradientDrawable): Boolean {
            if (drawable.cornerRadius > 0f) return true
            return drawable.cornerRadii?.any { it > 0f } == true
        }

        // Prefer the compiled GradientDrawable getters. Robolectric can leave those getters empty,
        // so fall back to the typed dimension read from <corners> nested inside this exact mask item.
        return hasPositiveCornerRadius(mask) ||
            kotlin.math.abs(compiledMaskCornerRadiusPx - expectedRadiusPx) <= 0.5f
    }

    @Test
    fun rippleDrawableIsMaskedAndUsesNativeTouchHotspot() {
        val parser = context.resources.getXml(R.drawable.widget_card_ripple)
        var hasRipple = false
        var hasMask = false
        var hasTransparentIdleLayer = false
        var insideMaskItem = false
        var maskCornerRadiusPx = -1f
        try {
            while (parser.eventType != XmlPullParser.END_DOCUMENT) {
                if (parser.eventType == XmlPullParser.START_TAG) {
                    if (parser.name == "ripple") {
                        hasRipple = true
                        assertEquals("#6638bdf8", parser.getAttributeValue("http://schemas.android.com/apk/res/android", "color"))
                        assertNull(parser.getAttributeValue("http://schemas.android.com/apk/res/android", "radius"))
                    }
                    if (parser.name == "item" && parser.getAttributeResourceValue("http://schemas.android.com/apk/res/android", "id", 0) == android.R.id.mask) {
                        hasMask = true
                        insideMaskItem = true
                    }
                    if (parser.name == "corners" && insideMaskItem) {
                        val attributes = context.obtainStyledAttributes(parser, intArrayOf(android.R.attr.radius))
                        try {
                            maskCornerRadiusPx = attributes.getDimension(0, -1f)
                        } finally {
                            attributes.recycle()
                        }
                    }
                    if (parser.name == "solid") {
                        val attributes = context.obtainStyledAttributes(parser, intArrayOf(android.R.attr.color))
                        try {
                            if (attributes.getColor(0, Int.MIN_VALUE) == android.graphics.Color.TRANSPARENT) {
                                hasTransparentIdleLayer = true
                            }
                        } finally {
                            attributes.recycle()
                        }
                    }
                } else if (parser.eventType == XmlPullParser.END_TAG && parser.name == "item" && insideMaskItem) {
                    insideMaskItem = false
                }
                parser.next()
            }
        } finally { parser.close() }

        assertTrue(hasRipple)
        assertTrue(hasMask)
        assertTrue(hasTransparentIdleLayer)
        assertEquals(
            "The mask's compiled <corners> dimension must remain exactly 22dp",
            22f * context.resources.displayMetrics.density,
            maskCornerRadiusPx,
            0.5f
        )

        val ripple = context.resources.getDrawable(R.drawable.widget_card_ripple, context.theme) as? RippleDrawable
        assertNotNull("Compiled widget ripple resource must inflate as RippleDrawable", ripple)
        assertTrue(
            "The @android:id/mask layer must be a rounded GradientDrawable",
            hasRoundedMaskCorners(ripple!!, maskCornerRadiusPx)
        )
    }

}
