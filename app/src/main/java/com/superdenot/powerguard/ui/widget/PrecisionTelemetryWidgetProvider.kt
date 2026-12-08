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

/** Two-column 2×2 / 2×3 split card. The upright tank represents battery percentage only. */
class PrecisionTelemetryWidgetProvider : InstrumentWidgetProvider() {
    override val resizeBaseWidthDp = 140
    override val resizeBaseHeightDp = 110
    override fun createRemoteViews(context: Context, snapshot: StoredWidgetSnapshot): RemoteViews =
        createRemoteViews(context, snapshot, AppWidgetManager.INVALID_APPWIDGET_ID, WidgetConfig())
    override fun createRemoteViews(context: Context, snapshot: StoredWidgetSnapshot, appWidgetId: Int, config: WidgetConfig): RemoteViews {
        val effective = config.forProvider(javaClass.name)
        val t = snapshot.telemetry
        val palette = WidgetStyleResolver.resolve(effective, snapshot.palette, t.temperatureCelsius).palette
        val companion = effective.orderedVisibleMetrics().filterNot { it == WidgetMetric.BATTERY_STATUS || it == WidgetMetric.CHARGING_ETA || it == WidgetMetric.BATTERY_ETA }.take(2)
        val charging = t.batteryChargeStatus == BatteryChargeStatus.CHARGING || (t.batteryChargeStatus == BatteryChargeStatus.FULL && t.isPowerConnected)
        val etaSelection = effective.orderedVisibleMetrics().firstOrNull { it == WidgetMetric.CHARGING_ETA || it == WidgetMetric.BATTERY_ETA }
        val etaCharging = etaSelection == WidgetMetric.CHARGING_ETA || (etaSelection == null && charging)
        val etaCompatible = if (etaCharging) charging else !charging
        val etaRaw = when { !etaCompatible -> "--"; etaCharging -> WidgetTelemetryFormatter.chargingEta(t); else -> WidgetTelemetryFormatter.batteryEta(t) }
        val etaValue = when {
            etaRaw == "--" -> "--"
            etaRaw in setOf("Menunggu data","Belum tersedia","~...") && ((etaCharging && t.isChargingEtaTracking) || (!etaCharging && t.batteryPercent != null && t.designCapacityMah != null)) -> "Menghitung"
            etaRaw in setOf("Menunggu data","Belum tersedia","~...","Nonaktif","Mengisi daya") -> "--"
            !etaCharging && etaRaw.startsWith("~") -> "$etaRaw hingga 0%"
            else -> etaRaw
        }
        val etaLabel = if (etaCharging) "Est. Penuh" else "Est. Pakai"
        val height = if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) AppWidgetManager.getInstance(context).getAppWidgetOptions(appWidgetId).getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 110) else 110
        val expanded = height >= 150
        val tankW = if (expanded) 52 else 44
        val tankH = if (expanded) 96 else 80
        val percentSize = if (expanded) 34f else 28f
        val statusSize = if (expanded) 12.5f else 11f
        val detailSize = if (expanded) 12f else 10.5f
        val density = context.resources.displayMetrics.density
        fun px(dp: Int) = (dp * density).toInt().coerceAtLeast(1)
        val time = if (snapshot.updatedAtMillis <= 0L) "--:--" else SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(snapshot.updatedAtMillis))
        return baseViews(context, R.layout.widget_precision_telemetry, snapshot, 140f / 110f, appWidgetId, effective).apply {
            setTextViewText(R.id.precision_header, "▣ SPG BATERAI")
            setTextViewText(R.id.battery_percent, WidgetTelemetryFormatter.batteryPercentText(t.batteryPercent))
            setTextViewText(R.id.battery_status_line, WidgetTelemetryFormatter.batteryChargeLabel(t))
            setTextViewText(R.id.battery_eta_line, if (etaValue == "--") "--" else "$etaLabel · $etaValue")
            setTextViewText(R.id.metric_line_one, companion.getOrNull(0)?.let { WidgetTelemetryFormatter.companionMetricValue(it,t) }.orEmpty())
            setTextViewText(R.id.metric_line_two, companion.getOrNull(1)?.let { WidgetTelemetryFormatter.companionMetricValue(it,t) }.orEmpty())
            setViewVisibility(R.id.metric_line_one, if (companion.isNotEmpty()) View.VISIBLE else View.GONE)
            setViewVisibility(R.id.metric_line_two, if (companion.size > 1) View.VISIBLE else View.GONE)
            setTextViewText(R.id.battery_updated_at, time)
            setImageViewBitmap(R.id.battery_tank, WidgetTankGaugeRenderer.render(px(tankW),px(tankH),t.batteryPercent?.toFloat(),resolveWidgetBatteryRingColor(t.temperatureCelsius,t.batteryChargeStatus,palette.accent),palette.instrumentGaugeOutline(),density,cornerRadiusDp=8f,strokeWidthDp=1.5f))
            setTextViewTextSize(R.id.battery_percent,TypedValue.COMPLEX_UNIT_DIP,percentSize)
            setTextViewTextSize(R.id.battery_status_line,TypedValue.COMPLEX_UNIT_DIP,statusSize)
            setTextViewTextSize(R.id.battery_eta_line,TypedValue.COMPLEX_UNIT_DIP,detailSize)
            setTextViewTextSize(R.id.metric_line_one,TypedValue.COMPLEX_UNIT_DIP,detailSize)
            setTextViewTextSize(R.id.metric_line_two,TypedValue.COMPLEX_UNIT_DIP,detailSize)
            setTextViewTextSize(R.id.widget_settings_button,TypedValue.COMPLEX_UNIT_DIP,18f)
            setViewVisibility(R.id.widget_settings_button,View.VISIBLE)
            setTextColor(R.id.precision_header,palette.foreground); setTextColor(R.id.widget_settings_button,palette.accent)
            setTextColor(R.id.battery_percent,palette.foreground); setTextColor(R.id.battery_status_line,palette.secondary)
            setTextColor(R.id.battery_eta_line,palette.secondary); setTextColor(R.id.metric_line_one,palette.foreground)
            setTextColor(R.id.metric_line_two,palette.foreground); setTextColor(R.id.battery_updated_at,palette.secondary)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                setViewLayoutWidth(R.id.battery_tank,tankW.toFloat(),TypedValue.COMPLEX_UNIT_DIP)
                setViewLayoutHeight(R.id.battery_tank,tankH.toFloat(),TypedValue.COMPLEX_UNIT_DIP)
            }
        }
    }
    override fun applyResizeScale(views: RemoteViews, scale: WidgetResizeScale.Scale) = Unit
}