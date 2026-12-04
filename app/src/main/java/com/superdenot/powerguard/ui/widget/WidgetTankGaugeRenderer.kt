package com.superdenot.powerguard.ui.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF

/** Vertical battery tank gauge; fill height is proportional to the measured battery percentage. */
internal object WidgetTankGaugeRenderer {
    fun render(width: Int, height: Int, valuePercent: Float?, accent: Int, track: Int): Bitmap {
        val w = width.coerceIn(1, 256)
        val h = height.coerceIn(1, 256)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val stroke = (w * 0.075f).coerceAtLeast(2f)
        val body = RectF(stroke, h * 0.10f, w - stroke, h - stroke)
        val radius = w * 0.16f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL; color = track }
        canvas.drawRoundRect(body, radius, radius, paint)
        val terminal = RectF(w * 0.34f, 1f, w * 0.66f, h * 0.12f)
        canvas.drawRoundRect(terminal, stroke, stroke, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = stroke
        paint.color = track
        canvas.drawRoundRect(body, radius, radius, paint)
        val value = valuePercent?.takeIf { it.isFinite() && it in 0f..100f }
        if (value != null && value > 0f) {
            val inset = stroke * 1.45f
            val inner = RectF(body.left + inset, body.top + inset, body.right - inset, body.bottom - inset)
            val fillTop = inner.bottom - inner.height() * (value / 100f)
            val liquid = RectF(inner.left, fillTop, inner.right, inner.bottom)
            paint.style = Paint.Style.FILL
            paint.color = accent
            canvas.save()
            canvas.clipRect(inner)
            canvas.drawRoundRect(liquid, radius * 0.55f, radius * 0.55f, paint)
            canvas.restore()
        }
        return bitmap
    }
}
