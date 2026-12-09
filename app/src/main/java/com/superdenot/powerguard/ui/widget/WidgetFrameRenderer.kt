package com.superdenot.powerguard.ui.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.os.Build
import kotlin.math.pow
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader

internal data class WidgetFrameGeometry(
    val strokeWidthPx: Float,
    val outerInsetPx: Float,
    val outerCornerRadiusPx: Float,
    val innerInsetPx: Float? = null,
    val innerCornerRadiusPx: Float? = null
)

internal data class WidgetFrameAccentColors(val primary: Int, val secondary: Int)

/** Crisp accent rims rendered into the existing RemoteViews rim layer. */
internal object WidgetFrameRenderer {
    private const val SPG_CYAN = 0xFF22D3EE.toInt()
    private const val SPG_CYAN_SECONDARY = 0xFF0284C7.toInt()
    private const val ELECTRIC_COBALT = 0xFF3B82F6.toInt()
    private const val ELECTRIC_COBALT_SECONDARY = 0xFF1D4ED8.toInt()
    private const val DYNAMIC_FALLBACK = 0xFF38BDF8.toInt()

    fun resolveAccentColors(context: Context, palette: WidgetAccentPalette): WidgetFrameAccentColors = when (palette) {
        WidgetAccentPalette.SPG_CYAN -> WidgetFrameAccentColors(SPG_CYAN, SPG_CYAN_SECONDARY)
        WidgetAccentPalette.ELECTRIC_COBALT -> WidgetFrameAccentColors(ELECTRIC_COBALT, ELECTRIC_COBALT_SECONDARY)
        WidgetAccentPalette.SYSTEM_DYNAMIC -> {
            val systemAccent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                runCatching { context.getColor(android.R.color.system_accent1_400) }.getOrNull()
            } else null
            val primary = systemAccent?.takeIf(::isReadableOnInstrumentSurface) ?: DYNAMIC_FALLBACK
            WidgetFrameAccentColors(primary, primary)
        }
    }

    internal fun isReadableOnInstrumentSurface(color: Int): Boolean = relativeLuminance(color) >= 0.16

    private fun relativeLuminance(color: Int): Double {
        fun channel(value: Int): Double {
            val srgb = value / 255.0
            return if (srgb <= 0.04045) srgb / 12.92 else ((srgb + 0.055) / 1.055).pow(2.4)
        }
        val red = channel(Color.red(color))
        val green = channel(Color.green(color))
        val blue = channel(Color.blue(color))
        return 0.2126 * red + 0.7152 * green + 0.0722 * blue
    }
    /** Pure geometry keeps bitmap inset alignment independently verifiable in unit tests. */
    fun geometry(widthPx: Int, heightPx: Int, density: Float, style: WidgetFrameStyle): WidgetFrameGeometry? {
        if (style == WidgetFrameStyle.NONE || widthPx <= 0 || heightPx <= 0 || density <= 0f) return null
        val stroke = if (style == WidgetFrameStyle.GRADIENT_RIM) 1.75f * density else 1.5f * density
        val outerInset = stroke / 2f
        val cardCornerRadius = 20f * density
        val innerInset = if (style == WidgetFrameStyle.DOUBLE_RIM) 3f * density + stroke else null
        return WidgetFrameGeometry(
            strokeWidthPx = stroke,
            outerInsetPx = outerInset,
            outerCornerRadiusPx = (cardCornerRadius - outerInset).coerceAtLeast(0f),
            innerInsetPx = innerInset,
            innerCornerRadiusPx = innerInset?.let { (cardCornerRadius - it).coerceAtLeast(0f) }
        )
    }

    fun render(widthPx: Int, heightPx: Int, density: Float, style: WidgetFrameStyle, primary: Int, secondary: Int): Bitmap? {
        val geometry = geometry(widthPx, heightPx, density, style) ?: return null
        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.style = Paint.Style.STROKE
            strokeWidth = geometry.strokeWidthPx
            color = primary
        }
        if (style == WidgetFrameStyle.GRADIENT_RIM) {
            paint.shader = LinearGradient(0f, 0f, widthPx.toFloat(), heightPx.toFloat(), primary, secondary, Shader.TileMode.CLAMP)
        }
        val outerInset = geometry.outerInsetPx
        canvas.drawRoundRect(
            RectF(outerInset, outerInset, widthPx - outerInset, heightPx - outerInset),
            geometry.outerCornerRadiusPx, geometry.outerCornerRadiusPx, paint
        )
        geometry.innerInsetPx?.let { innerInset ->
            paint.shader = null
            paint.color = secondary
            paint.strokeWidth = 0.75f * density
            val innerRadius = geometry.innerCornerRadiusPx ?: 0f
            canvas.drawRoundRect(
                RectF(innerInset, innerInset, widthPx - innerInset, heightPx - innerInset),
                innerRadius, innerRadius, paint
            )
        }
        return bitmap
    }
}
