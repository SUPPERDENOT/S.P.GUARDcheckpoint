package com.superdenot.powerguard.ui.widget

enum class MatrixWidgetTheme(val label: String) {
    SYSTEM("System"), DARK("Dark"), LIGHT("Light"), OLED("OLED")
}
enum class MatrixWidgetPreset(val label: String) {
    TWO("2 metrik"), THREE_TO_FOUR("3–4 metrik")
}
enum class MatrixMetric(val label: String) {
    BATTERY_STATUS("Status Baterai"), CURRENT_MA("Arus Baterai"), POWER_W("Daya"),
    TEMPERATURE_C("Suhu"), VOLTAGE_V("Tegangan"), SOH_PERCENT("SOH"),
    DEEP_SLEEP_PERCENT("Deep Sleep"), CHARGING_ETA("Estimasi Penuh"), BATTERY_ETA("Estimasi Pakai")
}
data class MatrixWidgetConfig(
    val theme: MatrixWidgetTheme = MatrixWidgetTheme.SYSTEM,
    val preset: MatrixWidgetPreset = MatrixWidgetPreset.THREE_TO_FOUR,
    val visibleMetrics: Set<MatrixMetric> = DEFAULT_METRICS
) {
    fun normalized(): MatrixWidgetConfig {
        val selected = visibleMetrics.intersect(MatrixMetric.values().toSet()) + REQUIRED_METRICS
        if (preset == MatrixWidgetPreset.TWO) return copy(visibleMetrics = REQUIRED_METRICS)
        val ordered = MatrixMetric.values().filter { it in selected }.toMutableList()
        if (ordered.size < 3) ordered.add(MatrixMetric.TEMPERATURE_C)
        return copy(visibleMetrics = ordered.distinct().take(4).toSet())
    }
    fun orderedMetrics(): List<MatrixMetric> =
        normalized().let { config -> MatrixMetric.values().filter { it in config.visibleMetrics } }
    companion object {
        val REQUIRED_METRICS = setOf(MatrixMetric.BATTERY_STATUS, MatrixMetric.CURRENT_MA)
        val DEFAULT_METRICS = REQUIRED_METRICS + setOf(MatrixMetric.TEMPERATURE_C, MatrixMetric.VOLTAGE_V)
    }
}
