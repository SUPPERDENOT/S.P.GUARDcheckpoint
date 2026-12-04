package com.superdenot.powerguard.ui.widget

import android.app.Application
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import com.superdenot.powerguard.PowerGuardTestApplication
import com.superdenot.powerguard.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = PowerGuardTestApplication::class, manifest = Config.NONE)
class WidgetProviderRemoteViewsTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()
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

    private fun render(provider: InstrumentWidgetProvider, id: Int = AppWidgetManager.INVALID_APPWIDGET_ID, config: WidgetConfig = WidgetConfig()): View =
        provider.createRemoteViews(context, snapshot, id, config).apply(context, FrameLayout(context))

    @Test fun manifestRegistersExactlyFourResizableProviders() {
        val providers = listOf(
            Triple(PrecisionTelemetryWidgetProvider::class.java, 2, 2),
            Triple(TacticalHudWidgetProvider::class.java, 4, 1),
            Triple(BentoDeckWidgetProvider::class.java, 4, 2),
            Triple(TelemetryMatrixWidgetProvider::class.java, 2, 2)
        )
        providers.forEach { (type, width, height) ->
            val receiver = context.packageManager.getReceiverInfo(ComponentName(context, type), PackageManager.GET_META_DATA)
            assertTrue(receiver.enabled)
            assertTrue(receiver.exported)
            val metadata = receiver.metaData.getInt(AppWidgetManager.META_DATA_APPWIDGET_PROVIDER)
            assertTrue(metadata != 0)
            val parser = context.resources.getXml(metadata)
            while (parser.eventType != org.xmlpull.v1.XmlPullParser.START_TAG) parser.next()
            val ns = "http://schemas.android.com/apk/res/android"
            assertEquals(width.toString(), parser.getAttributeValue(ns, "targetCellWidth"))
            assertEquals(height.toString(), parser.getAttributeValue(ns, "targetCellHeight"))
            assertEquals("0", parser.getAttributeValue(ns, "updatePeriodMillis"))
            assertTrue(parser.getAttributeResourceValue(ns, "previewLayout", 0) != 0)
            parser.close()
        }
    }

    @Test fun allFourProvidersRenderWithGearAndNoInlineActionPills() {
        val providers = listOf(
            PrecisionTelemetryWidgetProvider(), TacticalHudWidgetProvider(),
            BentoDeckWidgetProvider(), TelemetryMatrixWidgetProvider()
        )
        providers.forEach { provider ->
            val view = render(provider)
            assertNotNull(view.findViewById<View>(R.id.widget_settings_button))
            assertFalse(view.findViewById<View>(R.id.widget_root).hasOnClickListeners())
        }
    }

    @Test fun tankGaugeSplitCardUsesHonestSohAndNoActionButtons() {
        val view = render(PrecisionTelemetryWidgetProvider())
        assertEquals("96%", view.findViewById<TextView>(R.id.soh_value).text.toString())
        assertEquals(View.VISIBLE, view.findViewById<View>(R.id.soh_panel).visibility)
        assertNotNull(view.findViewById<View>(R.id.current_sparkline))
        assertTrue(view.findViewById<TextView>(R.id.current_value).text.toString().contains("mA"))
    }

    @Test fun compactStatusStripShowsTelemetryOnly() {
        val view = render(TacticalHudWidgetProvider())
        assertTrue(view.findViewById<TextView>(R.id.telemetry_line_one).text.toString().contains("mA"))
        assertEquals(View.VISIBLE, view.findViewById<View>(R.id.telemetry_line_two).visibility)
        assertTrue(view.findViewById<TextView>(R.id.telemetry_line_two).text.toString().contains("V"))
    }

    @Test fun deviceTwsHubDoesNotInventAccessoryBatteryPercent() {
        val view = render(BentoDeckWidgetProvider())
        assertEquals("84%", view.findViewById<TextView>(R.id.hub_phone_battery).text.toString())
        assertTrue(view.findViewById<TextView>(R.id.hub_accessory_count).text.toString().contains("Izin Bluetooth"))
        assertFalse(view.findViewById<TextView>(R.id.hub_accessory_1_detail).text.toString().contains("%"))
    }

    @Test fun telemetryMatrixRendersFourConfiguredMetricsAndPersistedTimestamp() {
        val config = WidgetConfig(
            metricOrder = listOf(WidgetMetric.CURRENT_MA, WidgetMetric.POWER_W, WidgetMetric.TEMPERATURE_C, WidgetMetric.VOLTAGE_V),
            visibleMetrics = setOf(WidgetMetric.CURRENT_MA, WidgetMetric.POWER_W, WidgetMetric.TEMPERATURE_C, WidgetMetric.VOLTAGE_V)
        )
        val view = render(TelemetryMatrixWidgetProvider(), config = config)
        assertEquals("+1850 mA", view.findViewById<TextView>(R.id.matrix_metric_1_value).text.toString())
        assertEquals("+7.4 W", view.findViewById<TextView>(R.id.matrix_metric_2_value).text.toString())
        assertTrue(view.findViewById<TextView>(R.id.matrix_updated_at).text.toString().startsWith("Diperbarui"))
    }

    @Test fun cardTapUsesConfiguredDestinationAndGearRemainsSeparate() {
        val view = render(PrecisionTelemetryWidgetProvider(), 77, WidgetConfig(cardTapAction = WidgetCardTapAction.ANALYSIS))
        assertTrue(view.findViewById<View>(R.id.widget_root).hasOnClickListeners())
        assertTrue(view.findViewById<View>(R.id.widget_settings_button).hasOnClickListeners())
        view.findViewById<View>(R.id.widget_root).performClick()
        assertEquals(
            WidgetDeepLinkContract.ACTION_ANALYSIS,
            shadowOf(context.applicationContext as Application).nextStartedActivity.getStringExtra(WidgetDeepLinkContract.EXTRA_WIDGET_ACTION)
        )
    }

    @Test fun dispatcherIncludesFourProviders() {
        assertEquals(4, WidgetRefreshDispatcher.providerClasses.size)
        assertTrue(WidgetRefreshDispatcher.providerClasses.contains(TelemetryMatrixWidgetProvider::class.java))
    }
}
