package com.superdenot.powerguard.ui.widget

import android.appwidget.AppWidgetManager
import android.os.Bundle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetBluetoothAndResizeTest {
    @Test
    fun resizeScaleUsesLauncherBoundsAndClampsExtremes() {
        val options = Bundle().apply {
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 360)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 280)
        }
        val scale = WidgetResizeScale.from(options, 180, 140)
        assertEquals(1.35f, scale.horizontal, 0.001f)
        assertEquals(1.35f, scale.vertical, 0.001f)
        assertFalse(scale.compact)
    }

    @Test
    fun resizeScaleMarksShortHeightAsCompact() {
        val options = Bundle().apply {
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 280)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 90)
        }
        val scale = WidgetResizeScale.from(options, 280, 140)
        assertEquals(1f, scale.horizontal, 0.001f)
        assertTrue(scale.compact)
    }

    @Test
    fun resizeScaleHasDeterministicFallbackForMissingOptions() {
        val scale = WidgetResizeScale.from(Bundle(), 280, 140)
        assertEquals(1f, scale.horizontal, 0.001f)
        assertEquals(1f, scale.vertical, 0.001f)
        assertFalse(scale.compact)
    }

    @Test
    fun bluetoothSnapshotDoesNotInventAccessoryBatteryPercent() {
        val accessory = BluetoothAccessory("Wireless Earbuds", "Audio")
        assertEquals("Wireless Earbuds", accessory.name)
        assertEquals("Audio", accessory.profile)
        assertEquals(null, accessory.batteryPercent)
    }

    @Test
    fun bluetoothSnapshotDefaultsToNoConnectedAccessories() {
        val snapshot = BluetoothAccessorySnapshot()
        assertTrue(snapshot.accessories.isEmpty())
        assertEquals(0L, snapshot.updatedAtMillis)
    }
}
