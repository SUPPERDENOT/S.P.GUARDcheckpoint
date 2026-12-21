package com.superdenot.powerguard.ui.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.os.Build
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

    override fun createRemoteViews(
        context: Context,
        snapshot: StoredWidgetSnapshot,
        appWidgetId: Int,
        config: WidgetConfig
    ): RemoteViews {
        val effective = config.forProvider(javaClass.name)
        val metrics = effective.orderedVisibleMetrics().take(4)
        val telemetry = snapshot.telemetry.normalizedForDisplay()
        val palette = WidgetStyleResolver.resolve(effective, snapshot.palette, telemetry.temperatureCelsius).palette
        val dimensions = WidgetEffectiveDimensions.forWidget(context, appWidgetId, 180, 110)
        val compact = dimensions.widthDp < 260
        val charging = telemetry.batteryChargeStatus == BatteryChargeStatus.CHARGING ||
            (telemetry.batteryChargeStatus == BatteryChargeStatus.FULL && telemetry.isPowerConnected)
        val discharging = telemetry.batteryChargeStatus == BatteryChargeStatus.DISCHARGING ||
            (telemetry.batteryChargeStatus == BatteryChargeStatus.FULL && !telemetry.isPowerConnected)
        val two = metrics.size == 2
        val layout = if (two) R.layout.widget_telemetry_matrix_two else R.layout.widget_telemetry_matrix
        val stampAt = snapshot.updatedAtMillis.takeIf { it > 0L } ?: System.currentTimeMillis()
        val stamp = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(stampAt))

        return baseViews(context, layout, snapshot, 180f / 110f, appWidgetId, effective).apply {
            setTextViewText(R.id.matrix_header, "DIAGNOSTIK")
            setTextViewTextSize(R.id.matrix_header, TypedValue.COMPLEX_UNIT_DIP, if (compact) 10.5f else 12f)
            setTextViewText(R.id.matrix_updated_at, stamp)
            setTextViewTextSize(R.id.matrix_updated_at, TypedValue.COMPLEX_UNIT_DIP, 9f)
            setTextColor(R.id.matrix_header, palette.foreground)
            setTextColor(R.id.matrix_pulse_icon, palette.accent)
            setTextColor(R.id.matrix_updated_at, palette.secondary)
            setTextColor(R.id.widget_settings_button, palette.accent)
            setTextViewTextSize(R.id.widget_settings_button, TypedValue.COMPLEX_UNIT_DIP, 17f)
            setViewVisibility(R.id.widget_settings_button, View.VISIBLE)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                setViewLayoutWidth(R.id.widget_settings_button, 36f, TypedValue.COMPLEX_UNIT_DIP)
                setViewLayoutHeight(R.id.widget_settings_button, 36f, TypedValue.COMPLEX_UNIT_DIP)
            }

            val slots = listOf(
                listOf(R.id.matrix_metric_cell_1, R.id.matrix_metric_1_label, R.id.matrix_metric_1_value, R.id.matrix_metric_1_subtitle),
                listOf(R.id.matrix_metric_cell_2, R.id.matrix_metric_2_label, R.id.matrix_metric_2_value, R.id.matrix_metric_2_subtitle),
                listOf(R.id.matrix_metric_cell_3, R.id.matrix_metric_3_label, R.id.matrix_metric_3_value, R.id.matrix_metric_3_subtitle),
                listOf(R.id.matrix_metric_cell_4, R.id.matrix_metric_4_label, R.id.matrix_metric_4_value, R.id.matrix_metric_4_subtitle)
            )

            slots.forEachIndexed { index, ids ->
                val (cellId, labelId, valueId, subtitleId) = ids
                val metric = metrics.getOrNull(index)
                if (!two || index < 2) {
                    setViewVisibility(cellId, if (metric == null) View.GONE else View.VISIBLE)
                }
                if (metric == null) {
                    setViewVisibility(labelId, View.GONE)
                    setViewVisibility(valueId, View.GONE)
                    setViewVisibility(subtitleId, View.GONE)
                    return@forEachIndexed
                }

                val chargingEta = metric == WidgetMetric.CHARGING_ETA
                val batteryEta = metric == WidgetMetric.BATTERY_ETA
                val isEta = chargingEta || batteryEta
                val etaActive = (chargingEta && charging) || (batteryEta && discharging)
                val raw = when {
                    !isEta -> WidgetTelemetryFormatter.metricValue(metric, telemetry)
                    !etaActive -> WidgetTelemetryFormatter.PLACEHOLDER_DASH
                    chargingEta -> WidgetTelemetryFormatter.chargingEta(telemetry)
                    else -> WidgetTelemetryFormatter.batteryEta(telemetry)
                }
                val calibrating = raw == "Menghitung…"
                val canCalculate = (chargingEta && telemetry.isChargingEtaTracking) ||
                    (batteryEta && discharging && telemetry.batteryPercent != null && telemetry.designCapacityMah != null)
                val valueText = when {
                    !isEta -> WidgetTelemetryFormatter.metricValue(metric, telemetry)
                    raw == WidgetTelemetryFormatter.PLACEHOLDER_DASH || raw in setOf("Penuh", "Nonaktif", "Mengisi daya") -> WidgetTelemetryFormatter.PLACEHOLDER_DASH
                    calibrating -> if (canCalculate) "Menghitung…" else WidgetTelemetryFormatter.PLACEHOLDER_DASH
                    raw.startsWith("~") -> raw.removeSuffix(" penuh")
                    else -> WidgetTelemetryFormatter.PLACEHOLDER_DASH
                }
                val subtitle = when {
                    !isEta || valueText == WidgetTelemetryFormatter.PLACEHOLDER_DASH -> ""
                    chargingEta -> "menuju penuh"
                    else -> "tersisa"
                }

                setTextViewText(labelId, WidgetTelemetryFormatter.metricLabel(metric, compact))
                setTextViewText(valueId, valueText)
                setTextViewText(subtitleId, subtitle)
                setViewVisibility(labelId, View.VISIBLE)
                setViewVisibility(valueId, View.VISIBLE)
                setViewVisibility(subtitleId, if (subtitle.isEmpty()) View.GONE else View.VISIBLE)
                setTextViewTextSize(labelId, TypedValue.COMPLEX_UNIT_DIP, if (compact) 8.5f else 10.5f)
                setTextViewTextSize(valueId, TypedValue.COMPLEX_UNIT_DIP, if (compact && !two) 10.5f else if (compact) 12f else 14f)
                setTextViewTextSize(subtitleId, TypedValue.COMPLEX_UNIT_DIP, if (compact) 8f else 9f)
                setTextColor(labelId, palette.secondary)
                setTextColor(valueId, palette.foreground)
                setTextColor(subtitleId, palette.secondary)
            }

            setViewVisibility(R.id.matrix_two_metric_rows, if (two) View.VISIBLE else View.GONE)
            setViewVisibility(R.id.matrix_grid_rows, if (two) View.GONE else View.VISIBLE)
            setViewVisibility(R.id.matrix_selection_hint, if (metrics.size < 2) View.VISIBLE else View.GONE)
            setTextColor(R.id.matrix_selection_hint, palette.secondary)
        }
    }

    override fun applyResizeScale(views: RemoteViews, scale: WidgetResizeScale.Scale) = Unit
}
