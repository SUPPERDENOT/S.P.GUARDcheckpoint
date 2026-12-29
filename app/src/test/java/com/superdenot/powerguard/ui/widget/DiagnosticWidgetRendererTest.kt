package com.superdenot.powerguard.ui.widget

import android.graphics.Color
import android.content.Context
import android.content.res.Configuration
import android.view.LayoutInflater
import android.widget.TextView
import android.widget.LinearLayout
import android.util.TypedValue
import android.view.ViewGroup
import androidx.test.core.app.ApplicationProvider
import com.superdenot.powerguard.PowerGuardTestApplication
import com.superdenot.powerguard.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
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
    fun allDiagnosticFootprintsKeepValuePayloadsInsideNativeTextBounds() {
        val commonPayloads = listOf(
            "-2090 mA", "+2132 mA", "-10.5 W", "+10.5 W",
            "4.45 V", "42.5 °C", "100%", "Discharging",
            "Not Charging", "~10j 59m"
        )
        val compactPayloads = commonPayloads + "Hitung…"
        val widePayloads = commonPayloads + "Menghitung..."
        val expectedCandidates = mapOf(
            DiagnosticWidgetFootprint.TWO_BY_TWO to setOf(13f, 12f, 11f, 10f),
            DiagnosticWidgetFootprint.THREE_BY_TWO to setOf(15f, 13f, 12f),
            DiagnosticWidgetFootprint.FOUR_BY_TWO to setOf(17f, 15f, 13f)
        )
        val dimensions = listOf(
            DiagnosticWidgetFootprint.TWO_BY_TWO to 180,
            DiagnosticWidgetFootprint.THREE_BY_TWO to 280,
            DiagnosticWidgetFootprint.FOUR_BY_TWO to 320
        )
        val overflows = mutableListOf<String>()

        listOf(1.0f, 1.15f).map(::contextWithFontScale).forEach { measuredContext ->
            val fontScale = measuredContext.resources.configuration.fontScale
            assertNativeFontScale(measuredContext, fontScale)
            dimensions.forEach { (footprint, widthDp) ->
                val payloads = if (footprint == DiagnosticWidgetFootprint.TWO_BY_TWO) compactPayloads else widePayloads
                listOf(0f, 4f).forEach { rimInsetDp ->
                    val available = DiagnosticWidgetTextSizer.availableWidthPx(
                        widthDp, measuredContext.resources.displayMetrics.density, footprint,
                        hero = false, additionalHorizontalInsetDp = rimInsetDp
                    )
                    payloads.forEach { payload ->
                        val selection = DiagnosticWidgetTextSizer.select(
                            measuredContext, listOf(payload), available, footprint, hero = false
                        )
                        assertTrue(
                            "Unexpected candidate for $footprint / $payload: ${selection.sizesSp}",
                            selection.sizesSp.single() in expectedCandidates.getValue(footprint)
                        )
                        val measured = selection.measuredWidthsPx.single()
                        val overflow = selection.overflowingValues.isNotEmpty()
                        println(
                            "DIAGNOSTIK_NATIVE_VALUE: fontScale=$fontScale; footprint=$footprint; " +
                                "widthDp=$widthDp; rimInsetDp=$rimInsetDp; text=$payload; " +
                                "selectedSp=${selection.sizesSp.single()}; measuredPx=$measured; " +
                                "availablePx=$available; overflow=$overflow"
                        )
                        if (overflow) {
                            overflows += "$footprint/$fontScale/rim=$rimInsetDp/$payload " +
                                "measured=$measured available=$available sp=${selection.sizesSp.single()}"
                        }
                    }
                }
            }
        }
        println("DIAGNOSTIK_NATIVE_VALUE_OVERFLOW_TOTAL: ${overflows.size}")
        overflows.forEach { println("DIAGNOSTIK_NATIVE_VALUE_OVERFLOW: $it") }
        assertTrue("Overflow ditemukan: ${overflows.joinToString(" | ")}", overflows.isEmpty())
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun compactHeroKeepsCanonicalMenghitungTextAndFitsNativePayloads() {
        listOf(1.0f, 1.15f).map(::contextWithFontScale).forEach { measuredContext ->
            val fontScale = measuredContext.resources.configuration.fontScale
            assertNativeFontScale(measuredContext, fontScale)
            listOf(0f, 4f).forEach { rimInsetDp ->
                val available = DiagnosticWidgetTextSizer.availableWidthPx(
                    180, measuredContext.resources.displayMetrics.density,
                    DiagnosticWidgetFootprint.TWO_BY_TWO, hero = true,
                    additionalHorizontalInsetDp = rimInsetDp
                )
                val heroPayloads = listOf(
                    "-2090 mA", "+2132 mA", "-10.5 W", "+10.5 W",
                    "4.45 V", "42.5 °C", "100%", "Discharging",
                    "Not Charging", "~10j 59m", "Menghitung..."
                )
                heroPayloads.forEach { payload ->
                    val values = listOf(payload, "-2090 mA")
                    val selection = DiagnosticWidgetTextSizer.select(
                        measuredContext, values, available, DiagnosticWidgetFootprint.TWO_BY_TWO, hero = true
                    )
                    println(
                        "DIAGNOSTIK_NATIVE_HERO_2X2: fontScale=$fontScale; rimInsetDp=$rimInsetDp; " +
                            "text=$payload; selectedSp=${selection.sizesSp}; measuredPx=${selection.measuredWidthsPx}; " +
                            "availablePx=$available; overflow=${selection.overflowingValues.isNotEmpty()}"
                    )
                    assertTrue(
                        "Hero 2×2 overflow for $payload: ${selection.overflowingValues}",
                        selection.overflowingValues.isEmpty()
                    )
                    assertTrue(selection.sizesSp.all { it in setOf(19f, 17f, 15f, 13f) })
                }
            }
        }
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun allRuntimeHeadersAndEtaSubtitlesFitAtTheirInstalledTextSizes() {
        val dimensions = listOf(
            Triple(DiagnosticWidgetFootprint.TWO_BY_TWO, 180, 10.5f to 8f),
            Triple(DiagnosticWidgetFootprint.THREE_BY_TWO, 280, 12f to 8.5f),
            Triple(DiagnosticWidgetFootprint.FOUR_BY_TWO, 320, 12f to 9f)
        )
        val subtitles = listOf("menuju penuh", "tersisa", "saat dipakai", "saat diisi")
        listOf(1.0f, 1.15f).map(::contextWithFontScale).forEach { measuredContext ->
            val fontScale = measuredContext.resources.configuration.fontScale
            assertNativeFontScale(measuredContext, fontScale)
            dimensions.forEach { (footprint, widthDp, sizes) ->
                val (headerSp, subtitleSp) = sizes
                listOf(0f, 4f).forEach { rimInsetDp ->
                    val headerAvailable = (
                        widthDp - 16f - rimInsetDp * 2f - 12f - 16f - 48f
                    ) * measuredContext.resources.displayMetrics.density
                    val headerWidth = measureNativeTextPx(measuredContext, "DIAGNOSTIK", headerSp)
                    val staticXmlHeaderWidth = measureNativeTextPx(measuredContext, "DIAGNOSTIK", 11f)
                    println(
                        "DIAGNOSTIK_NATIVE_HEADER: fontScale=$fontScale; footprint=$footprint; " +
                            "rimInsetDp=$rimInsetDp; text=DIAGNOSTIK; runtimeSp=$headerSp; " +
                            "xmlStaticSp=11; measuredPx=$headerWidth; xmlStaticMeasuredPx=$staticXmlHeaderWidth; " +
                            "availablePx=$headerAvailable; fits=${headerWidth <= headerAvailable}"
                    )
                    assertTrue(
                        "Header overflow: $footprint / $fontScale / rim=$rimInsetDp / " +
                            "measured=$headerWidth / available=$headerAvailable",
                        headerWidth <= headerAvailable
                    )
                    val metricAvailable = DiagnosticWidgetTextSizer.availableWidthPx(
                        widthDp, measuredContext.resources.displayMetrics.density,
                        footprint, hero = false, additionalHorizontalInsetDp = rimInsetDp
                    )
                    subtitles.forEach { subtitle ->
                        val subtitleWidth = measureNativeTextPx(measuredContext, subtitle, subtitleSp, bold = false)
                        println(
                            "DIAGNOSTIK_NATIVE_SUBTITLE: fontScale=$fontScale; footprint=$footprint; " +
                                "rimInsetDp=$rimInsetDp; text=$subtitle; runtimeSp=$subtitleSp; " +
                                "measuredPx=$subtitleWidth; availablePx=$metricAvailable; " +
                                "fits=${subtitleWidth <= metricAvailable}"
                        )
                        assertTrue(
                            "Subtitle overflow: $subtitle / $subtitleSp sp / $footprint / " +
                                "fontScale=$fontScale / rim=$rimInsetDp; measured=$subtitleWidth " +
                                "available=$metricAvailable",
                            subtitleWidth <= metricAvailable
                        )
                    }
                }
            }
        }
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun compactNonHeroSizerMatchesThreeDpCellPaddingAndTenSpFloor() {
        val scaled = contextWithFontScale(1.15f)
        assertNativeFontScale(scaled, 1.15f)
        assertEquals(71.5f, DiagnosticWidgetTextSizer.availableWidthPx(
            180, 1f, DiagnosticWidgetFootprint.TWO_BY_TWO, hero = false
        ), 0.01f)
        assertEquals(67.5f, DiagnosticWidgetTextSizer.availableWidthPx(
            180, 1f, DiagnosticWidgetFootprint.TWO_BY_TWO,
            hero = false, additionalHorizontalInsetDp = 4f
        ), 0.01f)

        val width11 = measureNativeTextPx(scaled, "Menghitung...", 11f)
        val width13 = measureNativeTextPx(scaled, "Menghitung...", 13f)
        assertTrue("Native width at 13sp must exceed 11sp", width13 > width11)
        assertTrue("Native width at 11sp must exceed 13px", width11 > 13f)

        listOf(0f, 4f).forEach { rimInsetDp ->
            val available = DiagnosticWidgetTextSizer.availableWidthPx(
                180, scaled.resources.displayMetrics.density, DiagnosticWidgetFootprint.TWO_BY_TWO,
                hero = false, additionalHorizontalInsetDp = rimInsetDp
            )
            val selection = DiagnosticWidgetTextSizer.select(
                scaled, listOf("Hitung…", "Not Charging", "Discharging"),
                available, DiagnosticWidgetFootprint.TWO_BY_TWO, hero = false
            )
            val hitungAt10 = measureNativeTextPx(scaled, "Hitung…", 10f)
            println(
                "DIAGNOSTIK_NATIVE_2X2_MEASUREMENT: fontScale=1.15; rimInsetDp=$rimInsetDp; " +
                    "availablePx=$available; MenghitungOriginalAt11spPx=$width11; " +
                    "MenghitungOriginalAt13spPx=$width13; HitungAt10spPx=$hitungAt10; " +
                    "selectedSp=${selection.sizesSp}; measuredPx=${selection.measuredWidthsPx}; " +
                    "overflow=${selection.overflowingValues}"
            )
            assertTrue(
                "2×2 non-Hero overflow at 10sp floor: ${selection.overflowingValues}",
                selection.overflowingValues.isEmpty()
            )
            assertTrue(selection.sizesSp.all { it in setOf(13f, 12f, 11f, 10f) })
        }
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun statusThreeLineTypographyMeasuresOfficialAndStressMatrixWithoutHiddenOverflow() {
        val officialWidths = listOf(160, 180, 210, 240, 280, 320)
        val stressWidths = listOf(140)
        val payloads = listOf(
            Triple("Status Baterai", "100%", "Discharging"),
            Triple("Status Baterai", "99%", "Charging"),
            Triple("Status Baterai", "100%", "Not Charging"),
            Triple("Estimasi Penuh", "~10j 59m", "menuju penuh"),
            Triple("Estimasi Penuh", "Hitung…", "menuju penuh"),
            Triple("Estimasi Penuh", "Menghitung...", "menuju penuh")
        )
        val density = context.resources.displayMetrics.density
        assertEquals(28.5f, DiagnosticWidgetTextSizer.availableCellHeightPx(110, density) / density, 0.01f)
        assertEquals(24.5f, DiagnosticWidgetTextSizer.availableCellHeightPx(110, density, 8f) / density, 0.01f)
        assertEquals(36.5f, DiagnosticWidgetTextSizer.availableCellHeightPx(134, density, 8f) / density, 0.01f)
        var officialHorizontal = 0
        var officialVertical = 0
        var fallbackCount = 0
        listOf(1.0f, 1.15f).forEach { scale ->
            val measuredContext = contextWithFontScale(scale)
            assertNativeFontScale(measuredContext, scale)
            (officialWidths + stressWidths).forEach { widthDp ->
                val official = widthDp in officialWidths
                val footprint = DiagnosticWidgetSizeResolver.footprint(widthDp)
                listOf(110, 134).forEach { heightDp ->
                    listOf(0f, 4f).forEach { rim ->
                        val availableWidth = DiagnosticWidgetTextSizer.availableWidthPx(
                            widthDp, measuredContext.resources.displayMetrics.density, footprint, false,
                            additionalHorizontalInsetDp = rim
                        )
                        // Runtime double-rim content padding is balanced at 4dp top + 4dp bottom.
                        val availableHeight = DiagnosticWidgetTextSizer.availableCellHeightPx(
                            heightDp, measuredContext.resources.displayMetrics.density,
                            if (rim > 0f) 8f else 0f
                        )
                        payloads.forEach { (label, value, subtitle) ->
                            val measuredThreeLine = DiagnosticWidgetTextSizer.selectThreeLineTypography(
                                measuredContext, label, value, subtitle, availableWidth, availableHeight,
                                footprint, DiagnosticWidgetTextSizer.labelSizeSp(footprint, false),
                                when (footprint) {
                                    DiagnosticWidgetFootprint.TWO_BY_TWO -> 8f
                                    DiagnosticWidgetFootprint.THREE_BY_TWO -> 8.5f
                                    DiagnosticWidgetFootprint.FOUR_BY_TWO -> 9f
                                }
                            )
                            val useFallback = measuredThreeLine.overflowsVertically
                            val renderedValue = if (useFallback && label == "Status Baterai") {
                                diagnosticBatteryStatusFallbackValue(value, subtitle)
                            } else value
                            val rendered = if (useFallback) {
                                fallbackCount++
                                DiagnosticWidgetTextSizer.selectThreeLineTypography(
                                    measuredContext, label, renderedValue, "",
                                    availableWidth, availableHeight, footprint,
                                    DiagnosticWidgetTextSizer.labelSizeSp(footprint, false),
                                    6f
                                )
                            } else measuredThreeLine
                            if (rendered.overflowsHorizontally) {
                                if (official) officialHorizontal++
                            }
                            if (rendered.overflowsVertically) {
                                if (official) officialVertical++
                            }
                            println("DIAGNOSTIK_NATIVE_MATRIX: contract=${if (official) "official" else "stress"}; " +
                                "widthDp=$widthDp; heightDp=$heightDp; fontScale=$scale; rim=$rim; " +
                                "payload=$value|$subtitle; floorSp=7/8/6; " +
                                "layout=${if (useFallback) "2-line-fallback" else "3-line"}; " +
                                "selected=${rendered.labelSp}/${rendered.valueSp}/${rendered.subtitleSp}; " +
                                "widths=${rendered.measuredWidthsPx}; heights=${rendered.measuredHeightsPx}; " +
                                "availableWidth=${rendered.availableWidthPx}; availableHeight=${rendered.availableHeightPx}; " +
                                "overflowH=${rendered.overflowsHorizontally}; overflowV=${rendered.overflowsVertically}; " +
                                "rawThreeLineOverflowV=${measuredThreeLine.overflowsVertically}")
                        }
                    }
                }
            }
        }
        println("DIAGNOSTIK_NATIVE_OFFICIAL_OVERFLOW_TOTAL: horizontal=$officialHorizontal; vertical=$officialVertical; twoLineFallbacks=$fallbackCount")
        println("DIAGNOSTIK_NATIVE_STRESS_WIDTHS: 140dp results are diagnostic only and are not part of the official resize contract.")
        assertEquals("Official horizontal overflow (160–320dp)", 0, officialHorizontal)
        assertEquals("Official vertical overflow after constrained-height fallback (160–320dp)", 0, officialVertical)
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun diagnosticSingleLinePayloadsUseStaticLayoutMeasurement() {
        listOf(1.0f, 1.15f).forEach { scale ->
            val measuredContext = contextWithFontScale(scale)
            listOf(140, 160, 180, 210, 240, 280, 320).forEach { widthDp ->
                val footprint = DiagnosticWidgetSizeResolver.footprint(widthDp)
                val available = DiagnosticWidgetTextSizer.availableWidthPx(
                    widthDp, measuredContext.resources.displayMetrics.density, footprint, false
                )
                val payloads = if (widthDp < 260) {
                    listOf("+2132 mA", "~10j 59m", "Hitung…")
                } else {
                    listOf("+2132 mA", "~10j 59m", "Menghitung...")
                }
                payloads.forEach { payload ->
                    val measured = DiagnosticWidgetTextSizer.measureTextPx(measuredContext, payload, 8f)
                    println("DIAGNOSTIK_NATIVE_SINGLE: widthDp=$widthDp; fontScale=$scale; payload=$payload; " +
                        "floorValueSp=8; measuredPx=$measured; availablePx=$available; overflowH=${measured > available}")
                    assertTrue("$payload horizontal overflow at width=$widthDp scale=$scale", measured <= available)
                }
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


    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun fullWidthThirdMetricUsesActualWidthAndHeroScaleAcrossFootprintsAndFontScales() {
        val payload = "Menghitung..."
        val subtitle = "tersisa"
        val longEta = "~999999j 59m"
        listOf(1.0f, 1.15f, 1.35f).forEach { scale ->
            val measuredContext = contextWithFontScale(scale)
            assertNativeFontScale(measuredContext, scale)
            listOf(180 to DiagnosticWidgetFootprint.TWO_BY_TWO, 280 to DiagnosticWidgetFootprint.THREE_BY_TWO,
                320 to DiagnosticWidgetFootprint.FOUR_BY_TWO).forEach { (widthDp, footprint) ->
                listOf(0f, 4f).forEach { rimInset ->
                    val halfWidth = DiagnosticWidgetTextSizer.availableWidthPx(widthDp,
                        measuredContext.resources.displayMetrics.density, footprint, hero = false,
                        additionalHorizontalInsetDp = rimInset)
                    val fullWidth = DiagnosticWidgetTextSizer.availableWidthPx(widthDp,
                        measuredContext.resources.displayMetrics.density, footprint, hero = false,
                        additionalHorizontalInsetDp = rimInset, fullWidth = true)
                    assertTrue("Full-width slot must exceed half-width at $widthDp dp", fullWidth > halfWidth)
                    val height = DiagnosticWidgetTextSizer.availableCellHeightPx(146,
                        measuredContext.resources.displayMetrics.density,
                        additionalVerticalInsetDp = if (rimInset > 0f) 8f else 0f, cellVerticalPaddingDp = 3f)
                    val label = DiagnosticWidgetTextSizer.labelSizeSp(footprint, hero = true)
                    val full = DiagnosticWidgetTextSizer.selectThreeLineTypography(measuredContext,
                        "Estimasi Pakai", payload, subtitle, fullWidth, height, footprint, label, 8f, hero = true)
                    val half = DiagnosticWidgetTextSizer.selectThreeLineTypography(measuredContext,
                        "Estimasi Pakai", payload, subtitle, halfWidth, height, footprint, label, 8f, hero = true)
                    assertTrue("Full-width font must not be smaller: width=$widthDp scale=$scale rim=$rimInset",
                        full.valueSp >= half.valueSp)
                    val longThree = DiagnosticWidgetTextSizer.selectThreeLineTypography(measuredContext,
                        "Estimasi Pakai", longEta, subtitle, fullWidth, height, footprint, label, 8f, hero = true)
                    val longResolved = if (longThree.overflowsVertically) {
                        DiagnosticWidgetTextSizer.selectThreeLineTypography(measuredContext,
                            "Estimasi Pakai", longEta, "", fullWidth, height, footprint, label, 8f, hero = true)
                    } else longThree
                    assertFalse("Long ETA overflow at width=$widthDp scale=$scale rim=$rimInset",
                        longResolved.overflowsHorizontally || longResolved.overflowsVertically)
                }
            }
        }
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun calculatingFallbackDependsOnlyOnMeasuredMinimumFontWidthAt259And260Dp() {
        listOf(1.0f, 1.35f).forEach { scale ->
            val measuredContext = contextWithFontScale(scale)
            assertNativeFontScale(measuredContext, scale)
            listOf(259, 260).forEach { widthDp ->
                val footprint = DiagnosticWidgetSizeResolver.footprint(widthDp)
                val available = DiagnosticWidgetTextSizer.availableWidthPx(widthDp,
                    measuredContext.resources.displayMetrics.density, footprint, hero = true)
                val measured = DiagnosticWidgetTextSizer.measureTextPx(measuredContext, "Menghitung...", 8f)
                assertEquals(measured <= available, DiagnosticWidgetTextSizer.fitsAtMinimumFontSize(
                    measuredContext, "Menghitung...", available))
                println("DIAGNOSTIK_ETA_BOUNDARY: widthDp=$widthDp fontScale=$scale availablePx=$available minimumTextPx=$measured")
            }
        }
    }

    @Test
    fun fourCellCompactFallbackUsesActualNarrowWidthRatherThanLegacyFootprintBucket() {
        assertTrue(DiagnosticWidgetTextSizer.isNarrowFourCellWidth(180))
        assertTrue(DiagnosticWidgetTextSizer.isNarrowFourCellWidth(219))
        assertFalse(DiagnosticWidgetTextSizer.isNarrowFourCellWidth(220))
        assertFalse(DiagnosticWidgetTextSizer.isNarrowFourCellWidth(250))
        assertEquals(DiagnosticWidgetFootprint.TWO_BY_TWO, DiagnosticWidgetSizeResolver.footprint(250))
    }

    @Test
    fun calculatingStatusUsesSlotWidthAndNativeAutosizeOnlyOnDedicatedViews() {
        listOf(1.0f, 1.15f, 1.3f, 1.5f).forEach { scale ->
            val measuredContext = contextWithFontScale(scale)
            val density = measuredContext.resources.displayMetrics.density
            val halfWidth = DiagnosticWidgetTextSizer.availableWidthPx(
                180, density, DiagnosticWidgetFootprint.TWO_BY_TWO, hero = false
            )
            val halfTarget = LayoutInflater.from(measuredContext)
                .inflate(R.layout.widget_telemetry_matrix, null, false)
                .findViewById<TextView>(R.id.matrix_metric_1_status_value)
            val halfMeasured = halfTarget.paint.measureText(DiagnosticWidgetTextSizer.CALCULATING_FULL) +
                halfTarget.letterSpacing * halfTarget.textSize *
                (DiagnosticWidgetTextSizer.CALCULATING_FULL.length - 1) + 4f * density
            val halfExpected = if (halfMeasured <= halfWidth) DiagnosticWidgetTextSizer.CALCULATING_FULL
                else DiagnosticWidgetTextSizer.CALCULATING_COMPACT
            assertEquals(halfExpected, DiagnosticWidgetTextSizer.resolveCalculatingLabel(
                measuredContext, R.layout.widget_telemetry_matrix,
                R.id.matrix_metric_1_status_value, halfWidth, DiagnosticWidgetFootprint.TWO_BY_TWO
            ))

            val heroWidth = DiagnosticWidgetTextSizer.availableWidthPx(
                180, density, DiagnosticWidgetFootprint.TWO_BY_TWO, hero = true
            )
            val heroTarget = LayoutInflater.from(measuredContext)
                .inflate(R.layout.widget_telemetry_matrix_two, null, false)
                .findViewById<TextView>(R.id.matrix_metric_1_status_value)
            val heroMinimumPx = heroTarget.textSize
            val heroMeasured = heroTarget.paint.measureText(DiagnosticWidgetTextSizer.CALCULATING_FULL) *
                (heroMinimumPx / heroTarget.textSize) +
                heroTarget.letterSpacing * heroMinimumPx *
                (DiagnosticWidgetTextSizer.CALCULATING_FULL.length - 1) + 4f * density
            val heroExpected = if (heroMeasured <= heroWidth) DiagnosticWidgetTextSizer.CALCULATING_FULL
                else DiagnosticWidgetTextSizer.CALCULATING_COMPACT
            assertEquals(heroExpected, DiagnosticWidgetTextSizer.resolveCalculatingLabel(
                measuredContext, R.layout.widget_telemetry_matrix_two,
                R.id.matrix_metric_1_status_value, heroWidth, DiagnosticWidgetFootprint.TWO_BY_TWO
            ))
            if (scale == 1.0f) assertEquals(DiagnosticWidgetTextSizer.CALCULATING_FULL, heroExpected)

            listOf(280 to DiagnosticWidgetFootprint.THREE_BY_TWO, 320 to DiagnosticWidgetFootprint.FOUR_BY_TWO)
                .forEach { (width, footprint) ->
                    val available = DiagnosticWidgetTextSizer.availableWidthPx(
                        width, density, footprint, hero = false, fullWidth = true
                    )
                    val target = LayoutInflater.from(measuredContext)
                        .inflate(R.layout.widget_telemetry_matrix, null, false)
                        .findViewById<TextView>(R.id.matrix_metric_3_status_value)
                    val minimumPx = target.textSize
                    val measured = target.paint.measureText(DiagnosticWidgetTextSizer.CALCULATING_FULL) *
                        (minimumPx / target.textSize) +
                        target.letterSpacing * minimumPx *
                        (DiagnosticWidgetTextSizer.CALCULATING_FULL.length - 1) + 4f * density
                    val expected = if (measured <= available) DiagnosticWidgetTextSizer.CALCULATING_FULL
                        else DiagnosticWidgetTextSizer.CALCULATING_COMPACT
                    assertEquals(expected, DiagnosticWidgetTextSizer.resolveCalculatingLabel(
                        measuredContext, R.layout.widget_telemetry_matrix,
                        R.id.matrix_metric_3_status_value, available, footprint
                    ))
                    if (scale == 1.0f) assertEquals(DiagnosticWidgetTextSizer.CALCULATING_FULL, expected)
                }
        }
        listOf(null, 0f, -1f).forEach { width ->
            assertEquals(DiagnosticWidgetTextSizer.CALCULATING_COMPACT,
                DiagnosticWidgetTextSizer.resolveCalculatingLabel(
                    context, R.layout.widget_telemetry_matrix,
                    R.id.matrix_metric_3_status_value, width, DiagnosticWidgetFootprint.THREE_BY_TWO
                ))
        }
    }
    @Test
    fun calculatingStatusXmlUsesBoundedNativeAutosizeAndKeepsNormalValuesSeparate() {
        val layouts = listOf(
            R.layout.widget_telemetry_matrix to (17f to listOf(
                R.id.matrix_metric_1_status_value, R.id.matrix_metric_2_status_value,
                R.id.matrix_metric_3_status_value, R.id.matrix_metric_4_status_value
            )),
            R.layout.widget_telemetry_matrix_two to (19f to listOf(
                R.id.matrix_metric_1_status_value, R.id.matrix_metric_2_status_value
            ))
        )
        layouts.forEach { (layoutId, contract) ->
            val (maxSp, ids) = contract
            val root = LayoutInflater.from(context).inflate(layoutId, null, false)
            ids.forEach { id ->
                val target = root.findViewById<TextView>(id)
                assertNotNull(target)
                assertEquals(TextView.AUTO_SIZE_TEXT_TYPE_UNIFORM, target.autoSizeTextType)
                val expectedMinimumSp = if (
                    layoutId == R.layout.widget_telemetry_matrix &&
                    id == R.id.matrix_metric_3_status_value
                ) 6f else 11f
                assertEquals(TypedValue.applyDimension(
                    TypedValue.COMPLEX_UNIT_SP, expectedMinimumSp, context.resources.displayMetrics
                ), target.autoSizeMinTextSize.toFloat(), 0.5f)
                val expectedMaximumSp = if (
                    layoutId == R.layout.widget_telemetry_matrix &&
                    id in setOf(R.id.matrix_metric_2_status_value, R.id.matrix_metric_4_status_value)
                ) 15f else maxSp
                assertEquals(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, expectedMaximumSp, context.resources.displayMetrics),
                    target.autoSizeMaxTextSize.toFloat(), 0.5f)
                assertEquals(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 1f, context.resources.displayMetrics),
                    target.autoSizeStepGranularity.toFloat(), 0.5f)
                assertEquals(-1, target.minHeight)
                assertFalse("Calculation status must omit font padding", target.includeFontPadding)
                assertTrue(target.layoutParams.width != ViewGroup.LayoutParams.WRAP_CONTENT)
                assertEquals(ViewGroup.LayoutParams.WRAP_CONTENT, target.layoutParams.height)
                val params = target.layoutParams as LinearLayout.LayoutParams
                assertEquals(0f, params.weight, 0.001f)
                assertEquals(1f, params.topMargin / context.resources.displayMetrics.density, 0.1f)
            }
            assertEquals(TextView.AUTO_SIZE_TEXT_TYPE_NONE,
                root.findViewById<TextView>(R.id.matrix_metric_1_value).autoSizeTextType)
        }
    }

}
