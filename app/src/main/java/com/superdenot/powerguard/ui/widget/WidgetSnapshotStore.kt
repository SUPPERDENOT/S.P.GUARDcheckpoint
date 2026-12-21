package com.superdenot.powerguard.ui.widget

import android.content.Context
import android.content.SharedPreferences
import android.os.SystemClock
import com.superdenot.powerguard.domain.model.BatteryChargeStatus
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/**
 * Passive app-private snapshot cache. It owns no scheduler, receiver, service, worker,
 * alarm, wake lock, or polling loop. Callers write only after an observed event or service sample changes.
 */
class WidgetSnapshotStore(context: Context) {
    private val appContext = context.applicationContext
    private val preferences: SharedPreferences = appContext.getSharedPreferences(
        PREFERENCES_NAME,
        Context.MODE_PRIVATE
    )

    fun updateTelemetry(
        snapshot: WidgetTelemetrySnapshot,
        forceImmediate: Boolean = false,
        sampleElapsedRealtime: Long? = null,
        nowElapsedRealtime: Long = SystemClock.elapsedRealtime()
    ) = synchronized(SHARED_LOCK) {
        val incoming = snapshot.sanitizedForWidget()
        val hasTransitionMarker = preferences.contains(KEY_LAST_TRANSITION_ELAPSED_REALTIME)
        val storedTransition = preferences.getLong(KEY_LAST_TRANSITION_ELAPSED_REALTIME, 0L)
        var markerValid = hasTransitionMarker && nowElapsedRealtime >= storedTransition
        val rebootDetected = hasTransitionMarker && !markerValid

        // Reject future samples before creating an editor so a bad timestamp cannot mutate
        // telemetry or consume a still-valid recovery marker.
        if (sampleElapsedRealtime != null && sampleElapsedRealtime > nowElapsedRealtime) {
            return@synchronized Unit
        }
        if (markerValid && sampleElapsedRealtime != null && sampleElapsedRealtime <= storedTransition) {
            return@synchronized Unit
        }

        val hadStatus = preferences.contains(KEY_BATTERY_STATUS)
        val hadConnection = preferences.contains(KEY_POWER_CONNECTED)
        val hadChargingState = preferences.contains(KEY_IS_CHARGING)
        val previousStatus = preferences.getString(KEY_BATTERY_STATUS, null)
        val previousConnection = preferences.getBoolean(KEY_POWER_CONNECTED, false)
        val previousCharging = preferences.getBoolean(KEY_IS_CHARGING, false)
        val transitionDetected = (hadStatus && previousStatus != incoming.batteryChargeStatus.name) ||
            (hadConnection && previousConnection != incoming.isPowerConnected) ||
            (hadChargingState && previousCharging != incoming.isCharging)
        val editor = preferences.edit()
        if (rebootDetected) {
            // elapsedRealtime resets after reboot; never compare it with wall-clock time.
            editor.remove(KEY_LAST_TRANSITION_ELAPSED_REALTIME)
                .putBoolean(KEY_RECOVERY_REFRESH_PENDING, false)
            markerValid = false
        }

        var sampleFresh = sampleElapsedRealtime == null && !markerValid
        var recoveryRefresh = false
        val hasUsableSampleTime = sampleElapsedRealtime != null && sampleElapsedRealtime > 0L &&
            sampleElapsedRealtime <= nowElapsedRealtime

        when {
            transitionDetected && hasUsableSampleTime -> {
                sampleFresh = true
                recoveryRefresh = true
                editor.putLong(KEY_LAST_TRANSITION_ELAPSED_REALTIME, sampleElapsedRealtime!!)
                    .putBoolean(KEY_RECOVERY_REFRESH_PENDING, false)
            }
            transitionDetected -> {
                sampleFresh = false
                editor.putLong(KEY_LAST_TRANSITION_ELAPSED_REALTIME, nowElapsedRealtime)
                    .putBoolean(KEY_RECOVERY_REFRESH_PENDING, true)
                    .putNullableInt(KEY_CURRENT_MA, null)
                    .putNullableFloat(KEY_POWER_WATT, null)
            }
            hasUsableSampleTime && markerValid -> {
                sampleFresh = true
                recoveryRefresh = preferences.getBoolean(KEY_RECOVERY_REFRESH_PENDING, false)
                if (recoveryRefresh) {
                    editor.remove(KEY_LAST_TRANSITION_ELAPSED_REALTIME)
                        .putBoolean(KEY_RECOVERY_REFRESH_PENDING, false)
                }
            }
            hasUsableSampleTime -> sampleFresh = true
            markerValid -> sampleFresh = false
        }
        val safeSnapshot = incoming.copy(
            currentMa = incoming.currentMa.takeIf { sampleFresh },
            powerWatt = incoming.powerWatt.takeIf { sampleFresh }
        )
        editor
            .putNullableInt(KEY_BATTERY_PERCENT, safeSnapshot.batteryPercent)
            .putNullableInt(KEY_CURRENT_MA, safeSnapshot.currentMa)
            .putNullableInt(KEY_VOLTAGE_MV, safeSnapshot.voltageMv)
            .putNullableFloat(KEY_POWER_WATT, safeSnapshot.powerWatt)
            .putNullableFloat(KEY_TEMPERATURE_C, safeSnapshot.temperatureCelsius)
            .putNullableFloat(KEY_SOH_PERCENT, safeSnapshot.sohPercent)
            .putBoolean(KEY_IS_CHARGING, safeSnapshot.isCharging)
            .putBoolean(KEY_POWER_CONNECTED, safeSnapshot.isPowerConnected)
            .putString(KEY_BATTERY_STATUS, safeSnapshot.batteryChargeStatus.name)
            .putBoolean(KEY_CHARGING_STATUS_AVAILABLE, safeSnapshot.isChargingStatusAvailable)
            .putNullableInt(KEY_DESIGN_CAPACITY_MAH, safeSnapshot.designCapacityMah)
            .putNullableLong(KEY_CHARGING_ETA_MINUTES, safeSnapshot.chargingEtaMinutes)
            .putBoolean(KEY_CHARGING_ETA_TRACKING, safeSnapshot.isChargingEtaTracking)
            .putLong(KEY_UPDATED_AT, System.currentTimeMillis())
        if (safeSnapshot.averageDischargeCurrentUpdatedAtMillis != null) {
            safeSnapshot.averageDischargeCurrentMa?.let { editor.putString(KEY_AVERAGE_DISCHARGE_CURRENT_MA, it.toString()) }
                ?: editor.remove(KEY_AVERAGE_DISCHARGE_CURRENT_MA)
            editor.putLong(KEY_AVERAGE_DISCHARGE_CURRENT_AT, safeSnapshot.averageDischargeCurrentUpdatedAtMillis)
        }
        if (sampleFresh) editor.putString(KEY_SPARKLINE, appendSparkline(KEY_SPARKLINE, safeSnapshot.currentMa?.toFloat()).joinToString(","))
        if (sampleFresh) editor.putString(KEY_POWER_SPARKLINE, appendSparkline(KEY_POWER_SPARKLINE, safeSnapshot.powerWatt).joinToString(","))
        editor.putString(KEY_TEMPERATURE_SPARKLINE, appendSparkline(KEY_TEMPERATURE_SPARKLINE, safeSnapshot.temperatureCelsius).joinToString(","))
        editor.putString(KEY_VOLTAGE_SPARKLINE, appendSparkline(KEY_VOLTAGE_SPARKLINE, safeSnapshot.voltageMv?.let { it / 1000f }).joinToString(","))
        editor.apply()
        WidgetRefreshDispatcher.requestRefresh(appContext, safeSnapshot.isCharging, forceImmediate || recoveryRefresh)
    }

    /** Persists the latest stable ETA calculated from the existing foreground sensor stream. */
    fun updateDischargingEta(minutes: Long?) = synchronized(SHARED_LOCK) {
        preferences.edit()
            .putNullableLong(KEY_DISCHARGING_ETA_MINUTES, minutes?.takeIf { it > 0L })
            .putNullableLong(KEY_DISCHARGING_ETA_UPDATED_AT, minutes?.takeIf { it > 0L }?.let { System.currentTimeMillis() })
            .putLong(KEY_UPDATED_AT, System.currentTimeMillis())
            .apply()
        if (WidgetRefreshDispatcher.hasPinnedWidgets(appContext)) {
            WidgetRefreshDispatcher.requestRefresh(appContext, readSnapshot().telemetry.isCharging)
        }
        Unit
    }

    /** Refreshes only Android's sticky battery level/status; sensor metrics remain untouched. */
    fun updateBatteryStatus(
        levelPercent: Int?,
        status: BatteryChargeStatus,
        statusAvailable: Boolean,
        isPowerConnected: Boolean? = null,
        nowElapsedRealtime: Long = SystemClock.elapsedRealtime()
    ) = synchronized(SHARED_LOCK) {
        val hadStatus = preferences.contains(KEY_BATTERY_STATUS)
        val hadConnection = preferences.contains(KEY_POWER_CONNECTED)
        val statusChanged = hadStatus && preferences.getString(KEY_BATTERY_STATUS, null) != status.name
        val connectionChanged = hadConnection && isPowerConnected != null &&
            preferences.getBoolean(KEY_POWER_CONNECTED, false) != isPowerConnected
        val transitionDetected = statusChanged || connectionChanged
        val editor = preferences.edit()
        if (transitionDetected) {
            editor.putLong(KEY_LAST_TRANSITION_ELAPSED_REALTIME, nowElapsedRealtime)
                .putBoolean(KEY_RECOVERY_REFRESH_PENDING, true)
                .putNullableInt(KEY_CURRENT_MA, null)
                .putNullableFloat(KEY_POWER_WATT, null)
        }
        editor.putString(KEY_BATTERY_STATUS, status.name)
            .putBoolean(KEY_CHARGING_STATUS_AVAILABLE, statusAvailable)
            .putLong(KEY_UPDATED_AT, System.currentTimeMillis())
        isPowerConnected?.let { editor.putBoolean(KEY_POWER_CONNECTED, it) }
        editor.putNullableInt(KEY_BATTERY_PERCENT, levelPercent?.takeIf { it in 0..100 })
        editor.apply()
        if (WidgetRefreshDispatcher.hasPinnedWidgets(appContext)) {
            WidgetRefreshDispatcher.requestRefresh(appContext, status == BatteryChargeStatus.CHARGING)
        }
        Unit
    }

    fun touchSnapshotTimestamp(nowMillis: Long = System.currentTimeMillis()) = synchronized(SHARED_LOCK) {
        preferences.edit().putLong(KEY_UPDATED_AT, nowMillis).apply()
    }

    fun updateBenchmark(snapshot: WidgetBenchmarkSnapshot) = synchronized(SHARED_LOCK) {
        preferences.edit()
            .putString(KEY_TOP_CHARGER_NAME, snapshot.topChargerName.orEmpty())
            .putNullableDouble(KEY_TOP_CHARGER_POWER_W, snapshot.topSustainedPowerW)
            .putNullableInt(KEY_TOP_CHARGER_STABILITY, snapshot.stabilityPercent?.takeIf { it in 0..100 })
            .apply()
        WidgetRefreshDispatcher.requestRefresh(appContext, readSnapshot().telemetry.isCharging)
    }

    fun updateStandbyAudit(sleepPercent: Double?) = synchronized(SHARED_LOCK) {
        val safe = sleepPercent?.takeIf { it.isFinite() && it in 0.0..100.0 }?.toFloat()
        preferences.edit().putNullableFloat(KEY_SLEEP_PERCENT, safe).apply()
        WidgetRefreshDispatcher.requestRefresh(appContext, readSnapshot().telemetry.isCharging)
    }

    fun updateTheme(palette: WidgetPalette) = synchronized(SHARED_LOCK) {
        preferences.edit()
            .putInt(KEY_PALETTE_BACKGROUND, palette.background)
            .putInt(KEY_PALETTE_SURFACE, palette.surface)
            .putInt(KEY_PALETTE_FOREGROUND, palette.foreground)
            .putInt(KEY_PALETTE_SECONDARY, palette.secondary)
            .putInt(KEY_PALETTE_ACCENT, palette.accent)
            .putInt(KEY_PALETTE_ACCENT_FOREGROUND, palette.accentForeground)
            .putInt(KEY_PALETTE_POSITIVE, palette.positive)
            .putInt(KEY_PALETTE_CAUTION, palette.caution)
            .putInt(KEY_PALETTE_ANOMALY, palette.anomaly)
            .putInt(KEY_PALETTE_OUTLINE, palette.outline)
            .putBoolean(KEY_PALETTE_DARK, palette.isDark)
            .apply()
        WidgetRefreshDispatcher.requestRefresh(appContext, readSnapshot().telemetry.isCharging)
    }

    fun readSnapshot(): StoredWidgetSnapshot = synchronized(SHARED_LOCK) {
        val fallback = WidgetPalette.fallback()
        StoredWidgetSnapshot(
            telemetry = WidgetTelemetrySnapshot(
                batteryPercent = preferences.getIntOrNull(KEY_BATTERY_PERCENT),
                currentMa = preferences.getIntOrNull(KEY_CURRENT_MA),
                voltageMv = preferences.getIntOrNull(KEY_VOLTAGE_MV),
                powerWatt = preferences.getFloatOrNull(KEY_POWER_WATT),
                temperatureCelsius = preferences.getFloatOrNull(KEY_TEMPERATURE_C),
                sohPercent = preferences.getFloatOrNull(KEY_SOH_PERCENT),
                isCharging = preferences.getBoolean(KEY_IS_CHARGING, false),
                isPowerConnected = preferences.getBoolean(KEY_POWER_CONNECTED, false),
                batteryChargeStatus = preferences.getString(KEY_BATTERY_STATUS, null)?.let { runCatching { com.superdenot.powerguard.domain.model.BatteryChargeStatus.valueOf(it) }.getOrNull() } ?: com.superdenot.powerguard.domain.model.BatteryChargeStatus.UNKNOWN,
                isChargingStatusAvailable = preferences.getBoolean(KEY_CHARGING_STATUS_AVAILABLE, false),
                designCapacityMah = preferences.getIntOrNull(KEY_DESIGN_CAPACITY_MAH),
                chargingEtaMinutes = preferences.getLongOrNull(KEY_CHARGING_ETA_MINUTES),
                isChargingEtaTracking = preferences.getBoolean(KEY_CHARGING_ETA_TRACKING, false),
                averageDischargeCurrentMa = preferences.getDoubleOrNull(KEY_AVERAGE_DISCHARGE_CURRENT_MA),
                averageDischargeCurrentUpdatedAtMillis = preferences.getLongOrNull(KEY_AVERAGE_DISCHARGE_CURRENT_AT),
                dischargingEtaMinutes = preferences.getLongOrNull(KEY_DISCHARGING_ETA_MINUTES),
                dischargingEtaUpdatedAtMillis = preferences.getLongOrNull(KEY_DISCHARGING_ETA_UPDATED_AT),
                sleepPercent = preferences.getFloatOrNull(KEY_SLEEP_PERCENT),
                currentSparklineMa = readSparkline(KEY_SPARKLINE),
                sparklineSamples = mapOf(
                    WidgetMetric.CURRENT_MA.name to readSparkline(KEY_SPARKLINE),
                    WidgetMetric.POWER_W.name to readSparkline(KEY_POWER_SPARKLINE),
                    WidgetMetric.TEMPERATURE_C.name to readSparkline(KEY_TEMPERATURE_SPARKLINE),
                    WidgetMetric.VOLTAGE_V.name to readSparkline(KEY_VOLTAGE_SPARKLINE)
                )
            ).sanitizedForWidget(),
            benchmark = WidgetBenchmarkSnapshot(
                topChargerName = preferences.getString(KEY_TOP_CHARGER_NAME, null)?.takeIf { it.isNotBlank() },
                topSustainedPowerW = preferences.getDoubleOrNull(KEY_TOP_CHARGER_POWER_W),
                stabilityPercent = preferences.getIntOrNull(KEY_TOP_CHARGER_STABILITY)
            ),
            palette = WidgetPalette(
                background = preferences.getInt(KEY_PALETTE_BACKGROUND, fallback.background),
                surface = preferences.getInt(KEY_PALETTE_SURFACE, fallback.surface),
                foreground = preferences.getInt(KEY_PALETTE_FOREGROUND, fallback.foreground),
                secondary = preferences.getInt(KEY_PALETTE_SECONDARY, fallback.secondary),
                accent = preferences.getInt(KEY_PALETTE_ACCENT, fallback.accent),
                accentForeground = preferences.getInt(KEY_PALETTE_ACCENT_FOREGROUND, fallback.accentForeground),
                positive = preferences.getInt(KEY_PALETTE_POSITIVE, fallback.positive),
                caution = preferences.getInt(KEY_PALETTE_CAUTION, fallback.caution),
                anomaly = preferences.getInt(KEY_PALETTE_ANOMALY, fallback.anomaly),
                outline = preferences.getInt(KEY_PALETTE_OUTLINE, fallback.outline),
                isDark = preferences.getBoolean(KEY_PALETTE_DARK, fallback.isDark)
            ),
            updatedAtMillis = preferences.getLong(KEY_UPDATED_AT, 0L)
        )
    }

    private fun appendSparkline(key: String, value: Float?): List<Float> {
        val existing = readSparkline(key)
        return WidgetSparklineBuffer(initialValues = existing).let { buffer ->
            value?.takeIf(Float::isFinite)?.let(buffer::append) ?: buffer.snapshot()
        }
    }

    private fun readSparkline(key: String = KEY_SPARKLINE): List<Float> = preferences.getString(key, null)
        ?.split(',')
        ?.mapNotNull { it.toFloatOrNull()?.takeIf(Float::isFinite) }
        ?.takeLast(WidgetTelemetrySnapshot.MAX_SPARKLINE_SAMPLES)
        ?: emptyList()

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeSnapshot(): Flow<StoredWidgetSnapshot> = callbackFlow {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
            trySend(readSnapshot())
        }
        preferences.registerOnSharedPreferenceChangeListener(listener)
        trySend(readSnapshot())
        awaitClose { preferences.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    private fun SharedPreferences.Editor.putNullableInt(key: String, value: Int?) =
        if (value == null) remove(key) else putInt(key, value)

    private fun SharedPreferences.Editor.putNullableFloat(key: String, value: Float?) =
        if (value == null) remove(key) else putFloat(key, value)

    private fun SharedPreferences.Editor.putNullableLong(key: String, value: Long?) =
        if (value == null) remove(key) else putLong(key, value)

    private fun SharedPreferences.Editor.putNullableDouble(key: String, value: Double?) =
        if (value == null || !value.isFinite()) remove(key) else putString(key, value.toString())

    private fun SharedPreferences.getIntOrNull(key: String): Int? =
        if (contains(key)) getInt(key, 0) else null

    private fun SharedPreferences.getFloatOrNull(key: String): Float? =
        if (contains(key)) getFloat(key, 0f) else null

    private fun SharedPreferences.getLongOrNull(key: String): Long? =
        if (contains(key)) getLong(key, 0L) else null

    private fun SharedPreferences.getDoubleOrNull(key: String): Double? =
        getString(key, null)?.toDoubleOrNull()?.takeIf(Double::isFinite)

    companion object {
        const val PREFERENCES_NAME = "spg_widget_snapshot"
        private const val KEY_BATTERY_PERCENT = "battery_percent"
        private const val KEY_CURRENT_MA = "current_ma"
        private const val KEY_VOLTAGE_MV = "voltage_mv"
        private const val KEY_POWER_WATT = "power_watt"
        private const val KEY_TEMPERATURE_C = "temperature_c"
        private const val KEY_SOH_PERCENT = "soh_percent"
        private const val KEY_IS_CHARGING = "is_charging"
        private const val KEY_POWER_CONNECTED = "power_connected"
        private const val KEY_BATTERY_STATUS = "battery_status"
        private const val KEY_CHARGING_STATUS_AVAILABLE = "charging_status_available"
        private const val KEY_DESIGN_CAPACITY_MAH = "design_capacity_mah"
        private const val KEY_CHARGING_ETA_MINUTES = "charging_eta_minutes"
        private const val KEY_CHARGING_ETA_TRACKING = "charging_eta_tracking"
        private const val KEY_AVERAGE_DISCHARGE_CURRENT_MA = "average_discharge_current_ma"
        private const val KEY_AVERAGE_DISCHARGE_CURRENT_AT = "average_discharge_current_at"
        private const val KEY_DISCHARGING_ETA_MINUTES = "discharging_eta_minutes"
        private const val KEY_DISCHARGING_ETA_UPDATED_AT = "discharging_eta_updated_at"
        private const val KEY_SLEEP_PERCENT = "sleep_percent"
        private const val KEY_SPARKLINE = "current_sparkline"
        private const val KEY_POWER_SPARKLINE = "power_sparkline"
        private const val KEY_TEMPERATURE_SPARKLINE = "temperature_sparkline"
        private const val KEY_VOLTAGE_SPARKLINE = "voltage_sparkline"
        private const val KEY_TOP_CHARGER_NAME = "top_charger_name"
        private const val KEY_TOP_CHARGER_POWER_W = "top_charger_power_w"
        private const val KEY_TOP_CHARGER_STABILITY = "top_charger_stability"
        private const val KEY_UPDATED_AT = "snapshot_updated_at"
        private const val KEY_LAST_TRANSITION_ELAPSED_REALTIME = "last_transition_elapsed_realtime"
        private const val KEY_RECOVERY_REFRESH_PENDING = "recovery_refresh_pending"
        private val SHARED_LOCK = Any()
        private const val KEY_PALETTE_BACKGROUND = "palette_background"
        private const val KEY_PALETTE_SURFACE = "palette_surface"
        private const val KEY_PALETTE_FOREGROUND = "palette_foreground"
        private const val KEY_PALETTE_SECONDARY = "palette_secondary"
        private const val KEY_PALETTE_ACCENT = "palette_accent"
        private const val KEY_PALETTE_ACCENT_FOREGROUND = "palette_accent_foreground"
        private const val KEY_PALETTE_POSITIVE = "palette_positive"
        private const val KEY_PALETTE_CAUTION = "palette_caution"
        private const val KEY_PALETTE_ANOMALY = "palette_anomaly"
        private const val KEY_PALETTE_OUTLINE = "palette_outline"
        private const val KEY_PALETTE_DARK = "palette_dark"
    }
}

data class StoredWidgetSnapshot(
    val telemetry: WidgetTelemetrySnapshot,
    val benchmark: WidgetBenchmarkSnapshot,
    val palette: WidgetPalette,
    val updatedAtMillis: Long = 0L
)
