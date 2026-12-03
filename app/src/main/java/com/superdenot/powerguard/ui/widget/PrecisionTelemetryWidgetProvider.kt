package com.superdenot.powerguard.ui.widget

import com.superdenot.powerguard.R

import android.content.Context
import android.widget.RemoteViews

class PrecisionTelemetryWidgetProvider : InstrumentWidgetProvider() {
    override fun createRemoteViews(context: Context, snapshot: StoredWidgetSnapshot): RemoteViews {
        val telemetry = snapshot.telemetry
        val palette = snapshot.palette
        return baseViews(context, R.layout.widget_precision_telemetry, snapshot, aspectRatio = 180f / 140f).apply {
            setImageViewBitmap(
                R.id.soh_arc,
                WidgetCanvasRenderer.renderSohArc(telemetry.sohPercent, 72, palette)
            )
            setTextViewText(R.id.soh_value, WidgetTelemetryFormatter.sohValue(telemetry.sohPercent))
            setTextViewText(R.id.soh_label, "SOH")
            setTextViewText(R.id.current_value, WidgetTelemetryFormatter.current(telemetry.currentMa))
            setImageViewBitmap(
                R.id.current_sparkline,
                WidgetCanvasRenderer.renderCurrentSparkline(telemetry.currentSparklineMa, 220, 44, palette)
            )
            setTextViewText(
                R.id.power_temperature,
                "${WidgetTelemetryFormatter.power(telemetry.powerWatt)} · ${WidgetTelemetryFormatter.temperature(telemetry.temperatureCelsius)}"
            )
            bindTextColors(this, palette, R.id.soh_value, R.id.soh_label, R.id.current_value, R.id.power_temperature)
            action(
                this, context, R.id.action_popup_button, R.id.action_popup_background, R.id.action_popup_label,
                "Cek Pop-Up", WidgetDeepLinkContract.Action.POPUP_DETECTOR, REQUEST_POPUP_2X2, palette, pillAspectRatio = 118f / 48f
            )
        }
    }
}
