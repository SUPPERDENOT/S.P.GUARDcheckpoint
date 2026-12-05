package com.superdenot.powerguard.data.repository

import android.content.Context
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import com.superdenot.powerguard.data.local.AppDatabase
import com.superdenot.powerguard.data.local.entity.BatteryHealthEntity
import com.superdenot.powerguard.data.local.entity.BatterySampleEntity
import com.superdenot.powerguard.data.local.entity.ChargingSessionEntity
import com.superdenot.powerguard.data.local.entity.DailyRollupEntity
import com.superdenot.powerguard.domain.benchmark.AccessoryBenchmarkSample
import com.superdenot.powerguard.domain.benchmark.AccessoryBenchmarkSession
import com.superdenot.powerguard.domain.analytics.StandbyCheckpoint
import com.superdenot.powerguard.domain.analytics.StandbyDrainSummary
import com.superdenot.powerguard.domain.analytics.StandbyCompletedWindow
import com.superdenot.powerguard.domain.analytics.StandbyDrainPrecision
import com.superdenot.powerguard.domain.analytics.StandbyChargingSession
import com.superdenot.powerguard.domain.engine.AnomalyDetector
import com.superdenot.powerguard.domain.engine.BatteryHealthEstimator
import com.superdenot.powerguard.domain.engine.BatteryMonitorEngine
import com.superdenot.powerguard.domain.model.AppUsageSummary
import com.superdenot.powerguard.domain.model.BatteryCurrentScale
import com.superdenot.powerguard.domain.model.LiveBatteryState
import com.superdenot.powerguard.service.BatteryMonitorService
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.util.concurrent.TimeUnit


private val KEY_STANDBY_ANCHOR_TIMESTAMP = longPreferencesKey("standby_anchor_timestamp_ms")
private val KEY_STANDBY_ANCHOR_ELAPSED = longPreferencesKey("standby_anchor_elapsed_ms")
private val KEY_STANDBY_ANCHOR_BOOT_EPOCH = longPreferencesKey("standby_anchor_boot_epoch_ms")
private val KEY_STANDBY_ANCHOR_UPTIME = longPreferencesKey("standby_anchor_uptime_ms")
private val KEY_STANDBY_ANCHOR_LEVEL = intPreferencesKey("standby_anchor_level_percent")
private val KEY_STANDBY_ANCHOR_COUNTER = longPreferencesKey("standby_anchor_charge_counter_uah")
private val KEY_STANDBY_BEST_DRAIN = doublePreferencesKey("standby_best_drain_pct_per_hour")
private val KEY_STANDBY_WORST_DRAIN = doublePreferencesKey("standby_worst_drain_pct_per_hour")
private val KEY_STANDBY_WINDOW_COUNT = intPreferencesKey("standby_completed_window_count")
private val KEY_STANDBY_LAST_DRAIN = doublePreferencesKey("standby_last_drain_pct_per_hour")
private val KEY_STANDBY_LAST_CURRENT = doublePreferencesKey("standby_last_average_current_ma")
private val KEY_STANDBY_LAST_DURATION = longPreferencesKey("standby_last_window_duration_ms")
private val KEY_STANDBY_LAST_DEEP_SLEEP = doublePreferencesKey("standby_last_deep_sleep_percent")
private val KEY_STANDBY_LAST_PRECISION = intPreferencesKey("standby_last_precision")
private val KEY_STANDBY_LAST_WINDOW_AT = longPreferencesKey("standby_last_window_at_ms")

data class StandbyAuditStoredState(
    val checkpoint: StandbyCheckpoint?,
    val summary: StandbyDrainSummary,
    val lastWindowTimestampMs: Long? = null
)

class BatteryRepository(private val context: Context) {

    private val dao = AppDatabase.getInstance(context).batteryDao()
    private val engine = BatteryMonitorEngine(context) { BatteryCurrentScaleSettings.read(context).multiplier }
    private val anomalyDetector = AnomalyDetector(context)

    val liveServiceState: StateFlow<LiveBatteryState> = BatteryMonitorService.liveState
    val isServiceRunning: StateFlow<Boolean> = BatteryMonitorService.isRunningFlow
    val lastSensorUpdateElapsedRealtime: StateFlow<Long> = BatteryMonitorService.lastSensorUpdateElapsedRealtime
    val lastMonitorError: StateFlow<String?> = BatteryMonitorService.lastMonitorError

    val allSessionsFlow: Flow<List<ChargingSessionEntity>> = dao.getAllSessionsFlow()
    val accessoryBenchmarkSessionsFlow: Flow<List<AccessoryBenchmarkSession>> =
        dao.getLabeledSessionsWithSamplesFlow().map { rows ->
            rows.map { row ->
                AccessoryBenchmarkSession(
                    sessionId = row.session.id,
                    accessoryLabel = row.session.accessoryLabel.orEmpty(),
                    startTimeMillis = row.session.startTime,
                    endTimeMillis = row.session.endTime,
                    startLevelPercent = row.session.startLevel,
                    endLevelPercent = row.session.endLevel,
                    averageCurrentMa = row.session.avgCurrentMa.takeIf { row.session.hasCurrentData },
                    maxTemperatureCelsius = row.session.maxTempCelsius.takeIf { row.session.hasTemperatureData },
                    samples = row.samples.map { sample ->
                        AccessoryBenchmarkSample(
                            timestampMillis = sample.timestamp,
                            currentMa = sample.currentMa,
                            powerWatt = sample.powerWatt,
                            tempCelsius = sample.tempCelsius,
                            isCurrentAvailable = sample.isCurrentAvailable,
                            isPowerAvailable = sample.isPowerAvailable,
                            isTemperatureAvailable = sample.isTemperatureAvailable,
                            isChargingStatusAvailable = sample.isChargingStatusAvailable,
                            isCharging = sample.isCharging
                        )
                    }
                )
            }
        }
    val designCapacitySettingFlow: Flow<DesignCapacitySetting> =
        DesignCapacitySettings.observe(context, engine)

    val latestHealthFlow: Flow<BatteryHealthEntity?> = combine(
        dao.getLatestHealthFlow(),
        dao.getRecentCompletedSessionsWithSamplesFlow(),
        designCapacitySettingFlow
    ) { stored, recentSessions, capacitySetting ->
        val designMah = capacitySetting.capacityMah ?: stored?.designCapacityMah
        if (designMah == null) {
            stored?.takeIf {
                BatteryHealthEstimator.isValidStoredSnapshot(it.estimatedCapacityMah, it.designCapacityMah, it.healthPercentage)
            }
        } else {
            val aggregate = BatteryHealthEstimator.estimateRecentSessions(recentSessions, designMah)
            if (aggregate != null) {
                BatteryHealthEntity(
                    timestamp = aggregate.timestamp,
                    sessionId = aggregate.latestSessionId,
                    estimatedCapacityMah = aggregate.estimate.estimatedCapacityMah,
                    designCapacityMah = designMah,
                    healthPercentage = aggregate.estimate.healthPercentage
                )
            } else {
                stored?.takeIf {
                    BatteryHealthEstimator.isValidStoredSnapshot(it.estimatedCapacityMah, it.designCapacityMah, it.healthPercentage)
                }
            }
        }
    }

    val recentRollupsFlow: Flow<List<DailyRollupEntity>> = dao.getRecentRollupsFlow()
    val batteryMonitoringEnabledFlow: Flow<Boolean> = BatteryMonitoringSettings.observe(context)
    val statusBarIndicatorSettingFlow: Flow<StatusBarIndicatorSetting> =
        StatusBarIndicatorSettings.observe(context)
    val batteryCurrentScaleFlow: Flow<BatteryCurrentScale> = BatteryCurrentScaleSettings.observe(context)

    suspend fun isBatteryMonitoringEnabled(): Boolean = BatteryMonitoringSettings.isEnabled(context)
    suspend fun isStatusBarIndicatorEnabled(): Boolean = StatusBarIndicatorSettings.observe(context).first().enabled
    suspend fun setBatteryMonitoringEnabled(enabled: Boolean) = BatteryMonitoringSettings.setEnabled(context, enabled)
    suspend fun setStatusBarIndicatorEnabled(enabled: Boolean) =
        StatusBarIndicatorSettings.setEnabled(context, enabled)
    suspend fun setStatusBarParameter(parameter: com.superdenot.powerguard.domain.model.StatusBarParameter) =
        StatusBarIndicatorSettings.setParameter(context, parameter)
    suspend fun setStatusBarDisplayMode(mode: com.superdenot.powerguard.domain.model.StatusBarDisplayMode) =
        StatusBarIndicatorSettings.setDisplayMode(context, mode)
    suspend fun setStatusBarRotationParameters(parameters: List<com.superdenot.powerguard.domain.model.StatusBarParameter>) =
        StatusBarIndicatorSettings.setRotationParameters(context, parameters)
    suspend fun setStatusBarRotationIntervalSeconds(seconds: Int) =
        StatusBarIndicatorSettings.setRotationIntervalSeconds(context, seconds)
    suspend fun saveStatusBarIndicatorSettings(
        parameter: com.superdenot.powerguard.domain.model.StatusBarParameter,
        displayMode: com.superdenot.powerguard.domain.model.StatusBarDisplayMode,
        rotationParameters: List<com.superdenot.powerguard.domain.model.StatusBarParameter>,
        rotationIntervalSeconds: Int,
        currentScale: BatteryCurrentScale
    ) {
        StatusBarIndicatorSettings.setConfiguration(
            context,
            parameter,
            displayMode,
            rotationParameters,
            rotationIntervalSeconds
        )
        BatteryCurrentScaleSettings.set(context, currentScale)
    }
    fun setBatteryCurrentScale(scale: BatteryCurrentScale) = BatteryCurrentScaleSettings.set(context, scale)

    suspend fun saveCustomDesignCapacity(capacityMah: Int) {
        DesignCapacitySettings.saveManual(context, capacityMah)
    }

    suspend fun useAutomaticDesignCapacity() {
        DesignCapacitySettings.useAutomatic(context)
    }

    fun readDirectSensorSnapshot(includeProtocolDetection: Boolean = false): LiveBatteryState {
        return engine.readCurrentState(includeProtocolDetection = includeProtocolDetection)
    }

    fun getSamplesForSession(sessionId: Long): Flow<List<BatterySampleEntity>> {
        return dao.getSamplesForSessionFlow(sessionId)
    }

    /**
     * Reads persisted samples for the Analisis standby audit without changing Room schema
     * or the monitor's write/sampling path. The calculator performs its own chronological sort.
     */
    suspend fun getStandbyAuditSamples(): List<BatterySampleEntity> {
        val sessionIds = dao.getAllSessionsFlow().first().map { it.id }
        return sessionIds.flatMap { sessionId ->
            dao.getSamplesForSessionList(sessionId)
        }.sortedBy { it.timestamp }
    }


    /**
     * Reads the standby checkpoint and completed-window summary as one logical snapshot.
     * The individual preference keys are written atomically by [saveStandbyAuditState].
     */
    suspend fun getStandbyAuditStoredState(): StandbyAuditStoredState {
        val prefs = context.powerGuardDataStore.data.first()
        val checkpoint = if (
            KEY_STANDBY_ANCHOR_TIMESTAMP in prefs &&
            KEY_STANDBY_ANCHOR_ELAPSED in prefs &&
            KEY_STANDBY_ANCHOR_BOOT_EPOCH in prefs &&
            KEY_STANDBY_ANCHOR_UPTIME in prefs &&
            KEY_STANDBY_ANCHOR_LEVEL in prefs
        ) {
            StandbyCheckpoint(
                timestampMs = prefs[KEY_STANDBY_ANCHOR_TIMESTAMP]!!,
                elapsedRealtimeMs = prefs[KEY_STANDBY_ANCHOR_ELAPSED]!!,
                bootEpochMs = prefs[KEY_STANDBY_ANCHOR_BOOT_EPOCH]!!,
                uptimeMs = prefs[KEY_STANDBY_ANCHOR_UPTIME]!!,
                levelPercent = prefs[KEY_STANDBY_ANCHOR_LEVEL]!!,
                chargeCounterUah = prefs[KEY_STANDBY_ANCHOR_COUNTER]
            )
        } else null
        val precision = when (prefs[KEY_STANDBY_LAST_PRECISION]) {
            0 -> StandbyDrainPrecision.CHARGE_COUNTER
            1 -> StandbyDrainPrecision.BATTERY_LEVEL
            else -> null
        }
        val lastWindow = prefs[KEY_STANDBY_LAST_DRAIN]?.let { drain ->
            StandbyCompletedWindow(
                drainPercentPerHour = drain,
                averageCurrentMa = prefs[KEY_STANDBY_LAST_CURRENT],
                durationMs = prefs[KEY_STANDBY_LAST_DURATION] ?: 0L,
                deepSleepPercent = prefs[KEY_STANDBY_LAST_DEEP_SLEEP],
                precision = precision ?: StandbyDrainPrecision.BATTERY_LEVEL
            )
        }
        return StandbyAuditStoredState(
            checkpoint = checkpoint,
            summary = StandbyDrainSummary(
                bestDrainPctPerHour = prefs[KEY_STANDBY_BEST_DRAIN],
                worstDrainPctPerHour = prefs[KEY_STANDBY_WORST_DRAIN],
                completedWindowCount = (prefs[KEY_STANDBY_WINDOW_COUNT] ?: 0).coerceAtLeast(0),
                lastWindow = lastWindow
            ),
            lastWindowTimestampMs = prefs[KEY_STANDBY_LAST_WINDOW_AT]
        )
    }

    /**
     * Persists the active anchor and its aggregate summary in a single DataStore edit transaction.
     * Clearing an anchor and recording a completed window therefore cannot be partially applied.
     */
    suspend fun saveStandbyAuditState(
        checkpoint: StandbyCheckpoint?,
        summary: StandbyDrainSummary
    ) {
        context.powerGuardDataStore.edit { prefs ->
            if (checkpoint == null) {
                prefs.remove(KEY_STANDBY_ANCHOR_TIMESTAMP)
                prefs.remove(KEY_STANDBY_ANCHOR_ELAPSED)
                prefs.remove(KEY_STANDBY_ANCHOR_BOOT_EPOCH)
                prefs.remove(KEY_STANDBY_ANCHOR_UPTIME)
                prefs.remove(KEY_STANDBY_ANCHOR_LEVEL)
                prefs.remove(KEY_STANDBY_ANCHOR_COUNTER)
            } else {
                prefs[KEY_STANDBY_ANCHOR_TIMESTAMP] = checkpoint.timestampMs
                prefs[KEY_STANDBY_ANCHOR_ELAPSED] = checkpoint.elapsedRealtimeMs
                prefs[KEY_STANDBY_ANCHOR_BOOT_EPOCH] = checkpoint.bootEpochMs
                prefs[KEY_STANDBY_ANCHOR_UPTIME] = checkpoint.uptimeMs
                prefs[KEY_STANDBY_ANCHOR_LEVEL] = checkpoint.levelPercent
                checkpoint.chargeCounterUah?.let { prefs[KEY_STANDBY_ANCHOR_COUNTER] = it }
                    ?: prefs.remove(KEY_STANDBY_ANCHOR_COUNTER)
            }
            summary.bestDrainPctPerHour?.let { prefs[KEY_STANDBY_BEST_DRAIN] = it }
                ?: prefs.remove(KEY_STANDBY_BEST_DRAIN)
            summary.worstDrainPctPerHour?.let { prefs[KEY_STANDBY_WORST_DRAIN] = it }
                ?: prefs.remove(KEY_STANDBY_WORST_DRAIN)
            val previousWindowCount = prefs[KEY_STANDBY_WINDOW_COUNT] ?: 0
            prefs[KEY_STANDBY_WINDOW_COUNT] = summary.completedWindowCount.coerceAtLeast(0)
            val last = summary.lastWindow
            if (last == null) {
                prefs.remove(KEY_STANDBY_LAST_DRAIN)
                prefs.remove(KEY_STANDBY_LAST_CURRENT)
                prefs.remove(KEY_STANDBY_LAST_DURATION)
                prefs.remove(KEY_STANDBY_LAST_DEEP_SLEEP)
                prefs.remove(KEY_STANDBY_LAST_PRECISION)
                prefs.remove(KEY_STANDBY_LAST_WINDOW_AT)
            } else {
                prefs[KEY_STANDBY_LAST_DRAIN] = last.drainPercentPerHour
                last.averageCurrentMa?.let { prefs[KEY_STANDBY_LAST_CURRENT] = it }
                    ?: prefs.remove(KEY_STANDBY_LAST_CURRENT)
                prefs[KEY_STANDBY_LAST_DURATION] = last.durationMs
                last.deepSleepPercent?.let { prefs[KEY_STANDBY_LAST_DEEP_SLEEP] = it }
                    ?: prefs.remove(KEY_STANDBY_LAST_DEEP_SLEEP)
                prefs[KEY_STANDBY_LAST_PRECISION] = when (last.precision) {
                    StandbyDrainPrecision.CHARGE_COUNTER -> 0
                    StandbyDrainPrecision.BATTERY_LEVEL -> 1
                }
                if (summary.completedWindowCount > previousWindowCount || KEY_STANDBY_LAST_WINDOW_AT !in prefs) {
                    prefs[KEY_STANDBY_LAST_WINDOW_AT] = System.currentTimeMillis()
                }
            }
        }
    }

    suspend fun getStandbyAuditChargingSessions(): List<StandbyChargingSession> =
        dao.getAllSessionsFlow().first().map { session ->
            StandbyChargingSession(startTimeMs = session.startTime, endTimeMs = session.endTime)
        }

    suspend fun getStandbyAuditFullChargeCounterUah(): Long? {
        val capacityMah = DesignCapacitySettings.resolve(context, engine.designCapacityMah)
        return capacityMah.takeIf { it in 100..20_000 }?.toLong()?.times(1_000L)
            ?.takeIf { it in 100_000L..20_000_000L }
    }

    suspend fun setAccessoryLabel(sessionId: Long, label: String?): Boolean {
        val normalizedLabel = label?.trim()?.takeIf { it.isNotEmpty() }
        return dao.updateAccessoryLabel(sessionId, normalizedLabel) == 1
    }

    suspend fun clearAccessoryLabelGroup(label: String): Int {
        val normalizedLabel = label.trim()
        if (normalizedLabel.isEmpty()) return 0
        return dao.clearAccessoryLabelGroup(normalizedLabel)
    }

    suspend fun clearAllAccessoryLabels(): Int = dao.clearAllAccessoryLabels()
    suspend fun deleteCompletedShortSessions(): Int = dao.deleteCompletedShortSessionsSafely()

    suspend fun deleteAllCompletedSessions(): Int = dao.deleteAllCompletedSessionsSafely()

    fun hasUsageStatsPermission(): Boolean {
        return anomalyDetector.hasUsageStatsPermission()
    }

    fun getTopAppsLast24Hours(): List<AppUsageSummary> {
        val now = System.currentTimeMillis()
        val yesterday = now - TimeUnit.HOURS.toMillis(24)
        return anomalyDetector.getTopActiveApps(yesterday, now)
    }

}
