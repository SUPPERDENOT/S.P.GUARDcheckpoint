package com.superdenot.powerguard.ui.widget

import android.Manifest
import android.app.Application
import android.content.Context
import android.view.View
import android.widget.FrameLayout
import androidx.test.core.app.ApplicationProvider
import com.superdenot.powerguard.PowerGuardTestApplication
import com.superdenot.powerguard.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = PowerGuardTestApplication::class, manifest = Config.NONE)
class BentoDeckWidgetProviderTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()

    @Test
    fun refreshAndGearTargetsMatchCompactTwentyFourByThirtySixDpContract() {
        assertEquals(24, BentoDeckWidgetProvider.ACTION_TOUCH_WIDTH_DP)
        assertEquals(36, BentoDeckWidgetProvider.ACTION_TOUCH_HEIGHT_DP)
    }

    @Test
    fun bluetoothDisabledMessageIsCompleteAndEmptyStateAllowsTwoLines() {
        val message = BentoDeckWidgetProvider.BLUETOOTH_DISABLED_MESSAGE
        assertEquals(
            listOf("Bluetooth sedang mati.", "Nyalakan untuk lihat aksesori."),
            message.split('\n')
        )
        assertTrue(message.contains('\n'))
        assertFalse(message.contains("\\n"))
        val parser = context.resources.getLayout(R.layout.widget_bento_deck)
        var maxLines = -1
        while (parser.eventType != org.xmlpull.v1.XmlPullParser.END_DOCUMENT) {
            if (parser.eventType == org.xmlpull.v1.XmlPullParser.START_TAG &&
                parser.getAttributeResourceValue("http://schemas.android.com/apk/res/android", "id", 0) == R.id.hub_empty_state
            ) {
                maxLines = parser.getAttributeIntValue("http://schemas.android.com/apk/res/android", "maxLines", -1)
                break
            }
            parser.next()
        }
        parser.close()
        assertEquals(2, maxLines)
    }

    @Test
    fun twoDeviceModeHidesSecondDividerAndThreeDeviceModeKeepsBoth() {
        assertEquals(View.VISIBLE to View.GONE, BentoDeckWidgetProvider.dividerVisibility(2))
        assertEquals(View.VISIBLE to View.VISIBLE, BentoDeckWidgetProvider.dividerVisibility(3))
        assertEquals(View.GONE to View.GONE, BentoDeckWidgetProvider.dividerVisibility(1))
    }
    @Test
    fun singleConnectedAccessoryWithoutBatteryHidesCenteredPercentPlaceholder() {
        shadowOf(context.applicationContext as Application)
            .grantPermissions(Manifest.permission.BLUETOOTH_CONNECT)
        BluetoothAccessorySnapshotStore(context).write(
            BluetoothAccessorySnapshot(
                accessories = listOf(
                    BluetoothAccessory(
                        name = "HK Onyx Studio 5",
                        profile = "Audio",
                        batteryPercent = null
                    )
                ),
                updatedAtMillis = System.currentTimeMillis(),
                permissionGranted = true,
                adapterEnabled = true
            )
        )
        val snapshot = StoredWidgetSnapshot(
            telemetry = WidgetTelemetrySnapshot(),
            benchmark = WidgetBenchmarkSnapshot(),
            palette = WidgetPalette.fallback()
        )
        val view = BentoDeckWidgetProvider().createRemoteViews(context, snapshot)
            .apply(context, FrameLayout(context))

        assertEquals(View.VISIBLE, view.findViewById<View>(R.id.hub_accessory_single).visibility)
        assertEquals(View.VISIBLE, view.findViewById<View>(R.id.hub_accessory_single_ring).visibility)
        assertEquals(View.VISIBLE, view.findViewById<View>(R.id.hub_accessory_single_bluetooth_icon).visibility)
        assertEquals(View.GONE, view.findViewById<View>(R.id.hub_accessory_single_percent).visibility)
    }

}
