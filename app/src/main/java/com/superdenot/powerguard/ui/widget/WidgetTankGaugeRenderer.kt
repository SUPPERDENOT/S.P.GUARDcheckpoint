package com.superdenot.powerguard.ui.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF

/** Dedicated SOH tank gauge renderer; deliberately independent of the protected WidgetCanvasRenderer. */
internal object WidgetTankGaugeRenderer {
    fun render(width: Int, height: Int, valuePercent: Float?, accent: Int, track: Int): Bitmap {
        val w = width.coerceAtLeast(1)
        val h = height.coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val stroke = (h * 0.14f).coerceAtLeast(3f)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = stroke
            strokeCap = Paint.Cap.ROUND
        }
        val inset = stroke / 2f
        val bounds = RectF(inset, inset, w - inset, h - inset)
        paint.color = track
        canvas.drawRoundRect(bounds, h / 2f, h / 2f, paint)
        val value = valuePercent?.takeIf { it.isFinite() && it in 0f..200f }
        if (value != null) {
            paint.color = accent
            canvas.drawArc(bounds, -90f, 360f * (value.coerceIn(0f, 100f) / 100f), false, paint)
        }
        return bitmap
    }
}
