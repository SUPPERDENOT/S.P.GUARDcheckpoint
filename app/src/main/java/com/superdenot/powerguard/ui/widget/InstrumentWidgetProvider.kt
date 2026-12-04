package com.superdenot.powerguard.ui.widget

import com.superdenot.powerguard.R

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

abstract class InstrumentWidgetProvider : AppWidgetProvider() {
    final override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                WidgetTelemetryObserver.ensureStarted(context)
                val snapshot = WidgetSnapshotStore(context).readSnapshot()
                val configs = WidgetConfigStore(context)
                appWidgetIds.forEach { id ->
                    val config = configs.read(id)
                    appWidgetManager.updateAppWidget(id, createRemoteViews(context, snapshot, id, config))
                }
            } finally {
                pending.finish()
            }
        }
    }

    final override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                WidgetConfigStore(context).delete(appWidgetIds)
            } finally {
                WidgetTelemetryObserver.stopIfNoWidgets(context)
                pending.finish()
            }
        }
    }

    final override fun onDisabled(context: Context) {
        super.onDisabled(context)
        WidgetTelemetryObserver.stopIfNoWidgets(context)
    }

    internal abstract fun createRemoteViews(
        context: Context,
        snapshot: StoredWidgetSnapshot
    ): RemoteViews

    internal open fun createRemoteViews(
        context: Context,
        snapshot: StoredWidgetSnapshot,
        appWidgetId: Int
    ): RemoteViews = createRemoteViews(context, snapshot)

    internal open fun createRemoteViews(
        context: Context,
        snapshot: StoredWidgetSnapshot,
        appWidgetId: Int,
        config: WidgetConfig
    ): RemoteViews = createRemoteViews(context, snapshot, appWidgetId)

    protected fun baseViews(
        context: Context,
        layoutId: Int,
        snapshot: StoredWidgetSnapshot,
        aspectRatio: Float
    ): RemoteViews = baseViews(
        context, layoutId, snapshot, aspectRatio,
        AppWidgetManager.INVALID_APPWIDGET_ID, WidgetConfig()
    )

    protected fun baseViews(
        context: Context,
        layoutId: Int,
        snapshot: StoredWidgetSnapshot,
        aspectRatio: Float,
        appWidgetId: Int,
        config: WidgetConfig
    ): RemoteViews {
        val style = WidgetStyleResolver.resolve(config, snapshot.palette, snapshot.telemetry.temperatureCelsius)
        val height = (256f / aspectRatio.coerceAtLeast(1f)).toInt().coerceIn(64, 256)
        return RemoteViews(context.packageName, layoutId).apply {
            setImageViewResource(R.id.widget_surface, R.drawable.bg_widget_outer_shell)
            setInt(R.id.widget_surface, "setImageAlpha", style.backgroundAlpha)
            setImageViewBitmap(
                R.id.widget_bezel,
                WidgetBezelRenderer.render(256, height, style.bezelColor, context.resources.displayMetrics.density)
            )
            setViewVisibility(R.id.widget_bezel, if (style.showOuterBezel) View.VISIBLE else View.GONE)
            setImageViewBitmap(R.id.widget_text_shadow, WidgetTextShadowRenderer.render(256, height, style.palette.isDark))
            setViewVisibility(R.id.widget_text_shadow, if (config.backgroundOpacityPercent < 50) View.VISIBLE else View.GONE)
            setTextViewText(R.id.widget_settings_button, "⚙")
            setOnClickPendingIntent(
                R.id.widget_settings_button,
                createConfigPendingIntent(context, appWidgetId)
            )
            if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                setOnClickPendingIntent(
                    R.id.widget_root,
                    WidgetDeepLinkContract.createPendingIntent(context, config.cardTapAction.toAction(), REQUEST_CARD_TAP_BASE + appWidgetId)
                )
            }
        }
    }

    protected fun applyBackgroundAlpha(views: RemoteViews, config: WidgetConfig, vararg viewIds: Int) {
        val alpha = config.normalized().backgroundOpacityPercent * 255 / 100
        viewIds.forEach { views.setInt(it, "setImageAlpha", alpha) }
    }

    protected fun action(
        views: RemoteViews,
        context: Context,
        containerId: Int,
        backgroundId: Int,
        labelId: Int,
        label: String,
        action: WidgetDeepLinkContract.Action,
        requestCode: Int,
        palette: WidgetPalette,
        config: WidgetConfig,
        iconId: Int,
        pillAspectRatio: Float
    ) {
        val style = WidgetStyleResolver.resolve(config, palette, null)
        val density = context.resources.displayMetrics.density
        val width = (28f * pillAspectRatio * density).toInt().coerceAtLeast(24)
        val height = (28f * density).toInt().coerceAtLeast(20)
        views.setImageViewBitmap(backgroundId, WidgetActionPillRenderer.render(width, height, style, density))
        views.setTextViewText(labelId, label)
        views.setTextColor(labelId, style.actionPillContent)
        views.setTextViewTextSize(labelId, TypedValue.COMPLEX_UNIT_SP, 10.5f)
        views.setInt(iconId, "setColorFilter", style.actionPillContent)
        views.setContentDescription(containerId, label)
        views.setOnClickPendingIntent(
            containerId,
            WidgetDeepLinkContract.createPendingIntent(context, action, requestCode)
        )
    }

    protected fun bindTextColors(views: RemoteViews, palette: WidgetPalette, vararg viewIds: Int) {
        viewIds.forEach { views.setTextColor(it, palette.foreground) }
    }

    private fun createConfigPendingIntent(context: Context, appWidgetId: Int): PendingIntent {
        val intent = Intent(context, WidgetConfigActivity::class.java)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            .putExtra(WidgetConfigActivity.EXTRA_REOPEN, true)
        return PendingIntent.getActivity(
            context,
            REQUEST_CONFIG_BASE + appWidgetId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        const val REQUEST_POPUP_2X2 = 2101
        const val REQUEST_POPUP_4X1 = 4101
        const val REQUEST_BENCHMARK_4X1 = 4102
        const val REQUEST_POPUP_4X2 = 4201
        const val REQUEST_CHARGER_4X2 = 4202
        private const val REQUEST_CONFIG_BASE = 520000
        private const val REQUEST_CARD_TAP_BASE = 530000
    }
}

private fun WidgetCardTapAction.toAction(): WidgetDeepLinkContract.Action = when (this) {
    WidgetCardTapAction.OVERVIEW -> WidgetDeepLinkContract.Action.OVERVIEW
    WidgetCardTapAction.CHARGING -> WidgetDeepLinkContract.Action.CHARGING
    WidgetCardTapAction.ANALYSIS -> WidgetDeepLinkContract.Action.ANALYSIS
    WidgetCardTapAction.POPUP_CHECK -> WidgetDeepLinkContract.Action.POPUP_DETECTOR
    WidgetCardTapAction.CHARGER_30D -> WidgetDeepLinkContract.Action.CHARGER_BENCHMARK_30D
}
