package com.superdenot.powerguard.ui.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.os.Build
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import com.superdenot.powerguard.R
import com.superdenot.powerguard.domain.model.BatteryChargeStatus

/** Horizontal 4×1 status strip, bounded to a single row and compact 2×1 footprint. */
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
        val tier2 = widthDp < 155
        val tier3 = widthDp in 155..209
        val gauge = if (tier2) 24 else if (tier3) 28 else 32
        val percentWidth = if (tier2) 36 else if (tier3) 50 else 56
        val state = when (telemetry.batteryChargeStatus) {
            BatteryChargeStatus.CHARGING -> "CHG"
            BatteryChargeStatus.DISCHARGING -> "DSG"
            BatteryChargeStatus.FULL -> if (telemetry.isPowerConnected) "CHG" else "DSG"
            else -> "—"
        }
        val current = WidgetTelemetryFormatter.current(telemetry.currentMa)
        val power = WidgetTelemetryFormatter.power(telemetry.powerWatt)
        val voltage = WidgetTelemetryFormatter.voltage(telemetry.voltageMv)
        val eta = when (telemetry.batteryChargeStatus) {
            BatteryChargeStatus.CHARGING, BatteryChargeStatus.FULL -> WidgetTelemetryFormatter.chargingEta(telemetry)
            BatteryChargeStatus.DISCHARGING -> WidgetTelemetryFormatter.batteryEta(telemetry)
            else -> "—"
        }.let { if (it == "~..." || it == "Menunggu data" || it == "Belum tersedia" || it == "Nonaktif") "—" else it.removeSuffix(" penuh") }
        val statusLine: String
        val metricLine: String
        when {
            tier2 -> { statusLine = power.replace(" ", ""); metricLine = state }
            tier3 -> { statusLine = "$state • $current"; metricLine = "$power • $voltage" }
            else -> {
                val chargeWord = when (telemetry.batteryChargeStatus) {
                    BatteryChargeStatus.CHARGING -> "Charging"
                    BatteryChargeStatus.DISCHARGING -> "Discharging"
                    BatteryChargeStatus.FULL -> if (telemetry.isPowerConnected) "Charging" else "Discharging"
                    BatteryChargeStatus.NOT_CHARGING -> "Not Charging"
                    BatteryChargeStatus.UNKNOWN -> "Unknown"
                }
                statusLine = "$chargeWord • $current"
                metricLine = "$power • $voltage • $eta"
            }
        }
        val density = context.resources.displayMetrics.density
        fun px(dp: Int) = (dp * density).toInt().coerceAtLeast(1)
        return baseViews(context, R.layout.widget_tactical_hud, snapshot, 250f / 40f, appWidgetId, effective).apply {
            setImageViewBitmap(R.id.hud_battery_tank, WidgetTankGaugeRenderer.render(
                px(gauge), px(gauge), telemetry.batteryPercent?.toFloat(),
                resolveWidgetBatteryRingColor(telemetry.temperatureCelsius, telemetry.batteryChargeStatus, palette.accent),
                palette.outline, density, cornerRadiusDp = 5f, strokeWidthDp = 1.5f
            ))
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                setViewLayoutWidth(R.id.hud_battery_tank, gauge.toFloat(), TypedValue.COMPLEX_UNIT_DIP)
                setViewLayoutHeight(R.id.hud_battery_tank, gauge.toFloat(), TypedValue.COMPLEX_UNIT_DIP)
                setViewLayoutWidth(R.id.hud_battery_percent, percentWidth.toFloat(), TypedValue.COMPLEX_UNIT_DIP)
            }
            setTextViewText(R.id.hud_battery_percent, WidgetTelemetryFormatter.batteryPercentText(telemetry.batteryPercent))
            setTextViewText(R.id.hud_battery_status, statusLine)
            setTextViewText(R.id.hud_metric_line, metricLine)
            setViewVisibility(R.id.hud_battery_status, View.VISIBLE)
            setViewVisibility(R.id.hud_metric_line, View.VISIBLE)
            setTextViewTextSize(R.id.hud_battery_percent, TypedValue.COMPLEX_UNIT_SP, if (tier2) 20f else if (tier3) 25f else 29f)
            val rowSize = if (tier2) 10f else 9f
            setTextViewTextSize(R.id.hud_battery_status, TypedValue.COMPLEX_UNIT_SP, rowSize)
            setTextViewTextSize(R.id.hud_metric_line, TypedValue.COMPLEX_UNIT_SP, rowSize)
            setViewVisibility(R.id.widget_settings_button, if (widthDp >= 250) View.VISIBLE else View.GONE)
            setTextColor(R.id.hud_battery_percent, palette.foreground)
            setTextColor(R.id.hud_battery_status, palette.secondary)
            setTextColor(R.id.hud_metric_line, palette.foreground)
        }
    }
}