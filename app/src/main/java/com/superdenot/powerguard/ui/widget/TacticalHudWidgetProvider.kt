package com.superdenot.powerguard.ui.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.graphics.Paint
import android.graphics.Typeface
import android.os.Build
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.RemoteViews
import com.superdenot.powerguard.R
import com.superdenot.powerguard.domain.model.BatteryChargeStatus

/** Horizontal-only one-row instrument capsule with three calibrated width tiers. */
class TacticalHudWidgetProvider : InstrumentWidgetProvider() {
    override val configIntentUsesWidgetDataUri = true
    override val resizeBaseWidthDp = 260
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
        val palette = WidgetStyleResolver.resolve(
            effective, snapshot.palette, telemetry.temperatureCelsius
        ).palette
        val options = if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            AppWidgetManager.getInstance(context).getAppWidgetOptions(appWidgetId)
        } else android.os.Bundle.EMPTY

        val minWidth = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0)
        val maxWidth = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 0)
        // HiOS may report landscape width in MAX_WIDTH while portrait MIN_WIDTH is the active strip.
        val activeWidth = if (minWidth > 0) minWidth else maxWidth
        val resolvedWidth = activeWidth.takeIf { it > 0 } ?: 260
        val small = resolvedWidth < 185
        val medium = resolvedWidth in 185..259
        val large = !small && !medium

        val density = context.resources.displayMetrics.density
        fun px(dp: Int): Int = (dp * density).toInt().coerceAtLeast(1)

        val tankWidth = if (medium) 11 else 14
        val tankHeight = if (medium) 20 else 26
        val percentTextSize = if (medium) 15f else 21f
        val compactUnits = small || medium
        val line1TextSize = when {
            small -> 13f
            medium -> 13.5f
            else -> 12.5f
        }
        val line2TextSize = when { small -> 12.5f; medium -> 10.5f; else -> 12f }
        val etaTextSize = if (compactUnits) 10.5f else 11f
        val line1ScaleX = when {
            small -> 0.8f
            medium -> 0.7f
            else -> 0.9f
        }

        val status = WidgetTelemetryFormatter.batteryChargeLabel(telemetry)
        val compactStatus = when (status) {
            "Charging" -> "Chg."
            "Discharging" -> "Disch."
            "Not Charging" -> "Not Chg."
            else -> status
        }
        val current = WidgetTelemetryFormatter.currentForStatus(
            telemetry.currentMa, telemetry.batteryChargeStatus, telemetry.isPowerConnected, compactUnits
        )
        val temperature = if (compactUnits) {
            WidgetTelemetryFormatter.temperatureCompact(telemetry.temperatureCelsius)
        } else {
            WidgetTelemetryFormatter.temperature(telemetry.temperatureCelsius)
        }

        // Prefer the full status label; abbreviate only when the measured line cannot fit its tier.
        val startInset = if (small) 14 else if (medium) 10 else 8
        val endInset = if (small) 14 else 48
        val leadingContent = when {
            small -> 0
            medium -> 38
            else -> tankWidth + 5 + 30 + 12
        }
        val textMargins = when {
            small -> 0
            medium -> 4
            else -> 14
        }
        val availableWidthPx = px(
            (resolvedWidth - startInset - endInset - leadingContent - textMargins).coerceAtLeast(1)
        )
        val line1Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = line1TextSize * density
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
        }
        val fullStatusLine = "$status • $current • $temperature"
        val statusFits = line1Paint.measureText(fullStatusLine) * line1ScaleX <= availableWidthPx
        val line1 = "${if (statusFits) status else compactStatus} • $current • $temperature"

        val power = WidgetTelemetryFormatter.powerForStatus(
            telemetry.powerWatt, telemetry.batteryChargeStatus, telemetry.isPowerConnected, compactUnits
        )
        val voltage = if (compactUnits) {
            WidgetTelemetryFormatter.voltageCompact(telemetry.voltageMv)
        } else {
            WidgetTelemetryFormatter.voltage(telemetry.voltageMv)
        }
        val line2 = "$power • $voltage"
        val activelyCharging = telemetry.isChargingStatusAvailable &&
            telemetry.batteryChargeStatus == BatteryChargeStatus.CHARGING
        val eta = if (activelyCharging) {
            WidgetTelemetryFormatter.chargingEta(telemetry).removeSuffix(" penuh")
        } else null

        return baseViews(
            context, R.layout.widget_tactical_hud, snapshot, 260f / 48f, appWidgetId, effective
        ).apply {
            setImageViewBitmap(
                R.id.hud_battery_tank,
                WidgetTankGaugeRenderer.render(
                    px(tankWidth), px(tankHeight), telemetry.batteryPercent?.toFloat(),
                    resolveWidgetBatteryRingColor(
                        telemetry.temperatureCelsius, telemetry.batteryChargeStatus, palette.accent
                    ),
                    palette.instrumentGaugeOutline(), density,
                    cornerRadiusDp = 3f, strokeWidthDp = 1.5f
                )
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                setViewLayoutWidth(R.id.hud_battery_tank, tankWidth.toFloat(), TypedValue.COMPLEX_UNIT_DIP)
                setViewLayoutHeight(R.id.hud_battery_tank, tankHeight.toFloat(), TypedValue.COMPLEX_UNIT_DIP)
            }

            setTextViewText(R.id.hud_battery_percent, WidgetTelemetryFormatter.batteryPercentText(telemetry.batteryPercent))
            setTextViewText(R.id.hud_battery_status, line1)
            setTextViewText(R.id.hud_metric_line, line2)
            setTextViewText(R.id.hud_metric_separator, " • ")
            setTextViewText(R.id.hud_eta, eta.orEmpty())

            setTextViewTextSize(R.id.hud_battery_percent, TypedValue.COMPLEX_UNIT_DIP, percentTextSize)
            setTextViewTextSize(R.id.hud_battery_status, TypedValue.COMPLEX_UNIT_DIP, line1TextSize)
            setTextViewTextSize(R.id.hud_metric_line, TypedValue.COMPLEX_UNIT_DIP, line2TextSize)
            setTextViewTextSize(R.id.hud_metric_separator, TypedValue.COMPLEX_UNIT_DIP, line2TextSize)
            setTextViewTextSize(R.id.hud_eta, TypedValue.COMPLEX_UNIT_DIP, etaTextSize)

            val refreshScanning = effective.cardTapAction == WidgetCardTapAction.REFRESH_WIDGET &&
                WidgetManualRefreshFeedback.phase(context, appWidgetId) == RefreshPhase.SCANNING
            val metricColor = if (refreshScanning) palette.accent else palette.foreground
            setTextColor(R.id.hud_battery_percent, metricColor)
            setTextColor(R.id.hud_battery_status, metricColor)
            setTextColor(R.id.hud_metric_line, metricColor)
            setTextColor(R.id.hud_metric_separator, metricColor)
            setTextColor(R.id.hud_eta, metricColor)

            setViewVisibility(R.id.hud_battery_tank, if (large) View.VISIBLE else View.GONE)
            setViewVisibility(R.id.hud_battery_percent, if (small) View.GONE else View.VISIBLE)
            setViewVisibility(R.id.widget_settings_button, if (small) View.GONE else View.VISIBLE)
            setViewVisibility(R.id.hud_battery_status, View.VISIBLE)
            setViewVisibility(R.id.hud_metric_row, View.VISIBLE)
            setViewVisibility(R.id.hud_metric_separator, if (activelyCharging) View.VISIBLE else View.GONE)
            setViewVisibility(R.id.hud_eta, if (activelyCharging) View.VISIBLE else View.GONE)

            setTextViewTextSize(
                R.id.widget_settings_button, TypedValue.COMPLEX_UNIT_DIP, if (medium) 16f else 20f
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                setViewLayoutWidth(R.id.widget_settings_button, 48f, TypedValue.COMPLEX_UNIT_DIP)
                setViewLayoutHeight(R.id.widget_settings_button, 48f, TypedValue.COMPLEX_UNIT_DIP)
            }
            setViewPadding(R.id.widget_settings_button, 0, 0, 0, 0)
            setViewPadding(R.id.hud_content_row, px(startInset), 0, px(endInset), 0)

            setFloat(R.id.hud_battery_status, "setTextScaleX", line1ScaleX)
            setFloat(R.id.hud_metric_line, "setTextScaleX", when { small -> 0.8f; medium -> 0.75f; else -> 0.95f })
            setFloat(R.id.hud_metric_separator, "setTextScaleX", 1f)
            setFloat(R.id.hud_eta, "setTextScaleX", when { small -> 0.85f; medium -> 0.8f; else -> 1f })

            setInt(R.id.hud_battery_status, "setGravity", Gravity.CENTER)
            setInt(R.id.hud_text_column, "setGravity", Gravity.CENTER)
            setInt(R.id.hud_metric_row, "setGravity", Gravity.CENTER)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                setViewLayoutMargin(
                    R.id.hud_battery_tank, RemoteViews.MARGIN_END,
                    if (large) 5f else 0f, TypedValue.COMPLEX_UNIT_DIP
                )
                setViewLayoutMargin(
                    R.id.hud_battery_percent, RemoteViews.MARGIN_END,
                    if (medium) 6f else if (large) 12f else 0f, TypedValue.COMPLEX_UNIT_DIP
                )
                setViewLayoutMargin(
                    R.id.hud_text_column, RemoteViews.MARGIN_START,
                    if (small) 0f else if (medium) 2f else 4f, TypedValue.COMPLEX_UNIT_DIP
                )
                setViewLayoutMargin(
                    R.id.hud_text_column, RemoteViews.MARGIN_END,
                    if (small) 0f else if (medium) 2f else 10f, TypedValue.COMPLEX_UNIT_DIP
                )
                setViewLayoutMargin(
                    R.id.hud_metric_row, RemoteViews.MARGIN_TOP,
                    if (small || medium) 2f else 0f, TypedValue.COMPLEX_UNIT_DIP
                )
                setViewLayoutMargin(R.id.widget_settings_button, RemoteViews.MARGIN_END, 0f, TypedValue.COMPLEX_UNIT_DIP)
            }
        }
    }
}