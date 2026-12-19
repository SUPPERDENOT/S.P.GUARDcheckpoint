package com.superdenot.powerguard.ui.widget

import android.content.Context

/** Per-widget Matrix preferences, isolated from other widget providers. */
class MatrixWidgetConfigStore(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    fun read(appWidgetId: Int): MatrixWidgetConfig {
        require(appWidgetId >= 0)
        val prefix = "widget_${appWidgetId}_"
        val theme = preferences.getString(prefix + "theme", null)
            ?.let { raw -> MatrixWidgetTheme.values().firstOrNull { it.name == raw } }
            ?: MatrixWidgetTheme.SYSTEM
        val preset = preferences.getString(prefix + "preset", null)
            ?.let { raw -> MatrixWidgetPreset.values().firstOrNull { it.name == raw } }
            ?: MatrixWidgetPreset.THREE_TO_FOUR
        val metrics = preferences.getString(prefix + "metrics", null)
            ?.split(',')
            ?.mapNotNull { raw -> MatrixMetric.values().firstOrNull { it.name == raw } }
            ?.toSet() ?: MatrixWidgetConfig.DEFAULT_METRICS
        return MatrixWidgetConfig(theme, preset, metrics).normalized()
    }

    fun save(appWidgetId: Int, config: MatrixWidgetConfig) {
        require(appWidgetId >= 0)
        val value = config.normalized()
        preferences.edit()
            .putString("widget_${appWidgetId}_theme", value.theme.name)
            .putString("widget_${appWidgetId}_preset", value.preset.name)
            .putString("widget_${appWidgetId}_metrics", value.orderedMetrics().joinToString(",") { it.name })
            .apply()
    }

    fun delete(appWidgetIds: IntArray) {
        if (appWidgetIds.isEmpty()) return
        preferences.edit().also { editor ->
            appWidgetIds.forEach { id ->
                listOf("theme", "preset", "metrics").forEach { key -> editor.remove("widget_${id}_$key") }
            }
        }.apply()
    }

    companion object { const val PREFERENCES_NAME = "spg_matrix_widget_configs" }
}
