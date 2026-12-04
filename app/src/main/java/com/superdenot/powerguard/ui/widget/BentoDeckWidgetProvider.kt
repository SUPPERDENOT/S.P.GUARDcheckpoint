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
    override fun createRemoteViews(context:Context,snapshot:StoredWidgetSnapshot,appWidgetId:Int):RemoteViews =
        createRemoteViewsForHeight(context,snapshot,appWidgetId,WidgetConfig(),AppWidgetManager.getInstance(context).getAppWidgetOptions(appWidgetId).getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT,Int.MAX_VALUE))
    override fun createRemoteViews(context:Context,snapshot:StoredWidgetSnapshot,appWidgetId:Int,config:WidgetConfig):RemoteViews {
        val h=AppWidgetManager.getInstance(context).getAppWidgetOptions(appWidgetId).getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT,Int.MAX_VALUE)
        return createRemoteViewsForHeight(context,snapshot,appWidgetId,config,h)
    }
    override fun onAppWidgetOptionsChanged(context:Context,manager:AppWidgetManager,id:Int,options:Bundle) {
        super.onAppWidgetOptionsChanged(context,manager,id,options)
        val pending=goAsync()
        CoroutineScope(SupervisorJob()+Dispatchers.IO).launch {
            try { val snap=WidgetSnapshotStore(context).readSnapshot(); val cfg=WidgetConfigStore(context).read(id)
                val h=options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT,Int.MAX_VALUE)
                manager.updateAppWidget(id,createRemoteViewsForHeight(context,snap,id,cfg,h))
            } finally { pending.finish() }
        }
    }
    internal fun createRemoteViewsForHeight(context:Context,snapshot:StoredWidgetSnapshot,minHeightDp:Int):RemoteViews =
        createRemoteViewsForHeight(context,snapshot,AppWidgetManager.INVALID_APPWIDGET_ID,WidgetConfig(),minHeightDp)
    internal fun createRemoteViewsForHeight(context:Context,snapshot:StoredWidgetSnapshot,id:Int,config:WidgetConfig,minHeightDp:Int):RemoteViews =
        if(minHeightDp<COMPACT_HEIGHT_THRESHOLD_DP) TacticalHudWidgetProvider().createRemoteViews(context,snapshot,id,config) else createBentoViews(context,snapshot,id,config)
    override fun createRemoteViews(context:Context,snapshot:StoredWidgetSnapshot):RemoteViews =
        createBentoViews(context,snapshot,AppWidgetManager.INVALID_APPWIDGET_ID,WidgetConfig())
    private fun createBentoViews(context:Context,snapshot:StoredWidgetSnapshot,id:Int,config:WidgetConfig):RemoteViews {
        val t=snapshot.telemetry; val palette=WidgetStyleResolver.resolve(config,snapshot.palette,t.temperatureCelsius).palette
        val metrics=config.orderedVisibleMetrics(); val legacy=config.normalized()==WidgetConfig()
        val bench=WidgetBenchmarkStateResolver.resolve(t.isCharging,t.currentMa,snapshot.benchmark)
        val sohVisible=legacy || WidgetMetric.SOH_PERCENT in config.visibleMetrics
        val sleepVisible=legacy || WidgetMetric.DEEP_SLEEP_PERCENT in config.visibleMetrics
        val fallbackMetrics = metrics.drop(2).filterNot { it == WidgetMetric.SOH_PERCENT || it == WidgetMetric.DEEP_SLEEP_PERCENT }.take(2)
            .ifEmpty { metrics.filterNot { it == WidgetMetric.SOH_PERCENT || it == WidgetMetric.DEEP_SLEEP_PERCENT }.take(2) }
        val bottomMetrics = if (sohVisible || sleepVisible) metrics.filter {
            (it == WidgetMetric.SOH_PERCENT && sohVisible) || (it == WidgetMetric.DEEP_SLEEP_PERCENT && sleepVisible)
        } else fallbackMetrics.take(2)
        return baseViews(context,R.layout.widget_bento_deck,snapshot,280f/164f,id,config).apply {
            listOf(R.id.tile_top_left_background,R.id.tile_top_right_background,R.id.tile_bottom_left_background,R.id.tile_bottom_right_background)
                .forEach { setImageViewResource(it,R.drawable.bg_widget_inner_tile) }
            applyBackgroundAlpha(this,config,R.id.tile_top_left_background,R.id.tile_top_right_background,R.id.tile_bottom_left_background,R.id.tile_bottom_right_background)
            setTextViewText(R.id.bento_current,if(legacy) WidgetTelemetryFormatter.current(t.currentMa) else metrics.take(2).joinToString(" · ") { WidgetTelemetryFormatter.metricValue(it,t) })
            setTextViewText(R.id.bento_power_voltage,if(legacy) WidgetTelemetryFormatter.power(t.powerWatt)+" · "+WidgetTelemetryFormatter.voltage(t.voltageMv) else metrics.drop(2).take(2).joinToString(" · ") { WidgetTelemetryFormatter.metricValue(it,t) })
            setViewVisibility(R.id.bento_power_voltage,if(legacy || metrics.size>2) View.VISIBLE else View.GONE)
            setTextViewText(R.id.bento_charger_rank,bench.title); setTextViewText(R.id.bento_charger_stability,bench.detail)
            setTextViewText(R.id.bento_health_sleep,if(legacy) "SOH "+WidgetTelemetryFormatter.sohValue(t.sohPercent)+" · "+WidgetTelemetryFormatter.sleep(t.sleepPercent)
                else bottomMetrics.joinToString(" · ") { it.label + " " + WidgetTelemetryFormatter.metricValue(it,t) })
            setViewVisibility(R.id.bento_health_sleep,View.VISIBLE)
            setImageViewBitmap(R.id.bento_segmented_progress,WidgetCanvasRenderer.renderSegmentedProgress(t.sohPercent.takeIf { sohVisible },220,12,palette))
            setViewVisibility(R.id.bento_segmented_progress,if(sohVisible) View.VISIBLE else View.GONE)
            setImageViewBitmap(R.id.bento_sleep_progress,WidgetCanvasRenderer.renderSegmentedProgress(t.sleepPercent.takeIf { sleepVisible },220,12,palette))
            setViewVisibility(R.id.bento_sleep_progress,if(sleepVisible) View.VISIBLE else View.GONE)
            bindTextColors(this,palette,R.id.bento_current,R.id.bento_power_voltage,R.id.bento_charger_rank,R.id.bento_charger_stability,R.id.bento_health_sleep)
            action(this,context,R.id.action_popup_button,R.id.action_popup_background,R.id.action_popup_label,"Cek Pop-Up",
                WidgetDeepLinkContract.Action.POPUP_DETECTOR,REQUEST_POPUP_4X2,palette,config,R.id.action_popup_icon,120f/28f)
            action(this,context,R.id.action_charger_button,R.id.action_charger_background,R.id.action_charger_label,"Uji Charger",
                WidgetDeepLinkContract.Action.CHARGER_BENCHMARK,REQUEST_CHARGER_4X2,palette,config,R.id.action_charger_icon,120f/28f)
        }
    }
    private companion object { const val COMPACT_HEIGHT_THRESHOLD_DP=115 }
}
