package com.superdenot.powerguard.ui.widget

import android.Manifest
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.ColorDrawable
import android.text.TextPaint
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.text.style.TypefaceSpan
import android.app.Application
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.res.Configuration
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
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import com.superdenot.powerguard.PowerGuardTestApplication
import com.superdenot.powerguard.R
import com.superdenot.powerguard.domain.model.BatteryChargeStatus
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
import org.robolectric.annotation.GraphicsMode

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

    private fun foregroundColorAt(view: TextView, index: Int): Int {
        val text = view.text as Spanned
        return text.getSpans(index, index + 1, ForegroundColorSpan::class.java)
            .firstOrNull { text.getSpanStart(it) <= index && text.getSpanEnd(it) > index }
            ?.foregroundColor ?: error("No ForegroundColorSpan at index=$index in ${view.text}")
    }

    private fun measureAndLayoutWidget(view: View, widthDp: Int = 280, heightDp: Int = 146) {
        val density = view.resources.displayMetrics.density
        val widthPx = (widthDp * density).toInt()
        val heightPx = (heightDp * density).toInt()
        view.measure(
            View.MeasureSpec.makeMeasureSpec(widthPx, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(heightPx, View.MeasureSpec.EXACTLY)
        )
        view.layout(0, 0, widthPx, heightPx)
    }

    private fun setWidgetOptions(
        id: Int, provider: Class<*>, width: Int, height: Int,
        maxWidth: Int = width, maxHeight: Int = height,
        widgetContext: Context = context
    ) {
        val manager = AppWidgetManager.getInstance(widgetContext)
        manager.bindAppWidgetIdIfAllowed(id, ComponentName(widgetContext, provider))
        manager.updateAppWidgetOptions(id, android.os.Bundle().apply {
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, width)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, height)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, maxWidth)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, maxHeight)
            // API 31+ launchers report the active widget footprint through OPTION_APPWIDGET_SIZES.
            putParcelableArrayList(
                AppWidgetManager.OPTION_APPWIDGET_SIZES,
                arrayListOf(android.util.SizeF(width.toFloat(), height.toFloat()))
            )
        })
    }

    private fun rootRelativeY(view: View, root: View): Float {
        var current: View? = view
        var y = 0f
        while (current != null && current !== root) {
            y += current.top + current.translationY
            current = current.parent as? View
        }
        check(current === root) { "View is not a descendant of the requested root" }
        return y
    }

    private fun collectTextValues(view: View): List<String> = when (view) {
        is TextView -> listOf(view.text.toString())
        is ViewGroup -> (0 until view.childCount).flatMap { collectTextValues(view.getChildAt(it)) }
        else -> emptyList()
    }

    @Test fun manifestRegistersExactlyFourResizableProviders() {
 val providers=listOf(Triple(PrecisionTelemetryWidgetProvider::class.java,2,2),Triple(TacticalHudWidgetProvider::class.java,4,1),Triple(BentoDeckWidgetProvider::class.java,2,3),Triple(TelemetryMatrixWidgetProvider::class.java,3,2))
 providers.forEach{(type,w,h)->val receiver=context.packageManager.getReceiverInfo(ComponentName(context,type),PackageManager.GET_META_DATA);assertTrue(receiver.enabled);assertTrue(receiver.exported);val p=context.resources.getXml(receiver.metaData.getInt(AppWidgetManager.META_DATA_APPWIDGET_PROVIDER));while(p.eventType!=org.xmlpull.v1.XmlPullParser.START_TAG)p.next();val ns="http://schemas.android.com/apk/res/android";assertEquals(w.toString(),p.getAttributeValue(ns,"targetCellWidth"));assertEquals(h.toString(),p.getAttributeValue(ns,"targetCellHeight"));assertEquals("0",p.getAttributeValue(ns,"updatePeriodMillis"));assertTrue(p.getAttributeResourceValue(ns,"previewLayout",0)!=0);assertTrue(p.getAttributeResourceValue(ns,"previewImage",0)!=0);if(type==BentoDeckWidgetProvider::class.java)assertEquals(0,p.getAttributeIntValue(ns,"resizeMode",-1));if(type==PrecisionTelemetryWidgetProvider::class.java)assertEquals(0,p.getAttributeIntValue(ns,"resizeMode",-1));if(type==TacticalHudWidgetProvider::class.java)assertEquals(1,p.getAttributeIntValue(ns,"resizeMode",-1));if(type==TelemetryMatrixWidgetProvider::class.java)assertEquals(1,p.getAttributeIntValue(ns,"resizeMode",-1));p.close()}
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
                            .takeIf { it != 0 }
                            ?.let { context.resources.getResourceEntryName(it) }
                            .orEmpty()
                        val precisionNoEllipsisIds = setOf(
                            "precision_header", "battery_percent", "battery_percent_symbol", "battery_status_line", "battery_current_sign", "battery_current_line",
                            "metric_line_one_sign", "metric_line_one", "metric_line_volt_sign", "metric_line_volt", "metric_line_watt_sign", "metric_line_watt", "metric_line_eta",
                            "metric_line_two", "battery_updated_at", "widget_settings_button"
                        )
                        val allowsNoEllipsis = layoutId == R.layout.widget_precision_telemetry &&
                            precisionNoEllipsisIds.contains(viewId)
                        if (allowsNoEllipsis) {
                            assertEquals("SPG BATERAI telemetry must not ellipsize", 0,
                                parser.getAttributeIntValue(androidNs, "ellipsize", -1))
                        } else {
                            assertEquals("Runtime widget text must use end ellipsis (layout=$layoutId, id=$viewId)", 3,
                                parser.getAttributeIntValue(androidNs, "ellipsize", -1))
                        }
                        if (viewId.contains("matrix_metric_")) {
                            assertEquals("Matrix metric labels, values, and ETA subtitles must stay on one line", 1, parser.getAttributeIntValue(androidNs, "maxLines", -1))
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

    @Test fun bentoDeckDistinguishesDisabledBluetoothFromNoAccessoryHistory() {
 shadowOf(context.applicationContext as Application).grantPermissions(Manifest.permission.BLUETOOTH_CONNECT);BluetoothAccessorySnapshotStore(context).write(BluetoothAccessorySnapshot(permissionGranted=true,adapterEnabled=false))
 val v=render(BentoDeckWidgetProvider());val emptyStateText=v.findViewById<TextView>(R.id.hub_empty_state).text.toString();assertEquals(listOf("Bluetooth sedang mati.","Nyalakan untuk lihat aksesori."),emptyStateText.split('\n'));assertFalse(emptyStateText.contains("\\n"));assertEquals("Aktifkan ›",v.findViewById<TextView>(R.id.hub_action_button).text.toString());assertEquals(View.GONE,v.findViewById<View>(R.id.hub_accessory_list).visibility)
}

    @Test fun bentoDeckActionIsOutsideBluetoothStatusFrameAndStatesAreExclusive() {
        shadowOf(context.applicationContext as Application).grantPermissions(Manifest.permission.BLUETOOTH_CONNECT)
        BluetoothAccessorySnapshotStore(context).write(BluetoothAccessorySnapshot(permissionGranted = true, adapterEnabled = false))
        val view = render(BentoDeckWidgetProvider())
        val empty = view.findViewById<View>(R.id.hub_empty_state)
        val action = view.findViewById<View>(R.id.hub_action_button)
        assertTrue(empty.parent !== action.parent)
        assertEquals(View.VISIBLE, empty.visibility)
        assertEquals(View.VISIBLE, action.visibility)
        assertEquals(View.GONE, view.findViewById<View>(R.id.hub_accessory_single).visibility)
        assertEquals(View.GONE, view.findViewById<View>(R.id.hub_accessory_list).visibility)
    }

    @Test fun allProvidersRenderPersistedOutOfRangePercentAsUnavailable() {
 WidgetSnapshotStore(context).updateTelemetry(snapshot.telemetry.copy(batteryPercent=101,powerWatt=Float.NaN,temperatureCelsius=Float.POSITIVE_INFINITY,sohPercent=Float.NaN))
 val safe=WidgetSnapshotStore(context).readSnapshot();val precision=PrecisionTelemetryWidgetProvider().createRemoteViews(context,safe).apply(context,FrameLayout(context));val tactical=TacticalHudWidgetProvider().createRemoteViews(context,safe).apply(context,FrameLayout(context))
 BluetoothAccessorySnapshotStore(context).write(BluetoothAccessorySnapshot(permissionGranted=true,adapterEnabled=true));val bento=BentoDeckWidgetProvider().createRemoteViews(context,safe).apply(context,FrameLayout(context));val matrix=TelemetryMatrixWidgetProvider().createRemoteViews(context,safe).apply(context,FrameLayout(context))
 assertEquals("—",precision.findViewById<TextView>(R.id.battery_percent).text.toString());assertEquals(View.GONE,precision.findViewById<View>(R.id.battery_percent_row).visibility);assertEquals(View.GONE,precision.findViewById<View>(R.id.battery_percent_symbol).visibility);assertEquals("--%",tactical.findViewById<TextView>(R.id.hud_battery_percent).text.toString());assertEquals("SOH --%",precision.findViewById<TextView>(R.id.metric_line_two).text.toString());assertFalse(collectTextValues(bento).any{it.contains("SOH")||it.contains("DRAIN")||it=="84%"})
 listOf(precision,tactical,bento,matrix).flatMap(::collectTextValues).forEach{assertFalse(it.contains("NaN"));assertFalse(it.contains("Infinity"));assertFalse(it.contains("-1%"));assertFalse(it.contains("101%"))}
}

    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Test
    fun widgetRemoteViewsKeepDistinctAccentPaletteTintsAcrossWidgetInstances() {
        val cobaltConfig = WidgetConfig(
            accentPalette = WidgetAccentPalette.ELECTRIC_COBALT,
            frameStyle = WidgetFrameStyle.DOUBLE_RIM
        )
        val cyanConfig = WidgetConfig(
            accentPalette = WidgetAccentPalette.SPG_CYAN,
            frameStyle = WidgetFrameStyle.DOUBLE_RIM
        )
        val provider = TacticalHudWidgetProvider()
        val cobalt = provider.createRemoteViews(context, snapshot, 984, cobaltConfig)
            .apply(context, FrameLayout(context))
        val cyan = provider.createRemoteViews(context, snapshot, 985, cyanConfig)
            .apply(context, FrameLayout(context))

        val cobaltFrame = (cobalt.findViewById<ImageView>(R.id.widget_rim).drawable as BitmapDrawable).bitmap
        val cyanFrame = (cyan.findViewById<ImageView>(R.id.widget_rim).drawable as BitmapDrawable).bitmap
        val cobaltStyle = WidgetStyleResolver.resolve(cobaltConfig, snapshot.palette, snapshot.telemetry.temperatureCelsius)
        val cyanStyle = WidgetStyleResolver.resolve(cyanConfig, snapshot.palette, snapshot.telemetry.temperatureCelsius)
        assertEquals(WidgetStyleResolver.ELECTRIC_COBALT, cobaltStyle.rimColor)
        assertEquals(WidgetStyleResolver.ELECTRIC_CYAN, cyanStyle.rimColor)

        fun assertOuterStrokePixel(frame: Bitmap, accent: Int, paletteName: String) {
            val density = context.resources.displayMetrics.density
            val geometry = requireNotNull(
                WidgetFrameRenderer.geometry(frame.width, frame.height, density, WidgetFrameStyle.DOUBLE_RIM)
            )
            // Sample the center column across the actual outer-stroke band. The stroke centerline
            // sits half a stroke width from the canvas edge, so the first raster row can be
            // antialiased even though its RGB is the requested opaque accent.
            val x = frame.width / 2
            val maxY = kotlin.math.ceil(geometry.strokeWidthPx).toInt().coerceAtMost(frame.height - 1)
            val candidates = (0..maxY).map { y -> y to frame.getPixel(x, y) }
            val best = candidates.maxByOrNull { (_, color) -> android.graphics.Color.alpha(color) }
            val (y, actual) = requireNotNull(best)
            val expectedRgb = accent and 0x00FFFFFF
            val actualRgb = actual and 0x00FFFFFF
            val expectedHex = String.format(java.util.Locale.US, "#%08X", accent)
            val actualHex = String.format(java.util.Locale.US, "#%08X", actual)
            val samples = candidates.joinToString { (sampleY, color) ->
                "$sampleY:${String.format(java.util.Locale.US, "#%08X", color)}"
            }
            val horizontalSamples = (-2..2).joinToString { offset ->
                val sampleX = (x + offset).coerceIn(0, frame.width - 1)
                val row = candidates.joinToString { (sampleY, _) ->
                    "${String.format(java.util.Locale.US, "#%08X", frame.getPixel(sampleX, sampleY))}"
                }
                "x=$sampleX[$row]"
            }
            println(
                "SPG_FRAME_PIXEL_DIAGNOSTIC palette=$paletteName bitmap=${frame.width}x${frame.height} " +
                    "bitmapDensity=${frame.density} deviceDensity=$density strokeWidthPx=${geometry.strokeWidthPx} " +
                    "outerInsetPx=${geometry.outerInsetPx} sample=($x,$y) actualARGB=$actualHex " +
                    "expectedARGB=$expectedHex verticalSamples=[$samples] horizontalSamples=[$horizontalSamples]"
            )
            assertTrue(
                "$paletteName outer-rim RGB mismatch; sample=($x,$y), bitmap=${frame.width}×${frame.height}, " +
                    "density=$density, strokeWidthPx=${geometry.strokeWidthPx}, outerInsetPx=${geometry.outerInsetPx}, " +
                    "actualARGB=$actualHex expectedARGB=$expectedHex, verticalSamples=[$samples]",
                actualRgb == expectedRgb && android.graphics.Color.alpha(actual) >= 0x80
            )
        }
        assertOuterStrokePixel(cobaltFrame, WidgetStyleResolver.ELECTRIC_COBALT, "ELECTRIC_COBALT")
        assertOuterStrokePixel(cyanFrame, WidgetStyleResolver.ELECTRIC_CYAN, "SPG_CYAN")
        assertEquals(WidgetStyleResolver.ELECTRIC_COBALT,
            cobalt.findViewById<TextView>(R.id.widget_settings_button).currentTextColor)
        assertEquals(WidgetStyleResolver.ELECTRIC_CYAN,
            cyan.findViewById<TextView>(R.id.widget_settings_button).currentTextColor)
    }

    @Test
    fun precisionWidgetShowsGuidanceWhenAllBatteryTelemetryIsUnavailable() {
        val emptySnapshot = snapshot.copy(telemetry = WidgetTelemetrySnapshot())
        val view = PrecisionTelemetryWidgetProvider()
            .createRemoteViews(context, emptySnapshot, AppWidgetManager.INVALID_APPWIDGET_ID, WidgetConfig())
            .apply(context, FrameLayout(context))
        assertEquals("SPG BATERAI", view.findViewById<TextView>(R.id.precision_header).text.toString())
        assertEquals(View.VISIBLE, view.findViewById<View>(R.id.battery_empty_state).visibility)
        assertTrue(view.findViewById<TextView>(R.id.battery_empty_state).text.toString().contains("Buka aplikasi"))
        assertEquals(View.GONE, view.findViewById<View>(R.id.precision_content_row).visibility)
    }

    @Test fun allFourProvidersRenderWithVisibleGearAtSupportedFootprints() {
 listOf(PrecisionTelemetryWidgetProvider(),TacticalHudWidgetProvider(),BentoDeckWidgetProvider(),TelemetryMatrixWidgetProvider()).forEach{val v=render(it);assertNotNull(v.findViewById<View>(R.id.widget_settings_button));assertEquals(View.VISIBLE,v.findViewById<View>(R.id.widget_settings_button).visibility)}
}

    @Test fun tankGaugeSplitCardUsesBatteryPercentageAndMeasuredCompanionMetrics() {
        val view = render(PrecisionTelemetryWidgetProvider())
        val density = context.resources.displayMetrics.density
        assertEquals("84", view.findViewById<TextView>(R.id.battery_percent).text.toString());assertEquals("%", view.findViewById<TextView>(R.id.battery_percent_symbol).text.toString())
        assertEquals("Unknown", view.findViewById<TextView>(R.id.battery_status_line).text.toString())
        assertEquals("34.2 °C", view.findViewById<TextView>(R.id.metric_line_one).text.toString())
        assertEquals("SOH 96%", view.findViewById<TextView>(R.id.metric_line_two).text.toString())
        assertEquals(View.VISIBLE, view.findViewById<View>(R.id.metric_line_two).visibility)
        assertEquals("+", view.findViewById<TextView>(R.id.battery_current_sign).text.toString())
        assertEquals("1850 mA", view.findViewById<TextView>(R.id.battery_current_line).text.toString())
        val tank = view.findViewById<View>(R.id.battery_tank)
        // API 31+ RemoteViews applies explicit runtime dimensions; XML wrap_content is checked separately.
        assertEquals(42, tank.layoutParams.width)
        assertEquals(76, tank.layoutParams.height)
        val tankBitmap = (tank as ImageView).drawable as BitmapDrawable
        assertEquals(42f, tankBitmap.bitmap.width / density, 0.5f)
        assertEquals(76f, tankBitmap.bitmap.height / density, 0.5f)
        val tankContainer = view.findViewById<View>(R.id.battery_tank_container)
        assertEquals(ViewGroup.LayoutParams.MATCH_PARENT, tankContainer.layoutParams.height)
        val tankContainerParams = tankContainer.layoutParams as LinearLayout.LayoutParams
        assertEquals(4f, tankContainerParams.topMargin / density, 0.5f)
        assertEquals(4f, tankContainerParams.bottomMargin / density, 0.5f)
        assertEquals(18f, view.findViewById<TextView>(R.id.battery_percent).textSize / density, 0.5f)
        assertFalse(view.findViewById<TextView>(R.id.battery_percent).includeFontPadding)
        assertEquals(8f, view.findViewById<TextView>(R.id.battery_status_line).textSize / density, 0.5f)
        assertEquals(8.5f, view.findViewById<TextView>(R.id.battery_current_line).textSize / density, 0.5f)
        assertEquals(8.5f, view.findViewById<TextView>(R.id.metric_line_one).textSize / density, 0.5f)
        assertEquals("4.12 V", view.findViewById<TextView>(R.id.metric_line_volt).text.toString())
        assertEquals("+", view.findViewById<TextView>(R.id.metric_line_watt_sign).text.toString())
        assertEquals("7.4 W", view.findViewById<TextView>(R.id.metric_line_watt).text.toString())
        assertEquals(View.GONE, view.findViewById<View>(R.id.metric_line_eta).visibility)
        assertEquals(1, collectTextValues(view).count { it == "84" });assertEquals(1, collectTextValues(view).count { it == "%" })
        assertEquals(10f, view.findViewById<TextView>(R.id.precision_header).textSize / density, 0.5f)
        assertEquals(16f, view.findViewById<TextView>(R.id.widget_settings_button).textSize / density, 0.5f)
        val stack = view.findViewById<View>(R.id.precision_content_stack)
        val header = view.findViewById<View>(R.id.precision_header_row)
        assertTrue(header.parent === stack)
        assertTrue((header as android.widget.LinearLayout).gravity and android.view.Gravity.CENTER_VERTICAL != 0)
        assertEquals(34f, header.layoutParams.height / density, 0.5f)
        assertEquals(6f, header.paddingTop / density, 0.5f)
        assertEquals(10f, header.paddingStart / density, 0.5f)
        assertEquals(8f, header.paddingEnd / density, 0.5f)
        val gear = view.findViewById<View>(R.id.widget_settings_button)
        assertEquals(28f, gear.layoutParams.width / density, 0.5f)
        assertEquals(28f, gear.layoutParams.height / density, 0.5f)
        val row = view.findViewById<android.widget.LinearLayout>(R.id.precision_content_row)
        assertTrue(row.parent === stack)
        assertEquals(android.widget.LinearLayout.HORIZONTAL, row.orientation)
        assertEquals(1f, (row.layoutParams as android.widget.LinearLayout.LayoutParams).topMargin / density, 0.5f)
        assertEquals(R.id.battery_tank_container, (row.getChildAt(1) as View).id)
        val tankParams = view.findViewById<View>(R.id.battery_tank_container).layoutParams as android.widget.LinearLayout.LayoutParams
        assertEquals(2f, tankParams.marginStart / density, 0.5f)
        assertEquals(0f, tankParams.marginEnd / density, 0.5f)
        assertEquals(5f, row.paddingStart / density, 0.5f)
        val mainColumn = view.findViewById<LinearLayout>(R.id.precision_main_row)
        assertEquals(4f, mainColumn.paddingTop / density, 0.5f)
        assertEquals(4f, mainColumn.paddingBottom / density, 0.5f)
        assertEquals(12, mainColumn.childCount);assertTrue(mainColumn.getChildAt(0) is LinearLayout);assertEquals(R.id.battery_percent_row, mainColumn.getChildAt(0).id)
        val metricRows = listOf(R.id.precision_current_row, R.id.precision_temperature_row, R.id.precision_voltage_row, R.id.precision_power_row)
        metricRows.forEach { rowId ->
            val metricRow = view.findViewById<android.widget.LinearLayout>(rowId)
            assertEquals(android.widget.LinearLayout.HORIZONTAL, metricRow.orientation)
            assertEquals(2, metricRow.childCount)
        }
        assertEquals(mainColumn.indexOfChild(view.findViewById(R.id.precision_power_row)) + 1, mainColumn.indexOfChild(view.findViewById(R.id.metric_line_eta)))
        val divider = view.findViewById<View>(R.id.precision_status_divider)
        assertEquals(1f, divider.layoutParams.height / density, 0.5f)
        assertEquals(3f, (divider.layoutParams as LinearLayout.LayoutParams).topMargin / density, 0.5f)
        assertEquals(View.IMPORTANT_FOR_ACCESSIBILITY_NO, divider.importantForAccessibility)
        assertEquals(mainColumn.indexOfChild(view.findViewById(R.id.battery_status_line)) + 1, mainColumn.indexOfChild(divider))
        listOf(R.id.precision_middle_spacer, R.id.precision_bottom_spacer).forEach { spacerId ->
            val spacer = view.findViewById<View>(spacerId)
            assertTrue(spacer is FrameLayout)
            val params = spacer.layoutParams as LinearLayout.LayoutParams
            assertEquals(0, params.height)
            assertEquals(if (spacerId == R.id.precision_middle_spacer) 0.8f else 1.2f, params.weight, 0f)
        }
        assertEquals(4f, (view.findViewById<View>(R.id.battery_status_line).layoutParams as android.widget.LinearLayout.LayoutParams).topMargin / density, 0.5f)
        metricRows.forEach { rowId ->
            val rowParams = view.findViewById<View>(rowId).layoutParams as android.widget.LinearLayout.LayoutParams
            assertEquals(0f, rowParams.topMargin / density, 0.5f)
        }
        val etaParams = view.findViewById<View>(R.id.metric_line_eta).layoutParams as android.widget.LinearLayout.LayoutParams
        assertEquals(0f, etaParams.topMargin / density, 0.5f)
        assertEquals(1f, (view.findViewById<View>(R.id.metric_line_two).layoutParams as android.widget.LinearLayout.LayoutParams).topMargin / density, 0.5f)
        val footer = view.findViewById<TextView>(R.id.battery_updated_at)
        assertEquals(Gravity.CENTER, footer.gravity)
        assertEquals(14f, footer.layoutParams.height / density, 0.5f)
        assertEquals(0f, footer.paddingTop / density, 0.5f)
        assertEquals(2f, footer.paddingBottom / density, 0.5f)
        assertEquals(-3f, footer.translationY / density, 0.5f)
        assertFalse(footer.includeFontPadding)
    }

    @Test
    fun precisionWidgetStatusColorsFollowChargingStateAndThemeContrast() {
        val charging = resolvePrecisionStatusColors("Charging", true, 0xFFCBD5E1.toInt())
        assertEquals(0xFF4ADE80.toInt(), charging.textColor)
        assertEquals(0x664ADE80.toInt(), charging.dividerColor)
        val discharging = resolvePrecisionStatusColors("Discharging", true, 0xFFCBD5E1.toInt())
        assertEquals(0xFF38BDF8.toInt(), discharging.textColor)
        assertEquals(0x33FFFFFF.toInt(), discharging.dividerColor)
        val unknown = resolvePrecisionStatusColors("Unknown", true, 0xFFCBD5E1.toInt())
        assertEquals(0xFFCBD5E1.toInt(), unknown.textColor)
        assertEquals(0x26FFFFFF.toInt(), unknown.dividerColor)
        val thermalDark = resolvePrecisionStatusColors("Charging", true, 0xFFCBD5E1.toInt(), 41.5f)
        assertEquals(charging.textColor, thermalDark.textColor)
        assertEquals(0x99F59E0B.toInt(), thermalDark.dividerColor)
        val thermalLight = resolvePrecisionStatusColors("Discharging", false, 0xFF334155.toInt(), 41.5f)
        assertEquals(0xFF075985.toInt(), thermalLight.textColor)
        assertEquals(0x66B45309.toInt(), thermalLight.dividerColor)
        val lightCharging = resolvePrecisionStatusColors("Charging", false, 0xFF334155.toInt())
        assertEquals(0xFF166534.toInt(), lightCharging.textColor)
        assertEquals(0x33166534.toInt(), lightCharging.dividerColor)
        val lightDischarging = resolvePrecisionStatusColors("Discharging", false, 0xFF334155.toInt())
        assertEquals(0xFF075985.toInt(), lightDischarging.textColor)

        val darkConfig = WidgetConfig(brightnessMode = WidgetBrightnessMode.DARK)
        val base = snapshot.copy(telemetry = snapshot.telemetry.copy(
            batteryChargeStatus = BatteryChargeStatus.CHARGING, isChargingStatusAvailable = true, isPowerConnected = true
        ))
        val rendered = PrecisionTelemetryWidgetProvider().createRemoteViews(context, base, AppWidgetManager.INVALID_APPWIDGET_ID, darkConfig)
            .apply(context, FrameLayout(context))
        assertEquals(charging.textColor, rendered.findViewById<TextView>(R.id.battery_status_line).currentTextColor)
        assertEquals(charging.dividerColor, (rendered.findViewById<View>(R.id.precision_status_divider).background as ColorDrawable).color)
        val unknownView = PrecisionTelemetryWidgetProvider().createRemoteViews(context, snapshot, AppWidgetManager.INVALID_APPWIDGET_ID, darkConfig)
            .apply(context, FrameLayout(context))
        assertEquals(unknown.textColor, unknownView.findViewById<TextView>(R.id.battery_status_line).currentTextColor)
        assertEquals(unknown.dividerColor, (unknownView.findViewById<View>(R.id.precision_status_divider).background as ColorDrawable).color)
    }

    @Test
    fun precisionThermalDividerUsesLightAmberWithoutChangingStatusText() {
        val data = snapshot.copy(telemetry = snapshot.telemetry.copy(
            batteryChargeStatus = BatteryChargeStatus.DISCHARGING,
            isChargingStatusAvailable = true,
            isPowerConnected = false,
            temperatureCelsius = 41.5f
        ))
        val light = PrecisionTelemetryWidgetProvider().createRemoteViews(
            context, data, AppWidgetManager.INVALID_APPWIDGET_ID,
            WidgetConfig(brightnessMode = WidgetBrightnessMode.LIGHT)
        ).apply(context, FrameLayout(context))
        assertEquals(0xFF075985.toInt(), light.findViewById<TextView>(R.id.battery_status_line).currentTextColor)
        assertEquals(0x66B45309.toInt(), (light.findViewById<View>(R.id.precision_status_divider).background as ColorDrawable).color)
    }


    @Test
    fun precisionTemperatureValueUsesFourThemeAwareThermalLevels() {
        val samples = listOf(
            null to 0xFFF8FAFC.toInt(),
            38.9f to 0xFFF8FAFC.toInt(),
            39.0f to 0xFFFCD34D.toInt(),
            40.9f to 0xFFFCD34D.toInt(),
            41.0f to 0xFFF59E0B.toInt(),
            44.9f to 0xFFF59E0B.toInt(),
            45.0f to 0xFFF87171.toInt()
        )
        listOf(true, false).forEach { isDark ->
            val config = WidgetConfig(brightnessMode = if (isDark) WidgetBrightnessMode.DARK else WidgetBrightnessMode.LIGHT)
            samples.forEach { (temperatureCelsius, darkExpected) ->
                val expected = if (isDark) darkExpected else when (temperatureCelsius) {
                    null -> 0xFF0F172A.toInt()
                    else -> when {
                        temperatureCelsius < 39.0f -> 0xFF0F172A.toInt()
                        temperatureCelsius < 41.0f -> 0xFFB45309.toInt()
                        temperatureCelsius < 45.0f -> 0xFF92400E.toInt()
                        else -> 0xFFDC2626.toInt()
                    }
                }
                val data = snapshot.copy(telemetry = snapshot.telemetry.copy(temperatureCelsius = temperatureCelsius))
                val view = PrecisionTelemetryWidgetProvider().createRemoteViews(
                    context, data, AppWidgetManager.INVALID_APPWIDGET_ID, config
                ).apply(context, FrameLayout(context))
                val temperature = view.findViewById<TextView>(R.id.metric_line_one)
                assertEquals("temperature=$temperatureCelsius dark=$isDark", expected, foregroundColorAt(temperature, 0))
                if (temperatureCelsius == null) {
                    assertEquals("—", temperature.text.toString())
                    assertFalse(temperature.text.toString().contains("°C"))
                } else {
                    val unitIndex = temperature.text.toString().indexOf("°C")
                    assertTrue(unitIndex >= 0)
                    assertEquals(expected, foregroundColorAt(temperature, unitIndex))
                    val spans = temperature.text as Spanned
                    assertTrue(spans.getSpans(unitIndex, unitIndex + 2, RelativeSizeSpan::class.java).isNotEmpty())
                    assertTrue(spans.getSpans(unitIndex, unitIndex + 2, TypefaceSpan::class.java).isNotEmpty())
                }
            }
        }
        assertEquals(0xFFF8FAFC.toInt(), resolvePrecisionTemperatureColor(Float.NaN, true))
        assertEquals(0xFF0F172A.toInt(), resolvePrecisionTemperatureColor(Float.POSITIVE_INFINITY, false))
    }

    @Test
    fun precisionHeroPercentUsesTwoMatchingViewsAndRemainsIndependentFromThermalDivider() {
        listOf(true, false).forEach { isDark ->
            val config = WidgetConfig(brightnessMode = if (isDark) WidgetBrightnessMode.DARK else WidgetBrightnessMode.LIGHT)
            listOf(30.0f, 41.5f, 46.0f).forEach { temperatureCelsius ->
                val data = snapshot.copy(telemetry = snapshot.telemetry.copy(
                    batteryPercent = 100, temperatureCelsius = temperatureCelsius,
                    batteryChargeStatus = BatteryChargeStatus.CHARGING,
                    isChargingStatusAvailable = true, isPowerConnected = true
                ))
                val view = PrecisionTelemetryWidgetProvider().createRemoteViews(
                    context, data, AppWidgetManager.INVALID_APPWIDGET_ID, config
                ).apply(context, FrameLayout(context))
                val number = view.findViewById<TextView>(R.id.battery_percent)
                val symbol = view.findViewById<TextView>(R.id.battery_percent_symbol)
                assertEquals("100", number.text.toString())
                assertEquals("%", symbol.text.toString())
                assertEquals(View.VISIBLE, symbol.visibility)
                val expected = if (isDark) 0xFF7CC9A1.toInt() else 0xFF2E7D5B.toInt()
                assertEquals(expected, number.currentTextColor)
                assertEquals(expected, symbol.currentTextColor)
                assertEquals(1.15f, number.scaleY, 0f)
                assertEquals(1.0f, symbol.scaleY, 0f)
                assertEquals(6.5f, symbol.textSize / context.resources.displayMetrics.density, 0.5f)
                assertEquals(View.VISIBLE, view.findViewById<View>(R.id.battery_percent_row).visibility)
                listOf(0, 74, 99).forEach { percentValue ->
                    val inlineData = data.copy(telemetry = data.telemetry.copy(batteryPercent = percentValue))
                    val inlineView = PrecisionTelemetryWidgetProvider().createRemoteViews(context, inlineData, AppWidgetManager.INVALID_APPWIDGET_ID, config).apply(context, FrameLayout(context))
                    val inlineNumber = inlineView.findViewById<TextView>(R.id.battery_percent)
                    val inlineSymbol = inlineView.findViewById<TextView>(R.id.battery_percent_symbol)
                    assertEquals("$percentValue%", inlineNumber.text.toString())
                    assertEquals(View.GONE, inlineSymbol.visibility)
                    val inlineSpans = inlineNumber.text as Spanned
                    val percentIndex = inlineNumber.text.length - 1
                    assertTrue(inlineSpans.getSpans(percentIndex, percentIndex + 1, RelativeSizeSpan::class.java).any { kotlin.math.abs(it.sizeChange - 0.60f) < 0.001f })
                    assertTrue(inlineSpans.getSpans(percentIndex, percentIndex + 1, android.text.style.StyleSpan::class.java).any { it.style == android.graphics.Typeface.BOLD })
                    assertEquals(expected, foregroundColorAt(inlineNumber, percentIndex))
                }
                val expectedDivider = if (temperatureCelsius >= 41.0f) {
                    if (isDark) 0x99F59E0B.toInt() else 0x66B45309.toInt()
                } else {
                    if (isDark) 0x664ADE80.toInt() else 0x33166534.toInt()
                }
                assertEquals(expectedDivider, (view.findViewById<View>(R.id.precision_status_divider).background as ColorDrawable).color)
            }
            listOf(BatteryChargeStatus.DISCHARGING, BatteryChargeStatus.UNKNOWN, BatteryChargeStatus.FULL, BatteryChargeStatus.NOT_CHARGING).forEach { status ->
                val data = snapshot.copy(telemetry = snapshot.telemetry.copy(
                    batteryPercent = 67, batteryChargeStatus = status, isChargingStatusAvailable = true,
                    isPowerConnected = false
                ))
                val view = PrecisionTelemetryWidgetProvider().createRemoteViews(
                    context, data, AppWidgetManager.INVALID_APPWIDGET_ID, config
                ).apply(context, FrameLayout(context))
                val expected = if (isDark) 0xFFF8FAFC.toInt() else 0xFF0F172A.toInt()
                assertEquals(expected, view.findViewById<TextView>(R.id.battery_percent).currentTextColor)
                assertEquals(expected, view.findViewById<TextView>(R.id.battery_percent_symbol).currentTextColor)
            }
        }
    }

    @Test
    fun precisionHeroPercentRowIsGoneForNullAndOutOfRangeValues() {
        listOf(null, -1, 101).forEach { value ->
            val data = snapshot.copy(telemetry = snapshot.telemetry.copy(batteryPercent = value))
            val view = PrecisionTelemetryWidgetProvider().createRemoteViews(context, data)
                .apply(context, FrameLayout(context))
            assertEquals(View.GONE, view.findViewById<View>(R.id.battery_percent_row).visibility)
            assertEquals("—", view.findViewById<TextView>(R.id.battery_percent).text.toString())
            assertEquals(View.GONE, view.findViewById<View>(R.id.battery_percent_symbol).visibility)
        }
    }

    @Test
    fun precisionCurrentColorResolverHonorsThresholdPriorityInBothThemes() {
        listOf(true, false).forEach { dark ->
            val neutral = if (dark) 0xFFF8FAFC.toInt() else 0xFF0F172A.toInt()
            val amber = if (dark) 0xFFFBBF24.toInt() else 0xFFB45309.toInt()
            val red = if (dark) 0xFFF87171.toInt() else 0xFFDC2626.toInt()
            val blue = if (dark) 0xFF7DD3FC.toInt() else 0xFF0369A1.toInt()
            fun color(ma: Int?, status: BatteryChargeStatus, percent: Int?, temp: Float?) =
                resolveCurrentTextColor(ma, status, percent, temp, dark)
            assertEquals(neutral, color(null, BatteryChargeStatus.CHARGING, 79, 38.9f))
            assertEquals(red, color(-51, BatteryChargeStatus.CHARGING, 95, 42.0f))
            assertEquals(red, color(-362, BatteryChargeStatus.CHARGING, 73, 38.4f))
            assertEquals(red, color(-51, BatteryChargeStatus.CHARGING, null, 38.0f))
            assertEquals(red, color(-51, BatteryChargeStatus.CHARGING, 79, null))
            listOf(-50, 0, 362, 999).forEach { assertEquals(amber, color(it, BatteryChargeStatus.CHARGING, 73, 38.4f)) }
            listOf(1000, 2544).forEach { assertEquals(blue, color(it, BatteryChargeStatus.CHARGING, 79, 38.9f)) }
            assertEquals(blue, color(2544, BatteryChargeStatus.CHARGING, 85, 41.3f))
            assertEquals(blue, color(1000, BatteryChargeStatus.CHARGING, null, null))
            assertEquals(neutral, color(500, BatteryChargeStatus.CHARGING, 80, 38.9f))
            assertEquals(neutral, color(500, BatteryChargeStatus.CHARGING, 79, 39.0f))
            assertEquals(neutral, color(500, BatteryChargeStatus.CHARGING, null, 38.9f))
            assertEquals(neutral, color(500, BatteryChargeStatus.CHARGING, 79, null))
            assertEquals(neutral, color(186, BatteryChargeStatus.CHARGING, 73, 41.0f))
            assertEquals(neutral, color(230, BatteryChargeStatus.CHARGING, 73, 41.3f))
            assertEquals(red, color(-1800, BatteryChargeStatus.DISCHARGING, 50, 30.0f))
            assertEquals(neutral, color(-1799, BatteryChargeStatus.DISCHARGING, 50, 30.0f))
            listOf(BatteryChargeStatus.FULL, BatteryChargeStatus.NOT_CHARGING, BatteryChargeStatus.UNKNOWN).forEach { status ->
                assertEquals(neutral, color(-80, status, 50, 30.0f))
                assertEquals(neutral, color(200, status, 50, 30.0f))
            }

            val data = snapshot.copy(telemetry = snapshot.telemetry.copy(
                currentMa = 362, batteryPercent = 73, temperatureCelsius = 38.4f,
                batteryChargeStatus = BatteryChargeStatus.CHARGING,
                isChargingStatusAvailable = true, isPowerConnected = true
            ))
            val view = PrecisionTelemetryWidgetProvider().createRemoteViews(
                context, data, AppWidgetManager.INVALID_APPWIDGET_ID,
                WidgetConfig(brightnessMode = if (dark) WidgetBrightnessMode.DARK else WidgetBrightnessMode.LIGHT)
            ).apply(context, FrameLayout(context))
            val sign = view.findViewById<TextView>(R.id.battery_current_sign)
            val current = view.findViewById<TextView>(R.id.battery_current_line)
            val maIndex = current.text.toString().indexOf("mA")
            assertTrue(sign.text.toString() == "+")
            assertEquals(amber, sign.currentTextColor)
            assertEquals(amber, current.currentTextColor)
            assertEquals(amber, foregroundColorAt(current, 0))
            assertEquals(amber, foregroundColorAt(current, maIndex))
            val spanned = current.text as Spanned
            assertTrue(spanned.getSpans(maIndex, maIndex + 2, RelativeSizeSpan::class.java).isNotEmpty())
            assertTrue(spanned.getSpans(maIndex, maIndex + 2, TypefaceSpan::class.java).isNotEmpty())
            val watt = view.findViewById<TextView>(R.id.metric_line_watt)
            assertTrue(foregroundColorAt(watt, 0) != amber)
            val rawNegativeCharging = snapshot.copy(telemetry = snapshot.telemetry.copy(
                currentMa = -362, batteryPercent = 95, temperatureCelsius = 42.0f,
                batteryChargeStatus = BatteryChargeStatus.CHARGING,
                isChargingStatusAvailable = true, isPowerConnected = true
            ))
            val redView = PrecisionTelemetryWidgetProvider().createRemoteViews(
                context, rawNegativeCharging, AppWidgetManager.INVALID_APPWIDGET_ID,
                WidgetConfig(brightnessMode = if (dark) WidgetBrightnessMode.DARK else WidgetBrightnessMode.LIGHT)
            ).apply(context, FrameLayout(context))
            assertEquals("-", redView.findViewById<TextView>(R.id.battery_current_sign).text.toString())
            assertEquals("362 mA", redView.findViewById<TextView>(R.id.battery_current_line).text.toString())
            assertEquals("-", redView.findViewById<TextView>(R.id.metric_line_watt_sign).text.toString())
            assertEquals(red, redView.findViewById<TextView>(R.id.battery_current_sign).currentTextColor)
            assertEquals(red, redView.findViewById<TextView>(R.id.battery_current_line).currentTextColor)
            val redWatt = redView.findViewById<TextView>(R.id.metric_line_watt)
            assertEquals(neutral, redWatt.currentTextColor)
            assertEquals(neutral, foregroundColorAt(redWatt, 0))
            val redCurrent = redView.findViewById<TextView>(R.id.battery_current_line)
            assertEquals(red, foregroundColorAt(redCurrent, 0))
            assertEquals(red, foregroundColorAt(redCurrent, redCurrent.text.toString().indexOf("mA")))
            val blueData = snapshot.copy(telemetry = snapshot.telemetry.copy(
                currentMa = 2544, batteryPercent = 85, temperatureCelsius = 41.3f,
                batteryChargeStatus = BatteryChargeStatus.CHARGING,
                isChargingStatusAvailable = true, isPowerConnected = true
            ))
            val blueView = PrecisionTelemetryWidgetProvider().createRemoteViews(
                context, blueData, AppWidgetManager.INVALID_APPWIDGET_ID,
                WidgetConfig(brightnessMode = if (dark) WidgetBrightnessMode.DARK else WidgetBrightnessMode.LIGHT)
            ).apply(context, FrameLayout(context))
            val blueSign = blueView.findViewById<TextView>(R.id.battery_current_sign)
            val blueCurrent = blueView.findViewById<TextView>(R.id.battery_current_line)
            assertEquals("+", blueSign.text.toString())
            assertEquals(blue, blueSign.currentTextColor)
            assertEquals(blue, blueCurrent.currentTextColor)
            assertEquals(blue, foregroundColorAt(blueCurrent, 0))
            assertEquals(blue, foregroundColorAt(blueCurrent, blueCurrent.text.toString().indexOf("mA")))
            assertEquals(0xFFF8FAFC.toInt().let { if (dark) it else 0xFF0F172A.toInt() }, foregroundColorAt(blueView.findViewById(R.id.metric_line_watt), 0))
        }
    }

    @Test
    fun precisionEtaUsesLocalCompactHoursAndMinutesAndRequiresCharging() {
        val provider = PrecisionTelemetryWidgetProvider()
        fun renderEta(
            minutes: Long?,
            status: BatteryChargeStatus = BatteryChargeStatus.CHARGING,
            batteryPercent: Int? = 99
        ): TextView {
            val data = snapshot.copy(telemetry = snapshot.telemetry.copy(
                batteryChargeStatus = status,
                isChargingStatusAvailable = status == BatteryChargeStatus.CHARGING || status == BatteryChargeStatus.DISCHARGING,
                isPowerConnected = status == BatteryChargeStatus.CHARGING,
                batteryPercent = batteryPercent,
                chargingEtaMinutes = minutes
            ))
            return provider.createRemoteViews(context, data).apply(context, FrameLayout(context))
                .findViewById(R.id.metric_line_eta)
        }
        assertEquals("ETA\u00A05j27m", renderEta(327L).text.toString())
        assertEquals("ETA\u00A01j", renderEta(60L).text.toString())
        assertEquals("ETA\u00A036m", renderEta(36L).text.toString())
        assertEquals("ETA\u00A01m", renderEta(1L).text.toString())
        assertEquals("ETA\u00A02j52m", renderEta(172L).text.toString())
        assertEquals("ETA\u00A010j30m", renderEta(630L).text.toString())
        assertEquals(android.graphics.Typeface.create("sans-serif-condensed", android.graphics.Typeface.NORMAL), renderEta(327L).typeface)
        assertEquals(View.GONE, renderEta(0L).visibility)
        assertEquals(View.GONE, renderEta(null).visibility)
        assertEquals(View.GONE, renderEta(327L, BatteryChargeStatus.DISCHARGING).visibility)
        assertEquals(View.GONE, renderEta(1L, batteryPercent = 0).visibility)
        assertEquals(View.GONE, renderEta(1L, batteryPercent = null).visibility)
        listOf(BatteryChargeStatus.FULL, BatteryChargeStatus.NOT_CHARGING, BatteryChargeStatus.UNKNOWN).forEach {
            assertEquals(View.GONE, renderEta(1L, it).visibility)
        }

        val full = snapshot.copy(telemetry = snapshot.telemetry.copy(batteryPercent = 100, batteryChargeStatus = BatteryChargeStatus.CHARGING, isPowerConnected = true, chargingEtaMinutes = 1L))
        val fullView = provider.createRemoteViews(context, full).apply(context, FrameLayout(context))
        assertEquals(View.GONE, fullView.findViewById<View>(R.id.metric_line_eta).visibility)
        val nullPercent = snapshot.copy(telemetry = snapshot.telemetry.copy(batteryPercent = null, batteryChargeStatus = BatteryChargeStatus.CHARGING, isPowerConnected = true, chargingEtaMinutes = 1L))
        assertEquals(View.GONE, provider.createRemoteViews(context, nullPercent).apply(context, FrameLayout(context)).findViewById<View>(R.id.metric_line_eta).visibility)
    }
    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun precisionCondensedEtaFitsAllApprovedFootprintsAndBothRimStyles() {
        val samples = listOf(172L to "ETA\u00A02j52m", 327L to "ETA\u00A05j27m", 630L to "ETA\u00A010j30m")
        val hosts = listOf(145 to 170, 145 to 185, 160 to 185)
        listOf(WidgetFrameStyle.THEME_RIM, WidgetFrameStyle.DOUBLE_RIM).forEach { frameStyle ->
            hosts.forEachIndexed { index, (widthDp, heightDp) ->
                val id = 1800 + index + if (frameStyle == WidgetFrameStyle.DOUBLE_RIM) 10 else 0
                setWidgetOptions(id, PrecisionTelemetryWidgetProvider::class.java, widthDp, heightDp)
                samples.forEach { (minutes, expected) ->
                    val data = snapshot.copy(telemetry = snapshot.telemetry.copy(
                        batteryPercent = 99, currentMa = 500, batteryChargeStatus = BatteryChargeStatus.CHARGING,
                        isChargingStatusAvailable = true, isPowerConnected = true, chargingEtaMinutes = minutes
                    ))
                    val view = PrecisionTelemetryWidgetProvider().createRemoteViews(
                        context, data, id, WidgetConfig(frameStyle = frameStyle)
                    ).apply(context, FrameLayout(context))
                    measureAndLayoutWidget(view, widthDp, heightDp)
                    val eta = view.findViewById<TextView>(R.id.metric_line_eta)
                    val remainingPx = eta.width - eta.paddingLeft - eta.paddingRight - (eta.layout?.getLineWidth(0) ?: Float.POSITIVE_INFINITY)
                    println("SPG_PRECISION_ETA host=${widthDp}x${heightDp}dp frame=$frameStyle text=${eta.text} widthPx=${eta.width} textPx=${eta.layout?.getLineWidth(0) ?: Float.NaN} remainingPx=$remainingPx lines=${eta.lineCount} ellipsis=${eta.layout.getEllipsisCount(0)} font=${eta.typeface}")
                    assertEquals(expected, eta.text.toString())
                    assertEquals(View.VISIBLE, eta.visibility)
                    assertEquals(android.graphics.Typeface.create("sans-serif-condensed", android.graphics.Typeface.NORMAL), eta.typeface)
                    assertEquals(1, eta.lineCount)
                    assertEquals(0, eta.layout.getEllipsisCount(0))
                    assertTrue("ETA clipped at $widthDp×$heightDp $frameStyle: remaining=$remainingPx", remainingPx >= 0f)
                }
            }
        }
    }

    @Test
    fun precisionLongChargingEtaStaysOnOneLineAcrossThinAndDoubleRimFootprints() {
        val provider = PrecisionTelemetryWidgetProvider()
        val expected = mapOf(327L to "ETA\u00A05j27m", 279L to "ETA\u00A04j39m")
        val styles = listOf(WidgetFrameStyle.THEME_RIM, WidgetFrameStyle.DOUBLE_RIM)
        val footprints = listOf(145 to 170, 145 to 185)
        var widgetId = 1600
        styles.forEach { frameStyle ->
            footprints.forEach { (widthDp, heightDp) ->
                expected.forEach { (minutes, expectedText) ->
                    val data = snapshot.copy(telemetry = snapshot.telemetry.copy(
                        batteryPercent = 67,
                        currentMa = 1200,
                        voltageMv = 4450,
                        powerWatt = 5.3f,
                        batteryChargeStatus = BatteryChargeStatus.CHARGING,
                        isChargingStatusAvailable = true,
                        isPowerConnected = true,
                        chargingEtaMinutes = minutes,
                        isChargingEtaTracking = true
                    ))
                    setWidgetOptions(widgetId, PrecisionTelemetryWidgetProvider::class.java, widthDp, heightDp)
                    val view = provider.createRemoteViews(
                        context, data, widgetId,
                        WidgetConfig(brightnessMode = WidgetBrightnessMode.LIGHT, frameStyle = frameStyle)
                    ).apply(context, FrameLayout(context))
                    measureAndLayoutWidget(view, widthDp, heightDp)
                    val eta = view.findViewById<TextView>(R.id.metric_line_eta)
                    assertEquals("frame=$frameStyle host=$widthDp×$heightDp minutes=$minutes", View.VISIBLE, eta.visibility)
                    assertEquals("frame=$frameStyle host=$widthDp×$heightDp", expectedText, eta.text.toString())
                    assertEquals("frame=$frameStyle host=$widthDp×$heightDp", 1, eta.lineCount)
                    assertEquals("frame=$frameStyle host=$widthDp×$heightDp", 0, eta.layout.getEllipsisCount(0))
                    assertTrue("ETA text exceeds slot: frame=$frameStyle host=$widthDp×$heightDp textWidth=${eta.layout.getLineWidth(0)} slotWidth=${eta.width}", eta.layout.getLineWidth(0) <= eta.width + 0.5f)
                    widgetId++
                }
            }
        }
    }

    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Test
    fun precisionCalculatingCurrentUsesFullWidthLineWithoutChangingNumericRowsOrVerticalGap() {
        val footprints = listOf(104 to 110, 145 to 170, 145 to 185, 160 to 185)
        val provider = PrecisionTelemetryWidgetProvider()
        val failures = mutableListOf<String>()
        footprints.forEachIndexed { index, (widthDp, heightDp) ->
            val etaAvailable = widthDp > 104
            val data = snapshot.copy(telemetry = snapshot.telemetry.copy(
                batteryPercent = 67, currentMa = null, voltageMv = 4450, powerWatt = 18.5f,
                temperatureCelsius = 41.5f, sohPercent = 94f,
                batteryChargeStatus = BatteryChargeStatus.CHARGING,
                isChargingStatusAvailable = true, isPowerConnected = true,
                chargingEtaMinutes = if (etaAvailable) 327L else null,
                isChargingEtaTracking = etaAvailable
            ))
            val id = 1400 + index
            setWidgetOptions(id, PrecisionTelemetryWidgetProvider::class.java, widthDp, heightDp)
            val config = WidgetConfig(brightnessMode = WidgetBrightnessMode.DARK, frameStyle = WidgetFrameStyle.DOUBLE_RIM)
            val view = provider.createRemoteViews(context, data, id, config).apply(context, FrameLayout(context))
            measureAndLayoutWidget(view, widthDp, heightDp)
            val main = view.findViewById<View>(R.id.precision_main_row)
            val currentRow = view.findViewById<View>(R.id.precision_current_row)
            val currentValue = view.findViewById<TextView>(R.id.battery_current_line)
            val calculating = view.findViewById<TextView>(R.id.battery_current_calculating_line)
            val soh = view.findViewById<View>(R.id.metric_line_two)
            val footer = view.findViewById<View>(R.id.battery_updated_at)
            val eta = view.findViewById<TextView>(R.id.metric_line_eta)
            val root = view.findViewById<View>(R.id.widget_root)
            val slotWidthPx = calculating.width - calculating.paddingLeft - calculating.paddingRight
            val calcTextWidthPx = calculating.paint.measureText("Menghitung")
            val marginPx = slotWidthPx - calcTextWidthPx
            val gapPx = rootRelativeY(footer, root) - (rootRelativeY(soh, root) + soh.height)
            println("SPG_PRECISION_NATIVE_CALC host=${widthDp}x${heightDp}dp calcTextWidthPx=$calcTextWidthPx slotWidthPx=$slotWidthPx marginPx=$marginPx left=${calculating.left} height=${calculating.height} lines=${calculating.lineCount} gapPx=$gapPx etaVisibility=${eta.visibility}")
            if (currentRow.visibility != View.GONE) failures += "numeric current row must be GONE while calculating at $widthDp×$heightDp"
            if (currentValue.text.isNotEmpty()) failures += "numeric mA text must clear while calculating at $widthDp×$heightDp"
            if (calculating.visibility != View.VISIBLE || calculating.text.toString() != "Menghitung") failures += "calculating line missing at $widthDp×$heightDp"
            if (calculating.left != 0 || calculating.lineCount != 1) failures += "calculating line alignment/line count mismatch at $widthDp×$heightDp"
            if (calculating.textSize / context.resources.displayMetrics.density != 8f) failures += "calculating text size mismatch at $widthDp×$heightDp"
            if (calculating.typeface.isBold) failures += "calculating line must be regular at $widthDp×$heightDp"
            if (calculating.height !in 8..12) failures += "calculating line height out of range at $widthDp×$heightDp: ${calculating.height}"
            if (widthDp > 104 && (calculating.layout.getEllipsisCount(0) != 0 || marginPx < 10f * context.resources.displayMetrics.density)) failures += "full calculating text lacks 10dp safety margin at $widthDp×$heightDp"
            if (widthDp > 104 && (eta.visibility != View.VISIBLE || eta.text.toString() != "ETA\u00A05j27m")) failures += "charging ETA missing at $widthDp×$heightDp"
            if (heightDp > 110 && gapPx < 0f) failures += "calculating line overlaps footer at $widthDp×$heightDp: gap=$gapPx"
        }
        assertTrue(failures.joinToString("\n"), failures.isEmpty())
    }

    @Test
    fun precisionWidgetRuntimeAndPreviewInflateWithWeightedFrameSpacers() {
        listOf(R.layout.widget_precision_telemetry, R.layout.widget_precision_telemetry_preview).forEach { layoutId ->
            val parser = context.resources.getLayout(layoutId)
            try {
                while (parser.eventType != XmlPullParser.END_DOCUMENT) {
                    if (parser.eventType == XmlPullParser.START_TAG) {
                        assertFalse("RemoteViews-safe layout must not use raw View or Space tags", parser.name == "View" || parser.name == "Space")
                    }
                    parser.next()
                }
            } finally { parser.close() }
            val root = LayoutInflater.from(context).inflate(layoutId, FrameLayout(context), false)
            val left = root.findViewById<LinearLayout>(R.id.precision_main_row)
            assertNotNull("Left column must inflate", left)
            val divider = root.findViewById<View>(R.id.precision_status_divider)
            assertNotNull("Divider must inflate", divider)
            assertEquals(1f, divider.layoutParams.height / context.resources.displayMetrics.density, 0.5f)
            assertEquals(View.IMPORTANT_FOR_ACCESSIBILITY_NO, divider.importantForAccessibility)
            val status = root.findViewById<TextView>(R.id.battery_status_line)
            assertEquals(left.indexOfChild(status) + 1, left.indexOfChild(divider))
            assertEquals(3f, (divider.layoutParams as LinearLayout.LayoutParams).topMargin / context.resources.displayMetrics.density, 0.5f)
            assertEquals(4f, left.paddingTop / context.resources.displayMetrics.density, 0.5f)
            assertEquals(4f, left.paddingBottom / context.resources.displayMetrics.density, 0.5f)
            val contentRow = left.parent as LinearLayout
            assertEquals(5f, contentRow.paddingStart / context.resources.displayMetrics.density, 0.5f)
            listOf(R.id.precision_middle_spacer, R.id.precision_bottom_spacer).forEach { id ->
                val spacer = root.findViewById<View>(id)
                assertTrue(spacer is FrameLayout)
                val params = spacer.layoutParams as LinearLayout.LayoutParams
                assertEquals(0, params.height)
                assertEquals(if (id == R.id.precision_middle_spacer) 0.8f else 1.2f, params.weight, 0f)
            }
        }
        val remote = PrecisionTelemetryWidgetProvider().createRemoteViews(context, snapshot)
            .apply(context, FrameLayout(context))
        assertNotNull(remote.findViewById<View>(R.id.precision_status_divider))
    }

    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Test
    fun precisionPercentUsesLargestSafeRegularFontFor47DpSlot() {
        val density = context.resources.displayMetrics.density
        val slotWidthPx = 47f * density
        fun width(typeface: android.graphics.Typeface, sizeDp: Float): Float =
            TextPaint().apply {
                this.typeface = typeface
                textSize = sizeDp * density
                isSubpixelText = true
            }.measureText("100%")
        val regular = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
        val regular18 = width(regular, 18f)
        val regular19 = width(regular, 19f)
        val regular22 = width(regular, 22f)
        val regular23 = width(regular, 23f)
        val regular24 = width(regular, 24f)
        println("SPG_PERCENT_WIDTHS_47DP regular18=$regular18 regular19=$regular19 regular22=$regular22 regular23=$regular23 regular24=$regular24 slot=$slotWidthPx")
        assertTrue("Regular 22dp 100% exceeds the 47dp slot", regular22 > slotWidthPx)
        assertTrue("Regular 23dp 100% exceeds the 47dp slot", regular23 > slotWidthPx)
        assertTrue("Regular 24dp 100% exceeds the 47dp slot", regular24 > slotWidthPx)
        assertTrue("Regular 19dp leaves less than the required safety margin", regular19 > 45f * density)
        assertTrue("Regular 18dp must leave at least 2.5dp safety margin", regular18 <= 44.5f * density)
        val percent = render(PrecisionTelemetryWidgetProvider()).findViewById<TextView>(R.id.battery_percent)
        assertEquals(18f, percent.textSize / density, 0.5f)
        assertEquals(regular, percent.typeface)
    }

    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Test
    fun precisionWidgetShowsSignedCurrentAndAllFiveTelemetryLinesWithoutEllipsis() {
        val discharging = snapshot.copy(telemetry = snapshot.telemetry.copy(
            batteryPercent = 100, currentMa = 1500, batteryChargeStatus = BatteryChargeStatus.DISCHARGING,
            isChargingStatusAvailable = true, isPowerConnected = false,
            temperatureCelsius = 37.8f, sohPercent = 97f
        ))
        val provider = PrecisionTelemetryWidgetProvider()
        val widgetId = 1190
        setWidgetOptions(widgetId, PrecisionTelemetryWidgetProvider::class.java, 145, 185)
        val view = provider.createRemoteViews(context, discharging, widgetId, WidgetConfig()).apply(context, FrameLayout(context))
        assertEquals(30f, view.findViewById<TextView>(R.id.battery_percent).textSize / context.resources.displayMetrics.density, 0.5f)
        assertEquals("100", view.findViewById<TextView>(R.id.battery_percent).text.toString());assertEquals("%", view.findViewById<TextView>(R.id.battery_percent_symbol).text.toString())
        listOf(R.id.precision_current_row, R.id.precision_temperature_row, R.id.precision_voltage_row, R.id.precision_power_row).forEach { rowId ->
            val metricRow = view.findViewById<android.widget.LinearLayout>(rowId)
            assertEquals(android.widget.LinearLayout.HORIZONTAL, metricRow.orientation)
            assertEquals(2, metricRow.childCount)
        }
        assertEquals("•\u2009Discharge", view.findViewById<TextView>(R.id.battery_status_line).text.toString())
        assertEquals("-", view.findViewById<TextView>(R.id.battery_current_sign).text.toString())
        assertEquals("1500 mA", view.findViewById<TextView>(R.id.battery_current_line).text.toString())
        assertEquals(View.VISIBLE, view.findViewById<View>(R.id.precision_current_row).visibility)
        assertEquals(View.GONE, view.findViewById<View>(R.id.battery_current_calculating_line).visibility)
        assertEquals("37.8 °C", view.findViewById<TextView>(R.id.metric_line_one).text.toString())
        assertEquals("4.12 V", view.findViewById<TextView>(R.id.metric_line_volt).text.toString())
        assertEquals("-", view.findViewById<TextView>(R.id.metric_line_watt_sign).text.toString())
        assertEquals("7.4 W", view.findViewById<TextView>(R.id.metric_line_watt).text.toString())
        assertEquals(View.GONE, view.findViewById<View>(R.id.metric_line_eta).visibility)
        assertEquals("SOH 97%", view.findViewById<TextView>(R.id.metric_line_two).text.toString())

        val charging = discharging.copy(telemetry = discharging.telemetry.copy(
            batteryChargeStatus = BatteryChargeStatus.CHARGING, isPowerConnected = true
        ))
        val chargingView = provider.createRemoteViews(context, charging, widgetId, WidgetConfig()).apply(context, FrameLayout(context))
        assertEquals("+", chargingView.findViewById<TextView>(R.id.battery_current_sign).text.toString())
        assertEquals("1500 mA", chargingView.findViewById<TextView>(R.id.battery_current_line).text.toString())
        assertEquals(View.VISIBLE, chargingView.findViewById<View>(R.id.precision_current_row).visibility)
        assertEquals(View.GONE, chargingView.findViewById<View>(R.id.battery_current_calculating_line).visibility)

        val calculating = discharging.copy(telemetry = discharging.telemetry.copy(currentMa = null))
        val calculatingView = provider.createRemoteViews(context, calculating, widgetId, WidgetConfig()).apply(context, FrameLayout(context))
        assertEquals("", calculatingView.findViewById<TextView>(R.id.battery_current_sign).text.toString())
        assertEquals(View.GONE, calculatingView.findViewById<View>(R.id.precision_current_row).visibility)
        assertEquals("", calculatingView.findViewById<TextView>(R.id.battery_current_line).text.toString())
        val calculatingLine = calculatingView.findViewById<TextView>(R.id.battery_current_calculating_line)
        assertEquals("Menghitung", calculatingLine.text.toString())
        assertEquals(View.VISIBLE, calculatingLine.visibility)
        assertEquals(8f, calculatingLine.textSize / context.resources.displayMetrics.density, 0.5f)
        assertFalse(calculatingLine.typeface.isBold)

        listOf(view, chargingView, calculatingView).forEach { rendered ->
            measureAndLayoutWidget(rendered, widthDp = 145, heightDp = 185)
            val currentRowVisible = rendered.findViewById<View>(R.id.precision_current_row).visibility == View.VISIBLE
            val textIds = mutableListOf(R.id.battery_percent, R.id.battery_percent_symbol, R.id.battery_status_line,
                R.id.metric_line_one, R.id.metric_line_volt, R.id.metric_line_watt, R.id.metric_line_two)
            if (currentRowVisible) textIds += R.id.battery_current_line else textIds += R.id.battery_current_calculating_line
            textIds.forEach { id ->
                val text = rendered.findViewById<TextView>(id)
                assertEquals("No ellipsis for $id: ${text.text}", 0, text.layout.getEllipsisCount(0))
                assertTrue("Text width exceeds its slot for $id: ${text.text}", text.layout.getLineWidth(0) <= text.width + 0.5f)
            }
            val divider = rendered.findViewById<View>(R.id.precision_status_divider)
            val percent = rendered.findViewById<TextView>(R.id.battery_percent)
            if (rendered === view) {
                assertEquals("100", percent.text.toString())
                assertEquals("•\u2009Discharge", rendered.findViewById<TextView>(R.id.battery_status_line).text.toString())
                assertTrue("100% row must be wrap-content", rendered.findViewById<View>(R.id.battery_percent_row).layoutParams.width == ViewGroup.LayoutParams.WRAP_CONTENT)
            }
            val status = rendered.findViewById<TextView>(R.id.battery_status_line)
            val current = rendered.findViewById<TextView>(R.id.battery_current_line)
            val temperature = rendered.findViewById<TextView>(R.id.metric_line_one)
            val soh = rendered.findViewById<TextView>(R.id.metric_line_two)
            assertTrue("Percent must remain above status", percent.bottom <= status.top + 1)
            assertTrue("Status must remain above divider", status.bottom <= divider.top + 1)
            val activeCurrentLine = if (currentRowVisible) rendered.findViewById<View>(R.id.precision_current_row)
                else rendered.findViewById<View>(R.id.battery_current_calculating_line)
            assertTrue("Current/calculating line must remain below divider", activeCurrentLine.top >= divider.bottom - 1)
            assertTrue("Current/calculating line and temperature must not overlap", activeCurrentLine.bottom <= rendered.findViewById<View>(R.id.precision_temperature_row).top + 1)
            assertTrue("Temperature and voltage must not overlap", rendered.findViewById<View>(R.id.precision_temperature_row).bottom <= rendered.findViewById<View>(R.id.precision_voltage_row).top + 1)
            val contentRow = rendered.findViewById<View>(R.id.precision_content_row)
            assertTrue("SOH must clear the 4dp bottom inset", soh.bottom <= contentRow.bottom - 4f * context.resources.displayMetrics.density + 1f)
            assertTrue("SOH must remain above the translated footer", soh.bottom <= rendered.findViewById<View>(R.id.battery_updated_at).top + 1)
            val timestamp = rendered.findViewById<TextView>(R.id.battery_updated_at)
            assertEquals(View.VISIBLE, timestamp.visibility)
            assertTrue(timestamp.height > 0)
            assertEquals(null, timestamp.ellipsize)
            assertTrue("Timestamp must retain HH:mm format: ${timestamp.text}",
                timestamp.text.toString().matches(Regex("\\d{2}:\\d{2}")))
        }
    }

    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Test
    fun precisionGaugeKeepsTerminalOutlineCornersAndFillInsideBitmapAtEveryLevel() {
        val provider = PrecisionTelemetryWidgetProvider()
        listOf(BatteryChargeStatus.CHARGING, BatteryChargeStatus.DISCHARGING).forEach { status ->
            listOf(0, 20, 58, 59, 60, 61, 100, -1).forEach { level ->
                val telemetry = snapshot.telemetry.copy(
                    batteryPercent = level.takeIf { it >= 0 }, currentMa = 334, batteryChargeStatus = status,
                    isChargingStatusAvailable = true, isPowerConnected = status == BatteryChargeStatus.CHARGING
                )
                val rendered = provider.createRemoteViews(context, snapshot.copy(telemetry = telemetry))
                    .apply(context, FrameLayout(context))
                val image = rendered.findViewById<ImageView>(R.id.battery_tank)
                val bitmap = (image.drawable as BitmapDrawable).bitmap
                assertTrue("Gauge bitmap axis exceeds 512px", bitmap.width <= 512 && bitmap.height <= 512)
                assertEquals((42f * context.resources.displayMetrics.density).toInt(), bitmap.width)
                assertEquals((76f * context.resources.displayMetrics.density).toInt(), bitmap.height)
                assertEquals("Gauge bitmap width at $level% / $status", 42f,
                    bitmap.width / context.resources.displayMetrics.density, 0.5f)
                assertEquals("Gauge bitmap height at $level% / $status", 76f,
                    bitmap.height / context.resources.displayMetrics.density, 0.5f)
                listOf(
                    bitmap.getPixel(0, 0), bitmap.getPixel(bitmap.width - 1, 0),
                    bitmap.getPixel(0, bitmap.height - 1), bitmap.getPixel(bitmap.width - 1, bitmap.height - 1)
                ).forEachIndexed { corner, pixel ->
                    assertEquals("Gauge corner clipped at corner=$corner level=$level status=$status",
                        0, android.graphics.Color.alpha(pixel))
                }
                assertTrue("Top terminal missing at $level% / $status",
                    android.graphics.Color.alpha(bitmap.getPixel(bitmap.width / 2, 0)) > 0)
                assertTrue("Bottom outline missing at $level% / $status",
                    android.graphics.Color.alpha(bitmap.getPixel(bitmap.width / 2, bitmap.height - 1)) > 0)
                val fillColor = resolveWidgetBatteryRingColor(null, status, WidgetPalette.fallback().accent)
                val fillPixel = bitmap.getPixel(bitmap.width / 2, bitmap.height - 10)
                if (level in 20..100) assertEquals("Fill missing at $level% / $status", fillColor, fillPixel)
                else assertFalse("Unexpected fill at $level% / $status", fillPixel == fillColor)
            }
        }
    }

    @Test fun tacticalStatusStripOmitsSohAndDischargingEtaAcrossAllWidthTiers() {
        val discharging = snapshot.copy(
            telemetry = snapshot.telemetry.copy(
                batteryChargeStatus = BatteryChargeStatus.DISCHARGING,
                isChargingStatusAvailable = true,
                isPowerConnected = false,
                dischargingEtaMinutes = 80L,
                dischargingEtaUpdatedAtMillis = System.currentTimeMillis(),
                sohPercent = 96f
            )
        )
        val compactId = 981
        setWidgetOptions(compactId, TacticalHudWidgetProvider::class.java, 180, 40)
        val compact = TacticalHudWidgetProvider().createRemoteViews(context, discharging, compactId, WidgetConfig())
            .apply(context, FrameLayout(context))
        assertFalse(collectTextValues(compact).any { it.contains("SOH") || it.contains("~1j20m") })

        val mediumId = 982
        setWidgetOptions(mediumId, TacticalHudWidgetProvider::class.java, 240, 40)
        val medium = TacticalHudWidgetProvider().createRemoteViews(context, discharging, mediumId, WidgetConfig())
            .apply(context, FrameLayout(context))
        assertEquals("", medium.findViewById<TextView>(R.id.hud_metric_detail).text.toString())
        assertFalse(collectTextValues(medium).any { it.contains("SOH") || it.contains("~1j 20m") })

        val fullId = 983
        setWidgetOptions(fullId, TacticalHudWidgetProvider::class.java, 320, 40)
        val full = TacticalHudWidgetProvider().createRemoteViews(context, discharging, fullId, WidgetConfig())
            .apply(context, FrameLayout(context))
        assertEquals("", full.findViewById<TextView>(R.id.hud_metric_detail).text.toString())
        assertFalse(collectTextValues(full).any { it.contains("SOH") || it.contains("~1j 20m") })

        val charging = discharging.copy(
            telemetry = discharging.telemetry.copy(
                batteryChargeStatus = BatteryChargeStatus.CHARGING,
                isPowerConnected = true,
                chargingEtaMinutes = 80L,
                isChargingEtaTracking = true
            )
        )
        val chargingFull = TacticalHudWidgetProvider().createRemoteViews(context, charging, fullId, WidgetConfig())
            .apply(context, FrameLayout(context))
        assertEquals("~1j 20m penuh", chargingFull.findViewById<TextView>(R.id.hud_metric_detail).text.toString())
        assertFalse(collectTextValues(chargingFull).any { it.contains("SOH") })
    }

        @Test fun tacticalStatusStripShowsConfiguredCompanionMetricsAndTwoStatusRows() {
        val config = WidgetConfig(
            metricOrder = listOf(WidgetMetric.POWER_W, WidgetMetric.VOLTAGE_V),
            visibleMetrics = setOf(WidgetMetric.POWER_W, WidgetMetric.VOLTAGE_V)
        )
        setWidgetOptions(979, TacticalHudWidgetProvider::class.java, 320, 40)
        val view = TacticalHudWidgetProvider().createRemoteViews(context, snapshot, 979, config)
            .apply(context, FrameLayout(context))
        assertEquals("84%", view.findViewById<TextView>(R.id.hud_battery_percent).text.toString())
        assertTrue(view.findViewById<TextView>(R.id.hud_battery_status_detail).text.toString().contains("mA"))
        assertTrue(view.findViewById<TextView>(R.id.hud_metric_line).text.toString().contains("W"))
        assertTrue(view.findViewById<TextView>(R.id.hud_metric_line).text.toString().contains("V"))
        assertEquals(14f, view.findViewById<View>(R.id.hud_battery_tank).layoutParams.width / context.resources.displayMetrics.density, 0.5f)
        assertEquals(View.VISIBLE, view.findViewById<View>(R.id.widget_settings_button).visibility)
        assertFalse(collectTextValues(view).any { it.matches(Regex("\\d{2}:\\d{2}")) })
    }

    @Test fun widgetConfigurationPreviewUsesApprovedPrecisionAndMatrixHeights() {
        assertEquals(132, widgetPreviewHeightDp(PrecisionTelemetryWidgetProvider::class.java.name))
        assertEquals(168, widgetPreviewHeightDp(TelemetryMatrixWidgetProvider::class.java.name))
        assertEquals(48, widgetPreviewHeightDp(TacticalHudWidgetProvider::class.java.name))
        assertEquals(148, widgetPreviewHeightDp(BentoDeckWidgetProvider::class.java.name))
        assertEquals("Setelan Widget · 2×1 Status Strip", tacticalHudConfigTitle(180))
        assertEquals("Setelan Widget · 3×1 Status Strip", tacticalHudConfigTitle(240))
        assertEquals("Setelan Widget · 4×1 Status Strip", tacticalHudConfigTitle(320))
    }

    @Test fun bentoDeckShowsPermissionGuidanceWithoutPhoneTelemetry() {
 shadowOf(context.applicationContext as Application).denyPermissions(Manifest.permission.BLUETOOTH_CONNECT);BluetoothAccessorySnapshotStore(context).write(BluetoothAccessorySnapshot(permissionGranted=false,adapterEnabled=null))
 val v=render(BentoDeckWidgetProvider());assertTrue(v.findViewById<TextView>(R.id.hub_empty_state).text.toString().contains("Setelan Android → Aplikasi → Superd Guard → Izin."));assertEquals("Atur Izin ›",v.findViewById<TextView>(R.id.hub_action_button).text.toString());assertEquals("↻",v.findViewById<TextView>(R.id.hub_refresh_button).text.toString());assertEquals(View.VISIBLE,v.findViewById<View>(R.id.widget_settings_button).visibility);assertFalse(collectTextValues(v).any{it.contains("SOH")||it.contains("DRAIN")})
}

    @Test fun bentoDeckShowsNeverConnectedEmptyState() {
 shadowOf(context.applicationContext as Application).grantPermissions(Manifest.permission.BLUETOOTH_CONNECT);BluetoothAccessorySnapshotStore(context).write(BluetoothAccessorySnapshot(permissionGranted=true,adapterEnabled=true))
 val v=render(BentoDeckWidgetProvider());assertEquals(View.VISIBLE,v.findViewById<View>(R.id.hub_empty_state).visibility);assertEquals("Belum ada aksesori terhubung", v.findViewById<TextView>(R.id.hub_empty_state).text.toString());assertEquals(View.GONE,v.findViewById<View>(R.id.hub_action_button).visibility)
}

    @Test
    fun bentoDeckRendersUnavailableBluetoothBatteryAsDashInsteadOfZeroPercent() {
        shadowOf(context.applicationContext as Application).grantPermissions(Manifest.permission.BLUETOOTH_CONNECT)
        BluetoothAccessorySnapshotStore(context).write(BluetoothAccessorySnapshot(
            accessories = listOf(
                BluetoothAccessory("Unknown TWS", "Audio", -1, "HEADSET", "AA:BB:CC:DD:EE:01"),
                BluetoothAccessory("Known TWS", "Audio", 65, "HEADSET", "AA:BB:CC:DD:EE:02")
            ),
            permissionGranted = true,
            adapterEnabled = true
        ))
        val view = render(BentoDeckWidgetProvider())
        assertEquals("—", view.findViewById<TextView>(R.id.hub_accessory_2_percent).text.toString())
        assertFalse(view.findViewById<TextView>(R.id.hub_accessory_2_percent).text.toString().contains("0%"))
        assertEquals(View.INVISIBLE, view.findViewById<View>(R.id.hub_accessory_2_bar).visibility)
    }

    @Test fun bentoDeckShowsSingleAccessoryWithHybridFocusRing() {
 shadowOf(context.applicationContext as Application).grantPermissions(Manifest.permission.BLUETOOTH_CONNECT);BluetoothAccessorySnapshotStore(context).write(BluetoothAccessorySnapshot(accessories=listOf(BluetoothAccessory("Wireless Earbuds","Audio",75,"HEADSET")),updatedAtMillis=1700000000000L,permissionGranted=true,adapterEnabled=true))
 val v=render(BentoDeckWidgetProvider());assertEquals(View.GONE,v.findViewById<View>(R.id.hub_accessory_list).visibility);assertEquals(View.VISIBLE,v.findViewById<View>(R.id.hub_accessory_single).visibility);assertEquals("75%",v.findViewById<TextView>(R.id.hub_accessory_single_percent).text.toString());assertEquals("Wireless Earbuds",v.findViewById<TextView>(R.id.hub_accessory_single_name).text.toString());assertEquals("Baterai 75%",v.findViewById<TextView>(R.id.hub_accessory_single_detail).text.toString());assertEquals(android.widget.LinearLayout.VERTICAL,(v.findViewById<View>(R.id.hub_accessory_single) as android.widget.LinearLayout).orientation);assertEquals(1,v.findViewById<TextView>(R.id.hub_accessory_single_name).maxLines);assertEquals(58f,v.findViewById<View>(R.id.hub_accessory_single_ring).layoutParams.width/context.resources.displayMetrics.density,0.5f)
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
 val v=render(BentoDeckWidgetProvider());val p=v.findViewById<TextView>(R.id.hub_accessory_1_name).layoutParams as android.widget.LinearLayout.LayoutParams;assertEquals(1f,p.weight,0f);assertEquals(36f,v.findViewById<View>(R.id.hub_refresh_button).layoutParams.height/context.resources.displayMetrics.density,0.5f);assertEquals(24f,v.findViewById<View>(R.id.hub_refresh_button).layoutParams.width/context.resources.displayMetrics.density,0.5f);assertEquals(24f,v.findViewById<View>(R.id.widget_settings_button).layoutParams.width/context.resources.displayMetrics.density,0.5f);assertEquals(22f,(v.findViewById<View>(R.id.hub_updated_at).parent as View).layoutParams.height/context.resources.displayMetrics.density,0.5f);assertEquals(36f,v.findViewById<View>(R.id.hub_page_button).layoutParams.height/context.resources.displayMetrics.density,0.5f)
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

    @Test fun telemetryMatrixPreservesFourSlotsAndFooterTimestamp() {
 val cfg=WidgetConfig(metricOrder=listOf(WidgetMetric.TEMPERATURE_C,WidgetMetric.VOLTAGE_V,WidgetMetric.CURRENT_MA,WidgetMetric.SOH_PERCENT),visibleMetrics=setOf(WidgetMetric.TEMPERATURE_C,WidgetMetric.VOLTAGE_V,WidgetMetric.CURRENT_MA,WidgetMetric.SOH_PERCENT));val v=render(TelemetryMatrixWidgetProvider(),config=cfg);assertEquals("34.2 °C",v.findViewById<TextView>(R.id.matrix_metric_1_value).text.toString());assertEquals("4.12 V",v.findViewById<TextView>(R.id.matrix_metric_2_value).text.toString());assertEquals("+1850 mA",v.findViewById<TextView>(R.id.matrix_metric_3_value).text.toString());assertEquals("96%",v.findViewById<TextView>(R.id.matrix_metric_4_value).text.toString());assertTrue(v.findViewById<TextView>(R.id.matrix_updated_at).text.toString().matches(Regex("\\d{2}:\\d{2}")))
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
        assertEquals("—", view.findViewById<TextView>(R.id.metric_line_one).text.toString())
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
        assertEquals(42f, view.findViewById<View>(R.id.battery_tank).layoutParams.width / density, 0.5f)
        assertEquals(76f, view.findViewById<View>(R.id.battery_tank).layoutParams.height / density, 0.5f)
        assertEquals(18f, view.findViewById<TextView>(R.id.battery_percent).textSize / density, 0.5f)
        assertEquals(View.VISIBLE, view.findViewById<View>(R.id.metric_line_two).visibility)
    }

    @Test fun precisionGaugeApi30UsesPortraitOptionsAndIntrinsicXmlSizing() {
        val options = android.os.Bundle().apply {
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 180)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 110)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 220)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 164)
        }
        // Exercise the API 30 option contract without requiring Robolectric's API 30 SDK jar.
        assertEquals(PrecisionGaugeDimensions(51, 94), precisionGaugeDimensions(options, sdkInt = 30))

        val xmlView = LayoutInflater.from(context).inflate(R.layout.widget_precision_telemetry, null)
        val image = xmlView.findViewById<ImageView>(R.id.battery_tank)
        assertEquals(ViewGroup.LayoutParams.WRAP_CONTENT, image.layoutParams.width)
        assertEquals(ViewGroup.LayoutParams.WRAP_CONTENT, image.layoutParams.height)
        assertTrue(image.adjustViewBounds)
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
        assertEquals("Charging", tactical.findViewById<TextView>(R.id.hud_battery_status).text.toString())
        assertTrue(tactical.findViewById<TextView>(R.id.hud_battery_status_detail).text.toString().startsWith("+2500 mA"))
        assertTrue(tactical.findViewById<TextView>(R.id.hud_battery_status_detail).text.toString().contains("42.5 °C"))
        assertTrue(tactical.findViewById<TextView>(R.id.hud_metric_line).text.toString().startsWith("+18.5 W · 4.35 V"))
        assertEquals(View.VISIBLE, tactical.findViewById<View>(R.id.hud_battery_status).visibility)
        assertEquals(View.VISIBLE, tactical.findViewById<View>(R.id.hud_metric_line).visibility)

        val matrix = TelemetryMatrixWidgetProvider().createRemoteViews(context, etaWorst, AppWidgetManager.INVALID_APPWIDGET_ID, WidgetConfig()).apply(context, FrameLayout(context))
        assertEquals("Tegangan", matrix.findViewById<TextView>(R.id.matrix_metric_2_label).text.toString())
        assertEquals("4.35 V", matrix.findViewById<TextView>(R.id.matrix_metric_2_value).text.toString())
        assertEquals("Arus Baterai", matrix.findViewById<TextView>(R.id.matrix_metric_3_label).text.toString())
        assertEquals("+2500 mA", matrix.findViewById<TextView>(R.id.matrix_metric_3_value).text.toString())
        assertEquals("SOH", matrix.findViewById<TextView>(R.id.matrix_metric_4_label).text.toString())
        assertEquals("96%", matrix.findViewById<TextView>(R.id.matrix_metric_4_value).text.toString())
        val fullChargingMatrix = TelemetryMatrixWidgetProvider().createRemoteViews(context, worst, AppWidgetManager.INVALID_APPWIDGET_ID, WidgetConfig()).apply(context, FrameLayout(context))
        assertEquals("4.35 V", fullChargingMatrix.findViewById<TextView>(R.id.matrix_metric_2_value).text.toString())
        assertEquals("+2500 mA", fullChargingMatrix.findViewById<TextView>(R.id.matrix_metric_3_value).text.toString())


        val full = worst.copy(telemetry = worst.telemetry.copy(
            batteryPercent = 100,
            batteryChargeStatus = com.superdenot.powerguard.domain.model.BatteryChargeStatus.FULL,
            isPowerConnected = true
        ))
        val fullStripId = 943
        setWidgetOptions(fullStripId, TacticalHudWidgetProvider::class.java, width = 320, height = 40)
        val fullStrip = TacticalHudWidgetProvider()
            .createRemoteViews(context, full, fullStripId, WidgetConfig())
            .apply(context, FrameLayout(context))
        // 320dp resolves to FULL_4X1: status, companion telemetry, and fallback metric
        // are rendered in their dedicated views with the full-width unit spacing.
        assertEquals("Full", fullStrip.findViewById<TextView>(R.id.hud_battery_status).text.toString())
        assertEquals("+2500 mA · 42.5 °C", fullStrip.findViewById<TextView>(R.id.hud_battery_status_detail).text.toString())
        assertEquals("+18.5 W · 4.35 V", fullStrip.findViewById<TextView>(R.id.hud_metric_line).text.toString())
        assertEquals("", fullStrip.findViewById<TextView>(R.id.hud_metric_detail).text.toString())
        assertFalse(collectTextValues(fullStrip).any { it.contains("SOH") })
        assertEquals(View.VISIBLE, fullStrip.findViewById<View>(R.id.hud_battery_tank).visibility)
        assertEquals(View.VISIBLE, fullStrip.findViewById<View>(R.id.widget_settings_button).visibility)
        val fullMatrix = TelemetryMatrixWidgetProvider()
            .createRemoteViews(context, full, AppWidgetManager.INVALID_APPWIDGET_ID, WidgetConfig())
            .apply(context, FrameLayout(context))
        assertEquals("4.35 V", fullMatrix.findViewById<TextView>(R.id.matrix_metric_2_value).text.toString())
        assertEquals("+2500 mA", fullMatrix.findViewById<TextView>(R.id.matrix_metric_3_value).text.toString())

        val precision = PrecisionTelemetryWidgetProvider().createRemoteViews(context, worst, AppWidgetManager.INVALID_APPWIDGET_ID, WidgetConfig()).apply(context, FrameLayout(context))
        assertEquals("100", precision.findViewById<TextView>(R.id.battery_percent).text.toString());assertEquals("%", precision.findViewById<TextView>(R.id.battery_percent_symbol).text.toString())
        assertEquals("42.5 °C", precision.findViewById<TextView>(R.id.metric_line_one).text.toString())
        assertEquals("SOH 96%", precision.findViewById<TextView>(R.id.metric_line_two).text.toString())
        assertEquals(View.VISIBLE, precision.findViewById<View>(R.id.metric_line_two).visibility)
        assertEquals("+", precision.findViewById<TextView>(R.id.battery_current_sign).text.toString())
        assertEquals("2500 mA", precision.findViewById<TextView>(R.id.battery_current_line).text.toString())
        listOf(tactical, matrix, precision).flatMap(::collectTextValues).forEach { value ->
            assertFalse("Unexpected clipping marker in: $value",
                value.contains("...") || (value.contains("…") && value != "Menghitung…"))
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
            assertEquals(42f, view.findViewById<View>(R.id.battery_tank).layoutParams.width / density, 0.5f)
            assertEquals(76f, view.findViewById<View>(R.id.battery_tank).layoutParams.height / density, 0.5f)
            assertEquals(18f, view.findViewById<TextView>(R.id.battery_percent).textSize / density, 0.5f)
        }
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun precisionHeroAndInstrumentRowsFitHostSizesWithEtaAndThermalState() {
        val cases = listOf(
            Triple(104, 110, 18f),
            Triple(145, 170, 24f),
            Triple(145, 185, 30f),
            Triple(160, 185, 34f)
        )
        val failures = mutableListOf<String>()
        cases.forEachIndexed { index, (widthDp, heightDp, expectedSizeDp) ->
            val chargingCase = heightDp == 170 || heightDp == 185
            val thermal = widthDp == 145 && heightDp == 185
            val telemetry = snapshot.telemetry.copy(
                batteryPercent = 100,
                currentMa = if (chargingCase) 2136 else 1300,
                voltageMv = 4450,
                powerWatt = if (chargingCase) 18.5f else 1.3f,
                temperatureCelsius = 41.5f,
                sohPercent = 94f,
                batteryChargeStatus = if (chargingCase) BatteryChargeStatus.CHARGING else BatteryChargeStatus.DISCHARGING,
                isChargingStatusAvailable = true,
                isPowerConnected = chargingCase,
                chargingEtaMinutes = if (chargingCase) 84L else null,
                isChargingEtaTracking = chargingCase
            )
            val data = snapshot.copy(telemetry = telemetry)
            val id = 1200 + index
            setWidgetOptions(id, PrecisionTelemetryWidgetProvider::class.java, widthDp, heightDp)
            val config = if (thermal) WidgetConfig(brightnessMode = WidgetBrightnessMode.DARK, frameStyle = WidgetFrameStyle.DOUBLE_RIM)
                else WidgetConfig(brightnessMode = WidgetBrightnessMode.LIGHT, frameStyle = WidgetFrameStyle.DOUBLE_RIM)
            val view = PrecisionTelemetryWidgetProvider().createRemoteViews(context, data, id, config)
                .apply(context, FrameLayout(context))
            measureAndLayoutWidget(view, widthDp, heightDp)

            val density = context.resources.displayMetrics.density
            val root = view.findViewById<View>(R.id.widget_root)
            val body = view.findViewById<View>(R.id.precision_content_row)
            val main = view.findViewById<View>(R.id.precision_main_row)
            val percent = view.findViewById<TextView>(R.id.battery_percent)
            val percentRow = view.findViewById<View>(R.id.battery_percent_row)
            val percentSymbol = view.findViewById<TextView>(R.id.battery_percent_symbol)
            val status = view.findViewById<TextView>(R.id.battery_status_line)
            val currentSign = view.findViewById<TextView>(R.id.battery_current_sign)
            val wattSign = view.findViewById<TextView>(R.id.metric_line_watt_sign)
            val current = view.findViewById<TextView>(R.id.battery_current_line)
            val temperature = view.findViewById<TextView>(R.id.metric_line_one)
            val voltage = view.findViewById<TextView>(R.id.metric_line_volt)
            val watt = view.findViewById<TextView>(R.id.metric_line_watt)
            val eta = view.findViewById<TextView>(R.id.metric_line_eta)
            val soh = view.findViewById<TextView>(R.id.metric_line_two)
            val footer = view.findViewById<View>(R.id.battery_updated_at)
            val tankContainer = view.findViewById<View>(R.id.battery_tank_container)
            val valueUnitViews = listOf(current, temperature, view.findViewById<TextView>(R.id.metric_line_volt), watt)
            val text100WidthPx = percentRow.width.toFloat()
            val textSlotPx = main.width - main.paddingLeft - main.paddingRight
            val textMarginPx = textSlotPx - text100WidthPx
            val sohRootBottomPx = rootRelativeY(soh, root) + soh.height
            val footerRootYPx = rootRelativeY(footer, root)
            val tankContainerBottomPx = rootRelativeY(tankContainer, root) + tankContainer.height
            val gapPx = footerRootYPx - sohRootBottomPx
            fun geometry(label: String, child: View): String {
                val lines = (child as? TextView)?.lineCount ?: 0
                return "$label{top=${child.top},bottom=${child.bottom},y=${child.y},height=${child.height},lines=$lines}"
            }
            println(
                "SPG_PRECISION_NATIVE host=${widthDp}x${heightDp}dp density=$density " +
                    "hero=${expectedSizeDp}dp symbolSize=${percentSymbol.textSize / density}dp scaleY=${percent.scaleY} " +
                    "text100WidthPx=$text100WidthPx slotWidthPx=$textSlotPx marginPx=$textMarginPx " +
                    "currentSignX=${currentSign.left}..${currentSign.right} wattSignX=${wattSign.left}..${wattSign.right} " +
                    "valueUnitX=${valueUnitViews.joinToString(",") { it.left.toString() }} currentValueWidthPx=${current.layout?.getLineWidth(0) ?: 0f} currentSlotWidthPx=${current.width} listGandaPadding=${body.paddingStart}/${body.paddingEnd} " +
                    "${geometry("percent", percent)} ${geometry("status", status)} ${geometry("current", current)} " +
                    "${geometry("temperature", temperature)} ${geometry("volt", voltage)} ${geometry("watt", watt)} ${geometry("eta", eta)} ${geometry("SOH", soh)} " +
                    "sohRootBottomPx=$sohRootBottomPx footerRootYPx=$footerRootYPx tankContainerBottomPx=$tankContainerBottomPx gapPx=$gapPx"
            )

            if (currentSign.left != wattSign.left || currentSign.right != wattSign.right) failures += "sign column mismatch at $widthDp×$heightDp"
            if (currentSign.width != wattSign.width || currentSign.width / density != 6f) failures += "sign cell width mismatch at $widthDp×$heightDp"
            if ((currentSign.layout?.getLineWidth(0) ?: 0f) > currentSign.width + 0.5f || (wattSign.layout?.getLineWidth(0) ?: 0f) > wattSign.width + 0.5f) failures += "sign glyph clips at $widthDp×$heightDp"
            if (valueUnitViews.map { it.left }.distinct().size != 1) failures += "value-unit X mismatch at $widthDp×$heightDp: ${valueUnitViews.map { it.left }}"
            if (current.layout?.getLineWidth(0)?.let { it > current.width + 0.5f } == true) failures += "+2136 mA exceeds value-unit slot at $widthDp×$heightDp"
            val currentRow = view.findViewById<View>(R.id.precision_current_row)
            if (currentSign.width + current.width > currentRow.width + 0.5f) failures += "+2136 mA total row exceeds slot at $widthDp×$heightDp"
            if (body.paddingStart < (8f * density).toInt() || body.paddingEnd < (8f * density).toInt()) failures += "List Ganda inset missing at $widthDp×$heightDp"
            if (status.text.toString().startsWith("•") && status.lineCount != 1) failures += "status bullet wrapped at $widthDp×$heightDp"
            if (widthDp == 104) {
                if (text100WidthPx > textSlotPx + 0.5f) failures += "100% exceeds fallback slot at 104×110: text=$text100WidthPx slot=$textSlotPx"
                if (status.lineCount != 1) failures += "battery_status_line must remain one line at 104×110 (lines=${status.lineCount})"
                if (status.text.toString() != "Discharge") failures += "104×110 must omit bullet: ${status.text}"
                return@forEachIndexed
            }

            if (kotlin.math.abs(percent.textSize / density - expectedSizeDp) > 0.5f) failures += "hero size mismatch at $widthDp×$heightDp"
            val expectedSymbolSize = when (expectedSizeDp) { 18f -> 6.5f; 24f -> 8.5f; 30f -> 10.5f; else -> 12f }
            if (kotlin.math.abs(percentSymbol.textSize / density - expectedSymbolSize) > 0.5f) failures += "hero symbol size mismatch at $widthDp×$heightDp"
            if (percentRow.top < 0 || percentSymbol.scaleY != 1.0f) failures += "hero symbol top/scale mismatch at $widthDp×$heightDp"
            val rowTop = percentRow.top.toFloat()
            val visualTop = rowTop + percent.top - percent.height * (percent.scaleY - 1f) / 2f
            val visualBottom = rowTop + percent.bottom + percent.height * (percent.scaleY - 1f) / 2f
            val visualClearanceBelow = status.top - visualBottom
            println("SPG_PRECISION_HERO_SCALE host=${widthDp}x${heightDp}dp scaleY=${percent.scaleY} visualTop=$visualTop visualBottom=$visualBottom statusTop=${status.top} clearanceBelow=$visualClearanceBelow")
            if (percent.scaleY != 1.15f || visualTop < 0f || visualClearanceBelow < 0f) failures += "hero scale bounds/clearance invalid at $widthDp×$heightDp: top=$visualTop below=$visualClearanceBelow"
            if (percent.text.toString() != "100" || view.findViewById<TextView>(R.id.battery_percent_symbol).text.toString() != "%") failures += "100% missing at $widthDp×$heightDp"
            if (textMarginPx < 4f) failures += "100% margin below requirement at $widthDp×$heightDp: $textMarginPx"
            if (visualTop < 0f || visualClearanceBelow < 0f) failures += "hero vertical bounds/gap invalid at $widthDp×$heightDp: top=$visualTop gap=$visualClearanceBelow"
            val expectedStatus = if (chargingCase) "•\u2009Charging" else "•\u2009Discharge"
            val statusSlotWidthPx = status.width - status.paddingLeft - status.paddingRight
            val statusTextWidthPx = status.paint.measureText(status.text.toString())
            val statusRemainingWidthPx = statusSlotWidthPx - statusTextWidthPx
            println("SPG_PRECISION_STATUS_BULLET host=${widthDp}x${heightDp}dp status=${status.text} measuredTextPx=$statusTextWidthPx slotWidthPx=$statusSlotWidthPx remainingWidthPx=$statusRemainingWidthPx lines=${status.lineCount} ellipsis=${status.layout.getEllipsisCount(0)}")
            if (!status.text.toString().startsWith("•\u2009") || status.lineCount != 1 || status.layout.getEllipsisCount(0) != 0) failures += "status bullet/one-line contract failed at $widthDp×$heightDp"
            if (status.text.toString() != expectedStatus) failures += "status mismatch at $widthDp×$heightDp: ${status.text}"
            if (status.text.toString().startsWith("•") && (status.lineCount != 1 || status.layout.getEllipsisCount(0) != 0 || statusRemainingWidthPx < 2f * density)) failures += "bullet status clearance/ellipsis invalid at $widthDp×$heightDp: remaining=$statusRemainingWidthPx"
            if (currentSign.text.toString() != if (chargingCase) "+" else "-") failures += "current sign mismatch at $widthDp×$heightDp"
            if (current.text.toString() != if (chargingCase) "2136 mA" else "1300 mA") failures += "current mismatch at $widthDp×$heightDp: ${current.text}"
            if (temperature.text.toString() != "41.5 °C") failures += "temperature mismatch at $widthDp×$heightDp"
            if (voltage.text.toString() != "4.45 V") failures += "voltage mismatch at $widthDp×$heightDp"
            if (wattSign.text.toString() != if (chargingCase) "+" else "-") failures += "power sign mismatch at $widthDp×$heightDp"
            if (watt.text.toString() != if (chargingCase) "18.5 W" else "1.3 W") failures += "power mismatch at $widthDp×$heightDp: ${watt.text}"
            if (eta.visibility != View.GONE) failures += "ETA must be GONE at 100% at $widthDp×$heightDp"
            val visibleRows = listOf(percent, percentSymbol, status, currentSign, wattSign, current, temperature, voltage, watt, soh)
            visibleRows.forEach { row ->
                if (row.lineCount != 1) failures += "${row.resources.getResourceEntryName(row.id)} must remain one line at $widthDp×$heightDp (lines=${row.lineCount})"
                if (row.layout?.getEllipsisCount(0) != 0) failures += "${row.resources.getResourceEntryName(row.id)} ellipsized at $widthDp×$heightDp"
            }
            val divider = view.findViewById<View>(R.id.precision_status_divider)
            val dividerColor = (divider.background as ColorDrawable).color
            val statusColor = status.currentTextColor
            if (thermal) {
                if (dividerColor != 0x99F59E0B.toInt()) failures += "dark thermal divider color mismatch: $dividerColor"
                if (statusColor != 0xFF4ADE80.toInt()) failures += "thermal override changed Charging text color"
            } else {
                if (dividerColor != 0x66B45309.toInt()) failures += "light thermal divider color mismatch: $dividerColor"
                if (statusColor != 0xFF166534.toInt()) failures += "light thermal override changed Charging text color"
            }
            if (eta.visibility == View.VISIBLE && (eta.lineCount != 1 || eta.layout.getEllipsisCount(0) != 0)) failures += "ETA wraps/ellipsizes at $widthDp×$heightDp"
            if (heightDp > 110 && gapPx < 0f) failures += "SOH overlaps footer at $widthDp×$heightDp: gap=$gapPx"
            if (heightDp > 110 && kotlin.math.abs(sohRootBottomPx - tankContainerBottomPx) > 2f * density) {
                failures += "SOH is not aligned with tank-container bottom at $widthDp×$heightDp"
            }
        }
        assertTrue(failures.joinToString(separator = "\n"), failures.isEmpty())

        // Separate light-theme 2×2 Discharging fixture: no ETA and the neutral-blue status palette.
        val dischargingData = snapshot.copy(telemetry = snapshot.telemetry.copy(
            batteryPercent = 100,
            currentMa = 1300,
            voltageMv = 4450,
            powerWatt = 1.3f,
            temperatureCelsius = 39.7f,
            sohPercent = 94f,
            batteryChargeStatus = BatteryChargeStatus.DISCHARGING,
            isChargingStatusAvailable = true,
            isPowerConnected = false,
            chargingEtaMinutes = null,
            isChargingEtaTracking = false
        ))
        val dischargingId = 1300
        setWidgetOptions(dischargingId, PrecisionTelemetryWidgetProvider::class.java, 145, 170)
        val dischargingView = PrecisionTelemetryWidgetProvider()
            .createRemoteViews(context, dischargingData, dischargingId, WidgetConfig(brightnessMode = WidgetBrightnessMode.LIGHT))
            .apply(context, FrameLayout(context))
        measureAndLayoutWidget(dischargingView, 145, 170)
        val dischargingStatus = dischargingView.findViewById<TextView>(R.id.battery_status_line)
        assertEquals("•\u2009Discharge", dischargingStatus.text.toString())
        assertEquals(1, dischargingStatus.lineCount)
        assertEquals(0, dischargingStatus.layout.getEllipsisCount(0))
        assertEquals(0x330F172A.toInt(),
            (dischargingView.findViewById<View>(R.id.precision_status_divider).background as ColorDrawable).color)
        assertEquals(0xFF075985.toInt(), dischargingStatus.currentTextColor)
        assertEquals(View.GONE, dischargingView.findViewById<View>(R.id.metric_line_eta).visibility)

        listOf(145 to 170, 145 to 185, 160 to 185).forEachIndexed { index, (widthDp, heightDp) ->
            val id = 1310 + index
            setWidgetOptions(id, PrecisionTelemetryWidgetProvider::class.java, widthDp, heightDp)
            val doubleRim = PrecisionTelemetryWidgetProvider().createRemoteViews(
                context, dischargingData, id,
                WidgetConfig(brightnessMode = WidgetBrightnessMode.LIGHT, frameStyle = WidgetFrameStyle.DOUBLE_RIM)
            ).apply(context, FrameLayout(context))
            measureAndLayoutWidget(doubleRim, widthDp, heightDp)
            val status = doubleRim.findViewById<TextView>(R.id.battery_status_line)
            val body = doubleRim.findViewById<View>(R.id.precision_content_row)
            val slotWidthPx = status.width - status.paddingLeft - status.paddingRight
            val textWidthPx = status.paint.measureText(status.text.toString())
            val remainingWidthPx = slotWidthPx - textWidthPx
            println("SPG_PRECISION_STATUS_BULLET_DISCHARGING host=${widthDp}x${heightDp}dp text=${status.text} textWidthPx=$textWidthPx slotWidthPx=$slotWidthPx remainingWidthPx=$remainingWidthPx lines=${status.lineCount} ellipsis=${status.layout.getEllipsisCount(0)} padding=${body.paddingStart}/${body.paddingEnd}")
            assertEquals("•\u2009Discharge", status.text.toString())
            assertEquals(1, status.lineCount)
            assertEquals(0, status.layout.getEllipsisCount(0))
            assertTrue("Discharging bullet safety margin <2dp at $widthDp×$heightDp: $remainingWidthPx", remainingWidthPx >= 2f * context.resources.displayMetrics.density)
            assertTrue(body.paddingStart >= (8f * context.resources.displayMetrics.density).toInt())
            assertTrue(body.paddingEnd >= (8f * context.resources.displayMetrics.density).toInt())
            assertEquals(View.GONE, doubleRim.findViewById<View>(R.id.metric_line_eta).visibility)
        }
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun matrixUsesEffectiveWidth260DpForExpandedLabelsAndDurationOnlyEta() {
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
        setWidgetOptions(compactId, TelemetryMatrixWidgetProvider::class.java, 259, 110, maxWidth = 259)
        val compact = TelemetryMatrixWidgetProvider().createRemoteViews(context, charging, compactId, config).apply(context, FrameLayout(context))
        assertEquals("Estimasi Penuh", compact.findViewById<TextView>(R.id.matrix_metric_1_label).text.toString())
        assertEquals("~56m", compact.findViewById<TextView>(R.id.matrix_metric_1_value).text.toString())
        assertEquals("menuju penuh", compact.findViewById<TextView>(R.id.matrix_metric_1_subtitle).text.toString())
        val wideId = 955
        setWidgetOptions(wideId, TelemetryMatrixWidgetProvider::class.java, 260, 110, maxWidth = 260)
        val wide = TelemetryMatrixWidgetProvider().createRemoteViews(context, charging, wideId, config).apply(context, FrameLayout(context))
        assertEquals("Estimasi Penuh", wide.findViewById<TextView>(R.id.matrix_metric_1_label).text.toString())
        val cell = wide.findViewById<View>(R.id.matrix_metric_cell_1)
        assertEquals(5f, cell.paddingStart / context.resources.displayMetrics.density, 0.5f)
        val cellParams = cell.layoutParams as android.widget.LinearLayout.LayoutParams
        assertEquals(1f, cellParams.weight, 0f)
        assertEquals(4f, cellParams.marginEnd / context.resources.displayMetrics.density, 0.5f)
    }

    @Test fun precisionMatrixAndBentoHeaderFooterUseApprovedInsetsAndCenteredClocks() {
        val precision = LayoutInflater.from(context).inflate(R.layout.widget_precision_telemetry, null)
        val matrix = LayoutInflater.from(context).inflate(R.layout.widget_telemetry_matrix, null)
        val matrixTwo = LayoutInflater.from(context).inflate(R.layout.widget_telemetry_matrix_two, null)
        val bento = LayoutInflater.from(context).inflate(R.layout.widget_bento_deck, null)
        val density = context.resources.displayMetrics.density
        assertEquals(34f, precision.findViewById<View>(R.id.precision_header_row).layoutParams.height / density, 0.5f)
        assertEquals(6f, precision.findViewById<View>(R.id.precision_header_row).paddingTop / density, 0.5f)
        assertEquals(10f, precision.findViewById<View>(R.id.precision_header_row).paddingStart / density, 0.5f)
        assertEquals(8f, precision.findViewById<View>(R.id.precision_header_row).paddingEnd / density, 0.5f)
        assertEquals(14f, precision.findViewById<View>(R.id.battery_updated_at).layoutParams.height / density, 0.5f)
        assertEquals(0f, precision.findViewById<View>(R.id.battery_updated_at).paddingTop / density, 0.5f)
        assertEquals(2f, precision.findViewById<View>(R.id.battery_updated_at).paddingBottom / density, 0.5f)
        assertEquals(-3f, precision.findViewById<View>(R.id.battery_updated_at).translationY / density, 0.5f)
        assertEquals(28f, precision.findViewById<View>(R.id.widget_settings_button).layoutParams.width / density, 0.5f)
        assertEquals(28f, precision.findViewById<View>(R.id.widget_settings_button).layoutParams.height / density, 0.5f)
        assertTrue((precision.findViewById<View>(R.id.precision_header_row) as android.widget.LinearLayout).gravity and Gravity.CENTER_VERTICAL != 0)
        assertFalse(precision.findViewById<TextView>(R.id.battery_updated_at).includeFontPadding)
        assertEquals(Gravity.CENTER, precision.findViewById<TextView>(R.id.battery_updated_at).gravity)
        val matrixHeader = matrix.findViewById<View>(R.id.matrix_header).parent as View
        assertEquals(12f, matrixHeader.paddingStart / density, 0.5f)
        assertEquals(0f, matrixHeader.paddingEnd / density, 0.5f)
        assertEquals(8f, (matrixHeader.parent as View).layoutParams.let { (it as FrameLayout.LayoutParams).rightMargin } / density, 0.5f)
        assertEquals(0f, matrixHeader.paddingTop / density, 0.5f)
        assertEquals(1f, matrix.findViewById<View>(R.id.matrix_updated_at).paddingBottom / density, 0.5f)
        assertEquals(Gravity.CENTER, matrix.findViewById<TextView>(R.id.matrix_updated_at).gravity)
        assertFalse(matrix.findViewById<TextView>(R.id.matrix_updated_at).includeFontPadding)
        val matrixTwoHeader = matrixTwo.findViewById<View>(R.id.matrix_header).parent as View
        assertEquals(12f, matrixTwoHeader.paddingStart / density, 0.5f)
        assertEquals(0f, matrixTwoHeader.paddingEnd / density, 0.5f)
        assertEquals(8f, (matrixTwoHeader.parent as View).layoutParams.let { (it as FrameLayout.LayoutParams).rightMargin } / density, 0.5f)
        assertEquals(0f, matrixTwoHeader.paddingTop / density, 0.5f)
        assertEquals(1f, matrixTwo.findViewById<View>(R.id.matrix_updated_at).paddingBottom / density, 0.5f)
        assertEquals(Gravity.CENTER, matrixTwo.findViewById<TextView>(R.id.matrix_updated_at).gravity)
        assertFalse(matrixTwo.findViewById<TextView>(R.id.matrix_updated_at).includeFontPadding)
        assertEquals(10f, (bento.findViewById<View>(R.id.hub_header).parent as View).paddingTop / density, 0.5f)
        val bentoFooter = bento.findViewById<View>(R.id.hub_updated_at).parent as View
        assertEquals(1f, bentoFooter.paddingTop / density, 0.5f)
        assertEquals(1f, bentoFooter.paddingBottom / density, 0.5f)
        assertEquals(Gravity.CENTER, bento.findViewById<TextView>(R.id.hub_updated_at).gravity)
    }

            @Test fun tacticalHudUsesSpAndBoundsTextAtLargeSystemFontScale() {
        val largeConfiguration = Configuration(context.resources.configuration).apply { fontScale = 2f }
        val scaledContext = context.createConfigurationContext(largeConfiguration)
        setWidgetOptions(983, TacticalHudWidgetProvider::class.java, 199, 40, widgetContext = scaledContext)
        val compact = TacticalHudWidgetProvider()
            .createRemoteViews(scaledContext, snapshot, 983, WidgetConfig())
            .apply(scaledContext, FrameLayout(scaledContext))
        val compactStatus = compact.findViewById<TextView>(R.id.hud_battery_status)
        val compactMetric = compact.findViewById<TextView>(R.id.hud_metric_line)
        assertEquals(1, compactStatus.maxLines)
        assertEquals(1, compactMetric.maxLines)
        assertTrue(compactStatus.textSize <= 9.5f * scaledContext.resources.displayMetrics.density + 1f)
        assertTrue(compactMetric.textSize <= 9.5f * scaledContext.resources.displayMetrics.density + 1f)
        assertEquals(View.GONE, compact.findViewById<View>(R.id.hud_battery_tank).visibility)
        assertEquals(View.GONE, compact.findViewById<View>(R.id.hud_battery_percent).visibility)
        assertEquals(View.GONE, compact.findViewById<View>(R.id.widget_settings_button).visibility)
    }

@Test fun tacticalHudUsesExactTwoThreeAndFourColumnVisibilityAndMetricTiers() {
        val data = snapshot.copy(telemetry = snapshot.telemetry.copy(
            batteryPercent = 99, currentMa = 1907, voltageMv = 4240, powerWatt = 8.1f,
            temperatureCelsius = 39.4f,
            batteryChargeStatus = BatteryChargeStatus.CHARGING,
            isChargingStatusAvailable = true, isPowerConnected = true,
            chargingEtaMinutes = 43L, isChargingEtaTracking = true, sohPercent = 88f
        ))
        val cases = listOf(
            Triple(199, TacticalHudTier.COMPACT_2X1, View.GONE),
            Triple(220, TacticalHudTier.MEDIUM_3X1, View.VISIBLE),
            Triple(320, TacticalHudTier.FULL_4X1, View.VISIBLE)
        )
        cases.forEachIndexed { i, (widthDp, tier, expectedPercentVisibility) ->
            val id = 700 + i
            setWidgetOptions(id, TacticalHudWidgetProvider::class.java, widthDp, 40)
            val view = TacticalHudWidgetProvider().createRemoteViews(context, data, id, WidgetConfig())
                .apply(context, FrameLayout(context))
            val compact = tier == TacticalHudTier.COMPACT_2X1
            assertEquals(if (tier == TacticalHudTier.FULL_4X1) View.VISIBLE else View.GONE, view.findViewById<View>(R.id.hud_battery_tank).visibility)
            assertEquals(expectedPercentVisibility, view.findViewById<View>(R.id.hud_battery_percent).visibility)
            assertEquals(if (compact) View.GONE else View.VISIBLE, view.findViewById<View>(R.id.widget_settings_button).visibility)
            if (compact) {
                val status = view.findViewById<TextView>(R.id.hud_battery_status)
                val detail = view.findViewById<TextView>(R.id.hud_battery_status_detail)
                val metric = view.findViewById<TextView>(R.id.hud_metric_line)
                val separator = view.findViewById<TextView>(R.id.hud_metric_separator)
                val eta = view.findViewById<TextView>(R.id.hud_metric_detail)
                val content = view.findViewById<LinearLayout>(R.id.hud_content_row)
                val density = context.resources.displayMetrics.density
                assertEquals("Charging", status.text.toString())
                assertEquals("+1907 mA · 39.4 °C", detail.text.toString())
                assertTrue(metric.text.toString().contains("+8.1 W"))
                assertTrue(metric.text.toString().contains("4.24 V"))
                assertEquals(View.VISIBLE, separator.visibility)
                assertEquals("·", separator.text.toString())
                assertEquals(View.VISIBLE, eta.visibility)
                assertEquals("~43m", eta.text.toString())
                assertEquals((8f * density).toInt(), content.paddingStart)
                assertEquals((8f * density).toInt(), content.paddingEnd)
                val w = (widthDp * density).toInt()
                val h = (48f * density).toInt()
                view.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY))
                view.layout(0, 0, w, h)
                listOf(status, detail, metric, eta).forEach { tv ->
                    assertEquals("Compact text clipped: ${tv.text}", 0, tv.layout?.getEllipsisCount(0) ?: 0)
                }
            } else {
                assertEquals("Charging", view.findViewById<TextView>(R.id.hud_battery_status).text.toString())
                assertTrue(view.findViewById<TextView>(R.id.hud_battery_status_detail).text.toString().contains("+1907 mA"))
                assertTrue(view.findViewById<TextView>(R.id.hud_metric_line).text.toString().contains("+8.1 W"))
                assertTrue(view.findViewById<TextView>(R.id.hud_metric_line).text.toString().contains("4.24 V"))
                val eta = if (tier == TacticalHudTier.MEDIUM_3X1) "~43m penuh" else "~43m penuh"
                assertEquals(eta, view.findViewById<TextView>(R.id.hud_metric_detail).text.toString())
                val row = view.findViewById<LinearLayout>(R.id.hud_status_row)
                val labelParams = row.getChildAt(0).layoutParams as LinearLayout.LayoutParams
                val separatorParams = row.getChildAt(1).layoutParams as LinearLayout.LayoutParams
                val detailParams = row.getChildAt(2).layoutParams as LinearLayout.LayoutParams
                assertEquals(ViewGroup.LayoutParams.WRAP_CONTENT, labelParams.width)
                assertEquals(ViewGroup.LayoutParams.WRAP_CONTENT, separatorParams.width)
                assertEquals(ViewGroup.LayoutParams.WRAP_CONTENT, detailParams.width)
                assertEquals(0f, labelParams.weight, 0f)
                assertEquals(0f, separatorParams.weight, 0f)
                assertEquals(0f, detailParams.weight, 0f)
                val metricRow = view.findViewById<LinearLayout>(R.id.hud_metric_row)
                listOf(metricRow.getChildAt(0), metricRow.getChildAt(1)).forEach { child ->
                    val p = child.layoutParams as LinearLayout.LayoutParams
                    assertEquals(ViewGroup.LayoutParams.WRAP_CONTENT, p.width)
                    assertEquals(0f, p.weight, 0f)
                }
                if (tier == TacticalHudTier.MEDIUM_3X1) {
                    val col = view.findViewById<LinearLayout>(R.id.hud_text_column)
                    assertEquals(0, (col.layoutParams as LinearLayout.LayoutParams).marginEnd)
                    assertEquals((48f * context.resources.displayMetrics.density).toInt(), view.findViewById<LinearLayout>(R.id.hud_content_row).paddingEnd)
                    assertEquals((6f * context.resources.displayMetrics.density).toInt(), view.findViewById<TextView>(R.id.hud_battery_percent).paddingStart)
                }
            }
        }
    }

        @Test
    fun tacticalHudStatusAndMetricRowsAreCenteredAndStatusSeparatorExistsAcrossAllTiers() {
        val states = listOf(
            Triple(BatteryChargeStatus.CHARGING, true, "Charging"),
            Triple(BatteryChargeStatus.DISCHARGING, false, "Discharging"),
            Triple(BatteryChargeStatus.UNKNOWN, false, "Unknown")
        )
        listOf(180 to 1121, 240 to 1122, 320 to 1123).forEach { (width, id) ->
            setWidgetOptions(id, TacticalHudWidgetProvider::class.java, width, 40)
            states.forEach { (status, connected, expectedLabel) ->
                val data = snapshot.copy(telemetry = snapshot.telemetry.copy(
                    batteryChargeStatus = status, isChargingStatusAvailable = true,
                    isPowerConnected = connected, currentMa = if (connected) 2090 else -389,
                    powerWatt = if (connected) 7.4f else -1.7f, voltageMv = 4250,
                    temperatureCelsius = 38.3f, chargingEtaMinutes = if (connected) 177L else null,
                    isChargingEtaTracking = connected
                ))
                val view = TacticalHudWidgetProvider().createRemoteViews(context, data, id, WidgetConfig()).apply(context, FrameLayout(context))
                val statusRow = view.findViewById<LinearLayout>(R.id.hud_status_row)
                val metricRow = view.findViewById<LinearLayout>(R.id.hud_metric_row)
                assertEquals(ViewGroup.LayoutParams.MATCH_PARENT, statusRow.layoutParams.width)
                assertEquals(ViewGroup.LayoutParams.MATCH_PARENT, metricRow.layoutParams.width)
                val expectedGravity = Gravity.CENTER
                assertEquals(expectedGravity, statusRow.gravity)
                assertEquals(expectedGravity, metricRow.gravity)
                assertEquals(expectedLabel, view.findViewById<TextView>(R.id.hud_battery_status).text.toString())
                assertEquals("·", view.findViewById<TextView>(R.id.hud_status_separator).text.toString())
                val detail = view.findViewById<TextView>(R.id.hud_battery_status_detail).text.toString()
                if (width == 180) {
                    assertEquals(if (connected) "+2090 mA · 38.3 °C" else "-389 mA · 38.3 °C", detail)
                    assertEquals(if (connected) "+7.4 W · 4.25 V" else "-1.7 W · 4.25 V",
                        view.findViewById<TextView>(R.id.hud_metric_line).text.toString())
                }
                if (width == 180 && connected) assertEquals("~2j 57m", view.findViewById<TextView>(R.id.hud_metric_detail).text.toString())
                else if (status != BatteryChargeStatus.UNKNOWN) {
                    assertTrue(detail.contains("mA"))
                    if (width != 180) assertTrue(detail.contains("38.3"))
                }
                val density = context.resources.displayMetrics.density
                val w = (width * density).toInt()
                val h = (48f * density).toInt()
                view.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY))
                view.layout(0, 0, w, h)
                listOf(R.id.hud_battery_status, R.id.hud_status_separator, R.id.hud_battery_status_detail, R.id.hud_metric_line, R.id.hud_metric_detail).forEach { textId ->
                    val tv = view.findViewById<TextView>(textId)
                    if (tv.visibility == View.VISIBLE) assertEquals("Ellipsis at " + width + "dp: " + tv.text, 0, tv.layout?.getEllipsisCount(0) ?: 0)
                }
            }
        }
    }

    @Test
    fun tacticalHudCentersFullWidthRowsUsesMonotonicTypographyAndAvoidsLongPayloadClipping() {
        data class TierCase(
            val widthDp: Int, val idBase: Int, val metricSp: Float,
            val percentSp: Float, val endInsetDp: Float, val expectedEta: String
        )
        val tiers = listOf(
            TierCase(180, 1600, 9.5f, 14f, 8f, "~1j 36m"),
            TierCase(270, 1610, 10.5f, 15f, 48f, "~1j 36m penuh"),
            TierCase(360, 1620, 13f, 21f, 48f, "~1j 36m penuh")
        )
        val density = context.resources.displayMetrics.density

        fun render(telemetry: WidgetTelemetrySnapshot, tier: TierCase, suffix: Int): View {
            val id = tier.idBase + suffix
            setWidgetOptions(id, TacticalHudWidgetProvider::class.java, tier.widthDp, 40)
            return TacticalHudWidgetProvider().createRemoteViews(
                context, snapshot.copy(telemetry = telemetry), id, WidgetConfig()
            ).apply(context, FrameLayout(context))
        }
        fun measureAndLayout(view: View, widthDp: Int) {
            val widthPx = (widthDp * density).toInt()
            val heightPx = (48f * density).toInt()
            view.measure(View.MeasureSpec.makeMeasureSpec(widthPx, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(heightPx, View.MeasureSpec.EXACTLY))
            view.layout(0, 0, widthPx, heightPx)
        }
        fun assertCenteredAndUnclipped(row: LinearLayout, label: String) {
            assertEquals("$label row width", ViewGroup.LayoutParams.MATCH_PARENT, row.layoutParams.width)
            val visible = (0 until row.childCount).map(row::getChildAt).filter { it.visibility == View.VISIBLE }
            assertTrue("$label visible content", visible.isNotEmpty())
            val left = visible.first().left
            val right = visible.last().right
            assertTrue("$label left bound", left >= 0)
            assertTrue("$label right bound", right <= row.width)
            assertEquals("$label centered group", row.width / 2f, (left + right) / 2f, 1f)
            visible.filterIsInstance<TextView>().forEach { tv ->
                assertEquals("$label TextView gravity", Gravity.CENTER, tv.gravity)
                assertEquals("$label ellipsis: ${tv.text}", 0, tv.layout?.getEllipsisCount(0) ?: 0)
            }
            assertEquals(Gravity.CENTER, row.gravity)
        }
        fun assertTierGeometry(view: View, tier: TierCase) {
            val content = view.findViewById<LinearLayout>(R.id.hud_content_row)
            val column = view.findViewById<LinearLayout>(R.id.hud_text_column)
            assertEquals(8f, content.paddingStart / density, 0.5f)
            assertEquals(tier.endInsetDp, content.paddingEnd / density, 0.5f)
            assertEquals(
                if (tier.widthDp == 180) ViewGroup.LayoutParams.MATCH_PARENT else 0,
                (column.layoutParams as LinearLayout.LayoutParams).width
            )
            assertEquals(1f, (column.layoutParams as LinearLayout.LayoutParams).weight, 0f)
            assertEquals(1f, column.paddingTop / density, 0.5f)
            assertEquals(1f, column.paddingBottom / density, 0.5f)
            val columnIndex = content.indexOfChild(column)
            val before = (0 until columnIndex).sumOf { index ->
                val child = content.getChildAt(index)
                if (child.visibility != View.VISIBLE) 0 else {
                    val margins = child.layoutParams as ViewGroup.MarginLayoutParams
                    child.width + margins.leftMargin + margins.rightMargin
                }
            }
            assertEquals("Full remaining telemetry width",
                content.width - content.paddingLeft - content.paddingRight - before, column.width)
            assertEquals(tier.metricSp, view.findViewById<TextView>(R.id.hud_battery_status).textSize / density, 0.5f)
            assertEquals(tier.metricSp, view.findViewById<TextView>(R.id.hud_battery_status_detail).textSize / density, 0.5f)
            assertEquals(tier.metricSp, view.findViewById<TextView>(R.id.hud_metric_line).textSize / density, 0.5f)
            assertEquals(tier.metricSp, view.findViewById<TextView>(R.id.hud_metric_detail).textSize / density, 0.5f)
            assertEquals(tier.percentSp, view.findViewById<TextView>(R.id.hud_battery_percent).textSize / density, 0.5f)
            val gear = view.findViewById<View>(R.id.widget_settings_button)
            if (tier.widthDp == 180) assertEquals(View.GONE, gear.visibility) else {
                assertEquals(View.VISIBLE, gear.visibility)
                assertEquals(48f, gear.layoutParams.width / density, 0.5f)
                assertEquals(48f, gear.layoutParams.height / density, 0.5f)
            }
            assertEquals(if (tier.widthDp == 360) View.VISIBLE else View.GONE,
                view.findViewById<View>(R.id.hud_battery_tank).visibility)
            assertEquals(if (tier.widthDp == 180) View.GONE else View.VISIBLE,
                view.findViewById<View>(R.id.hud_battery_percent).visibility)
            if (tier.widthDp == 270) assertEquals(6f,
                view.findViewById<TextView>(R.id.hud_battery_percent).paddingStart / density, 0.5f)
            val statusMargins = view.findViewById<TextView>(R.id.hud_status_separator).layoutParams as ViewGroup.MarginLayoutParams
            assertEquals(2f, statusMargins.marginStart / density, 0.5f)
            assertEquals(2f, statusMargins.marginEnd / density, 0.5f)
            val etaMargins = view.findViewById<TextView>(R.id.hud_metric_separator).layoutParams as ViewGroup.MarginLayoutParams
            assertEquals(2f, etaMargins.marginStart / density, 0.5f)
            assertEquals(2f, etaMargins.marginEnd / density, 0.5f)
        }
        val discharging = snapshot.telemetry.copy(
            batteryChargeStatus = BatteryChargeStatus.DISCHARGING, isChargingStatusAvailable = true,
            isPowerConnected = false, currentMa = 2090, powerWatt = 8.5f, voltageMv = 4170,
            temperatureCelsius = 39.9f, chargingEtaMinutes = 96L, isChargingEtaTracking = true
        )
        val charging = discharging.copy(
            batteryChargeStatus = BatteryChargeStatus.CHARGING, isPowerConnected = true, currentMa = 2049
        )
        val placeholder = discharging.copy(
            currentMa = null, powerWatt = null, voltageMv = null, temperatureCelsius = null
        )
        tiers.forEach { tier ->
            val dischargingView = render(discharging, tier, 1)
            measureAndLayout(dischargingView, tier.widthDp)
            assertTierGeometry(dischargingView, tier)
            assertEquals("Discharging", dischargingView.findViewById<TextView>(R.id.hud_battery_status).text.toString())
            assertEquals("-2090 mA · 39.9 °C", dischargingView.findViewById<TextView>(R.id.hud_battery_status_detail).text.toString())
            assertEquals(View.GONE, dischargingView.findViewById<View>(R.id.hud_metric_detail).visibility)
            assertEquals(View.GONE, dischargingView.findViewById<View>(R.id.hud_metric_separator).visibility)
            assertCenteredAndUnclipped(dischargingView.findViewById(R.id.hud_status_row), "Discharging Line 1 ${tier.widthDp}dp")
            assertCenteredAndUnclipped(dischargingView.findViewById(R.id.hud_metric_row), "Discharging Line 2 ${tier.widthDp}dp")

            val chargingView = render(charging, tier, 2)
            measureAndLayout(chargingView, tier.widthDp)
            assertTierGeometry(chargingView, tier)
            assertEquals("Charging", chargingView.findViewById<TextView>(R.id.hud_battery_status).text.toString())
            assertEquals("+2049 mA · 39.9 °C", chargingView.findViewById<TextView>(R.id.hud_battery_status_detail).text.toString())
            assertEquals("+8.5 W · 4.17 V", chargingView.findViewById<TextView>(R.id.hud_metric_line).text.toString())
            assertEquals(View.VISIBLE, chargingView.findViewById<View>(R.id.hud_metric_separator).visibility)
            assertEquals(View.VISIBLE, chargingView.findViewById<View>(R.id.hud_metric_detail).visibility)
            assertEquals(tier.expectedEta, chargingView.findViewById<TextView>(R.id.hud_metric_detail).text.toString())
            assertCenteredAndUnclipped(chargingView.findViewById(R.id.hud_status_row), "Charging Line 1 ${tier.widthDp}dp")
            assertCenteredAndUnclipped(chargingView.findViewById(R.id.hud_metric_row), "Charging Line 2 ${tier.widthDp}dp")

            val placeholderView = render(placeholder, tier, 3)
            measureAndLayout(placeholderView, tier.widthDp)
            assertTierGeometry(placeholderView, tier)
            assertEquals("—", placeholderView.findViewById<TextView>(R.id.hud_battery_status_detail).text.toString())
            assertEquals("—", placeholderView.findViewById<TextView>(R.id.hud_metric_line).text.toString())
            assertEquals(View.GONE, placeholderView.findViewById<View>(R.id.hud_metric_detail).visibility)
            assertEquals(View.GONE, placeholderView.findViewById<View>(R.id.hud_metric_separator).visibility)
            assertCenteredAndUnclipped(placeholderView.findViewById(R.id.hud_status_row), "Placeholder Line 1 ${tier.widthDp}dp")
            assertCenteredAndUnclipped(placeholderView.findViewById(R.id.hud_metric_row), "Placeholder Line 2 ${tier.widthDp}dp")
        }
        assertTrue(tiers[0].metricSp <= tiers[1].metricSp)
        assertTrue(tiers[1].metricSp <= tiers[2].metricSp)
    }

    @Test fun tacticalHudFullTierRetainsTankPercentGearSpacedMetricsAndSohFallback() {
        val data = snapshot.copy(telemetry = snapshot.telemetry.copy(
            batteryPercent = 91, currentMa = -802, voltageMv = 4160, powerWatt = -3.3f,
            temperatureCelsius = 36.4f, sohPercent = 92f,
            batteryChargeStatus = com.superdenot.powerguard.domain.model.BatteryChargeStatus.CHARGING,
            isPowerConnected = true, chargingEtaMinutes = null
        ))
        setWidgetOptions(749, TacticalHudWidgetProvider::class.java, 320, 40)
        val view = TacticalHudWidgetProvider().createRemoteViews(context, data, 749, WidgetConfig())
            .apply(context, FrameLayout(context))
        assertEquals(View.VISIBLE, view.findViewById<View>(R.id.hud_battery_tank).visibility)
        assertEquals(View.VISIBLE, view.findViewById<View>(R.id.hud_battery_percent).visibility)
        assertEquals(View.VISIBLE, view.findViewById<View>(R.id.widget_settings_button).visibility)
        assertEquals("91%", view.findViewById<TextView>(R.id.hud_battery_percent).text.toString())
        assertTrue(view.findViewById<TextView>(R.id.hud_battery_status_detail).text.toString().contains("+802 mA"))
        assertTrue(view.findViewById<TextView>(R.id.hud_metric_line).text.toString().contains("+3.3 W"))
        assertEquals("", view.findViewById<TextView>(R.id.hud_metric_detail).text.toString())
        assertFalse(collectTextValues(view).any { it.contains("SOH") })
    }

    @Test fun tacticalHudHidesEtaSlotForDischargingAndInactiveStatesWithoutDanglingSeparator() {
        val base = snapshot.telemetry.copy(
            batteryChargeStatus = com.superdenot.powerguard.domain.model.BatteryChargeStatus.DISCHARGING,
            isPowerConnected = false, chargingEtaMinutes = 60L, sohPercent = 88f,
            currentMa = 427, powerWatt = 1.6f
        )
        val states = listOf(
            base,
            base.copy(batteryChargeStatus = com.superdenot.powerguard.domain.model.BatteryChargeStatus.FULL, isPowerConnected = true),
            base.copy(batteryChargeStatus = com.superdenot.powerguard.domain.model.BatteryChargeStatus.NOT_CHARGING),
            base.copy(batteryChargeStatus = com.superdenot.powerguard.domain.model.BatteryChargeStatus.UNKNOWN),
            base.copy(batteryChargeStatus = com.superdenot.powerguard.domain.model.BatteryChargeStatus.CHARGING, isPowerConnected = true, chargingEtaMinutes = null, isChargingEtaTracking = true)
        )
        listOf(140, 220, 320).forEachIndexed { index, width ->
            val id = 750 + index
            setWidgetOptions(id, TacticalHudWidgetProvider::class.java, width, 40)
            states.forEach { telemetry ->
                val rendered = TacticalHudWidgetProvider().createRemoteViews(
                    context, snapshot.copy(telemetry = telemetry), id, WidgetConfig()
                ).apply(context, FrameLayout(context))
                val line = rendered.findViewById<TextView>(R.id.hud_metric_line).text.toString()
                assertFalse(line.contains("SOH"))
                assertFalse(line.endsWith("•"))
                assertFalse(line.contains("penuh"))
                assertEquals(View.GONE, rendered.findViewById<View>(R.id.hud_metric_detail).visibility)
                assertEquals(View.GONE, rendered.findViewById<View>(R.id.hud_metric_separator).visibility)
            }
        }
    }

        @Test
    fun dischargingCurrentAndPowerRenderAcrossStatusStripAndMatrixFootprints() {
        val discharging = snapshot.copy(telemetry = snapshot.telemetry.copy(
            currentMa = -958, powerWatt = -3.51f,
            batteryChargeStatus = BatteryChargeStatus.DISCHARGING,
            isChargingStatusAvailable = true, isPowerConnected = false
        ))
        setWidgetOptions(960, TacticalHudWidgetProvider::class.java, 320, 40)
        val strip = TacticalHudWidgetProvider().createRemoteViews(context, discharging, 960, WidgetConfig()).apply(context, FrameLayout(context))
        assertTrue(strip.findViewById<TextView>(R.id.hud_battery_status_detail).text.toString().contains("-958 mA"))
        assertTrue(strip.findViewById<TextView>(R.id.hud_metric_line).text.toString().contains("-3.5 W"))
        val cfg = WidgetConfig(metricOrder = listOf(WidgetMetric.CURRENT_MA, WidgetMetric.POWER_W), visibleMetrics = setOf(WidgetMetric.CURRENT_MA, WidgetMetric.POWER_W))
        listOf(180 to 961, 320 to 962).forEach { (width, id) ->
            setWidgetOptions(id, TelemetryMatrixWidgetProvider::class.java, width, 110)
            val matrix = TelemetryMatrixWidgetProvider().createRemoteViews(context, discharging, id, cfg).apply(context, FrameLayout(context))
            assertEquals("-958 mA", matrix.findViewById<TextView>(R.id.matrix_metric_1_value).text.toString())
            assertEquals("-3.5 W", matrix.findViewById<TextView>(R.id.matrix_metric_2_value).text.toString())
        }
    }

    @Test fun tacticalHudAndTelemetryMatrixShareNormalizedCurrentAndPowerSigns() {
        val config = WidgetConfig(
            metricOrder = listOf(WidgetMetric.CURRENT_MA, WidgetMetric.POWER_W),
            visibleMetrics = setOf(WidgetMetric.CURRENT_MA, WidgetMetric.POWER_W)
        )
        setWidgetOptions(789, TacticalHudWidgetProvider::class.java, 320, 40)
        fun assertSharedSigns(status: com.superdenot.powerguard.domain.model.BatteryChargeStatus, rawCurrent: Int?, rawPower: Float?, expectedCurrent: String, expectedPower: String) {
            val telemetry = snapshot.telemetry.copy(
                currentMa = rawCurrent, powerWatt = rawPower,
                batteryChargeStatus = status, isPowerConnected = status == com.superdenot.powerguard.domain.model.BatteryChargeStatus.CHARGING
            )
            val data = snapshot.copy(telemetry = telemetry)
            val hud = TacticalHudWidgetProvider().createRemoteViews(context, data, 789, WidgetConfig()).apply(context, FrameLayout(context))
            val matrix = TelemetryMatrixWidgetProvider().createRemoteViews(context, data, AppWidgetManager.INVALID_APPWIDGET_ID, config).apply(context, FrameLayout(context))
            assertTrue((hud.findViewById<TextView>(R.id.hud_battery_status_detail).text.toString() + hud.findViewById<TextView>(R.id.hud_battery_status).text.toString()).contains(expectedCurrent))
            assertTrue((hud.findViewById<TextView>(R.id.hud_metric_line).text.toString() + hud.findViewById<TextView>(R.id.hud_metric_detail).text.toString()).contains(expectedPower))
            assertEquals(expectedCurrent, matrix.findViewById<TextView>(R.id.matrix_metric_1_value).text.toString())
            assertEquals(expectedPower, matrix.findViewById<TextView>(R.id.matrix_metric_2_value).text.toString())
        }
        assertSharedSigns(com.superdenot.powerguard.domain.model.BatteryChargeStatus.CHARGING, -427, -1.6f, "+427 mA", "+1.6 W")
        assertSharedSigns(com.superdenot.powerguard.domain.model.BatteryChargeStatus.DISCHARGING, 469, 1.8f, "-469 mA", "-1.8 W")
        assertSharedSigns(com.superdenot.powerguard.domain.model.BatteryChargeStatus.DISCHARGING, 0, 0f, "0 mA", "0.0 W")
        assertSharedSigns(com.superdenot.powerguard.domain.model.BatteryChargeStatus.DISCHARGING, null, null, "—", "—")
        assertSharedSigns(com.superdenot.powerguard.domain.model.BatteryChargeStatus.NOT_CHARGING, -13, -0.4f, "-13 mA", "-0.4 W")
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun telemetryMatrixPreservesSelectedEtaMetricAndUsesChargeStateLabels() {
 val cfg=WidgetConfig(metricOrder=listOf(WidgetMetric.CHARGING_ETA,WidgetMetric.CURRENT_MA,WidgetMetric.BATTERY_ETA,WidgetMetric.POWER_W),visibleMetrics=setOf(WidgetMetric.CHARGING_ETA,WidgetMetric.CURRENT_MA,WidgetMetric.BATTERY_ETA,WidgetMetric.POWER_W))
 val charging=snapshot.copy(telemetry=snapshot.telemetry.copy(batteryChargeStatus=com.superdenot.powerguard.domain.model.BatteryChargeStatus.CHARGING,isChargingStatusAvailable=true,isPowerConnected=true,chargingEtaMinutes=36L,isChargingEtaTracking=true))
 val cv=TelemetryMatrixWidgetProvider().createRemoteViews(context,charging,AppWidgetManager.INVALID_APPWIDGET_ID,cfg).apply(context,FrameLayout(context));assertEquals("Estimasi Penuh",cv.findViewById<TextView>(R.id.matrix_metric_1_label).text.toString());assertEquals("~36m",cv.findViewById<TextView>(R.id.matrix_metric_1_value).text.toString());assertEquals("menuju penuh",cv.findViewById<TextView>(R.id.matrix_metric_1_subtitle).text.toString());assertEquals(View.VISIBLE,cv.findViewById<View>(R.id.matrix_metric_1_subtitle).visibility);assertEquals("Estimasi Pakai",cv.findViewById<TextView>(R.id.matrix_metric_3_label).text.toString());assertEquals("—",cv.findViewById<TextView>(R.id.matrix_metric_3_value).text.toString());assertEquals("saat dipakai",cv.findViewById<TextView>(R.id.matrix_metric_3_subtitle).text.toString());assertEquals(View.VISIBLE,cv.findViewById<View>(R.id.matrix_metric_3_subtitle).visibility)
 val dis=charging.copy(telemetry=charging.telemetry.copy(batteryChargeStatus=com.superdenot.powerguard.domain.model.BatteryChargeStatus.DISCHARGING,isPowerConnected=false,dischargingEtaMinutes=90L,dischargingEtaUpdatedAtMillis=System.currentTimeMillis()))
 val dv=TelemetryMatrixWidgetProvider().createRemoteViews(context,dis,AppWidgetManager.INVALID_APPWIDGET_ID,cfg).apply(context,FrameLayout(context));assertEquals("Estimasi Penuh",dv.findViewById<TextView>(R.id.matrix_metric_1_label).text.toString());assertEquals("—",dv.findViewById<TextView>(R.id.matrix_metric_1_value).text.toString());assertEquals("saat diisi",dv.findViewById<TextView>(R.id.matrix_metric_1_subtitle).text.toString());assertEquals(View.VISIBLE,dv.findViewById<View>(R.id.matrix_metric_1_subtitle).visibility);assertEquals("Estimasi Pakai",dv.findViewById<TextView>(R.id.matrix_metric_3_label).text.toString());assertEquals("~1j 30m",dv.findViewById<TextView>(R.id.matrix_metric_3_value).text.toString());assertEquals("tersisa",dv.findViewById<TextView>(R.id.matrix_metric_3_subtitle).text.toString())
 val chargingCalibrating=charging.copy(telemetry=charging.telemetry.copy(chargingEtaMinutes=null,isChargingEtaTracking=true))
 val chargingCalibratingView=TelemetryMatrixWidgetProvider().createRemoteViews(context,chargingCalibrating,AppWidgetManager.INVALID_APPWIDGET_ID,cfg).apply(context,FrameLayout(context))
 assertEquals(DiagnosticWidgetTextSizer.CALCULATING_COMPACT, chargingCalibratingView.findViewById<TextView>(R.id.matrix_metric_1_status_value).text.toString())
 assertEquals(View.GONE, chargingCalibratingView.findViewById<View>(R.id.matrix_metric_1_value).visibility)
 assertEquals("", chargingCalibratingView.findViewById<TextView>(R.id.matrix_metric_1_value).text.toString())
 assertEquals("menuju penuh",chargingCalibratingView.findViewById<TextView>(R.id.matrix_metric_1_subtitle).text.toString())
 val dischargeCalibrating=dis.copy(telemetry=dis.telemetry.copy(dischargingEtaMinutes=null,batteryPercent=70,designCapacityMah=5000))
 val dischargeCalibratingView=TelemetryMatrixWidgetProvider().createRemoteViews(context,dischargeCalibrating,AppWidgetManager.INVALID_APPWIDGET_ID,cfg).apply(context,FrameLayout(context))
 assertEquals(DiagnosticWidgetTextSizer.CALCULATING_COMPACT, dischargeCalibratingView.findViewById<TextView>(R.id.matrix_metric_3_status_value).text.toString())
 assertEquals(View.GONE, dischargeCalibratingView.findViewById<View>(R.id.matrix_metric_3_value).visibility)
 assertEquals("", dischargeCalibratingView.findViewById<TextView>(R.id.matrix_metric_3_value).text.toString())
 assertEquals("tersisa",dischargeCalibratingView.findViewById<TextView>(R.id.matrix_metric_3_subtitle).text.toString())
}

    @Test
    fun diagnosticCompactNonHeroEtaPaddingAndPreviewStayFootprintSpecific() {
        val config = WidgetConfig(
            metricOrder = listOf(WidgetMetric.CHARGING_ETA, WidgetMetric.CURRENT_MA, WidgetMetric.BATTERY_ETA, WidgetMetric.POWER_W),
            visibleMetrics = setOf(WidgetMetric.CHARGING_ETA, WidgetMetric.CURRENT_MA, WidgetMetric.BATTERY_ETA, WidgetMetric.POWER_W)
        )
        val chargingCalibrating = snapshot.copy(telemetry = snapshot.telemetry.copy(
            batteryChargeStatus = com.superdenot.powerguard.domain.model.BatteryChargeStatus.CHARGING,
            isChargingStatusAvailable = true, isPowerConnected = true,
            chargingEtaMinutes = null, isChargingEtaTracking = true
        ))
        val provider = TelemetryMatrixWidgetProvider()
        val density = context.resources.displayMetrics.density
        val compactId = 1301
        setWidgetOptions(compactId, TelemetryMatrixWidgetProvider::class.java, 180, 110)
        val compact = provider.createRemoteViews(context, chargingCalibrating, compactId, config)
            .apply(context, FrameLayout(context))
        assertEquals(DiagnosticWidgetTextSizer.CALCULATING_COMPACT, compact.findViewById<TextView>(R.id.matrix_metric_1_status_value).text.toString())
        assertEquals(View.GONE, compact.findViewById<View>(R.id.matrix_metric_1_value).visibility)
        assertEquals("", compact.findViewById<TextView>(R.id.matrix_metric_1_value).text.toString())
        listOf(
            R.id.matrix_metric_cell_1, R.id.matrix_metric_cell_2,
            R.id.matrix_metric_cell_3, R.id.matrix_metric_cell_4
        ).forEach { cellId ->
            val cell = compact.findViewById<View>(cellId)
            assertEquals(3f, cell.paddingStart / density, 0.5f)
            assertEquals(3f, cell.paddingEnd / density, 0.5f)
            val expectedVerticalInset = if (cellId == R.id.matrix_metric_cell_1) 0f else 1f
            assertEquals(expectedVerticalInset, cell.paddingTop / density, 0.5f)
            assertEquals(expectedVerticalInset, cell.paddingBottom / density, 0.5f)
        }

        val preview = provider.createPreviewRemoteViews(context, chargingCalibrating, compactId, config)
            .apply(context, FrameLayout(context))
        assertEquals(DiagnosticWidgetTextSizer.CALCULATING_COMPACT, preview.findViewById<TextView>(R.id.matrix_metric_1_status_value).text.toString())
        assertEquals(View.GONE, preview.findViewById<View>(R.id.matrix_metric_1_value).visibility)
        assertEquals("", preview.findViewById<TextView>(R.id.matrix_metric_1_value).text.toString())
        assertFalse("DIAGNOSTIK preview gear must be visual-only",
            preview.findViewById<View>(R.id.widget_settings_button).hasOnClickListeners())
        assertEquals(View.VISIBLE, preview.findViewById<View>(R.id.matrix_settings_icon).visibility)
        listOf(
            R.id.matrix_metric_cell_1, R.id.matrix_metric_cell_2,
            R.id.matrix_metric_cell_3, R.id.matrix_metric_cell_4
        ).forEach { cellId ->
            val cell = preview.findViewById<View>(cellId)
            assertEquals(3f, cell.paddingStart / density, 0.5f)
            assertEquals(3f, cell.paddingEnd / density, 0.5f)
        }

        listOf(280 to 1302, 320 to 1303).forEach { (width, id) ->
            setWidgetOptions(id, TelemetryMatrixWidgetProvider::class.java, width, 110)
            val wider = provider.createRemoteViews(context, chargingCalibrating, id, config)
                .apply(context, FrameLayout(context))
            assertEquals(DiagnosticWidgetTextSizer.CALCULATING_FULL, wider.findViewById<TextView>(R.id.matrix_metric_1_status_value).text.toString())
            assertEquals(View.GONE, wider.findViewById<View>(R.id.matrix_metric_1_value).visibility)
            assertEquals("", wider.findViewById<TextView>(R.id.matrix_metric_1_value).text.toString())
            listOf(
            R.id.matrix_metric_cell_1, R.id.matrix_metric_cell_2,
            R.id.matrix_metric_cell_3, R.id.matrix_metric_cell_4
        ).forEach { cellId ->
                val cell = wider.findViewById<View>(cellId)
                assertEquals(5f, cell.paddingStart / density, 0.5f)
                assertEquals(5f, cell.paddingEnd / density, 0.5f)
            }
        }

        val rightSideConfig = WidgetConfig(
            metricOrder = listOf(WidgetMetric.CURRENT_MA, WidgetMetric.CHARGING_ETA, WidgetMetric.POWER_W, WidgetMetric.VOLTAGE_V),
            visibleMetrics = setOf(WidgetMetric.CURRENT_MA, WidgetMetric.CHARGING_ETA, WidgetMetric.POWER_W, WidgetMetric.VOLTAGE_V)
        )
        val rightSide = provider.createRemoteViews(context, chargingCalibrating, AppWidgetManager.INVALID_APPWIDGET_ID, rightSideConfig)
            .apply(context, FrameLayout(context))
        assertEquals(DiagnosticWidgetTextSizer.CALCULATING_COMPACT,
            rightSide.findViewById<TextView>(R.id.matrix_metric_2_status_value).text.toString())

        val heroConfig = WidgetConfig(
            metricOrder = listOf(WidgetMetric.CHARGING_ETA, WidgetMetric.CURRENT_MA),
            visibleMetrics = setOf(WidgetMetric.CHARGING_ETA, WidgetMetric.CURRENT_MA)
        )
        val heroId = 1304
        setWidgetOptions(heroId, TelemetryMatrixWidgetProvider::class.java, 180, 110)
        val hero = provider.createRemoteViews(context, chargingCalibrating, heroId, heroConfig)
            .apply(context, FrameLayout(context))
        assertEquals(DiagnosticWidgetTextSizer.CALCULATING_FULL, hero.findViewById<TextView>(R.id.matrix_metric_1_status_value).text.toString())
        assertEquals(View.GONE, hero.findViewById<View>(R.id.matrix_metric_1_value).visibility)
        assertEquals("", hero.findViewById<TextView>(R.id.matrix_metric_1_value).text.toString())
        listOf(R.id.matrix_metric_cell_1, R.id.matrix_metric_cell_2).forEach { cellId ->
            val cell = hero.findViewById<View>(cellId)
            assertEquals(8f, cell.paddingStart / density, 0.5f)
            assertEquals(8f, cell.paddingEnd / density, 0.5f)
        }
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun telemetryMatrixShowsFallbackSubtitleWhenEtaIsUnavailable() {
        val unavailable = snapshot.copy(telemetry = snapshot.telemetry.copy(
            batteryChargeStatus = com.superdenot.powerguard.domain.model.BatteryChargeStatus.CHARGING,
            isChargingStatusAvailable = true,
            isPowerConnected = true,
            chargingEtaMinutes = null,
            isChargingEtaTracking = false
        ))
        val config = WidgetConfig(
            metricOrder = listOf(WidgetMetric.CHARGING_ETA),
            visibleMetrics = setOf(WidgetMetric.CHARGING_ETA)
        )
        val view = TelemetryMatrixWidgetProvider()
            .createRemoteViews(context, unavailable, AppWidgetManager.INVALID_APPWIDGET_ID, config)
            .apply(context, FrameLayout(context))
        assertEquals(WidgetTelemetryFormatter.PLACEHOLDER_DASH,
            view.findViewById<TextView>(R.id.matrix_metric_1_value).text.toString())
        assertEquals("saat diisi", view.findViewById<TextView>(R.id.matrix_metric_1_subtitle).text.toString()); assertEquals(View.VISIBLE, view.findViewById<View>(R.id.matrix_metric_1_subtitle).visibility)
    }

    @Test fun bentoTimestampUsesBatterySnapshotWhenBluetoothSnapshotIsStale() {
        val staleBluetoothTime = 1_700_000_000_000L
        val batterySnapshotTime = staleBluetoothTime + 60_000L
        BluetoothAccessorySnapshotStore(context).write(BluetoothAccessorySnapshot(
            accessories = emptyList(), updatedAtMillis = staleBluetoothTime,
            permissionGranted = true, adapterEnabled = true
        ))
        val data = snapshot.copy(updatedAtMillis = batterySnapshotTime)
        val view = BentoDeckWidgetProvider().createRemoteViews(context, data).apply(context, FrameLayout(context))
        val expected = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
            .format(java.util.Date(batterySnapshotTime))
        assertEquals(expected, view.findViewById<TextView>(R.id.hub_updated_at).text.toString())
    }

    @Test fun gearVisibilityFollowsTacticalHudWidthTierAndOtherWidgetContracts() {
        val narrowId = 779
        setWidgetOptions(narrowId, TacticalHudWidgetProvider::class.java, 140, 40)
        val narrow = render(TacticalHudWidgetProvider(), id = narrowId).findViewById<View>(R.id.widget_settings_button)
        assertEquals(View.GONE, narrow.visibility)
        val mediumId = 780
        setWidgetOptions(mediumId, TacticalHudWidgetProvider::class.java, 220, 40)
        val density = context.resources.displayMetrics.density
        val medium = render(TacticalHudWidgetProvider(), id = mediumId).findViewById<View>(R.id.widget_settings_button)
        assertEquals(View.VISIBLE, medium.visibility)
        assertEquals(48f * density, medium.layoutParams.width.toFloat(), 0.5f)
        assertEquals(48f * density, medium.layoutParams.height.toFloat(), 0.5f)
        assertEquals(View.VISIBLE, render(PrecisionTelemetryWidgetProvider()).findViewById<View>(R.id.widget_settings_button).visibility)
        assertEquals(View.VISIBLE, render(TelemetryMatrixWidgetProvider()).findViewById<View>(R.id.widget_settings_button).visibility)
        assertEquals(View.VISIBLE, render(BentoDeckWidgetProvider()).findViewById<View>(R.id.widget_settings_button).visibility)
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

    @Test fun widgetPrimaryTextPolarityAndTypographyRemainExplicit() {
        val dark = render(PrecisionTelemetryWidgetProvider(), config = WidgetConfig(brightnessMode = WidgetBrightnessMode.DARK))
        val light = render(PrecisionTelemetryWidgetProvider(), config = WidgetConfig(brightnessMode = WidgetBrightnessMode.LIGHT))
        assertEquals(0xFFF8FAFC.toInt(), dark.findViewById<TextView>(R.id.battery_percent).currentTextColor)
        assertEquals(0xFFF8FAFC.toInt(), dark.findViewById<TextView>(R.id.battery_percent_symbol).currentTextColor)
        assertEquals(0xFF0F172A.toInt(), light.findViewById<TextView>(R.id.battery_percent).currentTextColor)
        assertEquals(0xFF0F172A.toInt(), light.findViewById<TextView>(R.id.battery_percent_symbol).currentTextColor)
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

    @Test fun precisionTelemetryUsesCurrentAndKeepsFooterClockWhenEtaUnavailable() {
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
        val current = view.findViewById<TextView>(R.id.battery_current_line).text.toString()
        assertEquals("-", view.findViewById<TextView>(R.id.battery_current_sign).text.toString())
        assertEquals("1850 mA", current)
        assertFalse(collectTextValues(view).any { it.contains("Nonaktif") || it.contains("~...") })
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
        assertEquals(22f, icon.layoutParams.width / context.resources.displayMetrics.density, 0.5f)
        assertEquals(22f, icon.layoutParams.height / context.resources.displayMetrics.density, 0.5f)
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
        assertEquals("Buka App ›", history.findViewById<TextView>(R.id.hub_action_button).text.toString())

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
        assertEquals("Baterai 76%", one.findViewById<TextView>(R.id.hub_accessory_single_detail).text.toString())

        val three = provider.createPreviewRemoteViews(context, snapshot, 91, WidgetConfig(), BentoDeckPreviewMode.THREE_DEVICES)
            .apply(context, FrameLayout(context))
        assertEquals("18%", three.findViewById<TextView>(R.id.hub_accessory_1_percent).text.toString())
        assertEquals("82%", three.findViewById<TextView>(R.id.hub_accessory_2_percent).text.toString())
        assertEquals("Aksesori", three.findViewById<TextView>(R.id.hub_accessory_3_name).text.toString())
        assertEquals(WidgetTelemetryFormatter.PLACEHOLDER_DASH, three.findViewById<TextView>(R.id.hub_accessory_3_percent).text.toString())
        assertEquals(View.VISIBLE, three.findViewById<View>(R.id.hub_accessory_3_bluetooth_icon).visibility)
        assertEquals(before.accessories, store.read().accessories)
        assertFalse(store.read().permissionGranted)
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun telemetryMatrixBatteryStatusAndAvailableEtaRenderOnTwoLines() {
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
        assertEquals("70%", dischargeView.findViewById<TextView>(R.id.matrix_metric_1_value).text.toString())
        assertEquals("Discharging", dischargeView.findViewById<TextView>(R.id.matrix_metric_1_subtitle).text.toString())
        assertEquals("~12j 45m", dischargeView.findViewById<TextView>(R.id.matrix_metric_2_value).text.toString())
        assertEquals("tersisa", dischargeView.findViewById<TextView>(R.id.matrix_metric_2_subtitle).text.toString())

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
        assertEquals("70%", chargingView.findViewById<TextView>(R.id.matrix_metric_1_value).text.toString())
        assertEquals("Charging", chargingView.findViewById<TextView>(R.id.matrix_metric_1_subtitle).text.toString())
        assertEquals("~12j 45m", chargingView.findViewById<TextView>(R.id.matrix_metric_2_value).text.toString())
        assertEquals("menuju penuh", chargingView.findViewById<TextView>(R.id.matrix_metric_2_subtitle).text.toString())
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



    @Test fun tacticalStatusStripUsesFullCanonicalStatusLabelsAcrossAllWidthTiers() {
        val widths = listOf(180 to 991, 240 to 992, 320 to 993)
        val cases = listOf(
            BatteryChargeStatus.DISCHARGING to "Discharging",
            BatteryChargeStatus.CHARGING to "Charging",
            BatteryChargeStatus.FULL to "Full",
            BatteryChargeStatus.NOT_CHARGING to "Not Charging",
            BatteryChargeStatus.UNKNOWN to "Unknown"
        )
        widths.forEach { (width, id) ->
            setWidgetOptions(id, TacticalHudWidgetProvider::class.java, width, 40)
            cases.forEach { (status, expected) ->
                val data = snapshot.copy(telemetry = snapshot.telemetry.copy(
                    batteryChargeStatus = status, isChargingStatusAvailable = true,
                    isPowerConnected = status == BatteryChargeStatus.CHARGING || status == BatteryChargeStatus.FULL,
                    chargingEtaMinutes = if (status == BatteryChargeStatus.CHARGING) 80L else null,
                    isChargingEtaTracking = status == BatteryChargeStatus.CHARGING
                ))
                val view = TacticalHudWidgetProvider().createRemoteViews(context, data, id, WidgetConfig()).apply(context, FrameLayout(context))
                val actual = view.findViewById<TextView>(R.id.hud_battery_status).text.toString()
                assertEquals(expected, actual)
                assertFalse("Alias must never reach widget/config preview: $actual", actual == "Charge" || actual == "Disch." || actual == "Not chg.")
                val hasEta = status == BatteryChargeStatus.CHARGING
                assertEquals(if (hasEta) View.VISIBLE else View.GONE, view.findViewById<View>(R.id.hud_metric_detail).visibility)
                assertEquals(if (hasEta) View.VISIBLE else View.GONE, view.findViewById<View>(R.id.hud_metric_separator).visibility)
                if (hasEta) assertEquals("·", view.findViewById<TextView>(R.id.hud_metric_separator).text.toString())
            }
        }
    }

    @Test fun tacticalStatusStripHidesEtaAndSeparatorWhenChargingEtaIsUnavailable() {
        val noEta = snapshot.copy(telemetry = snapshot.telemetry.copy(
            batteryChargeStatus = BatteryChargeStatus.CHARGING,
            isChargingStatusAvailable = true,
            isPowerConnected = true,
            chargingEtaMinutes = null,
            isChargingEtaTracking = false
        ))
        listOf(180 to 994, 240 to 995, 320 to 996).forEach { (width, id) ->
            setWidgetOptions(id, TacticalHudWidgetProvider::class.java, width, 40)
            val view = TacticalHudWidgetProvider().createRemoteViews(context, noEta, id, WidgetConfig())
                .apply(context, FrameLayout(context))
            assertEquals(View.GONE, view.findViewById<View>(R.id.hud_metric_detail).visibility)
            assertEquals(View.GONE, view.findViewById<View>(R.id.hud_metric_separator).visibility)
        }
    }

    @Test fun tacticalStatusStripTierVisibilityCenteringAndCompactInsetsAreStable() {
        val density = context.resources.displayMetrics.density
        listOf(180 to 997, 240 to 998, 320 to 999).forEach { (width, id) ->
            setWidgetOptions(id, TacticalHudWidgetProvider::class.java, width, 40)
            val view = TacticalHudWidgetProvider().createRemoteViews(context, snapshot, id, WidgetConfig())
                .apply(context, FrameLayout(context))
            val compact = width == 180
            val medium = width == 240
            assertEquals(if (width == 320) View.VISIBLE else View.GONE,
                view.findViewById<View>(R.id.hud_battery_tank).visibility)
            assertEquals(if (compact) View.GONE else View.VISIBLE,
                view.findViewById<View>(R.id.hud_battery_percent).visibility)
            assertEquals(if (compact) View.GONE else View.VISIBLE,
                view.findViewById<View>(R.id.widget_settings_button).visibility)
            val content = view.findViewById<LinearLayout>(R.id.hud_content_row)
            assertEquals(8f, content.paddingStart / density, 0.5f)
            val expectedEndInset = if (compact) 8f else 48f
            assertEquals("Trailing inset for ${width}dp tier", expectedEndInset, content.paddingEnd / density, 0.5f)
            val expectedRowGravity = Gravity.CENTER
            assertEquals(expectedRowGravity, view.findViewById<LinearLayout>(R.id.hud_status_row).gravity)
            assertEquals(expectedRowGravity, view.findViewById<LinearLayout>(R.id.hud_metric_row).gravity)
            assertEquals(LinearLayout.HORIZONTAL, view.findViewById<LinearLayout>(R.id.hud_metric_row).orientation)
            assertEquals(if (compact) 9.5f else if (medium) 10.5f else 13f,
                view.findViewById<TextView>(R.id.hud_metric_line).textSize / density, 0.5f)
        }
    }

    @Test fun tacticalStatusStripKeepsSohInDedicatedWidgetAndHandlesFourDigitCurrentText() {
        val density = context.resources.displayMetrics.density
        val longTelemetry = snapshot.copy(telemetry = snapshot.telemetry.copy(
            batteryChargeStatus = BatteryChargeStatus.DISCHARGING,
            isChargingStatusAvailable = true,
            isPowerConnected = false,
            currentMa = 1450,
            powerWatt = 3.0f,
            voltageMv = 3910,
            temperatureCelsius = 38.8f,
            sohPercent = 96f
        ))
        listOf(180 to 1001, 270 to 1002).forEach { (width, id) ->
            setWidgetOptions(id, TacticalHudWidgetProvider::class.java, width, 40)
            val view = TacticalHudWidgetProvider().createRemoteViews(context, longTelemetry, id, WidgetConfig())
                .apply(context, FrameLayout(context))
            if (width == 180) {
                assertEquals("-1450 mA · 38.8 °C", view.findViewById<TextView>(R.id.hud_battery_status_detail).text.toString())
                assertEquals(Gravity.CENTER,
                    view.findViewById<LinearLayout>(R.id.hud_status_row).gravity)
            } else assertTrue(view.findViewById<TextView>(R.id.hud_battery_status_detail).text.toString().contains("-1450 mA"))
            assertTrue(view.findViewById<TextView>(R.id.hud_metric_line).text.toString().contains("-3.0 W"))
            assertFalse(collectTextValues(view).any { it.contains("SOH") })
            val widthPx = (width * density).toInt()
            val heightPx = (48 * density).toInt()
            view.measure(View.MeasureSpec.makeMeasureSpec(widthPx, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(heightPx, View.MeasureSpec.EXACTLY))
            view.layout(0, 0, widthPx, heightPx)
            listOf(R.id.hud_battery_status, R.id.hud_battery_status_detail, R.id.hud_metric_line).forEach { textId ->
                val textView = view.findViewById<TextView>(textId)
                assertEquals("No ellipsis at ${width}dp for ${textView.text}", 0,
                    textView.layout?.getEllipsisCount(0) ?: 0)
            }
        }
        val chargingLong = longTelemetry.copy(telemetry = longTelemetry.telemetry.copy(
            batteryChargeStatus = BatteryChargeStatus.CHARGING,
            isPowerConnected = true,
            currentMa = 2350,
            chargingEtaMinutes = 80L,
            isChargingEtaTracking = true
        ))
        listOf(180 to 1003, 270 to 1004).forEach { (width, id) ->
            setWidgetOptions(id, TacticalHudWidgetProvider::class.java, width, 40)
            val view = TacticalHudWidgetProvider().createRemoteViews(context, chargingLong, id, WidgetConfig())
                .apply(context, FrameLayout(context))
            if (width == 180) assertEquals("+2350 mA · 38.8 °C", view.findViewById<TextView>(R.id.hud_battery_status_detail).text.toString())
            else assertTrue(view.findViewById<TextView>(R.id.hud_battery_status_detail).text.toString().contains("+2350 mA"))
            assertEquals(View.VISIBLE, view.findViewById<View>(R.id.hud_metric_separator).visibility)
            val widthPx = (width * density).toInt()
            val heightPx = (48 * density).toInt()
            view.measure(View.MeasureSpec.makeMeasureSpec(widthPx, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(heightPx, View.MeasureSpec.EXACTLY))
            view.layout(0, 0, widthPx, heightPx)
            listOf(R.id.hud_battery_status, R.id.hud_battery_status_detail, R.id.hud_metric_line, R.id.hud_metric_detail).forEach { textId ->
                val textView = view.findViewById<TextView>(textId)
                assertEquals("No ellipsis at ${width}dp for ${textView.text}", 0,
                    textView.layout?.getEllipsisCount(0) ?: 0)
            }
        }
        val precision = render(PrecisionTelemetryWidgetProvider())
        assertEquals("SOH 96%", precision.findViewById<TextView>(R.id.metric_line_two).text.toString())
    }


    @Test
    fun nullElectricalTelemetryAppliesAcrossThreeInstrumentProvidersAndHudUsesSingleDash() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val snapshot = StoredWidgetSnapshot(
            telemetry = WidgetTelemetrySnapshot(
                batteryPercent = 70, currentMa = null, powerWatt = null, voltageMv = null,
                temperatureCelsius = null, batteryChargeStatus = BatteryChargeStatus.CHARGING,
                isChargingStatusAvailable = true, isPowerConnected = true
            ),
            benchmark = WidgetBenchmarkSnapshot(),
            palette = WidgetPalette.fallback()
        )
        val compactId = 981
        setWidgetOptions(compactId, TacticalHudWidgetProvider::class.java, 180, 40)
        val hud = TacticalHudWidgetProvider().createRemoteViews(context, snapshot, compactId, WidgetConfig())
            .apply(context, FrameLayout(context))
        val currentLine = hud.findViewById<TextView>(R.id.hud_battery_status_detail).text.toString()
        val powerLine = hud.findViewById<TextView>(R.id.hud_metric_line).text.toString()
        assertEquals("—", currentLine)
        assertEquals("—", powerLine)
        assertTrue(currentLine == "—")
        assertFalse(powerLine.contains("W"))

        val precision = PrecisionTelemetryWidgetProvider().createRemoteViews(
            context, snapshot, AppWidgetManager.INVALID_APPWIDGET_ID, WidgetConfig()
        ).apply(context, FrameLayout(context))
        assertNotNull(precision.findViewById<TextView>(R.id.metric_line_one).text)
        assertNotNull(precision.findViewById<TextView>(R.id.metric_line_two).text)

        val matrixConfig = WidgetConfig(visibleMetrics = setOf(WidgetMetric.CURRENT_MA, WidgetMetric.POWER_W))
        val matrix = TelemetryMatrixWidgetProvider().createRemoteViews(
            context, snapshot, AppWidgetManager.INVALID_APPWIDGET_ID, matrixConfig
        ).apply(context, FrameLayout(context))
        assertEquals("—", matrix.findViewById<TextView>(R.id.matrix_metric_1_value).text.toString())
        assertEquals("—", matrix.findViewById<TextView>(R.id.matrix_metric_2_value).text.toString())
    }

    @Test fun diagnosticGearRemains14DpWhenSystemFontScaleChanges() {
        val scaledConfiguration = Configuration(context.resources.configuration).apply {
            fontScale = 1.35f
        }
        val scaledContext = context.createConfigurationContext(scaledConfiguration)
        val view = TelemetryMatrixWidgetProvider().createRemoteViews(
            scaledContext, snapshot, AppWidgetManager.INVALID_APPWIDGET_ID, WidgetConfig()
        ).apply(scaledContext, FrameLayout(scaledContext))
        val icon = view.findViewById<TextView>(R.id.matrix_settings_icon)
        assertEquals(1.35f, scaledContext.resources.configuration.fontScale, 0.01f)
        assertEquals(14f, icon.textSize / scaledContext.resources.displayMetrics.density, 0.5f)
        assertFalse(icon.includeFontPadding)
    }

    @Test fun diagnosticHeaderGearFooterAndMetricCellsMatchTheLockedSurface() {
        val view = render(TelemetryMatrixWidgetProvider())
        assertEquals("~", view.findViewById<TextView>(R.id.matrix_pulse_icon).text.toString())
        assertEquals("DIAGNOSTIK", view.findViewById<TextView>(R.id.matrix_header).text.toString())
        val diagnosticColors = DiagnosticWidgetStyleResolver.resolve(
            WidgetConfig(), snapshot.palette, snapshot.telemetry.temperatureCelsius
        )
        val density = context.resources.displayMetrics.density
        val accent = diagnosticColors.palette.accent
        val gearIcon = view.findViewById<TextView>(R.id.matrix_settings_icon)
        assertEquals("⚙", gearIcon.text.toString())
        assertEquals(14f, gearIcon.textSize / density, 0.5f)
        assertFalse(gearIcon.includeFontPadding)
        assertEquals(accent, gearIcon.currentTextColor)
        assertEquals(48f, gearIcon.layoutParams.width / density, 0.5f)
        assertEquals(22f, gearIcon.layoutParams.height / density, 0.5f)
        assertEquals(View.VISIBLE, view.findViewById<View>(R.id.widget_settings_button).visibility)
        assertEquals(accent, view.findViewById<TextView>(R.id.widget_settings_button).currentTextColor)
        val root = view.findViewById<FrameLayout>(R.id.widget_root)
        val target = view.findViewById<View>(R.id.widget_settings_button)
        val overlayView = view.findViewById<FrameLayout>(R.id.matrix_settings_overlay)
        val header = view.findViewById<View>(R.id.matrix_header_row)
        val reservation = view.findViewById<View>(R.id.matrix_header_gear_reservation)
        assertEquals(root, target.parent)
        assertEquals(root, overlayView.parent)
        assertEquals("", view.findViewById<TextView>(R.id.widget_settings_button).text.toString())
        assertFalse(overlayView.hasOnClickListeners())
        assertFalse(gearIcon.hasOnClickListeners())
        assertEquals(4f, overlayView.paddingStart / density, 0.5f)
        assertEquals(0f, overlayView.paddingEnd / density, 0.5f)
        assertEquals(0f, overlayView.paddingTop / density, 0.5f)
        assertEquals(48f, target.layoutParams.width / density, 0.5f)
        assertEquals(48f, target.layoutParams.height / density, 0.5f)
        assertEquals(48f, overlayView.layoutParams.width / density, 0.5f)
        assertEquals(48f, overlayView.layoutParams.height / density, 0.5f)
        assertEquals(48f, reservation.layoutParams.width / density, 0.5f)
        assertEquals(22f, reservation.layoutParams.height / density, 0.5f)
        assertEquals(Gravity.TOP or Gravity.CENTER_HORIZONTAL,
            (gearIcon.layoutParams as FrameLayout.LayoutParams).gravity)
        assertEquals(diagnosticColors.borderPrimary, view.findViewById<TextView>(R.id.matrix_pulse_icon).currentTextColor)
        assertTrue(DiagnosticWidgetStyleResolver.contrastRatio(
            accent, diagnosticColors.palette.background
        ) >= 3.0)
        measureAndLayoutWidget(view)
        val iconCenterX = overlayView.left + gearIcon.left + gearIcon.width / 2f
        assertEquals(22f, (root.right - iconCenterX) / density, 0.5f)
        assertEquals(26f, (overlayView.bottom - header.bottom) / density, 0.5f)
        val clock = view.findViewById<TextView>(R.id.matrix_updated_at)
        assertEquals(Gravity.CENTER, clock.gravity)
        assertTrue(clock.text.toString().matches(Regex("\\d{2}:\\d{2}")))
        listOf(
            R.id.matrix_metric_cell_1, R.id.matrix_metric_cell_2,
            R.id.matrix_metric_cell_3, R.id.matrix_metric_cell_4
        ).forEach { assertNull("DIAGNOSTIK metric cells must not become rounded sub-tiles", view.findViewById<View>(it).background) }
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun diagnosticBatteryStatusUsesThreeDedicatedRowsAndSafeFallback() {
        val provider = TelemetryMatrixWidgetProvider()
        val config = WidgetConfig(
            metricOrder = listOf(WidgetMetric.BATTERY_STATUS, WidgetMetric.VOLTAGE_V),
            visibleMetrics = setOf(WidgetMetric.BATTERY_STATUS, WidgetMetric.VOLTAGE_V)
        )
        val charging = snapshot.copy(telemetry = snapshot.telemetry.copy(
            batteryPercent = 99, batteryChargeStatus = BatteryChargeStatus.CHARGING,
            isChargingStatusAvailable = true, isPowerConnected = true
        ))
        val chargingView = provider.createRemoteViews(
            context, charging, AppWidgetManager.INVALID_APPWIDGET_ID, config
        ).apply(context, FrameLayout(context))
        assertEquals("Status Baterai", chargingView.findViewById<TextView>(R.id.matrix_metric_1_label).text.toString())
        assertEquals("99%", chargingView.findViewById<TextView>(R.id.matrix_metric_1_value).text.toString())
        assertEquals("Charging", chargingView.findViewById<TextView>(R.id.matrix_metric_1_subtitle).text.toString())
        assertEquals(View.VISIBLE, chargingView.findViewById<View>(R.id.matrix_metric_1_subtitle).visibility)
        assertEquals(View.GONE, chargingView.findViewById<View>(R.id.matrix_metric_2_subtitle).visibility)

        val scaledConfiguration = Configuration(context.resources.configuration).apply { fontScale = 1.15f }
        val scaledContext = context.createConfigurationContext(scaledConfiguration)
        fun renderConstrained(id: Int, heightDp: Int, state: StoredWidgetSnapshot): View {
            setWidgetOptions(id, TelemetryMatrixWidgetProvider::class.java, 180, heightDp, widgetContext = scaledContext)
            return provider.createRemoteViews(
                scaledContext, state, id, config.copy(frameStyle = WidgetFrameStyle.DOUBLE_RIM)
            ).apply(scaledContext, FrameLayout(scaledContext))
        }
        val chargingFallback = renderConstrained(991, 110, charging)
        assertEquals("99% · Chg.", chargingFallback.findViewById<TextView>(R.id.matrix_metric_1_value).text.toString())
        assertEquals(View.GONE, chargingFallback.findViewById<View>(R.id.matrix_metric_1_subtitle).visibility)

        val discharging = charging.copy(telemetry = charging.telemetry.copy(
            batteryPercent = 100, batteryChargeStatus = BatteryChargeStatus.DISCHARGING,
            isChargingStatusAvailable = true, isPowerConnected = false
        ))
        val dischargingFallback = renderConstrained(992, 110, discharging)
        assertEquals("100% · Disch.", dischargingFallback.findViewById<TextView>(R.id.matrix_metric_1_value).text.toString())
        assertEquals(View.GONE, dischargingFallback.findViewById<View>(R.id.matrix_metric_1_subtitle).visibility)

        val idle = charging.copy(telemetry = charging.telemetry.copy(
            batteryPercent = 100, batteryChargeStatus = BatteryChargeStatus.NOT_CHARGING,
            isChargingStatusAvailable = true, isPowerConnected = false
        ))
        val idleFallback = renderConstrained(993, 110, idle)
        assertEquals("100% · Idle", idleFallback.findViewById<TextView>(R.id.matrix_metric_1_value).text.toString())
        assertEquals(View.GONE, idleFallback.findViewById<View>(R.id.matrix_metric_1_subtitle).visibility)

        val roomyThreeLine = renderConstrained(994, 134, charging)
        assertEquals("99%", roomyThreeLine.findViewById<TextView>(R.id.matrix_metric_1_value).text.toString())
        assertEquals("Charging", roomyThreeLine.findViewById<TextView>(R.id.matrix_metric_1_subtitle).text.toString())
        assertEquals(View.VISIBLE, roomyThreeLine.findViewById<View>(R.id.matrix_metric_1_subtitle).visibility)

        val unavailablePercent = charging.copy(telemetry = charging.telemetry.copy(
            batteryPercent = null, batteryChargeStatus = BatteryChargeStatus.NOT_CHARGING,
            isPowerConnected = false
        ))
        val fallback = provider.createRemoteViews(
            context, unavailablePercent, AppWidgetManager.INVALID_APPWIDGET_ID, config
        ).apply(context, FrameLayout(context))
        assertEquals("Not Charging", fallback.findViewById<TextView>(R.id.matrix_metric_1_value).text.toString())
        assertEquals("", fallback.findViewById<TextView>(R.id.matrix_metric_1_subtitle).text.toString())
        assertEquals(View.GONE, fallback.findViewById<View>(R.id.matrix_metric_1_subtitle).visibility)

        val fourthCellConfig = WidgetConfig(
            metricOrder = listOf(WidgetMetric.VOLTAGE_V, WidgetMetric.CURRENT_MA, WidgetMetric.POWER_W, WidgetMetric.BATTERY_STATUS),
            visibleMetrics = setOf(WidgetMetric.VOLTAGE_V, WidgetMetric.CURRENT_MA, WidgetMetric.POWER_W, WidgetMetric.BATTERY_STATUS)
        )
        val fourthCell = provider.createRemoteViews(
            context, charging, AppWidgetManager.INVALID_APPWIDGET_ID, fourthCellConfig
        ).apply(context, FrameLayout(context))
        assertEquals("Status Baterai", fourthCell.findViewById<TextView>(R.id.matrix_metric_4_label).text.toString())
        assertEquals("99%", fourthCell.findViewById<TextView>(R.id.matrix_metric_4_value).text.toString())
        assertEquals("Charging", fourthCell.findViewById<TextView>(R.id.matrix_metric_4_subtitle).text.toString())
        assertEquals(View.VISIBLE, fourthCell.findViewById<View>(R.id.matrix_metric_4_subtitle).visibility)
    }

    @Test fun diagnosticTwoMetricHeroChangesTopologyAtTheTwoByTwoBoundary() {
        val config = WidgetConfig(
            metricOrder = listOf(WidgetMetric.CURRENT_MA, WidgetMetric.POWER_W),
            visibleMetrics = setOf(WidgetMetric.CURRENT_MA, WidgetMetric.POWER_W)
        )
        val compact = TelemetryMatrixWidgetProvider()
            .createRemoteViews(context, snapshot, AppWidgetManager.INVALID_APPWIDGET_ID, config)
            .apply(context, FrameLayout(context))
        assertEquals(View.VISIBLE, compact.findViewById<View>(R.id.matrix_two_metric_rows).visibility)
        assertEquals(View.VISIBLE, compact.findViewById<View>(R.id.matrix_divider_horizontal_two).visibility)

        listOf(280, 320).forEachIndexed { index, width ->
            val id = 965 + index
            setWidgetOptions(id, TelemetryMatrixWidgetProvider::class.java, width, 110)
            val wide = TelemetryMatrixWidgetProvider()
                .createRemoteViews(context, snapshot, id, config)
                .apply(context, FrameLayout(context))
            assertEquals(View.VISIBLE, wide.findViewById<View>(R.id.matrix_grid_rows).visibility)
            assertEquals(View.GONE, wide.findViewById<View>(R.id.matrix_two_metric_rows).visibility)
            assertEquals(View.VISIBLE, wide.findViewById<View>(R.id.matrix_divider_vertical_top).visibility)
            assertEquals(View.GONE, wide.findViewById<View>(R.id.matrix_row_bottom).visibility)
        }
    }

    @Test fun diagnosticThreeAndFourMetricsUseTheSpecifiedDividerTopology() {
        val three = WidgetConfig(
            metricOrder = listOf(WidgetMetric.CURRENT_MA, WidgetMetric.POWER_W, WidgetMetric.TEMPERATURE_C),
            visibleMetrics = setOf(WidgetMetric.CURRENT_MA, WidgetMetric.POWER_W, WidgetMetric.TEMPERATURE_C)
        )
        val four = three.copy(
            metricOrder = three.metricOrder + WidgetMetric.VOLTAGE_V,
            visibleMetrics = three.visibleMetrics + WidgetMetric.VOLTAGE_V
        )
        val threeId = 967
        setWidgetOptions(threeId, TelemetryMatrixWidgetProvider::class.java, 280, 110)
        val threeView = TelemetryMatrixWidgetProvider().createRemoteViews(context, snapshot, threeId, three)
            .apply(context, FrameLayout(context))
        assertEquals(View.VISIBLE, threeView.findViewById<View>(R.id.matrix_divider_vertical_top).visibility)
        assertEquals(View.VISIBLE, threeView.findViewById<View>(R.id.matrix_divider_horizontal).visibility)
        assertEquals(View.GONE, threeView.findViewById<View>(R.id.matrix_divider_vertical_bottom).visibility)
        assertEquals(View.GONE, threeView.findViewById<View>(R.id.matrix_metric_cell_4).visibility)

        val compactThree = TelemetryMatrixWidgetProvider()
            .createRemoteViews(context, snapshot, AppWidgetManager.INVALID_APPWIDGET_ID, three)
            .apply(context, FrameLayout(context))
        assertEquals(View.VISIBLE, compactThree.findViewById<View>(R.id.matrix_divider_vertical_top).visibility)
        assertEquals(View.VISIBLE, compactThree.findViewById<View>(R.id.matrix_divider_horizontal).visibility)
        assertEquals(View.GONE, compactThree.findViewById<View>(R.id.matrix_divider_vertical_bottom).visibility)

        val compactFour = TelemetryMatrixWidgetProvider()
            .createRemoteViews(context, snapshot, AppWidgetManager.INVALID_APPWIDGET_ID, four)
            .apply(context, FrameLayout(context))
        assertEquals(View.VISIBLE, compactFour.findViewById<View>(R.id.matrix_divider_vertical_top).visibility)
        assertEquals(View.VISIBLE, compactFour.findViewById<View>(R.id.matrix_divider_horizontal).visibility)
        assertEquals(View.VISIBLE, compactFour.findViewById<View>(R.id.matrix_divider_vertical_bottom).visibility)

        val fourId = 968
        setWidgetOptions(fourId, TelemetryMatrixWidgetProvider::class.java, 320, 110)
        val fourView = TelemetryMatrixWidgetProvider().createRemoteViews(context, snapshot, fourId, four)
            .apply(context, FrameLayout(context))
        assertEquals(View.VISIBLE, fourView.findViewById<View>(R.id.matrix_divider_vertical_top).visibility)
        assertEquals(View.VISIBLE, fourView.findViewById<View>(R.id.matrix_divider_horizontal).visibility)
        assertEquals(View.VISIBLE, fourView.findViewById<View>(R.id.matrix_divider_vertical_bottom).visibility)
    }

    @Test fun diagnosticNoFrameKeepsDividerSlotInvisibleAndGearVisible() {
        val config = WidgetConfig(
            frameStyle = WidgetFrameStyle.NONE,
            metricOrder = listOf(WidgetMetric.CURRENT_MA, WidgetMetric.POWER_W, WidgetMetric.TEMPERATURE_C, WidgetMetric.VOLTAGE_V),
            visibleMetrics = setOf(WidgetMetric.CURRENT_MA, WidgetMetric.POWER_W, WidgetMetric.TEMPERATURE_C, WidgetMetric.VOLTAGE_V)
        )
        val view = render(TelemetryMatrixWidgetProvider(), config = config)
        listOf(
            R.id.matrix_divider_vertical_top,
            R.id.matrix_divider_horizontal,
            R.id.matrix_divider_vertical_bottom
        ).forEach { assertEquals(View.INVISIBLE, view.findViewById<View>(it).visibility) }
        assertEquals(View.VISIBLE, view.findViewById<View>(R.id.widget_settings_button).visibility)
        assertEquals(View.GONE, view.findViewById<View>(R.id.widget_rim).visibility)
    }

    @Test fun diagnosticConfigTitleUsesActualMatrixFootprintAndHasSafeFallback() {
        assertEquals(
            "Setelan Widget • Telemetry Matrix",
            DiagnosticWidgetSizeResolver.title(context, AppWidgetManager.INVALID_APPWIDGET_ID)
        )
        listOf(180 to "2×2", 280 to "3×2", 320 to "4×2").forEachIndexed { index, (width, expected) ->
            val id = 969 + index
            setWidgetOptions(id, TelemetryMatrixWidgetProvider::class.java, width, 110)
            assertEquals(
                "Setelan Widget • $expected Telemetry Matrix",
                DiagnosticWidgetSizeResolver.title(context, id)
            )
        }
    }

    @Test fun diagnosticTimestampUsesSnapshotTimeAndOnlyFallsBackWhenMissing() {
        val fixedNow = 1_798_145_580_000L
        val expectedSnapshot = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
            .format(java.util.Date(snapshot.updatedAtMillis))
        assertEquals(expectedSnapshot, DiagnosticWidgetTimestamp.format(snapshot.updatedAtMillis, fixedNow))
        val expectedNow = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
            .format(java.util.Date(fixedNow))
        assertEquals(expectedNow, DiagnosticWidgetTimestamp.format(0L, fixedNow))
    }

    @Test fun diagnosticPreviewKeepsDividerTopologyStableForNoFrameAndFrameStyles() {
        val config = WidgetConfig(
            metricOrder = listOf(WidgetMetric.CURRENT_MA, WidgetMetric.POWER_W, WidgetMetric.TEMPERATURE_C),
            visibleMetrics = setOf(WidgetMetric.CURRENT_MA, WidgetMetric.POWER_W, WidgetMetric.TEMPERATURE_C)
        )
        val segments = diagnosticDividerSegments(DiagnosticWidgetFootprint.THREE_BY_TWO, 3)
        assertEquals(2, segments.size)
        assertTrue(segments[0].vertical)
        assertFalse(segments[1].vertical)
        val id = 972
        setWidgetOptions(id, TelemetryMatrixWidgetProvider::class.java, 280, 110)
        val preview = TelemetryMatrixWidgetProvider()
            .createPreviewRemoteViews(context, snapshot, id, config)
            .apply(context, FrameLayout(context))
        assertEquals(View.INVISIBLE, preview.findViewById<View>(R.id.matrix_divider_vertical_top).visibility)
        assertEquals(View.INVISIBLE, preview.findViewById<View>(R.id.matrix_divider_horizontal).visibility)
    }


    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun diagnosticEtaKeepsTwoOrderedSlotsAcrossAllFiveCanonicalStates() {
        val config = WidgetConfig(
            metricOrder = listOf(WidgetMetric.CHARGING_ETA, WidgetMetric.BATTERY_ETA),
            visibleMetrics = setOf(WidgetMetric.CHARGING_ETA, WidgetMetric.BATTERY_ETA)
        )
        fun renderStatus(
            status: BatteryChargeStatus,
            connected: Boolean,
            chargingEta: Long? = null,
            tracking: Boolean = false,
            dischargeEta: Long? = null,
            dischargeUpdatedAt: Long? = null,
            percent: Int? = 70,
            capacity: Int? = 5000
        ): View {
            val data = snapshot.copy(telemetry = snapshot.telemetry.copy(
                batteryChargeStatus = status,
                isChargingStatusAvailable = status != BatteryChargeStatus.UNKNOWN,
                isPowerConnected = connected,
                chargingEtaMinutes = chargingEta,
                isChargingEtaTracking = tracking,
                dischargingEtaMinutes = dischargeEta,
                dischargingEtaUpdatedAtMillis = dischargeUpdatedAt,
                batteryPercent = percent,
                designCapacityMah = capacity
            ))
            return TelemetryMatrixWidgetProvider()
                .createRemoteViews(context, data, AppWidgetManager.INVALID_APPWIDGET_ID, config)
                .apply(context, FrameLayout(context))
        }

        val charging = renderStatus(BatteryChargeStatus.CHARGING, true, chargingEta = 45, tracking = true)
        assertEquals("Estimasi Penuh", charging.findViewById<TextView>(R.id.matrix_metric_1_label).text.toString())
        assertEquals("~45m", charging.findViewById<TextView>(R.id.matrix_metric_1_value).text.toString())
        assertEquals("menuju penuh", charging.findViewById<TextView>(R.id.matrix_metric_1_subtitle).text.toString())
        assertEquals("—", charging.findViewById<TextView>(R.id.matrix_metric_2_value).text.toString())
        assertEquals("saat dipakai", charging.findViewById<TextView>(R.id.matrix_metric_2_subtitle).text.toString())

        val discharging = renderStatus(
            BatteryChargeStatus.DISCHARGING, false,
            dischargeEta = 60, dischargeUpdatedAt = System.currentTimeMillis()
        )
        assertEquals("—", discharging.findViewById<TextView>(R.id.matrix_metric_1_value).text.toString())
        assertEquals("saat diisi", discharging.findViewById<TextView>(R.id.matrix_metric_1_subtitle).text.toString())
        assertEquals("~1j 0m", discharging.findViewById<TextView>(R.id.matrix_metric_2_value).text.toString())
        assertEquals("tersisa", discharging.findViewById<TextView>(R.id.matrix_metric_2_subtitle).text.toString())

        listOf(
            BatteryChargeStatus.FULL to true,
            BatteryChargeStatus.NOT_CHARGING to false,
            BatteryChargeStatus.UNKNOWN to false
        ).forEach { (status, connected) ->
            val inactive = renderStatus(status, connected)
            assertEquals("—", inactive.findViewById<TextView>(R.id.matrix_metric_1_value).text.toString())
            assertEquals("saat diisi", inactive.findViewById<TextView>(R.id.matrix_metric_1_subtitle).text.toString())
            assertEquals("—", inactive.findViewById<TextView>(R.id.matrix_metric_2_value).text.toString())
            assertEquals("saat dipakai", inactive.findViewById<TextView>(R.id.matrix_metric_2_subtitle).text.toString())
        }

        val zeroCharging = renderStatus(BatteryChargeStatus.CHARGING, true, chargingEta = 0, tracking = false)
        assertEquals("—", zeroCharging.findViewById<TextView>(R.id.matrix_metric_1_value).text.toString())
        assertEquals("saat diisi", zeroCharging.findViewById<TextView>(R.id.matrix_metric_1_subtitle).text.toString())
        val zeroDischarging = renderStatus(
            BatteryChargeStatus.DISCHARGING, false,
            dischargeEta = 0, dischargeUpdatedAt = System.currentTimeMillis(),
            percent = null, capacity = null
        )
        assertEquals("—", zeroDischarging.findViewById<TextView>(R.id.matrix_metric_2_value).text.toString())
        assertEquals("saat dipakai", zeroDischarging.findViewById<TextView>(R.id.matrix_metric_2_subtitle).text.toString())
        assertFalse(collectTextValues(zeroCharging).any { it.contains("chargeCounter", ignoreCase = true) || it.contains("0m") })
    }

    @Test fun diagnosticMatrixCardTapAndGearRemainIndependent() {
        val active = render(
            TelemetryMatrixWidgetProvider(),
            id = 973,
            config = WidgetConfig(cardTapAction = WidgetCardTapAction.ANALYSIS)
        )
        assertTrue(active.findViewById<View>(R.id.widget_root).hasOnClickListeners())
        assertTrue(active.findViewById<View>(R.id.widget_settings_button).hasOnClickListeners())
        active.findViewById<View>(R.id.widget_root).performClick()
        val cardIntent = shadowOf(context.applicationContext as Application).nextStartedActivity
        assertNotNull(cardIntent)
        assertEquals(WidgetDeepLinkContract.ACTION_ANALYSIS,
            cardIntent.getStringExtra(WidgetDeepLinkContract.EXTRA_WIDGET_ACTION))
        active.findViewById<View>(R.id.widget_settings_button).performClick()
        val settingsIntent = shadowOf(context.applicationContext as Application).nextStartedActivity
        assertNotNull(settingsIntent)
        assertEquals(Uri.parse("powerguard://widget/config/973"), settingsIntent.data)

        val off = render(
            TelemetryMatrixWidgetProvider(),
            id = 974,
            config = WidgetConfig(cardTapAction = WidgetCardTapAction.OFF)
        )
        assertFalse(off.findViewById<View>(R.id.widget_root).hasOnClickListeners())
        assertTrue(off.findViewById<View>(R.id.widget_settings_button).hasOnClickListeners())
    }


    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun diagnosticUnavailableMetricsUseDashAndPercentValuesClampToZeroThroughOneHundred() {
        val config = WidgetConfig(
            metricOrder = listOf(
                WidgetMetric.BATTERY_STATUS,
                WidgetMetric.SOH_PERCENT,
                WidgetMetric.DEEP_SLEEP_PERCENT,
                WidgetMetric.CURRENT_MA
            ),
            visibleMetrics = setOf(
                WidgetMetric.BATTERY_STATUS,
                WidgetMetric.SOH_PERCENT,
                WidgetMetric.DEEP_SLEEP_PERCENT,
                WidgetMetric.CURRENT_MA
            )
        )
        val clamped = snapshot.copy(telemetry = snapshot.telemetry.copy(
            batteryChargeStatus = BatteryChargeStatus.UNKNOWN,
            isChargingStatusAvailable = false,
            batteryPercent = 150,
            sohPercent = 140f,
            sleepPercent = -10f,
            currentMa = null
        ))
        val view = TelemetryMatrixWidgetProvider()
            .createRemoteViews(context, clamped, AppWidgetManager.INVALID_APPWIDGET_ID, config)
            .apply(context, FrameLayout(context))
        assertEquals("100%", view.findViewById<TextView>(R.id.matrix_metric_1_value).text.toString())
        assertEquals("Unknown", view.findViewById<TextView>(R.id.matrix_metric_1_subtitle).text.toString())
        assertEquals("100%", view.findViewById<TextView>(R.id.matrix_metric_2_value).text.toString())
        assertEquals("0%", view.findViewById<TextView>(R.id.matrix_metric_3_value).text.toString())
        assertEquals("—", view.findViewById<TextView>(R.id.matrix_metric_4_value).text.toString())

        val unavailable = clamped.copy(telemetry = clamped.telemetry.copy(
            batteryPercent = null,
            sohPercent = null,
            sleepPercent = null
        ))
        val empty = TelemetryMatrixWidgetProvider()
            .createRemoteViews(context, unavailable, AppWidgetManager.INVALID_APPWIDGET_ID, config)
            .apply(context, FrameLayout(context))
        assertEquals("Unknown", empty.findViewById<TextView>(R.id.matrix_metric_1_value).text.toString())
        assertEquals("", empty.findViewById<TextView>(R.id.matrix_metric_1_subtitle).text.toString())
        assertEquals("—", empty.findViewById<TextView>(R.id.matrix_metric_2_value).text.toString())
        assertEquals("—", empty.findViewById<TextView>(R.id.matrix_metric_3_value).text.toString())

        val sentinel = unavailable.copy(telemetry = unavailable.telemetry.copy(batteryPercent = -1))
        val sentinelView = TelemetryMatrixWidgetProvider()
            .createRemoteViews(context, sentinel, AppWidgetManager.INVALID_APPWIDGET_ID, config)
            .apply(context, FrameLayout(context))
        assertEquals("Unknown", sentinelView.findViewById<TextView>(R.id.matrix_metric_1_value).text.toString())
        assertEquals("", sentinelView.findViewById<TextView>(R.id.matrix_metric_1_subtitle).text.toString())
        assertEquals("—", sentinelView.findViewById<TextView>(R.id.matrix_metric_4_value).text.toString())
    }


    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun diagnosticLightPreviewAndHomescreenShareSnapshotClockAndEtaFallback() {
        val config = WidgetConfig(
            brightnessMode = WidgetBrightnessMode.LIGHT,
            metricOrder = listOf(WidgetMetric.CHARGING_ETA, WidgetMetric.BATTERY_ETA),
            visibleMetrics = setOf(WidgetMetric.CHARGING_ETA, WidgetMetric.BATTERY_ETA)
        )
        val charging = snapshot.copy(
            updatedAtMillis = 1_798_145_580_000L,
            telemetry = snapshot.telemetry.copy(
                batteryChargeStatus = BatteryChargeStatus.CHARGING,
                isChargingStatusAvailable = true,
                isPowerConnected = true,
                chargingEtaMinutes = null,
                isChargingEtaTracking = false
            )
        )
        val provider = TelemetryMatrixWidgetProvider()
        val runtime = provider.createRemoteViews(
            context, charging, AppWidgetManager.INVALID_APPWIDGET_ID, config
        ).apply(context, FrameLayout(context))
        val preview = provider.createPreviewRemoteViews(
            context, charging, AppWidgetManager.INVALID_APPWIDGET_ID, config
        ).apply(context, FrameLayout(context))
        assertEquals(
            runtime.findViewById<TextView>(R.id.matrix_updated_at).text.toString(),
            preview.findViewById<TextView>(R.id.matrix_updated_at).text.toString()
        )
        assertEquals("—", runtime.findViewById<TextView>(R.id.matrix_metric_1_value).text.toString())
        assertEquals("—", preview.findViewById<TextView>(R.id.matrix_metric_1_value).text.toString())
        assertEquals(
            runtime.findViewById<TextView>(R.id.matrix_metric_1_subtitle).text.toString(),
            preview.findViewById<TextView>(R.id.matrix_metric_1_subtitle).text.toString()
        )
        assertEquals("saat diisi", preview.findViewById<TextView>(R.id.matrix_metric_1_subtitle).text.toString())
    }


    @Test fun diagnosticDoubleRimAddsDedicatedContentClearanceWithoutChangingOtherFrames() {
        val density = context.resources.displayMetrics.density
        val double = render(
            TelemetryMatrixWidgetProvider(),
            config = WidgetConfig(frameStyle = WidgetFrameStyle.DOUBLE_RIM)
        )
        val container = double.findViewById<View>(R.id.matrix_content_container)
        assertEquals(4f, container.paddingLeft / density, 0.5f)
        assertEquals(4f, container.paddingTop / density, 0.5f)
        assertEquals(4f, container.paddingRight / density, 0.5f)
        assertEquals(4f, container.paddingBottom / density, 0.5f)
        val overlay = double.findViewById<FrameLayout>(R.id.matrix_settings_overlay)
        assertEquals(0f, overlay.paddingStart / density, 0.5f)
        assertEquals(4f, overlay.paddingEnd / density, 0.5f)
        assertEquals(4f, overlay.paddingTop / density, 0.5f)
        measureAndLayoutWidget(double)
        val root = double.findViewById<FrameLayout>(R.id.widget_root)
        val icon = double.findViewById<TextView>(R.id.matrix_settings_icon)
        val header = double.findViewById<View>(R.id.matrix_header_row)
        val iconCenterX = overlay.left + icon.left + icon.width / 2f
        val innerRimRightEdge = root.right - (4f * density)
        assertEquals(22f, (innerRimRightEdge - iconCenterX) / density, 0.5f)
        assertEquals(22f, (overlay.bottom - header.bottom) / density, 0.5f)

        val thin = render(TelemetryMatrixWidgetProvider(), config = WidgetConfig(frameStyle = WidgetFrameStyle.THEME_RIM))
        val thinContainer = thin.findViewById<View>(R.id.matrix_content_container)
        assertEquals(0, thinContainer.paddingLeft)
        assertEquals(0, thinContainer.paddingTop)
        assertEquals(0, thinContainer.paddingRight)
        assertEquals(0, thinContainer.paddingBottom)
    }


    @Test fun diagnosticHeroTopologyAppliesToEveryTwoMetricCombination() {
        val metrics = WidgetMetric.activeMetrics.sortedBy { it.ordinal }
        var widgetId = 1100
        for (firstIndex in metrics.indices) {
            for (secondIndex in firstIndex + 1 until metrics.size) {
                val first = metrics[firstIndex]
                val second = metrics[secondIndex]
                val config = WidgetConfig(
                    metricOrder = listOf(first, second),
                    visibleMetrics = setOf(first, second)
                )
                val compact = TelemetryMatrixWidgetProvider()
                    .createRemoteViews(context, snapshot, AppWidgetManager.INVALID_APPWIDGET_ID, config)
                    .apply(context, FrameLayout(context))
                assertEquals(View.VISIBLE, compact.findViewById<View>(R.id.matrix_two_metric_rows).visibility)
                assertEquals(View.VISIBLE, compact.findViewById<View>(R.id.matrix_divider_horizontal_two).visibility)
                assertEquals(View.VISIBLE, compact.findViewById<View>(R.id.matrix_metric_cell_1).visibility)
                assertEquals(View.VISIBLE, compact.findViewById<View>(R.id.matrix_metric_cell_2).visibility)

                setWidgetOptions(widgetId, TelemetryMatrixWidgetProvider::class.java, 280, 110)
                val wide = TelemetryMatrixWidgetProvider()
                    .createRemoteViews(context, snapshot, widgetId, config)
                    .apply(context, FrameLayout(context))
                assertEquals(View.VISIBLE, wide.findViewById<View>(R.id.matrix_grid_rows).visibility)
                assertEquals(View.VISIBLE, wide.findViewById<View>(R.id.matrix_divider_vertical_top).visibility)
                assertEquals(View.GONE, wide.findViewById<View>(R.id.matrix_row_bottom).visibility)
                widgetId += 1
            }
        }
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun diagnosticFrameBitmapUsesActualWidgetBoundsAndOpacityOnlyAffectsFill() {
        val id = 1150
        setWidgetOptions(id, TelemetryMatrixWidgetProvider::class.java, 280, 146)
        val provider = TelemetryMatrixWidgetProvider()
        listOf(0 to 0, 50 to 127, 100 to 255).forEach { (opacity, expectedAlpha) ->
            val config = WidgetConfig(
                backgroundOpacityPercent = opacity,
                frameStyle = WidgetFrameStyle.THEME_RIM
            )
            val view = provider.createRemoteViews(context, snapshot, id, config)
                .apply(context, FrameLayout(context))
            val surface = view.findViewById<android.widget.ImageView>(R.id.widget_surface)
            val frame = view.findViewById<android.widget.ImageView>(R.id.widget_rim)
            val bitmap = (frame.drawable as android.graphics.drawable.BitmapDrawable).bitmap
            val surfaceShape = surface.drawable as android.graphics.drawable.GradientDrawable
            assertEquals(
                context.resources.getDimension(R.dimen.widget_diagnostic_outer_radius),
                surfaceShape.cornerRadius,
                0.5f
            )
            assertEquals(expectedAlpha, surface.imageAlpha)
            assertEquals(280f / 146f, bitmap.width.toFloat() / bitmap.height.toFloat(), 0.02f)
            assertTrue(bitmap.byteCount <= 512 * 1024)
            assertEquals(255, android.graphics.Color.alpha(bitmap.getPixel(0, bitmap.height / 2)))
        }
    }


    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun calculatingEtaCopyUsesMeasuredWidthForFourCellUpperAndLowerRightSlots() {
        val calibrating = snapshot.copy(telemetry = snapshot.telemetry.copy(
            batteryChargeStatus = BatteryChargeStatus.DISCHARGING,
            isPowerConnected = false,
            batteryPercent = 70,
            designCapacityMah = 5000,
            dischargingEtaMinutes = null
        ))
        val provider = TelemetryMatrixWidgetProvider()
        val visibleMetrics = setOf(
            WidgetMetric.CURRENT_MA, WidgetMetric.BATTERY_ETA,
            WidgetMetric.POWER_W, WidgetMetric.VOLTAGE_V
        )
        val upperRightConfig = WidgetConfig(
            metricOrder = listOf(
                WidgetMetric.CURRENT_MA, WidgetMetric.BATTERY_ETA,
                WidgetMetric.POWER_W, WidgetMetric.VOLTAGE_V
            ),
            visibleMetrics = visibleMetrics
        )
        val lowerRightConfig = WidgetConfig(
            metricOrder = listOf(
                WidgetMetric.CURRENT_MA, WidgetMetric.POWER_W,
                WidgetMetric.VOLTAGE_V, WidgetMetric.BATTERY_ETA
            ),
            visibleMetrics = visibleMetrics
        )
        val upperLeftConfig = WidgetConfig(
            metricOrder = listOf(
                WidgetMetric.BATTERY_ETA, WidgetMetric.CURRENT_MA,
                WidgetMetric.POWER_W, WidgetMetric.VOLTAGE_V
            ),
            visibleMetrics = visibleMetrics
        )
        val lowerLeftConfig = WidgetConfig(
            metricOrder = listOf(
                WidgetMetric.CURRENT_MA, WidgetMetric.POWER_W,
                WidgetMetric.BATTERY_ETA, WidgetMetric.VOLTAGE_V
            ),
            visibleMetrics = visibleMetrics
        )
        val fourCellSlots = listOf(
            Triple("upper-left", upperLeftConfig, R.id.matrix_metric_1_status_value),
            Triple("upper-right", upperRightConfig, R.id.matrix_metric_2_status_value),
            Triple("lower-left", lowerLeftConfig, R.id.matrix_metric_3_status_value),
            Triple("lower-right", lowerRightConfig, R.id.matrix_metric_4_status_value)
        )
        val widthCases = listOf(
            Triple(180, 110, DiagnosticWidgetTextSizer.CALCULATING_COMPACT),
            Triple(240, 146, DiagnosticWidgetTextSizer.CALCULATING_FULL),
            Triple(250, 146, DiagnosticWidgetTextSizer.CALCULATING_FULL),
            Triple(255, 146, DiagnosticWidgetTextSizer.CALCULATING_FULL),
            Triple(259, 146, DiagnosticWidgetTextSizer.CALCULATING_FULL),
            Triple(260, 146, DiagnosticWidgetTextSizer.CALCULATING_FULL),
            Triple(280, 146, DiagnosticWidgetTextSizer.CALCULATING_FULL),
            Triple(320, 146, DiagnosticWidgetTextSizer.CALCULATING_FULL)
        )
        var widgetId = 1490
        fourCellSlots.forEach { (slotName, config, statusId) ->
            widthCases.forEach { (width, height, expected) ->
                val id = widgetId++
                setWidgetOptions(id, TelemetryMatrixWidgetProvider::class.java, width, height)
                val view = provider.createRemoteViews(context, calibrating, id, config)
                    .apply(context, FrameLayout(context))
                measureAndLayoutWidget(view, width, height)
                val status = view.findViewById<TextView>(statusId)

                // Log the exact inputs used by DiagnosticWidgetTextSizer.resolveCalculatingLabel().
                // At 250–259dp the footprint classifier still says TWO_BY_TWO, but each measured
                // half-cell is wide enough for the full string at its native autosize floor.
                val density = view.resources.displayMetrics.density
                val footprint = DiagnosticWidgetSizeResolver.footprint(width)
                val availableWidthPx = DiagnosticWidgetTextSizer.availableWidthPx(
                    width, density, footprint, hero = false
                )
                val measureTarget = LayoutInflater.from(context)
                    .inflate(R.layout.widget_telemetry_matrix, null, false)
                    .findViewById<TextView>(statusId)
                val minimumTextSizePx = measureTarget.autoSizeMinTextSize.toFloat()
                assertTrue("Native autosize minimum must be configured for $slotName", minimumTextSizePx > 0f)
                val measurePaint = TextPaint(measureTarget.paint).apply {
                    typeface = measureTarget.typeface ?: measureTarget.paint.typeface
                    textSize = minimumTextSizePx
                    textScaleX = measureTarget.paint.textScaleX
                    measureTarget.fontFeatureSettings?.let { setFontFeatureSettings(it) }
                }
                val measuredWidthPx = measurePaint.measureText(DiagnosticWidgetTextSizer.CALCULATING_FULL) +
                    measureTarget.letterSpacing * measurePaint.textSize *
                    (DiagnosticWidgetTextSizer.CALCULATING_FULL.length - 1)
                val safetyBufferPx = density
                val requiredWidthPx = measuredWidthPx + safetyBufferPx
                val forceCompactForNarrowTwoByTwo = DiagnosticWidgetTextSizer.isNarrowFourCellWidth(width)
                println(
                    "DIAGNOSTIK_4CELL_ETA_WIDTH: slot=$slotName; widthDp=$width; " +
                        "footprint=${footprint.label}; availableWidthPx=$availableWidthPx; " +
                        "measuredWidthPx=$measuredWidthPx; safetyBufferPx=$safetyBufferPx; " +
                        "requiredWidthPx=$requiredWidthPx; forceCompact=$forceCompactForNarrowTwoByTwo; expected=$expected"
                )
                assertEquals(
                    "Narrow 2×2 policy at ${width}dp",
                    expected == DiagnosticWidgetTextSizer.CALCULATING_COMPACT,
                    forceCompactForNarrowTwoByTwo
                )
                if (!forceCompactForNarrowTwoByTwo) {
                    assertTrue(
                        "Native minimum-width fit for $slotName at ${width}dp: required=$requiredWidthPx available=$availableWidthPx",
                        requiredWidthPx <= availableWidthPx
                    )
                }
                assertEquals(
                    "Four-cell $slotName Estimasi Pakai copy at width=${width}dp",
                    expected,
                    status.text.toString()
                )
                val expectedMinimumSp = if (statusId == R.id.matrix_metric_3_status_value) 6f else 11f
                val expectedMaximumSp = if (statusId == R.id.matrix_metric_2_status_value ||
                    statusId == R.id.matrix_metric_4_status_value) 15f else 17f
                val scaledDensity = view.resources.displayMetrics.scaledDensity
                assertEquals(expectedMinimumSp, status.autoSizeMinTextSize / scaledDensity, 0.5f)
                assertEquals(expectedMaximumSp, status.autoSizeMaxTextSize / scaledDensity, 0.5f)
                if (expected == DiagnosticWidgetTextSizer.CALCULATING_FULL) {
                    assertTrue(status.textSize <= expectedMaximumSp * scaledDensity + 0.5f)
                    assertTrue(status.textSize >= expectedMinimumSp * scaledDensity - 0.5f)
                }
            }
        }
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun calculatingThreeLineGroupsStayWrapContentCenteredAndDescenderSafeAtLargeFontScale() {
        val scaledContext = context.createConfigurationContext(
            Configuration(context.resources.configuration).apply { fontScale = 1.5f }
        )
        val calibrating = snapshot.copy(telemetry = snapshot.telemetry.copy(
            batteryChargeStatus = BatteryChargeStatus.DISCHARGING,
            isPowerConnected = false,
            batteryPercent = 70,
            designCapacityMah = 5000,
            dischargingEtaMinutes = null
        ))
        val scenarios = listOf(
            Triple(
                280 to 146,
                WidgetConfig(
                    metricOrder = listOf(WidgetMetric.CURRENT_MA, WidgetMetric.BATTERY_ETA, WidgetMetric.POWER_W, WidgetMetric.VOLTAGE_V),
                    visibleMetrics = setOf(WidgetMetric.CURRENT_MA, WidgetMetric.BATTERY_ETA, WidgetMetric.POWER_W, WidgetMetric.VOLTAGE_V)
                ),
                listOf(R.id.matrix_metric_cell_2, R.id.matrix_metric_2_label, R.id.matrix_metric_2_status_value, R.id.matrix_metric_2_subtitle)
            ),
            Triple(
                280 to 146,
                WidgetConfig(
                    metricOrder = listOf(WidgetMetric.CURRENT_MA, WidgetMetric.VOLTAGE_V, WidgetMetric.BATTERY_ETA),
                    visibleMetrics = setOf(WidgetMetric.CURRENT_MA, WidgetMetric.VOLTAGE_V, WidgetMetric.BATTERY_ETA)
                ),
                listOf(R.id.matrix_metric_cell_3, R.id.matrix_metric_3_label, R.id.matrix_metric_3_status_value, R.id.matrix_metric_3_subtitle)
            ),
            Triple(
                180 to 134,
                WidgetConfig(
                    metricOrder = listOf(WidgetMetric.CURRENT_MA, WidgetMetric.BATTERY_ETA),
                    visibleMetrics = setOf(WidgetMetric.CURRENT_MA, WidgetMetric.BATTERY_ETA)
                ),
                listOf(R.id.matrix_metric_cell_2, R.id.matrix_metric_2_label, R.id.matrix_metric_2_status_value, R.id.matrix_metric_2_subtitle)
            )
        )
        scenarios.forEachIndexed { index, (size, config, ids) ->
            val (width, height) = size
            val id = 2600 + index
            setWidgetOptions(id, TelemetryMatrixWidgetProvider::class.java, width, height, widgetContext = scaledContext)
            val view = TelemetryMatrixWidgetProvider().createRemoteViews(
                scaledContext, calibrating, id, config
            ).apply(scaledContext, FrameLayout(scaledContext))
            measureAndLayoutWidget(view, width, height)
            val cell = view.findViewById<View>(ids[0])
            val label = view.findViewById<TextView>(ids[1])
            val status = view.findViewById<TextView>(ids[2])
            val subtitle = view.findViewById<TextView>(ids[3])
            assertEquals("Menghitung...", status.text.toString())
            assertEquals("tersisa", subtitle.text.toString())
            assertEquals(View.VISIBLE, status.visibility)
            assertEquals(View.VISIBLE, subtitle.visibility)
            assertEquals(ViewGroup.LayoutParams.WRAP_CONTENT, status.layoutParams.height)
            assertFalse("Status must omit font padding at scenario=$index", status.includeFontPadding)
            val statusParams = status.layoutParams as ViewGroup.MarginLayoutParams
            val subtitleParams = subtitle.layoutParams as ViewGroup.MarginLayoutParams
            assertEquals(1f, statusParams.topMargin / view.resources.displayMetrics.density, 0.1f)
            assertEquals(1f, subtitleParams.topMargin / view.resources.displayMetrics.density, 0.1f)
            val groupCenter = (label.top + subtitle.bottom) / 2f
            val contentCenter = (cell.paddingTop + cell.height - cell.paddingBottom) / 2f
            assertTrue(
                "Three-line group must be centered: scenario=$index group=$groupCenter cell=$contentCenter",
                kotlin.math.abs(groupCenter - contentCenter) <= 2f * view.resources.displayMetrics.density
            )
            assertTrue("Grouped label starts inside cell: scenario=$index", label.top >= cell.paddingTop)
            assertTrue("Grouped subtitle ends inside cell: scenario=$index", subtitle.bottom <= cell.height - cell.paddingBottom)
            val statusBounds = android.graphics.Rect()
            status.getLineBounds(0, statusBounds)
            assertTrue(
                "Status descender clipped: scenario=$index bottom=${statusBounds.bottom} height=${status.height}",
                statusBounds.bottom <= status.height
            )
        }
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun diagnosticThreeMetricBottomEtaUsesFullWidthAndRetainsFullCalculatingTextWhenItFits() {
        val config = WidgetConfig(metricOrder = listOf(WidgetMetric.CURRENT_MA, WidgetMetric.VOLTAGE_V, WidgetMetric.BATTERY_ETA),
            visibleMetrics = setOf(WidgetMetric.CURRENT_MA, WidgetMetric.VOLTAGE_V, WidgetMetric.BATTERY_ETA))
        val calibrating = snapshot.copy(telemetry = snapshot.telemetry.copy(
            batteryChargeStatus = BatteryChargeStatus.DISCHARGING, isPowerConnected = false,
            batteryPercent = 70, designCapacityMah = 5000, dischargingEtaMinutes = null))
        val provider = TelemetryMatrixWidgetProvider()
        listOf(180 to AppWidgetManager.INVALID_APPWIDGET_ID, 280 to 1451, 320 to 1452).forEach { (width, id) ->
            if (id != AppWidgetManager.INVALID_APPWIDGET_ID) setWidgetOptions(id, TelemetryMatrixWidgetProvider::class.java, width, 110)
            val view = provider.createRemoteViews(context, calibrating, id, config).apply(context, FrameLayout(context))
            // Native TextView autosize is resolved during measure/layout, not by applying RemoteViews alone.
            measureAndLayoutWidget(view, width, 110)
            assertEquals(
                DiagnosticWidgetTextSizer.CALCULATING_FULL,
                view.findViewById<TextView>(R.id.matrix_metric_3_status_value).text.toString()
            )
            assertEquals(View.VISIBLE, view.findViewById<View>(R.id.matrix_row_bottom).visibility)
            val statusSizePx = view.findViewById<TextView>(R.id.matrix_metric_3_status_value).textSize
            val normalValueSizePx = view.findViewById<TextView>(R.id.matrix_metric_1_value).textSize
            assertTrue(
                "Bottom calculation status must retain its dedicated 6sp autosize floor: " +
                    "width=$width status=${statusSizePx / view.resources.displayMetrics.scaledDensity}sp " +
                    "normal=${normalValueSizePx / view.resources.displayMetrics.scaledDensity}sp " +
                    "(statusPx=$statusSizePx normalPx=$normalValueSizePx)",
                statusSizePx >= 6f * view.resources.displayMetrics.scaledDensity - 0.5f
            )
            assertEquals("tersisa", view.findViewById<TextView>(R.id.matrix_metric_3_subtitle).text.toString())
            assertEquals(View.VISIBLE, view.findViewById<View>(R.id.matrix_metric_3_subtitle).visibility)
        }
        val scaledContext = context.createConfigurationContext(Configuration(context.resources.configuration).apply { fontScale = 1.35f })
        val scaled = provider.createRemoteViews(scaledContext, calibrating, AppWidgetManager.INVALID_APPWIDGET_ID, config)
            .apply(scaledContext, FrameLayout(scaledContext))
        assertEquals(DiagnosticWidgetTextSizer.CALCULATING_FULL,
            scaled.findViewById<TextView>(R.id.matrix_metric_3_status_value).text.toString())
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun diagnosticTwoMetricHorizontalResizeBoundaryKeepsMeasuredEtaWithoutPartialEllipsis() {
        val config = WidgetConfig(metricOrder = listOf(WidgetMetric.BATTERY_ETA, WidgetMetric.CURRENT_MA),
            visibleMetrics = setOf(WidgetMetric.BATTERY_ETA, WidgetMetric.CURRENT_MA))
        val calibrating = snapshot.copy(telemetry = snapshot.telemetry.copy(
            batteryChargeStatus = BatteryChargeStatus.DISCHARGING, isPowerConnected = false,
            batteryPercent = 70, designCapacityMah = 5000, dischargingEtaMinutes = null))
        listOf(259, 260).forEachIndexed { index, width ->
            val id = 1460 + index
            setWidgetOptions(id, TelemetryMatrixWidgetProvider::class.java, width, 110)
            val view = TelemetryMatrixWidgetProvider().createRemoteViews(context, calibrating, id, config)
                .apply(context, FrameLayout(context))
            val value = view.findViewById<TextView>(R.id.matrix_metric_1_status_value).text.toString()
            assertTrue("Unexpected partial ETA at ${width}dp: $value", value == DiagnosticWidgetTextSizer.CALCULATING_FULL || value == DiagnosticWidgetTextSizer.CALCULATING_COMPACT)
            assertFalse(value == "Menghitu...")
            assertEquals(width < 260, view.findViewById<View>(R.id.matrix_two_metric_rows).visibility == View.VISIBLE)
        }
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun compactHalfWidthEtaUsesMeasuredFallbackAtLargeSystemFontScale() {
        val config = WidgetConfig(metricOrder = listOf(WidgetMetric.BATTERY_ETA, WidgetMetric.CURRENT_MA,
            WidgetMetric.POWER_W, WidgetMetric.VOLTAGE_V),
            visibleMetrics = setOf(WidgetMetric.BATTERY_ETA, WidgetMetric.CURRENT_MA, WidgetMetric.POWER_W, WidgetMetric.VOLTAGE_V))
        val calibrating = snapshot.copy(telemetry = snapshot.telemetry.copy(
            batteryChargeStatus = BatteryChargeStatus.DISCHARGING, isPowerConnected = false,
            batteryPercent = 70, designCapacityMah = 5000, dischargingEtaMinutes = null))
        val scaledContext = context.createConfigurationContext(Configuration(context.resources.configuration).apply { fontScale = 1.35f })
        val available = DiagnosticWidgetTextSizer.availableWidthPx(180, scaledContext.resources.displayMetrics.density,
            DiagnosticWidgetFootprint.TWO_BY_TWO, hero = false)
        val expected = DiagnosticWidgetTextSizer.resolveCalculatingLabel(
            scaledContext, R.layout.widget_telemetry_matrix,
            R.id.matrix_metric_1_status_value, available, DiagnosticWidgetFootprint.TWO_BY_TWO
        )
        val view = TelemetryMatrixWidgetProvider().createRemoteViews(scaledContext, calibrating,
            AppWidgetManager.INVALID_APPWIDGET_ID, config).apply(scaledContext, FrameLayout(scaledContext))
        assertEquals(expected, view.findViewById<TextView>(R.id.matrix_metric_1_status_value).text.toString())
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun diagnosticCalculationStatusKeepsDescendersInsideAutosizedSlotAcrossFontScales() {
        val config = WidgetConfig(
            metricOrder = listOf(WidgetMetric.CURRENT_MA, WidgetMetric.VOLTAGE_V, WidgetMetric.BATTERY_ETA),
            visibleMetrics = setOf(WidgetMetric.CURRENT_MA, WidgetMetric.VOLTAGE_V, WidgetMetric.BATTERY_ETA)
        )
        val calibrating = snapshot.copy(telemetry = snapshot.telemetry.copy(
            batteryChargeStatus = BatteryChargeStatus.DISCHARGING,
            isPowerConnected = false,
            batteryPercent = 70,
            designCapacityMah = 5000,
            dischargingEtaMinutes = null
        ))
        var id = 2500
        listOf(1.0f, 1.15f, 1.3f, 1.5f).forEach { scale ->
            val scaledContext = context.createConfigurationContext(
                Configuration(context.resources.configuration).apply { fontScale = scale }
            )
            listOf(180 to 110, 280 to 146, 320 to 146, 360 to 278).forEach { (width, height) ->
                setWidgetOptions(id, TelemetryMatrixWidgetProvider::class.java, width, height,
                    widgetContext = scaledContext)
                val view = TelemetryMatrixWidgetProvider().createRemoteViews(
                    scaledContext, calibrating, id, config
                ).apply(scaledContext, FrameLayout(scaledContext))
                measureAndLayoutWidget(view, width, height)
                val status = view.findViewById<TextView>(R.id.matrix_metric_3_status_value)
                assertFalse("Bottom calculation status must omit font padding", status.includeFontPadding)
                val subtitle = view.findViewById<TextView>(R.id.matrix_metric_3_subtitle)
                assertEquals("tersisa", subtitle.text.toString())
                assertEquals(View.VISIBLE, subtitle.visibility)
                assertEquals(DiagnosticWidgetTextSizer.CALCULATING_FULL, status.text.toString())
                // "tersisa" has no glyph descender; getLineBounds() includes font descent metrics.
                // The actual descender-bearing "Menghitung..." line is checked strictly below.
                assertTrue("Bottom subtitle has no measured height: width=$width scale=$scale", subtitle.height > 0)
                if (width == 180) {
                    val cellHeightPx = DiagnosticWidgetTextSizer.availableCellHeightPx(
                        height, view.resources.displayMetrics.density, cellVerticalPaddingDp = 1f
                    )
                    assertTrue(
                        "Compact bottom status must reserve subtitle space: width=$width scale=$scale max=${status.maxHeight}",
                        status.maxHeight > 0 && status.maxHeight < cellHeightPx
                    )
                    val bottomLabel = view.findViewById<TextView>(R.id.matrix_metric_3_label)
                    assertTrue(
                        "Compact three-grid bottom calculation label must cap at 8sp: " +
                            "scale=$scale label=${bottomLabel.textSize / bottomLabel.resources.displayMetrics.scaledDensity}sp",
                        bottomLabel.textSize <= 8f * bottomLabel.resources.displayMetrics.scaledDensity + 0.5f
                    )
                }
                val normalValue = view.findViewById<TextView>(R.id.matrix_metric_3_value)
                assertEquals(View.VISIBLE, status.visibility)
                assertEquals(View.GONE, normalValue.visibility)
                assertEquals("", normalValue.text.toString())
                assertTrue("Status slot has no measured height: width=$width height=$height scale=$scale", status.height > 0)
                val bounds = android.graphics.Rect()
                status.getLineBounds(0, bounds)
                assertTrue("Status descender clipped: width=$width scale=$scale bottom=${bounds.bottom} height=${status.height}",
                    bounds.bottom <= status.height)
                assertTrue("Autosize crossed its 6sp bottom-slot floor: width=$width scale=$scale",
                    status.textSize >= 6f * status.resources.displayMetrics.scaledDensity - 0.5f)
            }
            id += 10
        }
    }

}
