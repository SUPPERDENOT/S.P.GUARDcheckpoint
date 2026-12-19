package com.superdenot.powerguard.ui.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import com.superdenot.powerguard.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private data class MatrixMetricDisplay(val label: String, val value: String, val subtitle: String = "")

/** Passive 3×2–4×2 telemetry matrix with per-widget configuration. */
class TelemetryMatrixWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        WidgetTelemetryObserver.ensureStarted(context)
        val snapshot = WidgetSnapshotStore(context).readSnapshot()
        appWidgetIds.forEach { id -> appWidgetManager.updateAppWidget(id, createRemoteViews(context, snapshot, id)) }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int, newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        appWidgetManager.updateAppWidget(
            appWidgetId, createRemoteViews(context, WidgetSnapshotStore(context).readSnapshot(), appWidgetId)
        )
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        MatrixWidgetConfigStore(context).delete(appWidgetIds)
        WidgetTelemetryObserver.stopIfNoWidgets(context)
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        WidgetTelemetryObserver.stopIfNoWidgets(context)
    }

    internal fun createRemoteViews(context: Context, snapshot: StoredWidgetSnapshot, appWidgetId: Int): RemoteViews {
        val config = MatrixWidgetConfigStore(context).read(appWidgetId)
        val metrics = config.orderedMetrics()
        val palette = MatrixWidgetStyleResolver.resolve(config.theme, snapshot.palette)
        val options = AppWidgetManager.getInstance(context).getAppWidgetOptions(appWidgetId)
        val widthDp = options.getInt(
            AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH,
            options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 0)
        )
        val compact = widthDp in 1 until COMPACT_WIDTH_DP
        return RemoteViews(context.packageName, R.layout.widget_telemetry_matrix).apply {
            setImageViewBitmap(R.id.widget_surface, WidgetCanvasRenderer.renderWidgetSurface(palette, 180f / 110f))
            setTextViewText(R.id.matrix_header, "DIAGNOSTIK")
            setTextViewText(
                R.id.matrix_updated_at,
                if (snapshot.updatedAtMillis <= 0L) "--:--"
                else SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(snapshot.updatedAtMillis))
            )
            setTextViewTextSize(R.id.matrix_header, TypedValue.COMPLEX_UNIT_DIP, 11f)
            setTextViewTextSize(R.id.matrix_updated_at, TypedValue.COMPLEX_UNIT_DIP, 9f)
            setTextViewTextSize(R.id.widget_settings_button, TypedValue.COMPLEX_UNIT_DIP, 18f)
            setTextColor(R.id.matrix_header, palette.foreground)
            setTextColor(R.id.matrix_pulse_icon, palette.accent)
            setTextColor(R.id.matrix_updated_at, palette.secondary)
            setTextColor(R.id.widget_settings_button, palette.foreground)

            val settingsIntent = Intent(context, MatrixWidgetConfigActivity::class.java)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                .setData(Uri.parse("spg://matrix/config/$appWidgetId"))
            val settingsPendingIntent = PendingIntent.getActivity(
                context, appWidgetId, settingsIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            setContentDescription(R.id.widget_settings_button, "Pengaturan widget")
            setOnClickPendingIntent(R.id.widget_settings_button, settingsPendingIntent)

            val slots = listOf(
                R.id.matrix_metric_cell_1 to Triple(R.id.matrix_metric_1_label, R.id.matrix_metric_1_value, R.id.matrix_metric_1_subtitle),
                R.id.matrix_metric_cell_2 to Triple(R.id.matrix_metric_2_label, R.id.matrix_metric_2_value, R.id.matrix_metric_2_subtitle),
                R.id.matrix_metric_cell_3 to Triple(R.id.matrix_metric_3_label, R.id.matrix_metric_3_value, R.id.matrix_metric_3_subtitle),
                R.id.matrix_metric_cell_4 to Triple(R.id.matrix_metric_4_label, R.id.matrix_metric_4_value, R.id.matrix_metric_4_subtitle)
            )
            slots.forEachIndexed { index, slot ->
                val metric = metrics.getOrNull(index)
                setViewVisibility(slot.first, if (metric == null) View.GONE else View.VISIBLE)
                if (metric != null) {
                    val display = display(metric, snapshot.telemetry)
                    setTextViewText(slot.second.first, display.label)
                    setTextViewText(slot.second.second, display.value)
                    setTextViewText(slot.second.third, display.subtitle)
                    val showSubtitle = metrics.size == 2 && display.subtitle.isNotBlank()
                    setViewVisibility(slot.second.third, if (showSubtitle) View.VISIBLE else View.GONE)
                    setTextViewTextSize(slot.second.first, TypedValue.COMPLEX_UNIT_DIP, 9f)
                    setTextViewTextSize(
                        slot.second.second, TypedValue.COMPLEX_UNIT_DIP,
                        if (compact && display.value.trim().length >= 9) 9.5f else 13.5f
                    )
                    setTextViewTextSize(slot.second.third, TypedValue.COMPLEX_UNIT_DIP, 9f)
                    setTextColor(slot.second.first, palette.secondary)
                    setTextColor(slot.second.second, palette.foreground)
                    setTextColor(slot.second.third, palette.secondary)
                }
            }
            setViewVisibility(R.id.matrix_row_bottom, if (metrics.size > 2) View.VISIBLE else View.GONE)
        }
    }

    private fun display(metric: MatrixMetric, telemetry: WidgetTelemetrySnapshot): MatrixMetricDisplay =
        when (metric) {
            MatrixMetric.BATTERY_STATUS -> MatrixMetricDisplay(
                "Status Baterai",
                telemetry.batteryPercent?.takeIf { it in 0..100 }?.let { "$it%" } ?: "—",
                when {
                    !telemetry.isChargingStatusAvailable -> "Tidak tersedia"
                    telemetry.isCharging -> "Mengisi"
                    telemetry.isPowerConnected -> "Terhubung"
                    else -> "Tidak terhubung"
                }
            )
            MatrixMetric.CURRENT_MA -> MatrixMetricDisplay("Arus Baterai", WidgetTelemetryFormatter.current(telemetry.currentMa))
            MatrixMetric.POWER_W -> MatrixMetricDisplay("Daya", WidgetTelemetryFormatter.power(telemetry.powerWatt))
            MatrixMetric.TEMPERATURE_C -> MatrixMetricDisplay("Suhu", WidgetTelemetryFormatter.temperature(telemetry.temperatureCelsius))
            MatrixMetric.VOLTAGE_V -> MatrixMetricDisplay("Tegangan", WidgetTelemetryFormatter.voltage(telemetry.voltageMv))
            MatrixMetric.SOH_PERCENT -> MatrixMetricDisplay("SOH", WidgetTelemetryFormatter.sohValue(telemetry.sohPercent))
            MatrixMetric.DEEP_SLEEP_PERCENT -> MatrixMetricDisplay(
                "Deep Sleep",
                telemetry.sleepPercent?.takeIf { it.isFinite() && it in 0f..100f }?.let { "${it.roundToInt()}%" } ?: "—"
            )
            MatrixMetric.CHARGING_ETA -> MatrixMetricDisplay(
                "Estimasi Penuh",
                when {
                    !telemetry.isChargingStatusAvailable -> "Tidak tersedia"
                    !telemetry.isCharging -> "—"
                    telemetry.chargingEtaMinutes == null || telemetry.chargingEtaMinutes <= 0L -> "Menunggu data"
                    else -> formatEta(telemetry.chargingEtaMinutes)
                }
            )
            // The base snapshot has no validated discharge-ETA source; do not assume 5000 mAh.
            MatrixMetric.BATTERY_ETA -> MatrixMetricDisplay("Estimasi Pakai", "Tidak tersedia")
        }

    private fun formatEta(minutes: Long): String {
        val safe = minutes.coerceAtLeast(1L)
        val hours = safe / 60L
        val remainder = safe % 60L
        return if (hours > 0L) "~${hours}j ${remainder}m" else "~${safe}m"
    }

    companion object { private const val COMPACT_WIDTH_DP = 255 }
}
