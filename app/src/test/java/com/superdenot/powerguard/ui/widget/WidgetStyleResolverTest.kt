package com.superdenot.powerguard.ui.widget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetStyleResolverTest {
    private val appPalette = WidgetPalette.fallback()

    @Test
    fun opacityControlsAlphaBezelAndDualPreviewBoundaries() {
        val transparent = WidgetStyleResolver.resolve(
            WidgetConfig(backgroundOpacityPercent = 0), appPalette, null
        )
        assertEquals(0, transparent.backgroundAlpha)
        assertFalse(transparent.showOuterBezel)
        assertTrue(transparent.requiresDualWallpaperPreview)

        val lowOpacity = WidgetStyleResolver.resolve(
            WidgetConfig(backgroundOpacityPercent = 10), appPalette, null
        )
        assertEquals(25, lowOpacity.backgroundAlpha)
        assertFalse(lowOpacity.showOuterBezel)

        val translucent = WidgetStyleResolver.resolve(
            WidgetConfig(backgroundOpacityPercent = 99), appPalette, null
        )
        assertTrue(translucent.showOuterBezel)
        assertTrue(translucent.requiresDualWallpaperPreview)

        val opaque = WidgetStyleResolver.resolve(
            WidgetConfig(backgroundOpacityPercent = 100), appPalette, null
        )
        assertEquals(255, opaque.backgroundAlpha)
        assertTrue(opaque.showOuterBezel)
        assertFalse(opaque.requiresDualWallpaperPreview)
    }

    @Test
    fun lightAndDarkTextPolarityDoesNotDependOnOpacity() {
        val light = WidgetStyleResolver.resolve(
            WidgetConfig(brightnessMode = WidgetBrightnessMode.LIGHT, backgroundOpacityPercent = 0),
            appPalette, null
        )
        val dark = WidgetStyleResolver.resolve(
            WidgetConfig(brightnessMode = WidgetBrightnessMode.DARK, backgroundOpacityPercent = 0),
            appPalette, null
        )
        val oled = WidgetStyleResolver.resolve(
            WidgetConfig(brightnessMode = WidgetBrightnessMode.TRUE_BLACK_OLED),
            appPalette, null
        )
        assertEquals(WidgetStyleResolver.DARK_GRAPHITE, light.palette.foreground)
        assertEquals(WidgetStyleResolver.DARK_GRAPHITE, dark.palette.background)
        assertEquals(0xFFF4F7FB.toInt(), dark.palette.foreground)
        assertEquals(0xFF000000.toInt(), oled.palette.background)
        assertEquals(0xFFFFFFFF.toInt(), oled.palette.foreground)
    }

    @Test
    fun thermalBezelChangesAtFortyCelsiusOnlyWhenVisible() {
        val below = WidgetStyleResolver.resolve(WidgetConfig(), appPalette, 39.9f)
        val atThreshold = WidgetStyleResolver.resolve(WidgetConfig(), appPalette, 40.0f)
        val hidden = WidgetStyleResolver.resolve(
            WidgetConfig(backgroundOpacityPercent = 10), appPalette, 41.0f
        )
        assertEquals(appPalette.accent, below.palette.outline)
        assertEquals(WidgetStyleResolver.THERMAL_AMBER, atThreshold.palette.outline)
        assertFalse(hidden.showOuterBezel)
        assertEquals(appPalette.accent, hidden.palette.outline)
    }
}
