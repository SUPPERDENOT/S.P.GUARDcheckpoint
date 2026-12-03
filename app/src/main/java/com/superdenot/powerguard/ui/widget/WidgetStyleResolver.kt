package com.superdenot.powerguard.ui.widget

/** Pure customization resolver. Text polarity is independent from background alpha. */
data class ResolvedWidgetStyle(
    val palette: WidgetPalette,
    val backgroundAlpha: Int,
    val bezelColor: Int,
    val showOuterBezel: Boolean,
    val requiresDualWallpaperPreview: Boolean
)

object WidgetStyleResolver {
    const val LIGHT_WALLPAPER_BACKDROP = 0xFFE5E9F0.toInt()
    const val DARK_WALLPAPER_BACKDROP = 0xFF111820.toInt()
    const val DARK_GRAPHITE = 0xFF0E1420.toInt()
    const val ELECTRIC_CYAN = 0xFF22D3EE.toInt()
    const val ELECTRIC_COBALT = 0xFF2563EB.toInt()
    const val THERMAL_AMBER = 0xFFF59E0B.toInt()
    const val SURFACE_GRAPHITE = 0xFF172231.toInt()
    const val DEEP_GRAPHITE_FOREGROUND = 0xFF07111D.toInt()
    const val TEXT_LIGHT = 0xFFF4F7FB.toInt()
    const val TEXT_MUTED = 0xFF9EADBE.toInt()
    const val TEXT_SECONDARY = 0xFFB8C4D4.toInt()
    const val TEXT_SLATE = 0xFF64748B.toInt()
    const val OUTLINE_GRAPHITE = 0xFF34465A.toInt()

    fun resolve(
        config: WidgetConfig,
        appPalette: WidgetPalette,
        temperatureCelsius: Float?
    ): ResolvedWidgetStyle {
        val normalized = config.normalized()
        val accent = when (normalized.accentPalette) {
            WidgetAccentPalette.SPG_CYAN -> ELECTRIC_CYAN
            WidgetAccentPalette.ELECTRIC_COBALT -> ELECTRIC_COBALT
            WidgetAccentPalette.SYSTEM_DYNAMIC -> appPalette.accent
        }
        val base = when (normalized.brightnessMode) {
            WidgetBrightnessMode.FOLLOW_APP -> appPalette
            WidgetBrightnessMode.LIGHT -> appPalette.copy(
                background = 0xFFF4F7FB.toInt(),
                surface = 0xFFFFFFFF.toInt(),
                foreground = DARK_GRAPHITE,
                secondary = 0xFF465364.toInt(),
                accentForeground = DARK_GRAPHITE,
                isDark = false
            )
            WidgetBrightnessMode.DARK -> appPalette.copy(
                background = DARK_GRAPHITE,
                surface = 0xFF172231.toInt(),
                foreground = 0xFFF4F7FB.toInt(),
                secondary = 0xFFB8C4D4.toInt(),
                accentForeground = 0xFF07111D.toInt(),
                isDark = true
            )
            WidgetBrightnessMode.TRUE_BLACK_OLED -> appPalette.copy(
                background = 0xFF000000.toInt(),
                surface = 0xFF050505.toInt(),
                foreground = 0xFFFFFFFF.toInt(),
                secondary = 0xFFBFC7D1.toInt(),
                accentForeground = 0xFF000000.toInt(),
                isDark = true
            )
        }
        val safeTemperature = temperatureCelsius?.takeIf { it.isFinite() }
        val bezel = if (
            normalized.backgroundOpacityPercent > 10 &&
            safeTemperature != null &&
            safeTemperature >= 40f
        ) THERMAL_AMBER else accent
        val resolved = base.copy(accent = accent)
        return ResolvedWidgetStyle(
            palette = resolved,
            backgroundAlpha = (normalized.backgroundOpacityPercent * 255 / 100).coerceIn(0, 255),
            bezelColor = bezel,
            showOuterBezel = normalized.backgroundOpacityPercent > 10,
            requiresDualWallpaperPreview = normalized.backgroundOpacityPercent < 100
        )
    }

    fun sparklineSamples(metric: WidgetMetric, snapshot: WidgetTelemetrySnapshot): List<Float> =
        snapshot.sparklineSamples[metric.name].orEmpty()
}

data class WidgetBenchmarkPresentation(val title: String, val detail: String)

object WidgetBenchmarkStateResolver {
    fun resolve(
        isCharging: Boolean,
        currentMa: Int?,
        benchmark: WidgetBenchmarkSnapshot
    ): WidgetBenchmarkPresentation {
        val activelyCharging = isCharging && (currentMa ?: 0) > 0
        if (!activelyCharging) return WidgetBenchmarkPresentation("Siaga Benchmark", "Uji 30d")
        val title = benchmark.topChargerName?.takeIf { it.isNotBlank() }?.let { "#1 $it" } ?: "Charger aktif"
        // ChargerProfile exposes stabilityPercent, not a measured efficiency field.
        val detail = benchmark.stabilityPercent?.takeIf { it in 0..100 }
            ?.let { "$it% Stabilitas" } ?: "Stabilitas —"
        return WidgetBenchmarkPresentation(title, detail)
    }
}
