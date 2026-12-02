package com.superdenot.powerguard.ui.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent

/**
 * Requests an immediate refresh only after an observed foreground-UI snapshot write.
 * The explicit broadcasts carry installed IDs and never schedule future work.
 */
internal object WidgetRefreshDispatcher {
    internal val providerClasses = listOf(
        PrecisionTelemetryWidgetProvider::class.java,
        TacticalHudWidgetProvider::class.java,
        BentoDeckWidgetProvider::class.java
    )

    fun requestRefresh(context: Context) {
        val appContext = context.applicationContext
        val manager = AppWidgetManager.getInstance(appContext)
        providerClasses.forEach { provider ->
            val component = ComponentName(appContext, provider)
            val ids = manager.getAppWidgetIds(component)
            val intent = Intent(AppWidgetManager.ACTION_APPWIDGET_UPDATE)
                .setComponent(component)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
            appContext.sendBroadcast(intent)
        }
    }
}
