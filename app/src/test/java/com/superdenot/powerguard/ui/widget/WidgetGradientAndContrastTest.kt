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
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import com.superdenot.powerguard.PowerGuardTestApplication
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = PowerGuardTestApplication::class, manifest = Config.NONE)
class WidgetGradientAndContrastTest {
    @get:Rule val temporaryFolder = TemporaryFolder()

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
        assertTrue(requiresDualWallpaperPreviews(BentoDeckWidgetProvider::class.java.name, WidgetStyleResolver.resolve(
            WidgetConfig(backgroundOpacityPercent = 100), WidgetPalette.fallback(), null
        )))
    }

}
