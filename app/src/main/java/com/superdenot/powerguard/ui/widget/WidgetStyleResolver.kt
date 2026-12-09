package com.superdenot.powerguard.ui.widget

import kotlin.math.pow

/** Pure customization resolver. Foreground polarity is deterministic for the resolved surface. */
data class ResolvedWidgetStyle(
    val palette: WidgetPalette,
    val backgroundAlpha: Int,
    val rimColor: Int,
    val requiresDualWallpaperPreview: Boolean,
    val showThemeRim: Boolean,
    val rimSecondaryColor: Int,
    val badgeColor: Int,
    val frameStyle: WidgetFrameStyle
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
    const val TEXT_LIGHT = 0xFFF8FAFC.toInt()
    const val TEXT_DARK = 0xFF0F172A.toInt()
    const val TEXT_MUTED = 0xFF9EADBE.toInt()
    const val TEXT_SECONDARY = 0xFFCBD5E1.toInt()
    const val TEXT_SECONDARY_LIGHT = 0xFF334155.toInt()
    const val LIGHT_SURFACE_ACCENT_FALLBACK = 0xFF334155.toInt()
    const val TEXT_SLATE = 0xFF64748B.toInt()
    const val LOW_OPACITY_ACCENT_LIGHT = 0xFF0369A1.toInt()
    const val LOW_OPACITY_ACCENT_DARK = 0xFF38BDF8.toInt()
    const val LOW_OPACITY_THRESHOLD_PERCENT = 45
    const val OUTLINE_GRAPHITE = 0xFF34465A.toInt()

    fun resolve(config: WidgetConfig, appPalette: WidgetPalette, temperatureCelsius: Float?): ResolvedWidgetStyle {
        val normalized = config.normalized()
        val base = when (normalized.brightnessMode) {
            WidgetBrightnessMode.FOLLOW_APP -> appPalette.copy(surface = resolveFollowAppSurface(appPalette))
            WidgetBrightnessMode.LIGHT -> appPalette.copy(
                background = 0xFFF4F7FB.toInt(), surface = 0xFFFFFFFF.toInt(),
                foreground = TEXT_DARK, secondary = TEXT_DARK,
                accentForeground = TEXT_DARK, isDark = false
            )
            WidgetBrightnessMode.DARK -> appPalette.copy(
                background = DARK_GRAPHITE, surface = SURFACE_GRAPHITE,
                foreground = TEXT_LIGHT, secondary = TEXT_LIGHT,
                accentForeground = DEEP_GRAPHITE_FOREGROUND, isDark = true
            )
            WidgetBrightnessMode.TRUE_BLACK_OLED -> appPalette.copy(
                background = 0xFF000000.toInt(), surface = 0xFF050505.toInt(),
                foreground = TEXT_LIGHT, secondary = TEXT_LIGHT,
                accentForeground = 0xFF000000.toInt(), isDark = true
            )
        }
        val accent = when (normalized.accentPalette) {
            WidgetAccentPalette.SPG_CYAN -> ELECTRIC_CYAN
            WidgetAccentPalette.ELECTRIC_COBALT -> ELECTRIC_COBALT
            WidgetAccentPalette.SYSTEM_DYNAMIC -> resolveSystemDynamicAccent(appPalette.accent, base.isDark, base.surface)
        }
        val foreground = if (base.isDark) TEXT_LIGHT else TEXT_DARK
        val secondary = if (base.isDark) TEXT_SECONDARY else TEXT_SECONDARY_LIGHT
        val secondaryAccent = when (normalized.accentPalette) {
            WidgetAccentPalette.SPG_CYAN -> 0xFF0EA5E9.toInt()
            WidgetAccentPalette.ELECTRIC_COBALT -> 0xFF60A5FA.toInt()
            WidgetAccentPalette.SYSTEM_DYNAMIC -> appPalette.secondary
        }
        val effectiveAccent = if (normalized.backgroundOpacityPercent < LOW_OPACITY_THRESHOLD_PERCENT) {
            when (normalized.accentPalette) {
                WidgetAccentPalette.SPG_CYAN -> if (base.isDark) LOW_OPACITY_ACCENT_DARK else LOW_OPACITY_ACCENT_LIGHT
                WidgetAccentPalette.ELECTRIC_COBALT -> if (base.isDark) 0xFF60A5FA.toInt() else 0xFF1D4ED8.toInt()
                WidgetAccentPalette.SYSTEM_DYNAMIC -> {
                    if (accent == ELECTRIC_CYAN) {
                        if (base.isDark) LOW_OPACITY_ACCENT_DARK else LOW_OPACITY_ACCENT_LIGHT
                    } else {
                        contrastAdjustedAccent(accent, base.isDark)
                    }
                }
            }
        } else accent
        val resolved = base.copy(
            accent = effectiveAccent,
            foreground = foreground,
            secondary = secondary,
            outline = if (base.isDark) 0xFF94A3B8.toInt() else 0xFF64748B.toInt()
        )
        return ResolvedWidgetStyle(
            palette = resolved,
            backgroundAlpha = (normalized.backgroundOpacityPercent * 255 / 100).coerceIn(0, 255),
            rimColor = effectiveAccent,
            requiresDualWallpaperPreview = normalized.backgroundOpacityPercent < 100,
            showThemeRim = normalized.frameStyle != WidgetFrameStyle.NONE,
            rimSecondaryColor = secondaryAccent,
            badgeColor = if (base.isDark) effectiveAccent else contrastAdjustedAccent(effectiveAccent, false),
            frameStyle = normalized.frameStyle
        )
    }

    /** Theme-keyed canvas tokens keep FOLLOW APP tinted without consulting Android's night-mode flag. */
    internal fun resolveFollowAppSurface(palette: WidgetPalette): Int {
        val accent = palette.accent
        val background = palette.background
        return when {
            accent == 0xFFF472B6.toInt() -> 0xFF281B22.toInt()
            accent == 0xFF34D399.toInt() -> 0xFF11221B.toInt()
            accent == 0xFF9D7BFF.toInt() || accent == 0xFFA78BFA.toInt() -> 0xFF1E1B2E.toInt()
            accent == 0xFF38BDF8.toInt() && background == 0xFF0C1318.toInt() -> 0xFF0F1E28.toInt()
            background == 0xFF000000.toInt() -> 0xFF000000.toInt()
            palette.isDark && (accent == 0xFFE5E5E5.toInt() || accent == 0xFFE4E4E7.toInt()) ->
                0xFF18181B.toInt()
            !palette.isDark && (background == 0xFFF1F5F9.toInt() ||
                background == 0xFFF5F5F4.toInt() || background == 0xFFF8FAFC.toInt()) ->
                0xFFF8FAFC.toInt()
            else -> palette.surface
        }
    }

    /** Resolves SYSTEM_DYNAMIC once for the active card polarity so Gear and frame share a contrast-safe color. */
    internal fun resolveSystemDynamicAccent(
        color: Int,
        darkSurface: Boolean,
        surfaceColor: Int = 0xFFFFFFFF.toInt()
    ): Int {
        if (!darkSurface && contrastRatio(
                relativeLuminance(color),
                relativeLuminance(surfaceColor)
            ) < 3.0
        ) return LIGHT_SURFACE_ACCENT_FALLBACK
        return contrastAdjustedAccent(color, darkSurface)
    }

    internal fun resolveFrameAccent(color: Int, darkSurface: Boolean): Int =
        contrastAdjustedAccent(color, darkSurface)

    private fun contrastAdjustedAccent(color: Int, darkSurface: Boolean): Int {
        val backdrop = if (darkSurface) DARK_WALLPAPER_BACKDROP else LIGHT_WALLPAPER_BACKDROP
        val backdropLuminance = relativeLuminance(backdrop)
        var red = (color ushr 16) and 0xFF
        var green = (color ushr 8) and 0xFF
        var blue = color and 0xFF
        repeat(40) {
            val candidate = (0xFF shl 24) or (red shl 16) or (green shl 8) or blue
            if (contrastRatio(relativeLuminance(candidate), backdropLuminance) >= 3.0) return candidate
            val step = 0.08
            if (darkSurface) {
                red = (red + (255 - red) * step).toInt().coerceIn(0, 255)
                green = (green + (255 - green) * step).toInt().coerceIn(0, 255)
                blue = (blue + (255 - blue) * step).toInt().coerceIn(0, 255)
            } else {
                red = (red * (1.0 - step)).toInt().coerceIn(0, 255)
                green = (green * (1.0 - step)).toInt().coerceIn(0, 255)
                blue = (blue * (1.0 - step)).toInt().coerceIn(0, 255)
            }
        }
        return if (darkSurface) LOW_OPACITY_ACCENT_DARK else LOW_OPACITY_ACCENT_LIGHT
    }

    private fun relativeLuminance(color: Int): Double {
        fun channel(value: Int): Double {
            val srgb = value / 255.0
            return if (srgb <= 0.04045) srgb / 12.92 else ((srgb + 0.055) / 1.055).pow(2.4)
        }
        val red = channel((color ushr 16) and 0xFF)
        val green = channel((color ushr 8) and 0xFF)
        val blue = channel(color and 0xFF)
        return 0.2126 * red + 0.7152 * green + 0.0722 * blue
    }

    private fun contrastRatio(first: Double, second: Double): Double {
        val lighter = maxOf(first, second)
        val darker = minOf(first, second)
        return (lighter + 0.05) / (darker + 0.05)
    }

    fun sparklineSamples(metric: WidgetMetric, snapshot: WidgetTelemetrySnapshot): List<Float> =
        snapshot.sparklineSamples[metric.name].orEmpty()
}

data class WidgetBenchmarkPresentation(val title: String, val detail: String)

object WidgetBenchmarkStateResolver {
    fun resolve(isCharging: Boolean, currentMa: Int?, benchmark: WidgetBenchmarkSnapshot): WidgetBenchmarkPresentation {
        val activelyCharging = isCharging && (currentMa ?: 0) > 0
        if (!activelyCharging) return WidgetBenchmarkPresentation("Siaga Benchmark", "Uji 30d")
        val title = benchmark.topChargerName?.takeIf { it.isNotBlank() }?.let { "#1 $it" } ?: "Charger aktif"
        val detail = benchmark.stabilityPercent?.takeIf { it in 0..100 }
            ?.let { "$it% Stabilitas" } ?: "Stabilitas —"
        return WidgetBenchmarkPresentation(title, detail)
    }
}
