package com.superdenot.powerguard.ui.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.view.View
import android.widget.RemoteViews
import com.superdenot.powerguard.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** 2×2 / 3×2 Tank Gauge Split Card. The tank represents battery percentage, not SOH. */
class PrecisionTelemetryWidgetProvider : InstrumentWidgetProvider() {
    override val resizeBaseWidthDp = 180
    override val resizeBaseHeightDp = 140

    override fun createRemoteViews(context: Context, snapshot: StoredWidgetSnapshot): RemoteViews =
        createRemoteViews(context, snapshot, AppWidgetManager.INVALID_APPWIDGET_ID, WidgetConfig())

    override fun createRemoteViews(
        context: Context,
        snapshot: StoredWidgetSnapshot,
        appWidgetId: Int,
        config: WidgetConfig
    ): RemoteViews {
        val effective = config.forProvider(javaClass.name)
        val telemetry = snapshot.telemetry
        val palette = WidgetStyleResolver.resolve(effective, snapshot.palette, telemetry.temperatureCelsius).palette
        val metrics = effective.orderedVisibleMetrics()
            .filterNot { it == WidgetMetric.BATTERY_STATUS }
            .take(2)
        val gaugeColor = when {
            telemetry.batteryChargeStatus == com.superdenot.powerguard.domain.model.BatteryChargeStatus.CHARGING -> WidgetStyleResolver.ELECTRIC_CYAN
            (telemetry.temperatureCelsius ?: 0f) >= 40f -> WidgetStyleResolver.THERMAL_AMBER
            else -> palette.accent
        }
        val updated = if (snapshot.updatedAtMillis <= 0L) "Menunggu data"
        else "Diperbarui " + SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(snapshot.updatedAtMillis))

        return baseViews(context, R.layout.widget_precision_telemetry, snapshot, 180f / 140f, appWidgetId, effective).apply {
            setImageViewResource(R.id.widget_inner_tile, R.drawable.bg_widget_inner_tile)
            applyBackgroundAlpha(this, effective, R.id.widget_inner_tile)
            setTextViewText(R.id.battery_percent, telemetry.batteryPercent?.let { "$it%" } ?: "--%")
            setTextViewText(R.id.battery_status_line, WidgetTelemetryFormatter.batteryChargeLabel(telemetry))
            setTextViewText(R.id.metric_line_one, metrics.getOrNull(0)?.let { WidgetTelemetryFormatter.metricValue(it, telemetry) } ?: "Pilih metrik")
            setTextViewText(R.id.metric_line_two, metrics.getOrNull(1)?.let { WidgetTelemetryFormatter.metricValue(it, telemetry) }.orEmpty())
            setViewVisibility(R.id.metric_line_two, if (metrics.size > 1) View.VISIBLE else View.GONE)
            setTextViewText(R.id.battery_updated_at, updated)
            setImageViewBitmap(
                R.id.battery_tank,
                WidgetTankGaugeRenderer.render(52, 112, telemetry.batteryPercent?.toFloat(), gaugeColor, palette.outline)
            )
            setTextColor(R.id.battery_percent, palette.foreground)
            setTextColor(R.id.battery_status_line, palette.secondary)
            setTextColor(R.id.metric_line_one, palette.foreground)
            setTextColor(R.id.metric_line_two, palette.foreground)
            setTextColor(R.id.battery_updated_at, palette.secondary)
            setTextColor(R.id.precision_header, palette.secondary)
        }
    }

    override fun applyResizeScale(views: RemoteViews, scale: WidgetResizeScale.Scale) {
        WidgetResizeScale.applyTextScale(views, scale, 32f, R.id.battery_percent)
        WidgetResizeScale.applyTextScale(
            views, scale, 10f,
            R.id.battery_status_line, R.id.metric_line_one, R.id.metric_line_two, R.id.battery_updated_at
        )
    }
}
