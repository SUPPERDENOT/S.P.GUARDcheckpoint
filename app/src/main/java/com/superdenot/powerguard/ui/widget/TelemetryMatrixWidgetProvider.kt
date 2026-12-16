package com.superdenot.powerguard.ui.widget

import android.appwidget.AppWidgetManager
import android.os.Build
import android.os.Bundle
import android.content.Context
import android.graphics.Paint
import android.graphics.Typeface
import android.text.TextPaint
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import com.superdenot.powerguard.R
import com.superdenot.powerguard.domain.model.BatteryChargeStatus
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class MatrixSlot(val cellId: Int, val labelId: Int, val valueId: Int, val subtitleId: Int)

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
        val two = metrics.size == 2
        val compact = if (two) activeWidth in 1 until 220 else activeWidth in 1 until 255
        val charging = t.batteryChargeStatus == BatteryChargeStatus.CHARGING || (t.batteryChargeStatus == BatteryChargeStatus.FULL && t.isPowerConnected)
        val layout = if (two) R.layout.widget_telemetry_matrix_two else R.layout.widget_telemetry_matrix
        val stampAt = snapshot.updatedAtMillis.takeIf { it > 0L } ?: System.currentTimeMillis()
        val stamp = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(stampAt))
        val density = context.resources.displayMetrics.density
        // Compact 3×2 cell text width: (widget width − 10dp card insets × 2 − 6dp column gap) / 2,
        // then subtract the 4dp inner cell padding on both sides.
        val compactCellTextWidthPx = if (!two && compact) {
            (((activeWidth - 20 - 6) / 2f) - 8f).coerceAtLeast(1f) * density
        } else Float.POSITIVE_INFINITY
        fun px(dp: Int) = (dp * density).toInt().coerceAtLeast(1)
        val views = baseViews(context, layout, snapshot, 180f / 110f, appWidgetId, effective).apply {
            if (!two) {
                val cardPadding = px(if (compact) 10 else 8)
                setViewPadding(R.id.matrix_content, cardPadding, 0, cardPadding, 0)
                setViewPadding(R.id.matrix_header_row, px(if (compact) 10 else 12), px(8), px(if (compact) 10 else 8), 0)
                val cellPadding = px(if (compact) 4 else 8)
                listOf(R.id.matrix_metric_cell_1, R.id.matrix_metric_cell_2, R.id.matrix_metric_cell_3, R.id.matrix_metric_cell_4)
                    .forEach { setViewPadding(it, cellPadding, 0, cellPadding, 0) }
            }
            setTextViewText(R.id.matrix_header, "DIAGNOSTIK")
            setTextViewTextSize(R.id.matrix_header, TypedValue.COMPLEX_UNIT_DIP, if (compact) 11f else 12f)
            setTextViewText(R.id.matrix_updated_at, if (effective.cardTapAction == WidgetCardTapAction.REFRESH_WIDGET) {
                WidgetManualRefreshFeedback.displayText(context, appWidgetId, stamp)
            } else stamp)
            setTextViewTextSize(R.id.matrix_updated_at, TypedValue.COMPLEX_UNIT_DIP, 9.5f)
            setTextViewTextSize(R.id.widget_settings_button, TypedValue.COMPLEX_UNIT_DIP, 18f)
            setViewVisibility(R.id.widget_settings_button, View.VISIBLE)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                setViewLayoutWidth(R.id.widget_settings_button, 36f, TypedValue.COMPLEX_UNIT_DIP)
                setViewLayoutHeight(R.id.widget_settings_button, 36f, TypedValue.COMPLEX_UNIT_DIP)
                setViewLayoutMargin(R.id.widget_settings_button, RemoteViews.MARGIN_END, 0f, TypedValue.COMPLEX_UNIT_DIP)
            }
            val refreshScanning = effective.cardTapAction == WidgetCardTapAction.REFRESH_WIDGET &&
                WidgetManualRefreshFeedback.phase(context, appWidgetId) == RefreshPhase.SCANNING
            setTextColor(R.id.matrix_header, if (refreshScanning) palette.accent else palette.foreground)
            setTextColor(R.id.matrix_pulse_icon, palette.accent)
            setTextColor(R.id.matrix_updated_at, if (refreshScanning) palette.accent else palette.secondary)
            setTextColor(R.id.widget_settings_button, palette.accent)
            val slots = listOf(
                MatrixSlot(R.id.matrix_metric_cell_1, R.id.matrix_metric_1_label, R.id.matrix_metric_1_value, R.id.matrix_metric_1_subtitle),
                MatrixSlot(R.id.matrix_metric_cell_2, R.id.matrix_metric_2_label, R.id.matrix_metric_2_value, R.id.matrix_metric_2_subtitle),
                MatrixSlot(R.id.matrix_metric_cell_3, R.id.matrix_metric_3_label, R.id.matrix_metric_3_value, R.id.matrix_metric_3_subtitle),
                MatrixSlot(R.id.matrix_metric_cell_4, R.id.matrix_metric_4_label, R.id.matrix_metric_4_value, R.id.matrix_metric_4_subtitle)
            )
            slots.forEachIndexed { index, slot ->
                if (index < (if (two) 2 else 4)) {
                    setViewVisibility(slot.cellId, if (metrics.getOrNull(index) != null) View.VISIBLE else View.GONE)
                }
                val metric = metrics.getOrNull(index)
                val fullEta = metric == WidgetMetric.CHARGING_ETA
                val useEta = metric == WidgetMetric.BATTERY_ETA
                val eta = fullEta || useEta
                val label = when {
                    metric == null -> ""
                    metric == WidgetMetric.BATTERY_STATUS -> "Status Baterai"
                    metric == WidgetMetric.DEEP_SLEEP_PERCENT -> "Deep Sleep %"
                    fullEta -> WidgetTelemetryFormatter.metricLabel(requireNotNull(metric), compact)
                    useEta -> WidgetTelemetryFormatter.metricLabel(requireNotNull(metric), compact)
                    else -> WidgetTelemetryFormatter.metricLabel(metric, compact)
                }
                val raw = when {
                    metric == null -> ""
                    fullEta && !charging -> "--"
                    useEta && charging -> "--"
                    fullEta -> WidgetTelemetryFormatter.chargingEta(t)
                    useEta -> WidgetTelemetryFormatter.batteryEta(t)
                    else -> WidgetTelemetryFormatter.metricValue(metric, t).let { value ->
                        if (metric == WidgetMetric.DEEP_SLEEP_PERCENT) value.removePrefix("Sleep ").trim() else value
                    }
                }
                val calibrating = raw in setOf("Menunggu data", "Belum tersedia", "~...")
                val etaDuration = raw.removeSuffix(" penuh")
                val statusPercent = t.batteryPercent?.takeIf { it in 0..100 }?.let { "$it%" } ?: "--%"
                val valueText = when {
                    metric == WidgetMetric.BATTERY_STATUS -> statusPercent
                    raw == "--" -> "--"
                    calibrating && ((fullEta && charging && t.isChargingEtaTracking) ||
                        (useEta && !charging && t.batteryPercent != null && t.designCapacityMah != null)) -> "Menghitung"
                    calibrating || raw in setOf("Nonaktif", "Mengisi daya") -> "--"
                    eta && raw.startsWith("~") -> etaDuration
                    else -> raw
                }
                val subtitleText = when {
                    metric == WidgetMetric.BATTERY_STATUS -> WidgetTelemetryFormatter.batteryChargeLabel(t)
                    eta && raw.startsWith("~") -> if (fullEta) "menuju penuh" else "tersisa"
                    else -> ""
                }
                setTextViewText(slot.labelId, label)
                setTextViewText(slot.valueId, if (two && metric == WidgetMetric.BATTERY_STATUS) {
                    "$statusPercent\n${WidgetTelemetryFormatter.batteryChargeLabel(t)}"
                } else if (two && eta && raw.startsWith("~")) {
                    "$etaDuration\n${if (fullEta) "hingga penuh" else "hingga 0%"}"
                } else valueText)
                setViewVisibility(slot.labelId, if (metric == null) View.GONE else View.VISIBLE)
                setViewVisibility(slot.valueId, if (metric == null) View.GONE else View.VISIBLE)
                if (!two) {
                    setTextViewText(slot.subtitleId, subtitleText)
                    setViewVisibility(slot.subtitleId, if (subtitleText.isBlank()) View.GONE else View.VISIBLE)
                    setTextViewTextSize(slot.subtitleId, TypedValue.COMPLEX_UNIT_DIP, 9.5f)
                    setInt(slot.subtitleId, "setMaxLines", 1)
                    setTextColor(slot.subtitleId, palette.secondary)
                }
                setTextViewTextSize(slot.labelId, TypedValue.COMPLEX_UNIT_DIP, if (!two && compact) 10.5f else 9f)
                val valueSize = when {
                    two && compact && valueText.trim().length >= 9 -> 9.5f
                    two && (metric == WidgetMetric.BATTERY_STATUS || metric == WidgetMetric.DEEP_SLEEP_PERCENT) ->
                        if (compact) 14f else 16f
                    two -> if (compact) 13.5f else 15.5f
                    !two && compact && valueText.trim().length >= 9 -> {
                        val maxLongValueSize = 12.5f
                        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                            typeface = Typeface.DEFAULT_BOLD
                            textSize = maxLongValueSize * density
                        }
                        val measuredWidthPx = paint.measureText(valueText.trim())
                        val fittedSize = if (measuredWidthPx > 0f) {
                            (maxLongValueSize * compactCellTextWidthPx / measuredWidthPx)
                                .coerceIn(9.5f, maxLongValueSize)
                        } else maxLongValueSize
                        (kotlin.math.floor(fittedSize * 2f) / 2f).coerceIn(9.5f, maxLongValueSize)
                    }
                    metric == WidgetMetric.BATTERY_STATUS || metric == WidgetMetric.DEEP_SLEEP_PERCENT ->
                        if (compact) 14.5f else 16f
                    else -> if (compact) 13.5f else 15.5f
                }
                setTextViewTextSize(slot.valueId, TypedValue.COMPLEX_UNIT_DIP, valueSize)
                setInt(slot.labelId, "setMaxLines", 1)
                setInt(slot.valueId, "setMaxLines", if (two) 2 else 1)
                setTextColor(slot.labelId, palette.secondary)
                setTextColor(slot.valueId, if (refreshScanning) palette.accent else palette.foreground)
            }
            setViewVisibility(R.id.matrix_two_metric_rows,if(two) View.VISIBLE else View.GONE)
            setViewVisibility(R.id.matrix_grid_rows,if(two) View.GONE else View.VISIBLE)
            setViewVisibility(R.id.matrix_selection_hint,if(metrics.size < 2) View.VISIBLE else View.GONE)
            setTextColor(R.id.matrix_selection_hint,palette.secondary)
        }
        // The two-metric layout is a preserved locked resource. Add the same native
        // ProgressBar as a RemoteViews child only during the active refresh window.
        if (two && effective.cardTapAction == WidgetCardTapAction.REFRESH_WIDGET &&
            WidgetManualRefreshFeedback.phase(context, appWidgetId) == RefreshPhase.SCANNING) {
            val progressOverlay = RemoteViews(context.packageName, R.layout.widget_refresh_progress_overlay).apply {
                val progress = WidgetManualRefreshProgress.progressPercent(appWidgetId)
                setProgressBar(R.id.widget_refresh_progress, 100, progress, false)
                setProgressBar(R.id.widget_refresh_progress_light, 100, progress, false)
                setViewVisibility(
                    R.id.widget_refresh_progress,
                    if (palette.isDark) View.VISIBLE else View.GONE
                )
                setViewVisibility(
                    R.id.widget_refresh_progress_light,
                    if (palette.isDark) View.GONE else View.VISIBLE
                )
            }
            views.addView(R.id.widget_root, progressOverlay)
        }
        return views
    }
    override fun applyResizeScale(views: RemoteViews, scale: WidgetResizeScale.Scale) = Unit
}