package com.superdenot.powerguard.ui.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.util.SizeF
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.TextPaint
import android.text.StaticLayout
import android.util.TypedValue
import android.widget.RemoteViews
import android.view.LayoutInflater
import android.widget.TextView
import com.superdenot.powerguard.R
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sqrt

internal enum class DiagnosticWidgetFootprint(val label: String) {
    TWO_BY_TWO("2×2"),
    THREE_BY_TWO("3×2"),
    FOUR_BY_TWO("4×2")
}

internal object DiagnosticWidgetSizeResolver {
    fun dimensions(context: Context, appWidgetId: Int): WidgetEffectiveDimensions {
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            return WidgetEffectiveDimensions(180, 110)
        }
        val options = AppWidgetManager.getInstance(context).getAppWidgetOptions(appWidgetId)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            @Suppress("DEPRECATION")
            val sizes = options.getParcelableArrayList<SizeF>(AppWidgetManager.OPTION_APPWIDGET_SIZES)
                .orEmpty().filter { it.width > 0f && it.height > 0f }
            val selected = when {
                sizes.size == 1 -> sizes.first()
                sizes.size > 1 -> {
                    val landscape = context.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
                    val widthKey = if (landscape) AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH
                        else AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH
                    val targetWidth = options.getInt(widthKey, 0)
                    val matches = sizes.filter { if (landscape) it.width >= it.height else it.height > it.width }
                    val candidates = matches.ifEmpty { sizes }
                    if (targetWidth > 0) {
                        candidates.minByOrNull { abs(it.width - targetWidth) }
                    } else {
                        candidates.maxWithOrNull(
                            compareBy<SizeF> { it.width * it.height }.thenBy { it.width }
                        )
                    }
                }
                else -> null
            }
            if (selected != null) {
                return WidgetEffectiveDimensions(selected.width.roundToInt().coerceAtLeast(1),
                    selected.height.roundToInt().coerceAtLeast(1))
            }
        }
        val landscape = context.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        val widthKey = if (landscape) AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH
            else AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH
        val heightKey = if (landscape) AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT
            else AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT
        val width = options.getInt(widthKey, 180).takeIf { it > 0 } ?: 180
        val height = options.getInt(heightKey, 110).takeIf { it > 0 } ?: 110
        return WidgetEffectiveDimensions(width, height)
    }

    fun footprint(widthDp: Int): DiagnosticWidgetFootprint = when {
        widthDp < 260 -> DiagnosticWidgetFootprint.TWO_BY_TWO
        widthDp < 320 -> DiagnosticWidgetFootprint.THREE_BY_TWO
        else -> DiagnosticWidgetFootprint.FOUR_BY_TWO
    }

    fun title(context: Context, appWidgetId: Int): String {
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            return "Setelan Widget • Telemetry Matrix"
        }
        val options = AppWidgetManager.getInstance(context).getAppWidgetOptions(appWidgetId)
        val legacyWidth = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0) > 0 ||
            options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 0) > 0
        val modernSizes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            @Suppress("DEPRECATION")
            options.getParcelableArrayList<SizeF>(AppWidgetManager.OPTION_APPWIDGET_SIZES)
                .orEmpty().any { it.width > 0f && it.height > 0f }
        } else false
        if (!legacyWidth && !modernSizes) return "Setelan Widget • Telemetry Matrix"
        val dimensions = dimensions(context, appWidgetId)
        return "Setelan Widget • ${footprint(dimensions.widthDp).label} Telemetry Matrix"
    }
}

internal data class DiagnosticWidgetColors(
    val palette: WidgetPalette,
    val fillAlpha: Int,
    val borderPrimary: Int,
    val borderSecondary: Int,
    val dividerColor: Int,
    val isDark: Boolean
)

internal object DiagnosticWidgetStyleResolver {
    fun resolve(
        config: WidgetConfig,
        appPalette: WidgetPalette,
        temperatureCelsius: Float?,
        frameStyle: WidgetFrameStyle = config.frameStyle
    ): DiagnosticWidgetColors {
        val opaqueConfig = config.copy(backgroundOpacityPercent = 100, frameStyle = frameStyle)
        val resolved = WidgetStyleResolver.resolve(opaqueConfig, appPalette, temperatureCelsius)
        val isDark = resolved.palette.isDark
        val background = resolved.palette.background
        val primary = ensureContrast(resolved.rimColor, background, isDark)
        val secondary = ensureContrast(resolved.rimSecondaryColor, background, isDark)
        val alpha = when {
            frameStyle == WidgetFrameStyle.GRADIENT_RIM -> 0.25f
            isDark -> 0.26f
            else -> 0.22f
        }
        return DiagnosticWidgetColors(
            palette = resolved.palette,
            fillAlpha = (config.normalized().backgroundOpacityPercent * 255 / 100).coerceIn(0, 255),
            borderPrimary = primary,
            borderSecondary = secondary,
            dividerColor = Color.argb((alpha * 255).roundToInt(), Color.red(primary), Color.green(primary), Color.blue(primary)),
            isDark = isDark
        )
    }

    fun contrastRatio(first: Int, second: Int): Double {
        val a = relativeLuminance(first)
        val b = relativeLuminance(second)
        return (max(a, b) + 0.05) / (minOf(a, b) + 0.05)
    }

    private fun ensureContrast(color: Int, background: Int, darkBackground: Boolean): Int {
        var red = Color.red(color)
        var green = Color.green(color)
        var blue = Color.blue(color)
        repeat(120) {
            val candidate = Color.rgb(red, green, blue)
            if (contrastRatio(candidate, background) >= 3.0) return candidate
            val step = 0.06f
            if (darkBackground) {
                red = (red + (255 - red) * step).roundToInt().coerceIn(0, 255)
                green = (green + (255 - green) * step).roundToInt().coerceIn(0, 255)
                blue = (blue + (255 - blue) * step).roundToInt().coerceIn(0, 255)
            } else {
                red = (red * (1f - step)).roundToInt().coerceIn(0, 255)
                green = (green * (1f - step)).roundToInt().coerceIn(0, 255)
                blue = (blue * (1f - step)).roundToInt().coerceIn(0, 255)
            }
        }
        return if (darkBackground) Color.WHITE else Color.BLACK
    }

    private fun relativeLuminance(color: Int): Double {
        fun channel(value: Int): Double {
            val srgb = value / 255.0
            return if (srgb <= 0.04045) srgb / 12.92 else Math.pow((srgb + 0.055) / 1.055, 2.4)
        }
        return 0.2126 * channel(Color.red(color)) +
            0.7152 * channel(Color.green(color)) +
            0.0722 * channel(Color.blue(color))
    }
}

internal data class DiagnosticFrameGeometry(
    val strokeWidthPx: Float,
    val outerInsetPx: Float,
    val outerRadiusPx: Float,
    val innerInsetPx: Float?,
    val innerRadiusPx: Float?
)

internal object DiagnosticWidgetFrameRenderer {
    private const val MAX_BITMAP_BYTES = 512 * 1024
    private const val MAX_BITMAP_DIMENSION = 1024
    val OUTER_RADIUS_DIMEN = R.dimen.widget_diagnostic_outer_radius

    fun geometry(density: Float, outerRadiusPx: Float, frameStyle: WidgetFrameStyle): DiagnosticFrameGeometry? {
        if (frameStyle == WidgetFrameStyle.NONE || density <= 0f || outerRadiusPx <= 0f) return null
        val stroke = 1.5f * density
        val outerInset = stroke / 2f
        val outerRadius = max(0f, outerRadiusPx - outerInset)
        val innerStroke = density
        val gap = 2.75f * density
        val innerInset = if (frameStyle == WidgetFrameStyle.DOUBLE_RIM) {
            stroke + gap + innerStroke / 2f
        } else null
        return DiagnosticFrameGeometry(
            strokeWidthPx = stroke,
            outerInsetPx = outerInset,
            outerRadiusPx = outerRadius,
            innerInsetPx = innerInset,
            innerRadiusPx = innerInset?.let { max(0f, outerRadius - it) }
        )
    }

    fun render(
        widthPx: Int,
        heightPx: Int,
        density: Float,
        outerRadiusPx: Float,
        frameStyle: WidgetFrameStyle,
        primary: Int,
        secondary: Int
    ): Bitmap? {
        val geometry = geometry(density, outerRadiusPx, frameStyle) ?: return null
        if (widthPx <= 0 || heightPx <= 0) return null
        val scale = minOf(
            1f,
            sqrt(MAX_BITMAP_BYTES.toFloat() / (widthPx.toFloat() * heightPx * 4f)),
            MAX_BITMAP_DIMENSION.toFloat() / max(widthPx, heightPx).toFloat()
        )
        val width = (widthPx * scale).roundToInt().coerceAtLeast(1)
        val height = (heightPx * scale).roundToInt().coerceAtLeast(1)
        val pixelScaleX = width.toFloat() / widthPx
        val pixelScaleY = height.toFloat() / heightPx
        val pixelScale = minOf(pixelScaleX, pixelScaleY)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.scale(pixelScale, pixelScale)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = geometry.strokeWidthPx
            color = primary
        }
        if (frameStyle == WidgetFrameStyle.GRADIENT_RIM) {
            paint.shader = LinearGradient(
                0f, 0f, widthPx.toFloat(), heightPx.toFloat(),
                primary or (0xFF shl 24), secondary or (0xFF shl 24), Shader.TileMode.CLAMP
            )
        }
        val inset = geometry.outerInsetPx
        canvas.drawRoundRect(
            RectF(inset, inset, widthPx - inset, heightPx - inset),
            geometry.outerRadiusPx, geometry.outerRadiusPx, paint
        )
        geometry.innerInsetPx?.let { innerInset ->
            paint.shader = null
            paint.color = (0.60f * 255).roundToInt().let { alpha ->
                Color.argb(alpha, Color.red(secondary), Color.green(secondary), Color.blue(secondary))
            }
            paint.strokeWidth = density
            val radius = geometry.innerRadiusPx ?: 0f
            canvas.drawRoundRect(
                RectF(innerInset, innerInset, widthPx - innerInset, heightPx - innerInset),
                radius, radius, paint
            )
        }
        return bitmap
    }
}

internal fun diagnosticBatteryStatusFallbackValue(value: String, subtitle: String): String {
    val compactStatus = when (subtitle) {
        "Discharging" -> "Disch."
        "Charging" -> "Chg."
        "Not Charging" -> "Idle"
        else -> subtitle
    }
    return if (compactStatus.isBlank()) value else "$value · $compactStatus"
}

internal data class DiagnosticFontSelection(
    val sizesSp: List<Float>,
    val availableWidthPx: Float,
    val measuredWidthsPx: List<Float>,
    val overflowingValues: List<String>
)

internal object DiagnosticWidgetTextSizer {
    const val CALCULATING_FULL = "Menghitung..."
    const val CALCULATING_COMPACT = "Hitung..."
    // The launcher reports the compact four-cell 2×2 footprint around 180dp; 3×2 can be
    // reported around 250–260dp, even though the legacy visual footprint bucket ends at 260dp.
    const val FOUR_CELL_NARROW_MAX_WIDTH_DP = 220

    fun isNarrowFourCellWidth(widthDp: Int): Boolean = widthDp < FOUR_CELL_NARROW_MAX_WIDTH_DP

    fun resolveCalculatingLabel(
        context: Context,
        layoutResId: Int,
        targetTextViewId: Int,
        availableWidthPx: Float?,
        footprint: DiagnosticWidgetFootprint
    ): String {
        if (availableWidthPx == null || !availableWidthPx.isFinite() || availableWidthPx <= 0f) {
            return CALCULATING_COMPACT
        }
        val target = runCatching {
            LayoutInflater.from(context).inflate(layoutResId, null, false)
                .findViewById<TextView>(targetTextViewId)
        }.getOrNull() ?: return CALCULATING_COMPACT
        // Keep the full copy whenever it fits at the TextView's native autosize floor.
        // The runtime TextView then selects the largest readable size within its XML range.
        val minimumTextSizePx = target.autoSizeMinTextSize.takeIf { it > 0 }?.toFloat()
            ?: target.textSize.takeIf { it > 0f } ?: target.paint.textSize
        val paint = TextPaint(target.paint).apply {
            typeface = target.typeface ?: target.paint.typeface
            textSize = minimumTextSizePx
            textScaleX = target.paint.textScaleX
            target.fontFeatureSettings?.let { setFontFeatureSettings(it) }
        }
        val letterSpacingPx = target.letterSpacing * paint.textSize * (CALCULATING_FULL.length - 1)
        val measuredWidthPx = paint.measureText(CALCULATING_FULL) + letterSpacingPx
        val safetyBufferPx = 1f * context.resources.displayMetrics.density
        return if (measuredWidthPx + safetyBufferPx <= availableWidthPx) CALCULATING_FULL
        else CALCULATING_COMPACT
    }
    fun availableWidthPx(
        widthDp: Int,
        density: Float,
        footprint: DiagnosticWidgetFootprint,
        hero: Boolean,
        additionalHorizontalInsetDp: Float = 0f,
        fullWidth: Boolean = false
    ): Float {
        val outerInset = (16f + additionalHorizontalInsetDp * 2f) * density
        if (hero && footprint == DiagnosticWidgetFootprint.TWO_BY_TWO) {
            return (widthDp * density - outerInset - 16f * density).coerceAtLeast(1f)
        }
        if (fullWidth) {
            // The three-metric bottom cell spans the row and retains its 4dp end margin.
            val cellPaddingDp = if (footprint == DiagnosticWidgetFootprint.TWO_BY_TWO) 3f else 5f
            return (widthDp * density - outerInset - (4f + cellPaddingDp * 2f) * density)
                .coerceAtLeast(1f)
        }
        val dividerAndGaps = 9f * density
        val cellPadding = (if (footprint == DiagnosticWidgetFootprint.TWO_BY_TWO && !hero) 6f else 10f) * density
        return ((widthDp * density - outerInset - dividerAndGaps) / 2f - cellPadding).coerceAtLeast(1f)
    }

    private data class NativeTextMeasure(val widthPx: Float, val heightPx: Float)

    private fun measureNativeText(context: Context, value: String, sp: Float, bold: Boolean): NativeTextMeasure {
        val text = value.ifEmpty { " " }
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create("sans-serif", if (bold) Typeface.BOLD else Typeface.NORMAL)
            textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, sp, context.resources.displayMetrics)
            letterSpacing = 0f
        }
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, 4096)
            .setIncludePad(false)
            .setLineSpacing(0f, 1f)
            .setBreakStrategy(android.text.Layout.BREAK_STRATEGY_SIMPLE)
            .setHyphenationFrequency(android.text.Layout.HYPHENATION_FREQUENCY_NONE)
            .setMaxLines(1)
            .build()
        return NativeTextMeasure(if (value.isEmpty()) 0f else layout.getLineWidth(0), layout.height.toFloat())
    }

    fun measureTextPx(context: Context, value: String, sp: Float): Float =
        measureNativeText(context, value, sp, true).widthPx

    fun fitsAtMinimumFontSize(
        context: Context,
        value: String,
        availableWidthPx: Float,
        minimumSp: Float = 8f
    ): Boolean = measureNativeText(context, value, minimumSp, true).widthPx <= availableWidthPx

    internal data class ThreeLineTypography(
        val labelSp: Float, val valueSp: Float, val subtitleSp: Float,
        val measuredWidthsPx: List<Float>, val measuredHeightsPx: List<Float>,
        val availableWidthPx: Float, val availableHeightPx: Float,
        val overflowsHorizontally: Boolean, val overflowsVertically: Boolean
    )

    fun availableCellHeightPx(
        heightDp: Int,
        density: Float,
        additionalVerticalInsetDp: Float = 0f,
        cellVerticalPaddingDp: Float = 3f
    ): Float {
        // Runtime XML uses a 22dp header and an 18dp timestamp row.
        val contentHeightDp = heightDp - 22f - 18f - 1f - additionalVerticalInsetDp
        return ((contentHeightDp / 2f) - cellVerticalPaddingDp * 2f).coerceAtLeast(0f) * density
    }

    fun selectThreeLineTypography(
        context: Context, label: String, value: String, subtitle: String,
        availableWidthPx: Float, availableHeightPx: Float, footprint: DiagnosticWidgetFootprint,
        baseLabelSp: Float, baseSubtitleSp: Float,
        hero: Boolean = false, minimumValueSp: Float = 8f
    ): ThreeLineTypography {
        val labelCandidates = listOf(baseLabelSp, 8f, 7f).distinct().filter { it >= 7f }
        // Keep the candidate set independent of caller-provided base size so a wider slot
        // cannot accidentally receive a smaller primary value than the same half-width slot.
        val valueCandidates = (candidates(footprint, hero) +
            listOf(9f, 8f, minimumValueSp + 1f, minimumValueSp))
            .distinct().sortedDescending().filter { it >= minimumValueSp }
        val subtitleCandidates = listOf(baseSubtitleSp, 7f, 6f).distinct().filter { it >= 6f }
        data class Candidate(val labelSp: Float, val valueSp: Float, val subtitleSp: Float, val measures: List<NativeTextMeasure>)
        val valid = mutableListOf<Candidate>()
        for (labelSp in labelCandidates) for (valueSp in valueCandidates) for (subtitleSp in subtitleCandidates) {
            val measures = listOf(
                measureNativeText(context, label, labelSp, false),
                measureNativeText(context, value, valueSp, true)
            ) + if (subtitle.isNotEmpty()) listOf(measureNativeText(context, subtitle, subtitleSp, false)) else emptyList()
            if (measures.all { it.widthPx <= availableWidthPx } &&
                measures.sumOf { it.heightPx.toDouble() } <= availableHeightPx) {
                valid += Candidate(labelSp, valueSp, subtitleSp, measures)
            }
        }
        val chosen = valid.maxWithOrNull(
            compareBy<Candidate> { it.valueSp }
                .thenBy { it.labelSp + if (subtitle.isEmpty()) 0f else it.subtitleSp }
        ) ?: Candidate(
            labelCandidates.last(), valueCandidates.last(), subtitleCandidates.last(),
            listOf(
                measureNativeText(context, label, labelCandidates.last(), false),
                measureNativeText(context, value, valueCandidates.last(), true)
            ) + if (subtitle.isNotEmpty()) listOf(
                measureNativeText(context, subtitle, subtitleCandidates.last(), false)
            ) else emptyList()
        )
        val widths = chosen.measures.map { it.widthPx }
        val heights = chosen.measures.map { it.heightPx }
        return ThreeLineTypography(
            chosen.labelSp, chosen.valueSp, chosen.subtitleSp, widths, heights,
            availableWidthPx, availableHeightPx, widths.any { it > availableWidthPx },
            heights.sum() > availableHeightPx
        )
    }

    fun select(
        context: Context,
        values: List<String>,
        widthPx: Float,
        footprint: DiagnosticWidgetFootprint,
        hero: Boolean
    ): DiagnosticFontSelection {
        if (values.isEmpty()) return DiagnosticFontSelection(emptyList(), widthPx, emptyList(), emptyList())
        val candidates = candidates(footprint, hero)
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
        }
        fun measure(value: String, sp: Float): Float {
            paint.textSize = TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_SP, sp, context.resources.displayMetrics
            )
            return measureNativeText(context, value, sp, true).widthPx
        }
        val sizes = if (hero && values.size == 2) {
            val pairs = candidates.flatMap { first ->
                candidates.map { second -> first to second }
            }.filter { (first, second) -> kotlin.math.abs(first - second) <= 2f }
                .filter { (first, second) ->
                    measure(values[0], first) <= widthPx && measure(values[1], second) <= widthPx
                }
            if (pairs.isNotEmpty()) {
                val best = pairs.maxWithOrNull(compareBy<Pair<Float, Float>> { it.first + it.second }
                    .thenBy { -kotlin.math.abs(it.first - it.second) })!!
                listOf(best.first, best.second)
            } else {
                val first = candidates.firstOrNull { measure(values[0], it) <= widthPx } ?: candidates.last()
                val second = candidates.firstOrNull { measure(values[1], it) <= widthPx } ?: candidates.last()
                val adjustedFirst = first.coerceIn(second - 2f, second + 2f)
                val adjustedSecond = second.coerceIn(adjustedFirst - 2f, adjustedFirst + 2f)
                listOf(adjustedFirst, adjustedSecond)
            }
        } else {
            values.map { value -> candidates.firstOrNull { measure(value, it) <= widthPx } ?: candidates.last() }
        }
        val measured = values.mapIndexed { index, value -> measure(value, sizes[index]) }
        return DiagnosticFontSelection(
            sizesSp = sizes,
            availableWidthPx = widthPx,
            measuredWidthsPx = measured,
            overflowingValues = values.filterIndexed { index, _ -> measured[index] > widthPx }
        )
    }

    fun labelSizeSp(footprint: DiagnosticWidgetFootprint, hero: Boolean): Float = when (footprint) {
        DiagnosticWidgetFootprint.TWO_BY_TWO -> if (hero) 10f else 9f
        DiagnosticWidgetFootprint.THREE_BY_TWO -> if (hero) 11f else 10f
        DiagnosticWidgetFootprint.FOUR_BY_TWO -> if (hero) 12f else 11f
    }

    private fun candidates(footprint: DiagnosticWidgetFootprint, hero: Boolean): List<Float> = when {
        hero && footprint == DiagnosticWidgetFootprint.FOUR_BY_TWO -> listOf(26f, 24f, 22f, 20f, 18f, 16f, 14f)
        hero && footprint == DiagnosticWidgetFootprint.THREE_BY_TWO -> listOf(22f, 20f, 18f, 16f, 14f)
        hero -> listOf(19f, 17f, 15f, 13f)
        footprint == DiagnosticWidgetFootprint.FOUR_BY_TWO -> listOf(17f, 15f, 13f)
        footprint == DiagnosticWidgetFootprint.THREE_BY_TWO -> listOf(15f, 13f, 12f)
        footprint == DiagnosticWidgetFootprint.TWO_BY_TWO -> listOf(13f, 12f, 11f, 10f)
        else -> listOf(13f, 12f, 11f)
    }
}

internal object DiagnosticWidgetTimestamp {
    fun format(updatedAtMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        val timestamp = updatedAtMillis.takeIf { it > 0L } ?: nowMillis
        return java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
            .format(java.util.Date(timestamp))
    }
}

/** Compose preview uses the same matrix topology and resolved solid accent as RemoteViews. */
internal data class DiagnosticDividerSegment(
    val vertical: Boolean,
    val startFraction: Float,
    val endFraction: Float,
    val insetStartDp: Float = 9f,
    val insetEndDp: Float = 9f
)

internal fun diagnosticDividerSegments(
    footprint: DiagnosticWidgetFootprint,
    metricCount: Int
): List<DiagnosticDividerSegment> = when (metricCount.coerceIn(0, 4)) {
    2 -> if (footprint == DiagnosticWidgetFootprint.TWO_BY_TWO) {
        listOf(DiagnosticDividerSegment(vertical = false, startFraction = 0.5f, endFraction = 0.5f))
    } else {
        listOf(DiagnosticDividerSegment(vertical = true, startFraction = 0f, endFraction = 1f))
    }
    3 -> listOf(
        DiagnosticDividerSegment(vertical = true, startFraction = 0f, endFraction = 0.5f),
        DiagnosticDividerSegment(vertical = false, startFraction = 0.5f, endFraction = 0.5f)
    )
    4 -> listOf(
        DiagnosticDividerSegment(vertical = true, startFraction = 0f, endFraction = 1f),
        DiagnosticDividerSegment(vertical = false, startFraction = 0.5f, endFraction = 0.5f)
    )
    else -> emptyList()
}

internal fun applyDiagnosticDividerColor(views: RemoteViews, color: Int, vararg ids: Int) {
    ids.forEach { views.setInt(it, "setBackgroundColor", color) }
}
