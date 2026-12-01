package com.superdenot.powerguard.data.repository

import android.content.Context
import com.superdenot.powerguard.data.local.AppDatabase
import com.superdenot.powerguard.data.local.entity.BatteryHealthEntity
import com.superdenot.powerguard.data.local.entity.BatterySampleEntity
import com.superdenot.powerguard.data.local.entity.ChargingSessionEntity
import com.superdenot.powerguard.data.local.entity.DailyRollupEntity
import com.superdenot.powerguard.domain.benchmark.AccessoryBenchmarkSample
import com.superdenot.powerguard.domain.benchmark.AccessoryBenchmarkSession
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
