package com.superdenot.powerguard.ui.widget

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.pm.PackageManager
import com.superdenot.powerguard.PowerGuardTestApplication
import com.superdenot.powerguard.R
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import com.superdenot.powerguard.domain.analytics.BatteryHealthSummaryMapper
import com.superdenot.powerguard.domain.model.LiveBatteryState
import com.superdenot.powerguard.domain.model.BatteryChargeStatus
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import com.superdenot.powerguard.ui.theme.BasicAppearanceMode
import com.superdenot.powerguard.ui.theme.ThemePackConfig
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.xmlpull.v1.XmlPullParser
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = PowerGuardTestApplication::class, manifest = Config.NONE)
@OptIn(ExperimentalCoroutinesApi::class)
class WidgetSnapshotAndFormatterTest {
    @Test
    fun widgetPickerMetadataKeepsProviderPreviewAndRuntimeLayoutsSeparate() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val providers = listOf(
            Triple(
                PrecisionTelemetryWidgetProvider::class.java,
                R.layout.widget_precision_telemetry_preview,
                R.layout.widget_precision_telemetry
            ),
            Triple(
                TacticalHudWidgetProvider::class.java,
                R.layout.widget_tactical_hud_preview,
                R.layout.widget_tactical_hud
            ),
            Triple(
                BentoDeckWidgetProvider::class.java,
                R.layout.widget_bento_deck_preview,
                R.layout.widget_bento_deck
            )
        )

        providers.forEach { (providerClass, expectedPreview, expectedRuntime) ->
            val receiver = context.packageManager.getReceiverInfo(
                ComponentName(context, providerClass),
                PackageManager.GET_META_DATA
            )
            assertTrue("Widget receiver must be explicitly enabled", receiver.enabled)
            assertTrue("Widget receiver must be exported for launcher discovery", receiver.exported)
            assertTrue("Widget receiver must expose a label", receiver.loadLabel(context.packageManager).isNotBlank())
            val metadataId = receiver.metaData.getInt(AppWidgetManager.META_DATA_APPWIDGET_PROVIDER)
            val parser = context.resources.getXml(metadataId)
            while (parser.eventType != XmlPullParser.START_TAG) parser.next()
            val namespace = "http://schemas.android.com/apk/res/android"
            val previewLayout = parser.getAttributeResourceValue(namespace, "previewLayout", 0)
            val initialLayout = parser.getAttributeResourceValue(namespace, "initialLayout", 0)
            val updatePeriod = parser.getAttributeIntValue(namespace, "updatePeriodMillis", -1)
            val resizeMode = parser.getAttributeIntValue(namespace, "resizeMode", 0)
            val category = parser.getAttributeIntValue(namespace, "widgetCategory", 0)
            val minWidth = parser.getAttributeValue(namespace, "minWidth")
            val minHeight = parser.getAttributeValue(namespace, "minHeight")
            val minResizeWidth = parser.getAttributeValue(namespace, "minResizeWidth")
            val minResizeHeight = parser.getAttributeValue(namespace, "minResizeHeight")

            assertEquals(expectedPreview, previewLayout)
            assertEquals(expectedRuntime, initialLayout)
            assertNotEquals(previewLayout, initialLayout)

            assertTrue("Provider must declare a dedicated previewLayout", previewLayout != 0)
            assertTrue("minWidth must be explicit", !minWidth.isNullOrBlank())
            assertTrue("minHeight must be explicit", !minHeight.isNullOrBlank())
            assertTrue("minResizeWidth must be explicit", !minResizeWidth.isNullOrBlank())
            assertTrue("minResizeHeight must be explicit", !minResizeHeight.isNullOrBlank())
            val expectedResizeMode = when (providerClass) { TacticalHudWidgetProvider::class.java, TelemetryMatrixWidgetProvider::class.java -> 1; PrecisionTelemetryWidgetProvider::class.java -> 0; BentoDeckWidgetProvider::class.java -> 0; else -> error("Unexpected widget provider: $providerClass") }
            assertEquals("Widget resize mode must match its declared axis policy", expectedResizeMode, resizeMode)
            assertEquals("Widgets must remain home-screen only", 1, category)
            assertEquals("Widget picker metadata must not introduce periodic refresh", 0, updatePeriod)
            parser.close()
        }
    }


    @Test
    fun pickerPreviewTreesUseReferenceImageTextAndShapeRemoteViewsStructure() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val previewLayouts = listOf(
            R.layout.widget_precision_telemetry_preview,
            R.layout.widget_tactical_hud_preview,
            R.layout.widget_bento_deck_preview,
            R.layout.widget_telemetry_matrix_preview
        )
        previewLayouts.forEach { layoutId ->
            val root = LayoutInflater.from(context).inflate(layoutId, null, false)
            assertTrue(
                "Picker preview root must use a platform FrameLayout or LinearLayout",
                root is FrameLayout || root is LinearLayout
            )
            var textCount = 0
            fun visit(view: View) {
                assertTrue(
                    "Picker preview must not use custom/complex view classes: ${view.javaClass.name}",
                    view is FrameLayout || view is LinearLayout || view is ImageView || view is TextView
                )
                view.background?.let { background ->
                    assertTrue(
                        "Picker preview backgrounds must be XML shape/color drawables",
                        background is GradientDrawable || background is ColorDrawable
                    )
                }
                if (view is TextView) {
                    assertTrue("Picker preview text must be static and non-empty", view.text.isNotBlank())
                    textCount++
                }
                if (view is ImageView) {
                    assertTrue("Picker preview ImageViews must have static drawable assets", view.drawable != null)
                    assertTrue("Picker preview ImageViews must not be clickable", !view.hasOnClickListeners())
                }
                if (view is ViewGroup) {
                    for (index in 0 until view.childCount) visit(view.getChildAt(index))
                }
            }
            visit(root)
            assertTrue("Each picker preview must contain static labels", textCount >= 2)
        }
    }


    @Test
    fun tacticalHudPreviewAndProviderDeclareCompactStatusStripImageAndLayout() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val previewParser = context.resources.getLayout(R.layout.widget_tactical_hud_preview)
        val tags = mutableListOf<String>()
        var textNodeCount = 0
        var imageNodeCount = 0
        while (previewParser.eventType != XmlPullParser.END_DOCUMENT) {
            if (previewParser.eventType == XmlPullParser.START_TAG) {
                tags += previewParser.name
                if (previewParser.name == "TextView") textNodeCount++
                if (previewParser.name == "ImageView") imageNodeCount++
                assertTrue(
                    "Tactical preview may use only platform FrameLayout, LinearLayout, TextView and ImageView nodes",
                    previewParser.name == "FrameLayout" || previewParser.name == "LinearLayout" || previewParser.name == "TextView" || previewParser.name == "ImageView"
                )
                for (index in 0 until previewParser.attributeCount) {
                    val value = previewParser.getAttributeValue(index).orEmpty()
                    assertTrue("Tactical preview must not reference theme attributes", !value.contains("?attr/"))
                    assertTrue("Tactical preview must not reference color resources", !value.contains("@color/"))
                }
            }
            previewParser.next()
        }
        previewParser.close()
        assertEquals(2, tags.count { it == "LinearLayout" })
        assertEquals(4, textNodeCount)
        assertEquals(1, imageNodeCount)

        val root = LayoutInflater.from(context).inflate(R.layout.widget_tactical_hud_preview, null, false)
        assertTrue("Compact Status Strip preview must have its static graphite surface", root.background != null)
        assertEquals(android.graphics.Color.parseColor("#FF172231"), (root.background as android.graphics.drawable.ColorDrawable).color)
        assertTrue(root is FrameLayout)
        val capsuleRoot = root as FrameLayout
        assertEquals("Preview contains the 48dp telemetry row and the always-visible Gear control", 2, capsuleRoot.childCount)
        assertEquals(48f, capsuleRoot.getChildAt(0).layoutParams.height / context.resources.displayMetrics.density, 0.5f)

        val receiver = context.packageManager.getReceiverInfo(
            ComponentName(context, TacticalHudWidgetProvider::class.java),
            PackageManager.GET_META_DATA
        )
        val metadataId = receiver.metaData.getInt(AppWidgetManager.META_DATA_APPWIDGET_PROVIDER)
        val metadataParser = context.resources.getXml(metadataId)
        while (metadataParser.eventType != XmlPullParser.START_TAG) metadataParser.next()
        val namespace = "http://schemas.android.com/apk/res/android"
        val previewImageId = metadataParser.getAttributeResourceValue(namespace, "previewImage", 0)
        assertEquals(R.drawable.widget_preview_tactical_hud, previewImageId)
        assertEquals(
            R.layout.widget_tactical_hud_preview,
            metadataParser.getAttributeResourceValue(namespace, "previewLayout", 0)
        )
        assertEquals(
            R.layout.widget_tactical_hud,
            metadataParser.getAttributeResourceValue(namespace, "initialLayout", 0)
        )
        assertEquals(0, metadataParser.getAttributeIntValue(namespace, "updatePeriodMillis", -1))
        assertEquals(1, metadataParser.getAttributeIntValue(namespace, "widgetFeatures", -1))
        assertEquals("com.superdenot.powerguard.ui.widget.WidgetConfigActivity",
            metadataParser.getAttributeValue(namespace, "configure"))
        assertNull("Tactical provider must not reference a themed description",
            metadataParser.getAttributeValue(namespace, "description"))
        for (index in 0 until metadataParser.attributeCount) {
            val value = metadataParser.getAttributeValue(index).orEmpty()
            assertTrue("Provider metadata must not reference theme attributes", !value.contains("?attr/"))
            assertTrue("Provider metadata must not reference color resources", !value.contains("@color/"))
        }
        metadataParser.close()
    }


    @Test
    fun chargingWidgetRefreshThrottleLimitsBroadcastsAndResetsOnUnplug() {
        val throttle = WidgetRefreshThrottle(minimumChargingIntervalMs = 2_500L)
        assertTrue(throttle.shouldDispatch(1_000L, isCharging = true))
        assertTrue(!throttle.shouldDispatch(2_499L, isCharging = true))
        assertTrue(throttle.shouldDispatch(3_500L, isCharging = true))
        assertTrue(throttle.shouldDispatch(3_600L, isCharging = false))
        assertTrue(throttle.shouldDispatch(3_700L, isCharging = true))
        assertTrue(throttle.shouldDispatch(3_800L, isCharging = true, forceImmediate = true))
        assertTrue(!throttle.shouldDispatch(4_000L, isCharging = true))
    }

    @Test
    fun widgetTelemetryFlowSamplesFreshDischargingUpdatesWithoutInventingIdleTicks() = runTest {
        val source = MutableStateFlow(LiveBatteryState(isCharging = false))
        val events = mutableListOf<WidgetTelemetryEvent>()
        val job = backgroundScope.launch {
            source.widgetTelemetryEvents(sampleIntervalMs = 2_500L).collect(events::add)
        }
        runCurrent()
        assertEquals("Initial idle state emits one status snapshot", 1, events.size)
        assertTrue(!events.last().state.isCharging)
        advanceTimeBy(10_000L)
        assertEquals("Idle state without new source values emits no sample ticks", 1, events.size)

        source.value = LiveBatteryState(isCharging = true, currentMa = 100)
        runCurrent()
        assertEquals(2, events.size)
        assertTrue(!events.last().forceImmediate)
        assertEquals(100, events.last().state.currentMa)

        source.value = LiveBatteryState(isCharging = true, currentMa = 200)
        advanceTimeBy(2_500L)
        runCurrent()
        assertEquals(3, events.size)
        assertEquals(200, events.last().state.currentMa)

        source.value = LiveBatteryState(isCharging = false)
        runCurrent()
        assertEquals("Disconnect emits an immediate status transition", 4, events.size)

        source.value = LiveBatteryState(isCharging = false, currentMa = -958, powerWatt = -3.51f)
        advanceTimeBy(2_500L)
        runCurrent()
        assertEquals("Fresh discharging telemetry must continue to be sampled", 5, events.size)
        assertEquals(-958, events.last().state.currentMa)
        assertEquals(-3.51f, events.last().state.powerWatt, 0.001f)

        source.value = LiveBatteryState(isCharging = false, currentMa = -622, powerWatt = -2.28f)
        advanceTimeBy(2_500L)
        runCurrent()
        assertEquals(6, events.size)
        assertEquals(-622, events.last().state.currentMa)
        assertEquals(-2.28f, events.last().state.powerWatt, 0.001f)

        advanceTimeBy(10_000L)
        assertEquals("Sampling does not invent reads when the source is unchanged", 6, events.size)
        job.cancel()
    }

    @Test
    fun widgetSnapshotStoreAcceptsFreshNegativeDischargeAfterDisconnectAndRejectsOlderSample() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences(WidgetSnapshotStore.PREFERENCES_NAME, Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        val store = WidgetSnapshotStore(context)

        store.updateTelemetry(
            WidgetTelemetrySnapshot(currentMa = 520, powerWatt = 2.0f, isCharging = true,
                isPowerConnected = true, batteryChargeStatus = BatteryChargeStatus.CHARGING),
            sampleElapsedRealtime = 10_000L, nowElapsedRealtime = 10_050L
        )
        store.updateBatteryStatus(71, BatteryChargeStatus.DISCHARGING, true, false, nowElapsedRealtime = 20_000L)

        store.updateTelemetry(
            WidgetTelemetrySnapshot(currentMa = -450, powerWatt = -1.7f, isCharging = false,
                isPowerConnected = false, batteryChargeStatus = BatteryChargeStatus.DISCHARGING),
            sampleElapsedRealtime = 19_999L, nowElapsedRealtime = 20_050L
        )
        assertNull(store.readSnapshot().telemetry.currentMa)
        assertNull(store.readSnapshot().telemetry.powerWatt)
        assertTrue(prefs.getBoolean("recovery_refresh_pending", false))

        store.updateTelemetry(
            WidgetTelemetrySnapshot(currentMa = -450, powerWatt = -1.7f, isCharging = false,
                isPowerConnected = false, batteryChargeStatus = BatteryChargeStatus.DISCHARGING),
            sampleElapsedRealtime = 20_001L, nowElapsedRealtime = 20_100L
        )
        val discharged = store.readSnapshot().telemetry
        assertEquals(-450, discharged.currentMa)
        assertEquals(-1.7f, discharged.powerWatt!!, 0f)
        assertEquals(listOf(520f, -450f), discharged.sparklineSamples[WidgetMetric.CURRENT_MA.name])
        assertEquals(20_001L, prefs.getLong("last_transition_elapsed_realtime", -1L))
        assertTrue(!prefs.getBoolean("recovery_refresh_pending", true))

        store.updateBatteryStatus(72, BatteryChargeStatus.CHARGING, true, true, nowElapsedRealtime = 21_000L)
        store.updateTelemetry(
            WidgetTelemetrySnapshot(currentMa = 610, powerWatt = 2.3f, isCharging = true,
                isPowerConnected = true, batteryChargeStatus = BatteryChargeStatus.CHARGING),
            sampleElapsedRealtime = 21_001L, nowElapsedRealtime = 21_100L
        )
        val recharged = store.readSnapshot().telemetry
        assertEquals(610, recharged.currentMa)
        assertEquals(2.3f, recharged.powerWatt!!, 0f)
        assertTrue(recharged.isCharging)
        assertEquals(21_001L, prefs.getLong("last_transition_elapsed_realtime", -1L))
    }

    @Test
    fun widgetSnapshotStoreRejectsStaleSamplesThenAcceptsZeroAndPreservesSparkline() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences(WidgetSnapshotStore.PREFERENCES_NAME, Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        val store = WidgetSnapshotStore(context)
        store.updateTelemetry(WidgetTelemetrySnapshot(currentMa = 321, powerWatt = 1.2f),
            sampleElapsedRealtime = 10_000L, nowElapsedRealtime = 10_100L)
        val oldHistory = store.readSnapshot().telemetry.sparklineSamples[WidgetMetric.CURRENT_MA.name]
        store.updateBatteryStatus(70, BatteryChargeStatus.DISCHARGING, true, false, nowElapsedRealtime = 20_000L)
        store.updateBatteryStatus(70, BatteryChargeStatus.CHARGING, true, true, nowElapsedRealtime = 21_000L)
        store.updateTelemetry(WidgetTelemetrySnapshot(currentMa = 999, powerWatt = 4f, isCharging = true,
            batteryChargeStatus = BatteryChargeStatus.CHARGING, isPowerConnected = true),
            sampleElapsedRealtime = 20_999L, nowElapsedRealtime = 22_000L)
        assertNull(store.readSnapshot().telemetry.currentMa)
        assertNull(store.readSnapshot().telemetry.powerWatt)
        assertEquals(oldHistory, store.readSnapshot().telemetry.sparklineSamples[WidgetMetric.CURRENT_MA.name])
        store.updateTelemetry(WidgetTelemetrySnapshot(currentMa = 0, powerWatt = 0f, isCharging = true,
            batteryChargeStatus = BatteryChargeStatus.CHARGING, isPowerConnected = true),
            sampleElapsedRealtime = 22_001L, nowElapsedRealtime = 22_002L)
        assertEquals(0, store.readSnapshot().telemetry.currentMa)
        assertEquals(0f, store.readSnapshot().telemetry.powerWatt!!, 0f)
        assertEquals(listOf(321f, 0f), store.readSnapshot().telemetry.sparklineSamples[WidgetMetric.CURRENT_MA.name])
        assertTrue(!prefs.getBoolean("recovery_refresh_pending", true))
        assertEquals(22_001L, prefs.getLong("last_transition_elapsed_realtime", -1L))
    }

    @Test
    fun widgetSnapshotStoreResetsElapsedRealtimeTransitionMarkerAfterReboot() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences(WidgetSnapshotStore.PREFERENCES_NAME, Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        val store = WidgetSnapshotStore(context)
        store.updateBatteryStatus(70, BatteryChargeStatus.DISCHARGING, true, false, nowElapsedRealtime = 40_000L)
        store.updateBatteryStatus(70, BatteryChargeStatus.CHARGING, true, true, nowElapsedRealtime = 50_000L)
        assertTrue(prefs.contains("last_transition_elapsed_realtime"))
        store.updateTelemetry(WidgetTelemetrySnapshot(currentMa = 0, powerWatt = 0f, isCharging = true,
            batteryChargeStatus = BatteryChargeStatus.CHARGING, isPowerConnected = true),
            sampleElapsedRealtime = 90L, nowElapsedRealtime = 100L)
        assertEquals(0, store.readSnapshot().telemetry.currentMa)
        assertEquals(0f, store.readSnapshot().telemetry.powerWatt!!, 0f)
        assertTrue(!prefs.contains("last_transition_elapsed_realtime"))
    }

    @Test
    fun widgetSnapshotStoreRejectsFutureElapsedSampleWithoutComparingWallClock() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences(WidgetSnapshotStore.PREFERENCES_NAME, Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        val store = WidgetSnapshotStore(context)
        store.updateBatteryStatus(70, BatteryChargeStatus.DISCHARGING, true, false, nowElapsedRealtime = 10_000L)
        store.updateBatteryStatus(70, BatteryChargeStatus.CHARGING, true, true, nowElapsedRealtime = 11_000L)
        store.updateTelemetry(WidgetTelemetrySnapshot(currentMa = 456, powerWatt = 1.8f, isCharging = true,
            batteryChargeStatus = BatteryChargeStatus.CHARGING, isPowerConnected = true),
            sampleElapsedRealtime = 12_000L, nowElapsedRealtime = 11_500L)
        assertNull(store.readSnapshot().telemetry.currentMa)
        assertNull(store.readSnapshot().telemetry.powerWatt)
        assertTrue(prefs.contains("last_transition_elapsed_realtime"))
        store.updateTelemetry(WidgetTelemetrySnapshot(currentMa = 0, powerWatt = 0f, isCharging = true,
            batteryChargeStatus = BatteryChargeStatus.CHARGING, isPowerConnected = true),
            sampleElapsedRealtime = 11_001L, nowElapsedRealtime = 11_500L)
        assertEquals(0, store.readSnapshot().telemetry.currentMa)
        assertEquals(0f, store.readSnapshot().telemetry.powerWatt!!, 0f)
        assertTrue(!prefs.contains("last_transition_elapsed_realtime"))
    }

    @Test
    fun widgetSnapshotStorePersistsChargingStateWithoutInventingSensorValues() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences(WidgetSnapshotStore.PREFERENCES_NAME, Context.MODE_PRIVATE)
            .edit().clear().commit()
        val store = WidgetSnapshotStore(context)
        store.updateTelemetry(
            WidgetTelemetrySnapshot(batteryPercent = 74, currentMa = 1_250, isCharging = true),
            forceImmediate = true
        )
        val charging = store.readSnapshot().telemetry
        assertTrue(charging.isCharging)
        assertEquals(74, charging.batteryPercent)
        assertEquals(1_250, charging.currentMa)
        assertNull(charging.voltageMv)

        store.updateTelemetry(
            WidgetTelemetrySnapshot(batteryPercent = 74, isCharging = false),
            forceImmediate = true
        )
        val unplugged = store.readSnapshot().telemetry
        assertTrue(!unplugged.isCharging)
        assertNull(unplugged.currentMa)
        assertNull(unplugged.voltageMv)
    }

    @Test
    fun formatsElectricalAndBatteryMetricsWithoutInventingUnavailableValues() {
        assertEquals("+1850 mA", WidgetTelemetryFormatter.current(1850))
        assertEquals("-320 mA", WidgetTelemetryFormatter.current(-320))
        assertEquals("+7.4 W", WidgetTelemetryFormatter.power(7.4f))
        assertEquals("4.21 V", WidgetTelemetryFormatter.voltage(4210))
        assertEquals("34.2 °C", WidgetTelemetryFormatter.temperature(34.2f))
        assertEquals("SOH 88.5%", WidgetTelemetryFormatter.soh(88.5f))
        assertEquals("Sleep 72%", WidgetTelemetryFormatter.sleep(72.4f))
        assertEquals("Sleep --", WidgetTelemetryFormatter.sleep(null))
        assertEquals("—", WidgetTelemetryFormatter.current(null))
        assertEquals("—", WidgetTelemetryFormatter.voltage(null))
        assertEquals("-381 mA", WidgetTelemetryFormatter.currentForStatus(381, com.superdenot.powerguard.domain.model.BatteryChargeStatus.DISCHARGING, false, false))
        assertEquals("+2131 mA", WidgetTelemetryFormatter.currentForStatus(-2131, com.superdenot.powerguard.domain.model.BatteryChargeStatus.CHARGING, true, false))
        assertEquals("-381 mA", WidgetTelemetryFormatter.currentForStatus(381, com.superdenot.powerguard.domain.model.BatteryChargeStatus.DISCHARGING, false, true))
        assertEquals("+8.7 W", WidgetTelemetryFormatter.powerForStatus(-8.7f, com.superdenot.powerguard.domain.model.BatteryChargeStatus.CHARGING, true, false))
        assertEquals("-1.7 W", WidgetTelemetryFormatter.powerForStatus(1.7f, com.superdenot.powerguard.domain.model.BatteryChargeStatus.DISCHARGING, false, true))
    }

    
    @Test
    fun tacticalHudCompactFormatterUsesTightUnitsAndOnlyShowsChargingEta() {
        val now = System.currentTimeMillis()
        val discharging = WidgetTelemetrySnapshot(
            batteryPercent = 79,
            currentMa = 655,
            voltageMv = 3_700,
            powerWatt = 2.4f,
            temperatureCelsius = 36.6f,
            batteryChargeStatus = com.superdenot.powerguard.domain.model.BatteryChargeStatus.DISCHARGING,
            isChargingStatusAvailable = true,
            isPowerConnected = false,
            dischargingEtaMinutes = 80L,
            dischargingEtaUpdatedAtMillis = now
        ).normalizedForDisplay()

        assertEquals("Discharging", WidgetTelemetryFormatter.tacticalHudCompactStatus(discharging))
        assertEquals("• 36.6 °C", WidgetTelemetryFormatter.tacticalHudCompactCurrentAndTemperature(discharging))
        assertEquals("-2.4 W · 3.70 V", WidgetTelemetryFormatter.tacticalHudCompactPowerAndVoltage(discharging))
        assertNull(WidgetTelemetryFormatter.tacticalHudCompactEta(discharging))

        val charging = discharging.copy(
            batteryChargeStatus = com.superdenot.powerguard.domain.model.BatteryChargeStatus.CHARGING,
            isPowerConnected = true,
            chargingEtaMinutes = 80L,
            isChargingEtaTracking = true
        )
        assertEquals("~1j 20m penuh", WidgetTelemetryFormatter.chargingEta(charging))
        assertEquals("~1j20m", WidgetTelemetryFormatter.tacticalHudCompactEta(charging))
    }

@Test
    fun chargingEtaFormatsCompactlyAndUsesStatusFallbacks() {
        val charging = WidgetTelemetrySnapshot(
            batteryPercent = 55,
            batteryChargeStatus = com.superdenot.powerguard.domain.model.BatteryChargeStatus.CHARGING,
            isChargingStatusAvailable = true,
            chargingEtaMinutes = 45,
            isChargingEtaTracking = true
        )
        assertEquals("~45m penuh", WidgetTelemetryFormatter.chargingEta(charging))
        assertEquals("~1j 20m penuh", WidgetTelemetryFormatter.chargingEta(charging.copy(chargingEtaMinutes = 80)))
        assertEquals("Mengisi daya", WidgetTelemetryFormatter.batteryEta(charging))
        assertEquals("Menghitung…", WidgetTelemetryFormatter.chargingEta(charging.copy(chargingEtaMinutes = null)))
        val full = charging.copy(
            batteryPercent = 100,
            batteryChargeStatus = com.superdenot.powerguard.domain.model.BatteryChargeStatus.FULL,
            isPowerConnected = true
        )
        assertEquals("Penuh", WidgetTelemetryFormatter.chargingEta(full))
        assertEquals("Penuh", WidgetTelemetryFormatter.batteryEta(full))
        assertEquals("Nonaktif", WidgetTelemetryFormatter.chargingEta(full.copy(isPowerConnected = false)))
        val discharging = charging.copy(
            batteryChargeStatus = com.superdenot.powerguard.domain.model.BatteryChargeStatus.DISCHARGING,
            chargingEtaMinutes = null
        )
        assertEquals("Nonaktif", WidgetTelemetryFormatter.chargingEta(discharging))
        assertEquals("—", WidgetTelemetryFormatter.batteryEta(discharging))
    }

    @Test
    fun batteryEtaUsesTheSharedEstimatorSnapshotAndRejectsStaleEvidence() {
        val now = 1_700_000_000_000L
        val discharging = WidgetTelemetrySnapshot(
            batteryPercent = 50,
            batteryChargeStatus = com.superdenot.powerguard.domain.model.BatteryChargeStatus.DISCHARGING,
            isChargingStatusAvailable = true,
            dischargingEtaMinutes = 513L,
            dischargingEtaUpdatedAtMillis = now,
            designCapacityMah = 5_000
        )
        assertEquals("~8j 33m", WidgetTelemetryFormatter.batteryEta(discharging, now))
        assertEquals(
            "Menghitung…",
            WidgetTelemetryFormatter.batteryEta(discharging, now + WidgetTelemetryFormatter.MAX_DISCHARGE_ETA_AGE_MS + 1L)
        )
    }

    @Test
    fun unpluggedFullStatusUsesSharedEtaWhileConnectedFullRemainsFull() {
        val now = 1_700_000_000_000L
        val unpluggedFull = WidgetTelemetrySnapshot(
            batteryPercent = 100,
            currentMa = -328,
            batteryChargeStatus = com.superdenot.powerguard.domain.model.BatteryChargeStatus.FULL,
            isChargingStatusAvailable = true,
            isPowerConnected = false,
            dischargingEtaMinutes = 915L,
            dischargingEtaUpdatedAtMillis = now
        )
        assertEquals("~15j 15m", WidgetTelemetryFormatter.batteryEta(unpluggedFull, now))
        assertEquals("—", WidgetTelemetryFormatter.batteryEta(unpluggedFull.copy(dischargingEtaMinutes = null), now))
        assertEquals(
            "Penuh",
            WidgetTelemetryFormatter.batteryEta(unpluggedFull.copy(isPowerConnected = true), now)
        )
    }

    @Test
    fun snapshotCarriesChargingEtaDesignCapacityAndStandbyCalibration() {
        val now = 1_700_000_000_000L
        val state = LiveBatteryState(
            level = 65,
            designCapacityMah = 5_000,
            batteryChargeStatus = com.superdenot.powerguard.domain.model.BatteryChargeStatus.CHARGING,
            osChargingEtaMillis = 45L * 60L * 1_000L,
            isChargingStatusAvailable = true
        )
        val snapshot = WidgetTelemetrySnapshot.from(state, null, 293.0, now)
        assertEquals(5_000, snapshot.designCapacityMah)
        assertEquals(45L, snapshot.chargingEtaMinutes)
        assertTrue(snapshot.isChargingEtaTracking)
        assertEquals(293.0, snapshot.averageDischargeCurrentMa!!, 0.0)
        assertEquals(false, snapshot.isPowerConnected)
        assertEquals(now, snapshot.averageDischargeCurrentUpdatedAtMillis)

        val estimatorState = state.copy(
            osChargingEtaMillis = null,
            chargingEtaMinutes = 80L,
            isChargingEtaTracking = true
        )
        assertEquals(80L, WidgetTelemetrySnapshot.from(estimatorState, null).chargingEtaMinutes)
        assertNull(WidgetTelemetrySnapshot.from(estimatorState.copy(isChargingEtaTracking = false), null).chargingEtaMinutes)
    }

    @Test
    fun widgetSnapshotStorePersistsEtaAndCalibratedDischargeFields() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val snapshot = WidgetTelemetrySnapshot(
            batteryPercent = 65,
            batteryChargeStatus = com.superdenot.powerguard.domain.model.BatteryChargeStatus.DISCHARGING,
            isChargingStatusAvailable = true,
            designCapacityMah = 5_000,
            chargingEtaMinutes = null,
            averageDischargeCurrentMa = 293.0,
            averageDischargeCurrentUpdatedAtMillis = System.currentTimeMillis()
        )
        WidgetSnapshotStore(context).updateTelemetry(snapshot, forceImmediate = true)
        val stored = WidgetSnapshotStore(context).readSnapshot().telemetry
        assertEquals(5_000, stored.designCapacityMah)
        assertEquals(293.0, stored.averageDischargeCurrentMa!!, 0.0)
        assertEquals(snapshot.averageDischargeCurrentUpdatedAtMillis, stored.averageDischargeCurrentUpdatedAtMillis)
    }

    @Test
    fun preservesNegativeDischargingPowerAndDerivesPowerWhenRawValueIsZero() {
        val discharge = WidgetTelemetrySnapshot.from(
            LiveBatteryState(
                currentMa = -846,
                voltageMv = 2100,
                powerWatt = 0f,
                isCurrentAvailable = true,
                isVoltageAvailable = true,
                isPowerAvailable = true
            ),
            sohPercent = null
        )

        assertEquals(-1.7766f, discharge.powerWatt!!, 0.0001f)
        assertEquals("-1.8 W", WidgetTelemetryFormatter.power(discharge.powerWatt))

        val rawSigned = WidgetTelemetrySnapshot.from(
            LiveBatteryState(
                currentMa = -846,
                voltageMv = 2100,
                powerWatt = -1.8f,
                isCurrentAvailable = true,
                isVoltageAvailable = true,
                isPowerAvailable = true
            ),
            sohPercent = null
        )
        assertEquals(-1.8f, rawSigned.powerWatt!!, 0.0f)
    }

    @Test
    fun compactTelemetryLineFitsSingleLineWithSignedCurrentAndPower() {
        assertEquals(
            "-846 mA · -1.8 W · 37.0 °C",
            WidgetTelemetryFormatter.compactTelemetryLine(-846, -1.8f, 37.0f)
        )
        assertEquals(
            "+1850 mA · +7.4 W · 34.2 °C",
            WidgetTelemetryFormatter.compactTelemetryLine(1850, 7.4f, 34.2f)
        )
    }

    @Test
    fun unavailableSensorsRemainNullInsteadOfBecomingZero() {
        val snapshot = WidgetTelemetrySnapshot.from(
            LiveBatteryState(
                level = 0,
                currentMa = 0,
                voltageMv = 0,
                powerWatt = 0f,
                tempCelsius = 0f,
                isLevelAvailable = false,
                isCurrentAvailable = false,
                isVoltageAvailable = false,
                isPowerAvailable = false,
                isTemperatureAvailable = false
            ),
            sohPercent = null
        )
        assertNull(snapshot.batteryPercent)
        assertNull(snapshot.currentMa)
        assertNull(snapshot.voltageMv)
        assertNull(snapshot.powerWatt)
        assertNull(snapshot.temperatureCelsius)
        assertNull(snapshot.sohPercent)
    }

    @Test
    fun persistedWidgetSnapshotRejectsInvalidPercentNonFiniteMetricsAndZeroEta() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences(WidgetSnapshotStore.PREFERENCES_NAME, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .putInt("battery_percent", -1)
            .putInt("voltage_mv", -1)
            .putFloat("power_watt", Float.NaN)
            .putFloat("temperature_c", Float.POSITIVE_INFINITY)
            .putFloat("soh_percent", Float.NaN)
            .putFloat("sleep_percent", 101f)
            .putLong("charging_eta_minutes", 0L)
            .putLong("discharging_eta_minutes", -1L)
            .commit()
        val telemetry = WidgetSnapshotStore(context).readSnapshot().telemetry
        assertNull(telemetry.batteryPercent)
        assertNull(telemetry.voltageMv)
        assertNull(telemetry.powerWatt)
        assertNull(telemetry.temperatureCelsius)
        assertNull(telemetry.sohPercent)
        assertNull(telemetry.sleepPercent)
        assertNull(telemetry.chargingEtaMinutes)
        assertNull(telemetry.dischargingEtaMinutes)
        assertEquals("--%", WidgetTelemetryFormatter.batteryPercentText(telemetry.batteryPercent))
        assertEquals("--% · Unknown", WidgetTelemetryFormatter.batteryStatus(telemetry))
        assertEquals("—", WidgetTelemetryFormatter.voltage(telemetry.voltageMv))
        assertEquals("—", WidgetTelemetryFormatter.power(telemetry.powerWatt))
        assertEquals("—", WidgetTelemetryFormatter.temperature(telemetry.temperatureCelsius))
        assertEquals("SOH --%", WidgetTelemetryFormatter.companionMetricValue(WidgetMetric.SOH_PERCENT, telemetry))
        assertEquals("Sleep --", WidgetTelemetryFormatter.companionMetricValue(WidgetMetric.DEEP_SLEEP_PERCENT, telemetry))
        val zeroRate = WidgetTelemetrySnapshot(
            currentMa = 0,
            batteryChargeStatus = com.superdenot.powerguard.domain.model.BatteryChargeStatus.DISCHARGING,
            isChargingStatusAvailable = true
        )
        assertEquals("0 mA", WidgetTelemetryFormatter.current(zeroRate.currentMa))
        assertEquals("—", WidgetTelemetryFormatter.batteryEta(zeroRate))
        val zeroEtaCharging = zeroRate.copy(
            batteryChargeStatus = com.superdenot.powerguard.domain.model.BatteryChargeStatus.CHARGING,
            chargingEtaMinutes = 0L
        )
        assertEquals(WidgetTelemetryFormatter.PLACEHOLDER_DASH, WidgetTelemetryFormatter.chargingEta(zeroEtaCharging))
        assertEquals("Menghitung…", WidgetTelemetryFormatter.chargingEta(zeroEtaCharging.copy(isChargingEtaTracking = true)))
        val zeroEtaDischarging = zeroRate.copy(
            dischargingEtaMinutes = 0L,
            dischargingEtaUpdatedAtMillis = System.currentTimeMillis()
        )
        assertEquals(WidgetTelemetryFormatter.PLACEHOLDER_DASH, WidgetTelemetryFormatter.batteryEta(zeroEtaDischarging))
        val store = WidgetSnapshotStore(context)
        store.updateBatteryStatus(84, com.superdenot.powerguard.domain.model.BatteryChargeStatus.CHARGING, true)
        assertEquals(84, store.readSnapshot().telemetry.batteryPercent)
        store.updateBatteryStatus(101, com.superdenot.powerguard.domain.model.BatteryChargeStatus.CHARGING, true)
        assertNull(store.readSnapshot().telemetry.batteryPercent)
    }

    @Test
    fun normalizedWidgetSnapshotUsesChargeStateForCurrentAndPowerPolarity() {
        val charging = WidgetTelemetrySnapshot(
            currentMa = -427,
            powerWatt = -1.6f,
            batteryChargeStatus = com.superdenot.powerguard.domain.model.BatteryChargeStatus.CHARGING,
            isPowerConnected = true
        ).normalizedForDisplay()
        assertEquals(427, charging.currentMa)
        assertEquals(1.6f, charging.powerWatt!!, 0f)

        val discharging = WidgetTelemetrySnapshot(
            currentMa = 469,
            powerWatt = 1.8f,
            batteryChargeStatus = com.superdenot.powerguard.domain.model.BatteryChargeStatus.DISCHARGING,
            isPowerConnected = false
        ).normalizedForDisplay()
        assertEquals(-469, discharging.currentMa)
        assertEquals(-1.8f, discharging.powerWatt!!, 0f)

        val zero = WidgetTelemetrySnapshot(
            currentMa = 0,
            powerWatt = 0f,
            batteryChargeStatus = com.superdenot.powerguard.domain.model.BatteryChargeStatus.DISCHARGING
        ).normalizedForDisplay()
        assertEquals("0 mA", WidgetTelemetryFormatter.current(zero.currentMa))
        assertEquals("0.0 W", WidgetTelemetryFormatter.power(zero.powerWatt))
        assertEquals("—", WidgetTelemetryFormatter.current(null))
        assertEquals("—", WidgetTelemetryFormatter.power(null))

        val inactive = WidgetTelemetrySnapshot(
            currentMa = -13,
            powerWatt = -0.4f,
            batteryChargeStatus = com.superdenot.powerguard.domain.model.BatteryChargeStatus.NOT_CHARGING
        ).normalizedForDisplay()
        assertEquals(-13, inactive.currentMa)
        assertEquals(-0.4f, inactive.powerWatt!!, 0f)
    }

    @Test
    fun chargingEtaKeepsFullSuffixForDurationsAtLeastOneHour() {
        val charging = WidgetTelemetrySnapshot(
            batteryChargeStatus = com.superdenot.powerguard.domain.model.BatteryChargeStatus.CHARGING,
            isPowerConnected = true,
            chargingEtaMinutes = 270L
        )
        assertEquals("~4j 30m penuh", WidgetTelemetryFormatter.chargingEta(charging))
    }

    @Test
    fun minimalPrecisionSkinSupportsAllRequestedGridSizes() {
        assertEquals(
            setOf(WidgetGridSize.TWO_BY_TWO, WidgetGridSize.FOUR_BY_ONE, WidgetGridSize.FOUR_BY_TWO),
            WidgetSkin.MINIMAL_PRECISION.supportedSizes
        )
    }

    @Test
    fun sparklineRingBufferIsBoundedAndIgnoresNonFiniteSamples() {
        val buffer = WidgetSparklineBuffer(capacity = 3, initialValues = listOf(1f, 2f))
        assertEquals(listOf(1f, 2f, 3f), buffer.append(3f))
        assertEquals(listOf(2f, 3f, 4f), buffer.append(4f))
        assertEquals(listOf(2f, 3f, 4f), buffer.append(Float.NaN))
        assertEquals(listOf(2f, 3f, 4f), buffer.snapshot())
    }

    @Test
    fun snapshotStorePersistsIndependentEventUpdatesAndKeepsRingBufferBounded() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences(WidgetSnapshotStore.PREFERENCES_NAME, Context.MODE_PRIVATE)
            .edit().clear().commit()
        val store = WidgetSnapshotStore(context)

        repeat(WidgetTelemetrySnapshot.MAX_SPARKLINE_SAMPLES + 5) { index ->
            store.updateTelemetry(WidgetTelemetrySnapshot(currentMa = index))
        }
        store.updateBenchmark(WidgetBenchmarkSnapshot("Charger A", 12.5, stabilityPercent = 94))
        store.updateStandbyAudit(67.0)
        val palette = WidgetPalette.fromTheme(
            ThemePackConfig.Basic(appearanceMode = BasicAppearanceMode.LIGHT),
            systemDark = true
        )
        store.updateTheme(palette)

        val snapshot = store.readSnapshot()
        assertEquals(WidgetTelemetrySnapshot.MAX_SPARKLINE_SAMPLES, snapshot.telemetry.currentSparklineMa.size)
        assertEquals(5f, snapshot.telemetry.currentSparklineMa.first())
        assertEquals(28f, snapshot.telemetry.currentSparklineMa.last())
        assertEquals(28, snapshot.telemetry.currentMa)
        assertEquals("Charger A", snapshot.benchmark.topChargerName)
        assertEquals(12.5, snapshot.benchmark.topSustainedPowerW!!, 0.0)
        assertEquals(94, snapshot.benchmark.stabilityPercent)
        assertEquals("94% Stabilitas", WidgetTelemetryFormatter.benchmarkStability(snapshot.benchmark))
        assertEquals(67f, snapshot.telemetry.sleepPercent!!, 0.0f)
        assertEquals(palette, snapshot.palette)
    }

    @Test
    fun canvasPrimitivesAndLruCacheStayBelowBinderBudget() {
        WidgetCanvasRenderer.clearCache()
        val palette = WidgetPalette.fallback()
        val arc = WidgetCanvasRenderer.renderSohArc(88f, 480, palette)
        val sparkline = WidgetCanvasRenderer.renderCurrentSparkline(listOf(1f, 4f, 2f), 480, 180, palette)
        val segments = WidgetCanvasRenderer.renderSegmentedProgress(72f, 480, 24, palette)

        assertTrue(arc.byteCount < 1024 * 1024)
        assertTrue(sparkline.byteCount < 1024 * 1024)
        assertTrue(segments.byteCount < 1024 * 1024)
        assertTrue(WidgetCanvasRenderer.cacheSizeBytes() <= WidgetCanvasRenderer.MAX_CACHE_BYTES)
    }

    @Test
    fun combinedBentoRemoteViewsBitmapPayloadStaysBelowBinderBudget() {
        WidgetCanvasRenderer.clearCache()
        val palette = WidgetPalette.fallback()
        val bitmaps = listOf(
            WidgetCanvasRenderer.renderWidgetSurface(palette, aspectRatio = 280f / 164f),
            WidgetCanvasRenderer.renderTileSurface(palette, wide = true),
            WidgetCanvasRenderer.renderTileSurface(palette, wide = true),
            WidgetCanvasRenderer.renderTileSurface(palette, wide = false),
            WidgetCanvasRenderer.renderTileSurface(palette, wide = false),
            WidgetCanvasRenderer.renderPillBackground(palette, aspectRatio = 120f / 48f),
            WidgetCanvasRenderer.renderPillBackground(palette, aspectRatio = 120f / 48f),
            WidgetCanvasRenderer.renderSegmentedProgress(96f, 220, 20, palette)
        )
        assertTrue(bitmaps.sumOf { it.byteCount } < 1024 * 1024)
        assertTrue(WidgetCanvasRenderer.cacheSizeBytes() <= WidgetCanvasRenderer.MAX_CACHE_BYTES)
    }

    @Test
    fun sohFormattingUsesCalibratedSummaryAndShowsUnavailableWithoutSamples() {
        val calibrated = BatteryHealthSummaryMapper.map(
            estimatedCapacityMah = 4_300,
            healthPercentage = 86f,
            designCapacityMah = 5_000
        )
        assertEquals("86%", WidgetTelemetryFormatter.sohValue(calibrated?.healthPercentage))
        assertEquals("--%", WidgetTelemetryFormatter.sohValue(null))
        assertEquals("--%", WidgetTelemetryFormatter.sohValue(
            BatteryHealthSummaryMapper.map(0, 0f, 5_000)?.healthPercentage
        ))
    }

    @Test
    fun companionSohMetricIncludesItsDiagnosticLabel() {
        val snapshot = WidgetTelemetrySnapshot(sohPercent = 95f, temperatureCelsius = 32.5f)
        assertEquals("SOH 95%", WidgetTelemetryFormatter.companionMetricValue(WidgetMetric.SOH_PERCENT, snapshot))
        assertEquals("32.5 °C", WidgetTelemetryFormatter.companionMetricValue(WidgetMetric.TEMPERATURE_C, snapshot))
        assertEquals("95%", WidgetTelemetryFormatter.metricValue(WidgetMetric.SOH_PERCENT, snapshot))
    }

    @Test
    fun benchmarkFallbackUsesStandbyLabelAndThirtyDayAction() {
        val empty = WidgetBenchmarkSnapshot()
        assertEquals("Siaga Benchmark", WidgetTelemetryFormatter.chargerRank(empty))
        assertEquals("Uji 30d", WidgetTelemetryFormatter.benchmarkActionLabel(empty))
        assertNull(empty.topChargerName)
        assertEquals("#1 Profile 1", WidgetTelemetryFormatter.chargerRank(WidgetBenchmarkSnapshot("Profile 1")))
    }
    @Test
    fun batteryStatusMetricUsesAndroidStatusAndDoesNotInferFullFromPercentage() {
        val charging = WidgetTelemetrySnapshot(
            batteryPercent = 84,
            batteryChargeStatus = com.superdenot.powerguard.domain.model.BatteryChargeStatus.CHARGING,
            isChargingStatusAvailable = true
        )
        val discharging = charging.copy(
            batteryPercent = 27,
            batteryChargeStatus = com.superdenot.powerguard.domain.model.BatteryChargeStatus.DISCHARGING
        )
        val full = charging.copy(
            batteryPercent = 100,
            batteryChargeStatus = com.superdenot.powerguard.domain.model.BatteryChargeStatus.FULL
        )
        val unavailable = charging.copy(isChargingStatusAvailable = false)
        assertEquals("84% · Charging", WidgetTelemetryFormatter.metricValue(WidgetMetric.BATTERY_STATUS, charging))
        assertEquals("27% · Discharging", WidgetTelemetryFormatter.metricValue(WidgetMetric.BATTERY_STATUS, discharging))
        assertEquals("100% · Full", WidgetTelemetryFormatter.metricValue(WidgetMetric.BATTERY_STATUS, full))
        assertEquals("84% · Unknown", WidgetTelemetryFormatter.metricValue(WidgetMetric.BATTERY_STATUS, unavailable))
    }

    @Test
    fun compactEtaLabelsAndDischargingBatteryEtaShareTheStoredSnapshotValue() {
        val discharging = WidgetTelemetrySnapshot(
            batteryChargeStatus = com.superdenot.powerguard.domain.model.BatteryChargeStatus.DISCHARGING,
            isChargingStatusAvailable = true,
            dischargingEtaMinutes = 445L,
            dischargingEtaUpdatedAtMillis = System.currentTimeMillis()
        )
        assertEquals("Estimasi Penuh", WidgetTelemetryFormatter.metricLabel(WidgetMetric.CHARGING_ETA, compact = true))
        assertEquals("Estimasi Pakai", WidgetTelemetryFormatter.metricLabel(WidgetMetric.BATTERY_ETA, compact = true))
        assertEquals("~7j 25m", WidgetTelemetryFormatter.batteryEta(discharging))
        assertEquals("Nonaktif", WidgetTelemetryFormatter.chargingEta(discharging))
        assertEquals("Nonaktif", WidgetTelemetryFormatter.chargingEta(
            discharging.copy(batteryChargeStatus = com.superdenot.powerguard.domain.model.BatteryChargeStatus.NOT_CHARGING)
        ))
    }

    @Test
    fun widgetTelemetryEventsKeepsDischargingIdleQuietAndResumesOnFreshSamples() = runTest {
        val source = MutableStateFlow(
            LiveBatteryState(
                isCharging = true,
                batteryChargeStatus = com.superdenot.powerguard.domain.model.BatteryChargeStatus.CHARGING
            )
        )
        val received = mutableListOf<WidgetTelemetryEvent>()
        val job = launch { source.widgetTelemetryEvents(sampleIntervalMs = 100L).collect { received += it } }
        runCurrent()
        assertEquals(1, received.size)

        source.value = source.value.copy(
            isCharging = false,
            batteryChargeStatus = com.superdenot.powerguard.domain.model.BatteryChargeStatus.DISCHARGING
        )
        runCurrent()
        assertEquals(2, received.size)
        assertEquals(com.superdenot.powerguard.domain.model.BatteryChargeStatus.DISCHARGING, received.last().state.batteryChargeStatus)

        advanceTimeBy(500L)
        runCurrent()
        assertEquals("Transition replay is not a fresh sample", 2, received.size)

        source.value = source.value.copy(currentMa = -958, powerWatt = -3.51f)
        advanceTimeBy(100L)
        runCurrent()
        assertEquals("A fresh discharging sensor update must be emitted", 3, received.size)
        assertEquals(-958, received.last().state.currentMa)
        assertEquals(-3.51f, received.last().state.powerWatt, 0.001f)
        job.cancel()
    }

    @Test
    fun widgetSnapshotStoreSerializesReadModifyWriteAcrossInstances() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences(WidgetSnapshotStore.PREFERENCES_NAME, Context.MODE_PRIVATE)
            .edit().clear().commit()
        val stores = listOf(WidgetSnapshotStore(context), WidgetSnapshotStore(context))
        val executor = Executors.newFixedThreadPool(4)
        val ready = CountDownLatch(4)
        val start = CountDownLatch(1)
        repeat(4) { worker ->
            executor.execute {
                ready.countDown()
                start.await()
                repeat(20) { index ->
                    val value = worker * 100 + index
                    stores[worker % stores.size].updateTelemetry(
                        WidgetTelemetrySnapshot(currentMa = value, powerWatt = value / 100f)
                    )
                }
            }
        }
        assertTrue(ready.await(5, TimeUnit.SECONDS))
        start.countDown()
        executor.shutdown()
        assertTrue(executor.awaitTermination(10, TimeUnit.SECONDS))
        val snapshot = stores.first().readSnapshot().telemetry
        assertEquals(WidgetTelemetrySnapshot.MAX_SPARKLINE_SAMPLES,
            snapshot.sparklineSamples[WidgetMetric.CURRENT_MA.name]?.size)
        assertEquals(WidgetTelemetrySnapshot.MAX_SPARKLINE_SAMPLES,
            snapshot.sparklineSamples[WidgetMetric.POWER_W.name]?.size)
    }


    @Test
    fun widgetSnapshotStoreAcceptsFreshSampleThatDetectsChargingTransitionAndRejectsDuplicates() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences(WidgetSnapshotStore.PREFERENCES_NAME, Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        val store = WidgetSnapshotStore(context)
        store.updateTelemetry(
            WidgetTelemetrySnapshot(isCharging = false, isPowerConnected = false,
                batteryChargeStatus = BatteryChargeStatus.NOT_CHARGING),
            sampleElapsedRealtime = 10_000L, nowElapsedRealtime = 10_100L
        )
        store.updateTelemetry(
            WidgetTelemetrySnapshot(currentMa = 520, powerWatt = 2.1f, isCharging = true,
                isPowerConnected = true, batteryChargeStatus = BatteryChargeStatus.CHARGING),
            sampleElapsedRealtime = 11_000L, nowElapsedRealtime = 11_050L
        )
        val accepted = store.readSnapshot().telemetry
        assertEquals(520, accepted.currentMa)
        assertEquals(2.1f, accepted.powerWatt!!, 0f)
        assertTrue(accepted.isCharging)
        assertEquals(11_000L, prefs.getLong("last_transition_elapsed_realtime", -1L))
        assertTrue(!prefs.getBoolean("recovery_refresh_pending", true))
        store.updateTelemetry(
            WidgetTelemetrySnapshot(currentMa = 540, powerWatt = 2.2f, isCharging = true,
                isPowerConnected = true, batteryChargeStatus = BatteryChargeStatus.CHARGING),
            sampleElapsedRealtime = 11_100L, nowElapsedRealtime = 11_200L
        )
        assertEquals(540, store.readSnapshot().telemetry.currentMa)
        assertEquals(2.2f, store.readSnapshot().telemetry.powerWatt!!, 0f)
        assertEquals(11_000L, prefs.getLong("last_transition_elapsed_realtime", -1L))
        store.updateTelemetry(
            WidgetTelemetrySnapshot(currentMa = 99, powerWatt = 0.4f, isCharging = false,
                isPowerConnected = false, batteryChargeStatus = BatteryChargeStatus.NOT_CHARGING),
            sampleElapsedRealtime = 10_999L, nowElapsedRealtime = 11_300L
        )
        assertEquals(540, store.readSnapshot().telemetry.currentMa)
        assertEquals(2.2f, store.readSnapshot().telemetry.powerWatt!!, 0f)
        assertTrue(store.readSnapshot().telemetry.isCharging)
        assertEquals(11_000L, prefs.getLong("last_transition_elapsed_realtime", -1L))
    }

    @Test
    fun widgetSnapshotStoreRejectsInflightStaleSampleAfterBatteryBroadcastThenConsumesRecoveryOnce() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences(WidgetSnapshotStore.PREFERENCES_NAME, Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        val store = WidgetSnapshotStore(context)
        store.updateTelemetry(
            WidgetTelemetrySnapshot(currentMa = -300, powerWatt = -1.1f, isCharging = false,
                isPowerConnected = false, batteryChargeStatus = BatteryChargeStatus.DISCHARGING),
            sampleElapsedRealtime = 10_000L, nowElapsedRealtime = 10_050L
        )
        store.updateBatteryStatus(71, BatteryChargeStatus.CHARGING, true, true, nowElapsedRealtime = 20_000L)
        val markerBeforeStale = prefs.getLong("last_transition_elapsed_realtime", -1L)
        store.updateTelemetry(
            WidgetTelemetrySnapshot(currentMa = -450, powerWatt = -1.7f, isCharging = false,
                isPowerConnected = false, batteryChargeStatus = BatteryChargeStatus.DISCHARGING),
            sampleElapsedRealtime = 19_999L, nowElapsedRealtime = 20_100L
        )
        val afterStale = store.readSnapshot().telemetry
        assertTrue(!afterStale.isCharging)
        assertNull(afterStale.currentMa)
        assertNull(afterStale.powerWatt)
        assertEquals(markerBeforeStale, prefs.getLong("last_transition_elapsed_realtime", -1L))
        assertTrue(prefs.getBoolean("recovery_refresh_pending", false))
        store.updateTelemetry(
            WidgetTelemetrySnapshot(currentMa = 610, powerWatt = 2.4f, isCharging = true,
                isPowerConnected = true, batteryChargeStatus = BatteryChargeStatus.CHARGING),
            sampleElapsedRealtime = 20_001L, nowElapsedRealtime = 20_050L
        )
        val recovered = store.readSnapshot().telemetry
        assertEquals(610, recovered.currentMa)
        assertEquals(2.4f, recovered.powerWatt!!, 0f)
        assertTrue(recovered.isCharging)
        assertEquals(20_001L, prefs.getLong("last_transition_elapsed_realtime", -1L))
        assertTrue(!prefs.getBoolean("recovery_refresh_pending", true))
        store.updateBatteryStatus(71, BatteryChargeStatus.CHARGING, true, true, nowElapsedRealtime = 20_151L)
        assertEquals(20_001L, prefs.getLong("last_transition_elapsed_realtime", -1L))
        assertTrue(!prefs.getBoolean("recovery_refresh_pending", true))
    }

    @Test
    fun widgetSnapshotStoreTransitionRecoveryIsSingleShotAndThrottleReturnsToSteadyState() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences(WidgetSnapshotStore.PREFERENCES_NAME, Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        val store = WidgetSnapshotStore(context)
        store.updateTelemetry(
            WidgetTelemetrySnapshot(isCharging = false, isPowerConnected = false,
                batteryChargeStatus = BatteryChargeStatus.NOT_CHARGING),
            sampleElapsedRealtime = 1_000L, nowElapsedRealtime = 1_050L
        )
        store.updateTelemetry(
            WidgetTelemetrySnapshot(currentMa = 400, powerWatt = 1.5f, isCharging = true,
                isPowerConnected = true, batteryChargeStatus = BatteryChargeStatus.CHARGING),
            sampleElapsedRealtime = 2_000L, nowElapsedRealtime = 2_050L
        )
        assertTrue(!prefs.getBoolean("recovery_refresh_pending", true))
        assertEquals(2_000L, prefs.getLong("last_transition_elapsed_realtime", -1L))
        val dispatcherClock = android.os.SystemClock.elapsedRealtime()
        WidgetRefreshDispatcher.shouldDispatchAt(dispatcherClock, isCharging = false)
        prefs.edit().clear().commit()
        store.updateTelemetry(
            WidgetTelemetrySnapshot(isCharging = false, isPowerConnected = false,
                batteryChargeStatus = BatteryChargeStatus.NOT_CHARGING),
            sampleElapsedRealtime = dispatcherClock + 1L, nowElapsedRealtime = dispatcherClock + 2L
        )
        store.updateTelemetry(
            WidgetTelemetrySnapshot(currentMa = 400, powerWatt = 1.5f, isCharging = true,
                isPowerConnected = true, batteryChargeStatus = BatteryChargeStatus.CHARGING),
            sampleElapsedRealtime = dispatcherClock + 3L, nowElapsedRealtime = dispatcherClock + 4L
        )
        assertTrue(!prefs.getBoolean("recovery_refresh_pending", true))
        assertTrue(!WidgetRefreshDispatcher.shouldDispatchAt(dispatcherClock + 104L, isCharging = true))
        assertTrue(WidgetRefreshDispatcher.shouldDispatchAt(dispatcherClock + 2_504L, isCharging = true))
    }

    @Test
    fun widgetSnapshotStoreSupportsChargingAndNotChargingStatusTransitions() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences(WidgetSnapshotStore.PREFERENCES_NAME, Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        val store = WidgetSnapshotStore(context)
        store.updateTelemetry(
            WidgetTelemetrySnapshot(currentMa = 800, powerWatt = 3f, isCharging = true,
                isPowerConnected = true, batteryChargeStatus = BatteryChargeStatus.CHARGING),
            sampleElapsedRealtime = 1_000L, nowElapsedRealtime = 1_010L
        )
        store.updateTelemetry(
            WidgetTelemetrySnapshot(currentMa = 0, powerWatt = 0f, isCharging = false,
                isPowerConnected = true, batteryChargeStatus = BatteryChargeStatus.NOT_CHARGING),
            sampleElapsedRealtime = 2_000L, nowElapsedRealtime = 2_010L
        )
        assertEquals(BatteryChargeStatus.NOT_CHARGING, store.readSnapshot().telemetry.batteryChargeStatus)
        assertTrue(!store.readSnapshot().telemetry.isCharging)
        assertEquals(0, store.readSnapshot().telemetry.currentMa)
        assertEquals(2_000L, prefs.getLong("last_transition_elapsed_realtime", -1L))
        store.updateTelemetry(
            WidgetTelemetrySnapshot(currentMa = 750, powerWatt = 2.8f, isCharging = true,
                isPowerConnected = true, batteryChargeStatus = BatteryChargeStatus.CHARGING),
            sampleElapsedRealtime = 3_000L, nowElapsedRealtime = 3_010L
        )
        assertEquals(BatteryChargeStatus.CHARGING, store.readSnapshot().telemetry.batteryChargeStatus)
        assertTrue(store.readSnapshot().telemetry.isCharging)
        assertEquals(750, store.readSnapshot().telemetry.currentMa)
        assertEquals(3_000L, prefs.getLong("last_transition_elapsed_realtime", -1L))
    }

    @Test
    fun widgetSnapshotStoreAcceptsValidZeroCurrentAtFullStatus() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences(WidgetSnapshotStore.PREFERENCES_NAME, Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        val store = WidgetSnapshotStore(context)
        store.updateTelemetry(
            WidgetTelemetrySnapshot(currentMa = 900, powerWatt = 3.4f, isCharging = true,
                isPowerConnected = true, batteryChargeStatus = BatteryChargeStatus.CHARGING),
            sampleElapsedRealtime = 1_000L, nowElapsedRealtime = 1_010L
        )
        // Android FULL is terminal, not active charging; measured zero differs from unavailable null.
        store.updateTelemetry(
            WidgetTelemetrySnapshot(currentMa = 0, powerWatt = 0f, isCharging = false,
                isPowerConnected = true, batteryChargeStatus = BatteryChargeStatus.FULL),
            sampleElapsedRealtime = 2_000L, nowElapsedRealtime = 2_010L
        )
        val full = store.readSnapshot().telemetry
        assertEquals(BatteryChargeStatus.FULL, full.batteryChargeStatus)
        assertTrue(!full.isCharging)
        assertTrue(full.isPowerConnected)
        assertEquals(0, full.currentMa)
        assertEquals(0f, full.powerWatt!!, 0f)
        assertNull(full.voltageMv)
    }

    @Test
    fun widgetSnapshotStorePercentOnlyBatteryUpdatePreservesElectricalTelemetry() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences(WidgetSnapshotStore.PREFERENCES_NAME, Context.MODE_PRIVATE)
            .edit().clear().commit()
        val store = WidgetSnapshotStore(context)
        store.updateTelemetry(
            WidgetTelemetrySnapshot(currentMa = 525, powerWatt = 2.0f, isCharging = true,
                isPowerConnected = true, batteryChargeStatus = BatteryChargeStatus.CHARGING),
            sampleElapsedRealtime = 1_000L, nowElapsedRealtime = 1_010L
        )
        store.updateBatteryStatus(62, BatteryChargeStatus.CHARGING, true, true, nowElapsedRealtime = 1_500L)
        val updated = store.readSnapshot().telemetry
        assertEquals(62, updated.batteryPercent)
        assertEquals(525, updated.currentMa)
        assertEquals(2.0f, updated.powerWatt!!, 0f)
        assertTrue(updated.isCharging)
    }

    @Test
    fun widgetSnapshotStoreStartupUnknownAcceptsFirstValidTelemetrySample() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences(WidgetSnapshotStore.PREFERENCES_NAME, Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        val store = WidgetSnapshotStore(context)
        assertEquals(BatteryChargeStatus.UNKNOWN, store.readSnapshot().telemetry.batteryChargeStatus)
        assertTrue(!store.readSnapshot().telemetry.isCharging)
        store.updateTelemetry(
            WidgetTelemetrySnapshot(currentMa = 310, powerWatt = 1.2f, isCharging = false,
                isPowerConnected = false, batteryChargeStatus = BatteryChargeStatus.UNKNOWN),
            sampleElapsedRealtime = 1_000L, nowElapsedRealtime = 1_050L
        )
        assertEquals(310, store.readSnapshot().telemetry.currentMa)
        assertEquals(1.2f, store.readSnapshot().telemetry.powerWatt!!, 0f)
        assertEquals(BatteryChargeStatus.UNKNOWN, store.readSnapshot().telemetry.batteryChargeStatus)
    }

    @Test
    fun widgetSnapshotStoreReadsLegacyPreferencesWithoutTransitionKeys() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences(WidgetSnapshotStore.PREFERENCES_NAME, Context.MODE_PRIVATE)
        prefs.edit().clear()
            .putInt("battery_percent", 58)
            .putInt("current_ma", 450)
            .putInt("voltage_mv", 3_900)
            .putFloat("power_watt", 1.7f)
            .putBoolean("is_charging", true)
            .putBoolean("power_connected", true)
            .putString("battery_status", BatteryChargeStatus.CHARGING.name)
            .commit()
        assertTrue(!prefs.contains("last_transition_elapsed_realtime"))
        assertTrue(!prefs.contains("recovery_refresh_pending"))
        val store = WidgetSnapshotStore(context)
        store.updateTelemetry(
            WidgetTelemetrySnapshot(currentMa = 470, powerWatt = 1.8f, isCharging = true,
                isPowerConnected = true, batteryChargeStatus = BatteryChargeStatus.CHARGING),
            sampleElapsedRealtime = 5_000L, nowElapsedRealtime = 5_100L
        )
        assertEquals(470, store.readSnapshot().telemetry.currentMa)
        assertEquals(1.8f, store.readSnapshot().telemetry.powerWatt!!, 0f)
    }

}
