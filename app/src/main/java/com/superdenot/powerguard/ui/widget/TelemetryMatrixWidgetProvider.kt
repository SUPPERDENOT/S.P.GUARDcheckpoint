package com.superdenot.powerguard.ui.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.view.View
import android.widget.RemoteViews
import com.superdenot.powerguard.R

/** 2×2 custom-metric matrix. Values come only from the persisted telemetry snapshot. */
class TelemetryMatrixWidgetProvider : InstrumentWidgetProvider() {
    override val resizeBaseWidthDp = 180
    override val resizeBaseHeightDp = 140
    override fun createRemoteViews(context: Context, snapshot: StoredWidgetSnapshot): RemoteViews =
        createRemoteViews(context, snapshot, AppWidgetManager.INVALID_APPWIDGET_ID, WidgetConfig())

    override fun createRemoteViews(context: Context, snapshot: StoredWidgetSnapshot, appWidgetId: Int, config: WidgetConfig): RemoteViews {
        val selected = config.orderedVisibleMetrics().filterNot { it == WidgetMetric.SOH_PERCENT || it == WidgetMetric.DEEP_SLEEP_PERCENT }
        val fallback = listOf(WidgetMetric.CURRENT_MA, WidgetMetric.POWER_W, WidgetMetric.TEMPERATURE_C, WidgetMetric.VOLTAGE_V)
        val metrics = (selected + fallback.filterNot { it in selected }).take(4)
        val palette = WidgetStyleResolver.resolve(config, snapshot.palette, snapshot.telemetry.temperatureCelsius).palette
        val values = metrics.map { it.label to WidgetTelemetryFormatter.metricValue(it, snapshot.telemetry) }
        return baseViews(context, R.layout.widget_telemetry_matrix, snapshot, 180f / 140f, appWidgetId, config).apply {
            setImageViewResource(R.id.widget_matrix_inner_tile, R.drawable.bg_widget_inner_tile)
            applyBackgroundAlpha(this, config, R.id.widget_matrix_inner_tile)
            val ids = listOf(
                R.id.matrix_metric_1_label to R.id.matrix_metric_1_value,
                R.id.matrix_metric_2_label to R.id.matrix_metric_2_value,
                R.id.matrix_metric_3_label to R.id.matrix_metric_3_value,
                R.id.matrix_metric_4_label to R.id.matrix_metric_4_value
            )
            ids.forEachIndexed { index, pair ->
                val item = values.getOrNull(index)
                setTextViewText(pair.first, item?.first.orEmpty())
                setTextViewText(pair.second, item?.second.orEmpty())
                setViewVisibility(pair.first, if (item == null) View.INVISIBLE else View.VISIBLE)
                setViewVisibility(pair.second, if (item == null) View.INVISIBLE else View.VISIBLE)
                setTextColor(pair.first, palette.secondary)
                setTextColor(pair.second, palette.foreground)
            }
            setTextViewText(R.id.matrix_updated_at, if (snapshot.updatedAtMillis <= 0L) "Menunggu data" else "Diperbarui " + java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()).format(java.util.Date(snapshot.updatedAtMillis)))
            setTextColor(R.id.matrix_updated_at, palette.secondary)
        }
    }

    override fun applyResizeScale(views: RemoteViews, scale: WidgetResizeScale.Scale) {
        WidgetResizeScale.applyTextScale(views, scale, 14f, R.id.matrix_metric_1_value, R.id.matrix_metric_2_value, R.id.matrix_metric_3_value, R.id.matrix_metric_4_value)
        WidgetResizeScale.applyTextScale(views, scale, 9f, R.id.matrix_metric_1_label, R.id.matrix_metric_2_label, R.id.matrix_metric_3_label, R.id.matrix_metric_4_label, R.id.matrix_updated_at)
    }
}
