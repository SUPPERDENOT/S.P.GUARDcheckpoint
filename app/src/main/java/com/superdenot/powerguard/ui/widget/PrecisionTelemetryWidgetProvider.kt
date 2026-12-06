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
        val updated = if (snapshot.updatedAtMillis <= 0L) "Menunggu data"
        else SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(snapshot.updatedAtMillis))

        val density = context.resources.displayMetrics.density
        fun px(dp: Int) = (dp * density).toInt().coerceAtLeast(1)
        return baseViews(context, R.layout.widget_precision_telemetry, snapshot, 180f / 140f, appWidgetId, effective).apply {
            val hero = SpannableString(telemetry.batteryPercent?.let { "$it%" } ?: "--%")
            hero.setSpan(RelativeSizeSpan(0.72f), hero.length - 1, hero.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            setTextViewText(R.id.battery_percent, hero)
            setTextViewText(R.id.battery_status_line, WidgetTelemetryFormatter.batteryChargeLabel(telemetry))
            setTextViewText(R.id.metric_line_one, metrics.getOrNull(0)?.let { WidgetTelemetryFormatter.companionMetricValue(it, telemetry) } ?: "Pilih metrik")
            setTextViewText(R.id.metric_line_two, metrics.getOrNull(1)?.let { WidgetTelemetryFormatter.companionMetricValue(it, telemetry) }.orEmpty())
            setViewVisibility(R.id.metric_line_two, if (metrics.size > 1) View.VISIBLE else View.GONE)
            setTextViewText(R.id.battery_updated_at, updated)
            setImageViewBitmap(
                R.id.battery_tank,
                WidgetTankGaugeRenderer.render(px(48), px(84), telemetry.batteryPercent?.toFloat(), gaugeColor, palette.outline, density, cornerRadiusDp = 12f, strokeWidthDp = 2.25f)
            )
            setTextColor(R.id.battery_percent, palette.foreground)
            setTextColor(R.id.battery_status_line, palette.secondary)
            setTextColor(R.id.metric_line_one, palette.foreground)
            setTextColor(R.id.metric_line_two, palette.foreground)
            setTextColor(R.id.battery_updated_at, palette.secondary)
            setTextColor(R.id.precision_header, palette.accent)
        }
    }

    override fun applyResizeScale(views: RemoteViews, scale: WidgetResizeScale.Scale) {
        WidgetResizeScale.applyTextScaleCapped(views, scale, 32f, 1.55f, R.id.battery_percent)
        WidgetResizeScale.applyViewSizeScaleCapped(views, scale, 48, 84, 64, 112, R.id.battery_tank)
        WidgetResizeScale.applyTextScaleCapped(
            views, scale, 12f, 1.25f,
            R.id.battery_status_line, R.id.metric_line_one, R.id.metric_line_two, R.id.battery_updated_at
        )
    }
}
