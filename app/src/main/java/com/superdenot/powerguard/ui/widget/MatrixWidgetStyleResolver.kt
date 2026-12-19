package com.superdenot.powerguard.ui.widget

/** Resolves Matrix surface polarity without changing the app-wide theme preference. */
internal object MatrixWidgetStyleResolver {
    fun resolve(theme: MatrixWidgetTheme, appPalette: WidgetPalette): WidgetPalette = when (theme) {
        MatrixWidgetTheme.SYSTEM -> appPalette
        MatrixWidgetTheme.DARK -> appPalette.copy(
            background = 0xFF252923.toInt(), surface = 0xFF343A35.toInt(),
            foreground = 0xFFF8FAFC.toInt(), secondary = 0xFFCBD5E1.toInt(),
            outline = 0xFF94A3B8.toInt(), isDark = true
        )
        MatrixWidgetTheme.LIGHT -> appPalette.copy(
            background = 0xFFF4F0E7.toInt(), surface = 0xFFFFFCF6.toInt(),
            foreground = 0xFF252923.toInt(), secondary = 0xFF62665F.toInt(),
            outline = 0xFF64748B.toInt(), isDark = false
        )
        MatrixWidgetTheme.OLED -> appPalette.copy(
            background = 0xFF000000.toInt(), surface = 0xFF000000.toInt(),
            foreground = 0xFFF8FAFC.toInt(), secondary = 0xFFCBD5E1.toInt(),
            outline = 0xFF94A3B8.toInt(), isDark = true
        )
    }
}
