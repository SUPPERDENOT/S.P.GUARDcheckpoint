package com.superdenot.powerguard.ui.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.widget.RemoteViews
import com.superdenot.powerguard.R

/** 4×1 Compact Status Strip: battery icon, dominant percentage, and two concise status rows. */
class TacticalHudWidgetProvider : InstrumentWidgetProvider() {
    override val resizeBaseWidthDp = 250
    override val resizeBaseHeightDp = 40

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
        val metrics = effective.orderedVisibleMetrics().filterNot { it == WidgetMetric.BATTERY_STATUS }.take(2)
        val selectedEtas = metrics.filter { it == WidgetMetric.CHARGING_ETA || it == WidgetMetric.BATTERY_ETA }
        val secondaryMetrics = metrics.filterNot { it == WidgetMetric.CHARGING_ETA || it == WidgetMetric.BATTERY_ETA }
        val gaugeColor = resolveWidgetBatteryRingColor(
            telemetry.temperatureCelsius, telemetry.batteryChargeStatus, palette.accent
        )
        val density = context.resources.displayMetrics.density
        fun px(dp: Int) = (dp * density).toInt().coerceAtLeast(1)
        val widthDp = if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            AppWidgetManager.getInstance(context).getAppWidgetOptions(appWidgetId)
                .getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, resizeBaseWidthDp)
        } else resizeBaseWidthDp
        val compactWidth = widthDp < 230
        return baseViews(context, R.layout.widget_tactical_hud, snapshot, 250f / 40f, appWidgetId, effective).apply {
            setImageViewBitmap(
                R.id.hud_battery_tank,
                WidgetTankGaugeRenderer.render(px(26), px(44), telemetry.batteryPercent?.toFloat(), gaugeColor, palette.outline, density, cornerRadiusDp = 6f)
            )
            setTextViewText(R.id.hud_battery_percent, telemetry.batteryPercent?.let { "$it%" } ?: "--%")
            val etaMetric = when (telemetry.batteryChargeStatus) {
                com.superdenot.powerguard.domain.model.BatteryChargeStatus.CHARGING ->
                    WidgetMetric.CHARGING_ETA.takeIf { it in selectedEtas } ?: selectedEtas.firstOrNull()
                com.superdenot.powerguard.domain.model.BatteryChargeStatus.DISCHARGING ->
                    WidgetMetric.BATTERY_ETA.takeIf { it in selectedEtas } ?: selectedEtas.firstOrNull()
                com.superdenot.powerguard.domain.model.BatteryChargeStatus.FULL ->
                    (if (telemetry.isPowerConnected) WidgetMetric.CHARGING_ETA else WidgetMetric.BATTERY_ETA)
                        .takeIf { it in selectedEtas } ?: selectedEtas.firstOrNull()
                else -> selectedEtas.firstOrNull()
            }
            val etaText = etaMetric?.let { WidgetTelemetryFormatter.metricValue(it, telemetry) }
                ?: WidgetTelemetryFormatter.batteryChargeLabel(telemetry)
            val compactStatus = when (telemetry.batteryChargeStatus) {
                com.superdenot.powerguard.domain.model.BatteryChargeStatus.CHARGING -> "Charge"
                com.superdenot.powerguard.domain.model.BatteryChargeStatus.DISCHARGING -> "Drain"
                com.superdenot.powerguard.domain.model.BatteryChargeStatus.FULL -> if (telemetry.isPowerConnected) "Full" else "Drain"
                else -> "—"
            }
            val wideMetricLine = if (secondaryMetrics.isEmpty() || secondaryMetrics == listOf(WidgetMetric.CURRENT_MA)) {
                "${WidgetTelemetryFormatter.current(telemetry.currentMa)} · ${WidgetTelemetryFormatter.power(telemetry.powerWatt)}"
            } else {
                secondaryMetrics.joinToString(" · ") { WidgetTelemetryFormatter.companionMetricValue(it, telemetry) }
            }
            val compactMetric = when {
                secondaryMetrics.isEmpty() || WidgetMetric.CURRENT_MA in secondaryMetrics ->
                    WidgetTelemetryFormatter.current(telemetry.currentMa)
                else -> WidgetTelemetryFormatter.companionMetricValue(secondaryMetrics.first(), telemetry)
            }
            val compactPower = WidgetTelemetryFormatter.power(telemetry.powerWatt).replace(" ", "")
            val compactState = when (telemetry.batteryChargeStatus) {
                com.superdenot.powerguard.domain.model.BatteryChargeStatus.CHARGING -> "CHG"
                com.superdenot.powerguard.domain.model.BatteryChargeStatus.DISCHARGING -> "DSG"
                com.superdenot.powerguard.domain.model.BatteryChargeStatus.FULL -> if (telemetry.isPowerConnected) "FULL" else "DSG"
                else -> "—"
            }
            setTextViewText(R.id.hud_battery_status, if (compactWidth) "$compactState • $compactPower" else etaText)
            setTextViewText(R.id.hud_metric_line, if (compactWidth) compactMetric else wideMetricLine)
            setTextColor(R.id.hud_battery_percent, palette.foreground)
            setTextColor(R.id.hud_battery_status, if (!compactWidth && etaMetric != null) palette.accent else palette.secondary)
            setTextColor(R.id.hud_metric_line, palette.foreground)
        }
    }

    override fun applyResizeScale(views: RemoteViews, scale: WidgetResizeScale.Scale) {
        WidgetResizeScale.applyTextScaleCapped(views, scale, 31f, 1.55f, R.id.hud_battery_percent)
        WidgetResizeScale.applyViewSizeScale(views, scale, 26, 44, R.id.hud_battery_tank)
        WidgetResizeScale.applyTextScaleCapped(views, scale, 13f, 1.15f, R.id.hud_battery_status)
        WidgetResizeScale.applyTextScaleCapped(views, scale, 11f, 1.15f, R.id.hud_metric_line)
    }
}
