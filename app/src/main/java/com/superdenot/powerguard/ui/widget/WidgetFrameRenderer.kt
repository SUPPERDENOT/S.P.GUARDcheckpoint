package com.superdenot.powerguard.ui.widget

import android.graphics.Bitmap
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
    val innerCornerRadiusPx: Float? = null,
    val innerStrokeWidthPx: Float? = null
)

internal data class WidgetFrameAccentColors(val primary: Int, val secondary: Int)

/** Crisp accent rims rendered into the existing RemoteViews rim layer. */
internal object WidgetFrameRenderer {
    private const val SPG_CYAN = 0xFF22D3EE.toInt()
    private const val SPG_CYAN_SECONDARY = 0xFF0284C7.toInt()
    private const val ELECTRIC_COBALT = 0xFF3B82F6.toInt()
    private const val ELECTRIC_COBALT_SECONDARY = 0xFF1D4ED8.toInt()

    /** Resolves the same app-theme/polarity-aware colors for preview and launcher rendering. */
    fun resolveAccentColors(
        palette: WidgetAccentPalette,
        appThemeAccent: Int,
        darkSurface: Boolean,
        surfaceColor: Int = 0xFFFFFFFF.toInt()
    ): WidgetFrameAccentColors {
        val stops = when (palette) {
            WidgetAccentPalette.SPG_CYAN -> SPG_CYAN to SPG_CYAN_SECONDARY
            WidgetAccentPalette.ELECTRIC_COBALT -> ELECTRIC_COBALT to ELECTRIC_COBALT_SECONDARY
            WidgetAccentPalette.SYSTEM_DYNAMIC -> {
                val safeAccent = WidgetStyleResolver.resolveSystemDynamicAccent(appThemeAccent, darkSurface, surfaceColor)
                safeAccent to safeAccent
            }
        }
        return WidgetFrameAccentColors(
            primary = WidgetStyleResolver.resolveFrameAccent(stops.first, darkSurface),
            secondary = WidgetStyleResolver.resolveFrameAccent(stops.second, darkSurface)
        )
    }

    /** Pure geometry keeps bitmap inset alignment independently verifiable in unit tests. */
    fun geometry(widthPx: Int, heightPx: Int, density: Float, style: WidgetFrameStyle): WidgetFrameGeometry? {
        if (style == WidgetFrameStyle.NONE || widthPx <= 0 || heightPx <= 0 || density <= 0f) return null
        val stroke = when (style) {
            WidgetFrameStyle.DOUBLE_RIM -> 1.25f * density
            WidgetFrameStyle.GRADIENT_RIM -> 1.75f * density
            else -> 1.5f * density
        }
        val outerInset = stroke / 2f
        val cardCornerRadius = 20f * density
        // Store the visible edge inset; drawing adds half the stroke to reach its centerline.
        val innerInset = if (style == WidgetFrameStyle.DOUBLE_RIM) 2.5f * density else null
        val innerStroke = if (innerInset != null) 1f * density else null
        val innerCenterInset = innerInset?.let { it + (innerStroke ?: 0f) / 2f }
        return WidgetFrameGeometry(
            strokeWidthPx = stroke,
            outerInsetPx = outerInset,
            outerCornerRadiusPx = (cardCornerRadius - outerInset).coerceAtLeast(0f),
            innerInsetPx = innerInset,
            innerCornerRadiusPx = innerCenterInset?.let { (cardCornerRadius - it).coerceAtLeast(0f) },
            innerStrokeWidthPx = innerStroke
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
        geometry.innerInsetPx?.let { visibleInset ->
            paint.shader = null
            paint.color = secondary
            val innerStroke = geometry.innerStrokeWidthPx ?: 1f * density
            paint.strokeWidth = innerStroke
            val centerInset = visibleInset + innerStroke / 2f
            val innerRadius = geometry.innerCornerRadiusPx ?: 0f
            canvas.drawRoundRect(
                RectF(centerInset, centerInset, widthPx - centerInset, heightPx - centerInset),
                innerRadius, innerRadius, paint
            )
        }
        return bitmap
    }
}
