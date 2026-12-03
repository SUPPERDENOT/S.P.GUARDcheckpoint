package com.superdenot.powerguard.data.repository

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.superdenot.powerguard.domain.engine.BatteryMonitorEngine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal val Context.powerGuardDataStore by preferencesDataStore(name = "powerguard_prefs")
internal val Context.batteryMonitoringDataStore by preferencesDataStore(name = "battery_monitoring_prefs")
internal val KEY_DESIGN_CAPACITY = intPreferencesKey("custom_design_capacity_mah")
internal val KEY_BATTERY_MONITORING_ENABLED = booleanPreferencesKey("battery_monitoring_enabled")
internal val KEY_LEGACY_AUTO_MONITORING_ENABLED = booleanPreferencesKey("auto_monitoring_enabled")
private val KEY_LEGACY_MANUAL_MONITORING_SUPPRESSED = booleanPreferencesKey("manual_monitoring_suppressed")

data class DesignCapacitySetting(
    val capacityMah: Int?,
    val isManualOverride: Boolean
)

object DesignCapacitySettings {
    internal fun resolveSetting(
        manualCapacityMah: Int?,
        automaticCapacityMah: Int?
    ): DesignCapacitySetting {
        val manual = manualCapacityMah?.takeIf { it in 1000..20000 }
        val automatic = automaticCapacityMah?.takeIf { it in 1000..15000 }
        return DesignCapacitySetting(
            capacityMah = manual ?: automatic,
            isManualOverride = manual != null
        )
    }

    fun observe(context: Context, engine: BatteryMonitorEngine): Flow<DesignCapacitySetting> =
        context.powerGuardDataStore.data.map { prefs ->
            resolveSetting(
                manualCapacityMah = prefs[KEY_DESIGN_CAPACITY],
                automaticCapacityMah = engine.designCapacityMah
            )
        }

    suspend fun resolve(context: Context, automaticCapacityMah: Int): Int {
        return resolveSetting(
            manualCapacityMah = context.powerGuardDataStore.data.first()[KEY_DESIGN_CAPACITY],
            automaticCapacityMah = automaticCapacityMah
        ).capacityMah ?: 0
    }

    suspend fun saveManual(context: Context, capacityMah: Int) {
        require(capacityMah in 1000..20000)
        context.powerGuardDataStore.edit { it[KEY_DESIGN_CAPACITY] = capacityMah }
    }

    suspend fun useAutomatic(context: Context) {
        context.powerGuardDataStore.edit { it.remove(KEY_DESIGN_CAPACITY) }
    }
}


/**
 * Battery Monitoring uses its own DataStore file so Android backup rules can exclude
 * this safety-critical toggle without excluding unrelated user preferences.
 *
 * Existing installs preserve their old value on an in-place app update. A fresh install
 * (including a reinstall restored from an older backup) defaults OFF and discards the
 * legacy key from powerguard_prefs.
 */
object BatteryMonitoringSettings {
    private val migrationMutex = Mutex()

    internal fun resolveEnabled(currentValue: Boolean?, legacyValue: Boolean?): Boolean =
        currentValue ?: legacyValue ?: false

    internal fun shouldPreserveLegacyValue(firstInstallTime: Long, lastUpdateTime: Long): Boolean =
        firstInstallTime < lastUpdateTime

    internal fun resolveInitialEnabled(
        currentValue: Boolean?,
        legacyValue: Boolean?,
        preserveLegacyValue: Boolean
    ): Boolean = if (preserveLegacyValue) resolveEnabled(currentValue, legacyValue) else false

    internal fun canStartFromBackgroundTrigger(enabled: Boolean, batteryOptimizationIgnored: Boolean): Boolean =
        enabled && batteryOptimizationIgnored

    private fun isInPlaceUpgrade(context: Context): Boolean = runCatching {
        val packageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getPackageInfo(
                context.packageName,
                PackageManager.PackageInfoFlags.of(0L)
            )
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0)
        }
        shouldPreserveLegacyValue(packageInfo.firstInstallTime, packageInfo.lastUpdateTime)
    }.getOrDefault(false)

    internal suspend fun migrateIfNeeded(context: Context, preserveLegacyValue: Boolean) {
        migrationMutex.withLock {
            val current = context.batteryMonitoringDataStore.data.first()
            if (KEY_BATTERY_MONITORING_ENABLED !in current) {
                val legacy = context.powerGuardDataStore.data.first()
                val enabled = resolveInitialEnabled(
                    currentValue = legacy[KEY_BATTERY_MONITORING_ENABLED],
                    legacyValue = legacy[KEY_LEGACY_AUTO_MONITORING_ENABLED],
                    preserveLegacyValue = preserveLegacyValue
                )
                context.batteryMonitoringDataStore.edit {
                    it[KEY_BATTERY_MONITORING_ENABLED] = enabled
                }
            }
            context.powerGuardDataStore.edit { prefs ->
                prefs.remove(KEY_BATTERY_MONITORING_ENABLED)
                prefs.remove(KEY_LEGACY_AUTO_MONITORING_ENABLED)
                prefs.remove(KEY_LEGACY_MANUAL_MONITORING_SUPPRESSED)
            }
        }
    }

    private suspend fun migrateIfNeeded(context: Context) =
        migrateIfNeeded(context, preserveLegacyValue = isInPlaceUpgrade(context))

    fun observe(context: Context): Flow<Boolean> = flow {
        migrateIfNeeded(context)
        emitAll(
            context.batteryMonitoringDataStore.data.map { prefs ->
                prefs[KEY_BATTERY_MONITORING_ENABLED] ?: false
            }
        )
    }

    suspend fun isEnabled(context: Context): Boolean {
        migrateIfNeeded(context)
        return context.batteryMonitoringDataStore.data.first()[KEY_BATTERY_MONITORING_ENABLED] ?: false
    }

    suspend fun setEnabled(context: Context, enabled: Boolean) {
        migrateIfNeeded(context)
        context.batteryMonitoringDataStore.edit { it[KEY_BATTERY_MONITORING_ENABLED] = enabled }
    }
}
