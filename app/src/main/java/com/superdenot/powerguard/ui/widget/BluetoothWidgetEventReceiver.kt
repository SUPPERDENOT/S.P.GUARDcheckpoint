package com.superdenot.powerguard.ui.widget

import android.annotation.SuppressLint
import android.bluetooth.BluetoothA2dp
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothHeadset
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build

/** Handles explicit refresh and system Bluetooth connection/battery events only. */
class BluetoothWidgetEventReceiver : BroadcastReceiver() {
    @SuppressLint("MissingPermission")
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        val action = intent.action
        if (action == ACTION_PAGE) {
            val id = intent.getIntExtra(android.appwidget.AppWidgetManager.EXTRA_APPWIDGET_ID, android.appwidget.AppWidgetManager.INVALID_APPWIDGET_ID)
            val prefs = context.getSharedPreferences("spg_widget_bento_pages", Context.MODE_PRIVATE)
            prefs.edit().putInt("page_$id", prefs.getInt("page_$id", 0) + 1).apply()
            WidgetRefreshDispatcher.refreshAll(context)
            pending.finish()
            return
        }
        val device = if (Build.VERSION.SDK_INT >= 33) {
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
        }
        val address = runCatching { device?.address }.getOrNull()
        val profileState = intent.getIntExtra(BluetoothProfile.EXTRA_STATE, UNKNOWN_STATE)
        val adapterState = intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, UNKNOWN_STATE)
        val connectionState = intent.getIntExtra(BluetoothAdapter.EXTRA_CONNECTION_STATE, UNKNOWN_STATE)

        if (isDisconnectEvent(action, profileState, adapterState, connectionState)) {
            if (action == BluetoothAdapter.ACTION_STATE_CHANGED && adapterState == BluetoothAdapter.STATE_OFF) {
                clearAllAccessories(context)
            } else {
                removeDisconnectedDeviceSnapshot(context, address)
                WidgetRefreshDispatcher.refreshAll(context)
            }
            pending.finish()
            return
        }

        if (action == ACTION_BATTERY_LEVEL_CHANGED) {
            val level = intent.getIntExtra(EXTRA_BATTERY_LEVEL, -1)
            if (address != null && level in 0..100) BluetoothBatteryLevelCache.write(context, address, level)
        }

        if (isConnectEvent(action, profileState, adapterState, connectionState)) {
            if (!address.isNullOrBlank()) clearRecentlyDisconnectedAddress(context, address)
            BluetoothWidgetSync.refreshBurst(context) { pending.finish() }
        } else {
            BluetoothWidgetSync.refresh(context) { pending.finish() }
        }
    }

    companion object {
        const val ACTION_REFRESH = "com.superdenot.powerguard.widget.action.REFRESH_BLUETOOTH"
        const val ACTION_PAGE = "com.superdenot.powerguard.widget.action.PAGE_BLUETOOTH"
        const val ACTION_BATTERY_LEVEL_CHANGED = "android.bluetooth.device.action.BATTERY_LEVEL_CHANGED"
        const val EXTRA_BATTERY_LEVEL = "android.bluetooth.device.extra.BATTERY_LEVEL"
        private const val UNKNOWN_STATE = -1

        internal fun isDisconnectEvent(action: String?, profileState: Int, adapterState: Int, connectionState: Int): Boolean = when {
            action == BluetoothDevice.ACTION_ACL_DISCONNECTED -> true
            action == BluetoothHeadset.ACTION_CONNECTION_STATE_CHANGED ||
                action == BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED -> profileState == BluetoothProfile.STATE_DISCONNECTING || profileState == BluetoothProfile.STATE_DISCONNECTED
            action == BluetoothAdapter.ACTION_CONNECTION_STATE_CHANGED -> connectionState == BluetoothProfile.STATE_DISCONNECTING || connectionState == BluetoothProfile.STATE_DISCONNECTED
            action == BluetoothAdapter.ACTION_STATE_CHANGED -> adapterState == BluetoothAdapter.STATE_OFF
            else -> false
        }

        internal fun isConnectEvent(action: String?, profileState: Int, adapterState: Int, connectionState: Int): Boolean = when {
            action == BluetoothDevice.ACTION_ACL_CONNECTED -> true
            action == BluetoothHeadset.ACTION_CONNECTION_STATE_CHANGED ||
                action == BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED -> profileState == BluetoothProfile.STATE_CONNECTED
            action == BluetoothAdapter.ACTION_CONNECTION_STATE_CHANGED -> connectionState == BluetoothProfile.STATE_CONNECTED
            action == BluetoothAdapter.ACTION_STATE_CHANGED -> adapterState == BluetoothAdapter.STATE_ON
            else -> false
        }

        internal fun removeDisconnectedDeviceSnapshot(context: Context, address: String?) {
            if (!address.isNullOrBlank()) {
                val store = BluetoothAccessorySnapshotStore(context)
                store.markRecentlyDisconnected(address)
                store.removeDevice(address)
            }
        }

        internal fun clearRecentlyDisconnectedAddress(context: Context, address: String?) {
            if (!address.isNullOrBlank()) BluetoothAccessorySnapshotStore(context).clearRecentlyDisconnected(address)
        }

        internal fun clearAllAccessories(context: Context) {
            BluetoothAccessorySnapshotStore(context).clear()
            WidgetRefreshDispatcher.refreshAll(context)
        }
    }
}
