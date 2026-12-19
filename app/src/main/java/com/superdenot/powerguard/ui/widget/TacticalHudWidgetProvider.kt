package com.superdenot.powerguard.ui.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.os.Build
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import com.superdenot.powerguard.R
import com.superdenot.powerguard.domain.model.BatteryChargeStatus

/** Horizontal-only one-row instrument capsule with three calibrated width tiers. */
class TacticalHudWidgetProvider : InstrumentWidgetProvider() {
    override val configIntentUsesWidgetDataUri = true
    override val resizeBaseWidthDp = 250
    override val resizeBaseHeightDp = 40
    override fun createRemoteViews(context: Context, snapshot: StoredWidgetSnapshot): RemoteViews =
        createRemoteViews(context, snapshot, AppWidgetManager.INVALID_APPWIDGET_ID, WidgetConfig())
    override fun createRemoteViews(context: Context, snapshot: StoredWidgetSnapshot, appWidgetId: Int, config: WidgetConfig): RemoteViews {
        val effective = config.forProvider(javaClass.name)
        val t = snapshot.telemetry.normalizedForDisplay()
        val palette = WidgetStyleResolver.resolve(effective, snapshot.palette, t.temperatureCelsius).palette
        val dimensions = WidgetEffectiveDimensions.forWidget(context, appWidgetId, 250, 40)
        val effectiveWidth = dimensions.widthDp
        val small = effectiveWidth < 175
        val medium = effectiveWidth in 175..249
        val tankW = if (medium) 11 else 14
        val tankH = if (medium) 20 else 26
        val percentSize = if (small || medium) 15f else 21f
        val textSize = if (small) 7.5f else if (medium) 8.5f else 12f
        val status = when (t.batteryChargeStatus) {
            BatteryChargeStatus.CHARGING -> "Charging"
            BatteryChargeStatus.DISCHARGING -> "Discharging"
            BatteryChargeStatus.FULL -> if (t.isPowerConnected) "Charging" else "Discharging"
            BatteryChargeStatus.NOT_CHARGING -> "Not charging"
            BatteryChargeStatus.UNKNOWN -> "Unknown"
        }
        val compact = small || medium
        val current = WidgetTelemetryFormatter.current(t.currentMa).let { if (compact) it.replace(" ", "") else it }
        val temp = t.temperatureCelsius?.takeIf { it.isFinite() }?.let {
            if (compact) WidgetTelemetryFormatter.temperatureCompact(it) else WidgetTelemetryFormatter.temperature(it)
        }
        val power = WidgetTelemetryFormatter.power(t.powerWatt).let { if (compact) it.replace(" ", "") else it }
        val voltage = if (compact) WidgetTelemetryFormatter.voltageCompact(t.voltageMv) else WidgetTelemetryFormatter.voltage(t.voltageMv)
        val line1 = listOfNotNull(status, current, temp).joinToString(" • ")
        val eta = when {
            !medium && !small -> {
                val etaRaw = if (status == "Discharging") WidgetTelemetryFormatter.batteryEta(t) else WidgetTelemetryFormatter.chargingEta(t)
                etaRaw.takeIf { it !in setOf("~...", "Menunggu data", "Belum tersedia", "Nonaktif", "Mengisi daya") }
                    ?: t.sohPercent?.takeIf { it.isFinite() && it in 0f..100f }?.let { "SOH ${it.toInt()}%" }
            }
            t.batteryChargeStatus == BatteryChargeStatus.CHARGING ->
                t.chargingEtaMinutes?.takeIf { it > 0L }
                    ?.let { WidgetTelemetryFormatter.chargingEta(t).takeIf { etaText -> etaText.startsWith("~") } }
            else -> null
        }
        val line2Items = if (compact) listOfNotNull(eta, power, voltage) else listOfNotNull(power, voltage, eta)
        val line2 = line2Items.joinToString(" • ")
        val density = context.resources.displayMetrics.density
        fun px(dp: Int) = (dp * density).toInt().coerceAtLeast(1)
        return baseViews(context, R.layout.widget_tactical_hud, snapshot, 250f / 48f, appWidgetId, effective).apply {
            setImageViewBitmap(R.id.hud_battery_tank, WidgetTankGaugeRenderer.render(px(tankW), px(tankH), t.batteryPercent?.toFloat(), resolveWidgetBatteryRingColor(t.temperatureCelsius, t.batteryChargeStatus, palette.accent), palette.instrumentGaugeOutline(), density, cornerRadiusDp=3f, strokeWidthDp=1.5f))
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) { setViewLayoutWidth(R.id.hud_battery_tank, tankW.toFloat(), TypedValue.COMPLEX_UNIT_DIP); setViewLayoutHeight(R.id.hud_battery_tank, tankH.toFloat(), TypedValue.COMPLEX_UNIT_DIP) }
            setTextViewText(R.id.hud_battery_percent, WidgetTelemetryFormatter.batteryPercentText(t.batteryPercent))
            setTextViewText(R.id.hud_battery_status, line1); setTextViewText(R.id.hud_metric_line, line2)
            setTextViewTextSize(R.id.hud_battery_percent, TypedValue.COMPLEX_UNIT_DIP, percentSize)
            setTextViewTextSize(R.id.hud_battery_status, TypedValue.COMPLEX_UNIT_DIP, textSize); setTextViewTextSize(R.id.hud_metric_line, TypedValue.COMPLEX_UNIT_DIP, textSize)
            setTextColor(R.id.hud_battery_percent, palette.foreground); setTextColor(R.id.hud_battery_status, palette.foreground); setTextColor(R.id.hud_metric_line, palette.foreground)
            setViewVisibility(R.id.hud_battery_tank, if (small || medium) View.GONE else View.VISIBLE)
            setViewVisibility(R.id.hud_battery_percent, if (small) View.GONE else View.VISIBLE)
            setViewVisibility(R.id.hud_battery_status, View.VISIBLE)
            setViewVisibility(R.id.hud_metric_line, View.VISIBLE)
            setViewVisibility(R.id.widget_settings_button, if (small) View.GONE else View.VISIBLE)
            setTextViewTextSize(R.id.widget_settings_button, TypedValue.COMPLEX_UNIT_DIP, if (small || medium) 16f else 20f)
            setViewLayoutWidth(R.id.widget_settings_button, 40f, TypedValue.COMPLEX_UNIT_DIP)
            setViewLayoutHeight(R.id.widget_settings_button, 48f, TypedValue.COMPLEX_UNIT_DIP)
            setViewPadding(R.id.hud_content_row, px(if (compact) 4 else 8), 0, px(if (small) 4 else 40), 0)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                setViewLayoutMargin(R.id.hud_battery_tank, RemoteViews.MARGIN_END, when { small -> 0f; medium -> 2f; else -> 5f }, TypedValue.COMPLEX_UNIT_DIP)
                setViewLayoutMargin(R.id.hud_battery_percent, RemoteViews.MARGIN_END, when { small -> 0f; medium -> 6f; else -> 12f }, TypedValue.COMPLEX_UNIT_DIP)
                setViewLayoutMargin(R.id.hud_battery_percent, RemoteViews.MARGIN_START, 0f, TypedValue.COMPLEX_UNIT_DIP)
                setViewLayoutMargin(R.id.hud_text_column, RemoteViews.MARGIN_START, if (small) 0f else 4f, TypedValue.COMPLEX_UNIT_DIP)
                setViewLayoutMargin(R.id.hud_text_column, RemoteViews.MARGIN_END, when { small -> 0f; medium -> 6f; else -> 10f }, TypedValue.COMPLEX_UNIT_DIP)
            }
        }
    }
}