package com.superdenot.powerguard.ui.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.os.SystemClock
import android.util.Log

internal const val WIDGET_DIAGNOSTICS_TAG = "PowerGuardWidget"

internal fun widgetDiagnosticExceptionType(error: Throwable): String =
    error.javaClass.simpleName.ifBlank { "UnknownException" }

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
        requestRefresh(app, isCharging, forceImmediate = true, source = "refresh_all")
    }

    fun requestRefresh(
        context: Context,
        isCharging: Boolean,
        forceImmediate: Boolean = false,
        source: String = "unspecified"
    ) {
        val elapsed = SystemClock.elapsedRealtime()
        val shouldDispatch = throttle.shouldDispatch(elapsed, isCharging, forceImmediate)
        if (!shouldDispatch) {
            WidgetDiagnosticsBuffer.recordAction("dispatch_throttle_blocked", "source" to source, "result" to "BLOCK", "forceImmediate" to forceImmediate, "isCharging" to isCharging)
            widgetDiagnosticInfo(WIDGET_DIAGNOSTICS_TAG, "elapsedRealtime=$elapsed source=$source forceImmediate=$forceImmediate throttle=BLOCK isCharging=$isCharging appWidgetIds=[]")
            return
        }
        val app = context.applicationContext
        val manager = AppWidgetManager.getInstance(app)
        val dispatchedTargets = mutableListOf<String>()
        providerClasses.forEach { providerClass ->
            val component = ComponentName(app, providerClass)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isNotEmpty()) {
                dispatchedTargets += "${providerClass.simpleName}:${ids.contentToString()}"
                createProvider(providerClass).dispatchRefresh(app, manager, ids)
            }
        }
        WidgetDiagnosticsBuffer.recordAction("dispatch_requested", "source" to source, "result" to "ALLOW", "forceImmediate" to forceImmediate, "isCharging" to isCharging)
        widgetDiagnosticInfo(WIDGET_DIAGNOSTICS_TAG, "elapsedRealtime=${SystemClock.elapsedRealtime()} source=$source forceImmediate=$forceImmediate throttle=ALLOW appWidgetIds=${dispatchedTargets.joinToString("|").ifEmpty { "[]" }}")
    }

    /** Refreshes one configured widget after its settings Activity saves, without a protected broadcast. */
    fun requestWidgetRefresh(context: Context, component: ComponentName, appWidgetId: Int) {
        val app = context.applicationContext
        val manager = AppWidgetManager.getInstance(app)
        val providerClass = providerClasses.firstOrNull { ComponentName(app, it) == component }
        if (providerClass == null) {
            widgetDiagnosticInfo(
                WIDGET_DIAGNOSTICS_TAG,
                "elapsedRealtime=${SystemClock.elapsedRealtime()} event=unknown_provider component=${component.flattenToShortString()} appWidgetId=$appWidgetId"
            )
            return
        }
        if (appWidgetId !in manager.getAppWidgetIds(component)) {
            widgetDiagnosticInfo(
                WIDGET_DIAGNOSTICS_TAG,
                "elapsedRealtime=${SystemClock.elapsedRealtime()} event=widget_not_pinned component=${component.flattenToShortString()} appWidgetId=$appWidgetId"
            )
            return
        }
        createProvider(providerClass).dispatchRefresh(app, manager, intArrayOf(appWidgetId))
    }
}
