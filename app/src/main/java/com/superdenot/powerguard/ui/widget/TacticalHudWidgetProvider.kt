package com.superdenot.powerguard.ui.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.widget.RemoteViews
import com.superdenot.powerguard.R

/** 4×1 Compact Status Strip: battery icon, dominant percentage, and two concise status rows. */
class TacticalHudWidgetProvider : InstrumentWidgetProvider() {
    override val resizeBaseWidthDp = 280
    override val resizeBaseHeightDp = 72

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
        val metrics = effective.orderedVisibleMetrics().filterNot { it == WidgetMetric.BATTERY_STATUS }.take(2)
        val gaugeColor = when {
            telemetry.batteryChargeStatus == com.superdenot.powerguard.domain.model.BatteryChargeStatus.CHARGING -> WidgetStyleResolver.ELECTRIC_CYAN
            (telemetry.temperatureCelsius ?: 0f) >= 40f -> WidgetStyleResolver.THERMAL_AMBER
            else -> palette.accent
        }
        return baseViews(context, R.layout.widget_tactical_hud, snapshot, 280f / 72f, appWidgetId, effective).apply {
            setImageViewResource(R.id.widget_inner_tile, R.drawable.bg_widget_inner_tile)
            applyBackgroundAlpha(this, effective, R.id.widget_inner_tile)
            setImageViewBitmap(
                R.id.hud_battery_tank,
                WidgetTankGaugeRenderer.render(32, 56, telemetry.batteryPercent?.toFloat(), gaugeColor, palette.outline)
            )
            setTextViewText(R.id.hud_battery_percent, telemetry.batteryPercent?.let { "$it%" } ?: "--%")
            setTextViewText(R.id.hud_battery_status, WidgetTelemetryFormatter.batteryChargeLabel(telemetry))
            setTextViewText(
                R.id.hud_metric_line,
                metrics.joinToString(" · ") { WidgetTelemetryFormatter.metricValue(it, telemetry) }
                    .ifBlank { "Pilih metrik" }
            )
            setTextColor(R.id.hud_battery_percent, palette.foreground)
            setTextColor(R.id.hud_battery_status, palette.secondary)
            setTextColor(R.id.hud_metric_line, palette.foreground)
        }
    }

    override fun applyResizeScale(views: RemoteViews, scale: WidgetResizeScale.Scale) {
        WidgetResizeScale.applyTextScale(views, scale, 29f, R.id.hud_battery_percent)
        WidgetResizeScale.applyTextScale(views, scale, 10f, R.id.hud_battery_status, R.id.hud_metric_line)
    }
}
