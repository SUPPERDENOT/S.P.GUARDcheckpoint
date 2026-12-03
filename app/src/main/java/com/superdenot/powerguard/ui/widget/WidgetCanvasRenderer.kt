package com.superdenot.powerguard.ui.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.util.LruCache
import kotlin.math.max

/** Small bitmap primitives shared by the widget RemoteViews layer. */
internal object WidgetCanvasRenderer {
    const val MAX_CACHE_BYTES = 768 * 1024 // Three 256 KiB primitives fit below the 1 MiB Binder budget.
    private const val MAX_DIMENSION_PX = 256
    private val cache = object : LruCache<String, Bitmap>(MAX_CACHE_BYTES) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    fun renderSohArc(percent: Float?, sizePx: Int, palette: WidgetPalette): Bitmap = cached(
        "soh:${percent?.toBits()}:$sizePx:${palette.hashCode()}"
    ) {
        val size = safeDimension(sizePx)
        Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).also { bitmap ->
            val canvas = Canvas(bitmap)
            val stroke = max(3f, size * 0.085f)
            val inset = stroke / 2f + 1f
            val bounds = RectF(inset, inset, size - inset, size - inset)
            val track = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.outline
                style = Paint.Style.STROKE
                strokeWidth = stroke
            }
            canvas.drawArc(bounds, -90f, 360f, false, track)
            val value = percent?.takeIf { it.isFinite() && it in 0f..100f } ?: 0f
            val progress = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.accent
                style = Paint.Style.STROKE
                strokeWidth = stroke
                strokeCap = Paint.Cap.ROUND
            }
            canvas.drawArc(bounds, -90f, 3.6f * value, false, progress)
        }
    }

    fun renderCurrentSparkline(samples: List<Float>, widthPx: Int, heightPx: Int, palette: WidgetPalette): Bitmap = cached(
        "spark:${samples.hashCode()}:$widthPx:$heightPx:${palette.hashCode()}"
    ) {
        val width = safeDimension(widthPx)
        val height = safeDimension(heightPx)
        Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).also { bitmap ->
            val canvas = Canvas(bitmap)
            val safe = samples.filter(Float::isFinite).takeLast(WidgetTelemetrySnapshot.MAX_SPARKLINE_SAMPLES)
            if (safe.isNotEmpty()) {
                val minValue = safe.minOrNull() ?: 0f
                val maxValue = safe.maxOrNull() ?: minValue
                val range = (maxValue - minValue).takeIf { it > 0f } ?: 1f
                val path = Path()
                safe.forEachIndexed { index, value ->
                    val x = if (safe.size == 1) width / 2f else index * (width - 2f) / (safe.size - 1)
                    val y = height - 2f - ((value - minValue) / range) * (height - 4f)
                    if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                canvas.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = palette.accent
                    style = Paint.Style.STROKE
                    strokeWidth = max(2f, height * 0.07f)
                    strokeCap = Paint.Cap.ROUND
                    strokeJoin = Paint.Join.ROUND
                })
            }
        }
    }

    fun renderSegmentedProgress(percent: Float?, widthPx: Int, heightPx: Int, palette: WidgetPalette): Bitmap = cached(
        "segments:${percent?.toBits()}:$widthPx:$heightPx:${palette.hashCode()}"
    ) {
        val width = safeDimension(widthPx)
        val height = safeDimension(heightPx)
        Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).also { bitmap ->
            val canvas = Canvas(bitmap)
            val safePercent = percent?.takeIf { it.isFinite() && it in 0f..100f }
            val segments = 10
            val gap = max(1f, width * 0.012f)
            val segmentWidth = (width - gap * (segments - 1)) / segments
            val radius = max(1f, height * 0.18f)
            repeat(segments) { index ->
                val left = index * (segmentWidth + gap)
                val rect = RectF(left, 0f, left + segmentWidth, height.toFloat())
                val active = safePercent != null && safePercent >= (index + 1) * (100f / segments)
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = if (active) palette.accent else palette.outline
                    alpha = if (active) 255 else 100
                }
                canvas.drawRoundRect(rect, radius, radius, paint)
            }
        }
    }

    fun renderWidgetSurface(palette: WidgetPalette, aspectRatio: Float): Bitmap = cached(
        "surface:${palette.hashCode()}:${aspectRatio.toBits()}"
    ) {
        val width = 256
        val height = (width / aspectRatio.coerceAtLeast(1f)).toInt().coerceIn(64, 256)
        val radius = height * 0.12f
        Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).also { bitmap ->
            val canvas = Canvas(bitmap)
            val bounds = RectF(1f, 1f, width - 1f, height - 1f)
            canvas.drawRoundRect(bounds, radius, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.background
            })
            canvas.drawRoundRect(bounds, radius, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.outline
                style = Paint.Style.STROKE
                strokeWidth = 2f
            })
            val dots = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.secondary
                alpha = 30
            }
            for (x in 18..238 step 12) {
                for (y in 12 until height - 12 step 12) {
                    if ((x + y) % 3 == 0) canvas.drawCircle(x.toFloat(), y.toFloat(), 1.1f, dots)
                }
            }
        }
    }

    fun renderTileSurface(palette: WidgetPalette, wide: Boolean): Bitmap = cached(
        "tile:${palette.hashCode()}:$wide"
    ) {
        val width = 256
        val height = if (wide) 88 else 192
        val radius = height * 0.16f
        Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).also { bitmap ->
            val canvas = Canvas(bitmap)
            val bounds = RectF(1f, 1f, width - 1f, height - 1f)
            canvas.drawRoundRect(bounds, radius, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.surface
            })
            canvas.drawRoundRect(bounds, radius, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.outline
                style = Paint.Style.STROKE
                strokeWidth = 1.5f
            })
        }
    }

    fun renderPillBackground(palette: WidgetPalette, aspectRatio: Float): Bitmap = cached(
        "pill:${palette.hashCode()}:${aspectRatio.toBits()}"
    ) {
        val width = 256
        val height = (width / aspectRatio.coerceAtLeast(1f)).toInt().coerceIn(48, 192)
        val radius = height / 2f
        Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).also { bitmap ->
            val canvas = Canvas(bitmap)
            val bounds = RectF(1f, 1f, width - 1f, height - 1f)
            canvas.drawRoundRect(bounds, radius, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.accent
            })
            canvas.drawRoundRect(bounds, radius, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.outline
                style = Paint.Style.STROKE
                strokeWidth = 1.5f
            })
        }
    }

    internal fun cacheSizeBytes(): Int = cache.size()
    internal fun clearCache() = cache.evictAll()

    private inline fun cached(key: String, create: () -> Bitmap): Bitmap {
        cache.get(key)?.let { return it }
        val bitmap = create()
        if (bitmap.byteCount <= MAX_CACHE_BYTES) cache.put(key, bitmap)
        return bitmap
    }

    private fun safeDimension(value: Int): Int = value.coerceIn(10, MAX_DIMENSION_PX)
}
