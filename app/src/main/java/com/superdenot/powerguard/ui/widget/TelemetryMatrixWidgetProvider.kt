package com.superdenot.powerguard.ui.widget

import android.appwidget.AppWidgetManager
import android.os.Build
import android.os.Bundle
import android.content.Context
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import com.superdenot.powerguard.R
import com.superdenot.powerguard.domain.model.BatteryChargeStatus
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Horizontal-only 3×2–4×2 matrix preserving every configured metric slot. */
class TelemetryMatrixWidgetProvider : InstrumentWidgetProvider() {
    override val configIntentUsesWidgetDataUri = true
    override val resizeBaseWidthDp = 180
    override val resizeBaseHeightDp = 110
    override fun createRemoteViews(context: Context, snapshot: StoredWidgetSnapshot): RemoteViews =
        createRemoteViews(context, snapshot, AppWidgetManager.INVALID_APPWIDGET_ID, WidgetConfig())
    override fun createRemoteViews(context: Context, snapshot: StoredWidgetSnapshot, appWidgetId: Int, config: WidgetConfig): RemoteViews {
        val effective = config.forProvider(javaClass.name)
        val metrics = effective.orderedVisibleMetrics().take(4)
        val t = snapshot.telemetry
        val palette = WidgetStyleResolver.resolve(effective, snapshot.palette, t.temperatureCelsius).palette
        val options = if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            AppWidgetManager.getInstance(context).getAppWidgetOptions(appWidgetId)
        } else Bundle.EMPTY
        val minWidth = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0)
        val maxWidth = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 0)
        val activeWidth = if (minWidth > 0) minWidth else maxWidth
        val compact = activeWidth < 220
        val charging = t.batteryChargeStatus == BatteryChargeStatus.CHARGING || (t.batteryChargeStatus == BatteryChargeStatus.FULL && t.isPowerConnected)
        val two = metrics.size == 2
        val layout = if (two) R.layout.widget_telemetry_matrix_two else R.layout.widget_telemetry_matrix
        val stampAt = snapshot.updatedAtMillis.takeIf { it > 0L } ?: System.currentTimeMillis()
        val stamp = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(stampAt))
        return baseViews(context, layout, snapshot, 180f / 110f, appWidgetId, effective).apply {
            setTextViewText(R.id.matrix_header, "DIAGNOSTIK")
            setTextViewTextSize(R.id.matrix_header, TypedValue.COMPLEX_UNIT_DIP, if (compact) 11f else 12f)
            setTextViewText(R.id.matrix_updated_at, stamp)
            setTextViewTextSize(R.id.matrix_updated_at, TypedValue.COMPLEX_UNIT_DIP, 9.5f)
            setTextViewTextSize(R.id.widget_settings_button, TypedValue.COMPLEX_UNIT_DIP, 18f)
            setViewVisibility(R.id.widget_settings_button, View.VISIBLE)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                setViewLayoutWidth(R.id.widget_settings_button, 36f, TypedValue.COMPLEX_UNIT_DIP)
                setViewLayoutHeight(R.id.widget_settings_button, 36f, TypedValue.COMPLEX_UNIT_DIP)
                setViewLayoutMargin(R.id.widget_settings_button, RemoteViews.MARGIN_END, 0f, TypedValue.COMPLEX_UNIT_DIP)
            }
            setTextColor(R.id.matrix_header, palette.foreground); setTextColor(R.id.matrix_pulse_icon, palette.accent)
            setTextColor(R.id.matrix_updated_at, palette.secondary); setTextColor(R.id.widget_settings_button, palette.accent)
            val slots = listOf(
                Triple(R.id.matrix_metric_cell_1, R.id.matrix_metric_1_label, R.id.matrix_metric_1_value),
                Triple(R.id.matrix_metric_cell_2, R.id.matrix_metric_2_label, R.id.matrix_metric_2_value),
                Triple(R.id.matrix_metric_cell_3, R.id.matrix_metric_3_label, R.id.matrix_metric_3_value),
                Triple(R.id.matrix_metric_cell_4, R.id.matrix_metric_4_label, R.id.matrix_metric_4_value)
            )
            slots.forEachIndexed { index, ids ->
                val (cellId, labelId, valueId) = ids
                if (index < (if (two) 2 else 4)) {
                    setViewVisibility(cellId, if (metrics.getOrNull(index) != null) View.VISIBLE else View.GONE)
                }
                val metric = metrics.getOrNull(index)
                val fullEta = metric == WidgetMetric.CHARGING_ETA
                val useEta = metric == WidgetMetric.BATTERY_ETA
                val eta = fullEta || useEta
                val label = when { metric == null -> ""; fullEta -> if (compact) "Est. Penuh" else "Estimasi Penuh"; useEta -> if (compact) "Est. Pakai" else "Estimasi Pakai"; else -> WidgetTelemetryFormatter.metricLabel(metric, compact) }
                val raw = when { metric == null -> ""; fullEta && !charging -> "--"; useEta && charging -> "--"; fullEta -> WidgetTelemetryFormatter.chargingEta(t); useEta -> WidgetTelemetryFormatter.batteryEta(t); else -> WidgetTelemetryFormatter.metricValue(metric, t) }
                val calibrating = raw in setOf("Menunggu data","Belum tersedia","~...")
                val etaDuration = raw.removeSuffix(" penuh")
                val valueText = when {
                    raw == "--" -> "--"
                    calibrating && ((fullEta && charging && t.isChargingEtaTracking) || (useEta && !charging && t.batteryPercent != null && t.designCapacityMah != null)) -> "Menghitung"
                    calibrating || raw in setOf("Nonaktif","Mengisi daya") -> "--"
                    metric == WidgetMetric.BATTERY_STATUS -> "${t.batteryPercent?.takeIf { it in 0..100 }?.let { "$it%" } ?: "--%"}\n${WidgetTelemetryFormatter.batteryChargeLabel(t)}"
                    eta && raw.startsWith("~") -> "$etaDuration\n${if (fullEta) "hingga penuh" else "hingga 0%"}"
                    else -> raw
                }
                setTextViewText(labelId,label); setTextViewText(valueId,valueText)
                setViewVisibility(labelId,if(metric == null) View.GONE else View.VISIBLE); setViewVisibility(valueId,if(metric == null) View.GONE else View.VISIBLE)
                setTextViewTextSize(labelId,TypedValue.COMPLEX_UNIT_DIP,if(compact) 9f else 9.5f)
                setTextViewTextSize(valueId,TypedValue.COMPLEX_UNIT_DIP,if(compact) 14f else 16f)
                setTextColor(labelId,palette.secondary); setTextColor(valueId,palette.foreground)
            }
            setViewVisibility(R.id.matrix_two_metric_rows,if(two) View.VISIBLE else View.GONE)
            setViewVisibility(R.id.matrix_grid_rows,if(two) View.GONE else View.VISIBLE)
            setViewVisibility(R.id.matrix_selection_hint,if(metrics.size < 2) View.VISIBLE else View.GONE)
            setTextColor(R.id.matrix_selection_hint,palette.secondary)
        }
    }
    override fun applyResizeScale(views: RemoteViews, scale: WidgetResizeScale.Scale) = Unit
}