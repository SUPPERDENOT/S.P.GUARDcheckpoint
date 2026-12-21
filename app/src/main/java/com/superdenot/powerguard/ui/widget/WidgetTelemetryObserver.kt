package com.superdenot.powerguard.ui.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import com.superdenot.powerguard.data.repository.BatteryRepository
import com.superdenot.powerguard.domain.model.BatteryChargeStatus
import com.superdenot.powerguard.domain.model.LiveBatteryState
import com.superdenot.powerguard.service.BatteryMonitorService
import androidx.core.content.ContextCompat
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
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.sample
import kotlinx.coroutines.launch

internal data class WidgetTelemetryEvent(val state: LiveBatteryState, val forceImmediate: Boolean, val sampleElapsedRealtime: Long = 0L)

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
internal fun Flow<Pair<LiveBatteryState, Long>>.widgetTelemetryEvents(sampleIntervalMs: Long = 2_500L): Flow<WidgetTelemetryEvent> {
    require(sampleIntervalMs > 0L)
    val source = this
    return distinctUntilChangedBy { it.first.isCharging }.flatMapLatest { transition ->
        if (!transition.first.isCharging) {
            flowOf(WidgetTelemetryEvent(transition.first, false, transition.second))
        } else merge(
            flowOf(WidgetTelemetryEvent(transition.first, false, transition.second)),
            source.filter { it.first.isCharging }.sample(sampleIntervalMs)
                .map { (state, sampleAt) -> WidgetTelemetryEvent(state, false, sampleAt) }
        )
    }
}

@JvmName("widgetTelemetryEventsFromState")
@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
internal fun Flow<LiveBatteryState>.widgetTelemetryEvents(sampleIntervalMs: Long = 2_500L): Flow<WidgetTelemetryEvent> =
    map { it to 0L }.widgetTelemetryEvents(sampleIntervalMs)

/** Reads only Android's sticky battery broadcast when the monitoring service is not sampling. */
private fun LiveBatteryState.withCurrentBatteryStatus(context: Context): LiveBatteryState {
    val sticky = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        ?: return copy(isCharging = false)
    val rawStatus = sticky.getIntExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_UNKNOWN)
    val rawLevel = sticky.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
    val scale = sticky.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
    val levelAvailable = rawLevel >= 0 && scale > 0
    val status = when (rawStatus) {
        BatteryManager.BATTERY_STATUS_CHARGING -> BatteryChargeStatus.CHARGING
        BatteryManager.BATTERY_STATUS_DISCHARGING -> BatteryChargeStatus.DISCHARGING
        BatteryManager.BATTERY_STATUS_FULL -> BatteryChargeStatus.FULL
        BatteryManager.BATTERY_STATUS_NOT_CHARGING -> BatteryChargeStatus.NOT_CHARGING
        else -> BatteryChargeStatus.UNKNOWN
    }
    return copy(
        level = if (levelAvailable) (rawLevel * 100) / scale else level,
        isLevelAvailable = levelAvailable || isLevelAvailable,
        // Keep service/benchmark activity semantics separate from the Android battery status.
        isCharging = false,
        batteryChargeStatus = status,
        isPowerConnected = if (sticky.hasExtra(BatteryManager.EXTRA_PLUGGED)) {
            sticky.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0
        } else isPowerConnected,
        isChargeSourceAvailable = sticky.hasExtra(BatteryManager.EXTRA_PLUGGED),
        isChargingStatusAvailable = rawStatus in BatteryManager.BATTERY_STATUS_CHARGING..BatteryManager.BATTERY_STATUS_FULL,
        chargingEtaMinutes = null,
        isChargingEtaTracking = false,
        osChargingEtaMillis = null
    )
}

/** Passive process observer. It never starts a service, reads sensors, or schedules work. */
@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
internal object WidgetTelemetryObserver {
    private const val SAMPLE_INTERVAL_MS = 2_500L
    private val lock = Any()
    private var job: Job? = null
    private var scope: CoroutineScope? = null
    private var batteryStatusReceiver: BroadcastReceiver? = null

    fun ensureStarted(context: Context) {
        val app = context.applicationContext
        if (!WidgetRefreshDispatcher.hasPinnedWidgets(app)) return
        synchronized(lock) {
            if (job?.isActive == true) {
                if (batteryStatusReceiver == null) registerBatteryStatusReceiver(app)
                return
            }
            registerBatteryStatusReceiver(app)
            val owner = CoroutineScope(SupervisorJob() + Dispatchers.Default)
            scope = owner
            job = owner.launch {
                val store = WidgetSnapshotStore(app)
                combine(
                    BatteryMonitorService.liveState,
                    BatteryMonitorService.isRunningFlow,
                    BatteryMonitorService.lastSensorUpdateElapsedRealtime
                ) { state, running, lastSampleAt ->
                    (if (running) state else state.withCurrentBatteryStatus(app)) to
                        if (running) lastSampleAt else 0L
                }.widgetTelemetryEvents(SAMPLE_INTERVAL_MS).collect { event ->
                    if (!WidgetRefreshDispatcher.hasPinnedWidgets(app)) {
                        stopIfNoWidgets(app)
                        return@collect
                    }
                    val soh = store.readSnapshot().telemetry.sohPercent
                    val (averageDischargeCurrentMa, averageDischargeCurrentUpdatedAtMillis) =
                        if (event.state.batteryChargeStatus == BatteryChargeStatus.DISCHARGING) WidgetStandbyEtaReader.read(app) else (null to null)
                    store.updateTelemetry(
                        WidgetTelemetrySnapshot.from(event.state, soh, averageDischargeCurrentMa, averageDischargeCurrentUpdatedAtMillis),
                        forceImmediate = event.forceImmediate,
                        sampleElapsedRealtime = event.sampleElapsedRealtime
                    )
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
                WidgetSnapshotStore(app).updateBatteryStatus(
                    level,
                    status,
                    rawStatus in BatteryManager.BATTERY_STATUS_CHARGING..BatteryManager.BATTERY_STATUS_FULL,
                    isPowerConnected = if (intent.hasExtra(BatteryManager.EXTRA_PLUGGED)) {
                        intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0
                    } else null
                )
            }
        }
        val registration = runCatching {
            ContextCompat.registerReceiver(
                app,
                receiver,
                IntentFilter(Intent.ACTION_BATTERY_CHANGED),
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
        }
        if (registration.isFailure) return
        batteryStatusReceiver = receiver
    }

    fun stopIfNoWidgets(context: Context) {
        if (WidgetRefreshDispatcher.hasPinnedWidgets(context)) return
        synchronized(lock) {
            job?.cancel()
            job = null
            batteryStatusReceiver?.let { receiver -> runCatching { context.applicationContext.unregisterReceiver(receiver) } }
            batteryStatusReceiver = null
            scope?.cancel()
            scope = null
        }
    }
}
