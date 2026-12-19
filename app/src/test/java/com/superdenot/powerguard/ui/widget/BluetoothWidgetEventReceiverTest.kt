package com.superdenot.powerguard.ui.widget

import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothHeadset
import android.bluetooth.BluetoothProfile
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.superdenot.powerguard.PowerGuardTestApplication
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = PowerGuardTestApplication::class, manifest = Config.NONE)
class BluetoothWidgetEventReceiverTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()

    @Test
    fun aclDisconnectImmediatelyRemovesOnlyTheMatchingAccessorySnapshot() {
        val store = BluetoothAccessorySnapshotStore(context)
        store.write(
            BluetoothAccessorySnapshot(
                accessories = listOf(
                    BluetoothAccessory("TWS A", "Audio", 100, "HEADSET", "AA:BB:CC:DD:EE:01"),
                    BluetoothAccessory("TWS B", "Headset", 80, "HEADSET", "AA:BB:CC:DD:EE:02")
                ),
                updatedAtMillis = 1L,
                permissionGranted = true
            )
        )
        assertTrue(BluetoothWidgetEventReceiver.isDisconnectEvent(BluetoothDevice.ACTION_ACL_DISCONNECTED, -1, -1, -1))
        BluetoothWidgetEventReceiver.removeDisconnectedDeviceSnapshot(context, "AA:BB:CC:DD:EE:01")
        assertEquals(listOf("AA:BB:CC:DD:EE:02"), store.read().accessories.mapNotNull { it.address })
    }

    @Test
    fun profileStateDisconnectedImmediatelyRemovesTheAccessorySnapshot() {
        val store = BluetoothAccessorySnapshotStore(context)
        store.write(
            BluetoothAccessorySnapshot(
                accessories = listOf(BluetoothAccessory("TWS", "Audio", 100, "HEADSET", "AA:BB:CC:DD:EE:03")),
                updatedAtMillis = 1L,
                permissionGranted = true
            )
        )
        assertTrue(BluetoothWidgetEventReceiver.isDisconnectEvent(
            BluetoothHeadset.ACTION_CONNECTION_STATE_CHANGED,
            BluetoothProfile.STATE_DISCONNECTED,
            -1,
            -1
        ))
        BluetoothWidgetEventReceiver.removeDisconnectedDeviceSnapshot(context, "AA:BB:CC:DD:EE:03")
        assertTrue(store.read().accessories.isEmpty())
    }

    @Test
    fun disconnectingProfileStateIsTreatedAsDisconnectAndAddressIsBlockedForEightSeconds() {
        val address = "AA:BB:CC:DD:EE:04"
        val now = 10_000L
        val store = BluetoothAccessorySnapshotStore(context)
        assertTrue(BluetoothWidgetEventReceiver.isDisconnectEvent(
            BluetoothHeadset.ACTION_CONNECTION_STATE_CHANGED,
            BluetoothProfile.STATE_DISCONNECTING,
            -1,
            -1
        ))
        store.markRecentlyDisconnected(address, now)
        store.write(BluetoothAccessorySnapshot(
            accessories = listOf(BluetoothAccessory("TWS", "Audio", 100, "HEADSET", address)),
            updatedAtMillis = now,
            permissionGranted = true
        ), now)
        assertTrue(store.isRecentlyDisconnected(address, now + 7_999L))
        assertTrue(store.read(now + 7_999L).accessories.isEmpty())
        assertFalse(store.isRecentlyDisconnected(address, now + BluetoothAccessorySnapshotStore.RECENT_DISCONNECT_TTL_MS))
        store.write(BluetoothAccessorySnapshot(
            accessories = listOf(BluetoothAccessory("TWS", "Audio", 100, "HEADSET", address)),
            updatedAtMillis = now + BluetoothAccessorySnapshotStore.RECENT_DISCONNECT_TTL_MS,
            permissionGranted = true
        ), now + BluetoothAccessorySnapshotStore.RECENT_DISCONNECT_TTL_MS)
        assertEquals(listOf(address), store.read(now + BluetoothAccessorySnapshotStore.RECENT_DISCONNECT_TTL_MS).accessories.mapNotNull { it.address })
    }

    @Test
    fun disconnectHelperMarksAddressAndReconnectClearsTheTemporaryBlock() {
        val address = "AA:BB:CC:DD:EE:05"
        val store = BluetoothAccessorySnapshotStore(context)
        BluetoothWidgetEventReceiver.removeDisconnectedDeviceSnapshot(context, address)
        assertTrue(store.isRecentlyDisconnected(address))
        assertTrue(BluetoothWidgetEventReceiver.isConnectEvent(
            BluetoothDevice.ACTION_ACL_CONNECTED, -1, -1, -1
        ))
        BluetoothWidgetEventReceiver.clearRecentlyDisconnectedAddress(context, address)
        assertFalse(store.isRecentlyDisconnected(address))
    }

    @Test
    fun connectedProfileEventsAreNotClassifiedAsDisconnects() {
        assertFalse(BluetoothWidgetEventReceiver.isDisconnectEvent(
            BluetoothHeadset.ACTION_CONNECTION_STATE_CHANGED,
            BluetoothProfile.STATE_CONNECTED,
            -1,
            -1
        ))
    }
}
