package com.superdenot.powerguard.ui.widget

import android.appwidget.AppWidgetManager
import android.os.Build
import android.os.Bundle
import android.util.TypedValue
import android.widget.RemoteViews

object WidgetResizeScale {
    data class Scale(val horizontal: Float, val vertical: Float, val compact: Boolean)
    fun from(options: Bundle, baseWidthDp: Int, baseHeightDp: Int): Scale {
        val width = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, baseWidthDp).coerceAtLeast(1)
        val maxHeight = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0)
        val height = (maxHeight.takeIf { it > 0 } ?: options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, baseHeightDp)).coerceAtLeast(1)
        val x = (width.toFloat() / baseWidthDp.coerceAtLeast(1)).coerceIn(0.72f, 1.8f)
        val y = (height.toFloat() / baseHeightDp.coerceAtLeast(1)).coerceIn(0.72f, 1.8f)
        return Scale(x, y, height < 115)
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
