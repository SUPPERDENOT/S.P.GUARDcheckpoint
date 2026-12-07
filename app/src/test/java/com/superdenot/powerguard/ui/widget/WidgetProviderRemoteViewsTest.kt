package com.superdenot.powerguard.ui.widget

import android.Manifest
import android.app.Application
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.view.View
import android.view.ViewGroup
import android.os.Looper
import org.xmlpull.v1.XmlPullParser
import android.widget.FrameLayout
import android.widget.ImageView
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

    private fun render(
        provider: InstrumentWidgetProvider,
        id: Int = AppWidgetManager.INVALID_APPWIDGET_ID,
        config: WidgetConfig = WidgetConfig()
    ): View = provider.createRemoteViews(context, snapshot, id, config).apply(context, FrameLayout(context))

    private fun setWidgetOptions(id: Int, provider: Class<*>, width: Int, height: Int) {
        val manager = AppWidgetManager.getInstance(context)
        manager.bindAppWidgetIdIfAllowed(id, ComponentName(context, provider))
        manager.updateAppWidgetOptions(id, android.os.Bundle().apply {
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, width)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, height)
        })
    }

    private fun collectTextValues(view: View): List<String> = when (view) {
        is TextView -> listOf(view.text.toString())
        is ViewGroup -> (0 until view.childCount).flatMap { collectTextValues(view.getChildAt(it)) }
        else -> emptyList()
    }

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
                        assertEquals("Runtime widget text must use end ellipsis", 3, parser.getAttributeIntValue(androidNs, "ellipsize", -1))
                        val viewId = parser.getAttributeValue(androidNs, "id").orEmpty()
                        if (viewId.contains("matrix_metric_")) {
                            assertEquals("Matrix metric slots must allow two bounded lines", 2, parser.getAttributeIntValue(androidNs, "maxLines", -1))
                        }
                        if (viewId.endsWith("hud_battery_status") || viewId.endsWith("hud_metric_line")) {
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

    @Test fun bentoHubDistinguishesDisabledBluetoothFromAnEmptyConnectedDeviceList() {
        shadowOf(context.applicationContext as Application).grantPermissions(Manifest.permission.BLUETOOTH_CONNECT)
        BluetoothAccessorySnapshotStore(context).write(
            BluetoothAccessorySnapshot(
                updatedAtMillis = System.currentTimeMillis(),
                permissionGranted = true,
                adapterEnabled = false
            )
        )
        val view = render(BentoDeckWidgetProvider())
        assertEquals("Bluetooth nonaktif", view.findViewById<TextView>(R.id.hub_accessory_count).text.toString())
        assertEquals("Aktifkan Bluetooth untuk melihat aksesori", view.findViewById<TextView>(R.id.hub_empty_state).text.toString())
        assertEquals(View.GONE, view.findViewById<View>(R.id.hub_accessory_list).visibility)
    }

    @Test fun allProvidersRenderPersistedOutOfRangePercentAsUnavailable() {
        WidgetSnapshotStore(context).updateTelemetry(
            snapshot.telemetry.copy(
                batteryPercent = 101,
                powerWatt = Float.NaN,
                temperatureCelsius = Float.POSITIVE_INFINITY,
                sohPercent = Float.NaN
            )
        )
        val safeSnapshot = WidgetSnapshotStore(context).readSnapshot()
        val precision = PrecisionTelemetryWidgetProvider().createRemoteViews(context, safeSnapshot)
            .apply(context, FrameLayout(context))
        val tactical = TacticalHudWidgetProvider().createRemoteViews(context, safeSnapshot)
            .apply(context, FrameLayout(context))
        BluetoothAccessorySnapshotStore(context).write(
            BluetoothAccessorySnapshot(permissionGranted = true, adapterEnabled = true)
        )
        val bento = BentoDeckWidgetProvider().createRemoteViews(context, safeSnapshot)
            .apply(context, FrameLayout(context))
        val matrix = TelemetryMatrixWidgetProvider().createRemoteViews(context, safeSnapshot)
            .apply(context, FrameLayout(context))

        assertEquals("--%", precision.findViewById<TextView>(R.id.battery_percent).text.toString())
        assertEquals("--%", tactical.findViewById<TextView>(R.id.hud_battery_percent).text.toString())
        assertEquals("--%", bento.findViewById<TextView>(R.id.hub_phone_percent).text.toString())
        listOf(precision, tactical, bento, matrix).flatMap(::collectTextValues).forEach { value ->
            assertFalse(value.contains("NaN"))
            assertFalse(value.contains("Infinity"))
            assertFalse(value.contains("-1%"))
            assertFalse(value.contains("101%"))
            assertFalse(value.contains("0 mAh"))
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

    @Test fun tankGaugeSplitCardUsesBatteryPercentageAndMeasuredCompanionMetrics() {
        val view = render(PrecisionTelemetryWidgetProvider())
        assertEquals("84%", view.findViewById<TextView>(R.id.battery_percent).text.toString())
        assertEquals("Unknown", view.findViewById<TextView>(R.id.battery_status_line).text.toString())
        assertEquals("34.2°C", view.findViewById<TextView>(R.id.metric_line_one).text.toString())
        assertEquals("SOH 96%", view.findViewById<TextView>(R.id.metric_line_two).text.toString())
        assertEquals("--", view.findViewById<TextView>(R.id.battery_eta_line).text.toString())
        val tank = view.findViewById<View>(R.id.battery_tank)
        assertNotNull(tank)
        assertEquals(34f, tank.layoutParams.width / context.resources.displayMetrics.density, 0.5f)
        assertEquals(64f, tank.layoutParams.height / context.resources.displayMetrics.density, 0.5f)
        val content = (view as ViewGroup).getChildAt(3) as android.widget.LinearLayout
        assertEquals(android.widget.LinearLayout.HORIZONTAL, content.orientation)
        assertEquals(R.id.battery_tank, (content.getChildAt(1) as ViewGroup).getChildAt(0).id)
        assertTrue(view.findViewById<TextView>(R.id.battery_updated_at).text.toString().matches(Regex("\\d{2}:\\d{2}|--:--")))
    }

    @Test fun tacticalStatusStripShowsConfiguredCompanionMetricsAndTwoStatusRows() {
        val config = WidgetConfig(
            metricOrder = listOf(WidgetMetric.POWER_W, WidgetMetric.VOLTAGE_V),
            visibleMetrics = setOf(WidgetMetric.POWER_W, WidgetMetric.VOLTAGE_V)
        )
        val view = render(TacticalHudWidgetProvider(), config = config)
        assertEquals("84%", view.findViewById<TextView>(R.id.hud_battery_percent).text.toString())
        assertTrue(view.findViewById<TextView>(R.id.hud_battery_status).text.toString().contains("mA"))
        assertTrue(view.findViewById<TextView>(R.id.hud_metric_line).text.toString().contains("W"))
        assertTrue(view.findViewById<TextView>(R.id.hud_metric_line).text.toString().contains("V"))
        val tank = view.findViewById<View>(R.id.hud_battery_tank)
        assertNotNull(tank)
        assertEquals(14f, tank.layoutParams.width / context.resources.displayMetrics.density, 0.5f)
        assertEquals(26f, tank.layoutParams.height / context.resources.displayMetrics.density, 0.5f)
    }

    @Test fun deviceTwsHubShowsPermissionGuidanceAndDoesNotInventAccessoryBattery() {
        shadowOf(context.applicationContext as Application).denyPermissions(Manifest.permission.BLUETOOTH_CONNECT)
        BluetoothAccessorySnapshotStore(context).write(BluetoothAccessorySnapshot(permissionGranted = false))
        val view = render(BentoDeckWidgetProvider())
        assertEquals("84%", view.findViewById<TextView>(R.id.hub_phone_percent).text.toString())
        assertEquals("", view.findViewById<TextView>(R.id.hub_phone_icon).text.toString())
        assertEquals(View.GONE, view.findViewById<View>(R.id.hub_phone_icon).visibility)
        assertEquals("Refresh", view.findViewById<TextView>(R.id.hub_refresh_button).text.toString())
        assertEquals(View.VISIBLE, view.findViewById<View>(R.id.hub_accessory_count).visibility)
        assertEquals("Perangkat Terkoneksi · status tidak tersedia", view.findViewById<TextView>(R.id.hub_accessory_count).text.toString())
        assertTrue(view.findViewById<TextView>(R.id.hub_empty_state).text.toString().contains("Izinkan Bluetooth"))
        assertEquals(View.VISIBLE, view.findViewById<View>(R.id.hub_accessory_count).visibility)
        assertEquals(View.GONE, view.findViewById<View>(R.id.hub_accessory_list).visibility)
    }

    @Test fun deviceTwsHubShowsZeroCountWhenBluetoothPermissionIsGrantedAndNoAccessoriesExist() {
        shadowOf(context.applicationContext as Application).grantPermissions(Manifest.permission.BLUETOOTH_CONNECT)
        BluetoothAccessorySnapshotStore(context).write(BluetoothAccessorySnapshot(permissionGranted = true))
        val view = render(BentoDeckWidgetProvider())
        assertEquals(View.VISIBLE, view.findViewById<View>(R.id.hub_accessory_count).visibility)
        assertEquals("Perangkat Terkoneksi · 0 perangkat", view.findViewById<TextView>(R.id.hub_accessory_count).text.toString())
        assertEquals(View.VISIBLE, view.findViewById<View>(R.id.hub_empty_state).visibility)
    }

    @Test fun deviceTwsHubShowsSingleAccessoryAsDetailedCard() {
        shadowOf(context.applicationContext as Application).grantPermissions(Manifest.permission.BLUETOOTH_CONNECT)
        BluetoothAccessorySnapshotStore(context).write(BluetoothAccessorySnapshot(
            accessories = listOf(BluetoothAccessory("Wireless Earbuds", "Audio", 75, "HEADSET")),
            updatedAtMillis = 1_700_000_000_000L, permissionGranted = true
        ))
        val view = render(BentoDeckWidgetProvider())
        assertEquals(View.GONE, view.findViewById<View>(R.id.hub_accessory_list).visibility)
        assertEquals(View.VISIBLE, view.findViewById<View>(R.id.hub_accessory_single).visibility)
        assertEquals("75%", view.findViewById<TextView>(R.id.hub_accessory_single_percent).text.toString())
        assertEquals("Wireless Earbuds", view.findViewById<TextView>(R.id.hub_accessory_single_name).text.toString())
        assertEquals("Tersambung · Audio Bluetooth", view.findViewById<TextView>(R.id.hub_accessory_single_detail).text.toString())
        assertEquals(View.VISIBLE, view.findViewById<View>(R.id.hub_accessory_status_badge).visibility)
        assertEquals(View.GONE, view.findViewById<View>(R.id.hub_empty_state).visibility)
    }

    @Test fun deviceTwsHubRendersTwoThreeFourAndFiveDeviceLayouts() {
        shadowOf(context.applicationContext as Application).grantPermissions(Manifest.permission.BLUETOOTH_CONNECT)
        for (count in listOf(2, 3, 4, 5)) {
            BluetoothAccessorySnapshotStore(context).write(BluetoothAccessorySnapshot(
                accessories = (1..count).map { BluetoothAccessory("Device $it", "Audio", 70, "HEADSET") },
                permissionGranted = true
            ))
            val view = render(BentoDeckWidgetProvider())
            assertEquals(View.VISIBLE, view.findViewById<View>(R.id.hub_accessory_list).visibility)
            assertEquals(View.GONE, view.findViewById<View>(R.id.hub_accessory_single).visibility)
            val expected = if (count > 4) 4 else count
            val visible = listOf(R.id.hub_accessory_1_container, R.id.hub_accessory_2_container,
                R.id.hub_accessory_3_container, R.id.hub_accessory_4_container)
                .count { view.findViewById<View>(it).visibility == View.VISIBLE }
            assertEquals(expected, visible)
            if (count == 5) assertEquals("+2", view.findViewById<TextView>(R.id.hub_accessory_4_name).text.toString())
        }
    }

    @Test fun hostPhoneGlyphLivesInsideTheSixtyDpRing() {
        val view = render(BentoDeckWidgetProvider())
        assertEquals(R.id.hub_phone_ring_container, (view.findViewById<View>(R.id.hub_phone_icon).parent as View).id)
    }

    @Test fun bentoHubUsesWeightedRowsAndASeparateDividerForVerticalResize() {
        val view = render(BentoDeckWidgetProvider())
        val phone = view.findViewById<View>(R.id.hub_phone_section)
        val accessory = view.findViewById<View>(R.id.hub_accessory_section)
        val phoneParams = phone.layoutParams as android.widget.LinearLayout.LayoutParams
        val accessoryParams = accessory.layoutParams as android.widget.LinearLayout.LayoutParams
        assertEquals(1f, phoneParams.weight, 0f)
        assertEquals(1f, accessoryParams.weight, 0f)
        assertEquals(1f, view.findViewById<View>(R.id.hub_section_divider).layoutParams.height / context.resources.displayMetrics.density, 0.5f)
        assertEquals(android.text.TextUtils.TruncateAt.END, view.findViewById<TextView>(R.id.hub_refresh_button).ellipsize)
    }

    @Test fun deviceTwsHubUsesSixtyTwoDpPhoneRingAndFortyFourDpSingleAccessoryRing() {
        shadowOf(context.applicationContext as Application).grantPermissions(Manifest.permission.BLUETOOTH_CONNECT)
        BluetoothAccessorySnapshotStore(context).write(
            BluetoothAccessorySnapshot(
                accessories = listOf(BluetoothAccessory("TWS", "Audio", 100, "HEADSET")),
                updatedAtMillis = System.currentTimeMillis(),
                permissionGranted = true
            )
        )
        val view = render(BentoDeckWidgetProvider())
        val phoneRing = view.findViewById<View>(R.id.hub_phone_ring)
        val accessoryRing = view.findViewById<View>(R.id.hub_accessory_single_ring)
        assertEquals(62f, phoneRing.layoutParams.width / context.resources.displayMetrics.density, 0.5f)
        assertEquals(44f, accessoryRing.layoutParams.width / context.resources.displayMetrics.density, 0.5f)
    }

    @Test fun multiDeviceGridUsesFortyDpRings() {
        shadowOf(context.applicationContext as Application).grantPermissions(Manifest.permission.BLUETOOTH_CONNECT)
        BluetoothAccessorySnapshotStore(context).write(BluetoothAccessorySnapshot(
            accessories = listOf(BluetoothAccessory("A", "Audio", 90), BluetoothAccessory("B", "Audio", 80)),
            permissionGranted = true
        ))
        val view = render(BentoDeckWidgetProvider())
        assertEquals(40f, view.findViewById<View>(R.id.hub_accessory_1_ring).layoutParams.width /
            context.resources.displayMetrics.density, 0.5f)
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

    @Test fun telemetryMatrixRendersOnlyFourConfiguredMetricsAndSnapshotTimestamp() {
        val config = WidgetConfig(
            metricOrder = listOf(WidgetMetric.TEMPERATURE_C, WidgetMetric.VOLTAGE_V, WidgetMetric.CURRENT_MA, WidgetMetric.SOH_PERCENT),
            visibleMetrics = setOf(WidgetMetric.TEMPERATURE_C, WidgetMetric.VOLTAGE_V, WidgetMetric.CURRENT_MA, WidgetMetric.SOH_PERCENT)
        )
        val view = render(TelemetryMatrixWidgetProvider(), config = config)
        assertEquals("34.2°C", view.findViewById<TextView>(R.id.matrix_metric_1_value).text.toString())
        assertEquals("4.12 V", view.findViewById<TextView>(R.id.matrix_metric_2_value).text.toString())
        assertEquals("+1850 mA", view.findViewById<TextView>(R.id.matrix_metric_3_value).text.toString())
        assertEquals("96%", view.findViewById<TextView>(R.id.matrix_metric_4_value).text.toString())
        (1..4).forEach { index ->
            assertEquals(View.VISIBLE, view.findViewById<View>(listOf(
                R.id.matrix_metric_1_label, R.id.matrix_metric_2_label, R.id.matrix_metric_3_label, R.id.matrix_metric_4_label
            )[index - 1]).visibility)
            assertEquals(View.VISIBLE, view.findViewById<View>(listOf(
                R.id.matrix_metric_1_value, R.id.matrix_metric_2_value, R.id.matrix_metric_3_value, R.id.matrix_metric_4_value
            )[index - 1]).visibility)
        }
        assertTrue(view.findViewById<TextView>(R.id.matrix_updated_at).text.toString().matches(Regex("\\d{2}:\\d{2}")))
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
        val missingTemperature = snapshot.copy(
            telemetry = snapshot.telemetry.copy(temperatureCelsius = null)
        )
        val config = WidgetConfig(
            metricOrder = listOf(WidgetMetric.TEMPERATURE_C, WidgetMetric.SOH_PERCENT),
            visibleMetrics = setOf(WidgetMetric.TEMPERATURE_C, WidgetMetric.SOH_PERCENT)
        )
        val view = PrecisionTelemetryWidgetProvider()
            .createRemoteViews(context, missingTemperature, AppWidgetManager.INVALID_APPWIDGET_ID, config)
            .apply(context, FrameLayout(context))
        val temperatureValue = view.findViewById<TextView>(R.id.metric_line_one).text.toString()
        assertEquals("—°C", temperatureValue)
        assertEquals("SOH 96%", view.findViewById<TextView>(R.id.metric_line_two).text.toString())
        assertFalse(temperatureValue.contains("Suhu"))
    }

    @Test fun widgetGaugeOutlinesUseAdaptiveDarkAndLightTokens() {
        assertEquals(0xFF94A3B8.toInt(), WidgetPalette.fallback().copy(isDark = true).instrumentGaugeOutline())
        assertEquals(0xFF64748B.toInt(), WidgetPalette.fallback().copy(isDark = false).instrumentGaugeOutline())
    }

    @Test fun configurationPreviewAppliesTheSamePrecisionResizeScaleAsLauncher() {
        val id = 951
        setWidgetOptions(id, PrecisionTelemetryWidgetProvider::class.java, 280, 146)
        val provider = PrecisionTelemetryWidgetProvider()
        val views = provider.createRemoteViews(context, snapshot, id, WidgetConfig())
        provider.applyPreviewResizeScale(context, id, views)
        val view = views.apply(context, FrameLayout(context))
        val tank = view.findViewById<View>(R.id.battery_tank)
        val density = context.resources.displayMetrics.density
        assertEquals(52f, tank.layoutParams.width / density, 0.5f)
        assertEquals(96f, tank.layoutParams.height / density, 0.5f)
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

        val receiver = PrecisionTelemetryWidgetProvider()
        context.registerReceiver(
            receiver,
            IntentFilter(AppWidgetManager.ACTION_APPWIDGET_DELETED),
            Context.RECEIVER_EXPORTED
        )
        try {
            val deleteIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_DELETED)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, 901)
            context.sendBroadcast(deleteIntent)
            shadowOf(Looper.getMainLooper()).idle()
        } finally {
            context.unregisterReceiver(receiver)
        }

        val deadline = System.currentTimeMillis() + 5_000L
        while (store.read(901) != WidgetConfig() && System.currentTimeMillis() < deadline) {
            delay(25L)
        }
        assertEquals(WidgetConfig(), store.read(901))
        assertEquals(retainedConfig.normalized(), store.read(902))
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
        assertEquals("Charging • +2500 mA", tactical.findViewById<TextView>(R.id.hud_battery_status).text.toString())
        assertEquals("~12j 45m", tactical.findViewById<TextView>(R.id.hud_metric_line).text.toString())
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
        assertEquals("CHG • +2500 mA", fullStrip.findViewById<TextView>(R.id.hud_battery_status).text.toString())
        val fullMatrix = TelemetryMatrixWidgetProvider()
            .createRemoteViews(context, full, AppWidgetManager.INVALID_APPWIDGET_ID, WidgetConfig())
            .apply(context, FrameLayout(context))
        assertEquals("4.35 V", fullMatrix.findViewById<TextView>(R.id.matrix_metric_2_value).text.toString())
        assertEquals("+2500 mA", fullMatrix.findViewById<TextView>(R.id.matrix_metric_3_value).text.toString())

        val precision = PrecisionTelemetryWidgetProvider().createRemoteViews(context, worst, AppWidgetManager.INVALID_APPWIDGET_ID, WidgetConfig()).apply(context, FrameLayout(context))
        assertEquals("100%", precision.findViewById<TextView>(R.id.battery_percent).text.toString())
        assertEquals("42.5°C", precision.findViewById<TextView>(R.id.metric_line_one).text.toString())
        assertEquals("SOH 96%", precision.findViewById<TextView>(R.id.metric_line_two).text.toString())
        assertEquals("Estimasi Penuh · Penuh", precision.findViewById<TextView>(R.id.battery_eta_line).text.toString())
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


    @Test fun tacticalHudUsesExactStringsAcrossTwoThreeAndFourColumnWidths() {
        val worst = snapshot.copy(telemetry = snapshot.telemetry.copy(
            batteryPercent = 99, currentMa = 2500, voltageMv = 4350, powerWatt = 18.5f,
            batteryChargeStatus = com.superdenot.powerguard.domain.model.BatteryChargeStatus.CHARGING,
            isChargingStatusAvailable = true, isPowerConnected = true, chargingEtaMinutes = 765L
        ))
        val provider = TacticalHudWidgetProvider()
        val cases = listOf(
            Triple(110, "CHG • +2500 mA", "~12j 45m"),
            Triple(180, "CHG • +2500 mA", "~12j 45m"),
            Triple(250, "Charging • +2500 mA", "~12j 45m")
        )
        cases.forEachIndexed { index, case ->
            val id = 700 + index
            setWidgetOptions(id, TacticalHudWidgetProvider::class.java, case.first, 40)
            val view = provider.createRemoteViews(context, worst, id, WidgetConfig()).apply(context, FrameLayout(context))
            assertEquals(case.second, view.findViewById<TextView>(R.id.hud_battery_status).text.toString())
            assertEquals(case.third, view.findViewById<TextView>(R.id.hud_metric_line).text.toString())
            val expectedGauge = when (case.first) { 110 -> 11 to 20; 180 -> 12 to 22; else -> 14 to 26 }
            val gauge = view.findViewById<View>(R.id.hud_battery_tank)
            val density = context.resources.displayMetrics.density
            assertEquals((if (case.first >= 250) 54f else 8f) * density,
                view.findViewById<View>(R.id.hud_content_row).paddingEnd.toFloat(), 0.5f)
            assertEquals(expectedGauge.first.toFloat(), gauge.layoutParams.width / density, 0.5f)
            assertEquals(expectedGauge.second.toFloat(), gauge.layoutParams.height / context.resources.displayMetrics.density, 0.5f)
            assertEquals(if (case.first < 250) View.GONE else View.VISIBLE, view.findViewById<View>(R.id.widget_settings_button).visibility)
        }
    }


    @Test fun telemetryMatrixPreservesSelectedEtaMetricAndUsesChargeStateLabels() {
        val config = WidgetConfig(
            metricOrder = listOf(WidgetMetric.CHARGING_ETA, WidgetMetric.CURRENT_MA, WidgetMetric.BATTERY_ETA, WidgetMetric.POWER_W),
            visibleMetrics = setOf(WidgetMetric.CHARGING_ETA, WidgetMetric.CURRENT_MA, WidgetMetric.BATTERY_ETA, WidgetMetric.POWER_W)
        )
        val charging = snapshot.copy(telemetry = snapshot.telemetry.copy(
            batteryChargeStatus = com.superdenot.powerguard.domain.model.BatteryChargeStatus.CHARGING,
            isChargingStatusAvailable = true, isPowerConnected = true, chargingEtaMinutes = 36L,
            isChargingEtaTracking = true
        ))
        val chargingView = TelemetryMatrixWidgetProvider()
            .createRemoteViews(context, charging, AppWidgetManager.INVALID_APPWIDGET_ID, config)
            .apply(context, FrameLayout(context))
        assertEquals("Est. Penuh", chargingView.findViewById<TextView>(R.id.matrix_metric_1_label).text.toString())
        assertEquals("~36m penuh", chargingView.findViewById<TextView>(R.id.matrix_metric_1_value).text.toString())
        assertEquals("Arus Baterai", chargingView.findViewById<TextView>(R.id.matrix_metric_2_label).text.toString())
        assertEquals("Est. Penuh", chargingView.findViewById<TextView>(R.id.matrix_metric_3_label).text.toString())

        val discharging = charging.copy(telemetry = charging.telemetry.copy(
            batteryChargeStatus = com.superdenot.powerguard.domain.model.BatteryChargeStatus.DISCHARGING,
            isPowerConnected = false, dischargingEtaMinutes = 90L,
            dischargingEtaUpdatedAtMillis = System.currentTimeMillis()
        ))
        val dischargingView = TelemetryMatrixWidgetProvider()
            .createRemoteViews(context, discharging, AppWidgetManager.INVALID_APPWIDGET_ID, config)
            .apply(context, FrameLayout(context))
        assertEquals("Est. Pakai", dischargingView.findViewById<TextView>(R.id.matrix_metric_1_label).text.toString())
        assertEquals("~1j 30m", dischargingView.findViewById<TextView>(R.id.matrix_metric_1_value).text.toString())
        assertEquals("Est. Pakai", dischargingView.findViewById<TextView>(R.id.matrix_metric_3_label).text.toString())
    }

    @Test fun compactWidgetFootprintsHideGearWhenItWouldOverlapCriticalTelemetry() {
        val manager = AppWidgetManager.getInstance(context)
        setWidgetOptions(810, TacticalHudWidgetProvider::class.java, 110, 40)
        setWidgetOptions(811, PrecisionTelemetryWidgetProvider::class.java, 110, 110)
        setWidgetOptions(812, TelemetryMatrixWidgetProvider::class.java, 180, 140)
        setWidgetOptions(813, BentoDeckWidgetProvider::class.java, 180, 140)
        assertEquals(View.GONE, TacticalHudWidgetProvider().createRemoteViews(context, snapshot, 810, WidgetConfig()).apply(context, FrameLayout(context)).findViewById<View>(R.id.widget_settings_button).visibility)
        assertEquals(View.GONE, PrecisionTelemetryWidgetProvider().createRemoteViews(context, snapshot, 811, WidgetConfig()).apply(context, FrameLayout(context)).findViewById<View>(R.id.widget_settings_button).visibility)
        assertEquals(View.GONE, TelemetryMatrixWidgetProvider().createRemoteViews(context, snapshot, 812, WidgetConfig()).apply(context, FrameLayout(context)).findViewById<View>(R.id.widget_settings_button).visibility)
        assertEquals(View.GONE, BentoDeckWidgetProvider().createRemoteViews(context, snapshot, 813, WidgetConfig()).apply(context, FrameLayout(context)).findViewById<View>(R.id.widget_settings_button).visibility)
    }


    @Test fun worstCaseValuesRemainUnellipsizedAtMinimumWidgetFootprints() {
        val worst = snapshot.copy(
            telemetry = snapshot.telemetry.copy(
                batteryPercent = 100, currentMa = 2500, voltageMv = 4350, powerWatt = 18.5f,
                temperatureCelsius = 42.5f,
                batteryChargeStatus = com.superdenot.powerguard.domain.model.BatteryChargeStatus.CHARGING,
                isCharging = true, isChargingStatusAvailable = true, isPowerConnected = true,
                chargingEtaMinutes = 765L, isChargingEtaTracking = true
            )
        )
        val matrixConfig = WidgetConfig(
            metricOrder = listOf(WidgetMetric.CURRENT_MA, WidgetMetric.POWER_W, WidgetMetric.VOLTAGE_V, WidgetMetric.SOH_PERCENT),
            visibleMetrics = setOf(WidgetMetric.CURRENT_MA, WidgetMetric.POWER_W, WidgetMetric.VOLTAGE_V, WidgetMetric.SOH_PERCENT)
        )

        fun renderSized(
            provider: InstrumentWidgetProvider,
            id: Int,
            widthDp: Int,
            heightDp: Int,
            config: WidgetConfig = WidgetConfig(),
            data: StoredWidgetSnapshot = worst
        ): View {
            setWidgetOptions(id, provider.javaClass, widthDp, heightDp)
            val remoteViews = provider.createRemoteViews(context, data, id, config)
            provider.applyPreviewResizeScale(context, id, remoteViews)
            val view = remoteViews.apply(context, FrameLayout(context))
            val widthPx = (widthDp * context.resources.displayMetrics.density).toInt()
            val heightPx = (heightDp * context.resources.displayMetrics.density).toInt()
            view.measure(
                View.MeasureSpec.makeMeasureSpec(widthPx, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(heightPx, View.MeasureSpec.EXACTLY)
            )
            view.layout(0, 0, widthPx, heightPx)
            return view
        }

        fun assertNoEllipsis(view: View, vararg ids: Int) {
            ids.forEach { id ->
                val text = view.findViewById<TextView>(id)
                assertNotNull("Expected TextView $id", text)
                if (text.visibility == View.VISIBLE) {
                    val layout = text.layout
                    assertNotNull("Expected measured layout for TextView $id", layout)
                    for (line in 0 until layout.lineCount) {
                        assertEquals("Unexpected ellipsis in TextView $id line $line: ${text.text}", 0, layout.getEllipsisCount(line))
                    }
                }
            }
        }

        // Tactical HUD: 2×1 minimum footprint.
        val tacticalEtaSnapshot = worst.copy(telemetry = worst.telemetry.copy(batteryPercent = 99))
        val tactical = renderSized(TacticalHudWidgetProvider(), 920, 110, 40, data = tacticalEtaSnapshot)
        assertEquals("CHG • +2500 mA", tactical.findViewById<TextView>(R.id.hud_battery_status).text.toString())
        assertEquals("~12j 45m", tactical.findViewById<TextView>(R.id.hud_metric_line).text.toString())
        assertNoEllipsis(tactical, R.id.hud_battery_percent, R.id.hud_battery_status, R.id.hud_metric_line)

        // Precision: 2×2 minimum footprint.
        val precision = renderSized(PrecisionTelemetryWidgetProvider(), 921, 180, 140)
        assertEquals("100%", precision.findViewById<TextView>(R.id.battery_percent).text.toString())
        assertEquals("42.5°C", precision.findViewById<TextView>(R.id.metric_line_one).text.toString())
        assertNoEllipsis(
            precision, R.id.precision_header, R.id.battery_percent, R.id.battery_status_line,
            R.id.battery_eta_line, R.id.metric_line_one, R.id.metric_line_two, R.id.battery_updated_at
        )

        // Matrix: verify all four selected values at both 2×2 and 3×2 widths.
        listOf(180 to 140, 270 to 140).forEachIndexed { index, size ->
            val matrix = renderSized(TelemetryMatrixWidgetProvider(), 922 + index, size.first, size.second, matrixConfig)
            assertEquals("+2500 mA", matrix.findViewById<TextView>(R.id.matrix_metric_1_value).text.toString())
            assertEquals("+18.5 W", matrix.findViewById<TextView>(R.id.matrix_metric_2_value).text.toString())
            assertEquals("4.35 V", matrix.findViewById<TextView>(R.id.matrix_metric_3_value).text.toString())
            assertEquals("96%", matrix.findViewById<TextView>(R.id.matrix_metric_4_value).text.toString())
            assertNoEllipsis(
                matrix,
                R.id.matrix_metric_1_label, R.id.matrix_metric_1_value,
                R.id.matrix_metric_2_label, R.id.matrix_metric_2_value,
                R.id.matrix_metric_3_label, R.id.matrix_metric_3_value,
                R.id.matrix_metric_4_label, R.id.matrix_metric_4_value
            )
        }

        // Bento: 3×2 minimum supported footprint.
        val bento = renderSized(BentoDeckWidgetProvider(), 924, 270, 110)
        assertEquals("PERANGKAT & TWS", bento.findViewById<TextView>(R.id.hub_header).text.toString())
        assertEquals("100%", bento.findViewById<TextView>(R.id.hub_phone_percent).text.toString())
        assertNoEllipsis(bento, R.id.hub_header, R.id.hub_updated_at, R.id.hub_phone_percent)
    }

}
