package com.superdenot.powerguard.ui.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.text.SpannableString
import android.text.Spanned
import android.text.style.RelativeSizeSpan
import android.view.View
import android.widget.RemoteViews
import com.superdenot.powerguard.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** 2×2 / 3×2 Tank Gauge Split Card. The tank represents battery percentage, not SOH. */
class PrecisionTelemetryWidgetProvider : InstrumentWidgetProvider() {
    override val resizeBaseWidthDp = 180
    override val resizeBaseHeightDp = 140

    override fun createRemoteViews(context: Context, snapshot: StoredWidgetSnapshot): RemoteViews =
        createRemoteViews(context, snapshot, AppWidgetManager.INVALID_APPWIDGET_ID, WidgetConfig())

    override fun createRemoteViews(
        context: Context,
        snapshot: StoredWidgetSnapshot,
        appWidgetId: Int,
        config: WidgetConfig
    ): RemoteViews {
        val effective = config.forProvider(javaClass.name)
        val telemetry = snapshot.telemetry
        val palette = WidgetStyleResolver.resolve(effective, snapshot.palette, telemetry.temperatureCelsius).palette
        val metrics = effective.orderedVisibleMetrics()
            .filterNot { it == WidgetMetric.BATTERY_STATUS }
            .take(2)
        val gaugeColor = resolveWidgetBatteryRingColor(
            telemetry.temperatureCelsius, telemetry.batteryChargeStatus, palette.accent
        )
        val time = if (snapshot.updatedAtMillis <= 0L) "Menunggu data"
        else SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(snapshot.updatedAtMillis))
        val updated = if (time == "Menunggu data") time else "Diperbarui $time"
        val currentTemperature = "${WidgetTelemetryFormatter.current(telemetry.currentMa)} • ${WidgetTelemetryFormatter.temperature(telemetry.temperatureCelsius)}"
        val widgetWidth = if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID)
            AppWidgetManager.getInstance(context).getAppWidgetOptions(appWidgetId)
                .getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, resizeBaseWidthDp)
        else resizeBaseWidthDp

        val density = context.resources.displayMetrics.density
        fun px(dp: Int) = (dp * density).toInt().coerceAtLeast(1)
        return baseViews(context, R.layout.widget_precision_telemetry, snapshot, 180f / 140f, appWidgetId, effective).apply {
            val hero = SpannableString(telemetry.batteryPercent?.let { "$it%" } ?: "--%")
            hero.setSpan(RelativeSizeSpan(0.72f), hero.length - 1, hero.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            setTextViewText(R.id.battery_percent, hero)
            setTextViewText(R.id.battery_status_line, WidgetTelemetryFormatter.batteryChargeLabel(telemetry))
            setTextViewText(R.id.metric_line_one, currentTemperature)
            setTextViewText(R.id.metric_line_two, metrics.getOrNull(1)?.let { WidgetTelemetryFormatter.companionMetricValue(it, telemetry) }.orEmpty())
            setViewVisibility(R.id.metric_line_two, if (metrics.size > 1) View.VISIBLE else View.GONE)
            setTextViewText(R.id.battery_updated_at, updated)
            setImageViewBitmap(
                R.id.battery_tank,
                WidgetTankGaugeRenderer.render(px(40), px(56), telemetry.batteryPercent?.toFloat(), gaugeColor, palette.outline, density, cornerRadiusDp = 10f, strokeWidthDp = 1.5f)
            )
            setTextColor(R.id.battery_percent, palette.foreground)
            setTextColor(R.id.battery_status_line, palette.secondary)
            setTextColor(R.id.metric_line_one, palette.foreground)
            setTextColor(R.id.metric_line_two, palette.foreground)
            setTextColor(R.id.battery_updated_at, palette.secondary)
            val reservedEndPx = if (widgetWidth >= 180) (48f * density).toInt() else 0
            setViewPadding(R.id.precision_header_row, 0, 0, reservedEndPx, 0)
            setViewPadding(R.id.precision_main_row, 0, 0, reservedEndPx, 0)
            setViewVisibility(R.id.widget_settings_button, if (widgetWidth >= 180) View.VISIBLE else View.GONE)
            setTextColor(R.id.precision_header, palette.accent)
        }
    }

    override fun applyResizeScale(views: RemoteViews, scale: WidgetResizeScale.Scale) {
        WidgetResizeScale.applyTextScaleCapped(views, scale, 26f, 1.25f, R.id.battery_percent)
        WidgetResizeScale.applyViewSizeScaleCapped(views, scale, 40, 56, 48, 64, R.id.battery_tank)
        WidgetResizeScale.applyTextScaleCapped(
            views, scale, 8f, 1.0f,
            R.id.battery_status_line, R.id.metric_line_one, R.id.metric_line_two, R.id.battery_updated_at
        )
    }
}
