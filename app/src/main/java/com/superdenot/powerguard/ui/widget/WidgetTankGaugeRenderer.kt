package com.superdenot.powerguard.ui.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import kotlin.math.min

/** Vertical battery tank gauge with dp-based frame, rounded corners, and proportional terminal. */
internal object WidgetTankGaugeRenderer {
    fun render(
        widthPx: Int,
        heightPx: Int,
        valuePercent: Float?,
        accent: Int,
        track: Int,
        density: Float,
        cornerRadiusDp: Float = 12f,
        strokeWidthDp: Float = 2f
    ): Bitmap {
        val width = widthPx.coerceIn(1, 512)
        val height = heightPx.coerceIn(1, 512)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val stroke = min(strokeWidthDp * density, width * 0.09f).coerceAtLeast(1f)
        val radius = min(cornerRadiusDp * density, min(width, height) * 0.5f).coerceAtLeast(2f * density)
        val terminalWidth = width * 0.36f
        val terminalHeight = min(7f * density, height * 0.14f)
        val terminalBottom = 8f * density
        val body = RectF(stroke, terminalBottom, width - stroke, height - stroke)
        val terminal = RectF(
            (width - terminalWidth) / 2f,
            (terminalBottom - terminalHeight).coerceAtLeast(0f),
            (width + terminalWidth) / 2f,
            terminalBottom + stroke * 0.35f
        )
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = (track and 0x00FFFFFF) or (0x24 shl 24) // 14% inner track
        }
        canvas.drawRoundRect(body, radius, radius, paint)

        paint.style = Paint.Style.STROKE
        paint.strokeWidth = min(1.5f * density, stroke)
        paint.color = track
        canvas.drawRoundRect(terminal, stroke, stroke, paint)
        canvas.drawRoundRect(body, radius, radius, paint)

        val value = valuePercent?.takeIf { it.isFinite() && it in 0f..100f }
        if (value != null && value > 0f) {
            val inset = stroke * 1.35f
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
        val innerInset = stroke * 1.6f
        val scaleLeft = body.left + innerInset
        val scaleRight = body.right - innerInset
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = (0.75f * density).coerceAtLeast(1f)
        paint.color = (track and 0x00FFFFFF) or (0xAA shl 24)
        listOf(0.25f, 0.50f, 0.75f).forEach { fraction ->
            val y = body.bottom - innerInset - (body.height() - innerInset * 2f) * fraction
            canvas.drawLine(scaleLeft, y, scaleRight, y, paint)
        }
        return bitmap
    }
}
