package com.superdenot.powerguard.ui.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.view.View
import android.widget.RemoteViews
import com.superdenot.powerguard.R

/** 2×2 / 3×2 Tank Gauge Split Card. */
class PrecisionTelemetryWidgetProvider : InstrumentWidgetProvider() {
    override val resizeBaseWidthDp = 180
    override val resizeBaseHeightDp = 140
    override fun createRemoteViews(context: Context, snapshot: StoredWidgetSnapshot): RemoteViews =
        createRemoteViews(context, snapshot, AppWidgetManager.INVALID_APPWIDGET_ID, WidgetConfig())
    override fun createRemoteViews(context: Context, snapshot: StoredWidgetSnapshot, appWidgetId: Int, config: WidgetConfig): RemoteViews {
        val telemetry = snapshot.telemetry
        val palette = WidgetStyleResolver.resolve(config, snapshot.palette, telemetry.temperatureCelsius).palette
        val metrics = config.orderedVisibleMetrics().filterNot { it == WidgetMetric.SOH_PERCENT || it == WidgetMetric.BATTERY_STATUS }
        val sparkMetric = config.primarySparklineMetric
        val spark = WidgetStyleResolver.sparklineSamples(sparkMetric, telemetry).ifEmpty {
            if (sparkMetric == WidgetMetric.CURRENT_MA) telemetry.currentSparklineMa else emptyList()
        }
        val showBatteryStatus = WidgetMetric.BATTERY_STATUS in config.visibleMetrics
        return baseViews(context, R.layout.widget_precision_telemetry, snapshot, 180f / 140f, appWidgetId, config).apply {
            setImageViewResource(R.id.widget_inner_tile, R.drawable.bg_widget_inner_tile)
            applyBackgroundAlpha(this, config, R.id.widget_inner_tile)
            setViewVisibility(R.id.soh_panel, View.VISIBLE)
            setImageViewBitmap(R.id.soh_arc, WidgetTankGaugeRenderer.render(72, 72, telemetry.sohPercent, palette.accent, palette.outline))
            setTextViewText(R.id.soh_value, WidgetTelemetryFormatter.sohValue(telemetry.sohPercent))
            setTextViewText(R.id.soh_label, "SOH")
            setTextViewText(R.id.current_value, metrics.firstOrNull()?.let { WidgetTelemetryFormatter.metricValue(it, telemetry) } ?: "—")
            setViewVisibility(R.id.current_value, if (metrics.isNotEmpty()) View.VISIBLE else View.GONE)
            setTextViewText(R.id.power_temperature, metrics.drop(1).take(2).joinToString(" · ") { WidgetTelemetryFormatter.metricValue(it, telemetry) })
            setViewVisibility(R.id.power_temperature, if (metrics.size > 1) View.VISIBLE else View.GONE)
            setTextViewText(R.id.sparkline_metric_label, sparkMetric.label)
            setTextColor(R.id.sparkline_metric_label, palette.accent)
            setTextViewText(R.id.battery_status_line, if (showBatteryStatus) "Status Baterai · ${WidgetTelemetryFormatter.batteryStatus(telemetry)}" else "")
            setTextColor(R.id.battery_status_line, palette.secondary)
            setViewVisibility(R.id.battery_status_line, if (showBatteryStatus) View.VISIBLE else View.GONE)
            setImageViewBitmap(R.id.sparkline_texture, WidgetSparklineTextureRenderer.render(220, 44, palette.accent))
            setImageViewBitmap(R.id.current_sparkline, WidgetCanvasRenderer.renderCurrentSparkline(spark, 220, 44, palette))
            bindTextColors(this, palette, R.id.soh_value, R.id.soh_label, R.id.current_value, R.id.power_temperature)
        }
    }
    override fun applyResizeScale(views: RemoteViews, scale: WidgetResizeScale.Scale) {
        WidgetResizeScale.applyTextScale(views, scale, 15f, R.id.soh_value, R.id.current_value)
        WidgetResizeScale.applyTextScale(views, scale, 10f, R.id.power_temperature, R.id.battery_status_line)
    }
}
