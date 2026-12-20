package com.superdenot.powerguard.ui.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.os.Build
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import com.superdenot.powerguard.R
import com.superdenot.powerguard.domain.model.BatteryChargeStatus

/** Horizontal-only instrument capsule with compact, medium, and full-width tiers. */
class TacticalHudWidgetProvider : InstrumentWidgetProvider() {
    override val configIntentUsesWidgetDataUri = true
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
        val telemetry = snapshot.telemetry.normalizedForDisplay()
        val palette = WidgetStyleResolver.resolve(effective, snapshot.palette, telemetry.temperatureCelsius).palette
        val widthDp = TacticalHudTierResolver.resolveWidthDp(context, appWidgetId, resizeBaseWidthDp)
        val tier = TacticalHudTierResolver.resolve(widthDp)
        val compact = tier == TacticalHudTier.COMPACT_2X1
        val compactUnits = tier != TacticalHudTier.FULL_4X1
        val medium = tier == TacticalHudTier.MEDIUM_3X1
        val density = context.resources.displayMetrics.density
        fun px(dp: Int) = if (dp == 0) 0 else (dp * density).toInt().coerceAtLeast(1)

        // Keep SP typography accessible while reducing its scale only when a large system fontScale
        // would exceed this fixed 48dp instrument capsule.
        val fontScale = context.resources.configuration.fontScale.coerceAtLeast(1f)
        val fontFit = (1f / fontScale).coerceIn(0.5f, 1f)
        val metricSp = when (tier) {
            TacticalHudTier.COMPACT_2X1 -> 7.5f
            TacticalHudTier.MEDIUM_3X1 -> 8.5f
            TacticalHudTier.FULL_4X1 -> 12f
        } * fontFit
        val percentSp = (if (medium) 15f else 21f) * fontFit

        val statusLabel = if (compact) {
            WidgetTelemetryFormatter.tacticalHudCompactStatus(telemetry)
        } else {
            WidgetTelemetryFormatter.batteryChargeLabel(telemetry)
        }
        val currentAndTemperature = if (compact) {
            WidgetTelemetryFormatter.tacticalHudCompactCurrentAndTemperature(telemetry)
        } else {
            listOf(
                WidgetTelemetryFormatter.currentForStatus(
                    telemetry.currentMa, telemetry.batteryChargeStatus, telemetry.isPowerConnected, compact = compactUnits
                ),
                telemetry.temperatureCelsius?.takeIf { it.isFinite() }?.let { if (compactUnits) WidgetTelemetryFormatter.temperatureCompact(it) else WidgetTelemetryFormatter.temperature(it) }
                    ?: "— °C"
            ).joinToString(" · ")
        }
        val powerAndVoltage = if (compact) {
            WidgetTelemetryFormatter.tacticalHudCompactPowerAndVoltage(telemetry)
        } else {
            listOf(
                WidgetTelemetryFormatter.powerForStatus(
                    telemetry.powerWatt, telemetry.batteryChargeStatus, telemetry.isPowerConnected, compact = compactUnits
                ),
                if (compactUnits) WidgetTelemetryFormatter.voltageCompact(telemetry.voltageMv) else WidgetTelemetryFormatter.voltage(telemetry.voltageMv)
            ).joinToString(" · ")
        }

        val compactEta = WidgetTelemetryFormatter.tacticalHudCompactEta(telemetry)
        val fullEta = when (telemetry.batteryChargeStatus) {
            BatteryChargeStatus.DISCHARGING -> WidgetTelemetryFormatter.batteryEta(telemetry).takeIf { it.startsWith("~") && it != "~..." }
            else -> WidgetTelemetryFormatter.chargingEta(telemetry).takeIf { it.startsWith("~") && it != "~..." }
        }
        val etaText = if (compact) compactEta else fullEta
        val metricFallback = if (tier == TacticalHudTier.FULL_4X1 && etaText == null) {
            telemetry.sohPercent?.takeIf { it.isFinite() && it in 0f..100f }
                ?.let { "SOH ${it.toInt()}%" }
        } else null

        val statusLine = if (compact) {
            listOf(statusLabel, currentAndTemperature).joinToString(" · ")
        } else statusLabel
        val metricLine = if (compact) {
            listOfNotNull(powerAndVoltage, etaText).joinToString(" · ")
        } else powerAndVoltage
        val detailLine = etaText ?: metricFallback.orEmpty()

        val tankWidth = if (medium) 11 else 14
        val tankHeight = if (medium) 20 else 26
        val tankBitmap = WidgetTankGaugeRenderer.render(
            px(tankWidth), px(tankHeight), telemetry.batteryPercent?.toFloat(),
            resolveWidgetBatteryRingColor(telemetry.temperatureCelsius, telemetry.batteryChargeStatus, palette.accent),
            palette.instrumentGaugeOutline(), density, cornerRadiusDp = 3f, strokeWidthDp = 1.5f
        )

        return baseViews(context, R.layout.widget_tactical_hud, snapshot, 250f / 48f, appWidgetId, effective).apply {
            setImageViewBitmap(R.id.hud_battery_tank, tankBitmap)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                setViewLayoutWidth(R.id.hud_battery_tank, tankWidth.toFloat(), TypedValue.COMPLEX_UNIT_DIP)
                setViewLayoutHeight(R.id.hud_battery_tank, tankHeight.toFloat(), TypedValue.COMPLEX_UNIT_DIP)
            }
            setTextViewText(R.id.hud_battery_percent, WidgetTelemetryFormatter.batteryPercentText(telemetry.batteryPercent))
            setTextViewText(R.id.hud_battery_status, statusLine)
            setTextViewText(R.id.hud_battery_status_detail, currentAndTemperature)
            setTextViewText(R.id.hud_metric_line, metricLine)
            setTextViewText(R.id.hud_metric_detail, if (compact) "" else detailLine)
            setTextViewTextSize(R.id.hud_battery_percent, TypedValue.COMPLEX_UNIT_SP, percentSp)
            setTextViewTextSize(R.id.hud_battery_status, TypedValue.COMPLEX_UNIT_SP, metricSp)
            setTextViewTextSize(R.id.hud_battery_status_detail, TypedValue.COMPLEX_UNIT_SP, metricSp)
            setTextViewTextSize(R.id.hud_metric_line, TypedValue.COMPLEX_UNIT_SP, metricSp)
            setTextViewTextSize(R.id.hud_metric_detail, TypedValue.COMPLEX_UNIT_SP, metricSp)
            listOf(
                R.id.hud_battery_percent, R.id.hud_battery_status, R.id.hud_battery_status_detail,
                R.id.hud_metric_line, R.id.hud_metric_detail
            ).forEach { setTextColor(it, palette.foreground) }

            setViewVisibility(R.id.hud_battery_tank, if (tier == TacticalHudTier.FULL_4X1) View.VISIBLE else View.GONE)
            setViewVisibility(R.id.hud_battery_percent, if (compact) View.GONE else View.VISIBLE)
            setViewVisibility(R.id.widget_settings_button, if (compact) View.GONE else View.VISIBLE)
            setViewVisibility(R.id.hud_battery_status_detail, if (compact) View.GONE else View.VISIBLE)
            setViewVisibility(R.id.hud_metric_detail, if (compact) View.GONE else View.VISIBLE)
            setTextViewTextSize(R.id.widget_settings_button, TypedValue.COMPLEX_UNIT_SP, 20f * fontFit)

            // A hidden Gear must not reserve any width in 2×1; the content consumes the full capsule.
            setViewPadding(
                R.id.hud_content_row,
                px(if (compact) 4 else 8), 0,
                px(if (compact) 0 else 40), 0
            )
        }
    }
}
