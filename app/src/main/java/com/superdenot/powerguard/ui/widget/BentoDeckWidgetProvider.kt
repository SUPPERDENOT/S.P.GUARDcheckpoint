package com.superdenot.powerguard.ui.widget

import com.superdenot.powerguard.R
import android.appwidget.AppWidgetManager
import android.content.Context
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class BentoDeckWidgetProvider : InstrumentWidgetProvider() {
    override fun createRemoteViews(
        context: Context,
        snapshot: StoredWidgetSnapshot,
        appWidgetId: Int
    ): RemoteViews = createRemoteViewsForHeight(context, snapshot, appWidgetId, WidgetConfig(),
        AppWidgetManager.getInstance(context).getAppWidgetOptions(appWidgetId)
            .getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, Int.MAX_VALUE))

    override fun createRemoteViews(
        context: Context,
        snapshot: StoredWidgetSnapshot,
        appWidgetId: Int,
        config: WidgetConfig
    ): RemoteViews {
        val minHeightDp = AppWidgetManager.getInstance(context).getAppWidgetOptions(appWidgetId)
            .getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, Int.MAX_VALUE)
        return createRemoteViewsForHeight(context, snapshot, appWidgetId, config, minHeightDp)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val snapshot = WidgetSnapshotStore(context).readSnapshot()
                val config = WidgetConfigStore(context).read(appWidgetId)
                val minHeightDp = newOptions.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, Int.MAX_VALUE)
                appWidgetManager.updateAppWidget(
                    appWidgetId,
                    createRemoteViewsForHeight(context, snapshot, appWidgetId, config, minHeightDp)
                )
            } finally {
                pending.finish()
            }
        }
    }

    internal fun createRemoteViewsForHeight(
        context: Context,
        snapshot: StoredWidgetSnapshot,
        minHeightDp: Int
    ): RemoteViews = createRemoteViewsForHeight(
        context, snapshot, AppWidgetManager.INVALID_APPWIDGET_ID, WidgetConfig(), minHeightDp
    )

    internal fun createRemoteViewsForHeight(
        context: Context,
        snapshot: StoredWidgetSnapshot,
        appWidgetId: Int,
        config: WidgetConfig,
        minHeightDp: Int
    ): RemoteViews = if (minHeightDp < COMPACT_HEIGHT_THRESHOLD_DP) {
        TacticalHudWidgetProvider().createRemoteViews(context, snapshot, appWidgetId, config)
    } else {
        createBentoViews(context, snapshot, appWidgetId, config)
    }

    override fun createRemoteViews(context: Context, snapshot: StoredWidgetSnapshot): RemoteViews =
        createBentoViews(context, snapshot, AppWidgetManager.INVALID_APPWIDGET_ID, WidgetConfig())

    private fun createBentoViews(
        context: Context,
        snapshot: StoredWidgetSnapshot,
        appWidgetId: Int,
        config: WidgetConfig
    ): RemoteViews {
        val telemetry = snapshot.telemetry
        val benchmark = snapshot.benchmark
        val style = WidgetStyleResolver.resolve(config, snapshot.palette, telemetry.temperatureCelsius)
        val palette = style.palette
        val metrics = config.normalized().metricOrder
        val isDefaultOrder = metrics == WidgetConfig().metricOrder
        val benchmarkPresentation = WidgetBenchmarkStateResolver.resolve(telemetry.isCharging, telemetry.currentMa, benchmark)
        return baseViews(
            context, R.layout.widget_bento_deck, snapshot, 280f / 164f, appWidgetId, config
        ).apply {
            setImageViewBitmap(R.id.tile_top_left_background, WidgetCanvasRenderer.renderTileSurface(palette, wide = true))
            setImageViewBitmap(R.id.tile_top_right_background, WidgetCanvasRenderer.renderTileSurface(palette, wide = true))
            setImageViewBitmap(R.id.tile_bottom_left_background, WidgetCanvasRenderer.renderTileSurface(palette, wide = false))
            setImageViewBitmap(R.id.tile_bottom_right_background, WidgetCanvasRenderer.renderTileSurface(palette, wide = false))
            applyBackgroundAlpha(
                this, config, R.id.tile_top_left_background, R.id.tile_top_right_background,
                R.id.tile_bottom_left_background, R.id.tile_bottom_right_background
            )
            setTextViewText(
                R.id.bento_current,
                if (isDefaultOrder) WidgetTelemetryFormatter.current(telemetry.currentMa)
                else WidgetTelemetryFormatter.metricValue(metrics[0], telemetry)
            )
            setTextViewText(
                R.id.bento_power_voltage,
                if (isDefaultOrder) "${WidgetTelemetryFormatter.power(telemetry.powerWatt)} · ${WidgetTelemetryFormatter.voltage(telemetry.voltageMv)}"
                else WidgetTelemetryFormatter.metricValue(metrics[1], telemetry)
            )
            setTextViewText(R.id.bento_charger_rank, benchmarkPresentation.title)
            setTextViewText(R.id.bento_charger_stability, benchmarkPresentation.detail)
            setTextViewText(
                R.id.bento_health_sleep,
                if (isDefaultOrder) "SOH ${WidgetTelemetryFormatter.sohValue(telemetry.sohPercent)} · ${WidgetTelemetryFormatter.sleep(telemetry.sleepPercent)}"
                else WidgetTelemetryFormatter.metricValue(metrics[2], telemetry)
            )
            val sohForProgress = if (isDefaultOrder || metrics[2] == WidgetMetric.SOH_PERCENT) telemetry.sohPercent else null
            setImageViewBitmap(
                R.id.bento_segmented_progress,
                WidgetCanvasRenderer.renderSegmentedProgress(sohForProgress, 220, 20, palette)
            )
            bindTextColors(
                this, palette, R.id.bento_current, R.id.bento_power_voltage, R.id.bento_charger_rank,
                R.id.bento_charger_stability, R.id.bento_health_sleep
            )
            action(
                this, context, R.id.action_popup_button, R.id.action_popup_background, R.id.action_popup_label,
                "Cek Pop-Up", WidgetDeepLinkContract.Action.POPUP_DETECTOR, REQUEST_POPUP_4X2, palette, 120f / 28f
            )
            action(
                this, context, R.id.action_charger_button, R.id.action_charger_background, R.id.action_charger_label,
                "Uji Charger", WidgetDeepLinkContract.Action.CHARGER_BENCHMARK, REQUEST_CHARGER_4X2, palette, 120f / 28f
            )
        }
    }

    private companion object {
        const val COMPACT_HEIGHT_THRESHOLD_DP = 115
    }
}
