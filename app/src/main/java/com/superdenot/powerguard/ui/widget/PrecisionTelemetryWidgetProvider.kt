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

/** Fixed 2×2 two-column split card. The upright tank represents battery percentage only. */
class PrecisionTelemetryWidgetProvider : InstrumentWidgetProvider() {
    override val configIntentUsesWidgetDataUri = true
    override val resizeBaseWidthDp = 104
    override val resizeBaseHeightDp = 110
    override fun createRemoteViews(context: Context, snapshot: StoredWidgetSnapshot): RemoteViews =
        createRemoteViews(context, snapshot, AppWidgetManager.INVALID_APPWIDGET_ID, WidgetConfig())
    override fun createRemoteViews(context: Context, snapshot: StoredWidgetSnapshot, appWidgetId: Int, config: WidgetConfig): RemoteViews {
        val effective = config.forProvider(javaClass.name)
        val t = snapshot.telemetry.normalizedForDisplay()
        val palette = WidgetStyleResolver.resolve(effective, snapshot.palette, t.temperatureCelsius).palette
        val charging = t.batteryChargeStatus == BatteryChargeStatus.CHARGING || (t.batteryChargeStatus == BatteryChargeStatus.FULL && t.isPowerConnected)
        val etaSelection = effective.orderedVisibleMetrics().firstOrNull { it == WidgetMetric.CHARGING_ETA || it == WidgetMetric.BATTERY_ETA }
        val etaCharging = etaSelection == WidgetMetric.CHARGING_ETA || (etaSelection == null && charging)
        val etaCompatible = if (etaCharging) charging else !charging
        val etaRaw = when { !etaCompatible -> WidgetTelemetryFormatter.PLACEHOLDER_DASH; etaCharging -> WidgetTelemetryFormatter.chargingEta(t); else -> WidgetTelemetryFormatter.batteryEta(t) }
        val etaValue = when {
            etaRaw == WidgetTelemetryFormatter.PLACEHOLDER_DASH || etaRaw == "Penuh" -> WidgetTelemetryFormatter.PLACEHOLDER_DASH
            etaRaw == "Menghitung…" -> if ((etaCharging && t.isChargingEtaTracking) || (!etaCharging && t.batteryPercent != null && t.designCapacityMah != null)) "Menghitung…" else "—"
            etaRaw in setOf("Nonaktif", "Mengisi daya") -> "—"
            etaRaw.startsWith("~") -> etaRaw.removeSuffix(" penuh") + if (etaCharging) " penuh" else " tersisa"
            else -> WidgetTelemetryFormatter.PLACEHOLDER_DASH
        }
        val tankW = 32
        val tankH = 64
        val percentSize = 21f
        val statusSize = 8.5f
        val detailSize = 8f
        val temperature = WidgetTelemetryFormatter.temperature(t.temperatureCelsius)
        val soh = t.sohPercent?.takeIf { it.isFinite() && it in 0f..100f }?.let { "SOH ${it.toInt()}%" } ?: "SOH --%"
        val density = context.resources.displayMetrics.density
        fun px(dp: Int) = (dp * density).toInt().coerceAtLeast(1)
        val time = if (snapshot.updatedAtMillis <= 0L) "--:--" else SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(snapshot.updatedAtMillis))
        val hasBatteryData = t.batteryPercent?.takeIf { it in 0..100 } != null || t.currentMa != null ||
            t.voltageMv?.takeIf { it > 0 } != null || t.powerWatt?.isFinite() == true ||
            t.temperatureCelsius?.isFinite() == true || t.sohPercent?.isFinite() == true
        return baseViews(context, R.layout.widget_precision_telemetry, snapshot, 104f / 110f, appWidgetId, effective).apply {
            setTextViewText(R.id.precision_header, "SPG BATERAI")
            setTextViewText(R.id.battery_empty_state, "Data baterai belum tersedia.\nBuka aplikasi untuk menyegarkan.")
            setTextColor(R.id.battery_empty_state, palette.secondary)
            setViewVisibility(R.id.battery_empty_state, if (hasBatteryData) View.GONE else View.VISIBLE)
            setViewVisibility(R.id.precision_content_row, if (hasBatteryData) View.VISIBLE else View.GONE)
            setTextViewText(R.id.battery_percent, WidgetTelemetryFormatter.batteryPercentText(t.batteryPercent))
            setTextViewText(R.id.battery_status_line, WidgetTelemetryFormatter.batteryChargeLabel(t))
            setTextViewText(R.id.battery_eta_line, etaValue)
            setTextViewText(R.id.metric_line_one, temperature)
            setTextViewText(R.id.metric_line_two, soh)
            setViewVisibility(R.id.metric_line_one, View.VISIBLE)
            setViewVisibility(R.id.metric_line_two, View.VISIBLE)
            setTextViewText(R.id.battery_updated_at, time)
            setImageViewBitmap(R.id.battery_tank, WidgetTankGaugeRenderer.render(px(tankW),px(tankH),t.batteryPercent?.toFloat(),resolveWidgetBatteryRingColor(t.temperatureCelsius,t.batteryChargeStatus,palette.accent),palette.instrumentGaugeOutline(),density,cornerRadiusDp=8f,strokeWidthDp=1.5f))
            setTextViewTextSize(R.id.battery_percent,TypedValue.COMPLEX_UNIT_DIP,percentSize)
            setTextViewTextSize(R.id.battery_status_line,TypedValue.COMPLEX_UNIT_DIP,statusSize)
            setTextViewTextSize(R.id.battery_eta_line,TypedValue.COMPLEX_UNIT_DIP,detailSize)
            setTextViewTextSize(R.id.metric_line_one,TypedValue.COMPLEX_UNIT_DIP,detailSize)
            setTextViewTextSize(R.id.metric_line_two,TypedValue.COMPLEX_UNIT_DIP,detailSize)
            setTextViewTextSize(R.id.widget_settings_button,TypedValue.COMPLEX_UNIT_DIP,16f)
            setViewVisibility(R.id.widget_settings_button,View.VISIBLE)
            setTextColor(R.id.precision_header,palette.foreground); setTextColor(R.id.widget_settings_button,palette.accent)
            setTextColor(R.id.battery_percent,palette.foreground); setTextColor(R.id.battery_status_line,palette.secondary)
            setTextColor(R.id.battery_eta_line,palette.secondary); setTextColor(R.id.metric_line_one,palette.foreground)
            setTextColor(R.id.metric_line_two,palette.foreground); setTextColor(R.id.battery_updated_at,palette.secondary)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                setViewLayoutWidth(R.id.battery_tank,tankW.toFloat(),TypedValue.COMPLEX_UNIT_DIP)
                setViewLayoutHeight(R.id.battery_tank,tankH.toFloat(),TypedValue.COMPLEX_UNIT_DIP)
                setViewLayoutWidth(R.id.battery_tank_container,32f,TypedValue.COMPLEX_UNIT_DIP)
                setViewLayoutHeight(R.id.battery_tank_container,tankH.toFloat(),TypedValue.COMPLEX_UNIT_DIP)
            }
        }
    }
    override fun applyResizeScale(views: RemoteViews, scale: WidgetResizeScale.Scale) = Unit
}