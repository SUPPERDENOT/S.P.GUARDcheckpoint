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
        var previous = lastChargingRefreshElapsedRealtime
        if (previous != null && nowElapsedRealtime < previous) {
            // SystemClock.elapsedRealtime() resets after reboot.
            lastChargingRefreshElapsedRealtime = null
            previous = null
        }
        if (previous == null || nowElapsedRealtime - previous >= minimumChargingIntervalMs) {
            lastChargingRefreshElapsedRealtime = nowElapsedRealtime
            return true
        }
        return false
    }
}

internal object WidgetRefreshDispatcher {
    internal val providerClasses = listOf(
        PrecisionTelemetryWidgetProvider::class.java,
        TacticalHudWidgetProvider::class.java,
        BentoDeckWidgetProvider::class.java,
        TelemetryMatrixWidgetProvider::class.java
    )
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

    internal fun shouldDispatchAt(nowElapsedRealtime: Long, isCharging: Boolean, forceImmediate: Boolean = false): Boolean =
        throttle.shouldDispatch(nowElapsedRealtime, isCharging, forceImmediate)

    fun requestRefresh(context: Context, isCharging: Boolean, forceImmediate: Boolean = false) {
        if (!shouldDispatchAt(SystemClock.elapsedRealtime(), isCharging, forceImmediate)) return
        val app = context.applicationContext
        val manager = AppWidgetManager.getInstance(app)
        providerClasses.forEach { provider ->
            val component = ComponentName(app, provider)
            val ids = manager.getAppWidgetIds(component)
            app.sendBroadcast(Intent(AppWidgetManager.ACTION_APPWIDGET_UPDATE)
                .setComponent(component)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids))
        }
    }
}
