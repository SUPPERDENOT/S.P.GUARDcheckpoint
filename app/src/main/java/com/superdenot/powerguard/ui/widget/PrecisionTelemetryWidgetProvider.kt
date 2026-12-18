package com.superdenot.powerguard.ui.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.os.Build
import android.os.Bundle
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
        val t = snapshot.telemetry
        val palette = WidgetStyleResolver.resolve(effective, snapshot.palette, t.temperatureCelsius).palette
        val charging = t.batteryChargeStatus == BatteryChargeStatus.CHARGING || (t.batteryChargeStatus == BatteryChargeStatus.FULL && t.isPowerConnected)
        val etaSelection = effective.orderedVisibleMetrics().firstOrNull { it == WidgetMetric.CHARGING_ETA || it == WidgetMetric.BATTERY_ETA }
        val etaCharging = etaSelection == WidgetMetric.CHARGING_ETA || (etaSelection == null && charging)
        val etaCompatible = if (etaCharging) charging else !charging
        val etaRaw = when { !etaCompatible -> "--"; etaCharging -> WidgetTelemetryFormatter.chargingEta(t); else -> WidgetTelemetryFormatter.batteryEta(t) }
        val etaValue = when {
            etaRaw == "--" || etaRaw == "Penuh" -> "--"
            etaRaw in setOf("Menunggu data","Belum tersedia","~...") && ((etaCharging && t.isChargingEtaTracking) || (!etaCharging && t.batteryPercent != null && t.designCapacityMah != null)) -> "Menghitung"
            etaRaw in setOf("Menunggu data","Belum tersedia","~...","Nonaktif","Mengisi daya") -> "--"
            etaRaw.startsWith("~") -> etaRaw.removeSuffix(" penuh")
            else -> etaRaw
        }
        val tankW = 32
        val tankH = 64
        val safePercent = t.batteryPercent?.takeIf { it in 0..100 }
        val percentText = safePercent?.let { "$it%" } ?: WidgetTelemetryFormatter.batteryPercentText(t.batteryPercent)
        val options = if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            AppWidgetManager.getInstance(context).getAppWidgetOptions(appWidgetId)
        } else Bundle.EMPTY
        val minWidth = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0)
        val maxWidth = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 0)
        val activeWidth = if (minWidth > 0) minWidth else maxWidth
        val percentSize = when {
            percentText.length >= 4 && activeWidth in 1 until 135 -> 24f
            percentText.length >= 4 || activeWidth in 1 until 135 -> 26f
            else -> 34f
        }
        val temperature = t.temperatureCelsius?.takeIf { it.isFinite() && it > 0f }?.let { String.format(Locale.US, "%.1f°C", it) } ?: "—°C"
        val soh = t.sohPercent?.takeIf { it.isFinite() && it in 0f..100f }?.let { "SOH ${it.toInt()}%" }.orEmpty()
        val statusText = WidgetTelemetryFormatter.batteryChargeLabel(t)
        val compactSecondary = temperature
        val compactWidth = activeWidth in 1 until 195
        fun companionTextSize(metricText: String, normalSize: Float): Float =
            if (compactWidth && metricText.trim().length >= 9) 9.5f else normalSize
        val statusSize = companionTextSize(statusText, 11f)
        val etaSize = companionTextSize(etaValue, 11.5f)
        val temperatureSize = companionTextSize(compactSecondary, 11.5f)
        val sohSize = companionTextSize(soh, 11.5f)
        val density = context.resources.displayMetrics.density
        fun px(dp: Int) = (dp * density).toInt().coerceAtLeast(1)
        val time = if (snapshot.updatedAtMillis <= 0L) "--:--" else SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(snapshot.updatedAtMillis))
        return baseViews(context, R.layout.widget_precision_telemetry, snapshot, 104f / 110f, appWidgetId, effective).apply {
            setTextViewText(R.id.precision_header, "SPG BATERAI")
            setTextViewText(R.id.battery_percent, percentText)
            setTextViewText(R.id.battery_status_line, statusText)
            setTextViewText(R.id.battery_eta_line, etaValue)
            setTextViewText(R.id.metric_line_one, compactSecondary)
            setTextViewText(R.id.metric_line_two, soh)
            setViewVisibility(R.id.metric_line_one, View.VISIBLE)
            setViewVisibility(R.id.metric_line_two, if (soh.isNotBlank()) View.VISIBLE else View.GONE)
            val refreshScanning = effective.cardTapAction == WidgetCardTapAction.REFRESH_WIDGET &&
                WidgetManualRefreshFeedback.phase(context, appWidgetId) == RefreshPhase.SCANNING
            setTextViewText(R.id.battery_updated_at, if (effective.cardTapAction == WidgetCardTapAction.REFRESH_WIDGET) {
                WidgetManualRefreshFeedback.displayText(context, appWidgetId, time)
            } else time)
            if (refreshScanning) {
                setTextColor(R.id.battery_percent, palette.accent)
                setTextColor(R.id.battery_status_line, palette.accent)
                setTextColor(R.id.battery_eta_line, palette.accent)
            }
            setImageViewBitmap(R.id.battery_tank, WidgetTankGaugeRenderer.render(px(tankW),px(tankH),t.batteryPercent?.toFloat(),resolveWidgetBatteryRingColor(t.temperatureCelsius,t.batteryChargeStatus,palette.accent),palette.instrumentGaugeOutline(),density,cornerRadiusDp=8f,strokeWidthDp=1.5f))
            setTextViewTextSize(R.id.battery_percent,TypedValue.COMPLEX_UNIT_DIP,percentSize)
            setInt(R.id.battery_percent, "setMaxLines", 1)
            setTextViewTextSize(R.id.battery_status_line,TypedValue.COMPLEX_UNIT_DIP,statusSize)
            setInt(R.id.battery_status_line, "setMaxLines", 1)
            setTextViewTextSize(R.id.battery_eta_line,TypedValue.COMPLEX_UNIT_DIP,etaSize)
            setInt(R.id.battery_eta_line, "setMaxLines", 1)
            setTextViewTextSize(R.id.metric_line_one,TypedValue.COMPLEX_UNIT_DIP,temperatureSize)
            setInt(R.id.metric_line_one, "setMaxLines", 1)
            setTextViewTextSize(R.id.metric_line_two,TypedValue.COMPLEX_UNIT_DIP,sohSize)
            setInt(R.id.metric_line_two, "setMaxLines", 1)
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