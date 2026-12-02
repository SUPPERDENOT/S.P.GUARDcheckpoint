package com.superdenot.powerguard.ui.widget

import com.superdenot.powerguard.R

import android.content.Context
import android.widget.RemoteViews

class BentoDeckWidgetProvider : InstrumentWidgetProvider() {
    override fun createRemoteViews(context: Context, snapshot: StoredWidgetSnapshot): RemoteViews {
        val telemetry = snapshot.telemetry
        val benchmark = snapshot.benchmark
        val palette = snapshot.palette
        return baseViews(context, R.layout.widget_bento_deck, snapshot, aspectRatio = 280f / 164f).apply {
            setImageViewBitmap(R.id.tile_top_left_background, WidgetCanvasRenderer.renderTileSurface(palette, wide = true))
            setImageViewBitmap(R.id.tile_top_right_background, WidgetCanvasRenderer.renderTileSurface(palette, wide = true))
            setImageViewBitmap(R.id.tile_bottom_left_background, WidgetCanvasRenderer.renderTileSurface(palette, wide = false))
            setImageViewBitmap(R.id.tile_bottom_right_background, WidgetCanvasRenderer.renderTileSurface(palette, wide = false))

            setTextViewText(R.id.bento_current, WidgetTelemetryFormatter.current(telemetry.currentMa))
            setTextViewText(
                R.id.bento_power_voltage,
                "${WidgetTelemetryFormatter.power(telemetry.powerWatt)} · ${WidgetTelemetryFormatter.voltage(telemetry.voltageMv)}"
            )
            setTextViewText(R.id.bento_charger_rank, WidgetTelemetryFormatter.chargerRank(benchmark))
            setTextViewText(R.id.bento_charger_stability, WidgetTelemetryFormatter.benchmarkStability(benchmark))
            setTextViewText(
                R.id.bento_health_sleep,
                "SOH ${WidgetTelemetryFormatter.sohValue(telemetry.sohPercent)} · ${WidgetTelemetryFormatter.sleep(telemetry.sleepPercent)}"
            )
            setImageViewBitmap(
                R.id.bento_segmented_progress,
                WidgetCanvasRenderer.renderSegmentedProgress(telemetry.sohPercent, 220, 20, palette)
            )
            bindTextColors(
                this, palette,
                R.id.bento_current, R.id.bento_power_voltage, R.id.bento_charger_rank,
                R.id.bento_charger_stability, R.id.bento_health_sleep
            )
            action(
                this, context, R.id.action_popup_button, R.id.action_popup_background, R.id.action_popup_label,
                "Cek Pop-Up", WidgetDeepLinkContract.Action.POPUP_DETECTOR, REQUEST_POPUP_4X2, palette, pillAspectRatio = 120f / 48f
            )
            action(
                this, context, R.id.action_charger_button, R.id.action_charger_background, R.id.action_charger_label,
                "Uji Charger", WidgetDeepLinkContract.Action.CHARGER_BENCHMARK, REQUEST_CHARGER_4X2, palette, pillAspectRatio = 120f / 48f
            )
        }
    }
}
