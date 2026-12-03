package com.superdenot.powerguard.ui.widget
enum class WidgetBrightnessMode { FOLLOW_APP, LIGHT, DARK, TRUE_BLACK_OLED }
enum class WidgetAccentPalette { SPG_CYAN, ELECTRIC_COBALT, SYSTEM_DYNAMIC }
enum class WidgetMetric(val label: String) {
    BATTERY_STATUS("Status Baterai"), CURRENT_MA("Arus mA"), POWER_W("Daya W"),
    TEMPERATURE_C("Suhu °C"), VOLTAGE_V("Tegangan V"), SOH_PERCENT("SOH %"), DEEP_SLEEP_PERCENT("Deep Sleep %")
}
enum class WidgetCardTapAction(val label: String, val deepLinkValue: String) {
    OVERVIEW("Ringkasan", "overview"), CHARGING("Pengisian", "charging"), ANALYSIS("Analisis", "analysis"),
    POPUP_CHECK("Cek Pop-Up", "popup_detector"), CHARGER_30D("Uji Charger 30d", "charger_benchmark_30d")
}
data class WidgetConfig(
    val brightnessMode: WidgetBrightnessMode = WidgetBrightnessMode.FOLLOW_APP,
    val accentPalette: WidgetAccentPalette = WidgetAccentPalette.SYSTEM_DYNAMIC,
    val backgroundOpacityPercent: Int = 100,
    val metricOrder: List<WidgetMetric> = WidgetMetric.values().toList(),
    // Preserve the established six-metric default; the new battery status is opt-in.
    val visibleMetrics: Set<WidgetMetric> = WidgetMetric.values().filterNot { it == WidgetMetric.BATTERY_STATUS }.toSet(),
    val primarySparklineMetric: WidgetMetric = WidgetMetric.CURRENT_MA,
    val cardTapAction: WidgetCardTapAction = WidgetCardTapAction.OVERVIEW
) {
    fun normalized(): WidgetConfig {
        val order = (metricOrder.distinct() + WidgetMetric.values().filterNot { it in metricOrder }).take(WidgetMetric.values().size)
        val visible = visibleMetrics.intersect(WidgetMetric.values().toSet()).ifEmpty {
            setOf(order.firstOrNull() ?: WidgetMetric.CURRENT_MA)
        }
        return copy(
            backgroundOpacityPercent = backgroundOpacityPercent.coerceIn(0,100),
            metricOrder = order,
            visibleMetrics = visible,
            primarySparklineMetric = primarySparklineMetric.takeIf {
                it in setOf(WidgetMetric.CURRENT_MA,WidgetMetric.POWER_W,WidgetMetric.TEMPERATURE_C,WidgetMetric.VOLTAGE_V)
            } ?: WidgetMetric.CURRENT_MA
        )
    }
    fun orderedVisibleMetrics(): List<WidgetMetric> =
        normalized().let { value -> value.metricOrder.filter { it in value.visibleMetrics } }
}
