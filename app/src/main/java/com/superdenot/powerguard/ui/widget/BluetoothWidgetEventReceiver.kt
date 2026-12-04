package com.superdenot.powerguard.ui.widget

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build

/** Handles explicit refresh and system Bluetooth connection/battery events only. */
class BluetoothWidgetEventReceiver : BroadcastReceiver() {
    @SuppressLint("MissingPermission")
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        if (intent.action == ACTION_BATTERY_LEVEL_CHANGED) {
            val device = if (Build.VERSION.SDK_INT >= 33) {
                intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
            }
            val level = intent.getIntExtra(EXTRA_BATTERY_LEVEL, -1)
            val address = runCatching { device?.address }.getOrNull()
            if (address != null && level in 0..100) BluetoothBatteryLevelCache.write(context, address, level)
        }
        BluetoothWidgetSync.refresh(context) { pending.finish() }
    }

    companion object {
        const val ACTION_REFRESH = "com.superdenot.powerguard.widget.action.REFRESH_BLUETOOTH"
        const val ACTION_BATTERY_LEVEL_CHANGED = "android.bluetooth.device.action.BATTERY_LEVEL_CHANGED"
        const val EXTRA_BATTERY_LEVEL = "android.bluetooth.device.extra.BATTERY_LEVEL"
    }
}
