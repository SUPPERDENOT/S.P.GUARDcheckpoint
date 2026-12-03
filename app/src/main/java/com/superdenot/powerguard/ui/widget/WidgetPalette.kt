package com.superdenot.powerguard.ui.widget

import androidx.compose.ui.graphics.toArgb
import com.superdenot.powerguard.ui.theme.BasicAppearanceMode
import com.superdenot.powerguard.ui.theme.MonochromeVariant
import com.superdenot.powerguard.ui.theme.ThemePackConfig
import com.superdenot.powerguard.ui.theme.themeColorScheme

/** Resolved palette snapshot; colors are ARGB so the renderer stays independent of Compose. */
data class WidgetPalette(
    val background: Int,
    val surface: Int,
    val foreground: Int,
    val secondary: Int,
    val accent: Int,
    val accentForeground: Int,
    val positive: Int,
    val caution: Int,
    val anomaly: Int,
    val outline: Int,
    val isDark: Boolean
) {
    companion object {
        fun fromTheme(config: ThemePackConfig, systemDark: Boolean): WidgetPalette {
            val scheme = themeColorScheme(config, systemDark)
            val isDark = when (config) {
                is ThemePackConfig.Basic -> when (config.appearanceMode) {
                    BasicAppearanceMode.SYSTEM -> systemDark
                    BasicAppearanceMode.LIGHT -> false
                    BasicAppearanceMode.DARK -> true
                }
                is ThemePackConfig.MidnightViolet,
                is ThemePackConfig.AmoledPure,
                is ThemePackConfig.EvCockpit -> true
                is ThemePackConfig.NordicFrost -> false
                is ThemePackConfig.Monochrome -> config.variant == MonochromeVariant.DARK_CHARCOAL
            }
            return WidgetPalette(
                background = scheme.background.toArgb(),
                surface = scheme.surface.toArgb(),
                foreground = scheme.onSurface.toArgb(),
                secondary = scheme.onSurfaceVariant.toArgb(),
                accent = scheme.primary.toArgb(),
                accentForeground = scheme.onPrimary.toArgb(),
                positive = scheme.secondary.toArgb(),
                caution = scheme.tertiary.toArgb(),
                anomaly = scheme.error.toArgb(),
                outline = scheme.outlineVariant.toArgb(),
                isDark = isDark
            )
        }

        fun fallback(): WidgetPalette = fromTheme(ThemePackConfig.Basic(), systemDark = false)
    }
}
