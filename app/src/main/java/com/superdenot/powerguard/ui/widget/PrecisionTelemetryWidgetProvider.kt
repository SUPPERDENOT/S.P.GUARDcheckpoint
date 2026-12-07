package com.superdenot.powerguard.ui.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.view.View
import android.widget.RemoteViews
import com.superdenot.powerguard.R
import com.superdenot.powerguard.domain.model.BatteryChargeStatus
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Tank Gauge Split Card. The upright tank represents battery percentage, never SOH. */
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
        val charging = telemetry.batteryChargeStatus == BatteryChargeStatus.CHARGING ||
            (telemetry.batteryChargeStatus == BatteryChargeStatus.FULL && telemetry.isPowerConnected)
        val etaRaw = if (charging) WidgetTelemetryFormatter.chargingEta(telemetry)
            else WidgetTelemetryFormatter.batteryEta(telemetry)
        val eta = when {
            etaRaw == "Menunggu data" && telemetry.isChargingEtaTracking -> "Menghitung..."
            etaRaw == "~..." && !charging && telemetry.batteryPercent != null && telemetry.designCapacityMah != null -> "Menghitung..."
            etaRaw in setOf("Menunggu data", "Belum tersedia", "Nonaktif", "~...") -> "--"
            else -> etaRaw
        }
        val etaLabel = if (charging) "Estimasi Penuh" else "Estimasi Pakai"
        val time = if (snapshot.updatedAtMillis <= 0L) "--:--"
            else SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(snapshot.updatedAtMillis))
        val widgetWidth = if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID)
            AppWidgetManager.getInstance(context).getAppWidgetOptions(appWidgetId)
                .getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, resizeBaseWidthDp)
        else resizeBaseWidthDp

        val density = context.resources.displayMetrics.density
        fun px(dp: Int) = (dp * density).toInt().coerceAtLeast(1)
        return baseViews(context, R.layout.widget_precision_telemetry, snapshot, 180f / 140f, appWidgetId, effective).apply {
            setTextViewText(R.id.battery_percent, WidgetTelemetryFormatter.batteryPercentText(telemetry.batteryPercent))
            setTextViewText(R.id.battery_status_line, WidgetTelemetryFormatter.batteryChargeLabel(telemetry))
            setTextViewText(R.id.battery_eta_line, if (eta == "--") "--" else "$etaLabel · $eta")
            setTextViewText(R.id.metric_line_one, metrics.getOrNull(0)?.let { WidgetTelemetryFormatter.companionMetricValue(it, telemetry) }.orEmpty())
            setTextViewText(R.id.metric_line_two, metrics.getOrNull(1)?.let { WidgetTelemetryFormatter.companionMetricValue(it, telemetry) }.orEmpty())
            setViewVisibility(R.id.metric_line_one, if (metrics.isNotEmpty()) View.VISIBLE else View.GONE)
            setViewVisibility(R.id.metric_line_two, if (metrics.size > 1) View.VISIBLE else View.GONE)
            setTextViewText(R.id.battery_updated_at, time)
            setImageViewBitmap(
                R.id.battery_tank,
                WidgetTankGaugeRenderer.render(px(34), px(64), telemetry.batteryPercent?.toFloat(),
                    resolveWidgetBatteryRingColor(telemetry.temperatureCelsius, telemetry.batteryChargeStatus, palette.accent),
                    palette.instrumentGaugeOutline(), density, cornerRadiusDp = 8f, strokeWidthDp = 1.5f)
            )
            setTextColor(R.id.battery_percent, palette.foreground)
            setTextColor(R.id.battery_status_line, palette.secondary)
            setTextColor(R.id.battery_eta_line, palette.secondary)
            setTextColor(R.id.metric_line_one, palette.foreground)
            setTextColor(R.id.metric_line_two, palette.foreground)
            setTextColor(R.id.battery_updated_at, palette.secondary)
            setViewVisibility(R.id.widget_settings_button, if (widgetWidth >= 280) View.VISIBLE else View.GONE)
            setTextColor(R.id.precision_header, palette.accent)
        }
    }

    override fun applyResizeScale(views: RemoteViews, scale: WidgetResizeScale.Scale) {
        WidgetResizeScale.applyTextScaleCapped(views, scale, 26f, 1.15f, R.id.battery_percent)
        val tankScale = scale.copy(
            horizontal = scale.horizontal.coerceAtLeast(1f),
            vertical = scale.vertical.coerceAtLeast(1f)
        )
        WidgetResizeScale.applyViewSizeScaleCapped(views, tankScale, 34, 64, 52, 96, R.id.battery_tank)
        WidgetResizeScale.applyTextScaleCapped(
            views, scale, 8f, 1.0f,
            R.id.battery_status_line, R.id.battery_eta_line, R.id.metric_line_one, R.id.metric_line_two, R.id.battery_updated_at
        )
    }
}