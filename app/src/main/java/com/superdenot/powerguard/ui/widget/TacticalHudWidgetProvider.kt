package com.superdenot.powerguard.ui.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.view.View
import android.widget.RemoteViews
import com.superdenot.powerguard.R

/** 4×1 Compact Status Strip. The whole instrument is the configured card tap target. */
class TacticalHudWidgetProvider : InstrumentWidgetProvider() {
    override val resizeBaseWidthDp = 280
    override val resizeBaseHeightDp = 72
    override fun createRemoteViews(context: Context, snapshot: StoredWidgetSnapshot): RemoteViews =
        createRemoteViews(context, snapshot, AppWidgetManager.INVALID_APPWIDGET_ID, WidgetConfig())
    override fun createRemoteViews(context: Context, snapshot: StoredWidgetSnapshot, appWidgetId: Int, config: WidgetConfig): RemoteViews {
        val telemetry = snapshot.telemetry
        val palette = WidgetStyleResolver.resolve(config, snapshot.palette, telemetry.temperatureCelsius).palette
        val metrics = config.orderedVisibleMetrics()
        val lineOne = metrics.take(3).joinToString(" · ") { WidgetTelemetryFormatter.metricValue(it, telemetry) }
        val lineTwo = metrics.drop(3).take(2).joinToString(" · ") { WidgetTelemetryFormatter.metricValue(it, telemetry) }
        return baseViews(context, R.layout.widget_tactical_hud, snapshot, 280f / 72f, appWidgetId, config).apply {
            setImageViewResource(R.id.widget_inner_tile, R.drawable.bg_widget_inner_tile)
            applyBackgroundAlpha(this, config, R.id.widget_inner_tile)
            setTextViewText(R.id.telemetry_line_one, lineOne.ifBlank { "Menunggu metrik aktif" })
            setTextViewText(R.id.telemetry_line_two, lineTwo)
            setTextColor(R.id.telemetry_line_one, palette.foreground)
            setTextColor(R.id.telemetry_line_two, palette.secondary)
            setViewVisibility(R.id.telemetry_line_two, if (lineTwo.isBlank()) View.GONE else View.VISIBLE)
        }
    }
    override fun applyResizeScale(views: RemoteViews, scale: WidgetResizeScale.Scale) {
        WidgetResizeScale.applyTextScale(views, scale, 10f, R.id.telemetry_line_one, R.id.telemetry_line_two)
    }
}
