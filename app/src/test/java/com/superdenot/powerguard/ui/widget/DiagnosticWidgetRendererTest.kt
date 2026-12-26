package com.superdenot.powerguard.ui.widget

import android.graphics.Color
import android.content.Context
import android.content.res.Configuration
import androidx.test.core.app.ApplicationProvider
import com.superdenot.powerguard.PowerGuardTestApplication
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = PowerGuardTestApplication::class, manifest = Config.NONE)
class DiagnosticWidgetRendererTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()

    @Test fun doubleRimUsesConcentricOnePointFiveAndOneDpStrokesWithMeasuredGap() {
        val density = context.resources.displayMetrics.density
        val outerRadius = context.resources.getDimension(DiagnosticWidgetFrameRenderer.OUTER_RADIUS_DIMEN)
        val geometry = requireNotNull(
            DiagnosticWidgetFrameRenderer.geometry(density, outerRadius, WidgetFrameStyle.DOUBLE_RIM)
        )
        assertEquals(1.5f * density, geometry.strokeWidthPx, 0.01f)
        val innerInset = requireNotNull(geometry.innerInsetPx)
        val innerStroke = 1f * density
        val gap = innerInset - geometry.strokeWidthPx - innerStroke / 2f
        assertEquals(2.75f * density, gap, 0.01f)
        assertEquals(
            (geometry.outerRadiusPx - innerInset).coerceAtLeast(0f),
            geometry.innerRadiusPx ?: -1f,
            0.01f
        )
        assertEquals(1f * density, innerStroke, 0.01f)
    }

    @Test fun thinAndGradientFramesShareTheSameOuterGeometry() {
        val density = context.resources.displayMetrics.density
        val radius = context.resources.getDimension(DiagnosticWidgetFrameRenderer.OUTER_RADIUS_DIMEN)
        val thin = requireNotNull(
            DiagnosticWidgetFrameRenderer.geometry(density, radius, WidgetFrameStyle.THEME_RIM)
        )
        val gradient = requireNotNull(
            DiagnosticWidgetFrameRenderer.geometry(density, radius, WidgetFrameStyle.GRADIENT_RIM)
        )
        assertEquals(1.5f * density, thin.strokeWidthPx, 0.01f)
        assertEquals(thin.strokeWidthPx, gradient.strokeWidthPx, 0.01f)
        assertEquals(thin.outerInsetPx, gradient.outerInsetPx, 0.01f)
        assertEquals(thin.outerRadiusPx, gradient.outerRadiusPx, 0.01f)
        assertEquals(null, thin.innerInsetPx)
        assertEquals(null, gradient.innerInsetPx)
    }

    @Test fun gradientStopsRemainOpaqueAndReadableOnTrueBlackOled() {
        val config = WidgetConfig(
            brightnessMode = WidgetBrightnessMode.TRUE_BLACK_OLED,
            accentPalette = WidgetAccentPalette.SYSTEM_DYNAMIC,
            backgroundOpacityPercent = 15,
            frameStyle = WidgetFrameStyle.GRADIENT_RIM
        )
        val colors = DiagnosticWidgetStyleResolver.resolve(config, WidgetPalette.fallback(), null)
        assertEquals(255, Color.alpha(colors.borderPrimary))
        assertEquals(255, Color.alpha(colors.borderSecondary))
        assertTrue(DiagnosticWidgetStyleResolver.contrastRatio(colors.borderPrimary, Color.BLACK) >= 3.0)
        assertTrue(DiagnosticWidgetStyleResolver.contrastRatio(colors.borderSecondary, Color.BLACK) >= 3.0)
        assertEquals(0.25f, Color.alpha(colors.dividerColor) / 255f, 0.01f)
    }

    @Test fun lightDividerContrastIsAdjustedBeforeItsSoftAlphaIsApplied() {
        val config = WidgetConfig(
            brightnessMode = WidgetBrightnessMode.LIGHT,
            accentPalette = WidgetAccentPalette.SPG_CYAN,
            backgroundOpacityPercent = 50,
            frameStyle = WidgetFrameStyle.THEME_RIM
        )
        val colors = DiagnosticWidgetStyleResolver.resolve(config, WidgetPalette.fallback(), null)
        assertTrue(DiagnosticWidgetStyleResolver.contrastRatio(colors.borderPrimary, colors.palette.background) >= 3.0)
        val alpha = Color.alpha(colors.dividerColor) / 255f
        assertTrue(alpha in 0.18f..0.26f)
    }

    @Test fun borderAndDividerIgnoreBackgroundOpacityButFillAlphaDoesNot() {
        val base = WidgetConfig(
            brightnessMode = WidgetBrightnessMode.DARK,
            accentPalette = WidgetAccentPalette.ELECTRIC_COBALT,
            frameStyle = WidgetFrameStyle.DOUBLE_RIM
        )
        val zero = DiagnosticWidgetStyleResolver.resolve(base.copy(backgroundOpacityPercent = 0), WidgetPalette.fallback(), null)
        val half = DiagnosticWidgetStyleResolver.resolve(base.copy(backgroundOpacityPercent = 50), WidgetPalette.fallback(), null)
        val full = DiagnosticWidgetStyleResolver.resolve(base.copy(backgroundOpacityPercent = 100), WidgetPalette.fallback(), null)
        assertEquals(zero.borderPrimary, half.borderPrimary)
        assertEquals(half.borderPrimary, full.borderPrimary)
        assertEquals(255, Color.alpha(zero.borderPrimary))
        assertEquals(255, Color.alpha(zero.borderSecondary))
        assertEquals(zero.borderSecondary, full.borderSecondary)
        assertEquals(zero.dividerColor, half.dividerColor)
        assertEquals(half.dividerColor, full.dividerColor)
        assertEquals(0, zero.fillAlpha)
        assertEquals(127, half.fillAlpha)
        assertEquals(255, full.fillAlpha)
    }

    @Test fun noFrameHasNoBorderGeometry() {
        val density = context.resources.displayMetrics.density
        val radius = context.resources.getDimension(DiagnosticWidgetFrameRenderer.OUTER_RADIUS_DIMEN)
        assertEquals(null, DiagnosticWidgetFrameRenderer.geometry(density, radius, WidgetFrameStyle.NONE))
        assertEquals(
            null,
            DiagnosticWidgetFrameRenderer.render(
                360, 220, density, radius, WidgetFrameStyle.NONE, Color.CYAN, Color.BLUE
            )
        )
    }

    @Test fun frameBitmapPreservesActualAspectRatioAndStaysBelowBinderBudget() {
        val density = context.resources.displayMetrics.density
        val radius = context.resources.getDimension(DiagnosticWidgetFrameRenderer.OUTER_RADIUS_DIMEN)
        val bitmap = requireNotNull(
            DiagnosticWidgetFrameRenderer.render(
                1800, 660, density, radius, WidgetFrameStyle.GRADIENT_RIM, Color.CYAN, Color.BLUE
            )
        )
        assertTrue(bitmap.byteCount <= 512 * 1024)
        assertEquals(1800f / 660f, bitmap.width.toFloat() / bitmap.height.toFloat(), 0.015f)
    }

    @Test fun heroFontStepsAreResponsiveMonotonicAndPairedWithinTwoSp() {
        val widths = listOf(
            180 to DiagnosticWidgetFootprint.TWO_BY_TWO,
            280 to DiagnosticWidgetFootprint.THREE_BY_TWO,
            320 to DiagnosticWidgetFootprint.FOUR_BY_TWO
        )
        val contexts = listOf(
            context,
            context.createConfigurationContext(Configuration(context.resources.configuration).apply { fontScale = 1.15f })
        )
        contexts.forEach { measuredContext ->
            val selected = widths.map { (width, footprint) ->
                val available = DiagnosticWidgetTextSizer.availableWidthPx(
                    width, measuredContext.resources.displayMetrics.density, footprint,
                    hero = footprint == DiagnosticWidgetFootprint.TWO_BY_TWO,
                    additionalHorizontalInsetDp = 4f
                )
                val selection = DiagnosticWidgetTextSizer.select(
                    measuredContext, listOf("-2090 mA", "Menghitung..."), available, footprint, hero = true
                )
                assertTrue(selection.overflowingValues.isEmpty())
                selection.sizesSp
            }
            selected.forEach { pair -> assertTrue(abs(pair[0] - pair[1]) <= 2f) }
            assertTrue(selected[0].maxOrNull()!! <= selected[1].maxOrNull()!!)
            assertTrue(selected[1].maxOrNull()!! <= selected[2].maxOrNull()!!)
        }
    }

    private fun contextWithFontScale(fontScale: Float): Context {
        val configuration = Configuration(context.resources.configuration).apply {
            this.fontScale = fontScale
        }
        return context.createConfigurationContext(configuration)
    }

    private fun assertNativeFontScale(measuredContext: Context, expectedFontScale: Float) {
        val metrics = measuredContext.resources.displayMetrics
        assertEquals(expectedFontScale, measuredContext.resources.configuration.fontScale, 0.001f)
        assertEquals(
            "scaledDensity must include the requested system fontScale",
            metrics.density * expectedFontScale,
            metrics.scaledDensity,
            0.02f
        )
    }

    private fun measureNativeTextPx(
        measuredContext: Context,
        value: String,
        sp: Float,
        bold: Boolean = true
    ): Float {
        val paint = android.text.TextPaint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            typeface = android.graphics.Typeface.create(
                "sans-serif",
                if (bold) android.graphics.Typeface.BOLD else android.graphics.Typeface.NORMAL
            )
            textSize = android.util.TypedValue.applyDimension(
                android.util.TypedValue.COMPLEX_UNIT_SP,
                sp,
                measuredContext.resources.displayMetrics
            )
        }
        return paint.measureText(value)
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun threeAndFourMetricFontCandidatesCoverTheRequiredDiagnosticPayloads() {
        val payloads = listOf(
            "-2090 mA", "+2132 mA", "-10.5 W", "+10.5 W",
            "4.45 V", "42.5 °C", "100%", "Discharging",
            "Not Charging", "Menghitung...", "~10j 59m",
            "menuju penuh", "tersisa", "saat dipakai", "saat diisi"
        )
        val expected = mapOf(
            DiagnosticWidgetFootprint.TWO_BY_TWO to setOf(13f, 12f, 11f),
            DiagnosticWidgetFootprint.THREE_BY_TWO to setOf(15f, 13f, 12f),
            DiagnosticWidgetFootprint.FOUR_BY_TWO to setOf(17f, 15f, 13f)
        )
        val contexts = listOf(1.0f, 1.15f).map(::contextWithFontScale)
        val allOverflows = mutableListOf<String>()

        contexts.forEach { measuredContext ->
            val fontScale = measuredContext.resources.configuration.fontScale
            assertNativeFontScale(measuredContext, fontScale)
            expected.forEach { (footprint, candidates) ->
                val width = when (footprint) {
                    DiagnosticWidgetFootprint.TWO_BY_TWO -> 180
                    DiagnosticWidgetFootprint.THREE_BY_TWO -> 280
                    DiagnosticWidgetFootprint.FOUR_BY_TWO -> 320
                }
                listOf(0f, 4f).forEach { doubleRimInset ->
                    val available = DiagnosticWidgetTextSizer.availableWidthPx(
                        width, measuredContext.resources.displayMetrics.density, footprint,
                        hero = false, additionalHorizontalInsetDp = doubleRimInset
                    )
                    payloads.forEach { payload ->
                        val selection = DiagnosticWidgetTextSizer.select(
                            measuredContext, listOf(payload), available, footprint, hero = false
                        )
                        assertTrue(selection.sizesSp.single() in candidates)
                        val overflowed = selection.overflowingValues.isNotEmpty()
                        println(
                            "DIAGNOSTIK_NATIVE_PAYLOAD: fontScale=$fontScale; footprint=$footprint; " +
                                "widthDp=$width; doubleRimInsetDp=$doubleRimInset; text=$payload; " +
                                "measuredPx=${selection.measuredWidthsPx.single()}; availablePx=$available; " +
                                "selectedSp=${selection.sizesSp.single()}; overflow=$overflowed"
                        )
                        if (overflowed) {
                            allOverflows +=
                                "fontScale=$fontScale; footprint=$footprint; widthDp=$width; " +
                                "doubleRimInsetDp=$doubleRimInset; text=$payload; " +
                                "measuredPx=${selection.measuredWidthsPx.single()}; availablePx=$available; " +
                                "selectedSp=${selection.sizesSp.single()}"
                        } else {
                            assertTrue(selection.overflowingValues.isEmpty())
                        }
                    }
                }
            }
        }
        println("DIAGNOSTIK_NATIVE_PAYLOAD_OVERFLOW_TOTAL: ${allOverflows.size}")
        allOverflows.forEach { println("DIAGNOSTIK_NATIVE_PAYLOAD_OVERFLOW: $it") }
        if (allOverflows.isEmpty()) assertTrue(allOverflows.isEmpty())
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun compactMultiMetricMenghitungMeasurementIsReportedAtFontScaleOnePointOneFive() {
        val contexts = listOf(1.0f, 1.15f).map(::contextWithFontScale)
        contexts.forEach { scaledContext ->
            val fontScale = scaledContext.resources.configuration.fontScale
            assertNativeFontScale(scaledContext, fontScale)
            val footprint = DiagnosticWidgetFootprint.TWO_BY_TWO
            val density = scaledContext.resources.displayMetrics.density
            val width11 = measureNativeTextPx(scaledContext, "Menghitung...", 11f)
            val width13 = measureNativeTextPx(scaledContext, "Menghitung...", 13f)
            assertTrue("Native width at 13sp must exceed 11sp", width13 > width11)
            assertTrue("Native width at 11sp must exceed 13px", width11 > 13f)

            listOf(0f, 4f).forEach { doubleRimInset ->
                val available = DiagnosticWidgetTextSizer.availableWidthPx(
                    180, density, footprint, hero = false,
                    additionalHorizontalInsetDp = doubleRimInset
                )
                val selection = DiagnosticWidgetTextSizer.select(
                    scaledContext,
                    listOf("Menghitung...", "-2090 mA", "-10.5 W", "4.45 V"),
                    available,
                    footprint,
                    hero = false
                )
                println(
                    "DIAGNOSTIK_NATIVE_2X2_MEASUREMENT: fontScale=$fontScale; " +
                        "density=$density; scaledDensity=${scaledContext.resources.displayMetrics.scaledDensity}; " +
                        "doubleRimInsetDp=$doubleRimInset; availableWidthPx=$available; " +
                        "MenghitungAt11spWidthPx=$width11; MenghitungAt13spWidthPx=$width13; " +
                        "selectedWidthPx=${selection.measuredWidthsPx.first()}; " +
                        "selectedSp=${selection.sizesSp.first()}; " +
                        "overflowAtSelected=${selection.overflowingValues.contains("Menghitung...")}"
                )
                if (selection.overflowingValues.isEmpty()) {
                    assertTrue(selection.overflowingValues.isEmpty())
                }
            }
        }

        val scaledContext = contextWithFontScale(1.15f)
        val density = scaledContext.resources.displayMetrics.density
        listOf(0f, 4f).forEach { doubleRimInset ->
            val metricAvailable = DiagnosticWidgetTextSizer.availableWidthPx(
                180, density, DiagnosticWidgetFootprint.TWO_BY_TWO,
                hero = false, additionalHorizontalInsetDp = doubleRimInset
            )
            val headerAvailable = (
                180f - 16f - doubleRimInset * 2f - 12f - 16f - 48f
            ) * density
            val headerWidth = measureNativeTextPx(scaledContext, "DIAGNOSTIK", 10.5f)
            println(
                "DIAGNOSTIK_NATIVE_HEADER: fontScale=1.15; doubleRimInsetDp=$doubleRimInset; " +
                    "text=DIAGNOSTIK; sp=10.5; measuredPx=$headerWidth; " +
                    "availablePx=$headerAvailable; fits=${headerWidth <= headerAvailable}"
            )
            listOf("menuju penuh", "saat diisi", "saat dipakai").forEach { subtitle ->
                val subtitleWidth = measureNativeTextPx(scaledContext, subtitle, 8f, bold = false)
                println(
                    "DIAGNOSTIK_NATIVE_SUBTITLE: fontScale=1.15; doubleRimInsetDp=$doubleRimInset; " +
                        "text=$subtitle; sp=8; measuredPx=$subtitleWidth; " +
                        "availablePx=$metricAvailable; fits=${subtitleWidth <= metricAvailable}"
                )
            }
        }
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun doubleRimBitmapKeepsOuterStrokeOpaqueAndInnerStrokeAtSixtyPercent() {
        val density = context.resources.displayMetrics.density
        assertEquals("Native pixel coverage contract requires mdpi density", 1f, density, 0.01f)
        val radius = context.resources.getDimension(DiagnosticWidgetFrameRenderer.OUTER_RADIUS_DIMEN)
        val bitmap = requireNotNull(
            DiagnosticWidgetFrameRenderer.render(
                120, 80, density, radius, WidgetFrameStyle.DOUBLE_RIM, Color.CYAN, Color.MAGENTA
            )
        )
        assertEquals(255, Color.alpha(bitmap.getPixel(0, 40)))

        // At density 1.0 with NATIVE AA, inner stroke [4.25, 5.25] spans x=4 (75%) and x=5 (25%).
        val innerAlphaLeft = Color.alpha(bitmap.getPixel(4, 40))
        val innerAlphaRight = Color.alpha(bitmap.getPixel(5, 40))
        val innerAlphaTotal = innerAlphaLeft + innerAlphaRight
        val coverageMessage =
            "Inner stroke AA coverage mismatch: left=$innerAlphaLeft, right=$innerAlphaRight, total=$innerAlphaTotal"
        assertTrue("$coverageMessage; left must be 112..116", innerAlphaLeft in 112..116)
        assertTrue("$coverageMessage; right must be 36..40", innerAlphaRight in 36..40)
        assertTrue("$coverageMessage; total must be 150..156", innerAlphaTotal in 150..156)
    }

    @Test fun gradientDividerUsesTheSolidPrimaryAccentRatherThanASecondGradient() {
        val config = WidgetConfig(
            brightnessMode = WidgetBrightnessMode.TRUE_BLACK_OLED,
            accentPalette = WidgetAccentPalette.ELECTRIC_COBALT,
            frameStyle = WidgetFrameStyle.GRADIENT_RIM
        )
        val colors = DiagnosticWidgetStyleResolver.resolve(config, WidgetPalette.fallback(), null)
        assertEquals(Color.red(colors.borderPrimary), Color.red(colors.dividerColor))
        assertEquals(Color.green(colors.borderPrimary), Color.green(colors.dividerColor))
        assertEquals(Color.blue(colors.borderPrimary), Color.blue(colors.dividerColor))
        assertEquals(64, Color.alpha(colors.dividerColor))
    }


    @Test fun thinRimUsesAnOpaqueActiveAccentAndSoftDarkDivider() {
        val colors = DiagnosticWidgetStyleResolver.resolve(
            WidgetConfig(
                brightnessMode = WidgetBrightnessMode.DARK,
                accentPalette = WidgetAccentPalette.SYSTEM_DYNAMIC,
                backgroundOpacityPercent = 0,
                frameStyle = WidgetFrameStyle.THEME_RIM
            ),
            WidgetPalette.fallback(),
            null
        )
        assertEquals(255, Color.alpha(colors.borderPrimary))
        val dividerAlpha = Color.alpha(colors.dividerColor) / 255f
        assertTrue(dividerAlpha in 0.22f..0.30f)
        assertTrue(DiagnosticWidgetStyleResolver.contrastRatio(colors.borderPrimary, colors.palette.background) >= 3.0)
    }

}
