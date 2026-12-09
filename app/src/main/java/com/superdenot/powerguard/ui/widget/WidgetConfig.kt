package com.superdenot.powerguard.ui.widget

enum class WidgetBrightnessMode { FOLLOW_APP, LIGHT, DARK, TRUE_BLACK_OLED }
enum class WidgetAccentPalette { SPG_CYAN, ELECTRIC_COBALT, SYSTEM_DYNAMIC }
enum class WidgetFrameStyle { THEME_RIM, DOUBLE_RIM, GRADIENT_RIM, NONE }

enum class BentoDeckPreviewMode(val label: String) {
    EMPTY("Kosong"), ONE_TWS("1 TWS"), THREE_DEVICES("3 Perangkat")
}

internal fun showsCompanionMetricsConfiguration(providerClassName: String): Boolean =
    providerClassName == TelemetryMatrixWidgetProvider::class.java.name

internal fun showsBentoPreviewSimulation(providerClassName: String): Boolean =
    providerClassName == BentoDeckWidgetProvider::class.java.name

internal fun requiresDualWallpaperPreviews(providerClassName: String, style: ResolvedWidgetStyle): Boolean =
    providerClassName == BentoDeckWidgetProvider::class.java.name || style.requiresDualWallpaperPreview

enum class WidgetSkinPreset(
    val label: String,
    val brightness: WidgetBrightnessMode,
    val accent: WidgetAccentPalette,
    val opacityPercent: Int
) {
    COCKPIT_GRAPHITE("Cockpit Graphite", WidgetBrightnessMode.DARK, WidgetAccentPalette.SPG_CYAN, 96),
    STEALTH_GLASS("Stealth Glass", WidgetBrightnessMode.LIGHT, WidgetAccentPalette.ELECTRIC_COBALT, 15),
    AMOLED_NIGHT("AMOLED Night", WidgetBrightnessMode.TRUE_BLACK_OLED, WidgetAccentPalette.SPG_CYAN, 100);

    fun applyTo(config: WidgetConfig): WidgetConfig = config.copy(
        brightnessMode = brightness,
        accentPalette = accent,
        backgroundOpacityPercent = opacityPercent
    )
}

enum class WidgetMetric(val label: String) {
    BATTERY_STATUS("Status Baterai"), CURRENT_MA("Arus Baterai"), POWER_W("Daya W"),
    TEMPERATURE_C("Suhu °C"), VOLTAGE_V("Tegangan V"), SOH_PERCENT("SOH %"), DEEP_SLEEP_PERCENT("Deep Sleep %"),
    TIME_REMAINING("Estimasi Waktu"), PEAK_SESSION("Daya Puncak Sesi"), POPUP_GUARD_STATUS("Status Perisai Pop-Up"),
    CHARGING_ETA("Estimasi Penuh"), BATTERY_ETA("Estimasi Pakai");

    companion object {
        val activeMetrics = setOf(BATTERY_STATUS, CURRENT_MA, POWER_W, TEMPERATURE_C, VOLTAGE_V, SOH_PERCENT, DEEP_SLEEP_PERCENT, CHARGING_ETA, BATTERY_ETA)
    }
}

enum class WidgetCardTapAction(val label: String, val deepLinkValue: String) {
    OVERVIEW("Ringkasan", "overview"), CHARGING("Pengisian", "charging"), ANALYSIS("Analisis", "analysis"),
    POPUP_CHECK("Cek Pop-Up", "popup_detector"), CHARGER_30D("Uji Charger 30d", "charger_benchmark_30d"),
    REFRESH_WIDGET("Refresh Widget", "refresh_widget"), OFF("Nonaktif", "off")
}

data class WidgetConfig(
    val brightnessMode: WidgetBrightnessMode = WidgetBrightnessMode.FOLLOW_APP,
    val accentPalette: WidgetAccentPalette = WidgetAccentPalette.SYSTEM_DYNAMIC,
    val backgroundOpacityPercent: Int = 100,
    val metricOrder: List<WidgetMetric> = WidgetMetric.values().toList(),
    val visibleMetrics: Set<WidgetMetric> = WidgetMetric.activeMetrics.filterNot { it == WidgetMetric.BATTERY_STATUS }.toSet(),
    val primarySparklineMetric: WidgetMetric = WidgetMetric.CURRENT_MA,
    val cardTapAction: WidgetCardTapAction = WidgetCardTapAction.OVERVIEW,
    val frameStyle: WidgetFrameStyle = WidgetFrameStyle.THEME_RIM
) {
    fun normalized(): WidgetConfig {
        val order = (metricOrder.distinct() + WidgetMetric.values().filterNot { it in metricOrder }).take(WidgetMetric.values().size)
        val retained = visibleMetrics.intersect(WidgetMetric.values().toSet())
        return copy(
            backgroundOpacityPercent = backgroundOpacityPercent.coerceIn(0, 100),
            frameStyle = frameStyle,
            metricOrder = order,
            visibleMetrics = retained,
            primarySparklineMetric = primarySparklineMetric.takeIf {
                it in setOf(WidgetMetric.CURRENT_MA, WidgetMetric.POWER_W, WidgetMetric.TEMPERATURE_C, WidgetMetric.VOLTAGE_V)
            } ?: WidgetMetric.CURRENT_MA
        )
    }

    fun orderedVisibleMetrics(): List<WidgetMetric> =
        normalized().let { value -> value.metricOrder.filter { it in value.visibleMetrics && it in WidgetMetric.activeMetrics } }
}

/** Provider-specific first-run selections; saved per-widget choices always take precedence. */
fun WidgetConfig.forProvider(providerClassName: String): WidgetConfig {
    if (this != WidgetConfig()) return normalized()
    val preferred = when (providerClassName) {
        BentoDeckWidgetProvider::class.java.name -> listOf(WidgetMetric.SOH_PERCENT, WidgetMetric.TEMPERATURE_C)
        TacticalHudWidgetProvider::class.java.name -> listOf(WidgetMetric.CHARGING_ETA, WidgetMetric.BATTERY_ETA)
        PrecisionTelemetryWidgetProvider::class.java.name -> listOf(WidgetMetric.TEMPERATURE_C, WidgetMetric.SOH_PERCENT)
        TelemetryMatrixWidgetProvider::class.java.name -> listOf(
            WidgetMetric.TEMPERATURE_C, WidgetMetric.VOLTAGE_V, WidgetMetric.CURRENT_MA, WidgetMetric.SOH_PERCENT
        )
        else -> return normalized()
    }
    return copy(
        metricOrder = preferred + WidgetMetric.values().filterNot { it in preferred },
        visibleMetrics = preferred.toSet()
    ).normalized()
}
