package com.superdenot.powerguard.ui.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF

internal object WidgetActionPillRenderer {
    fun render(width: Int, height: Int, resolvedStyle: ResolvedWidgetStyle, density: Float): Bitmap {
        val bitmap = Bitmap.createBitmap(width.coerceAtLeast(1), height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val bounds = RectF(2f, 2f, bitmap.width - 2f, bitmap.height - 2f)
        val radius = bounds.height() / 2f
        val shadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = resolvedStyle.actionPillFill
            setShadowLayer(3f * density, 0f, 1.5f * density, 0x55000000)
        }
        canvas.drawRoundRect(bounds, radius, radius, shadow)
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = resolvedStyle.actionPillFill }
        canvas.drawRoundRect(bounds, radius, radius, fill)
        val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x44FFFFFF
            style = Paint.Style.STROKE
            strokeWidth = 1f * density
        }
        canvas.drawArc(RectF(bounds.left + 1f, bounds.top + 1f, bounds.right - 1f, bounds.bottom - 1f), 190f, 160f, false, rim)
        val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = resolvedStyle.actionPillBorder
            style = Paint.Style.STROKE
            strokeWidth = 1.2f * density
        }
        canvas.drawRoundRect(bounds, radius, radius, border)
        return bitmap
    }
}
