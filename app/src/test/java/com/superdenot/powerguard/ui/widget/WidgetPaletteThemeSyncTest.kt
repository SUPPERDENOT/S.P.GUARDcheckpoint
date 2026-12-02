package com.superdenot.powerguard.ui.widget

import androidx.compose.ui.graphics.toArgb
import com.superdenot.powerguard.ui.theme.BasicAppearanceMode
import com.superdenot.powerguard.ui.theme.ThemePackConfig
import com.superdenot.powerguard.ui.theme.themeColorScheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetPaletteThemeSyncTest {
    @Test
    fun basicLightIgnoresDarkSystemSettingAndMatchesApplicationThemeTokens() {
        val config = ThemePackConfig.Basic(appearanceMode = BasicAppearanceMode.LIGHT)
        val palette = WidgetPalette.fromTheme(config, systemDark = true)
        val scheme = themeColorScheme(config, systemDark = true)

        assertFalse(palette.isDark)
        assertEquals(scheme.background.toArgb(), palette.background)
        assertEquals(scheme.surface.toArgb(), palette.surface)
        assertEquals(scheme.primary.toArgb(), palette.accent)
        assertEquals(scheme.onPrimary.toArgb(), palette.accentForeground)
    }

    @Test
    fun basicDarkTracksConfiguredAppearanceAndSystemMode() {
        val explicitDark = WidgetPalette.fromTheme(
            ThemePackConfig.Basic(appearanceMode = BasicAppearanceMode.DARK),
            systemDark = false
        )
        val systemDark = WidgetPalette.fromTheme(
            ThemePackConfig.Basic(appearanceMode = BasicAppearanceMode.SYSTEM),
            systemDark = true
        )
        assertTrue(explicitDark.isDark)
        assertTrue(systemDark.isDark)
        assertNotEquals(explicitDark.background, WidgetPalette.fallback().background)
    }

    @Test
    fun everyStandaloneThemePackResolvesThroughItsActiveMaterialColorScheme() {
        val configs = listOf(
            ThemePackConfig.MidnightViolet(),
            ThemePackConfig.AmoledPure(),
            ThemePackConfig.EvCockpit(),
            ThemePackConfig.NordicFrost(),
            ThemePackConfig.Monochrome()
        )
        configs.forEach { config ->
            val palette = WidgetPalette.fromTheme(config, systemDark = false)
            val scheme = themeColorScheme(config, systemDark = false)
            assertEquals(scheme.background.toArgb(), palette.background)
            assertEquals(scheme.surface.toArgb(), palette.surface)
            assertEquals(scheme.primary.toArgb(), palette.accent)
        }
    }
}
