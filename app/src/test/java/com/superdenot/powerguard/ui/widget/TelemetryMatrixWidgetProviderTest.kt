package com.superdenot.powerguard.ui.widget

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
import com.superdenot.powerguard.domain.model.LiveBatteryState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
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
@OptIn(ExperimentalCoroutinesApi::class)
class TelemetryMatrixWidgetProviderTest {
    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    @Test
    fun configKeepsTwoMandatoryMetricsAndBoundsExtendedPresetToFour() {
        val compact = MatrixWidgetConfig(preset = MatrixWidgetPreset.TWO, visibleMetrics = setOf(MatrixMetric.TEMPERATURE_C)).normalized()
        assertEquals(MatrixWidgetConfig.REQUIRED_METRICS, compact.visibleMetrics)
        val extended = MatrixWidgetConfig(preset = MatrixWidgetPreset.THREE_TO_FOUR, visibleMetrics = MatrixWidgetConfig.REQUIRED_METRICS).normalized()
        assertEquals(3, extended.visibleMetrics.size)
        assertTrue(extended.visibleMetrics.contains(MatrixMetric.TEMPERATURE_C))
        assertEquals(4, MatrixWidgetConfig(visibleMetrics = MatrixMetric.values().toSet()).normalized().visibleMetrics.size)
    }

    @Test
    fun configStorePersistsThemePresetAndMetricSelectionPerWidget() {
        val id = 73_200
        val store = MatrixWidgetConfigStore(context)
        val expected = MatrixWidgetConfig(theme = MatrixWidgetTheme.OLED, preset = MatrixWidgetPreset.THREE_TO_FOUR,
            visibleMetrics = MatrixWidgetConfig.REQUIRED_METRICS + MatrixMetric.DEEP_SLEEP_PERCENT).normalized()
        store.save(id, expected)
        assertEquals(expected, store.read(id))
        store.delete(intArrayOf(id))
        assertEquals(MatrixWidgetConfig(), store.read(id))
    }

    @Test
    fun snapshotCarriesOnlyExposedChargingEtaInputs() {
        val state = LiveBatteryState(isCharging = true, isPowerConnected = true, isChargingStatusAvailable = true,
            isChargingEtaTracking = true, chargingEtaMinutes = 42L)
        assertEquals(42L, WidgetTelemetrySnapshot.from(state, null).chargingEtaMinutes)
        assertEquals(45L, WidgetTelemetrySnapshot.from(state.copy(isChargingEtaTracking = false,
            chargingEtaMinutes = null, osChargingEtaMillis = 45L * 60_000L), null).chargingEtaMinutes)
    }

    @Test
    fun unplugTransitionIsPersistableWithoutStartingAStandbyPollingLoop() = runTest {
        val source = MutableStateFlow(LiveBatteryState(isCharging = true))
        val events = mutableListOf<WidgetTelemetryEvent>()
        val job = launch { source.widgetTelemetryEvents(sampleIntervalMs = 250L).collect { events += it } }
        runCurrent()
        assertTrue(events.last().state.isCharging)

        source.value = source.value.copy(isCharging = false)
        runCurrent()
        assertFalse(events.last().state.isCharging)
        assertTrue(events.last().forceImmediate)
        job.cancel()
    }

    @Test
    fun providerRendersTimestampAndHonestUnavailableMetricFallbacks() {
        val id = 73_201
        MatrixWidgetConfigStore(context).save(id, MatrixWidgetConfig(preset = MatrixWidgetPreset.THREE_TO_FOUR,
            visibleMetrics = MatrixWidgetConfig.REQUIRED_METRICS + MatrixMetric.BATTERY_ETA))
        val snapshot = StoredWidgetSnapshot(telemetry = WidgetTelemetrySnapshot(sleepPercent = Float.NaN),
            benchmark = WidgetBenchmarkSnapshot(), palette = WidgetPalette.fallback(), updatedAtMillis = 0L)
        val rendered = TelemetryMatrixWidgetProvider().createRemoteViews(context, snapshot, id).apply(context, FrameLayout(context))
        assertEquals("--:--", rendered.findViewById<TextView>(R.id.matrix_updated_at).text.toString())
        assertEquals("Tidak tersedia", rendered.findViewById<TextView>(R.id.matrix_metric_3_value).text.toString())
        assertEquals(View.GONE, rendered.findViewById<TextView>(R.id.matrix_metric_3_subtitle).visibility)
    }

    @Test
    fun invalidDeepSleepIsUnavailableAndDispatcherIncludesMatrix() {
        val id = 73_202
        MatrixWidgetConfigStore(context).save(id, MatrixWidgetConfig(preset = MatrixWidgetPreset.THREE_TO_FOUR,
            visibleMetrics = MatrixWidgetConfig.REQUIRED_METRICS + MatrixMetric.DEEP_SLEEP_PERCENT))
        val snapshot = StoredWidgetSnapshot(telemetry = WidgetTelemetrySnapshot(sleepPercent = Float.NaN),
            benchmark = WidgetBenchmarkSnapshot(), palette = WidgetPalette.fallback())
        val rendered = TelemetryMatrixWidgetProvider().createRemoteViews(context, snapshot, id).apply(context, FrameLayout(context))
        assertEquals("—", rendered.findViewById<TextView>(R.id.matrix_metric_3_value).text.toString())
        assertTrue(WidgetRefreshDispatcher.providerClasses.contains(TelemetryMatrixWidgetProvider::class.java))
    }

    @Test
    fun manifestRegistersMatrixConfigurationAndHorizontalNonPollingProvider() {
        val receiver = context.packageManager.getReceiverInfo(
            ComponentName(context, TelemetryMatrixWidgetProvider::class.java), PackageManager.GET_META_DATA)
        assertTrue(receiver.enabled)
        assertTrue(receiver.exported)
        val metadataId = receiver.metaData.getInt(AppWidgetManager.META_DATA_APPWIDGET_PROVIDER)
        val parser = context.resources.getXml(metadataId)
        try {
            while (parser.eventType != XmlPullParser.START_TAG) parser.next()
            val ns = "http://schemas.android.com/apk/res/android"
            assertEquals("0", parser.getAttributeValue(ns, "updatePeriodMillis"))
            assertEquals(1, parser.getAttributeIntValue(ns, "resizeMode", -1))
            assertEquals("3", parser.getAttributeValue(ns, "targetCellWidth"))
            assertEquals("2", parser.getAttributeValue(ns, "targetCellHeight"))
            assertEquals("com.superdenot.powerguard.ui.widget.MatrixWidgetConfigActivity", parser.getAttributeValue(ns, "configure"))
        } finally { parser.close() }
        val activity = context.packageManager.getActivityInfo(ComponentName(context, MatrixWidgetConfigActivity::class.java), 0)
        assertEquals(R.style.Theme_PowerGuard, activity.theme)
    }

    @Test
    fun runtimeAndPreviewLayoutsUseOnlyRemoteViewsSafeNativeElements() {
        listOf(R.layout.widget_telemetry_matrix, R.layout.widget_telemetry_matrix_preview).forEach { layout ->
            val parser = context.resources.getLayout(layout)
            try {
                while (parser.eventType != XmlPullParser.END_DOCUMENT) {
                    if (parser.eventType == XmlPullParser.START_TAG) assertFalse("Raw View elements are not allowed", parser.name == "View")
                    parser.next()
                }
            } finally { parser.close() }
        }
    }
}
