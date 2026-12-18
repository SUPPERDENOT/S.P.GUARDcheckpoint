package com.superdenot.powerguard.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.util.Log
import com.superdenot.powerguard.domain.engine.BatteryMonitorEngine
import com.superdenot.powerguard.ui.widget.WIDGET_DIAGNOSTICS_TAG
import com.superdenot.powerguard.ui.widget.WidgetRefreshDispatcher
import com.superdenot.powerguard.ui.widget.WidgetSnapshotStore
import com.superdenot.powerguard.ui.widget.WidgetTelemetryObserver
import com.superdenot.powerguard.ui.widget.WidgetTelemetrySnapshot
import com.superdenot.powerguard.ui.widget.widgetDiagnosticExceptionType
import com.superdenot.powerguard.ui.widget.widgetDiagnosticInfo
import com.superdenot.powerguard.ui.widget.widgetDiagnosticWarn
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

internal data class WidgetPowerTransition(val isCharging: Boolean, val forceImmediate: Boolean = true)

internal fun widgetPowerTransitionForAction(action: String?): WidgetPowerTransition? = when (action) {
    Intent.ACTION_POWER_CONNECTED -> WidgetPowerTransition(isCharging = true)
    Intent.ACTION_POWER_DISCONNECTED -> WidgetPowerTransition(isCharging = false)
    else -> null
}

/** One-shot charger-transition refresh; never starts monitoring or schedules follow-up work. */
class WidgetPowerEventReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        widgetDiagnosticInfo(WIDGET_DIAGNOSTICS_TAG, "elapsedRealtime=${SystemClock.elapsedRealtime()} event=power_receiver_on_receive action=$action")
        val transition = widgetPowerTransitionForAction(action) ?: return
        val app = context.applicationContext
        if (!WidgetRefreshDispatcher.hasPinnedWidgets(app)) return

        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            var refreshSource = "power_event_receiver"
            try {
                val state = BatteryMonitorEngine(app).readCurrentState(includeProtocolDetection = false)
                val store = WidgetSnapshotStore(app)
                val soh = store.readSnapshot().telemetry.sohPercent
                val (averageDischargeCurrentMa, averageDischargeCurrentUpdatedAtMillis) =
                    com.superdenot.powerguard.ui.widget.WidgetStandbyEtaReader.read(app)
                store.updateTelemetry(
                    WidgetTelemetrySnapshot.from(state, soh, averageDischargeCurrentMa, averageDischargeCurrentUpdatedAtMillis),
                    forceImmediate = transition.forceImmediate,
                    refreshSource = "power_event_receiver"
                )
                WidgetTelemetryObserver.ensureStarted(app)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                refreshSource = "power_event_receiver_fallback"
                widgetDiagnosticWarn(
                    WIDGET_DIAGNOSTICS_TAG,
                    "elapsedRealtime=${SystemClock.elapsedRealtime()} event=power_receiver_refresh_failed action=$action refreshSource=$refreshSource exceptionType=${widgetDiagnosticExceptionType(error)}",
                    error
                )
                WidgetRefreshDispatcher.requestRefresh(app, isCharging = transition.isCharging, forceImmediate = transition.forceImmediate, source = refreshSource)
            } finally {
                widgetDiagnosticInfo(
                    WIDGET_DIAGNOSTICS_TAG,
                    "elapsedRealtime=${SystemClock.elapsedRealtime()} event=power_receiver_before_pending_finish action=$action refreshSource=$refreshSource"
                )
                pending.finish()
            }
        }
    }
}
