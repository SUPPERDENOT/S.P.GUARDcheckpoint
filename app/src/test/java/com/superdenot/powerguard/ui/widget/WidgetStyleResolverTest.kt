package com.superdenot.powerguard.ui.widget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetStyleResolverTest {
    private val appPalette = WidgetPalette.fallback()

    @Test fun opacityControlsSurfaceAlphaAndVectorRimPreviewBoundaries() {
        val transparent = WidgetStyleResolver.resolve(WidgetConfig(backgroundOpacityPercent = 0), appPalette, null)
        assertEquals(0, transparent.backgroundAlpha)
        assertTrue(transparent.showThemeRim)
        assertTrue(transparent.requiresDualWallpaperPreview)
        val opaque = WidgetStyleResolver.resolve(WidgetConfig(backgroundOpacityPercent = 100), appPalette, null)
        assertEquals(255, opaque.backgroundAlpha)
        assertTrue(opaque.showThemeRim)
        assertFalse(opaque.requiresDualWallpaperPreview)
    }

    @Test fun darkSurfacesAlwaysUseDeterministicLightPrimaryAndSecondaryText() {
        val darkPalette = appPalette.copy(isDark = true, foreground = 0xFF111111.toInt(), secondary = 0xFF777777.toInt())
        val followApp = WidgetStyleResolver.resolve(WidgetConfig(brightnessMode = WidgetBrightnessMode.FOLLOW_APP), darkPalette, null)
        val explicitDark = WidgetStyleResolver.resolve(WidgetConfig(brightnessMode = WidgetBrightnessMode.DARK), appPalette, null)
        val oled = WidgetStyleResolver.resolve(WidgetConfig(brightnessMode = WidgetBrightnessMode.TRUE_BLACK_OLED), appPalette, null)
        listOf(followApp, explicitDark, oled).forEach {
            assertEquals(0xFFF8FAFC.toInt(), it.palette.foreground)
            assertEquals(0xFFCBD5E1.toInt(), it.palette.secondary)
        }
    }

    @Test fun lightSurfacesAlwaysUseDeterministicDarkPrimaryAndSecondaryText() {
        val lightPalette = appPalette.copy(isDark = false, foreground = 0xFFFFFFFF.toInt(), secondary = 0xFFAAAAAA.toInt())
        val followApp = WidgetStyleResolver.resolve(WidgetConfig(brightnessMode = WidgetBrightnessMode.FOLLOW_APP), lightPalette, null)
        val explicitLight = WidgetStyleResolver.resolve(WidgetConfig(brightnessMode = WidgetBrightnessMode.LIGHT), appPalette, null)
        listOf(followApp, explicitLight).forEach {
            assertEquals(0xFF0F172A.toInt(), it.palette.foreground)
            assertEquals(0xFF334155.toInt(), it.palette.secondary)
        }
    }

    @Test fun lowOpacityLightWallpaperKeepsDarkTextAndHighContrastAccentAtFifteenPercent() {
        val lightPalette = appPalette.copy(isDark = false, foreground = 0xFFFFFFFF.toInt(), secondary = 0xFFAAAAAA.toInt())
        val followApp = WidgetStyleResolver.resolve(
            WidgetConfig(brightnessMode = WidgetBrightnessMode.FOLLOW_APP, accentPalette = WidgetAccentPalette.SPG_CYAN, backgroundOpacityPercent = 15),
            lightPalette,
            null
        )
        val explicitLight = WidgetStyleResolver.resolve(
            WidgetConfig(brightnessMode = WidgetBrightnessMode.LIGHT, accentPalette = WidgetAccentPalette.SPG_CYAN, backgroundOpacityPercent = 15),
            appPalette,
            null
        )
        listOf(followApp, explicitLight).forEach {
            assertEquals(0xFF0F172A.toInt(), it.palette.foreground)
            assertEquals(0xFF334155.toInt(), it.palette.secondary)
            assertEquals(0xFF0369A1.toInt(), it.palette.accent)
            assertEquals(0xFF0369A1.toInt(), it.rimColor)
            assertTrue(it.showThemeRim)
        }
    }

    @Test fun lowOpacityDarkWallpaperUsesHighContrastLightAccent() {
        val resolved = WidgetStyleResolver.resolve(
            WidgetConfig(brightnessMode = WidgetBrightnessMode.FOLLOW_APP, accentPalette = WidgetAccentPalette.SPG_CYAN, backgroundOpacityPercent = 15),
            appPalette.copy(isDark = true),
            null
        )
        assertEquals(0xFFF8FAFC.toInt(), resolved.palette.foreground)
        assertEquals(0xFFCBD5E1.toInt(), resolved.palette.secondary)
        assertEquals(0xFF38BDF8.toInt(), resolved.palette.accent)
    }

    @Test fun themeRimIsIndependentOfOpacityAndCanBeDisabledExplicitly() {
        assertTrue(WidgetStyleResolver.resolve(WidgetConfig(backgroundOpacityPercent = 0), appPalette, null).showThemeRim)
        assertTrue(WidgetStyleResolver.resolve(WidgetConfig(backgroundOpacityPercent = 15), appPalette, null).showThemeRim)
        assertFalse(WidgetStyleResolver.resolve(
            WidgetConfig(backgroundOpacityPercent = 0, frameStyle = WidgetFrameStyle.NONE), appPalette, null
        ).showThemeRim)
    }

    @Test fun lowOpacityAccentThresholdIsStrictlyBelowFortyFivePercent() {
        val light = appPalette.copy(isDark = false)
        assertEquals(WidgetStyleResolver.LOW_OPACITY_ACCENT_LIGHT,
            WidgetStyleResolver.resolve(WidgetConfig(accentPalette = WidgetAccentPalette.SPG_CYAN, backgroundOpacityPercent = 44), light, null).palette.accent)
        assertEquals(WidgetStyleResolver.ELECTRIC_CYAN,
            WidgetStyleResolver.resolve(WidgetConfig(accentPalette = WidgetAccentPalette.SPG_CYAN, backgroundOpacityPercent = 45), light, null).palette.accent)
    }

    @Test fun lowOpacityRimRetainsChosenAccentPaletteWithPolarityAdjustment() {
        val light = appPalette.copy(isDark = false)
        val dark = appPalette.copy(isDark = true)
        assertEquals(0xFF1D4ED8.toInt(), WidgetStyleResolver.resolve(
            WidgetConfig(accentPalette = WidgetAccentPalette.ELECTRIC_COBALT, brightnessMode = WidgetBrightnessMode.LIGHT, backgroundOpacityPercent = 15),
            light, null
        ).rimColor)
        assertEquals(0xFF60A5FA.toInt(), WidgetStyleResolver.resolve(
            WidgetConfig(accentPalette = WidgetAccentPalette.ELECTRIC_COBALT, brightnessMode = WidgetBrightnessMode.DARK, backgroundOpacityPercent = 15),
            dark, null
        ).rimColor)
    }

    @Test fun rimAccentTracksSelectedPaletteWithoutThermalInference() {
        val below = WidgetStyleResolver.resolve(WidgetConfig(), appPalette, 39.9f)
        val atThreshold = WidgetStyleResolver.resolve(WidgetConfig(), appPalette, 40f)
        assertEquals(WidgetStyleResolver.resolveSystemDynamicAccent(appPalette.accent, false), below.rimColor)
        assertEquals(WidgetStyleResolver.resolveSystemDynamicAccent(appPalette.accent, false), atThreshold.rimColor)
    }

    @Test fun allFourFrameStylesResolveWithTheSelectedAccent() {
        listOf(WidgetFrameStyle.THEME_RIM, WidgetFrameStyle.DOUBLE_RIM, WidgetFrameStyle.GRADIENT_RIM, WidgetFrameStyle.NONE).forEach { frame ->
            val resolved = WidgetStyleResolver.resolve(
                WidgetConfig(frameStyle = frame, accentPalette = WidgetAccentPalette.ELECTRIC_COBALT),
                appPalette, null
            )
            assertEquals(frame, resolved.frameStyle)
            assertEquals(frame != WidgetFrameStyle.NONE, resolved.showThemeRim)
            assertEquals(WidgetStyleResolver.ELECTRIC_COBALT, resolved.rimColor)
        }
    }

    @Test fun statusBadgeAccentKeepsReadablePolarityAcrossLightAndDarkPalettes() {
        val light = WidgetStyleResolver.resolve(
            WidgetConfig(brightnessMode = WidgetBrightnessMode.LIGHT, accentPalette = WidgetAccentPalette.SPG_CYAN),
            appPalette, null
        )
        val dark = WidgetStyleResolver.resolve(
            WidgetConfig(brightnessMode = WidgetBrightnessMode.DARK, accentPalette = WidgetAccentPalette.SPG_CYAN),
            appPalette, null
        )
        assertTrue(light.badgeColor != WidgetStyleResolver.ELECTRIC_CYAN)
        assertEquals(WidgetStyleResolver.ELECTRIC_CYAN, dark.badgeColor)
    }

    @Test fun quickSkinPresetsPreserveUnrelatedCardTapConfiguration() {
        val original = WidgetConfig(cardTapAction = WidgetCardTapAction.ANALYSIS)
        val cockpit = WidgetSkinPreset.COCKPIT_GRAPHITE.applyTo(original)
        assertEquals(WidgetBrightnessMode.DARK, cockpit.brightnessMode)
        assertEquals(96, cockpit.backgroundOpacityPercent)
        assertEquals(WidgetCardTapAction.ANALYSIS, cockpit.cardTapAction)
        val stealth = WidgetSkinPreset.STEALTH_GLASS.applyTo(original)
        assertEquals(WidgetBrightnessMode.LIGHT, stealth.brightnessMode)
        assertEquals(15, stealth.backgroundOpacityPercent)
    }

    @Test fun thermalRingColorOverridesChargeStateOnlyAboveFortyDegrees() {
        val charging = com.superdenot.powerguard.domain.model.BatteryChargeStatus.CHARGING
        val discharging = com.superdenot.powerguard.domain.model.BatteryChargeStatus.DISCHARGING
        val chargingGreen = 0xFF10B981.toInt()
        val dischargingCyan = 0xFF38BDF8.toInt()
        assertEquals(chargingGreen, resolveWidgetBatteryRingColor(40f, charging, appPalette.accent))
        assertEquals(chargingGreen, resolveWidgetBatteryRingColor(39.9f, charging, appPalette.accent))
        assertEquals(WidgetStyleResolver.THERMAL_AMBER, resolveWidgetBatteryRingColor(40.1f, charging, appPalette.accent))
        assertEquals(dischargingCyan, resolveWidgetBatteryRingColor(40f, discharging, appPalette.accent))
        assertEquals(dischargingCyan, resolveWidgetBatteryRingColor(39.9f, discharging, appPalette.accent))
        assertEquals(WidgetStyleResolver.THERMAL_AMBER, resolveWidgetBatteryRingColor(40.1f, discharging, appPalette.accent))
    }

    @Test fun providerDefaultsRespectEachWidgetMetricQuota() {
        val hub = WidgetConfig().forProvider(BentoDeckWidgetProvider::class.java.name)
        val strip = WidgetConfig().forProvider(TacticalHudWidgetProvider::class.java.name)
        val tank = WidgetConfig().forProvider(PrecisionTelemetryWidgetProvider::class.java.name)
        val matrix = WidgetConfig().forProvider(TelemetryMatrixWidgetProvider::class.java.name)
        assertEquals(setOf(WidgetMetric.SOH_PERCENT, WidgetMetric.TEMPERATURE_C), hub.visibleMetrics)
        assertEquals(setOf(WidgetMetric.CHARGING_ETA, WidgetMetric.BATTERY_ETA), strip.visibleMetrics)
        assertEquals(setOf(WidgetMetric.TEMPERATURE_C, WidgetMetric.SOH_PERCENT), tank.visibleMetrics)
        assertEquals(4, matrix.visibleMetrics.size)
    }

    @Test fun normalizedConfigDoesNotAutoBackfillAnUncheckedMetric() {
        val config = WidgetConfig(visibleMetrics = setOf(WidgetMetric.TEMPERATURE_C, WidgetMetric.VOLTAGE_V)).normalized()
        assertEquals(setOf(WidgetMetric.TEMPERATURE_C, WidgetMetric.VOLTAGE_V), config.visibleMetrics)
        assertEquals(listOf(WidgetMetric.TEMPERATURE_C, WidgetMetric.VOLTAGE_V), config.orderedVisibleMetrics())
    }

    @Test fun upcomingMetricsRemainExcludedFromActiveMetricOrder() {
        val config = WidgetConfig(
            metricOrder = listOf(WidgetMetric.PEAK_SESSION, WidgetMetric.TEMPERATURE_C, WidgetMetric.POPUP_GUARD_STATUS),
            visibleMetrics = setOf(WidgetMetric.PEAK_SESSION, WidgetMetric.TEMPERATURE_C, WidgetMetric.POPUP_GUARD_STATUS)
        ).normalized()
        assertEquals(listOf(WidgetMetric.TEMPERATURE_C), config.orderedVisibleMetrics())
    }
}
