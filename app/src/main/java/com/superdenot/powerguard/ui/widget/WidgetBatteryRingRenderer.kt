package com.superdenot.powerguard.ui.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF

/** Small bounded circular battery indicator used by the Device & TWS Hub. */
internal object WidgetBatteryRingRenderer {
    fun render(sizePx: Int, percent: Int?, progressColor: Int, trackColor: Int, density: Float = 1f): Bitmap {
        val size = sizePx.coerceIn(1, 256)
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val stroke = (size * 0.105f).coerceAtLeast(2f)
        val inset = calculateInset(size, density)
        val bounds = RectF(inset, inset, size - inset, size - inset)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = stroke
            strokeCap = Paint.Cap.ROUND
            color = trackColor
        }
        // A full circle is rendered as a circle, avoiding a coincident arc start/end seam.
        canvas.drawCircle(bounds.centerX(), bounds.centerY(), bounds.width() / 2f, paint)
        percent?.takeIf { it in 0..100 }?.let {
            paint.color = progressColor
            if (it == 100) {
                canvas.drawCircle(bounds.centerX(), bounds.centerY(), bounds.width() / 2f, paint)
            } else {
                canvas.drawArc(bounds, -90f, 360f * it / 100f, false, paint)
            }
        }
        return bitmap
    }

    internal fun calculateInset(sizePx: Int, density: Float): Float {
        val stroke = (sizePx.coerceIn(1, 256) * 0.105f).coerceAtLeast(2f)
        return stroke / 2f + 2f * density.coerceAtLeast(0.1f)
    }
}
