package com.superdenot.powerguard.ui.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF

/** Separate overlay so the protected WidgetCanvasRenderer remains unchanged. */
internal object WidgetBezelRenderer {
    fun render(width: Int, height: Int, color: Int, density: Float): Bitmap {
        val safeWidth = width.coerceAtLeast(64)
        val safeHeight = height.coerceAtLeast(48)
        return Bitmap.createBitmap(safeWidth, safeHeight, Bitmap.Config.ARGB_8888).also { bitmap ->
            val canvas = Canvas(bitmap)
            val outerStroke = (1.5f * density).coerceAtLeast(1f)
            val innerStroke = (0.75f * density).coerceAtLeast(1f)
            val outerInset = outerStroke / 2f + 1f
            val outer = RectF(outerInset, outerInset, safeWidth - outerInset, safeHeight - outerInset)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = color
                style = Paint.Style.STROKE
                strokeWidth = outerStroke
            }
            canvas.drawRoundRect(outer, 18f * density, 18f * density, paint)
            val innerInset = 5f * density
            val inner = RectF(innerInset, innerInset, safeWidth - innerInset, safeHeight - innerInset)
            paint.strokeWidth = innerStroke
            canvas.drawRoundRect(inner, 14f * density, 14f * density, paint)
        }
    }
}
