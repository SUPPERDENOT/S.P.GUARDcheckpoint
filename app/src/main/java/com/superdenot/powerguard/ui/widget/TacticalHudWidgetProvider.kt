package com.superdenot.powerguard.ui.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.os.Build
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import com.superdenot.powerguard.R
import com.superdenot.powerguard.domain.model.BatteryChargeStatus

/** Horizontal 4×1 capsule strip, bounded to a single row and compact 2×1 footprint. */
class TacticalHudWidgetProvider : InstrumentWidgetProvider() {
    override val resizeBaseWidthDp = 250
    override val resizeBaseHeightDp = 40

    override fun createRemoteViews(context: Context, snapshot: StoredWidgetSnapshot): RemoteViews =
        createRemoteViews(context, snapshot, AppWidgetManager.INVALID_APPWIDGET_ID, WidgetConfig())

    override fun createRemoteViews(context: Context, snapshot: StoredWidgetSnapshot, appWidgetId: Int, config: WidgetConfig): RemoteViews {
        val effective = config.forProvider(javaClass.name)
        val telemetry = snapshot.telemetry
        val palette = WidgetStyleResolver.resolve(effective, snapshot.palette, telemetry.temperatureCelsius).palette
        val widthDp = if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            AppWidgetManager.getInstance(context).getAppWidgetOptions(appWidgetId)
                .getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, resizeBaseWidthDp)
        } else resizeBaseWidthDp
        val tier2 = widthDp < 170
        val tier3 = widthDp in 170..249
        val gaugeWidth = if (tier2) 11 else if (tier3) 12 else 14
        val gaugeHeight = if (tier2) 20 else if (tier3) 22 else 26
        val percentWidth = if (tier2) 36 else if (tier3) 50 else 56
        val chargeWord = when (telemetry.batteryChargeStatus) {
            BatteryChargeStatus.CHARGING -> if (tier2 || tier3) "CHG" else "Charging"
            BatteryChargeStatus.DISCHARGING -> if (tier2 || tier3) "DSG" else "Discharging"
            BatteryChargeStatus.FULL -> if (telemetry.isPowerConnected) "CHG" else "DSG"
            BatteryChargeStatus.NOT_CHARGING -> if (tier2 || tier3) "IDLE" else "Not Charging"
            BatteryChargeStatus.UNKNOWN -> "Unknown"
        }
        val statusLine = "$chargeWord • ${WidgetTelemetryFormatter.current(telemetry.currentMa)}"
        val selectedMetrics = effective.orderedVisibleMetrics()
            .filterNot { it == WidgetMetric.BATTERY_STATUS }
            .take(2)
        val companionValues = selectedMetrics.mapNotNull { metric ->
            val value = when (metric) {
                WidgetMetric.CHARGING_ETA -> WidgetTelemetryFormatter.chargingEta(telemetry)
                WidgetMetric.BATTERY_ETA -> WidgetTelemetryFormatter.batteryEta(telemetry)
                else -> WidgetTelemetryFormatter.companionMetricValue(metric, telemetry)
            }
            value.takeIf {
                it.isNotBlank() && it !in setOf("~...", "Menunggu data", "Belum tersedia", "Nonaktif", "Mengisi daya")
            }
        }
        val metricLine = companionValues.joinToString(" • ")
        val density = context.resources.displayMetrics.density
        fun px(dp: Int) = (dp * density).toInt().coerceAtLeast(1)
        return baseViews(context, R.layout.widget_tactical_hud, snapshot, 250f / 40f, appWidgetId, effective).apply {
            setImageViewBitmap(R.id.hud_battery_tank, WidgetTankGaugeRenderer.render(
                px(gaugeWidth), px(gaugeHeight), telemetry.batteryPercent?.toFloat(),
                resolveWidgetBatteryRingColor(telemetry.temperatureCelsius, telemetry.batteryChargeStatus, palette.accent),
                palette.instrumentGaugeOutline(), density, cornerRadiusDp = 3f, strokeWidthDp = 1.5f
            ))
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                setViewLayoutWidth(R.id.hud_battery_tank, gaugeWidth.toFloat(), TypedValue.COMPLEX_UNIT_DIP)
                setViewLayoutHeight(R.id.hud_battery_tank, gaugeHeight.toFloat(), TypedValue.COMPLEX_UNIT_DIP)
                setViewLayoutWidth(R.id.hud_battery_percent, percentWidth.toFloat(), TypedValue.COMPLEX_UNIT_DIP)
            }
            setTextViewText(R.id.hud_battery_percent, WidgetTelemetryFormatter.batteryPercentText(telemetry.batteryPercent))
            setTextViewText(R.id.hud_battery_status, statusLine)
            setTextViewText(R.id.hud_metric_line, metricLine)
            setViewVisibility(R.id.hud_battery_status, View.VISIBLE)
            setViewVisibility(R.id.hud_metric_line, if (metricLine.isBlank()) View.GONE else View.VISIBLE)
            setTextViewTextSize(R.id.hud_battery_percent, TypedValue.COMPLEX_UNIT_DIP, if (tier2) 17f else if (tier3) 21f else 24f)
            val rowSizeDp = if (tier2) 6f else if (tier3) 7f else 9f
            setTextViewTextSize(R.id.hud_battery_status, TypedValue.COMPLEX_UNIT_DIP, rowSizeDp)
            setTextViewTextSize(R.id.hud_metric_line, TypedValue.COMPLEX_UNIT_DIP, rowSizeDp)
            setViewVisibility(R.id.widget_settings_button, if (widthDp >= 250) View.VISIBLE else View.GONE)
            setViewPadding(R.id.hud_content_row, px(8), px(6), px(if (widthDp >= 250) 54 else 8), px(6))
            setTextColor(R.id.hud_battery_percent, palette.foreground)
            setTextColor(R.id.hud_battery_status, palette.secondary)
            setTextColor(R.id.hud_metric_line, palette.foreground)
        }
    }
}