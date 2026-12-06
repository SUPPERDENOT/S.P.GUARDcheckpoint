package com.superdenot.powerguard.ui.viewmodel

import android.app.Application
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.content.Context
import android.os.PowerManager
import android.os.SystemClock
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.superdenot.powerguard.data.local.entity.BatteryHealthEntity
import com.superdenot.powerguard.data.local.entity.BatterySampleEntity
import com.superdenot.powerguard.data.local.entity.ChargingSessionEntity
import com.superdenot.powerguard.data.local.entity.DailyRollupEntity
import com.superdenot.powerguard.data.repository.BatteryRepository
import com.superdenot.powerguard.domain.analytics.StandbyAuditCalculator
import com.superdenot.powerguard.domain.analytics.StandbyAuditSnapshot
import com.superdenot.powerguard.domain.analytics.StandbyAuditEvaluation
import com.superdenot.powerguard.domain.analytics.DeepSleepRatioResult
import com.superdenot.powerguard.data.ThemePreferences
import com.superdenot.powerguard.ui.theme.ThemePackConfig
import com.superdenot.powerguard.domain.benchmark.AccessoryBenchmarkCalculator
import com.superdenot.powerguard.domain.benchmark.AccessoryBenchmarkResult
import com.superdenot.powerguard.data.repository.DesignCapacitySetting
import com.superdenot.powerguard.data.repository.ChargeGuardSettings
import com.superdenot.powerguard.data.repository.ChargeGuardAlertSoundSetting
import com.superdenot.powerguard.domain.engine.ChargeGuardConfiguration
import com.superdenot.powerguard.domain.engine.DischargingEtaEstimator
import com.superdenot.powerguard.domain.analytics.BatteryHealthSummaryMapper
import com.superdenot.powerguard.ui.widget.WidgetSnapshotStore
import com.superdenot.powerguard.data.repository.StatusBarIndicatorSetting
import com.superdenot.powerguard.domain.model.StatusBarParameter
import com.superdenot.powerguard.domain.model.StatusBarDisplayMode
import com.superdenot.powerguard.domain.model.BatteryCurrentScale
import com.superdenot.powerguard.domain.model.AppUsageSummary
import com.superdenot.powerguard.domain.model.LiveBatteryState
import com.superdenot.powerguard.service.AutoStartCoordinator
import com.superdenot.powerguard.service.AutoStartRequestResult
import com.superdenot.powerguard.service.AutoStartTrigger
import com.superdenot.powerguard.service.BatteryMonitorService
import com.superdenot.powerguard.service.ChargeGuardAlertSoundPlayer
import com.superdenot.powerguard.worker.ChargingAutoStartScheduler
import com.superdenot.powerguard.worker.DailyRollupWorker
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext


internal suspend fun <T> executeSuspendFailClosed(
    operation: suspend () -> T,
    onFailure: (Exception) -> T
): T {
    return try {
        operation()
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        onFailure(error)
    }
}

data class StandbyAuditHistoryState(
    val isLoading: Boolean = true,
    val sampleCount: Int = 0,
    val evaluation: StandbyAuditEvaluation? = null,
    val deepSleepSinceBoot: DeepSleepRatioResult? = null,
    val errorMessage: String? = null,
    val lastAuditCheckedAtMs: Long? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class PowerGuardViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = BatteryRepository(application)
    private val _appForeground = MutableStateFlow(false)
    private var fallbackSensorJob: Job? = null
    private val _fallbackLiveState = MutableStateFlow(repository.readDirectSensorSnapshot())
    private val _fallbackUpdatedAtElapsedRealtime = MutableStateFlow(SystemClock.elapsedRealtime())
    private val dischargingEtaEstimator = DischargingEtaEstimator()
    private val _dischargingEtaMinutes = MutableStateFlow<Long?>(null)
    val dischargingEtaMinutes: StateFlow<Long?> = _dischargingEtaMinutes.asStateFlow()
    val liveState: StateFlow<LiveBatteryState> = repository.liveServiceState
    val isServiceRunning: StateFlow<Boolean> = repository.isServiceRunning
    val lastSensorUpdateElapsedRealtime: StateFlow<Long> = repository.lastSensorUpdateElapsedRealtime
    val fallbackUpdatedAtElapsedRealtime: StateFlow<Long> = _fallbackUpdatedAtElapsedRealtime.asStateFlow()
    val lastMonitorError: StateFlow<String?> = repository.lastMonitorError
    val fallbackState: StateFlow<LiveBatteryState> = _fallbackLiveState.asStateFlow()

    val sessions: StateFlow<List<ChargingSessionEntity>> = repository.allSessionsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val currentSessionSamples: StateFlow<List<BatterySampleEntity>> = sessions
        .flatMapLatest { items ->
            val activeSessionId = items.firstOrNull { it.endTime == null }?.id
            if (activeSessionId == null) flowOf(emptyList()) else repository.getSamplesForSession(activeSessionId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val accessoryBenchmark: StateFlow<AccessoryBenchmarkResult> =
        repository.accessoryBenchmarkSessionsFlow
            .map(AccessoryBenchmarkCalculator::calculate)
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5000),
                AccessoryBenchmarkResult()
            )

    val latestHealth: StateFlow<BatteryHealthEntity?> = repository.latestHealthFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val dailyRollups: StateFlow<List<DailyRollupEntity>> = repository.recentRollupsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val designCapacitySetting: StateFlow<DesignCapacitySetting> = repository.designCapacitySettingFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DesignCapacitySetting(null, false))
    private val _chargeGuardConfig = MutableStateFlow(ChargeGuardSettings.read(application))
    val chargeGuardConfig: StateFlow<ChargeGuardConfiguration> = _chargeGuardConfig.asStateFlow()
    private val _chargeGuardAlertSound = MutableStateFlow(ChargeGuardSettings.readAlertSound(application))
    val chargeGuardAlertSound: StateFlow<ChargeGuardAlertSoundSetting> = _chargeGuardAlertSound.asStateFlow()
    private val themePreferences = ThemePreferences(application)
    private val _themePackConfig = MutableStateFlow(themePreferences.read())
    val themePackConfig: StateFlow<ThemePackConfig> = _themePackConfig.asStateFlow()
    val batteryMonitoringEnabled: StateFlow<Boolean> = repository.batteryMonitoringEnabledFlow
        .catch { error ->
            Log.e("PowerGuard", "Gagal mengamati preferensi Battery Monitoring; pemantauan dinonaktifkan", error)
            emit(false)
        }
        // Poller membaca value secara langsung; eager collection menjaga preferensi tetap aktual
        // meskipun tidak ada composable yang sedang mengoleksi StateFlow ini.
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val statusBarIndicatorSetting: StateFlow<StatusBarIndicatorSetting> =
        repository.statusBarIndicatorSettingFlow
            .catch { error ->
                Log.e("PowerGuard", "Gagal mengamati preferensi indikator status bar", error)
                emit(StatusBarIndicatorSetting())
            }
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5000),
                StatusBarIndicatorSetting()
            )

    val batteryCurrentScale: StateFlow<BatteryCurrentScale> = repository.batteryCurrentScaleFlow
        .catch { error ->
            Log.e("PowerGuard", "Gagal mengamati kalibrasi skala arus baterai; menggunakan 1x", error)
            emit(BatteryCurrentScale.STANDARD)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BatteryCurrentScale.STANDARD)
    private val _autoMonitoringError = MutableStateFlow<String?>(null)
    val autoMonitoringError: StateFlow<String?> = _autoMonitoringError.asStateFlow()

    private val _selectedSessionId = MutableStateFlow<Long?>(null)
    val selectedSessionId: StateFlow<Long?> = _selectedSessionId.asStateFlow()

    val selectedSessionSamples: StateFlow<List<BatterySampleEntity>> = _selectedSessionId
        .flatMapLatest { id ->
            if (id == null) flowOf(emptyList()) else repository.getSamplesForSession(id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private var standbyAuditRefreshJob: Job? = null
    private val _standbyAuditHistory = MutableStateFlow(StandbyAuditHistoryState())
    val standbyAuditHistory: StateFlow<StandbyAuditHistoryState> = _standbyAuditHistory.asStateFlow()

    /**
     * Foreground-only checkpoint evaluation. It reads one sticky battery snapshot and existing
     * Room session metadata; it never starts a service, worker, or additional sensor poller.
     */
    fun refreshStandbyAuditHistory() {
        standbyAuditRefreshJob?.cancel()
        standbyAuditRefreshJob = viewModelScope.launch(Dispatchers.IO) {
            _standbyAuditHistory.value = _standbyAuditHistory.value.copy(
                isLoading = true,
                errorMessage = null
            )
            try {
                val app = getApplication<Application>()
                val batteryIntent = app.registerReceiver(
                    null,
                    IntentFilter(Intent.ACTION_BATTERY_CHANGED)
                ) ?: throw IllegalStateException("Snapshot baterai Android tidak tersedia.")
                val level = batteryIntent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                    .takeIf { it in 0..100 }
                    ?: throw IllegalStateException("Level baterai tidak tersedia.")
                val status = batteryIntent.getIntExtra(
                    BatteryManager.EXTRA_STATUS,
                    BatteryManager.BATTERY_STATUS_UNKNOWN
                )
                val plugged = batteryIntent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0
                val chargingStatusAvailable =
                    status != BatteryManager.BATTERY_STATUS_UNKNOWN ||
                        batteryIntent.hasExtra(BatteryManager.EXTRA_PLUGGED)
                if (!chargingStatusAvailable) {
                    throw IllegalStateException("Status charging tidak diekspos perangkat.")
                }
                val isCharging = plugged || status == BatteryManager.BATTERY_STATUS_CHARGING
                val batteryManager = app.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
                val rawChargeCounter = batteryManager.getIntProperty(
                    BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER
                )
                val chargeCounterUah = rawChargeCounter.toLong().takeIf {
                    rawChargeCounter != Int.MIN_VALUE
                }
                val timestampMs = System.currentTimeMillis()
                val elapsedRealtimeMs = SystemClock.elapsedRealtime()
                val uptimeMs = SystemClock.uptimeMillis()
                val snapshot = StandbyAuditSnapshot(
                    timestampMs = timestampMs,
                    elapsedRealtimeMs = elapsedRealtimeMs,
                    bootEpochMs = timestampMs - elapsedRealtimeMs,
                    uptimeMs = uptimeMs,
                    levelNow = level,
                    isCharging = isCharging,
                    isChargingStatusAvailable = true,
                    chargeCounterNowUah = chargeCounterUah,
                    calibratedFullChargeCounterUah =
                        repository.getStandbyAuditFullChargeCounterUah(),
                    chargingSessions = repository.getStandbyAuditChargingSessions()
                )
                val stored = repository.getStandbyAuditStoredState()
                val evaluation = withContext(Dispatchers.Default) {
                    StandbyAuditCalculator.evaluate(
                        snapshot = snapshot,
                        checkpoint = stored.checkpoint,
                        historySummary = stored.summary
                    )
                }
                repository.saveStandbyAuditState(
                    checkpoint = evaluation.nextCheckpoint,
                    summary = evaluation.summary
                )
                val bootDeepSleep = withContext(Dispatchers.Default) {
                    StandbyAuditCalculator.calculateDeepSleepRatio(
                        elapsedRealtimeMs = elapsedRealtimeMs,
                        uptimeMs = uptimeMs
                    )
                }
                _standbyAuditHistory.value = StandbyAuditHistoryState(
                    isLoading = false,
                    sampleCount = snapshot.chargingSessions.size,
                    evaluation = evaluation,
                    deepSleepSinceBoot = bootDeepSleep,
                    lastAuditCheckedAtMs = System.currentTimeMillis()
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                Log.e("PowerGuard", "Gagal mengevaluasi checkpoint standby", error)
                _standbyAuditHistory.value = StandbyAuditHistoryState(
                    isLoading = false,
                    errorMessage = error.message?.takeIf { it.isNotBlank() }
                        ?: "Audit standby tidak dapat diperbarui.",
                    lastAuditCheckedAtMs = System.currentTimeMillis()
                )
            }
        }
    }

    private val _appUsageList = MutableStateFlow<List<AppUsageSummary>>(emptyList())
    val appUsageList: StateFlow<List<AppUsageSummary>> = _appUsageList.asStateFlow()
    private val _isLoadingAppUsage = MutableStateFlow(false)
    val isLoadingAppUsage: StateFlow<Boolean> = _isLoadingAppUsage.asStateFlow()
    @Volatile private var appUsageRefreshGeneration = 0L

    private val _hasUsagePermission = MutableStateFlow(repository.hasUsageStatsPermission())
    val hasUsagePermission: StateFlow<Boolean> = _hasUsagePermission.asStateFlow()

    private val _isBatteryOptimizationIgnored = MutableStateFlow(checkBatteryOptimizationIgnored())
    val isBatteryOptimizationIgnored: StateFlow<Boolean> = _isBatteryOptimizationIgnored.asStateFlow()

    init {
        // Reuse the existing foreground fallback stream; no extra sensor read or service lifecycle change.
        viewModelScope.launch(Dispatchers.Default) {
            fallbackState.collect { live ->
                val health = latestHealth.value?.let {
                    BatteryHealthSummaryMapper.map(it.estimatedCapacityMah, it.healthPercentage, it.designCapacityMah)
                }
                val configuredDesignCapacity = designCapacitySetting.value.capacityMah ?: health?.designCapacityMah
                val effectiveCapacity = if (health != null && configuredDesignCapacity != null) {
                    (configuredDesignCapacity * health.healthPercentage / 100f).toInt()
                } else null
                val eta = dischargingEtaEstimator.addSample(live, effectiveCapacity, SystemClock.elapsedRealtime())
                _dischargingEtaMinutes.value = eta
                WidgetSnapshotStore(getApplication()).updateDischargingEta(eta)
            }
        }
        // Hanya mulai service otomatis saat startup jika charger benar-benar tersambung;
        // jika tidak mengisi daya, rekonsiliasi sesi atau checkpoint yang belum selesai dengan aman.
        startMonitorIfCharging()
        startFallbackSensorLoop()
        refreshPermissionsAndUsage()
    }

    fun setAppForeground(isForeground: Boolean) {
        _appForeground.value = isForeground
        AutoStartCoordinator.setAppForeground(isForeground)
    }

    /**
     * Foreground-only direct sensor read for the user-started charger benchmark.
     * This does not start or modify the background fallback poller or monitoring service.
     */
    suspend fun readChargerBenchmarkSnapshot(): LiveBatteryState =
        withContext(Dispatchers.IO) {
            repository.readDirectSensorSnapshot(includeProtocolDetection = false)
        }

    fun setThemePackConfig(config: ThemePackConfig) {
        themePreferences.save(config)
        _themePackConfig.value = config
    }

    fun setChargeGuardConfiguration(configuration: ChargeGuardConfiguration) {
        val normalized = configuration.normalized()
        ChargeGuardSettings.save(getApplication(), normalized)
        _chargeGuardConfig.value = normalized
    }

    fun setChargeGuardAlertSound(setting: ChargeGuardAlertSoundSetting) {
        val normalized = setting.normalized()
        ChargeGuardSettings.saveAlertSound(getApplication(), normalized)
        _chargeGuardAlertSound.value = normalized
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { BatteryMonitorService.syncChargeGuardAlertChannel(getApplication()) }
                .onFailure { error -> Log.w("PowerGuard", "Gagal memperbarui channel nada Charge Guard", error) }
        }
    }

    fun previewChargeGuardAlert(setting: ChargeGuardAlertSoundSetting = _chargeGuardAlertSound.value) {
        val normalized = setting.normalized()
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { ChargeGuardAlertSoundPlayer.play(getApplication(), normalized) }
                .onFailure { error -> Log.w("PowerGuard", "Pratinjau nada Charge Guard gagal", error) }
        }
    }

    fun startMonitorIfCharging() {
        viewModelScope.launch(Dispatchers.IO) {
            val enabled = executeSuspendFailClosed(
                operation = { repository.isBatteryMonitoringEnabled() },
                onFailure = { error ->
                    Log.e("PowerGuard", "Preferensi Battery Monitoring gagal dibaca; layanan ditahan", error)
                    _autoMonitoringError.value = "Preferensi pemantauan tidak dapat dibaca; layanan dinonaktifkan."
                    false
                }
            )
            val charging = repository.readDirectSensorSnapshot().isCharging
            val indicatorEnabled = executeSuspendFailClosed(
                operation = { repository.isStatusBarIndicatorEnabled() },
                onFailure = { error ->
                    Log.e("PowerGuard", "Preferensi Status Bar Indicator gagal dibaca; layanan tidak diasumsikan aktif", error)
                    false
                }
            )
            when {
                enabled -> {
                    ChargingAutoStartScheduler.schedule(getApplication())
                    requestBatteryMonitorStartSafely(
                        if (charging) AutoStartTrigger.APP_FOREGROUND_CHARGING else AutoStartTrigger.MONITORING_ENABLED
                    )
                }
                indicatorEnabled -> {
                    ChargingAutoStartScheduler.schedule(getApplication())
                    requestBatteryMonitorStartSafely(AutoStartTrigger.STATUS_BAR_INDICATOR_ENABLED)
                }
                else -> {
                    ChargingAutoStartScheduler.cancel(getApplication())
                    if (BatteryMonitorService.isStartingOrRunning) {
                        runCatching { BatteryMonitorService.requestStopMonitoring(getApplication()) }
                    }
                }
            }
            if (!charging) {
                AutoStartCoordinator.onChargingDisconnected()
                executeSuspendFailClosed(
                    operation = { BatteryMonitorService.recoverOrReconcileOnAppLaunch(getApplication()) },
                    onFailure = { error ->
                        Log.e("PowerGuard", "Rekonsiliasi sesi saat startup gagal; state dipertahankan", error)
                        Unit
                    }
                )
            }
        }
    }

    fun setStatusBarIndicatorEnabled(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            executeSuspendFailClosed(
                operation = { repository.setStatusBarIndicatorEnabled(enabled) },
                onFailure = { error ->
                    Log.e("PowerGuard", "Gagal menyimpan status indikator status bar", error)
                    Unit
                }
            )
            if (enabled) {
                ChargingAutoStartScheduler.schedule(getApplication(), replaceExisting = true)
                requestBatteryMonitorStartSafely(AutoStartTrigger.STATUS_BAR_INDICATOR_ENABLED)
            } else {
                val monitoringEnabled = executeSuspendFailClosed(
                    operation = { repository.isBatteryMonitoringEnabled() },
                    onFailure = { false }
                )
                if (!monitoringEnabled) ChargingAutoStartScheduler.cancel(getApplication())
                if (BatteryMonitorService.isStartingOrRunning) {
                    BatteryMonitorService.requestSyncSettings(getApplication())
                }
            }
        }
    }

    fun saveStatusBarIndicatorSettings(
        parameter: StatusBarParameter,
        displayMode: StatusBarDisplayMode,
        rotationParameters: List<StatusBarParameter>,
        rotationIntervalSeconds: Int,
        currentScale: BatteryCurrentScale
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            executeSuspendFailClosed(
                operation = {
                    repository.saveStatusBarIndicatorSettings(
                        parameter,
                        displayMode,
                        rotationParameters,
                        rotationIntervalSeconds,
                        currentScale
                    )
                },
                onFailure = { error ->
                    Log.e("PowerGuard", "Gagal menyimpan konfigurasi indikator status bar dan kalibrasi", error)
                    Unit
                }
            )
        }
    }

    fun setStatusBarParameter(parameter: StatusBarParameter) {
        viewModelScope.launch(Dispatchers.IO) {
            executeSuspendFailClosed(
                operation = { repository.setStatusBarParameter(parameter) },
                onFailure = { error ->
                    Log.e("PowerGuard", "Gagal menyimpan parameter indikator status bar", error)
                    Unit
                }
            )
        }
    }

    fun setStatusBarDisplayMode(mode: com.superdenot.powerguard.domain.model.StatusBarDisplayMode) {
        viewModelScope.launch(Dispatchers.IO) {
            executeSuspendFailClosed(
                operation = { repository.setStatusBarDisplayMode(mode) },
                onFailure = { error -> Log.e("PowerGuard", "Gagal menyimpan mode indikator status bar", error); Unit }
            )
        }
    }

    fun setStatusBarRotationParameters(parameters: List<StatusBarParameter>) {
        viewModelScope.launch(Dispatchers.IO) {
            executeSuspendFailClosed(
                operation = { repository.setStatusBarRotationParameters(parameters) },
                onFailure = { error -> Log.e("PowerGuard", "Gagal menyimpan daftar rotasi indikator status bar", error); Unit }
            )
        }
    }

    fun setStatusBarRotationIntervalSeconds(seconds: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            executeSuspendFailClosed(
                operation = { repository.setStatusBarRotationIntervalSeconds(seconds) },
                onFailure = { error -> Log.e("PowerGuard", "Gagal menyimpan interval rotasi indikator status bar", error); Unit }
            )
        }
    }

    fun setBatteryCurrentScale(scale: BatteryCurrentScale) {
        viewModelScope.launch(Dispatchers.IO) { repository.setBatteryCurrentScale(scale) }
    }
    fun setBatteryMonitoringEnabled(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                repository.setBatteryMonitoringEnabled(enabled)
                _autoMonitoringError.value = null
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _autoMonitoringError.value = "Pengaturan Battery Monitoring gagal disimpan."
                Log.e("PowerGuard", "Gagal menyimpan preferensi Battery Monitoring: ${error.message}", error)
                return@launch
            }
            if (!enabled) {
                val indicatorEnabled = executeSuspendFailClosed(
                    operation = { repository.isStatusBarIndicatorEnabled() },
                    onFailure = { false }
                )
                if (indicatorEnabled) {
                    ChargingAutoStartScheduler.schedule(getApplication(), replaceExisting = true)
                } else {
                    ChargingAutoStartScheduler.cancel(getApplication())
                }
                runCatching { BatteryMonitorService.requestStopMonitoring(getApplication()) }
                    .onFailure { error ->
                        _autoMonitoringError.value = "Pengaturan OFF tersimpan, tetapi layanan belum dapat dihentikan sepenuhnya."
                        Log.e("PowerGuard", "Gagal mengirim perintah STOP layanan", error)
                    }
            } else {
                ChargingAutoStartScheduler.schedule(getApplication(), replaceExisting = true)
                requestBatteryMonitorStartSafely(AutoStartTrigger.MONITORING_ENABLED)
            }
        }
    }



    private suspend fun requestBatteryMonitorStartSafely(
        trigger: AutoStartTrigger,
        observedAtElapsedRealtime: Long = SystemClock.elapsedRealtime()
    ) {
        when (AutoStartCoordinator.requestStart(
            context = getApplication(),
            trigger = trigger,
            observedAtElapsedRealtime = observedAtElapsedRealtime
        )) {
            AutoStartRequestResult.REQUESTED,
            AutoStartRequestResult.SERVICE_ALREADY_ACTIVE -> _autoMonitoringError.value = null
            AutoStartRequestResult.FAILED -> {
                _autoMonitoringError.value =
                    "Preferensi ON tersimpan, tetapi layanan belum aktif. Periksa izin dan pembatasan Android."
            }
            AutoStartRequestResult.ALREADY_IN_FLIGHT,
            AutoStartRequestResult.MONITORING_DISABLED,
            AutoStartRequestResult.NOT_CHARGING,
            AutoStartRequestResult.DEFERRED_BY_PLATFORM -> Unit
        }
    }

    fun startMonitorService(manual: Boolean = false) {
        val context = getApplication<Application>()
        runCatching {
            BatteryMonitorService.requestStartService(context, manual = manual)
        }
    }

    private fun startFallbackSensorLoop() {
        if (fallbackSensorJob?.isActive == true) return
        val poller = FallbackSensorPoller()
        fallbackSensorJob = viewModelScope.launch(Dispatchers.IO) {
            poller.runWhileActive(
                isAppForeground = { _appForeground.value },
                isBatteryMonitoringEnabled = { batteryMonitoringEnabled.value },
                isServiceDataFresh = {
                    val lastUpdate = lastSensorUpdateElapsedRealtime.value
                    val age = SystemClock.elapsedRealtime() - lastUpdate
                    isServiceRunning.value && lastUpdate > 0L && age in 0L..5_000L
                },
                readSnapshot = { repository.readDirectSensorSnapshot(includeProtocolDetection = true) },
                onSnapshot = { snapshot ->
                    val detectedAt = SystemClock.elapsedRealtime()
                    _fallbackLiveState.value = snapshot
                    _fallbackUpdatedAtElapsedRealtime.value = detectedAt
                    if (snapshot.isCharging &&
                        AutoStartCoordinator.isAppForeground &&
                        !BatteryMonitorService.isStartingOrRunning
                    ) {
                        requestBatteryMonitorStartSafely(
                            trigger = AutoStartTrigger.APP_FOREGROUND_CHARGING,
                            observedAtElapsedRealtime = detectedAt
                        )
                    } else if (!snapshot.isCharging) {
                        AutoStartCoordinator.onChargingDisconnected()
                    }
                },
                onReadError = { error ->
                    Log.w(
                        "PowerGuard",
                        "Gagal memperbarui snapshot sensor fallback; akan mencoba lagi: ${error.message}",
                        error
                    )
                }
            )
        }
    }

    fun deleteCompletedShortSessions(onComplete: (Int) -> Unit = {}) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val deleted = repository.deleteCompletedShortSessions()
                withContext(Dispatchers.Main) { onComplete(deleted) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                Log.e("PowerGuard", "Gagal menghapus sesi singkat selesai", error)
                withContext(Dispatchers.Main) { onComplete(0) }
            }
        }
    }

    fun deleteAllCompletedSessions(onComplete: (Int) -> Unit = {}) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val deleted = repository.deleteAllCompletedSessions()
                withContext(Dispatchers.Main) { onComplete(deleted) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                Log.e("PowerGuard", "Gagal menghapus riwayat sesi selesai", error)
                withContext(Dispatchers.Main) { onComplete(0) }
            }
        }
    }

    fun selectSessionForCurve(sessionId: Long?) {
        _selectedSessionId.value = sessionId
    }

    fun updateSessionAccessoryLabel(sessionId: Long, label: String?) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val updated = repository.setAccessoryLabel(sessionId, label)
                if (!updated) {
                    Log.w("PowerGuard", "Label aksesori tidak diperbarui: sesi $sessionId tidak ditemukan")
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                Log.e("PowerGuard", "Gagal menyimpan label aksesori untuk sesi $sessionId", error)
            }
        }
    }

    fun clearAccessoryLabelGroup(label: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                repository.clearAccessoryLabelGroup(label)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                Log.e("PowerGuard", "Gagal menghapus label grup aksesori", error)
            }
        }
    }

    fun clearAllAccessoryLabels() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                repository.clearAllAccessoryLabels()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                Log.e("PowerGuard", "Gagal mereset label aksesori", error)
            }
        }
    }

    fun updateDesignCapacity(newCapacityMah: Int) {
        viewModelScope.launch {
            repository.saveCustomDesignCapacity(newCapacityMah)
        }
    }

    fun useAutomaticDesignCapacity() {
        viewModelScope.launch {
            repository.useAutomaticDesignCapacity()
        }
    }

    fun triggerManualRollup() {
        val request = OneTimeWorkRequestBuilder<DailyRollupWorker>().build()
        WorkManager.getInstance(getApplication()).enqueue(request)
    }

    fun refreshSystemReadinessPermissions() {
        _hasUsagePermission.value = repository.hasUsageStatsPermission()
        _isBatteryOptimizationIgnored.value = checkBatteryOptimizationIgnored()
        if (!_hasUsagePermission.value) {
            appUsageRefreshGeneration += 1
            _appUsageList.value = emptyList()
            _isLoadingAppUsage.value = false
        }
    }

    fun refreshPermissionsAndUsage() {
        refreshSystemReadinessPermissions()
        if (!_hasUsagePermission.value) return
        if (_isLoadingAppUsage.value) return
        val requestId = ++appUsageRefreshGeneration
        _isLoadingAppUsage.value = true
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val result = repository.getTopAppsLast24Hours()
                if (requestId == appUsageRefreshGeneration) _appUsageList.value = result
            } finally {
                if (requestId == appUsageRefreshGeneration) _isLoadingAppUsage.value = false
            }
        }
    }

    private fun checkBatteryOptimizationIgnored(): Boolean {
        val context = getApplication<Application>()
        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        return pm.isIgnoringBatteryOptimizations(context.packageName)
    }
}
