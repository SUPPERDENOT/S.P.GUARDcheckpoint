package com.superdenot.powerguard.ui.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.os.Build
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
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
            TacticalHudTier.COMPACT_2X1 -> 9.5f
            TacticalHudTier.MEDIUM_3X1 -> 10.5f
            TacticalHudTier.FULL_4X1 -> 13f
        } * fontFit
        val percentSp = (if (compact) 14f else if (medium) 15f else 21f) * fontFit

        val statusLabel = WidgetTelemetryFormatter.batteryChargeLabel(telemetry)
        val currentText = WidgetTelemetryFormatter.currentForStatus(
            telemetry.currentMa, telemetry.batteryChargeStatus, telemetry.isPowerConnected, compact = compactUnits
        )
        val temperatureText = telemetry.temperatureCelsius?.takeIf { it.isFinite() }?.let {
            if (compactUnits) WidgetTelemetryFormatter.temperatureCompact(it) else WidgetTelemetryFormatter.temperature(it)
        } ?: WidgetTelemetryFormatter.PLACEHOLDER_DASH
        val dash = WidgetTelemetryFormatter.PLACEHOLDER_DASH
        val currentAndTemperature = if (currentText == dash && temperatureText == dash) {
            dash
        } else {
            listOf(currentText, temperatureText).joinToString(" · ")
        }
        val powerText = WidgetTelemetryFormatter.powerForStatus(
            telemetry.powerWatt, telemetry.batteryChargeStatus, telemetry.isPowerConnected, compact = compactUnits
        )
        val voltageText = if (compactUnits) {
            WidgetTelemetryFormatter.voltageCompact(telemetry.voltageMv)
        } else {
            WidgetTelemetryFormatter.voltage(telemetry.voltageMv)
        }
        val powerAndVoltage = if (powerText == dash && voltageText == dash) {
            dash
        } else {
            listOf(powerText, voltageText).joinToString(" · ")
        }

        // Render an ETA only when a numeric estimate exists; "Menghitung…" is not an ETA value.
        val compactEta = WidgetTelemetryFormatter.tacticalHudCompactEta(telemetry)
            ?.takeIf { it.startsWith("~") }
        val fullEta = if (telemetry.batteryChargeStatus == BatteryChargeStatus.CHARGING) {
            WidgetTelemetryFormatter.chargingEta(telemetry).takeIf { it.startsWith("~") }
        } else null
        val etaText = if (compact) compactEta else fullEta

        val statusLine = statusLabel
        val metricLine = powerAndVoltage
        val detailLine = etaText.orEmpty()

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
            setTextViewText(R.id.hud_status_separator, "·")
            setTextViewText(R.id.hud_battery_status_detail, currentAndTemperature)
            setTextViewText(R.id.hud_metric_line, metricLine)
            setTextViewText(R.id.hud_metric_detail, detailLine)
            setTextViewText(R.id.hud_metric_separator, "·")
            setTextViewTextSize(R.id.hud_battery_percent, TypedValue.COMPLEX_UNIT_SP, percentSp)
            setTextViewTextSize(R.id.hud_battery_status, TypedValue.COMPLEX_UNIT_SP, metricSp)
            setTextViewTextSize(R.id.hud_status_separator, TypedValue.COMPLEX_UNIT_SP, metricSp)
            setTextViewTextSize(R.id.hud_battery_status_detail, TypedValue.COMPLEX_UNIT_SP, metricSp)
            setTextViewTextSize(R.id.hud_metric_line, TypedValue.COMPLEX_UNIT_SP, metricSp)
            setTextViewTextSize(R.id.hud_metric_detail, TypedValue.COMPLEX_UNIT_SP, metricSp)
            listOf(
                R.id.hud_battery_percent, R.id.hud_battery_status, R.id.hud_status_separator,
                R.id.hud_battery_status_detail, R.id.hud_metric_line, R.id.hud_metric_separator, R.id.hud_metric_detail
            ).forEach { setTextColor(it, palette.foreground) }

            setViewVisibility(R.id.hud_battery_tank, if (tier == TacticalHudTier.FULL_4X1) View.VISIBLE else View.GONE)
            // Compact 2×1 intentionally removes all three nonessential chrome elements.
            setViewVisibility(R.id.hud_battery_percent, if (compact) View.GONE else View.VISIBLE)
            setViewVisibility(R.id.widget_settings_button, if (compact) View.GONE else View.VISIBLE)
            setViewVisibility(R.id.hud_battery_status_detail, View.VISIBLE)
            val showEta = detailLine.isNotBlank() &&
                telemetry.batteryChargeStatus == BatteryChargeStatus.CHARGING
            setViewVisibility(R.id.hud_metric_detail, if (showEta) View.VISIBLE else View.GONE)
            setViewVisibility(R.id.hud_metric_separator, if (showEta) View.VISIBLE else View.GONE)
            setTextViewTextSize(R.id.widget_settings_button, TypedValue.COMPLEX_UNIT_SP, 20f * fontFit)

            // With Gear hidden in 2×1, return the former 48dp reservation to telemetry.
            setViewPadding(
                R.id.hud_content_row,
                px(8), 0,
                px(if (compact) 8 else 48), 0
            )
            // Compact has no visible leading/trailing controls: make its text column explicitly full-width.
            // Keep the weighted fallback for API levels before RemoteViews.setViewLayoutWidth (API 31).
            if (compact && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                setViewLayoutWidth(
                    R.id.hud_text_column,
                    ViewGroup.LayoutParams.MATCH_PARENT.toFloat(),
                    TypedValue.COMPLEX_UNIT_PX
                )
            }
            // Center the complete content group inside the full-width telemetry slot on every tier.
            setInt(R.id.hud_text_column, "setGravity", Gravity.CENTER)
            listOf(R.id.hud_status_row, R.id.hud_metric_row).forEach {
                setInt(it, "setGravity", Gravity.CENTER)
            }
            listOf(
                R.id.hud_battery_status, R.id.hud_status_separator, R.id.hud_battery_status_detail,
                R.id.hud_metric_line, R.id.hud_metric_separator, R.id.hud_metric_detail
            ).forEach {
                // TextView textAlignment is declared in XML; RemoteViews does not support setTextAlignment reflection.
                setInt(it, "setGravity", Gravity.CENTER)
            }
            // Tank is hidden in 3×1; inset the percentage from the capsule's curved edge.
            setViewPadding(R.id.hud_battery_percent, px(if (medium) 6 else 0), 0, 0, 0)
        }
    }
}
