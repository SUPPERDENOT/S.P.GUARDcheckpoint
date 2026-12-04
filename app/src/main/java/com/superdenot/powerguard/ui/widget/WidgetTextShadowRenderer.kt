package com.superdenot.powerguard.ui.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader

internal object WidgetTextShadowRenderer {
    fun render(width: Int, height: Int, darkSurface: Boolean): Bitmap {
        val bitmap = Bitmap.createBitmap(width.coerceAtLeast(1), height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val color = if (darkSurface) 0x55000000.toInt() else 0x44FFFFFF
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val spots = listOf(
            width * 0.58f to height * 0.28f,
            width * 0.58f to height * 0.58f,
            width * 0.28f to height * 0.32f,
            width * 0.78f to height * 0.72f
        )
        spots.forEach { (x, y) ->
            val radius = minOf(width, height) * 0.24f
            paint.shader = RadialGradient(
                x, y, radius,
                color, 0x00000000, Shader.TileMode.CLAMP
            )
            canvas.drawCircle(x, y, radius, paint)
        }
        return bitmap
    }
}
