package com.superdenot.powerguard.ui.widget
import com.superdenot.powerguard.R
import android.appwidget.AppWidgetManager
import android.content.Context
import android.view.View
import android.widget.RemoteViews
class TacticalHudWidgetProvider : InstrumentWidgetProvider() {
    override fun createRemoteViews(context:Context,snapshot:StoredWidgetSnapshot):RemoteViews =
        createRemoteViews(context,snapshot,AppWidgetManager.INVALID_APPWIDGET_ID,WidgetConfig())
    override fun createRemoteViews(context:Context,snapshot:StoredWidgetSnapshot,appWidgetId:Int,config:WidgetConfig):RemoteViews {
        val t=snapshot.telemetry
        val palette=WidgetStyleResolver.resolve(config,snapshot.palette,t.temperatureCelsius).palette
        val metrics=config.orderedVisibleMetrics()
        val legacy=config.normalized()==WidgetConfig()
        val line1=if(legacy) WidgetTelemetryFormatter.compactTelemetryLine(t.currentMa,t.powerWatt,t.temperatureCelsius)
            else metrics.take(3).joinToString(" · ") { WidgetTelemetryFormatter.metricValue(it,t) }
        val line2=if(legacy) WidgetTelemetryFormatter.sleep(t.sleepPercent)
            else metrics.drop(3).joinToString(" · ") { WidgetTelemetryFormatter.metricValue(it,t) }
        return baseViews(context,R.layout.widget_tactical_hud,snapshot,280f/72f,appWidgetId,config).apply {
            setImageViewResource(R.id.widget_inner_tile,R.drawable.bg_widget_inner_tile)
            applyBackgroundAlpha(this,config,R.id.widget_inner_tile)
            setTextViewText(R.id.telemetry_line_one,line1); setTextViewText(R.id.telemetry_line_two,line2)
            setViewVisibility(R.id.telemetry_line_two,if(line2.isBlank()) View.GONE else View.VISIBLE)
            bindTextColors(this,palette,R.id.telemetry_line_one,R.id.telemetry_line_two)
            action(this,context,R.id.action_popup_button,R.id.action_popup_background,R.id.action_popup_label,"Cek Pop-Up",
                WidgetDeepLinkContract.Action.POPUP_DETECTOR,REQUEST_POPUP_4X1,palette,config,R.id.action_popup_icon,64f/28f)
            action(this,context,R.id.action_benchmark_button,R.id.action_benchmark_background,R.id.action_benchmark_label,"Uji 30d",
                WidgetDeepLinkContract.Action.CHARGER_BENCHMARK_30D,REQUEST_BENCHMARK_4X1,palette,config,R.id.action_benchmark_icon,64f/28f)
        }
    }
}
