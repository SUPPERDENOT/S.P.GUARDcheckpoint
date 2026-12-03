package com.superdenot.powerguard.ui.widget

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.widgetConfigDataStore by preferencesDataStore(name = "spg_widget_configs")

/** Per-appWidgetId settings. One application-scoped Preferences DataStore backs all IDs. */
class WidgetConfigStore private constructor(private val dataStore: DataStore<Preferences>) {
    constructor(context: Context) : this(context.applicationContext.widgetConfigDataStore)
    internal constructor(dataStore: DataStore<Preferences>, testOnly: Unit = Unit) : this(dataStore)

    fun observe(appWidgetId: Int): Flow<WidgetConfig> =
        dataStore.data.map { preferences -> decode(preferences, appWidgetId) }

    suspend fun read(appWidgetId: Int): WidgetConfig = observe(appWidgetId).first()

    suspend fun save(appWidgetId: Int, config: WidgetConfig) {
        require(appWidgetId >= 0)
        val value = config.normalized()
        dataStore.edit { preferences ->
            preferences[stringPreferencesKey(key(appWidgetId, "brightness"))] = value.brightnessMode.name
            preferences[stringPreferencesKey(key(appWidgetId, "accent"))] = value.accentPalette.name
            preferences[intPreferencesKey(key(appWidgetId, "opacity"))] = value.backgroundOpacityPercent
            preferences[stringPreferencesKey(key(appWidgetId, "metrics"))] = value.metricOrder.joinToString(",") { it.name }
            preferences[stringPreferencesKey(key(appWidgetId, "sparkline"))] = value.primarySparklineMetric.name
            preferences[stringPreferencesKey(key(appWidgetId, "tap_action"))] = value.cardTapAction.name
        }
    }

    suspend fun delete(appWidgetIds: IntArray) {
        if (appWidgetIds.isEmpty()) return
        dataStore.edit { preferences ->
            appWidgetIds.forEach { id ->
                listOf("brightness", "accent", "opacity", "metrics", "sparkline", "tap_action").forEach { suffix ->
                    preferences.remove(stringPreferencesKey(key(id, suffix)))
                    preferences.remove(intPreferencesKey(key(id, suffix)))
                }
            }
        }
    }

    private fun decode(preferences: Preferences, id: Int): WidgetConfig {
        fun string(suffix: String) = preferences[stringPreferencesKey(key(id, suffix))]
        return WidgetConfig(
            brightnessMode = enumValueOrDefault(string("brightness"), WidgetBrightnessMode.FOLLOW_APP),
            accentPalette = enumValueOrDefault(string("accent"), WidgetAccentPalette.SYSTEM_DYNAMIC),
            backgroundOpacityPercent = preferences[intPreferencesKey(key(id, "opacity"))] ?: 100,
            metricOrder = string("metrics")?.split(',')?.mapNotNull { it.toEnumOrNull<WidgetMetric>() }
                ?.takeIf { it.isNotEmpty() } ?: WidgetMetric.values().toList(),
            primarySparklineMetric = enumValueOrDefault(string("sparkline"), WidgetMetric.CURRENT_MA),
            cardTapAction = enumValueOrDefault(string("tap_action"), WidgetCardTapAction.OVERVIEW)
        ).normalized()
    }

    private inline fun <reified T : Enum<T>> enumValueOrDefault(value: String?, default: T): T =
        value?.toEnumOrNull<T>() ?: default

    private inline fun <reified T : Enum<T>> String.toEnumOrNull(): T? =
        runCatching { enumValueOf<T>(this) }.getOrNull()

    private fun key(id: Int, suffix: String) = "widget_${id}_${suffix}"
}
