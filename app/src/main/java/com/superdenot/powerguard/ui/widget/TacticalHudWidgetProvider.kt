package com.superdenot.powerguard.ui.widget

import com.superdenot.powerguard.R

import android.content.Context
import android.widget.RemoteViews

class TacticalHudWidgetProvider : InstrumentWidgetProvider() {
    override fun createRemoteViews(context: Context, snapshot: StoredWidgetSnapshot): RemoteViews {
        val telemetry = snapshot.telemetry
        val palette = snapshot.palette
        return baseViews(context, R.layout.widget_tactical_hud, snapshot, aspectRatio = 280f / 72f).apply {
            setTextViewText(
                R.id.telemetry_line_one,
                "${WidgetTelemetryFormatter.current(telemetry.currentMa)} · ${WidgetTelemetryFormatter.power(telemetry.powerWatt)} · ${WidgetTelemetryFormatter.temperature(telemetry.temperatureCelsius)}"
            )
            setTextViewText(R.id.telemetry_line_two, WidgetTelemetryFormatter.sleep(telemetry.sleepPercent))
            bindTextColors(this, palette, R.id.telemetry_line_one, R.id.telemetry_line_two)
            action(
                this, context, R.id.action_popup_button, R.id.action_popup_background, R.id.action_popup_label,
                "Cek Pop-Up", WidgetDeepLinkContract.Action.POPUP_DETECTOR, REQUEST_POPUP_4X1, palette, pillAspectRatio = 67f / 48f
            )
            action(
                this, context, R.id.action_benchmark_button, R.id.action_benchmark_background, R.id.action_benchmark_label,
                "Uji 30d", WidgetDeepLinkContract.Action.CHARGER_BENCHMARK_30D, REQUEST_BENCHMARK_4X1, palette, pillAspectRatio = 67f / 48f
            )
        }
    }
}
