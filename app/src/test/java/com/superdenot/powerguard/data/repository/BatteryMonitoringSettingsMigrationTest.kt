package com.superdenot.powerguard.data.repository

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class, sdk = [34])
class BatteryMonitoringSettingsMigrationTest {
    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    @Before
    fun clearPreferences() {
        runBlocking {
            context.batteryMonitoringDataStore.edit { it.clear() }
            context.powerGuardDataStore.edit { it.clear() }
        }
    }

    @After
    fun cleanPreferences() {
        runBlocking {
            context.batteryMonitoringDataStore.edit { it.clear() }
            context.powerGuardDataStore.edit { it.clear() }
        }
    }

    @Test
    fun freshInstallOrRestoredBackupIgnoresLegacyMonitoringOnValue() = runBlocking {
        context.powerGuardDataStore.edit {
            it[KEY_BATTERY_MONITORING_ENABLED] = true
        }

        BatteryMonitoringSettings.migrateIfNeeded(context, preserveLegacyValue = false)

        assertFalse(BatteryMonitoringSettings.isEnabled(context))
        assertNull(context.powerGuardDataStore.data.first()[KEY_BATTERY_MONITORING_ENABLED])
    }

    @Test
    fun inPlaceUpgradePreservesExistingMonitoringPreference() = runBlocking {
        context.powerGuardDataStore.edit {
            it[KEY_BATTERY_MONITORING_ENABLED] = true
        }

        BatteryMonitoringSettings.migrateIfNeeded(context, preserveLegacyValue = true)

        assertTrue(BatteryMonitoringSettings.isEnabled(context))
        assertNull(context.powerGuardDataStore.data.first()[KEY_BATTERY_MONITORING_ENABLED])
    }

    @Test
    fun installTimestampsDistinguishUpgradeFromFreshReinstall() {
        assertTrue(BatteryMonitoringSettings.shouldPreserveLegacyValue(100L, 200L))
        assertFalse(BatteryMonitoringSettings.shouldPreserveLegacyValue(200L, 200L))
        assertFalse(BatteryMonitoringSettings.shouldPreserveLegacyValue(300L, 200L))
    }

    @Test
    fun freshInstallNeverInheritsLegacyOnFlag() {
        assertFalse(
            BatteryMonitoringSettings.resolveInitialEnabled(
                currentValue = true,
                legacyValue = true,
                preserveLegacyValue = false
            )
        )
    }
}
