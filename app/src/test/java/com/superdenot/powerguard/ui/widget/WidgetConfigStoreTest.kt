package com.superdenot.powerguard.ui.widget

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class WidgetConfigStoreTest {
    @get:Rule val temporaryFolder = TemporaryFolder()

    @Test
    fun preservesLegacySystemDynamicAccentAndOtherUserSettingsDuringSchemaMigration() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        try {
            val dataStore = PreferenceDataStoreFactory.create(
                scope = scope,
                produceFile = { temporaryFolder.newFile("legacy_widget_configs.preferences_pb") }
            )
            dataStore.edit { preferences ->
                preferences[stringPreferencesKey("widget_404_brightness")] = WidgetBrightnessMode.LIGHT.name
                preferences[stringPreferencesKey("widget_404_accent")] = WidgetAccentPalette.SYSTEM_DYNAMIC.name
                preferences[intPreferencesKey("widget_404_opacity")] = 15
                preferences[stringPreferencesKey("widget_404_frame_style")] = WidgetFrameStyle.DOUBLE_RIM.name
            }
            val store = WidgetConfigStore(dataStore, Unit)
            val migrated = store.read(404)

            assertEquals(WidgetAccentPalette.SYSTEM_DYNAMIC, migrated.accentPalette)
            assertEquals(WidgetBrightnessMode.LIGHT, migrated.brightnessMode)
            assertEquals(15, migrated.backgroundOpacityPercent)
            assertEquals(WidgetFrameStyle.DOUBLE_RIM, migrated.frameStyle)

            val persisted = dataStore.data.first()
            assertEquals(1, persisted[intPreferencesKey("widget_404_schema_version")])
            assertEquals(WidgetAccentPalette.SYSTEM_DYNAMIC.name, persisted[stringPreferencesKey("widget_404_accent")])
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun savingElectricCobaltAfterLegacySystemDynamicMigrationAppliesImmediately() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        try {
            val dataStore = PreferenceDataStoreFactory.create(
                scope = scope,
                produceFile = { temporaryFolder.newFile("accent_save.preferences_pb") }
            )
            dataStore.edit { preferences ->
                preferences[stringPreferencesKey("widget_505_accent")] = WidgetAccentPalette.SYSTEM_DYNAMIC.name
            }
            val store = WidgetConfigStore(dataStore, Unit)
            assertEquals(WidgetAccentPalette.SYSTEM_DYNAMIC, store.read(505).accentPalette)
            store.save(505, store.read(505).copy(accentPalette = WidgetAccentPalette.ELECTRIC_COBALT))
            assertEquals(WidgetAccentPalette.ELECTRIC_COBALT, store.read(505).accentPalette)
        } finally { scope.cancel() }
    }

    @Test
    fun unknownLegacyAccentFallsBackToSystemDynamic() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        try {
            val dataStore = PreferenceDataStoreFactory.create(
                scope = scope,
                produceFile = { temporaryFolder.newFile("unknown_accent.preferences_pb") }
            )
            dataStore.edit { preferences ->
                preferences[stringPreferencesKey("widget_606_accent")] = "UNRECOGNIZED_PALETTE"
            }
            val store = WidgetConfigStore(dataStore, Unit)
            assertEquals(WidgetAccentPalette.SYSTEM_DYNAMIC, store.read(606).accentPalette)
        } finally { scope.cancel() }
    }

    @Test
    fun persistsAndDeletesOnlyTheRequestedWidgetConfiguration() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        try {
            val dataStore = PreferenceDataStoreFactory.create(
                scope = scope,
                produceFile = { temporaryFolder.newFile("spg_widget_configs.preferences_pb") }
            )
            val store = WidgetConfigStore(dataStore, Unit)
            val first = WidgetConfig(
                brightnessMode = WidgetBrightnessMode.DARK,
                accentPalette = WidgetAccentPalette.ELECTRIC_COBALT,
                backgroundOpacityPercent = 37,
                metricOrder = listOf(WidgetMetric.PEAK_SESSION, WidgetMetric.SOH_PERCENT, WidgetMetric.CURRENT_MA, WidgetMetric.POPUP_GUARD_STATUS),
                visibleMetrics = setOf(WidgetMetric.BATTERY_STATUS, WidgetMetric.SOH_PERCENT, WidgetMetric.CURRENT_MA, WidgetMetric.PEAK_SESSION, WidgetMetric.POPUP_GUARD_STATUS),
                primarySparklineMetric = WidgetMetric.POWER_W,
                cardTapAction = WidgetCardTapAction.OFF,
                frameStyle = WidgetFrameStyle.NONE
            )
            val second = WidgetConfig(brightnessMode = WidgetBrightnessMode.LIGHT)
            val gradient = WidgetConfig(
                brightnessMode = WidgetBrightnessMode.LIGHT,
                accentPalette = WidgetAccentPalette.SPG_CYAN,
                backgroundOpacityPercent = 15,
                frameStyle = WidgetFrameStyle.GRADIENT_RIM
            )
            store.save(101, first)
            store.save(202, second)
            store.save(303, gradient)

            assertEquals(first.normalized(), store.read(101))
            assertEquals(WidgetCardTapAction.OFF, store.read(101).cardTapAction)
            assertEquals(WidgetFrameStyle.NONE, store.read(101).frameStyle)
            assertTrue(store.read(101).visibleMetrics.contains(WidgetMetric.PEAK_SESSION))
            assertEquals(listOf(WidgetMetric.SOH_PERCENT, WidgetMetric.CURRENT_MA, WidgetMetric.BATTERY_STATUS), store.read(101).orderedVisibleMetrics())
            assertEquals(second.normalized(), store.read(202))
            assertEquals(gradient.normalized(), store.read(303))
            assertEquals(WidgetFrameStyle.GRADIENT_RIM, store.read(303).frameStyle)

            store.delete(intArrayOf(101))
            assertEquals(WidgetConfig(), store.read(101))
            assertEquals(second.normalized(), store.read(202))
            assertEquals(gradient.normalized(), store.read(303))
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun diagnosticMatrixKeepsPerWidgetMetricOrderTapActionAndScopedCleanup() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        try {
            val dataStore = PreferenceDataStoreFactory.create(
                scope = scope,
                produceFile = { temporaryFolder.newFile("diagnostic_matrix_configs.preferences_pb") }
            )
            val store = WidgetConfigStore(dataStore, Unit)
            val matrix = WidgetConfig(
                metricOrder = listOf(
                    WidgetMetric.BATTERY_ETA,
                    WidgetMetric.CURRENT_MA,
                    WidgetMetric.CHARGING_ETA,
                    WidgetMetric.POWER_W
                ),
                visibleMetrics = setOf(
                    WidgetMetric.BATTERY_ETA,
                    WidgetMetric.CURRENT_MA,
                    WidgetMetric.CHARGING_ETA,
                    WidgetMetric.POWER_W
                ),
                cardTapAction = WidgetCardTapAction.ANALYSIS,
                frameStyle = WidgetFrameStyle.DOUBLE_RIM
            )
            val other = WidgetConfig(
                metricOrder = listOf(WidgetMetric.TEMPERATURE_C, WidgetMetric.VOLTAGE_V),
                visibleMetrics = setOf(WidgetMetric.TEMPERATURE_C, WidgetMetric.VOLTAGE_V),
                cardTapAction = WidgetCardTapAction.CHARGING
            )
            store.save(1201, matrix)
            store.save(1202, other)

            assertEquals(
                listOf(
                    WidgetMetric.BATTERY_ETA,
                    WidgetMetric.CURRENT_MA,
                    WidgetMetric.CHARGING_ETA,
                    WidgetMetric.POWER_W
                ),
                store.read(1201).orderedVisibleMetrics()
            )
            assertEquals(WidgetCardTapAction.ANALYSIS, store.read(1201).cardTapAction)
            assertEquals(WidgetFrameStyle.DOUBLE_RIM, store.read(1201).frameStyle)

            store.delete(intArrayOf(1201))
            assertEquals(WidgetConfig(), store.read(1201))
            assertEquals(other.normalized(), store.read(1202))
        } finally {
            scope.cancel()
        }
    }

}
