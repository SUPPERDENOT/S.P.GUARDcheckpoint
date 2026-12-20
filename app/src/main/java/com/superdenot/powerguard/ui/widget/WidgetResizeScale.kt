package com.superdenot.powerguard.ui.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.util.TypedValue
import android.util.SizeF
import kotlin.math.roundToInt
import android.widget.RemoteViews

data class WidgetEffectiveDimensions(val widthDp: Int, val heightDp: Int) {
    companion object {
        fun from(options: Bundle, defaultWidthDp: Int, defaultHeightDp: Int): WidgetEffectiveDimensions {
            val minWidth = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, defaultWidthDp).coerceAtLeast(1)
            val maxWidth = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 0).takeIf { it > 0 } ?: minWidth
            val minHeight = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, defaultHeightDp).coerceAtLeast(1)
            val maxHeight = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0).takeIf { it > 0 } ?: minHeight
            return WidgetEffectiveDimensions(maxOf(minWidth, maxWidth), maxOf(minHeight, maxHeight))
        }

        fun forWidget(context: Context, appWidgetId: Int, defaultWidthDp: Int, defaultHeightDp: Int): WidgetEffectiveDimensions {
            if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return WidgetEffectiveDimensions(defaultWidthDp, defaultHeightDp)
            return from(AppWidgetManager.getInstance(context).getAppWidgetOptions(appWidgetId), defaultWidthDp, defaultHeightDp)
        }
    }
}

object WidgetResizeScale {
    data class Scale(val horizontal: Float, val vertical: Float, val compact: Boolean)
    fun from(options: Bundle, baseWidthDp: Int, baseHeightDp: Int): Scale {
        val dimensions = WidgetEffectiveDimensions.from(options, baseWidthDp, baseHeightDp)
        val x = (dimensions.widthDp.toFloat() / baseWidthDp.coerceAtLeast(1)).coerceIn(0.72f, 1.8f)
        val y = (dimensions.heightDp.toFloat() / baseHeightDp.coerceAtLeast(1)).coerceIn(0.72f, 1.8f)
        return Scale(x, y, dimensions.heightDp < 115)
    }
    internal fun proportionalFactor(scale: Scale, minScale: Float, maxScale: Float): Float =
        minOf(scale.horizontal, scale.vertical).coerceIn(minScale, maxScale)

    internal fun dimensionFactor(scale: Scale, minScale: Float = 0.72f, maxScale: Float = 1.8f): Float =
        maxOf(scale.horizontal, scale.vertical).coerceIn(minScale, maxScale)

    internal fun scaledDimensionDp(baseSizeDp: Int, factor: Float, maxSizeDp: Int): Float =
        minOf(baseSizeDp * factor, maxSizeDp.toFloat())

    fun applyTextScale(views: RemoteViews, scale: Scale, baseSp: Float, vararg ids: Int) {
        val factor = proportionalFactor(scale, 0.72f, 1.55f)
        ids.forEach { views.setTextViewTextSize(it, TypedValue.COMPLEX_UNIT_SP, baseSp * factor) }
    }
    fun applyTextScaleCapped(views: RemoteViews, scale: Scale, baseSp: Float, maxScale: Float, vararg ids: Int) {
        val factor = proportionalFactor(scale, 0.72f, maxScale.coerceAtLeast(0.72f))
        ids.forEach { views.setTextViewTextSize(it, TypedValue.COMPLEX_UNIT_SP, baseSp * factor) }
    }

    fun applySquareViewScale(views: RemoteViews, scale: Scale, baseSizeDp: Int, maxSizeDp: Int, vararg ids: Int) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        val size = scaledDimensionDp(baseSizeDp, dimensionFactor(scale), maxSizeDp)
        ids.forEach {
            views.setViewLayoutWidth(it, size, TypedValue.COMPLEX_UNIT_DIP)
            views.setViewLayoutHeight(it, size, TypedValue.COMPLEX_UNIT_DIP)
        }
    }

    fun applyViewSizeScale(views: RemoteViews, scale: Scale, baseWidthDp: Int, baseHeightDp: Int, vararg ids: Int) =
        applyViewSizeScaleCapped(views, scale, baseWidthDp, baseHeightDp, 180, 180, *ids)

    fun applyViewSizeScaleCapped(
        views: RemoteViews,
        scale: Scale,
        baseWidthDp: Int,
        baseHeightDp: Int,
        maxWidthDp: Int,
        maxHeightDp: Int,
        vararg ids: Int
    ) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        val factor = dimensionFactor(scale)
        val width = scaledDimensionDp(baseWidthDp, factor, maxWidthDp)
        val height = scaledDimensionDp(baseHeightDp, factor, maxHeightDp)
        ids.forEach {
            views.setViewLayoutWidth(it, width, TypedValue.COMPLEX_UNIT_DIP)
            views.setViewLayoutHeight(it, height, TypedValue.COMPLEX_UNIT_DIP)
        }
    }
}


enum class TacticalHudTier { COMPACT_2X1, MEDIUM_3X1, FULL_4X1 }

/**
 * Width bands are initial candidates only; calibrate them with physical launcher QA on itel P55.
 * The 200dp and 295dp boundaries must not be treated as OEM-independent cell measurements.
 */
object TacticalHudTierResolver {
    fun resolve(widthDp: Int): TacticalHudTier = when {
        widthDp < 200 -> TacticalHudTier.COMPACT_2X1
        widthDp < 295 -> TacticalHudTier.MEDIUM_3X1
        else -> TacticalHudTier.FULL_4X1
    }

    fun resolveWidthDp(
        options: Bundle,
        isLandscape: Boolean,
        sdkInt: Int = Build.VERSION.SDK_INT,
        defaultWidthDp: Int = 250
    ): Int {
        if (sdkInt >= Build.VERSION_CODES.S) {
            @Suppress("DEPRECATION")
            val sizes = options.getParcelableArrayList<SizeF>(AppWidgetManager.OPTION_APPWIDGET_SIZES)
                .orEmpty()
                .filter { it.width > 0f && it.height > 0f }
            val selected = when {
                sizes.size == 1 -> sizes.first()
                sizes.size > 1 -> {
                    val orientationMatches = sizes.filter { size ->
                        if (isLandscape) size.width >= size.height else size.height > size.width
                    }
                    val candidates = orientationMatches.ifEmpty { sizes }
                    candidates.maxWithOrNull(
                        compareBy<SizeF> {
                            if (isLandscape) it.width / it.height else it.height / it.width
                        }.thenBy { it.width * it.height }.thenBy { it.width }
                    )
                }
                else -> null
            }
            if (selected != null) return selected.width.roundToInt().coerceAtLeast(1)
        }

        // Legacy AppWidgetOptions are orientation-specific: MIN_WIDTH in portrait, MAX_WIDTH in landscape.
        val key = if (isLandscape) AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH
            else AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH
        return options.getInt(key, defaultWidthDp).takeIf { it > 0 } ?: defaultWidthDp
    }

    fun resolveWidthDp(context: Context, appWidgetId: Int, defaultWidthDp: Int = 250): Int {
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return defaultWidthDp
        val options = AppWidgetManager.getInstance(context).getAppWidgetOptions(appWidgetId)
        val landscape = context.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        return resolveWidthDp(options, landscape, Build.VERSION.SDK_INT, defaultWidthDp)
    }
}
