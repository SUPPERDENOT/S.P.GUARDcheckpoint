package com.superdenot.powerguard.ui.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.os.Build
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.RemoteViews
import com.superdenot.powerguard.R
import com.superdenot.powerguard.domain.model.BatteryChargeStatus
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Horizontal-only one-row instrument capsule with three calibrated width tiers. */
class TacticalHudWidgetProvider : InstrumentWidgetProvider() {
    override val configIntentUsesWidgetDataUri = true
    override val resizeBaseWidthDp = 260
    override val resizeBaseHeightDp = 40
    override fun createRemoteViews(context: Context, snapshot: StoredWidgetSnapshot): RemoteViews =
        createRemoteViews(context, snapshot, AppWidgetManager.INVALID_APPWIDGET_ID, WidgetConfig())
    override fun createRemoteViews(context: Context, snapshot: StoredWidgetSnapshot, appWidgetId: Int, config: WidgetConfig): RemoteViews {
        val effective = config.forProvider(javaClass.name)
        val t = snapshot.telemetry
        val palette = WidgetStyleResolver.resolve(effective, snapshot.palette, t.temperatureCelsius).palette
        val options = if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            AppWidgetManager.getInstance(context).getAppWidgetOptions(appWidgetId)
        } else android.os.Bundle.EMPTY
        val minWidth = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0)
        val maxWidth = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 0)
        // HiOS may report landscape width in MAX_WIDTH while portrait MIN_WIDTH is the active strip.
        val activeWidth = if (minWidth > 0) minWidth else maxWidth
        // Preserve the full-width default until Android supplies the widget's actual bounds.
        val resolvedWidth = activeWidth.takeIf { it > 0 } ?: 260
        val small = resolvedWidth < 185
        val medium = resolvedWidth in 185..259
        val tankW = if (medium) 11 else 14
        val tankH = if (medium) 20 else 26
        val percentSize = if (small || medium) 15f else 21f
        val textSize = if (small) 9.5f else if (medium) 8.5f else 12f
        val status = when (t.batteryChargeStatus) {
            BatteryChargeStatus.CHARGING -> "Charging"
            BatteryChargeStatus.DISCHARGING -> "Discharging"
            BatteryChargeStatus.FULL -> if (t.isPowerConnected) "Charging" else "Discharging"
            BatteryChargeStatus.NOT_CHARGING -> "Not Charging"
            BatteryChargeStatus.UNKNOWN -> "Unknown"
        }
        val current = WidgetTelemetryFormatter.current(t.currentMa)
        val temp = t.temperatureCelsius?.takeIf { it.isFinite() }?.let { String.format(java.util.Locale.US, "%.1f°C", it) }
        val power = WidgetTelemetryFormatter.power(t.powerWatt)
        val voltage = WidgetTelemetryFormatter.voltage(t.voltageMv)
        val etaRaw = if (status == "Discharging") WidgetTelemetryFormatter.batteryEta(t) else WidgetTelemetryFormatter.chargingEta(t)
        val eta = etaRaw.takeIf { it !in setOf("~...", "Menunggu data", "Belum tersedia", "Nonaktif", "Mengisi daya", "--", "Unknown") }
            ?: t.sohPercent?.takeIf { it.isFinite() && it in 0f..100f }?.let { "SOH ${it.toInt()}%" }
            ?: "SOH --%"
        val stamp = if (snapshot.updatedAtMillis > 0L) SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(snapshot.updatedAtMillis)) else "--:--"
        val compactSeparators = small || (medium && resolvedWidth < 225)
        val separator = if (compactSeparators) "•" else " • "
        fun compactIfNeeded(value: String): String = if (compactSeparators) value.replace(" ", "") else value
        val line1 = listOf(status, compactIfNeeded(current ?: "-- mA"), compactIfNeeded(temp ?: "--°C")).joinToString(separator)
        val line2 = listOf(compactIfNeeded(power ?: "-- W"), compactIfNeeded(voltage ?: "-- V"), eta).joinToString(separator)
        val density = context.resources.displayMetrics.density
        fun px(dp: Int) = (dp * density).toInt().coerceAtLeast(1)
        return baseViews(context, R.layout.widget_tactical_hud, snapshot, 260f / 48f, appWidgetId, effective).apply {
            setImageViewBitmap(R.id.hud_battery_tank, WidgetTankGaugeRenderer.render(px(tankW), px(tankH), t.batteryPercent?.toFloat(), resolveWidgetBatteryRingColor(t.temperatureCelsius, t.batteryChargeStatus, palette.accent), palette.instrumentGaugeOutline(), density, cornerRadiusDp=3f, strokeWidthDp=1.5f))
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) { setViewLayoutWidth(R.id.hud_battery_tank, tankW.toFloat(), TypedValue.COMPLEX_UNIT_DIP); setViewLayoutHeight(R.id.hud_battery_tank, tankH.toFloat(), TypedValue.COMPLEX_UNIT_DIP) }
            setTextViewText(R.id.hud_battery_percent, WidgetTelemetryFormatter.batteryPercentText(t.batteryPercent))
            setTextViewText(R.id.hud_battery_status, line1); setTextViewText(R.id.hud_metric_line, line2)
            setTextViewText(R.id.hud_updated_at, WidgetManualRefreshFeedback.displayText(context, appWidgetId, stamp))
            setTextViewTextSize(R.id.hud_updated_at, TypedValue.COMPLEX_UNIT_DIP, 7.5f)
            setTextColor(R.id.hud_updated_at, palette.secondary)
            setTextViewTextSize(R.id.hud_battery_percent, TypedValue.COMPLEX_UNIT_DIP, percentSize)
            setTextViewTextSize(R.id.hud_battery_status, TypedValue.COMPLEX_UNIT_DIP, textSize); setTextViewTextSize(R.id.hud_metric_line, TypedValue.COMPLEX_UNIT_DIP, textSize)
            setTextColor(R.id.hud_battery_percent, palette.foreground); setTextColor(R.id.hud_battery_status, palette.foreground); setTextColor(R.id.hud_metric_line, palette.foreground)
            setViewVisibility(R.id.hud_battery_tank, if (small) View.GONE else View.VISIBLE)
            setViewVisibility(R.id.hud_battery_percent, if (small) View.GONE else View.VISIBLE)
            setViewVisibility(R.id.hud_battery_status, View.VISIBLE)
            setViewVisibility(R.id.hud_metric_line, View.VISIBLE)
            setViewVisibility(R.id.widget_settings_button, if (small) View.GONE else View.VISIBLE)
            setTextViewTextSize(R.id.widget_settings_button, TypedValue.COMPLEX_UNIT_DIP, if (small || medium) 16f else 20f)
            setViewLayoutWidth(R.id.widget_settings_button, if (medium) 48f else 40f, TypedValue.COMPLEX_UNIT_DIP)
            setViewLayoutHeight(R.id.widget_settings_button, 48f, TypedValue.COMPLEX_UNIT_DIP)
            setViewPadding(R.id.widget_settings_button, 0, 0, if (medium) px(6) else 0, 0)
            setViewPadding(R.id.hud_content_row, if (small) 0 else px(8), 0, if (small) px(8) else if (medium) px(48) else px(40), 0)
            setFloat(R.id.hud_battery_status, "setTextScaleX", 1f)
            setFloat(R.id.hud_metric_line, "setTextScaleX", 1f)
            setInt(R.id.hud_battery_status, "setGravity", if (small) Gravity.CENTER else Gravity.START)
            setInt(R.id.hud_metric_line, "setGravity", if (small) Gravity.CENTER else Gravity.START)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                setViewLayoutMargin(R.id.hud_battery_tank, RemoteViews.MARGIN_END, when { small -> 0f; medium -> 2f; else -> 5f }, TypedValue.COMPLEX_UNIT_DIP)
                setViewLayoutMargin(R.id.hud_battery_percent, RemoteViews.MARGIN_END, when { small -> 0f; medium -> 6f; else -> 12f }, TypedValue.COMPLEX_UNIT_DIP)
                setViewLayoutMargin(R.id.hud_text_column, RemoteViews.MARGIN_START, when { small -> 8f; medium -> 2f; else -> 4f }, TypedValue.COMPLEX_UNIT_DIP)
                setViewLayoutMargin(R.id.hud_text_column, RemoteViews.MARGIN_END, when { small -> 8f; medium -> 2f; else -> 10f }, TypedValue.COMPLEX_UNIT_DIP)
                setViewLayoutMargin(R.id.hud_metric_line, RemoteViews.MARGIN_TOP, when { small -> 2f; medium -> 3f; else -> 0f }, TypedValue.COMPLEX_UNIT_DIP)
                setViewLayoutMargin(R.id.widget_settings_button, RemoteViews.MARGIN_END, 0f, TypedValue.COMPLEX_UNIT_DIP)
            }
        }
    }
}