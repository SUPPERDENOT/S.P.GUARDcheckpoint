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

/** Configurable 2–4 metric matrix. Every configured slot is rendered without substitution. */
class TelemetryMatrixWidgetProvider : InstrumentWidgetProvider() {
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
        val metrics = effective.orderedVisibleMetrics().take(4)
        val telemetry = snapshot.telemetry
        val palette = WidgetStyleResolver.resolve(effective, snapshot.palette, telemetry.temperatureCelsius).palette
        val widthDp = if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) AppWidgetManager.getInstance(context).getAppWidgetOptions(appWidgetId)
            .getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, resizeBaseWidthDp) else resizeBaseWidthDp
        val compact = widthDp <= 230
        val layout = if (metrics.size == 2) R.layout.widget_telemetry_matrix_two else R.layout.widget_telemetry_matrix
        val charging = telemetry.batteryChargeStatus == BatteryChargeStatus.CHARGING ||
            (telemetry.batteryChargeStatus == BatteryChargeStatus.FULL && telemetry.isPowerConnected)
        return baseViews(context, layout, snapshot, 180f / 140f, appWidgetId, effective).apply {
            val slots = listOf(
                R.id.matrix_metric_1_label to R.id.matrix_metric_1_value,
                R.id.matrix_metric_2_label to R.id.matrix_metric_2_value,
                R.id.matrix_metric_3_label to R.id.matrix_metric_3_value,
                R.id.matrix_metric_4_label to R.id.matrix_metric_4_value
            )
            slots.forEachIndexed { index, ids ->
                val metric = metrics.getOrNull(index)
                val etaMetric = metric == WidgetMetric.CHARGING_ETA || metric == WidgetMetric.BATTERY_ETA
                val label = when {
                    metric == null -> ""
                    etaMetric && charging -> if (compact) "Est. Penuh" else "Estimasi Penuh"
                    etaMetric -> if (compact) "Est. Pakai" else "Estimasi Pakai"
                    else -> WidgetTelemetryFormatter.metricLabel(metric, compact)
                }
                val rawValue = when {
                    metric == null -> ""
                    etaMetric -> if (charging) WidgetTelemetryFormatter.chargingEta(telemetry) else WidgetTelemetryFormatter.batteryEta(telemetry)
                    else -> WidgetTelemetryFormatter.metricValue(metric, telemetry)
                }
                val value = when (rawValue) {
                    "Menunggu data", "Belum tersedia", "Nonaktif", "~..." -> {
                        if (etaMetric && ((charging && telemetry.isChargingEtaTracking) ||
                            (!charging && telemetry.batteryPercent != null && telemetry.designCapacityMah != null))) {
                            if (compact) "Menghitung" else "Menghitung..."
                        } else "--"
                    }
                    else -> rawValue
                }
                setTextViewText(ids.first, label)
                setTextViewText(ids.second, value)
                val visible = metric != null
                setViewVisibility(ids.first, if (visible) View.VISIBLE else View.GONE)
                setViewVisibility(ids.second, if (visible) View.VISIBLE else View.GONE)
                setTextColor(ids.first, palette.secondary)
                setTextColor(ids.second, palette.foreground)
            }
            setViewVisibility(R.id.matrix_selection_hint, if (metrics.size < 2) View.VISIBLE else View.GONE)
            setTextColor(R.id.matrix_header, palette.foreground)
            setTextColor(R.id.matrix_pulse_icon, palette.accent)
            setTextColor(R.id.matrix_selection_hint, palette.secondary)
            setTextViewText(
                R.id.matrix_updated_at,
                if (snapshot.updatedAtMillis <= 0L) "--:--"
                else SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(snapshot.updatedAtMillis))
            )
            setTextColor(R.id.matrix_updated_at, palette.secondary)
            setViewVisibility(R.id.widget_settings_button, if (widthDp >= 280) View.VISIBLE else View.GONE)
        }
    }

    override fun applyResizeScale(views: RemoteViews, scale: WidgetResizeScale.Scale) {
        WidgetResizeScale.applyTextScaleCapped(
            views, scale, 13f, 1.0f,
            R.id.matrix_metric_1_value, R.id.matrix_metric_2_value,
            R.id.matrix_metric_3_value, R.id.matrix_metric_4_value
        )
        WidgetResizeScale.applyTextScaleCapped(
            views, scale, 9f, 1.0f,
            R.id.matrix_metric_1_label, R.id.matrix_metric_2_label,
            R.id.matrix_metric_3_label, R.id.matrix_metric_4_label,
            R.id.matrix_updated_at
        )
    }
}