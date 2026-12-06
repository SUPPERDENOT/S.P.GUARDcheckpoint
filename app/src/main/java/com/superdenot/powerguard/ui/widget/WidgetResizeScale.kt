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
        val height = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, baseHeightDp).coerceAtLeast(1)
        val x = (width.toFloat() / baseWidthDp.coerceAtLeast(1)).coerceIn(0.72f, 1.8f)
        val y = (height.toFloat() / baseHeightDp.coerceAtLeast(1)).coerceIn(0.72f, 1.8f)
        return Scale(x, y, height < 115)
    }
    fun applyTextScale(views: RemoteViews, scale: Scale, baseSp: Float, vararg ids: Int) {
        val factor = ((scale.horizontal + scale.vertical) / 2f).coerceIn(0.82f, 1.55f)
        ids.forEach { views.setTextViewTextSize(it, TypedValue.COMPLEX_UNIT_SP, baseSp * factor) }
    }
    fun applyTextScaleCapped(views: RemoteViews, scale: Scale, baseSp: Float, maxScale: Float, vararg ids: Int) {
        val factor = ((scale.horizontal + scale.vertical) / 2f).coerceIn(0.82f, maxScale.coerceAtLeast(0.82f))
        ids.forEach { views.setTextViewTextSize(it, TypedValue.COMPLEX_UNIT_SP, baseSp * factor) }
    }

    fun applySquareViewScale(views: RemoteViews, scale: Scale, baseSizeDp: Int, maxSizeDp: Int, vararg ids: Int) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        val size = (baseSizeDp * maxOf(scale.horizontal, scale.vertical).coerceIn(1f, 1.8f)).coerceAtMost(maxSizeDp.toFloat())
        ids.forEach {
            views.setViewLayoutWidth(it, size, TypedValue.COMPLEX_UNIT_DIP)
            views.setViewLayoutHeight(it, size, TypedValue.COMPLEX_UNIT_DIP)
        }
    }

    fun applyViewSizeScale(views: RemoteViews, scale: Scale, baseWidthDp: Int, baseHeightDp: Int, vararg ids: Int) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        val factor = maxOf(scale.horizontal, scale.vertical).coerceIn(1f, 1.8f)
        val width = (baseWidthDp * factor).coerceAtMost(76f)
        val height = (baseHeightDp * factor).coerceAtMost(132f)
        ids.forEach {
            views.setViewLayoutWidth(it, width, TypedValue.COMPLEX_UNIT_DIP)
            views.setViewLayoutHeight(it, height, TypedValue.COMPLEX_UNIT_DIP)
        }
    }
}
