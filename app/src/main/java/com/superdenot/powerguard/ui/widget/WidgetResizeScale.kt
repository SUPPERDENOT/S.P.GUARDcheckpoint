package com.superdenot.powerguard.ui.widget

import android.appwidget.AppWidgetManager
import android.os.Bundle

/** Deterministic layout scaling from launcher-reported widget bounds. */
internal object WidgetResizeScale {
    data class Scale(val horizontal: Float, val vertical: Float, val compact: Boolean)

    fun from(options: Bundle, baseWidthDp: Int, baseHeightDp: Int): Scale {
        val width = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, baseWidthDp).coerceAtLeast(1)
        val height = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, baseHeightDp).coerceAtLeast(1)
        val x = (width.toFloat() / baseWidthDp.coerceAtLeast(1)).coerceIn(0.72f, 1.35f)
        val y = (height.toFloat() / baseHeightDp.coerceAtLeast(1)).coerceIn(0.72f, 1.35f)
        return Scale(x, y, height < 115)
    }
}
