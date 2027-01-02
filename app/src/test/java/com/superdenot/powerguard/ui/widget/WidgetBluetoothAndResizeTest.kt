package com.superdenot.powerguard.ui.widget

import android.Manifest
import android.app.Application
import android.appwidget.AppWidgetManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import com.superdenot.powerguard.PowerGuardTestApplication
import com.superdenot.powerguard.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = PowerGuardTestApplication::class, manifest = Config.NONE)
class WidgetBluetoothAndResizeTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()

    @Test fun tacticalWidgetMetadataRequestsAOneRowFourCellFootprint() {
 val p=context.resources.getXml(R.xml.widget_tactical_hud_info);while(p.eventType!=org.xmlpull.v1.XmlPullParser.START_TAG)p.next();val ns="http://schemas.android.com/apk/res/android";assertEquals("4",p.getAttributeValue(ns,"targetCellWidth"));assertEquals("1",p.getAttributeValue(ns,"targetCellHeight"));assertEquals(140f,p.getAttributeValue(ns,"minResizeWidth").removeSuffix("dip").removeSuffix("dp").toFloat(),0.01f);assertEquals(1,p.getAttributeIntValue(ns,"resizeMode",-1));p.close()
}

    @Test fun tacticalAndPrecisionLayoutsUseTheApprovedBaseGeometry() {
 val d=context.resources.displayMetrics.density;val tactical=LayoutInflater.from(context).inflate(R.layout.widget_tactical_hud,null);assertEquals((14*d).toInt(),tactical.findViewById<ImageView>(R.id.hud_battery_tank).layoutParams.width);assertEquals((26*d).toInt(),tactical.findViewById<ImageView>(R.id.hud_battery_tank).layoutParams.height);assertEquals(21*d,tactical.findViewById<TextView>(R.id.hud_battery_percent).textSize,0.5f);val precision=LayoutInflater.from(context).inflate(R.layout.widget_precision_telemetry,null);assertEquals(ViewGroup.LayoutParams.WRAP_CONTENT,precision.findViewById<ImageView>(R.id.battery_tank).layoutParams.width);assertEquals(ViewGroup.LayoutParams.WRAP_CONTENT,precision.findViewById<ImageView>(R.id.battery_tank).layoutParams.height);assertTrue(precision.findViewById<ImageView>(R.id.battery_tank).adjustViewBounds);assertEquals(18*d,precision.findViewById<TextView>(R.id.battery_percent).textSize,0.5f);val heroRow=precision.findViewById<android.widget.LinearLayout>(R.id.battery_percent_row);assertEquals(ViewGroup.LayoutParams.WRAP_CONTENT,heroRow.layoutParams.width);assertFalse(heroRow.isBaselineAligned);assertEquals(6.5f*d,precision.findViewById<TextView>(R.id.battery_percent_symbol).textSize,0.5f);assertEquals(1f,precision.findViewById<TextView>(R.id.battery_percent_symbol).scaleY,0f);assertEquals(android.graphics.Typeface.create("sans-serif-condensed", android.graphics.Typeface.NORMAL),precision.findViewById<TextView>(R.id.metric_line_eta).typeface);assertTrue(precision.findViewById<View>(R.id.precision_header_row).parent === precision.findViewById<View>(R.id.precision_content_stack));assertEquals(android.widget.LinearLayout.HORIZONTAL,(precision.findViewById<View>(R.id.precision_content_row) as android.widget.LinearLayout).orientation)
}

    @Test fun tacticalHudNarrowTierBoundaryIsStrictlyBelow175Dp() {
        val narrow = WidgetEffectiveDimensions.from(Bundle().apply {
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 174)
        }, 250, 40)
        val medium = WidgetEffectiveDimensions.from(Bundle().apply {
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 175)
        }, 250, 40)
        assertTrue(narrow.widthDp < 175)
        assertEquals(175, medium.widthDp)
    }

    @Test fun effectiveDimensionsUseTheLargerLauncherMinimumOrMaximumOnBothAxes() {
        val options = Bundle().apply {
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 140)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 260)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 110)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 165)
        }
        val dimensions = WidgetEffectiveDimensions.from(options, 140, 110)
        assertEquals(260, dimensions.widthDp)
        assertEquals(165, dimensions.heightDp)
        val scale = WidgetResizeScale.from(options, 140, 110)
        assertEquals(1.8f, scale.horizontal, 0.001f)
        assertEquals(1.5f, scale.vertical, 0.001f)
    }

    @Test fun allFourWidgetMetadataExposeTheApprovedHiOsResizeEnvelopes() {
        val ns = "http://schemas.android.com/apk/res/android"
        fun attrs(id: Int): Map<String, String> {
            val parser = context.resources.getXml(id)
            while (parser.eventType != org.xmlpull.v1.XmlPullParser.START_TAG) parser.next()
            return listOf("minWidth", "minHeight", "minResizeWidth", "minResizeHeight", "maxResizeWidth", "maxResizeHeight", "targetCellWidth", "targetCellHeight")
                .associateWith { parser.getAttributeValue(ns, it) ?: "" }
                .also { parser.close() }
        }
        fun resizeMode(id: Int): Int {
            val parser = context.resources.getXml(id)
            while (parser.eventType != org.xmlpull.v1.XmlPullParser.START_TAG) parser.next()
            return parser.getAttributeIntValue(ns, "resizeMode", -1).also { parser.close() }
        }
        fun dp(value: String) = value.removeSuffix("dip").removeSuffix("dp").toFloat()
        val tactical = attrs(R.xml.widget_tactical_hud_info)
        assertEquals(250f, dp(tactical.getValue("minWidth")), 0.01f)
        assertEquals(40f, dp(tactical.getValue("minHeight")), 0.01f)
        assertEquals(40f, dp(tactical.getValue("minResizeHeight")), 0.01f)
        assertEquals(140f, dp(tactical.getValue("minResizeWidth")), 0.01f)
        assertEquals(360f, dp(tactical.getValue("maxResizeWidth")), 0.01f)
        assertEquals(56f, dp(tactical.getValue("maxResizeHeight")), 0.01f)
        assertEquals(1, resizeMode(R.xml.widget_tactical_hud_info))
        val matrix = attrs(R.xml.widget_telemetry_matrix_info)
        assertEquals(180f, dp(matrix.getValue("minWidth")), 0.01f)
        assertEquals(110f, dp(matrix.getValue("minHeight")), 0.01f)
        assertEquals(180f, dp(matrix.getValue("minResizeWidth")), 0.01f)
        assertEquals(110f, dp(matrix.getValue("minResizeHeight")), 0.01f)
        assertEquals(360f, dp(matrix.getValue("maxResizeWidth")), 0.01f)
        assertEquals(134f, dp(matrix.getValue("maxResizeHeight")), 0.01f)
        assertEquals(1, resizeMode(R.xml.widget_telemetry_matrix_info))
        val precision = attrs(R.xml.widget_precision_telemetry_info)
        assertEquals(104f, dp(precision.getValue("minWidth")), 0.01f)
        assertEquals(110f, dp(precision.getValue("minHeight")), 0.01f)
        assertEquals(104f, dp(precision.getValue("minResizeWidth")), 0.01f)
        assertEquals(110f, dp(precision.getValue("minResizeHeight")), 0.01f)
        assertEquals(122f, dp(precision.getValue("maxResizeWidth")), 0.01f)
        assertEquals(135f, dp(precision.getValue("maxResizeHeight")), 0.01f)
        assertEquals(0, resizeMode(R.xml.widget_precision_telemetry_info))
        val bento = attrs(R.xml.widget_bento_deck_info)
        assertEquals(126f, dp(bento.getValue("minWidth")), 0.01f)
        assertEquals(185f, dp(bento.getValue("minHeight")), 0.01f)
        assertEquals(126f, dp(bento.getValue("minResizeWidth")), 0.01f)
        assertEquals(185f, dp(bento.getValue("minResizeHeight")), 0.01f)
        assertEquals(168f, dp(bento.getValue("maxResizeWidth")), 0.01f)
        assertEquals(185f, dp(bento.getValue("minResizeHeight")), 0.01f)
        assertEquals(225f, dp(bento.getValue("maxResizeHeight")), 0.01f)
        assertEquals(0, resizeMode(R.xml.widget_bento_deck_info))
        
        assertEquals("2", bento.getValue("targetCellWidth"))
        assertEquals("3", bento.getValue("targetCellHeight"))
    }

    @Test fun resizeScaleUsesLauncherBoundsAndClampsExtremes() {
        val options = Bundle().apply {
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 360)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 280)
        }
        val scale = WidgetResizeScale.from(options, 180, 140)
        assertEquals(1.8f, scale.horizontal, 0.001f)
        assertEquals(1.8f, scale.vertical, 0.001f)
        assertTrue(!scale.compact)
    }

    @Test fun resizeScaleCoversTwoByTwoTwoByFourFourByTwoAndFourByFour() {
        fun scale(width: Int, height: Int) = WidgetResizeScale.from(Bundle().apply {
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, width)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, height)
        }, 180, 140)
        assertEquals(1f, scale(180, 140).horizontal, 0.001f)
        assertEquals(1.8f, scale(180, 280).vertical, 0.001f)
        assertEquals(1.8f, scale(360, 140).horizontal, 0.001f)
        assertEquals(1.8f, scale(360, 280).vertical, 0.001f)
    }

    @Test fun resizeScaleUsesTheNarrowerAxisAndCapsGaugeDimensions() {
        val scale = WidgetResizeScale.Scale(horizontal = 1.8f, vertical = 1.2f, compact = false)
        assertEquals(1.2f, WidgetResizeScale.proportionalFactor(scale, 0.82f, 1.55f), 0.001f)
        assertEquals(80f, WidgetResizeScale.scaledDimensionDp(56, 1.8f, 80), 0.001f)
        assertEquals(136f, WidgetResizeScale.scaledDimensionDp(96, 1.8f, 136), 0.001f)
        assertEquals(180f, WidgetResizeScale.scaledDimensionDp(160, 1.8f, 180), 0.001f)
    }

    @Test fun resizeScaleMarksShortHeightAsCompact() {
        val options = Bundle().apply {
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 280)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 90)
        }
        val scale = WidgetResizeScale.from(options, 280, 140)
        assertEquals(1f, scale.horizontal, 0.001f)
        assertTrue(scale.compact)
    }

    @Test fun resizeScaleHasDeterministicFallbackForMissingOptions() {
        val scale = WidgetResizeScale.from(Bundle(), 280, 140)
        assertEquals(1f, scale.horizontal, 0.001f)
        assertEquals(1f, scale.vertical, 0.001f)
        assertTrue(!scale.compact)
    }

    @Test fun frameRendererSupportsDoubleAndGradientRims() {
        val double = WidgetFrameRenderer.render(320, 180, 1f, WidgetFrameStyle.DOUBLE_RIM, 0xFF22D3EE.toInt(), 0xFF60A5FA.toInt())
        val gradient = WidgetFrameRenderer.render(320, 180, 1f, WidgetFrameStyle.GRADIENT_RIM, 0xFF22D3EE.toInt(), 0xFF60A5FA.toInt())
        assertEquals(320, double?.width)
        assertEquals(180, gradient?.height)
        assertTrue(WidgetFrameRenderer.render(320, 180, 1f, WidgetFrameStyle.NONE, 0xFF22D3EE.toInt(), 0xFF60A5FA.toInt()) == null)
    }

    @Test fun bluetoothSnapshotStorePersistsConnectedDevicesWithoutInventingBattery() {
        val store = BluetoothAccessorySnapshotStore(context)
        val snapshot = BluetoothAccessorySnapshot(
            listOf(BluetoothAccessory("Wireless Earbuds", "Audio", null, "HEADSET")),
            1_700_000_000_000L
        )
        store.write(snapshot)
        val restored = store.read()
        assertEquals(1, restored.accessories.size)
        assertEquals("Wireless Earbuds", restored.accessories.single().name)
        assertEquals("Audio", restored.accessories.single().profile)
        assertTrue(restored.accessories.single().batteryPercent == null)
        assertEquals("HEADSET", restored.accessories.single().iconKey)
        assertEquals(snapshot.updatedAtMillis, restored.updatedAtMillis)
    }

    @Test fun bluetoothBatteryLevelsAreRangeCheckedAndCachedByDeviceAddress() {
        assertEquals(0, normalizeBluetoothBatteryLevel(0))
        assertEquals(100, normalizeBluetoothBatteryLevel(100))
        assertTrue(normalizeBluetoothBatteryLevel(-1) == null)
        assertTrue(normalizeBluetoothBatteryLevel(101) == null)
        BluetoothBatteryLevelCache.write(context, "AA:BB:CC:DD:EE:FF", 76)
        assertEquals(76, BluetoothBatteryLevelCache.read(context, "AA:BB:CC:DD:EE:FF"))
    }

    @Test fun phoneBatteryStatusRefreshUpdatesOnlyBatteryFields() {
        val store = WidgetSnapshotStore(context)
        val before = store.readSnapshot()
        store.updateBatteryStatus(81, com.superdenot.powerguard.domain.model.BatteryChargeStatus.CHARGING, true)
        val restoredSnapshot = store.readSnapshot()
        val restored = restoredSnapshot.telemetry
        assertEquals(81, restored.batteryPercent)
        assertEquals(com.superdenot.powerguard.domain.model.BatteryChargeStatus.CHARGING, restored.batteryChargeStatus)
        assertTrue(restored.isChargingStatusAvailable)
        assertEquals(before.telemetry.currentMa, restored.currentMa)
        assertEquals(before.telemetry.temperatureCelsius, restored.temperatureCelsius)
        assertTrue(restoredSnapshot.updatedAtMillis >= before.updatedAtMillis)
    }

    @Test fun onlyGattProfileRequestsBleBatteryFallback() {
        assertTrue(shouldAttemptGattBatteryRead(BluetoothProfile.GATT))
        assertTrue(shouldAttemptGattBatteryRead(BluetoothProfile.LE_AUDIO))
        assertTrue(!shouldAttemptGattBatteryRead(BluetoothProfile.HEADSET))
        assertTrue(!shouldAttemptGattBatteryRead(BluetoothProfile.A2DP))
        assertTrue(supportsGattBatteryService(BluetoothDevice.DEVICE_TYPE_LE))
        assertTrue(supportsGattBatteryService(BluetoothDevice.DEVICE_TYPE_DUAL))
        assertTrue(!supportsGattBatteryService(BluetoothDevice.DEVICE_TYPE_CLASSIC))
        assertTrue(!supportsGattBatteryService(BluetoothDevice.DEVICE_TYPE_UNKNOWN))
    }

    @Test fun bluetoothClassAndNamesMapToAccessoryCategories() {
        assertEquals("HEADSET", classifyBluetoothAccessory("Wireless Earbuds", 0))
        assertEquals("WATCH", classifyBluetoothAccessory("Wearable Device", 0))
        assertEquals("SPEAKER", classifyBluetoothAccessory("Generic Audio", 0x0414))
        assertEquals("WATCH", classifyBluetoothAccessory("Unknown", 0x0704))
        assertEquals("GENERIC", classifyBluetoothAccessory("Unknown Accessory", 0))
    }

    @Test fun circularBatteryRingRendererReturnsSquareBitmap() {
        val bitmap = WidgetBatteryRingRenderer.render(64, 76, 0xFF22D3EE.toInt(), 0xFF34465A.toInt())
        assertEquals(64, bitmap.width)
        assertEquals(64, bitmap.height)
        assertEquals(Bitmap.Config.ARGB_8888, bitmap.config)
    }

    @Test fun accessoryRingUses58DpFocusDiameter() {
 val ring=WidgetBatteryRingRenderer.render(64,100,Color.WHITE,Color.GRAY,density=2f);assertEquals(0,Color.alpha(ring.getPixel(32,0)));val v=LayoutInflater.from(context).inflate(R.layout.widget_bento_deck,null);assertEquals(58f,v.findViewById<View>(R.id.hub_accessory_single_ring).layoutParams.width/context.resources.displayMetrics.density,0.5f)
}

    @Test fun tankGaugeRendererReturnsRequestedBitmapDimensions() {
        val bitmap = WidgetTankGaugeRenderer.render(72, 48, 94f, 0xFF22D3EE.toInt(), 0xFF34465A.toInt(), density = 1f)
        assertEquals(72, bitmap.width)
        assertEquals(48, bitmap.height)
        assertEquals(Bitmap.Config.ARGB_8888, bitmap.config)
    }

    @Test fun bluetoothReaderReturnsPermissionDeniedStateWithoutSecurityException() {
        shadowOf(context.applicationContext as Application).denyPermissions(Manifest.permission.BLUETOOTH_CONNECT)
        val reader = BluetoothAccessoryReader(context)
        val snapshot = reader.readConnectedDevices()
        assertFalse(snapshot.permissionGranted)
        assertNull(snapshot.adapterEnabled)
        assertTrue(snapshot.accessories.isEmpty())
        var profileSnapshot: BluetoothAccessorySnapshot? = null
        reader.requestProfileProxySnapshot { profileSnapshot = it }
        assertFalse(profileSnapshot!!.permissionGranted)
        assertNull(profileSnapshot!!.adapterEnabled)
    }

    @Test fun bluetoothReaderDistinguishesDisabledAdapterFromEnabledAdapterWithNoDevices() {
        shadowOf(context.applicationContext as Application).grantPermissions(Manifest.permission.BLUETOOTH_CONNECT)
        val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
        val adapter = manager.adapter ?: error("Robolectric Bluetooth adapter unavailable")
        val adapterShadow = shadowOf(adapter)
        val reader = BluetoothAccessoryReader(context)
        adapterShadow.setEnabled(false)
        val disabled = reader.readConnectedDevices()
        assertEquals(false, disabled.adapterEnabled)
        assertTrue(disabled.accessories.isEmpty())
        var profileSnapshot: BluetoothAccessorySnapshot? = null
        reader.requestProfileProxySnapshot { profileSnapshot = it }
        assertEquals(false, profileSnapshot?.adapterEnabled)
        adapterShadow.setEnabled(true)
        val enabled = reader.readConnectedDevices()
        assertEquals(true, enabled.adapterEnabled)
        assertTrue(enabled.accessories.isEmpty())
    }


    @Test fun bluetoothUnknownBatteryValuesNormalizeToConnectedWithoutPercent() {
        assertNull(normalizeBluetoothBatteryLevel(-1))
        assertNull(normalizeBluetoothBatteryLevel(101))
        assertEquals(0, normalizeBluetoothBatteryLevel(0))
        assertEquals(100, normalizeBluetoothBatteryLevel(100))
        val normalized = sortBluetoothAccessories(listOf(
            BluetoothAccessory("Unknown", "Audio", -1),
            BluetoothAccessory("Invalid", "Audio", 101)
        ))
        assertEquals(listOf(null, null), normalized.map { it.batteryPercent })
    }

    @Test fun smartSortingPlacesValidPercentagesAscendingBeforeUnknownValues() {
        val sorted = sortBluetoothAccessories(listOf(
            BluetoothAccessory("High", "Audio", 82),
            BluetoothAccessory("Unknown", "BLE", null),
            BluetoothAccessory("Low", "Audio", 18),
            BluetoothAccessory("Invalid", "BLE", 101),
            BluetoothAccessory("Empty", "Audio", 0)
        ))
        assertEquals(listOf(0, 18, 82, null, null), sorted.map { it.batteryPercent })
        assertEquals(listOf("Empty", "Low", "High", "Invalid", "Unknown"), sorted.map { it.name })
    }

    @Test fun duplicateLeAudioAndClassicProfilesMergeByAddressAndKeepKnownBattery() {
        val merged = deduplicateBluetoothAccessories(listOf(
            BluetoothAccessory("TWS Buds", "BLE", null, "HEADSET", "AA:BB:CC:DD:EE:10"),
            BluetoothAccessory("TWS Buds", "Audio", 64, "HEADSET", "aa:bb:cc:dd:ee:10")
        ))
        assertEquals(1, merged.size)
        assertEquals(64, merged.single().batteryPercent)
        assertEquals("AA:BB:CC:DD:EE:10", merged.single().address)

        val distinctPhysicalDevices = deduplicateBluetoothAccessories(listOf(
            BluetoothAccessory("Same Model", "Audio", 40, "HEADSET", "AA:BB:CC:DD:EE:11"),
            BluetoothAccessory("Same Model", "Audio", 80, "HEADSET", "AA:BB:CC:DD:EE:12")
        ))
        assertEquals(2, distinctPhysicalDevices.size)
    }

    @Test fun bluetoothSecurityExceptionIsPropagatedToPermissionFallback() {
        val error = runCatching { bluetoothApiCall<Int> { throw SecurityException("permission revoked") } }.exceptionOrNull()
        assertTrue(error is SecurityException)
        val denied = bluetoothPermissionDeniedSnapshot(123L)
        assertFalse(denied.permissionGranted)
        assertNull(denied.adapterEnabled)
        assertTrue(denied.accessories.isEmpty())
        assertEquals(123L, denied.updatedAtMillis)
    }

    @Test fun frameGeometryAlignsOuterStrokeAndDoubleRimToCardInsets() {
        val double = WidgetFrameRenderer.geometry(120, 90, 1f, WidgetFrameStyle.DOUBLE_RIM)
            ?: error("Double-rim geometry must exist")
        assertEquals(1.5f, double.strokeWidthPx, 0.001f)
        assertEquals(0.75f, double.outerInsetPx, 0.001f)
        assertEquals(19.25f, double.outerCornerRadiusPx, 0.001f)
        assertEquals(4.5f, double.innerInsetPx ?: -1f, 0.001f)
        assertEquals(15.5f, double.innerCornerRadiusPx ?: -1f, 0.001f)

        val gradient = WidgetFrameRenderer.geometry(120, 90, 1f, WidgetFrameStyle.GRADIENT_RIM)
            ?: error("Gradient-rim geometry must exist")
        assertEquals(0.875f, gradient.outerInsetPx, 0.001f)
        assertEquals(19.125f, gradient.outerCornerRadiusPx, 0.001f)

        val bitmap = WidgetFrameRenderer.render(
            120, 90, 1f, WidgetFrameStyle.DOUBLE_RIM, 0xFF22D3EE.toInt(), 0xFF60A5FA.toInt()
        ) ?: error("Double rim must render")
        assertEquals(120, bitmap.width)
        assertEquals(90, bitmap.height)
        assertEquals(Bitmap.Config.ARGB_8888, bitmap.config)
        assertTrue(bitmap.hasAlpha())
    }

    @Test fun companionMetricConfigurationIsExclusiveToTelemetryMatrix() {
        assertTrue(showsCompanionMetricsConfiguration(TelemetryMatrixWidgetProvider::class.java.name))
        assertFalse(showsCompanionMetricsConfiguration(TacticalHudWidgetProvider::class.java.name))
        assertFalse(showsCompanionMetricsConfiguration(PrecisionTelemetryWidgetProvider::class.java.name))
        assertFalse(showsCompanionMetricsConfiguration(BentoDeckWidgetProvider::class.java.name))
        assertTrue(showsBentoPreviewSimulation(BentoDeckWidgetProvider::class.java.name))
        assertFalse(showsBentoPreviewSimulation(TelemetryMatrixWidgetProvider::class.java.name))
        assertFalse(showsBentoPreviewSimulation(TacticalHudWidgetProvider::class.java.name))
        assertFalse(showsBentoPreviewSimulation(PrecisionTelemetryWidgetProvider::class.java.name))
    }

}
