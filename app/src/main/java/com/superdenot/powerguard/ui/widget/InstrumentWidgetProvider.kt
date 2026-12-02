package com.superdenot.powerguard.ui.widget

import com.superdenot.powerguard.R

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews

abstract class InstrumentWidgetProvider : AppWidgetProvider() {
    final override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        WidgetTelemetryObserver.ensureStarted(context)
        val snapshot = WidgetSnapshotStore(context).readSnapshot()
        appWidgetIds.forEach { id ->
            appWidgetManager.updateAppWidget(id, createRemoteViews(context, snapshot, id))
        }
    }

    final override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        WidgetTelemetryObserver.stopIfNoWidgets(context)
    }

    final override fun onDisabled(context: Context) {
        super.onDisabled(context)
        WidgetTelemetryObserver.stopIfNoWidgets(context)
    }

    internal abstract fun createRemoteViews(
        context: Context,
        snapshot: StoredWidgetSnapshot
    ): RemoteViews

    /** Allows a provider to select a responsive RemoteViews layout for a specific widget ID. */
    internal open fun createRemoteViews(
        context: Context,
        snapshot: StoredWidgetSnapshot,
        appWidgetId: Int
    ): RemoteViews = createRemoteViews(context, snapshot)

    protected fun baseViews(
        context: Context,
        layoutId: Int,
        snapshot: StoredWidgetSnapshot,
        aspectRatio: Float
    ) = RemoteViews(context.packageName, layoutId).apply {
        setImageViewBitmap(
            R.id.widget_surface,
            WidgetCanvasRenderer.renderWidgetSurface(snapshot.palette, aspectRatio)
        )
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
        pillAspectRatio: Float
    ) {
        views.setImageViewBitmap(backgroundId, WidgetCanvasRenderer.renderPillBackground(palette, pillAspectRatio))
        views.setTextViewText(labelId, label)
        views.setTextColor(labelId, palette.accentForeground)
        views.setContentDescription(containerId, label)
        views.setOnClickPendingIntent(
            containerId,
            WidgetDeepLinkContract.createPendingIntent(context, action, requestCode)
        )
    }

    protected fun bindTextColors(views: RemoteViews, palette: WidgetPalette, vararg viewIds: Int) {
        viewIds.forEach { views.setTextColor(it, palette.foreground) }
    }

    companion object {
        const val REQUEST_POPUP_2X2 = 2101
        const val REQUEST_POPUP_4X1 = 4101
        const val REQUEST_BENCHMARK_4X1 = 4102
        const val REQUEST_POPUP_4X2 = 4201
        const val REQUEST_CHARGER_4X2 = 4202
    }
}
