package com.superdenot.powerguard.ui.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.view.View
import android.widget.RemoteViews
import com.superdenot.powerguard.R

/** 2×2 custom-metric matrix. Renders only the metrics explicitly selected for this widget. */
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
        val palette = WidgetStyleResolver.resolve(effective, snapshot.palette, snapshot.telemetry.temperatureCelsius).palette
        val widthDp = if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) AppWidgetManager.getInstance(context).getAppWidgetOptions(appWidgetId)
            .getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, resizeBaseWidthDp) else resizeBaseWidthDp
        val compact = widthDp <= 230
        val layout = if (metrics.size == 2) R.layout.widget_telemetry_matrix_two else R.layout.widget_telemetry_matrix
        return baseViews(context, layout, snapshot, 180f / 140f, appWidgetId, effective).apply {
            val slots = listOf(
                R.id.matrix_metric_1_label to R.id.matrix_metric_1_value,
                R.id.matrix_metric_2_label to R.id.matrix_metric_2_value,
                R.id.matrix_metric_3_label to R.id.matrix_metric_3_value,
                R.id.matrix_metric_4_label to R.id.matrix_metric_4_value
            )
            slots.forEachIndexed { index, ids ->
                val metric = metrics.getOrNull(index)
                setTextViewText(ids.first, metric?.let { WidgetTelemetryFormatter.metricLabel(it, compact) }.orEmpty())
                val compactValue = if (compact && metric == WidgetMetric.BATTERY_STATUS) {
                    val status = when (snapshot.telemetry.batteryChargeStatus) {
                        com.superdenot.powerguard.domain.model.BatteryChargeStatus.CHARGING -> "CHG"
                        com.superdenot.powerguard.domain.model.BatteryChargeStatus.DISCHARGING -> "DSG"
                        com.superdenot.powerguard.domain.model.BatteryChargeStatus.FULL -> "FULL"
                        else -> "—"
                    }
                    "${WidgetTelemetryFormatter.batteryPercentText(snapshot.telemetry.batteryPercent)} $status"
                } else metric?.let { WidgetTelemetryFormatter.metricValue(it, snapshot.telemetry) }.orEmpty()
                setTextViewText(ids.second, compactValue)
                setViewVisibility(ids.first, if (metric == null) View.GONE else View.VISIBLE)
                setViewVisibility(ids.second, if (metric == null) View.GONE else View.VISIBLE)
                setTextColor(ids.first, palette.secondary)
                setTextColor(ids.second, palette.foreground)
            }
            setViewVisibility(R.id.matrix_selection_hint, if (metrics.size < 2) View.VISIBLE else View.GONE)
            setTextColor(R.id.matrix_header, palette.foreground)
            setTextColor(R.id.matrix_pulse_icon, palette.accent)
            setTextColor(R.id.matrix_selection_hint, palette.secondary)
            setTextViewText(
                R.id.matrix_updated_at,
                if (snapshot.updatedAtMillis <= 0L) "Menunggu data"
                else java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
                    .format(java.util.Date(snapshot.updatedAtMillis)).let { if (compact) it else "Diperbarui $it" }
            )
            setTextColor(R.id.matrix_updated_at, palette.secondary)
        }
    }

    override fun applyResizeScale(views: RemoteViews, scale: WidgetResizeScale.Scale) {
        WidgetResizeScale.applyTextScaleCapped(
            views, scale, 16f, 1.625f,
            R.id.matrix_metric_1_value, R.id.matrix_metric_2_value,
            R.id.matrix_metric_3_value, R.id.matrix_metric_4_value
        )
        WidgetResizeScale.applyTextScaleCapped(
            views, scale, 11f, 1.2f,
            R.id.matrix_metric_1_label, R.id.matrix_metric_2_label,
            R.id.matrix_metric_3_label, R.id.matrix_metric_4_label,
            R.id.matrix_updated_at
        )
    }
}
