package com.superdenot.powerguard.ui.widget

import android.appwidget.AppWidgetManager
import android.os.Bundle
import android.util.TypedValue
import android.widget.RemoteViews

internal object WidgetResizeScale {
    data class Scale(val horizontal: Float, val vertical: Float, val compact: Boolean)
    fun from(options: Bundle, baseWidthDp: Int, baseHeightDp: Int): Scale {
        val width = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, baseWidthDp).coerceAtLeast(1)
        val height = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, baseHeightDp).coerceAtLeast(1)
        val x = (width.toFloat() / baseWidthDp.coerceAtLeast(1)).coerceIn(0.72f, 1.35f)
        val y = (height.toFloat() / baseHeightDp.coerceAtLeast(1)).coerceIn(0.72f, 1.35f)
        return Scale(x, y, height < 115)
    }
    fun applyTextScale(views: RemoteViews, scale: Scale, baseSp: Float, vararg ids: Int) {
        val factor = ((scale.horizontal + scale.vertical) / 2f).coerceIn(0.82f, 1.18f)
        ids.forEach { views.setTextViewTextSize(it, TypedValue.COMPLEX_UNIT_SP, baseSp * factor) }
    }
}
