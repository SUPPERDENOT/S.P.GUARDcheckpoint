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
    fun bezelCornerAccentAlwaysFollowsTheSelectedPalette() {
        val below = WidgetStyleResolver.resolve(WidgetConfig(), appPalette, 39.9f)
        val atThreshold = WidgetStyleResolver.resolve(WidgetConfig(), appPalette, 40.0f)
        val hidden = WidgetStyleResolver.resolve(
            WidgetConfig(backgroundOpacityPercent = 10), appPalette, 41.0f
        )
        assertEquals(appPalette.accent, below.bezelColor)
        assertEquals(appPalette.accent, atThreshold.bezelColor)
        assertFalse(hidden.showOuterBezel)
        assertEquals(appPalette.accent, hidden.bezelColor)
    }
    @Test
    fun actionPillColorsFollowBrightnessAccentAndOpacity() {
        val lightCyan = WidgetStyleResolver.resolve(
            WidgetConfig(brightnessMode = WidgetBrightnessMode.LIGHT, accentPalette = WidgetAccentPalette.SPG_CYAN, backgroundOpacityPercent = 15),
            appPalette, null
        )
        assertEquals(0xFF0369A1.toInt(), lightCyan.actionPillBorder)
        assertEquals(0xFF0369A1.toInt(), lightCyan.actionPillContent)
        assertEquals(0xFFE8F6FA.toInt(), lightCyan.actionPillFill)

        val lightCobalt = WidgetStyleResolver.resolve(
            WidgetConfig(brightnessMode = WidgetBrightnessMode.LIGHT, accentPalette = WidgetAccentPalette.ELECTRIC_COBALT),
            appPalette, null
        )
        assertEquals(0xFF1D4ED8.toInt(), lightCobalt.actionPillBorder)
        assertEquals(0xFFEAF0FF.toInt(), lightCobalt.actionPillFill)

        val darkCobalt = WidgetStyleResolver.resolve(
            WidgetConfig(brightnessMode = WidgetBrightnessMode.DARK, accentPalette = WidgetAccentPalette.ELECTRIC_COBALT, backgroundOpacityPercent = 0),
            appPalette, null
        )
        assertEquals(WidgetStyleResolver.ELECTRIC_COBALT, darkCobalt.actionPillBorder)
        assertEquals(WidgetStyleResolver.ELECTRIC_COBALT, darkCobalt.actionPillContent)
        assertTrue((darkCobalt.actionPillFill ushr 24) >= 56)

        val oledCyan = WidgetStyleResolver.resolve(
            WidgetConfig(brightnessMode = WidgetBrightnessMode.TRUE_BLACK_OLED, accentPalette = WidgetAccentPalette.SPG_CYAN, backgroundOpacityPercent = 0),
            appPalette, null
        )
        assertEquals(WidgetStyleResolver.ELECTRIC_CYAN, oledCyan.actionPillBorder)
        assertEquals(WidgetStyleResolver.ELECTRIC_CYAN, oledCyan.actionPillContent)
    }

    @Test
    fun forwardCompatibleMetricsStayHiddenFromLiveMetricOrder() {
        val config = WidgetConfig(
            metricOrder = listOf(WidgetMetric.PEAK_SESSION, WidgetMetric.TEMPERATURE_C, WidgetMetric.POPUP_GUARD_STATUS),
            visibleMetrics = setOf(WidgetMetric.PEAK_SESSION, WidgetMetric.TEMPERATURE_C, WidgetMetric.POPUP_GUARD_STATUS)
        ).normalized()
        assertTrue(WidgetMetric.upcomingMetrics.all { it in config.metricOrder || it in WidgetMetric.values() })
        assertEquals(listOf(WidgetMetric.TEMPERATURE_C), config.orderedVisibleMetrics())
        assertTrue(config.visibleMetrics.contains(WidgetMetric.PEAK_SESSION))
    }

    @Test
    fun quickSkinPresetsApplyExactBrightnessAccentAndOpacity() {
        val original = WidgetConfig(cardTapAction = WidgetCardTapAction.ANALYSIS)
        val cockpit = WidgetSkinPreset.COCKPIT_GRAPHITE.applyTo(original)
        assertEquals(WidgetBrightnessMode.DARK, cockpit.brightnessMode)
        assertEquals(WidgetAccentPalette.SPG_CYAN, cockpit.accentPalette)
        assertEquals(96, cockpit.backgroundOpacityPercent)
        assertEquals(WidgetCardTapAction.ANALYSIS, cockpit.cardTapAction)

        val stealth = WidgetSkinPreset.STEALTH_GLASS.applyTo(original)
        assertEquals(WidgetBrightnessMode.LIGHT, stealth.brightnessMode)
        assertEquals(WidgetAccentPalette.ELECTRIC_COBALT, stealth.accentPalette)
        assertEquals(15, stealth.backgroundOpacityPercent)

        val amoled = WidgetSkinPreset.AMOLED_NIGHT.applyTo(original)
        assertEquals(WidgetBrightnessMode.TRUE_BLACK_OLED, amoled.brightnessMode)
        assertEquals(WidgetAccentPalette.SPG_CYAN, amoled.accentPalette)
        assertEquals(100, amoled.backgroundOpacityPercent)
    }

    @Test
    fun systemDynamicPillUsesTheResolvedApplicationAccent() {
        val dynamic = WidgetStyleResolver.resolve(
            WidgetConfig(brightnessMode = WidgetBrightnessMode.DARK, accentPalette = WidgetAccentPalette.SYSTEM_DYNAMIC, backgroundOpacityPercent = 50),
            appPalette, null
        )
        assertEquals(appPalette.accent, dynamic.actionPillBorder)
        assertEquals(appPalette.accent, dynamic.actionPillContent)
        assertEquals(appPalette.accent, dynamic.bezelColor)
    }

    @Test
    fun systemDynamicLightPillTintUsesTheResolvedAccent() {
        val dynamic = WidgetStyleResolver.resolve(
            WidgetConfig(
                brightnessMode = WidgetBrightnessMode.LIGHT,
                accentPalette = WidgetAccentPalette.SYSTEM_DYNAMIC,
                backgroundOpacityPercent = 0
            ),
            appPalette,
            null
        )
        val cyan = WidgetStyleResolver.resolve(
            WidgetConfig(brightnessMode = WidgetBrightnessMode.LIGHT, accentPalette = WidgetAccentPalette.SPG_CYAN),
            appPalette,
            null
        )
        val cobalt = WidgetStyleResolver.resolve(
            WidgetConfig(brightnessMode = WidgetBrightnessMode.LIGHT, accentPalette = WidgetAccentPalette.ELECTRIC_COBALT),
            appPalette,
            null
        )
        assertEquals(0xFF, dynamic.actionPillFill ushr 24)
        assertTrue(dynamic.actionPillFill != 0xFFFFFFFF.toInt())
        assertTrue(dynamic.actionPillFill != cyan.actionPillFill)
        assertTrue(dynamic.actionPillFill != cobalt.actionPillFill)
        assertEquals(WidgetStyleResolver.ELECTRIC_CYAN, WidgetStyleResolver.resolve(
            WidgetConfig(brightnessMode = WidgetBrightnessMode.DARK, accentPalette = WidgetAccentPalette.SPG_CYAN, backgroundOpacityPercent = 0),
            appPalette,
            null
        ).actionPillContent)
    }

}
