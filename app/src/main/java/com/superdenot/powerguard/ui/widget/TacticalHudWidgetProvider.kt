package com.superdenot.powerguard.ui.widget

import com.superdenot.powerguard.R
import android.appwidget.AppWidgetManager\nimport android.content.Context
import android.widget.RemoteViews

class TacticalHudWidgetProvider : InstrumentWidgetProvider() {
    override fun createRemoteViews(context: Context, snapshot: StoredWidgetSnapshot): RemoteViews =
        createRemoteViews(context, snapshot, AppWidgetManager.INVALID_APPWIDGET_ID, WidgetConfig())

    override fun createRemoteViews(
        context: Context,
        snapshot: StoredWidgetSnapshot,
        appWidgetId: Int,
        config: WidgetConfig
    ): RemoteViews {
        val telemetry = snapshot.telemetry
        val palette = WidgetStyleResolver.resolve(config, snapshot.palette, telemetry.temperatureCelsius).palette
        val metrics = config.normalized().metricOrder
        val isDefaultOrder = metrics == WidgetConfig().metricOrder
        return baseViews(
            context, R.layout.widget_tactical_hud, snapshot, 280f / 72f, appWidgetId, config
        ).apply {
            setTextViewText(
                R.id.telemetry_line_one,
                if (isDefaultOrder) WidgetTelemetryFormatter.compactTelemetryLine(
                    telemetry.currentMa, telemetry.powerWatt, telemetry.temperatureCelsius
                ) else WidgetTelemetryFormatter.metricValue(metrics[0], telemetry)
            )
            setTextViewText(
                R.id.telemetry_line_two,
                if (isDefaultOrder) WidgetTelemetryFormatter.sleep(telemetry.sleepPercent)
                else WidgetTelemetryFormatter.metricValue(metrics[1], telemetry)
            )
            bindTextColors(this, palette, R.id.telemetry_line_one, R.id.telemetry_line_two)
            action(
                this, context, R.id.action_popup_button, R.id.action_popup_background, R.id.action_popup_label,
                "Cek Pop-Up", WidgetDeepLinkContract.Action.POPUP_DETECTOR, REQUEST_POPUP_4X1, palette, 64f / 28f
            )
            action(
                this, context, R.id.action_benchmark_button, R.id.action_benchmark_background, R.id.action_benchmark_label,
                "Uji 30d", WidgetDeepLinkContract.Action.CHARGER_BENCHMARK_30D, REQUEST_BENCHMARK_4X1, palette, 64f / 28f
            )
        }
    }
}
