package com.superdenot.powerguard.ui.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.SystemClock

internal class WidgetRefreshThrottle(private val minimumChargingIntervalMs: Long = 2_500L) {
    private var lastChargingRefreshElapsedRealtime: Long? = null
    init { require(minimumChargingIntervalMs > 0L) }
    @Synchronized fun shouldDispatch(nowElapsedRealtime: Long, isCharging: Boolean, forceImmediate: Boolean = false): Boolean {
        if (!isCharging) { lastChargingRefreshElapsedRealtime = null; return true }
        if (forceImmediate) { lastChargingRefreshElapsedRealtime = nowElapsedRealtime; return true }
        val previous = lastChargingRefreshElapsedRealtime
        if (previous == null || nowElapsedRealtime - previous >= minimumChargingIntervalMs) {
            lastChargingRefreshElapsedRealtime = nowElapsedRealtime
            return true
        }
        return false
    }
}

internal object WidgetRefreshDispatcher {
    internal val providerClasses: List<Class<out InstrumentWidgetProvider>> = listOf(
        PrecisionTelemetryWidgetProvider::class.java,
        TacticalHudWidgetProvider::class.java,
        BentoDeckWidgetProvider::class.java,
        TelemetryMatrixWidgetProvider::class.java
    )
    private fun createProvider(providerClass: Class<out InstrumentWidgetProvider>): InstrumentWidgetProvider = when (providerClass) {
        PrecisionTelemetryWidgetProvider::class.java -> PrecisionTelemetryWidgetProvider()
        TacticalHudWidgetProvider::class.java -> TacticalHudWidgetProvider()
        BentoDeckWidgetProvider::class.java -> BentoDeckWidgetProvider()
        TelemetryMatrixWidgetProvider::class.java -> TelemetryMatrixWidgetProvider()
        else -> error("Unsupported instrument widget provider: ${providerClass.name}")
    }
    private val throttle = WidgetRefreshThrottle()
    fun hasPinnedWidgets(context: Context): Boolean {
        val app = context.applicationContext
        val manager = AppWidgetManager.getInstance(app)
        return providerClasses.any { manager.getAppWidgetIds(ComponentName(app, it)).isNotEmpty() }
    }
    fun refreshAll(context: Context) {
        val app = context.applicationContext
        val isCharging = WidgetSnapshotStore(app).readSnapshot().telemetry.isCharging
        requestRefresh(app, isCharging, forceImmediate = true)
    }

    fun requestRefresh(context: Context, isCharging: Boolean, forceImmediate: Boolean = false) {
        if (!throttle.shouldDispatch(SystemClock.elapsedRealtime(), isCharging, forceImmediate)) return
        val app = context.applicationContext
        val manager = AppWidgetManager.getInstance(app)
        providerClasses.forEach { providerClass ->
            val component = ComponentName(app, providerClass)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isNotEmpty()) {
                createProvider(providerClass).dispatchRefresh(app, manager, ids)
            }
        }
    }

    /** Refreshes one configured widget after its settings Activity saves, without a protected broadcast. */
    fun requestWidgetRefresh(context: Context, component: ComponentName, appWidgetId: Int) {
        val app = context.applicationContext
        val manager = AppWidgetManager.getInstance(app)
        val providerClass = providerClasses.firstOrNull { ComponentName(app, it) == component } ?: return
        if (appWidgetId !in manager.getAppWidgetIds(component)) return
        createProvider(providerClass).dispatchRefresh(app, manager, intArrayOf(appWidgetId))
    }
}
