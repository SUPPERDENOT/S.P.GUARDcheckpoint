package com.superdenot.powerguard.ui.widget
import com.superdenot.powerguard.R
import android.appwidget.AppWidgetManager
import android.content.Context
import android.view.View
import android.widget.RemoteViews
class PrecisionTelemetryWidgetProvider : InstrumentWidgetProvider() {
    override fun createRemoteViews(context:Context,snapshot:StoredWidgetSnapshot):RemoteViews =
        createRemoteViews(context,snapshot,AppWidgetManager.INVALID_APPWIDGET_ID,WidgetConfig())
    override fun createRemoteViews(context:Context,snapshot:StoredWidgetSnapshot,appWidgetId:Int,config:WidgetConfig):RemoteViews {
        val t=snapshot.telemetry
        val palette=WidgetStyleResolver.resolve(config,snapshot.palette,t.temperatureCelsius).palette
        val metrics=config.orderedVisibleMetrics()
        val legacy=config.normalized()==WidgetConfig()
        val sparkMetric=config.primarySparklineMetric.takeIf { it in config.visibleMetrics }
            ?: metrics.firstOrNull { it in setOf(WidgetMetric.CURRENT_MA,WidgetMetric.POWER_W,WidgetMetric.TEMPERATURE_C,WidgetMetric.VOLTAGE_V) }
            ?: WidgetMetric.CURRENT_MA
        val spark=WidgetStyleResolver.sparklineSamples(sparkMetric,t).ifEmpty {
            if(sparkMetric==WidgetMetric.CURRENT_MA) t.currentSparklineMa else emptyList()
        }
        val sohInLeadingSlot = legacy || metrics.firstOrNull() == WidgetMetric.SOH_PERCENT
        val textMetrics = if (sohInLeadingSlot) metrics.filterNot { it == WidgetMetric.SOH_PERCENT } else metrics
        return baseViews(context,R.layout.widget_precision_telemetry,snapshot,180f/140f,appWidgetId,config).apply {
            setImageViewResource(R.id.widget_inner_tile,R.drawable.bg_widget_inner_tile)
            applyBackgroundAlpha(this,config,R.id.widget_inner_tile)
            setViewVisibility(R.id.soh_panel,if(sohInLeadingSlot && (legacy || WidgetMetric.SOH_PERCENT in config.visibleMetrics)) View.VISIBLE else View.GONE)
            setImageViewBitmap(R.id.soh_arc,WidgetCanvasRenderer.renderSohArc(t.sohPercent,72,palette))
            setTextViewText(R.id.soh_value,WidgetTelemetryFormatter.sohValue(t.sohPercent))
            setTextViewText(R.id.soh_label,"SOH")
            if(legacy) {
                setTextViewText(R.id.current_value,WidgetTelemetryFormatter.current(t.currentMa))
                setViewVisibility(R.id.current_value,View.VISIBLE)
                setTextViewText(R.id.power_temperature,WidgetTelemetryFormatter.power(t.powerWatt)+" · "+WidgetTelemetryFormatter.temperature(t.temperatureCelsius))
                setViewVisibility(R.id.power_temperature,View.VISIBLE)
            } else {
                setTextViewText(R.id.current_value,textMetrics.firstOrNull()?.let { WidgetTelemetryFormatter.metricValue(it,t) } ?: "")
                setViewVisibility(R.id.current_value,if(textMetrics.isNotEmpty()) View.VISIBLE else View.GONE)
                setTextViewText(R.id.power_temperature,textMetrics.drop(1).joinToString(" · ") { WidgetTelemetryFormatter.metricValue(it,t) })
                setViewVisibility(R.id.power_temperature,if(textMetrics.size>1) View.VISIBLE else View.GONE)
            }
            setImageViewBitmap(R.id.current_sparkline,WidgetCanvasRenderer.renderCurrentSparkline(spark,220,44,palette))
            bindTextColors(this,palette,R.id.soh_value,R.id.soh_label,R.id.current_value,R.id.power_temperature)
            action(this,context,R.id.action_popup_button,R.id.action_popup_background,R.id.action_popup_label,"Cek Pop-Up",
                WidgetDeepLinkContract.Action.POPUP_DETECTOR,REQUEST_POPUP_2X2,palette,118f/28f)
        }
    }
}
