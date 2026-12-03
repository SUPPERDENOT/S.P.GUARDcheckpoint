package com.superdenot.powerguard.ui.widget

import com.superdenot.powerguard.R
import android.appwidget.AppWidgetManager
import android.content.Context
import android.widget.RemoteViews

class PrecisionTelemetryWidgetProvider : InstrumentWidgetProvider() {
    override fun createRemoteViews(context: Context, snapshot: StoredWidgetSnapshot): RemoteViews =
        createRemoteViews(context, snapshot, AppWidgetManager.INVALID_APPWIDGET_ID, WidgetConfig())

    override fun createRemoteViews(
        context: Context,
        snapshot: StoredWidgetSnapshot,
        appWidgetId: Int,
        config: WidgetConfig
    ): RemoteViews {
        val telemetry = snapshot.telemetry
        val style = WidgetStyleResolver.resolve(config, snapshot.palette, telemetry.temperatureCelsius)
        val palette = style.palette
        val metrics = config.normalized().metricOrder
        val isDefaultOrder = metrics == WidgetConfig().metricOrder
        val primary = if (isDefaultOrder) WidgetMetric.SOH_PERCENT else metrics[0]
        val secondary = if (isDefaultOrder) WidgetMetric.CURRENT_MA else metrics[1]
        val tertiary = if (isDefaultOrder) WidgetMetric.POWER_W else metrics[2]
        val sparkline = WidgetStyleResolver.sparklineSamples(config.primarySparklineMetric, telemetry)
            .ifEmpty {
                if (config.primarySparklineMetric == WidgetMetric.CURRENT_MA) telemetry.currentSparklineMa
                else emptyList()
            }
        return baseViews(
            context, R.layout.widget_precision_telemetry, snapshot, 180f / 140f, appWidgetId, config
        ).apply {
            setImageViewBitmap(R.id.soh_arc, WidgetCanvasRenderer.renderSohArc(telemetry.sohPercent, 72, palette))
            setTextViewText(R.id.soh_value, WidgetTelemetryFormatter.metricValue(primary, telemetry))
            setTextViewText(R.id.soh_label, primary.label)
            setTextViewText(R.id.current_value, WidgetTelemetryFormatter.metricValue(secondary, telemetry))
            setImageViewBitmap(
                R.id.current_sparkline,
                WidgetCanvasRenderer.renderCurrentSparkline(sparkline, 220, 44, palette)
            )
            setTextViewText(
                R.id.power_temperature,
                if (isDefaultOrder) "${WidgetTelemetryFormatter.power(telemetry.powerWatt)} · ${WidgetTelemetryFormatter.temperature(telemetry.temperatureCelsius)}"
                else WidgetTelemetryFormatter.metricValue(tertiary, telemetry)
            )
            bindTextColors(this, palette, R.id.soh_value, R.id.soh_label, R.id.current_value, R.id.power_temperature)
            action(
                this, context, R.id.action_popup_button, R.id.action_popup_background, R.id.action_popup_label,
                "Cek Pop-Up", WidgetDeepLinkContract.Action.POPUP_DETECTOR, REQUEST_POPUP_2X2, palette, 118f / 28f
            )
        }
    }
}
