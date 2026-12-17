package com.superdenot.powerguard.ui.widget

import android.Manifest
import android.app.Application
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.superdenot.powerguard.PowerGuardTestApplication
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLog

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = PowerGuardTestApplication::class, manifest = Config.NONE)
class WidgetDiagnosticsTest {
    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    @Test
    fun unknownProviderIsLoggedAndDoesNotDispatchWidgetRefresh() {
        val before = WidgetSnapshotStore(context).readSnapshot().updatedAtMillis
        val unknown = ComponentName(context, "${context.packageName}.ui.widget.UnknownWidgetProvider")

        WidgetRefreshDispatcher.requestWidgetRefresh(context, unknown, 91_001)

        val after = WidgetSnapshotStore(context).readSnapshot().updatedAtMillis
        assertEquals(before, after)
        assertTrue(
            ShadowLog.getLogsForTag(WIDGET_DIAGNOSTICS_TAG).any {
                it.msg.contains("event=unknown_provider") &&
                    it.msg.contains("appWidgetId=91001")
            }
        )
    }

    @Test
    fun unpinnedWidgetIsLoggedAndDoesNotDispatchWidgetRefresh() {
        val before = WidgetSnapshotStore(context).readSnapshot().updatedAtMillis
        val component = ComponentName(context, PrecisionTelemetryWidgetProvider::class.java)

        WidgetRefreshDispatcher.requestWidgetRefresh(context, component, 91_002)

        val after = WidgetSnapshotStore(context).readSnapshot().updatedAtMillis
        assertEquals(before, after)
        assertTrue(
            ShadowLog.getLogsForTag(WIDGET_DIAGNOSTICS_TAG).any {
                it.msg.contains("event=widget_not_pinned") &&
                    it.msg.contains("appWidgetId=91002")
            }
        )
    }

    @Test
    fun unexpectedBluetoothApiFailureIsLoggedAsTypeAndConvertedToUnavailable() {
        val result = bluetoothApiCall<Int> { throw IllegalStateException("test-only failure") }

        assertNull(result)
        assertEquals("IllegalStateException", widgetDiagnosticExceptionType(IllegalStateException()))
        assertTrue(
            ShadowLog.getLogsForTag(WIDGET_DIAGNOSTICS_TAG).any {
                it.msg.contains("event=bluetooth_api_call_failed") &&
                    it.msg.contains("exceptionType=IllegalStateException")
            }
        )
    }

    @Test
    fun bluetoothPermissionDeniedReadAndProfileProxyReturnUnavailableWithoutThrowing() {
        shadowOf(context.applicationContext as Application)
            .denyPermissions(Manifest.permission.BLUETOOTH_CONNECT)

        val reader = BluetoothAccessoryReader(context)
        val snapshot = reader.readConnectedDevices()
        assertFalse(snapshot.permissionGranted)
        assertNull(snapshot.adapterEnabled)

        var callbackSnapshot: BluetoothAccessorySnapshot? = null
        reader.requestProfileProxySnapshot { callbackSnapshot = it }
        assertNotNull(callbackSnapshot)
        assertFalse(requireNotNull(callbackSnapshot).permissionGranted)
    }

    @Test
    fun bluetoothDiagnosticSummaryContainsCountsButNeverAccessoryIdentity() {
        val snapshot = BluetoothAccessorySnapshot(
            accessories = listOf(
                BluetoothAccessory("Private TWS Name", "Audio", 74, "HEADSET", "AA:BB:CC:DD:EE:FF"),
                BluetoothAccessory("Private Speaker Name", "Audio", null, "SPEAKER", "11:22:33:44:55:66")
            ),
            updatedAtMillis = 1L,
            permissionGranted = true,
            adapterEnabled = true
        )

        val summary = bluetoothSnapshotDiagnosticSummary(snapshot)

        assertTrue(summary.contains("totalDevices=2"))
        assertTrue(summary.contains("batteryLevelAvailable=1"))
        assertTrue(summary.contains("batteryLevelUnavailable=1"))
        assertFalse(summary.contains("Private TWS Name"))
        assertFalse(summary.contains("Private Speaker Name"))
        assertFalse(summary.contains("AA:BB:CC:DD:EE:FF"))
        assertFalse(summary.contains("11:22:33:44:55:66"))
    }
}
