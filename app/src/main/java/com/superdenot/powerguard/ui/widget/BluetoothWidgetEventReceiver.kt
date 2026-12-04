package com.superdenot.powerguard.ui.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Event-only accessory snapshot refresh; it never starts battery monitoring. */
class BluetoothWidgetEventReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        Thread {
            try {
                val snapshot = BluetoothAccessoryReader(context).readConnectedDevices()
                BluetoothAccessorySnapshotStore(context).write(snapshot)
                WidgetRefreshDispatcher.requestRefresh(
                    context,
                    WidgetSnapshotStore(context).readSnapshot().telemetry.isCharging,
                    forceImmediate = true
                )
            } finally {
                pending.finish()
            }
        }.start()
    }
}
