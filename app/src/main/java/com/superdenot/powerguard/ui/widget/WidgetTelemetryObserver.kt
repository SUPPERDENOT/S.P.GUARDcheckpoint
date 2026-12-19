package com.superdenot.powerguard.ui.widget

import android.content.Context
import com.superdenot.powerguard.domain.model.LiveBatteryState
import com.superdenot.powerguard.service.BatteryMonitorService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.sample
import kotlinx.coroutines.launch

internal data class WidgetTelemetryEvent(val state: LiveBatteryState, val forceImmediate: Boolean)

/** Samples only the existing StateFlow while charging; unplug cancels its sample timer. */
@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
internal fun Flow<LiveBatteryState>.widgetTelemetryEvents(
    sampleIntervalMs: Long = 2_500L
): Flow<WidgetTelemetryEvent> {
    require(sampleIntervalMs > 0L)
    val source = this
    var wasCharging = false
    return distinctUntilChangedBy { it.isCharging }.flatMapLatest { transition ->
        if (!transition.isCharging) {
            val shouldPersistUnplug = wasCharging
            wasCharging = false
            if (shouldPersistUnplug) {
                flowOf(WidgetTelemetryEvent(transition, forceImmediate = true))
            } else {
                emptyFlow()
            }
        } else {
            wasCharging = true
            merge(
                flowOf(WidgetTelemetryEvent(transition, forceImmediate = false)),
                source.filter { it.isCharging }
                    .sample(sampleIntervalMs)
                    .map { WidgetTelemetryEvent(it, forceImmediate = false) }
            )
        }
    }
}

/** Passive process observer. It never starts a service, reads sensors, or schedules work. */
internal object WidgetTelemetryObserver {
    private const val SAMPLE_INTERVAL_MS = 2_500L
    private val lock = Any()
    private var job: Job? = null
    private var scope: CoroutineScope? = null

    fun ensureStarted(context: Context) {
        val app = context.applicationContext
        if (!WidgetRefreshDispatcher.hasPinnedWidgets(app)) return
        synchronized(lock) {
            if (job?.isActive == true) return
            val owner = CoroutineScope(SupervisorJob() + Dispatchers.Default)
            scope = owner
            job = owner.launch {
                val store = WidgetSnapshotStore(app)
                combine(
                    BatteryMonitorService.liveState,
                    BatteryMonitorService.isRunningFlow,
                    BatteryMonitorService.lastSensorUpdateElapsedRealtime
                ) { state, running, lastSampleAt ->
                    if (running && lastSampleAt > 0L) state else state.copy(isCharging = false)
                }.widgetTelemetryEvents(SAMPLE_INTERVAL_MS).collect { event ->
                    if (!WidgetRefreshDispatcher.hasPinnedWidgets(app)) {
                        stopIfNoWidgets(app)
                        return@collect
                    }
                    val soh = store.readSnapshot().telemetry.sohPercent
                    store.updateTelemetry(
                        WidgetTelemetrySnapshot.from(event.state, soh),
                        forceImmediate = event.forceImmediate
                    )
                }
            }
        }
    }

    fun stopIfNoWidgets(context: Context) {
        if (WidgetRefreshDispatcher.hasPinnedWidgets(context)) return
        synchronized(lock) {
            job?.cancel()
            job = null
            scope?.cancel()
            scope = null
        }
    }
}
