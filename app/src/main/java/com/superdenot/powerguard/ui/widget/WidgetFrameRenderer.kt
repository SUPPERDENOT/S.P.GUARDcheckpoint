package com.superdenot.powerguard.ui.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader

/** Crisp accent rims rendered into the existing RemoteViews rim layer. */
internal object WidgetFrameRenderer {
    fun render(widthPx: Int, heightPx: Int, density: Float, style: WidgetFrameStyle, primary: Int, secondary: Int): Bitmap? {
        if (style == WidgetFrameStyle.NONE || widthPx <= 0 || heightPx <= 0) return null
        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val stroke = if (style == WidgetFrameStyle.GRADIENT_RIM) 1.75f * density else 1.5f * density
        val inset = stroke / 2f
        val cardCornerRadius = 20f * density
        val outerRadius = (cardCornerRadius - inset).coerceAtLeast(0f)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.style = Paint.Style.STROKE
            strokeWidth = stroke
            color = primary
        }
        if (style == WidgetFrameStyle.GRADIENT_RIM) {
            paint.shader = LinearGradient(0f, 0f, widthPx.toFloat(), heightPx.toFloat(), primary, secondary, Shader.TileMode.CLAMP)
        }
        canvas.drawRoundRect(RectF(inset, inset, widthPx - inset, heightPx - inset), outerRadius, outerRadius, paint)
        if (style == WidgetFrameStyle.DOUBLE_RIM) {
            val innerInset = 3f * density + stroke
            paint.shader = null
            paint.color = secondary
            paint.strokeWidth = 0.75f * density
            val innerRadius = (cardCornerRadius - innerInset).coerceAtLeast(0f)
            canvas.drawRoundRect(
                RectF(innerInset, innerInset, widthPx - innerInset, heightPx - innerInset),
                innerRadius, innerRadius, paint
            )
        }
        return bitmap
    }
}
