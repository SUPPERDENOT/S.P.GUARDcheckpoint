package com.superdenot.powerguard.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.util.Log
import com.superdenot.powerguard.domain.engine.BatteryMonitorEngine
import com.superdenot.powerguard.ui.widget.WidgetRefreshDispatcher
import com.superdenot.powerguard.ui.widget.WidgetSnapshotStore
import com.superdenot.powerguard.ui.widget.WidgetTelemetryObserver
import com.superdenot.powerguard.ui.widget.WidgetTelemetrySnapshot
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** One-shot charger-transition refresh; never starts monitoring or schedules follow-up work. */
class WidgetPowerEventReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_POWER_CONNECTED &&
            intent.action != Intent.ACTION_POWER_DISCONNECTED
        ) return
        val app = context.applicationContext
        if (!WidgetRefreshDispatcher.hasPinnedWidgets(app)) return

        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                // Capture the monotonic sample boundary immediately before the Android sensor/property read.
                // This lets the store distinguish this post-transition measurement from an in-flight stale sample.
                val sampleElapsedRealtime = SystemClock.elapsedRealtime()
                val state = BatteryMonitorEngine(app).readCurrentState(includeProtocolDetection = false)
                val store = WidgetSnapshotStore(app)
                val soh = store.readSnapshot().telemetry.sohPercent
                val (averageDischargeCurrentMa, averageDischargeCurrentUpdatedAtMillis) =
                    com.superdenot.powerguard.ui.widget.WidgetStandbyEtaReader.read(app)
                store.updateTelemetry(
                    WidgetTelemetrySnapshot.from(state, soh, averageDischargeCurrentMa, averageDischargeCurrentUpdatedAtMillis),
                    forceImmediate = true,
                    sampleElapsedRealtime = sampleElapsedRealtime
                )
                WidgetTelemetryObserver.ensureStarted(app)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                Log.w("PowerGuard", "Widget refresh on charger transition failed", error)
                WidgetRefreshDispatcher.requestRefresh(app, isCharging = false, forceImmediate = true)
            } finally {
                pending.finish()
            }
        }
    }
}
