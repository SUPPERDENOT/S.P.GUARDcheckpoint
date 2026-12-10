package com.superdenot.powerguard.ui.widget

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import com.superdenot.powerguard.PowerGuardTestApplication
import com.superdenot.powerguard.ui.theme.MidnightAccent
import com.superdenot.powerguard.ui.theme.MonochromeVariant
import com.superdenot.powerguard.ui.theme.NordicFrostAccent
import com.superdenot.powerguard.ui.theme.ThemePackConfig
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = PowerGuardTestApplication::class, manifest = Config.NONE)
class WidgetGradientAndContrastTest {
    @get:Rule val temporaryFolder = TemporaryFolder()

    @Test fun systemDynamicFrameUsesApplicationThemeAccentAndAdaptsLightPolarity() {
        val terracotta = 0xFFD96B2B.toInt()
        val dark = WidgetFrameRenderer.resolveAccentColors(WidgetAccentPalette.SYSTEM_DYNAMIC, terracotta, true)
        val light = WidgetFrameRenderer.resolveAccentColors(WidgetAccentPalette.SYSTEM_DYNAMIC, terracotta, false)
        assertEquals(terracotta, dark.primary)
        assertEquals(terracotta, dark.secondary)
        assertEquals(WidgetStyleResolver.resolveSystemDynamicAccent(terracotta, false), light.primary)
        assertEquals(light.primary, light.secondary)
        assertTrue(light.primary != terracotta)
    }

    @Test fun nearWhiteSystemDynamicAccentUsesSharedDarkSlateForLightGearAndFrame() {
        val nearWhite = 0xFFE5E5E5.toInt()
        val lightAppPalette = WidgetPalette.fallback().copy(
            surface = 0xFFFFFFFF.toInt(),
            accent = nearWhite,
            isDark = false
        )
        val resolved = WidgetStyleResolver.resolve(
            WidgetConfig(brightnessMode = WidgetBrightnessMode.FOLLOW_APP, accentPalette = WidgetAccentPalette.SYSTEM_DYNAMIC),
            lightAppPalette,
            null
        )
        assertEquals(0xFF334155.toInt(), resolved.palette.accent)
        val frame = WidgetFrameRenderer.resolveAccentColors(
            WidgetAccentPalette.SYSTEM_DYNAMIC,
            resolved.palette.accent,
            resolved.palette.isDark,
            resolved.palette.surface
        )
        assertEquals(resolved.palette.accent, frame.primary)
        assertEquals(resolved.palette.accent, frame.secondary)

        val explicitCyan = WidgetStyleResolver.resolve(
            WidgetConfig(brightnessMode = WidgetBrightnessMode.LIGHT, accentPalette = WidgetAccentPalette.SPG_CYAN),
            lightAppPalette,
            null
        )
        val explicitCobalt = WidgetStyleResolver.resolve(
            WidgetConfig(brightnessMode = WidgetBrightnessMode.LIGHT, accentPalette = WidgetAccentPalette.ELECTRIC_COBALT),
            lightAppPalette,
            null
        )
        assertEquals(WidgetStyleResolver.ELECTRIC_CYAN, explicitCyan.palette.accent)
        assertEquals(WidgetStyleResolver.ELECTRIC_COBALT, explicitCobalt.palette.accent)
    }

    @Test fun followAppNearWhiteAccentUsesTheActualLightSurfaceForGearAndFrame() {
        val nearWhite = 0xFFE5E5E5.toInt()
        val lightSurface = 0xFFF1F5F9.toInt()
        val palette = WidgetPalette.fallback().copy(surface = lightSurface, accent = nearWhite, isDark = false)
        val resolved = WidgetStyleResolver.resolve(
            WidgetConfig(brightnessMode = WidgetBrightnessMode.FOLLOW_APP, accentPalette = WidgetAccentPalette.SYSTEM_DYNAMIC),
            palette,
            null
        )
        assertEquals(0xFF334155.toInt(), resolved.palette.accent)
        val frame = WidgetFrameRenderer.resolveAccentColors(WidgetAccentPalette.SYSTEM_DYNAMIC, resolved.palette.accent, resolved.palette.isDark, resolved.palette.surface)
        assertEquals(0xFF334155.toInt(), frame.primary)
        assertEquals(0xFF334155.toInt(), frame.secondary)
    }
    @Test fun explicitFramePalettesKeepApprovedDarkAndLightAccentVariants() {
        val cyanDark = WidgetFrameRenderer.resolveAccentColors(WidgetAccentPalette.SPG_CYAN, 0xFFD96B2B.toInt(), true)
        val cobaltDark = WidgetFrameRenderer.resolveAccentColors(WidgetAccentPalette.ELECTRIC_COBALT, 0xFFD96B2B.toInt(), true)
        assertEquals(0xFF22D3EE.toInt(), cyanDark.primary)
        assertEquals(0xFF0284C7.toInt(), cyanDark.secondary)
        assertEquals(0xFF3B82F6.toInt(), cobaltDark.primary)
        assertEquals(WidgetStyleResolver.resolveFrameAccent(0xFF1D4ED8.toInt(), true), cobaltDark.secondary)
        val cyanLight = WidgetFrameRenderer.resolveAccentColors(WidgetAccentPalette.SPG_CYAN, 0xFFD96B2B.toInt(), false)
        val cobaltLight = WidgetFrameRenderer.resolveAccentColors(WidgetAccentPalette.ELECTRIC_COBALT, 0xFFD96B2B.toInt(), false)
        assertEquals(WidgetStyleResolver.resolveFrameAccent(0xFF22D3EE.toInt(), false), cyanLight.primary)
        assertEquals(WidgetStyleResolver.resolveFrameAccent(0xFF3B82F6.toInt(), false), cobaltLight.primary)
        assertEquals(WidgetStyleResolver.resolveFrameAccent(0xFF1D4ED8.toInt(), false), cobaltLight.secondary)
    }

    @Test fun doubleAndGradientRimsUseDistinctStrokeGeometry() {
        val double = WidgetFrameRenderer.geometry(320, 180, 1f, WidgetFrameStyle.DOUBLE_RIM)!!
        assertEquals(1.25f, double.strokeWidthPx, 0.01f)
        assertEquals(0.625f, double.outerInsetPx, 0.01f)
        assertEquals(2.5f, double.innerInsetPx!!, 0.01f)
        assertEquals(1f, double.innerStrokeWidthPx!!, 0.01f)
        val gradient = WidgetFrameRenderer.geometry(320, 180, 1f, WidgetFrameStyle.GRADIENT_RIM)!!
        assertEquals(1.75f, gradient.strokeWidthPx, 0.01f)
        assertNull(gradient.innerInsetPx)
        assertNull(gradient.innerStrokeWidthPx)
    }

    @Test fun gradientRimPersistsAndRetainsBothThemeColorStops() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        try {
            val dataStore = PreferenceDataStoreFactory.create(
                scope = scope,
                produceFile = { temporaryFolder.newFile("gradient_widget.preferences_pb") }
            )
            val store = WidgetConfigStore(dataStore, Unit)
            val config = WidgetConfig(
                brightnessMode = WidgetBrightnessMode.LIGHT,
                accentPalette = WidgetAccentPalette.SPG_CYAN,
                backgroundOpacityPercent = 15,
                frameStyle = WidgetFrameStyle.GRADIENT_RIM
            )
            store.save(901, config)
            assertEquals(config.normalized(), store.read(901))
            assertEquals(WidgetFrameStyle.GRADIENT_RIM, store.read(901).frameStyle)

            val resolved = WidgetStyleResolver.resolve(config, WidgetPalette.fallback(), null)
            assertEquals(WidgetStyleResolver.LOW_OPACITY_ACCENT_LIGHT, resolved.rimColor)
            assertEquals(0xFF0EA5E9.toInt(), resolved.rimSecondaryColor)
            assertNotNull(
                WidgetFrameRenderer.render(
                    320, 180, 1f, WidgetFrameStyle.GRADIENT_RIM,
                    resolved.rimColor, resolved.rimSecondaryColor
                )
            )
        } finally {
            scope.cancel()
        }
    }

    @Test fun lightWallpaperRemainsLegibleAtLowOpacityAndZeroOpacityHasNoRimDots() {
        val lightPalette = WidgetPalette.fallback().copy(
            isDark = false,
            foreground = 0xFFFFFFFF.toInt(),
            secondary = 0xFFAAAAAA.toInt()
        )
        val lowOpacity = WidgetStyleResolver.resolve(
            WidgetConfig(
                brightnessMode = WidgetBrightnessMode.LIGHT,
                accentPalette = WidgetAccentPalette.SPG_CYAN,
                backgroundOpacityPercent = 15,
                frameStyle = WidgetFrameStyle.GRADIENT_RIM
            ),
            lightPalette,
            null
        )
        assertEquals(38, lowOpacity.backgroundAlpha)
        assertEquals(WidgetStyleResolver.TEXT_DARK, lowOpacity.palette.foreground)
        assertEquals(WidgetStyleResolver.TEXT_SECONDARY_LIGHT, lowOpacity.palette.secondary)
        assertEquals(WidgetStyleResolver.LOW_OPACITY_ACCENT_LIGHT, lowOpacity.palette.accent)
        assertTrue(lowOpacity.showThemeRim)

        val transparent = WidgetStyleResolver.resolve(
            WidgetConfig(backgroundOpacityPercent = 0, frameStyle = WidgetFrameStyle.NONE),
            lightPalette,
            null
        )
        assertEquals(0, transparent.backgroundAlpha)
        assertFalse(transparent.showThemeRim)
        assertEquals(
            null,
            WidgetFrameRenderer.render(320, 180, 1f, WidgetFrameStyle.NONE, 0xFF22D3EE.toInt(), 0xFF60A5FA.toInt())
        )
    }

    @Test fun stealthGlassPreviewPolarityKeepsDarkAndLightWallpapersReadable() {
        val stealth = WidgetSkinPreset.STEALTH_GLASS.applyTo(WidgetConfig())
        val darkBackdrop = WidgetPalette.fallback().copy(
            background = WidgetStyleResolver.DARK_WALLPAPER_BACKDROP,
            surface = WidgetStyleResolver.DARK_GRAPHITE,
            foreground = WidgetStyleResolver.TEXT_LIGHT,
            secondary = WidgetStyleResolver.TEXT_SECONDARY,
            isDark = true
        )
        val lightBackdrop = WidgetPalette.fallback().copy(
            background = WidgetStyleResolver.LIGHT_WALLPAPER_BACKDROP,
            surface = 0xFFFFFFFF.toInt(),
            foreground = WidgetStyleResolver.TEXT_DARK,
            secondary = WidgetStyleResolver.TEXT_SECONDARY_LIGHT,
            isDark = false
        )
        val dark = WidgetStyleResolver.resolve(
            stealth.copy(brightnessMode = WidgetBrightnessMode.FOLLOW_APP), darkBackdrop, null
        )
        val light = WidgetStyleResolver.resolve(
            stealth.copy(brightnessMode = WidgetBrightnessMode.LIGHT), lightBackdrop, null
        )
        assertEquals(WidgetStyleResolver.TEXT_LIGHT, dark.palette.foreground)
        assertEquals(WidgetStyleResolver.TEXT_DARK, light.palette.foreground)
        assertEquals(WidgetStyleResolver.TEXT_SECONDARY, dark.palette.secondary)
        assertEquals(WidgetStyleResolver.TEXT_SECONDARY_LIGHT, light.palette.secondary)
        val defaultBento = WidgetStyleResolver.resolve(WidgetConfig(), WidgetPalette.fallback(), null)
        val stealthBento = WidgetStyleResolver.resolve(
            WidgetSkinPreset.STEALTH_GLASS.applyTo(WidgetConfig()), WidgetPalette.fallback(), null
        )
        assertFalse(requiresDualWallpaperPreviews(BentoDeckWidgetProvider::class.java.name, defaultBento))
        assertTrue(requiresDualWallpaperPreviews(BentoDeckWidgetProvider::class.java.name, stealthBento))
    }


    @Test
    fun followAppUsesTintedThemeCanvasTokensIndependentOfSystemNightMode() {
        val cases = listOf(
            ThemePackConfig.MidnightViolet(midnightAccent = MidnightAccent.PINK) to 0xFF281B22.toInt(),
            ThemePackConfig.MidnightViolet(midnightAccent = MidnightAccent.GREEN) to 0xFF11221B.toInt(),
            ThemePackConfig.MidnightViolet(midnightAccent = MidnightAccent.VIOLET) to 0xFF1E1B2E.toInt(),
            ThemePackConfig.MidnightViolet(midnightAccent = MidnightAccent.CYAN) to 0xFF0F1E28.toInt(),
            ThemePackConfig.AmoledPure() to 0xFF000000.toInt(),
            ThemePackConfig.Monochrome(MonochromeVariant.DARK_CHARCOAL) to 0xFF18181B.toInt(),
            ThemePackConfig.Monochrome(MonochromeVariant.LIGHT_PAPER) to 0xFFF8FAFC.toInt(),
            ThemePackConfig.NordicFrost(NordicFrostAccent.COBALT_STEEL) to 0xFFF8FAFC.toInt()
        )
        cases.forEach { (theme, expectedSurface) ->
            val paletteDay = WidgetPalette.fromTheme(theme, systemDark = false)
            val paletteNight = WidgetPalette.fromTheme(theme, systemDark = true)
            val config = WidgetConfig(brightnessMode = WidgetBrightnessMode.FOLLOW_APP)
            val resolvedDay = WidgetStyleResolver.resolve(config, paletteDay, null)
            val resolvedNight = WidgetStyleResolver.resolve(config, paletteNight, null)
            assertEquals(expectedSurface, resolvedDay.palette.surface)
            assertEquals(expectedSurface, resolvedNight.palette.surface)
            assertEquals(resolvedDay.palette.surface, resolvedNight.palette.surface)
        }
    }

}
