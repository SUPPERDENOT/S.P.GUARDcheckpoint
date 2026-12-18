package com.superdenot.powerguard.ui.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.SystemClock
import android.util.Log
import com.superdenot.powerguard.data.repository.BatteryCurrentScaleSettings
import com.superdenot.powerguard.domain.engine.BatteryMonitorEngine
import com.superdenot.powerguard.service.BatteryMonitorService
import com.superdenot.powerguard.data.repository.BatteryRepository
import com.superdenot.powerguard.domain.model.BatteryChargeStatus
import com.superdenot.powerguard.domain.model.LiveBatteryState
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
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

internal object WidgetStandbyEtaReader {
    @Volatile private var repository: BatteryRepository? = null

    private fun repository(context: Context): BatteryRepository = repository ?: synchronized(this) {
        repository ?: BatteryRepository(context.applicationContext).also { repository = it }
    }

    suspend fun read(context: Context): Pair<Double?, Long?> {
        val stored = try {
            repository(context).getStandbyAuditStoredState()
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            return null to null
        }
        val timestamp = stored.lastWindowTimestampMs
        val lastWindow = stored.summary.lastWindow
        if (lastWindow == null || timestamp == null) return null to 0L
        val current = lastWindow.averageCurrentMa?.takeIf { it.isFinite() && it > 50.0 }
        return current to timestamp
    }
}

/** Samples the existing StateFlow while charging and emits one terminal snapshot on disconnect. */
@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
internal fun Flow<LiveBatteryState>.widgetTelemetryEvents(sampleIntervalMs: Long = 2_500L): Flow<WidgetTelemetryEvent> {
    require(sampleIntervalMs > 0L)
    val source = this
    return distinctUntilChangedBy { it.isCharging }.flatMapLatest { transition ->
        if (!transition.isCharging) flowOf(WidgetTelemetryEvent(transition, forceImmediate = false))
        else merge(
            flowOf(WidgetTelemetryEvent(transition, forceImmediate = false)),
            source.filter { it.isCharging }.sample(sampleIntervalMs)
                .map { WidgetTelemetryEvent(it, forceImmediate = false) }
        )
    }
}

/** Event-driven widget observer. It never starts a service or schedules periodic sensor polling. */
internal fun shouldReadWidgetSensorsWhenServiceIsStale(
    serviceRunning: Boolean,
    lastSensorUpdateElapsedMs: Long,
    nowElapsedMs: Long,
    freshnessWindowMs: Long = 15_000L
): Boolean = !serviceRunning || lastSensorUpdateElapsedMs <= 0L ||
    nowElapsedMs - lastSensorUpdateElapsedMs >= freshnessWindowMs

/**
 * Observes the service's existing StateFlow only while the service is running and has
 * published a sensor sample. Stale emissions are rejected; battery broadcasts retain
 * responsibility for one-shot fallback reads while monitoring is inactive.
 */
@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
internal fun widgetServiceTelemetryEvents(
    liveState: StateFlow<LiveBatteryState>,
    serviceRunning: StateFlow<Boolean>,
    lastSensorUpdateElapsedRealtime: StateFlow<Long>,
    sampleIntervalMs: Long = 2_500L,
    elapsedRealtime: () -> Long = { SystemClock.elapsedRealtime() }
): Flow<WidgetTelemetryEvent> =
    combine(serviceRunning, lastSensorUpdateElapsedRealtime) { running, sampleAt ->
        running && sampleAt > 0L
    }.distinctUntilChanged().flatMapLatest { serviceActive ->
        if (!serviceActive) emptyFlow()
        else liveState.widgetTelemetryEvents(sampleIntervalMs).filter {
            val now = elapsedRealtime()
            val running = serviceRunning.value
            val sampleAt = lastSensorUpdateElapsedRealtime.value
            val stale = shouldReadWidgetSensorsWhenServiceIsStale(running, sampleAt, now)
            if (stale) WidgetDiagnosticsBuffer.recordTelemetry("observer_stale_fallback", running, (now - sampleAt).coerceAtLeast(0L), true, "service_live_state_flow", staleSkip = true)
            !stale
        }
    }

internal object WidgetTelemetryObserver {
    private val lock = Any()
    private val observerScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var batteryStatusReceiver: BroadcastReceiver? = null
    private var serviceTelemetryJob: Job? = null

    fun ensureStarted(context: Context) {
        val app = context.applicationContext
        if (!WidgetRefreshDispatcher.hasPinnedWidgets(app)) return
        synchronized(lock) {
            // The service remains the sole active sensor sampler. This observer only collects
            // its existing StateFlow; ACTION_BATTERY_CHANGED supplies status and stale fallback.
            registerBatteryStatusReceiver(app)
            if (serviceTelemetryJob?.isActive != true) {
                serviceTelemetryJob = observerScope.launch {
                    val store = WidgetSnapshotStore(app)
                    widgetServiceTelemetryEvents(
                        liveState = BatteryMonitorService.liveState,
                        serviceRunning = BatteryMonitorService.isRunningFlow,
                        lastSensorUpdateElapsedRealtime = BatteryMonitorService.lastSensorUpdateElapsedRealtime
                    ).collect { event ->
                        val now = SystemClock.elapsedRealtime()
                        val serviceRunning = BatteryMonitorService.isRunningFlow.value
                        val sampleAt = BatteryMonitorService.lastSensorUpdateElapsedRealtime.value
                        val previous = store.readSnapshot().telemetry
                        store.updateTelemetry(
                            WidgetTelemetrySnapshot.from(
                                event.state,
                                previous.sohPercent,
                                previous.averageDischargeCurrentMa,
                                previous.averageDischargeCurrentUpdatedAtMillis
                            ),
                            forceImmediate = event.forceImmediate,
                            refreshSource = "service_live_state_flow"
                        )
                        WidgetDiagnosticsBuffer.recordTelemetry("observer_flow_emitted", serviceRunning, (now - sampleAt).coerceAtLeast(0L), shouldReadWidgetSensorsWhenServiceIsStale(serviceRunning, sampleAt, now), "service_live_state_flow", store.readSnapshot().updatedAtMillis)
                    }
                }
            }
        }
    }

    private fun registerBatteryStatusReceiver(app: Context) {
        if (batteryStatusReceiver != null) return
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                if (intent.action != Intent.ACTION_BATTERY_CHANGED) return
                val rawStatus = intent.getIntExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_UNKNOWN)
                val rawLevel = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
                val level = if (rawLevel >= 0 && scale > 0) (rawLevel * 100) / scale else null
                val status = when (rawStatus) {
                    BatteryManager.BATTERY_STATUS_CHARGING -> BatteryChargeStatus.CHARGING
                    BatteryManager.BATTERY_STATUS_DISCHARGING -> BatteryChargeStatus.DISCHARGING
                    BatteryManager.BATTERY_STATUS_FULL -> BatteryChargeStatus.FULL
                    BatteryManager.BATTERY_STATUS_NOT_CHARGING -> BatteryChargeStatus.NOT_CHARGING
                    else -> BatteryChargeStatus.UNKNOWN
                }
                val store = WidgetSnapshotStore(app)
                val nowElapsedMs = SystemClock.elapsedRealtime()
                val serviceSampleAt = BatteryMonitorService.lastSensorUpdateElapsedRealtime.value
                val serviceRunning = BatteryMonitorService.isRunningFlow.value
                val stalePredicate = shouldReadWidgetSensorsWhenServiceIsStale(serviceRunning, serviceSampleAt, nowElapsedMs)
                WidgetDiagnosticsBuffer.recordTelemetry("observer_battery_broadcast_received", serviceRunning, (nowElapsedMs - serviceSampleAt).coerceAtLeast(0L), stalePredicate, "battery_status_receiver", store.readSnapshot().updatedAtMillis)
                if (stalePredicate) {
                    WidgetDiagnosticsBuffer.recordTelemetry("observer_stale_fallback", serviceRunning, (nowElapsedMs - serviceSampleAt).coerceAtLeast(0L), true, "battery_status_receiver")
                    // The service owns active sampling. When it is stopped or in standby, use this
                    // OS battery event as a one-shot fallback; never start a service or poll.
                    val previous = store.readSnapshot().telemetry
                    val state = BatteryMonitorEngine(app) {
                        BatteryCurrentScaleSettings.read(app).multiplier
                    }.readCurrentState(includeProtocolDetection = false)
                    store.updateTelemetry(
                        WidgetTelemetrySnapshot.from(
                            state,
                            previous.sohPercent,
                            previous.averageDischargeCurrentMa,
                            previous.averageDischargeCurrentUpdatedAtMillis
                        ),
                        dispatchRefresh = false
                    )
                }
                store.updateBatteryStatus(
                    level,
                    status,
                    rawStatus in BatteryManager.BATTERY_STATUS_CHARGING..BatteryManager.BATTERY_STATUS_FULL,
                    isPowerConnected = if (intent.hasExtra(BatteryManager.EXTRA_PLUGGED)) {
                        intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0
                    } else null
                )
            }
        }
        widgetDiagnosticInfo(
            WIDGET_DIAGNOSTICS_TAG,
            "elapsedRealtime=${SystemClock.elapsedRealtime()} event=observer_receiver_register_started action=ACTION_BATTERY_CHANGED"
        )
        val registration = runCatching {
            ContextCompat.registerReceiver(
                app,
                receiver,
                IntentFilter(Intent.ACTION_BATTERY_CHANGED),
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
        }
        val registrationError = registration.exceptionOrNull()
        if (registrationError != null) {
            widgetDiagnosticWarn(
                WIDGET_DIAGNOSTICS_TAG,
                "elapsedRealtime=${SystemClock.elapsedRealtime()} event=observer_receiver_register_failed action=ACTION_BATTERY_CHANGED exceptionType=${widgetDiagnosticExceptionType(registrationError)}",
                registrationError
            )
            return
        }
        batteryStatusReceiver = receiver
        widgetDiagnosticInfo(
            WIDGET_DIAGNOSTICS_TAG,
            "elapsedRealtime=${SystemClock.elapsedRealtime()} event=observer_receiver_register_success action=ACTION_BATTERY_CHANGED"
        )
    }

    fun stopIfNoWidgets(context: Context) {
        if (WidgetRefreshDispatcher.hasPinnedWidgets(context)) return
        synchronized(lock) {
            serviceTelemetryJob?.cancel()
            serviceTelemetryJob = null
            batteryStatusReceiver?.let { receiver ->
                val unregistration = runCatching { context.applicationContext.unregisterReceiver(receiver) }
                val unregistrationError = unregistration.exceptionOrNull()
                if (unregistrationError == null) {
                    widgetDiagnosticInfo(
                        WIDGET_DIAGNOSTICS_TAG,
                        "elapsedRealtime=${SystemClock.elapsedRealtime()} event=observer_receiver_unregister_success action=ACTION_BATTERY_CHANGED"
                    )
                } else {
                    widgetDiagnosticWarn(
                        WIDGET_DIAGNOSTICS_TAG,
                        "elapsedRealtime=${SystemClock.elapsedRealtime()} event=observer_receiver_unregister_failed action=ACTION_BATTERY_CHANGED exceptionType=${widgetDiagnosticExceptionType(unregistrationError)}",
                        unregistrationError
                    )
                }
            }
            batteryStatusReceiver = null
        }
    }
}
