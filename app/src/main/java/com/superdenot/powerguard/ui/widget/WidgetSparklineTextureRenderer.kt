package com.superdenot.powerguard.ui.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint

internal object WidgetSparklineTextureRenderer {
    fun render(width: Int, height: Int, accent: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(width.coerceAtLeast(1), height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = (accent and 0x00FFFFFF) or 0x33000000 }
        val spacing = 7f
        var y = 3f
        while (y < height) {
            var x = 3f
            while (x < width) {
                canvas.drawCircle(x, y, 0.8f, paint)
                x += spacing
            }
            y += spacing
        }
        return bitmap
    }
}
