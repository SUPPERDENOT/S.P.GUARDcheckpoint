package com.superdenot.powerguard.ui.widget
import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.MutablePreferences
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
    fun observe(appWidgetId: Int): Flow<WidgetConfig> = dataStore.data.map { decode(it, appWidgetId) }
    suspend fun read(appWidgetId: Int): WidgetConfig {
        require(appWidgetId >= 0)
        val preferences = dataStore.data.first()
        val versionKey = intPreferencesKey(key(appWidgetId, "schema_version"))
        if (preferences[versionKey] == null) {
            val migrated = decode(preferences, appWidgetId)
            dataStore.edit { current ->
                if (current[versionKey] == null) writeConfig(current, appWidgetId, migrated)
            }
            return migrated
        }
        return decode(preferences, appWidgetId)
    }

    suspend fun save(appWidgetId: Int, config: WidgetConfig) {
        require(appWidgetId >= 0)
        dataStore.edit { p -> writeConfig(p, appWidgetId, config.normalized()) }
    }

    private fun writeConfig(p: MutablePreferences, id: Int, value: WidgetConfig) {
        p[stringPreferencesKey(key(id, "brightness"))] = value.brightnessMode.name
        p[stringPreferencesKey(key(id, "accent"))] = value.accentPalette.name
        p[intPreferencesKey(key(id, "opacity"))] = value.backgroundOpacityPercent
        p[stringPreferencesKey(key(id, "metrics"))] = value.metricOrder.joinToString(",") { it.name }
        p[stringPreferencesKey(key(id, "visible_metrics"))] = value.visibleMetrics.joinToString(",") { it.name }
        p[stringPreferencesKey(key(id, "sparkline"))] = value.primarySparklineMetric.name
        p[stringPreferencesKey(key(id, "tap_action"))] = value.cardTapAction.name
        p[stringPreferencesKey(key(id, "frame_style"))] = value.frameStyle.name
        p[intPreferencesKey(key(id, "schema_version"))] = CURRENT_SCHEMA_VERSION
    }
    suspend fun delete(appWidgetIds: IntArray) {
        if (appWidgetIds.isEmpty()) return
        dataStore.edit { p -> appWidgetIds.forEach { id ->
            listOf("brightness","accent","opacity","metrics","visible_metrics","sparkline","tap_action","frame_style","schema_version").forEach { suffix ->
                p.remove(stringPreferencesKey(key(id, suffix))); p.remove(intPreferencesKey(key(id, suffix)))
            }
        } }
    }
    private fun decode(p: Preferences, id: Int): WidgetConfig {
        fun string(suffix: String) = p[stringPreferencesKey(key(id, suffix))]
        val schemaVersion = p[intPreferencesKey(key(id, "schema_version"))] ?: 0
        val storedAccent = string("accent")
        val accent = if (
            schemaVersion < CURRENT_SCHEMA_VERSION &&
            storedAccent == WidgetAccentPalette.SYSTEM_DYNAMIC.name
        ) WidgetAccentPalette.ELECTRIC_COBALT
        else enumValueOrDefault(storedAccent, WidgetAccentPalette.SYSTEM_DYNAMIC)
        return WidgetConfig(
            brightnessMode = enumValueOrDefault(string("brightness"), WidgetBrightnessMode.FOLLOW_APP),
            accentPalette = accent,
            backgroundOpacityPercent = p[intPreferencesKey(key(id, "opacity"))] ?: 100,
            metricOrder = string("metrics")?.split(',')?.mapNotNull { it.toEnumOrNull<WidgetMetric>() }?.takeIf { it.isNotEmpty() } ?: WidgetMetric.values().toList(),
            visibleMetrics = string("visible_metrics")?.split(',')?.mapNotNull { it.toEnumOrNull<WidgetMetric>() }?.toSet() ?: WidgetConfig().visibleMetrics,
            primarySparklineMetric = enumValueOrDefault(string("sparkline"), WidgetMetric.CURRENT_MA),
            cardTapAction = enumValueOrDefault(string("tap_action"), WidgetCardTapAction.OVERVIEW),
            frameStyle = enumValueOrDefault(string("frame_style"), WidgetFrameStyle.THEME_RIM)
        ).normalized()
    }
    private inline fun <reified T : Enum<T>> enumValueOrDefault(value: String?, default: T): T = value?.toEnumOrNull<T>() ?: default
    private inline fun <reified T : Enum<T>> String.toEnumOrNull(): T? = runCatching { enumValueOf<T>(this) }.getOrNull()
    private fun key(id: Int, suffix: String) = "widget_${id}_${suffix}"

    private companion object {
        const val CURRENT_SCHEMA_VERSION = 1
    }
}
