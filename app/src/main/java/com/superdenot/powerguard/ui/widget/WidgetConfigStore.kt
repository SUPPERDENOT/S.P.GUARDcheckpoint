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
    fun observe(appWidgetId: Int): Flow<WidgetConfig> = dataStore.data.map { decode(it, appWidgetId) }
    suspend fun read(appWidgetId: Int): WidgetConfig = observe(appWidgetId).first()
    suspend fun save(appWidgetId: Int, config: WidgetConfig) {
        require(appWidgetId >= 0)
        val value = config.normalized()
        dataStore.edit { p ->
            p[stringPreferencesKey(key(appWidgetId, "brightness"))] = value.brightnessMode.name
            p[stringPreferencesKey(key(appWidgetId, "accent"))] = value.accentPalette.name
            p[intPreferencesKey(key(appWidgetId, "opacity"))] = value.backgroundOpacityPercent
            p[stringPreferencesKey(key(appWidgetId, "metrics"))] = value.metricOrder.joinToString(",") { it.name }
            p[stringPreferencesKey(key(appWidgetId, "visible_metrics"))] = value.visibleMetrics.joinToString(",") { it.name }
            p[stringPreferencesKey(key(appWidgetId, "sparkline"))] = value.primarySparklineMetric.name
            p[stringPreferencesKey(key(appWidgetId, "tap_action"))] = value.cardTapAction.name
            p[stringPreferencesKey(key(appWidgetId, "frame_style"))] = value.frameStyle.name
        }
    }
    suspend fun delete(appWidgetIds: IntArray) {
        if (appWidgetIds.isEmpty()) return
        dataStore.edit { p -> appWidgetIds.forEach { id ->
            listOf("brightness","accent","opacity","metrics","visible_metrics","sparkline","tap_action","frame_style").forEach { suffix ->
                p.remove(stringPreferencesKey(key(id, suffix))); p.remove(intPreferencesKey(key(id, suffix)))
            }
        } }
    }
    private fun decode(p: Preferences, id: Int): WidgetConfig {
        fun string(suffix: String) = p[stringPreferencesKey(key(id, suffix))]
        return WidgetConfig(
            brightnessMode = enumValueOrDefault(string("brightness"), WidgetBrightnessMode.FOLLOW_APP),
            accentPalette = enumValueOrDefault(string("accent"), WidgetAccentPalette.SYSTEM_DYNAMIC),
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
}
