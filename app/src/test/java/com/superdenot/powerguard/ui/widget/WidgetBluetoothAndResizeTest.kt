package com.superdenot.powerguard.ui.widget

import android.appwidget.AppWidgetManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.BluetoothDevice
import android.content.Context
import android.graphics.Bitmap
import android.os.Bundle
import androidx.test.core.app.ApplicationProvider
import com.superdenot.powerguard.PowerGuardTestApplication
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = PowerGuardTestApplication::class, manifest = Config.NONE)
class WidgetBluetoothAndResizeTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()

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
        assertEquals(before.updatedAtMillis, restoredSnapshot.updatedAtMillis)
    }

    @Test fun onlyGattProfileRequestsBleBatteryFallback() {
        assertTrue(shouldAttemptGattBatteryRead(BluetoothProfile.GATT))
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

    @Test fun tankGaugeRendererReturnsRequestedBitmapDimensions() {
        val bitmap = WidgetTankGaugeRenderer.render(72, 48, 94f, 0xFF22D3EE.toInt(), 0xFF34465A.toInt(), density = 1f)
        assertEquals(72, bitmap.width)
        assertEquals(48, bitmap.height)
        assertEquals(Bitmap.Config.ARGB_8888, bitmap.config)
    }
}
