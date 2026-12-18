package com.superdenot.powerguard.ui.widget

import com.superdenot.powerguard.R
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import com.superdenot.powerguard.data.repository.BatteryCurrentScaleSettings
import com.superdenot.powerguard.domain.engine.BatteryMonitorEngine
import android.os.Bundle
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import java.util.concurrent.atomic.AtomicBoolean

/** Initial/reboot fallback: sample Android directly only when the persisted widget cache lacks sensor telemetry. */
internal fun isWidgetSensorSnapshotFresh(
    updatedAtMillis: Long,
    nowMillis: Long = System.currentTimeMillis(),
    maxAgeMillis: Long = 15_000L
): Boolean {
    val ageMillis = nowMillis - updatedAtMillis
    return updatedAtMillis > 0L && ageMillis in 0..maxAgeMillis
}

internal fun readWidgetSnapshotWithSensorFallback(context: Context): StoredWidgetSnapshot {
    val store = WidgetSnapshotStore(context)
    val cached = store.readSnapshot()
    val telemetry = cached.telemetry
    val hasSensorSnapshot = isWidgetSensorSnapshotFresh(cached.updatedAtMillis) &&
        (telemetry.currentMa != null || telemetry.voltageMv != null || telemetry.temperatureCelsius != null)
    if (hasSensorSnapshot) return cached

    val state = BatteryMonitorEngine(context) {
        BatteryCurrentScaleSettings.read(context).multiplier
    }.readCurrentState(includeProtocolDetection = false)
    store.updateTelemetry(
        WidgetTelemetrySnapshot.from(
            state,
            telemetry.sohPercent,
            telemetry.averageDischargeCurrentMa,
            telemetry.averageDischargeCurrentUpdatedAtMillis
        ),
        dispatchRefresh = false
    )
    return store.readSnapshot()
}

internal const val ACTION_MANUAL_WIDGET_REFRESH = "com.superdenot.powerguard.action.MANUAL_WIDGET_REFRESH"
internal const val REFRESH_REQUEST_CODE_BASE = 1_000_000_000

internal fun manualRefreshRequestCode(appWidgetId: Int): Int = REFRESH_REQUEST_CODE_BASE + appWidgetId * 31

internal fun createWidgetTapRefreshIntent(context: Context, providerClass: Class<*>, appWidgetId: Int): Intent? {
    if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return null
    return Intent(context, providerClass)
        .setAction(ACTION_MANUAL_WIDGET_REFRESH)
        .setPackage(context.packageName)
        .setData(null)
        .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        .putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, intArrayOf(appWidgetId))
        .putExtra(InstrumentWidgetProvider.EXTRA_MANUAL_REFRESH, true)
}

abstract class InstrumentWidgetProvider : AppWidgetProvider() {
    final override fun onReceive(context: Context, intent: Intent) {
        val manualRefresh = intent.action == ACTION_MANUAL_WIDGET_REFRESH ||
            intent.getBooleanExtra(EXTRA_MANUAL_REFRESH, false)
        val legacyManualRefresh = intent.action == ACTION_WIDGET_TAP_REFRESH
        if (!manualRefresh && !legacyManualRefresh) {
            super.onReceive(context, intent)
            return
        }

        val app = context.applicationContext
        val appWidgetIds = if (manualRefresh) {
            intent.getIntArrayExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS)
                ?: intArrayOf(intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID))
        } else {
            intArrayOf(intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID))
        }
        val appWidgetId = appWidgetIds.firstOrNull { it != AppWidgetManager.INVALID_APPWIDGET_ID } ?: run {
            widgetDiagnosticInfo(WIDGET_DIAGNOSTICS_TAG, "elapsedRealtime=${SystemClock.elapsedRealtime()} event=manual_tap_rejected action=${intent.action} appWidgetId=INVALID cardTapAction=UNKNOWN progressStarted=false reason=missing_widget_id")
            return
        }
        val manager = AppWidgetManager.getInstance(app)
        if (appWidgetId !in manager.getAppWidgetIds(ComponentName(app, javaClass))) {
            widgetDiagnosticInfo(WIDGET_DIAGNOSTICS_TAG, "elapsedRealtime=${SystemClock.elapsedRealtime()} event=manual_tap_rejected action=${intent.action} appWidgetId=$appWidgetId cardTapAction=UNKNOWN progressStarted=false reason=widget_not_pinned")
            return
        }
        widgetDiagnosticInfo(WIDGET_DIAGNOSTICS_TAG, "elapsedRealtime=${SystemClock.elapsedRealtime()} event=manual_tap_received action=${intent.action} appWidgetId=$appWidgetId")

        val generation = WidgetManualRefreshProgress.begin(appWidgetId)
        val pending = goAsync()
        val pendingFinished = AtomicBoolean(false)
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            var config: WidgetConfig? = null
            var hasRenderedInitialState = false
            try {
                val activeConfig = WidgetConfigStore(app).read(appWidgetId)
                config = activeConfig
                if (activeConfig.cardTapAction != WidgetCardTapAction.REFRESH_WIDGET) {
                    widgetDiagnosticInfo(WIDGET_DIAGNOSTICS_TAG, "elapsedRealtime=${SystemClock.elapsedRealtime()} event=manual_tap_result action=${intent.action} appWidgetId=$appWidgetId cardTapAction=${activeConfig.cardTapAction} progressStarted=false")
                    WidgetManualRefreshProgress.complete(appWidgetId, generation)
                    WidgetManualRefreshFeedback.clear(app, appWidgetId)
                    val chargingStateRead = runCatching { WidgetSnapshotStore(app).readSnapshot().telemetry.isCharging }
                    chargingStateRead.exceptionOrNull()?.let { error ->
                        widgetDiagnosticWarn(
                            WIDGET_DIAGNOSTICS_TAG,
                            "elapsedRealtime=${SystemClock.elapsedRealtime()} event=manual_tap_charging_state_fallback appWidgetId=$appWidgetId fallback=false exceptionType=${widgetDiagnosticExceptionType(error)}",
                            error
                        )
                    }
                    val latestChargingState = chargingStateRead.getOrDefault(false)
                    WidgetRefreshDispatcher.requestRefresh(app, latestChargingState, forceImmediate = true, source = "manual_tap_fallback")
                    return@launch
                }

                val store = WidgetSnapshotStore(app)
                val startedAt = SystemClock.elapsedRealtime()
                val progressStarted = WidgetManualRefreshProgress.start(appWidgetId, generation, startedAt)
                widgetDiagnosticInfo(WIDGET_DIAGNOSTICS_TAG, "elapsedRealtime=${SystemClock.elapsedRealtime()} event=manual_tap_result action=${intent.action} appWidgetId=$appWidgetId cardTapAction=${activeConfig.cardTapAction} progressStarted=$progressStarted")
                if (!progressStarted) return@launch
                WidgetManualRefreshFeedback.mark(app, appWidgetId, System.currentTimeMillis(), generation)
                // Render the cached snapshot immediately so the native scan bar starts at 25%
                // before sensor or Bluetooth reads can delay the first visible response.
                updateWidget(app, manager, appWidgetId, activeConfig, store.readSnapshot())
                hasRenderedInitialState = true

                WidgetTelemetryObserver.ensureStarted(app)
                val previous = store.readSnapshot().telemetry
                val engine = BatteryMonitorEngine(app) {
                    BatteryCurrentScaleSettings.read(app).multiplier
                }
                // BatteryMonitorEngine reads the sticky ACTION_BATTERY_CHANGED intent and
                // BatteryManager properties using the same persisted current calibration as the service.
                val state = engine.readCurrentState(includeProtocolDetection = false)
                if (!WidgetManualRefreshProgress.isCurrent(appWidgetId, generation)) return@launch

                val bluetoothSnapshotRead = runCatching {
                    BluetoothAccessoryReader(app).readConnectedDevices()
                }
                val bluetoothSnapshot = bluetoothSnapshotRead.getOrNull()
                bluetoothSnapshotRead.exceptionOrNull()?.let { error ->
                    widgetDiagnosticWarn(
                        WIDGET_DIAGNOSTICS_TAG,
                        "elapsedRealtime=${SystemClock.elapsedRealtime()} event=manual_refresh_bluetooth_snapshot_failed appWidgetId=$appWidgetId exceptionType=${widgetDiagnosticExceptionType(error)}"
                    )
                }
                if (bluetoothSnapshot == null && bluetoothSnapshotRead.isSuccess) {
                    widgetDiagnosticInfo(WIDGET_DIAGNOSTICS_TAG, "elapsedRealtime=${SystemClock.elapsedRealtime()} event=manual_refresh_bluetooth_snapshot_unavailable appWidgetId=$appWidgetId")
                } else if (bluetoothSnapshot != null) {
                    widgetDiagnosticInfo(
                        WIDGET_DIAGNOSTICS_TAG,
                        "elapsedRealtime=${SystemClock.elapsedRealtime()} event=manual_refresh_bluetooth_snapshot_read appWidgetId=$appWidgetId ${bluetoothSnapshotDiagnosticSummary(bluetoothSnapshot)}"
                    )
                    BluetoothAccessorySnapshotStore(app).write(bluetoothSnapshot)
                }

                store.updateTelemetry(
                    WidgetTelemetrySnapshot.from(
                        state,
                        previous.sohPercent,
                        previous.averageDischargeCurrentMa,
                        previous.averageDischargeCurrentUpdatedAtMillis
                    ),
                    forceImmediate = true,
                    dispatchRefresh = false
                )
                updateWidget(app, manager, appWidgetId, activeConfig, store.readSnapshot())

                listOf(220L, 440L, 660L).forEach { stageAtMillis ->
                    val elapsed = SystemClock.elapsedRealtime() - startedAt
                    delay((stageAtMillis - elapsed).coerceAtLeast(0L))
                    if (!WidgetManualRefreshProgress.isCurrent(appWidgetId, generation)) return@launch
                    updateWidget(app, manager, appWidgetId, activeConfig, store.readSnapshot())
                }
                val elapsedBeforeConfirmation = SystemClock.elapsedRealtime() - startedAt
                delay((WidgetManualRefreshProgress.PROGRESS_WINDOW_MS - elapsedBeforeConfirmation).coerceAtLeast(0L))
                if (!WidgetManualRefreshProgress.isCurrent(appWidgetId, generation)) return@launch
                if (javaClass == TacticalHudWidgetProvider::class.java) {
                    WidgetManualRefreshFeedback.clear(app, appWidgetId, generation)
                } else {
                    WidgetManualRefreshFeedback.confirm(app, appWidgetId, generation)
                }
                WidgetManualRefreshProgress.finishProgress(appWidgetId, generation)
                updateWidget(app, manager, appWidgetId, activeConfig, store.readSnapshot())

                val confirmationDelay = (WidgetManualRefreshProgress.CONFIRMATION_WINDOW_MS -
                    (SystemClock.elapsedRealtime() - startedAt)).coerceAtLeast(0L)
                delay(confirmationDelay)
                if (!WidgetManualRefreshProgress.isCurrent(appWidgetId, generation)) return@launch
                WidgetManualRefreshFeedback.clear(app, appWidgetId, generation)
                // A footer is ordinary RemoteViews text, so it needs its own update to return
                // from "✓ HH:mm" to "HH:mm". Tactical HUD has no footer and needs no third update.
                if (javaClass != TacticalHudWidgetProvider::class.java) {
                    updateWidget(app, manager, appWidgetId, activeConfig, store.readSnapshot())
                }
                WidgetManualRefreshProgress.complete(appWidgetId, generation)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                widgetDiagnosticWarn(
                    WIDGET_DIAGNOSTICS_TAG,
                    "elapsedRealtime=${SystemClock.elapsedRealtime()} event=manual_widget_refresh_failed appWidgetId=$appWidgetId exceptionType=${widgetDiagnosticExceptionType(error)}",
                    error
                )
                if (WidgetManualRefreshProgress.isCurrent(appWidgetId, generation)) {
                    WidgetManualRefreshProgress.finishProgress(appWidgetId, generation)
                    WidgetManualRefreshFeedback.clear(app, appWidgetId, generation)
                    val failedConfig = config
                    if (hasRenderedInitialState && failedConfig != null) {
                        runCatching { updateWidget(app, manager, appWidgetId, failedConfig, WidgetSnapshotStore(app).readSnapshot()) }
                            .onSuccess {
                                widgetDiagnosticInfo(
                                    WIDGET_DIAGNOSTICS_TAG,
                                    "elapsedRealtime=${SystemClock.elapsedRealtime()} event=manual_refresh_recovery_render_success appWidgetId=$appWidgetId"
                                )
                            }
                            .onFailure { recoveryError ->
                                widgetDiagnosticWarn(
                                    WIDGET_DIAGNOSTICS_TAG,
                                    "elapsedRealtime=${SystemClock.elapsedRealtime()} event=manual_refresh_recovery_render_failed appWidgetId=$appWidgetId exceptionType=${widgetDiagnosticExceptionType(recoveryError)}",
                                    recoveryError
                                )
                            }
                    }
                    WidgetManualRefreshProgress.complete(appWidgetId, generation)
                }
            } finally {
                if (pendingFinished.compareAndSet(false, true)) pending.finish()
            }
        }
    }

    private suspend fun updateWidget(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int,
        config: WidgetConfig,
        snapshot: StoredWidgetSnapshot
    ) {
        if (appWidgetId !in manager.getAppWidgetIds(ComponentName(context, javaClass))) return
        val currentConfig = WidgetConfigStore(context).read(appWidgetId)
        val views = createRemoteViews(context, snapshot, appWidgetId, currentConfig)
        applyResizeScale(
            views,
            WidgetResizeScale.from(manager.getAppWidgetOptions(appWidgetId), resizeBaseWidthDp, resizeBaseHeightDp)
        )
        widgetDiagnosticInfo(WIDGET_DIAGNOSTICS_TAG, "elapsedRealtime=${SystemClock.elapsedRealtime()} event=update_app_widget provider=${javaClass.simpleName} appWidgetId=$appWidgetId")
        manager.updateAppWidget(appWidgetId, views)
        widgetDiagnosticInfo(
            WIDGET_DIAGNOSTICS_TAG,
            "elapsedRealtime=${SystemClock.elapsedRealtime()} event=update_app_widget_completed provider=${javaClass.simpleName} appWidgetId=$appWidgetId"
        )
    }

    protected open val resizeBaseWidthDp: Int = 180
    protected open val resizeBaseHeightDp: Int = 140
    protected open val configIntentUsesWidgetDataUri: Boolean = false

    final override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                WidgetTelemetryObserver.ensureStarted(context)
                beforeRender(context)
                val snapshot = readWidgetSnapshotWithSensorFallback(context)
                val configs = WidgetConfigStore(context)
                appWidgetIds.forEach { id ->
                    val views = createRemoteViews(context, snapshot, id, configs.read(id))
                    val options = appWidgetManager.getAppWidgetOptions(id)
                    applyResizeScale(views, WidgetResizeScale.from(options, resizeBaseWidthDp, resizeBaseHeightDp))
                    appWidgetManager.updateAppWidget(id, views)
                }
            } finally { pending.finish() }
        }
    }

    /**
     * In-process counterpart to the protected system APPWIDGET_UPDATE broadcast.
     * App-owned refresh sources use this path so Android never has to accept a protected broadcast from us.
     */
    internal fun dispatchRefresh(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        val app = context.applicationContext
        widgetDiagnosticInfo(
            WIDGET_DIAGNOSTICS_TAG,
            "elapsedRealtime=${SystemClock.elapsedRealtime()} event=dispatch_refresh_started provider=${javaClass.simpleName} appWidgetIds=${appWidgetIds.contentToString()}"
        )
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                WidgetTelemetryObserver.ensureStarted(app)
                WidgetDiagnosticsBuffer.recordAction("dispatch_ensure_started_ok", "provider" to javaClass.simpleName)
                beforeRender(app)
                WidgetDiagnosticsBuffer.recordAction("dispatch_before_render_ok", "provider" to javaClass.simpleName)
                val snapshot = readWidgetSnapshotWithSensorFallback(app)
                WidgetDiagnosticsBuffer.recordAction("dispatch_snapshot_read_ok", "provider" to javaClass.simpleName, "snapshotUpdatedAt" to snapshot.updatedAtMillis)
                appWidgetIds.forEach { id ->
                    if (id in manager.getAppWidgetIds(ComponentName(app, javaClass))) {
                        WidgetDiagnosticsBuffer.recordAction("update_widget_entered", "provider" to javaClass.simpleName, "appWidgetId" to id)
                        val config = WidgetConfigStore(app).read(id)
                        updateWidget(app, manager, id, config, snapshot)
                    } else WidgetDiagnosticsBuffer.recordAction("widget_unpinned_during_dispatch", "provider" to javaClass.simpleName, "appWidgetId" to id)
                }
            } catch (error: Exception) {
                widgetDiagnosticWarn(
                    WIDGET_DIAGNOSTICS_TAG,
                    "elapsedRealtime=${SystemClock.elapsedRealtime()} event=dispatch_refresh_failed provider=${javaClass.simpleName} appWidgetIds=${appWidgetIds.contentToString()} exceptionType=${widgetDiagnosticExceptionType(error)}",
                    error
                )
            }
        }
    }

    final override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, appWidgetId: Int, newOptions: Bundle) {
        widgetDiagnosticInfo(
            WIDGET_DIAGNOSTICS_TAG,
            "elapsedRealtime=${SystemClock.elapsedRealtime()} event=options_changed_entered provider=${javaClass.simpleName} appWidgetId=$appWidgetId minWidthDp=${newOptions.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, -1)} maxWidthDp=${newOptions.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, -1)} minHeightDp=${newOptions.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, -1)} maxHeightDp=${newOptions.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, -1)}"
        )
        super.onAppWidgetOptionsChanged(context, manager, appWidgetId, newOptions)
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                beforeRender(context)
                val snapshot = readWidgetSnapshotWithSensorFallback(context)
                val config = WidgetConfigStore(context).read(appWidgetId)
                val views = createRemoteViews(context, snapshot, appWidgetId, config)
                val scale = WidgetResizeScale.from(newOptions, resizeBaseWidthDp, resizeBaseHeightDp)
                applyResizeScale(views, scale)
                manager.updateAppWidget(appWidgetId, views)
                widgetDiagnosticInfo(
                    WIDGET_DIAGNOSTICS_TAG,
                    "elapsedRealtime=${SystemClock.elapsedRealtime()} event=update_app_widget_completed source=options_changed provider=${javaClass.simpleName} appWidgetId=$appWidgetId"
                )
            } catch (cancelled: CancellationException) {
                widgetDiagnosticWarn(
                    WIDGET_DIAGNOSTICS_TAG,
                    "elapsedRealtime=${SystemClock.elapsedRealtime()} event=options_changed_cancelled provider=${javaClass.simpleName} appWidgetId=$appWidgetId exceptionType=${widgetDiagnosticExceptionType(cancelled)}",
                    cancelled
                )
                throw cancelled
            } catch (error: Exception) {
                widgetDiagnosticWarn(
                    WIDGET_DIAGNOSTICS_TAG,
                    "elapsedRealtime=${SystemClock.elapsedRealtime()} event=options_changed_failed provider=${javaClass.simpleName} appWidgetId=$appWidgetId exceptionType=${widgetDiagnosticExceptionType(error)}",
                    error
                )
                throw error
            } finally { pending.finish() }
        }
    }

    protected open fun beforeRender(context: Context) = Unit

    /** Provider-owned per-appWidgetId state must be cleared alongside shared widget configuration. */
    protected open fun onWidgetDeleted(context: Context, appWidgetIds: IntArray) = Unit

    protected open fun applyResizeScale(views: RemoteViews, scale: WidgetResizeScale.Scale) = Unit

    internal fun applyPreviewResizeScale(context: Context, appWidgetId: Int, views: RemoteViews) {
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return
        val options = AppWidgetManager.getInstance(context).getAppWidgetOptions(appWidgetId)
        applyResizeScale(views, WidgetResizeScale.from(options, resizeBaseWidthDp, resizeBaseHeightDp))
    }

    final override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                try {
                    WidgetConfigStore(context).delete(appWidgetIds)
                    appWidgetIds.forEach {
                        WidgetManualRefreshFeedback.clear(context, it)
                        WidgetManualRefreshProgress.cancel(it)
                    }
                } finally { onWidgetDeleted(context, appWidgetIds) }
            } finally { WidgetTelemetryObserver.stopIfNoWidgets(context); pending.finish() }
        }
    }

    final override fun onDisabled(context: Context) {
        super.onDisabled(context)
        if (!WidgetRefreshDispatcher.hasPinnedWidgets(context)) {
            WidgetManualRefreshFeedback.clearAll(context)
            WidgetManualRefreshProgress.cancelAll()
        }
        WidgetTelemetryObserver.stopIfNoWidgets(context)
    }

    internal abstract fun createRemoteViews(context: Context, snapshot: StoredWidgetSnapshot): RemoteViews
    internal open fun createRemoteViews(context: Context, snapshot: StoredWidgetSnapshot, appWidgetId: Int): RemoteViews =
        createRemoteViews(context, snapshot)
    internal open fun createRemoteViews(context: Context, snapshot: StoredWidgetSnapshot, appWidgetId: Int, config: WidgetConfig): RemoteViews =
        createRemoteViews(context, snapshot, appWidgetId)

    protected fun baseViews(context: Context, layoutId: Int, snapshot: StoredWidgetSnapshot, aspectRatio: Float): RemoteViews =
        baseViews(context, layoutId, snapshot, aspectRatio, AppWidgetManager.INVALID_APPWIDGET_ID, WidgetConfig())

    @Suppress("UNUSED_PARAMETER")
    protected fun baseViews(context: Context, layoutId: Int, snapshot: StoredWidgetSnapshot, aspectRatio: Float,
        appWidgetId: Int, config: WidgetConfig): RemoteViews {
        val normalizedConfig = config.normalized()
        val style = WidgetStyleResolver.resolve(normalizedConfig, snapshot.palette, snapshot.telemetry.temperatureCelsius)
        val canvasColor = if (normalizedConfig.brightnessMode == WidgetBrightnessMode.FOLLOW_APP) {
            style.palette.surface
        } else {
            style.palette.background
        }
        aspectRatio.coerceAtLeast(1f)
        val matrixUsesRimAsRippleSurface =
            layoutId == R.layout.widget_telemetry_matrix || layoutId == R.layout.widget_telemetry_matrix_two
        val legacyTwoMetricMatrix = layoutId == R.layout.widget_telemetry_matrix_two
        return RemoteViews(context.packageName, layoutId).apply {
            if (!legacyTwoMetricMatrix) {
                setViewVisibility(R.id.widget_ripple_overlay, View.GONE)
                setViewVisibility(R.id.widget_action_overlay, View.GONE)
                setOnClickPendingIntent(R.id.widget_ripple_overlay, null)
                setOnClickPendingIntent(R.id.widget_action_overlay, null)
            }
            setInt(R.id.widget_rim, "setBackgroundResource", android.R.color.transparent)
            setOnClickPendingIntent(R.id.widget_rim, null)
            setImageViewResource(R.id.widget_surface, R.drawable.bg_widget_outer_shell)
            setInt(R.id.widget_surface, "setColorFilter", canvasColor)
            setInt(R.id.widget_surface, "setImageAlpha", style.backgroundAlpha)
            val opacity = config.normalized().backgroundOpacityPercent
            val scrimAlpha = if (opacity in 1 until 40) (102 - style.backgroundAlpha).coerceIn(0, 102) else 0
            setImageViewResource(R.id.widget_low_opacity_scrim, R.drawable.bg_widget_outer_shell)
            setInt(R.id.widget_low_opacity_scrim, "setColorFilter", canvasColor)
            setInt(R.id.widget_low_opacity_scrim, "setImageAlpha", scrimAlpha)
            setViewVisibility(R.id.widget_low_opacity_scrim, if (scrimAlpha > 0) View.VISIBLE else View.GONE)
            val density = context.resources.displayMetrics.density
            val frameAccent = WidgetFrameRenderer.resolveAccentColors(normalizedConfig.accentPalette, style.palette.accent, style.palette.isDark, canvasColor)
            when (style.frameStyle) {
                WidgetFrameStyle.THEME_RIM -> {
                    setImageViewResource(R.id.widget_rim, R.drawable.bg_widget_rim)
                    setInt(R.id.widget_rim, "setColorFilter", frameAccent.primary)
                    setViewVisibility(R.id.widget_rim, View.VISIBLE)
                }
                WidgetFrameStyle.DOUBLE_RIM, WidgetFrameStyle.GRADIENT_RIM -> {
                    val options = if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) AppWidgetManager.getInstance(context).getAppWidgetOptions(appWidgetId) else Bundle.EMPTY
                    val fallbackHeight = (280f / aspectRatio.coerceAtLeast(1f)).toInt().coerceAtLeast(1)
                    val dimensions = WidgetEffectiveDimensions.from(options, 280, fallbackHeight)
                    val widthDp = dimensions.widthDp
                    val heightDp = dimensions.heightDp
                    val frameWidthPx = (widthDp * density).toInt().coerceAtLeast(1)
                    val frameHeightPx = (heightDp * density).toInt().coerceAtLeast(1)
                    val frame = WidgetFrameRenderer.render(frameWidthPx, frameHeightPx, density, style.frameStyle, frameAccent.primary, frameAccent.secondary)
                    if (frame != null) {
                        frame.density = context.resources.displayMetrics.densityDpi
                        setImageViewBitmap(R.id.widget_rim, frame)
                        setViewVisibility(R.id.widget_rim, View.VISIBLE)
                    } else setViewVisibility(R.id.widget_rim, View.GONE)
                }
                WidgetFrameStyle.NONE -> setViewVisibility(R.id.widget_rim, View.GONE)
            }
            if (layoutId != R.layout.widget_telemetry_matrix_two) {
                val refreshVisible = normalizedConfig.cardTapAction == WidgetCardTapAction.REFRESH_WIDGET &&
                    WidgetManualRefreshFeedback.phase(context, appWidgetId) == RefreshPhase.SCANNING
                val refreshProgress = if (refreshVisible) {
                    WidgetManualRefreshProgress.progressPercent(appWidgetId)
                } else 0
                setProgressBar(R.id.widget_refresh_progress, 100, refreshProgress, false)
                setProgressBar(R.id.widget_refresh_progress_light, 100, refreshProgress, false)
                setViewVisibility(
                    R.id.widget_refresh_progress,
                    if (refreshVisible && style.palette.isDark) View.VISIBLE else View.GONE
                )
                setViewVisibility(
                    R.id.widget_refresh_progress_light,
                    if (refreshVisible && !style.palette.isDark) View.VISIBLE else View.GONE
                )
            }
            setTextViewText(R.id.widget_settings_button, "⚙")
            setTextColor(R.id.widget_settings_button, style.palette.accent)
            setTextViewTextSize(R.id.widget_settings_button, android.util.TypedValue.COMPLEX_UNIT_SP, 14f)
            setContentDescription(R.id.widget_settings_button, "Pengaturan widget")
            setOnClickPendingIntent(R.id.widget_settings_button, createConfigPendingIntent(context, appWidgetId))
            setOnClickPendingIntent(R.id.widget_root, null)
            if (!legacyTwoMetricMatrix) {
                setOnClickPendingIntent(R.id.widget_action_overlay, null)
                setInt(R.id.widget_ripple_overlay, "setBackgroundResource", R.drawable.widget_card_ripple)
                setOnClickPendingIntent(R.id.widget_ripple_overlay, null)
            }
            if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                val cardAction = config.cardTapAction.toAction()
                when (config.cardTapAction) {
                    WidgetCardTapAction.OFF -> Unit
                    WidgetCardTapAction.REFRESH_WIDGET -> {
                        val refreshIntent = requireNotNull(createWidgetTapRefreshIntent(context, javaClass, appWidgetId))
                        val refresh = PendingIntent.getBroadcast(context, manualRefreshRequestCode(appWidgetId), refreshIntent,
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                        setOnClickPendingIntent(R.id.widget_root, refresh)
                        when (layoutId) {
                            R.layout.widget_precision_telemetry -> {
                                setOnClickPendingIntent(R.id.precision_content_stack, refresh)
                                setOnClickPendingIntent(R.id.precision_content_row, refresh)
                            }
                            R.layout.widget_telemetry_matrix,
                            R.layout.widget_telemetry_matrix_two -> {
                                if (legacyTwoMetricMatrix) {
                                    setOnClickPendingIntent(R.id.matrix_metric_cell_1, refresh)
                                    setOnClickPendingIntent(R.id.matrix_metric_cell_2, refresh)
                                } else {
                                    setOnClickPendingIntent(R.id.matrix_grid_rows, refresh)
                                }
                            }
                            R.layout.widget_bento_deck -> {
                                setOnClickPendingIntent(R.id.hub_body_container, refresh)
                                setOnClickPendingIntent(R.id.hub_empty_container, refresh)
                                setOnClickPendingIntent(R.id.hub_empty_state, refresh)
                            }
                            R.layout.widget_tactical_hud -> setOnClickPendingIntent(R.id.hud_content_row, refresh)
                        }
                        if (matrixUsesRimAsRippleSurface) {
                            setInt(R.id.widget_rim, "setBackgroundResource", R.drawable.widget_card_ripple)
                            setViewVisibility(R.id.widget_rim, View.VISIBLE)
                            setOnClickPendingIntent(R.id.widget_rim, refresh)
                        } else {
                            setViewVisibility(R.id.widget_ripple_overlay, View.VISIBLE)
                            setOnClickPendingIntent(R.id.widget_ripple_overlay, refresh)
                        }
                    }
                    else -> {
                        val navigation = WidgetDeepLinkContract.createPendingIntent(
                            context, requireNotNull(cardAction), REQUEST_CARD_TAP_BASE + appWidgetId
                        )
                        if (legacyTwoMetricMatrix) {
                            setOnClickPendingIntent(R.id.widget_root, navigation)
                        } else {
                            setViewVisibility(R.id.widget_action_overlay, View.VISIBLE)
                            setOnClickPendingIntent(R.id.widget_action_overlay, navigation)
                        }
                    }
                }
            }
        }
    }

    protected fun applyBackgroundAlpha(views: RemoteViews, config: WidgetConfig, vararg viewIds: Int) {
        val alpha = config.normalized().backgroundOpacityPercent * 255 / 100
        viewIds.forEach { views.setInt(it, "setImageAlpha", alpha) }
    }

    protected fun bindTextColors(views: RemoteViews, palette: WidgetPalette, vararg viewIds: Int) {
        viewIds.forEach { views.setTextColor(it, palette.foreground) }
    }

    private fun createConfigPendingIntent(context: Context, appWidgetId: Int): PendingIntent {
        val usesWidgetUri = configIntentUsesWidgetDataUri && appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID
        val intent = Intent(context, WidgetConfigActivity::class.java)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            .putExtra(WidgetConfigActivity.EXTRA_REOPEN, true)
        val requestCode = if (usesWidgetUri) appWidgetId else REQUEST_CONFIG_BASE + appWidgetId
        if (usesWidgetUri) {
            intent.data = Uri.parse("powerguard://widget/config/$appWidgetId")
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        return PendingIntent.getActivity(context, requestCode, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    companion object {
        const val ACTION_MANUAL_REFRESH_WIDGET = "com.superdenot.powerguard.ACTION_MANUAL_REFRESH_WIDGET"
        const val ACTION_WIDGET_TAP_REFRESH = ACTION_MANUAL_REFRESH_WIDGET
        const val EXTRA_MANUAL_REFRESH = "com.superdenot.powerguard.extra.MANUAL_REFRESH"

        fun requestAllWidgetsRefresh(context: Context) {
            if (WidgetRefreshDispatcher.hasPinnedWidgets(context)) {
                WidgetRefreshDispatcher.refreshAll(context.applicationContext)
            }
        }

        private const val REQUEST_CONFIG_BASE = 520000
        private const val REQUEST_CARD_TAP_BASE = 530000
    }
}

/** Per-widget native ProgressBar lifecycle. No frame Handler or bitmap work is queued while idle. */
internal object WidgetManualRefreshProgress {
    const val PROGRESS_WINDOW_MS = 900L
    const val CONFIRMATION_WINDOW_MS = 2_000L

    private data class State(
        val generation: Long,
        val startedAtElapsedMs: Long? = null
    )

    private val generations = java.util.concurrent.ConcurrentHashMap<Int, java.util.concurrent.atomic.AtomicLong>()
    private val states = java.util.concurrent.ConcurrentHashMap<Int, State>()

    @Synchronized
    fun begin(appWidgetId: Int): Long {
        val generation = generations.getOrPut(appWidgetId) { java.util.concurrent.atomic.AtomicLong(0L) }
            .incrementAndGet()
        states[appWidgetId] = State(generation)
        return generation
    }

    fun isCurrent(appWidgetId: Int, generation: Long): Boolean =
        generations[appWidgetId]?.get() == generation && states[appWidgetId]?.generation == generation

    @Synchronized
    fun start(appWidgetId: Int, generation: Long, startedAtElapsedMs: Long = SystemClock.elapsedRealtime()): Boolean {
        if (!isCurrent(appWidgetId, generation)) return false
        states[appWidgetId] = State(generation, startedAtElapsedMs)
        return true
    }

    fun isVisible(appWidgetId: Int, nowElapsedMs: Long = SystemClock.elapsedRealtime()): Boolean {
        val startedAt = states[appWidgetId]?.startedAtElapsedMs ?: return false
        return nowElapsedMs - startedAt in 0 until PROGRESS_WINDOW_MS
    }

    fun progressPercent(appWidgetId: Int, nowElapsedMs: Long = SystemClock.elapsedRealtime()): Int {
        val startedAt = states[appWidgetId]?.startedAtElapsedMs ?: return 0
        val elapsed = nowElapsedMs - startedAt
        return when {
            elapsed < 0L || elapsed >= PROGRESS_WINDOW_MS -> 0
            elapsed < 220L -> 25
            elapsed < 440L -> 55
            elapsed < 660L -> 85
            else -> 100
        }
    }

    @Synchronized
    fun finishProgress(appWidgetId: Int, generation: Long) {
        if (isCurrent(appWidgetId, generation)) {
            states[appWidgetId] = State(generation)
        }
    }

    @Synchronized
    fun complete(appWidgetId: Int, generation: Long) {
        if (isCurrent(appWidgetId, generation)) states.remove(appWidgetId)
    }

    @Synchronized
    fun cancel(appWidgetId: Int) {
        generations.getOrPut(appWidgetId) { java.util.concurrent.atomic.AtomicLong(0L) }.incrementAndGet()
        states.remove(appWidgetId)
    }

    @Synchronized
    fun cancelAll() {
        generations.values.forEach { it.incrementAndGet() }
        states.clear()
    }
}

internal enum class RefreshPhase { SCANNING, CONFIRMED, IDLE }

internal object WidgetManualRefreshFeedback {
    const val CONFIRMATION_WINDOW_MS = 2_000L
    private const val PREFERENCES = "spg_widget_manual_refresh_feedback"
    private const val KEY_PREFIX = "confirmed_at_"
    private const val GENERATION_PREFIX = "generation_"
    private const val PHASE_PREFIX = "phase_"

    private fun preferences(context: Context) =
        context.applicationContext.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)

    @Synchronized
    fun mark(context: Context, appWidgetId: Int, nowMillis: Long = System.currentTimeMillis(), generation: Long = 0L) {
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return
        preferences(context).edit().putLong(KEY_PREFIX + appWidgetId, nowMillis)
            .putLong(GENERATION_PREFIX + appWidgetId, generation)
            .putString(PHASE_PREFIX + appWidgetId, RefreshPhase.SCANNING.name).commit()
    }

    @Synchronized
    fun confirm(context: Context, appWidgetId: Int, generation: Long) {
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return
        val prefs = preferences(context)
        if (prefs.getLong(GENERATION_PREFIX + appWidgetId, Long.MIN_VALUE) == generation) {
            prefs.edit().putString(PHASE_PREFIX + appWidgetId, RefreshPhase.CONFIRMED.name).commit()
        }
    }

    @Synchronized
    fun phase(context: Context, appWidgetId: Int, nowMillis: Long = System.currentTimeMillis()): RefreshPhase {
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return RefreshPhase.IDLE
        val prefs = preferences(context)
        val stored = runCatching {
            RefreshPhase.valueOf(prefs.getString(PHASE_PREFIX + appWidgetId, RefreshPhase.IDLE.name) ?: RefreshPhase.IDLE.name)
        }.getOrDefault(RefreshPhase.IDLE)
        val startedAt = prefs.getLong(KEY_PREFIX + appWidgetId, 0L)
        val age = nowMillis - startedAt
        return when (stored) {
            RefreshPhase.SCANNING -> when {
                startedAt <= 0L || age < 0L -> { clear(context, appWidgetId); RefreshPhase.IDLE }
                age < WidgetManualRefreshProgress.PROGRESS_WINDOW_MS -> RefreshPhase.SCANNING
                age < CONFIRMATION_WINDOW_MS -> {
                    prefs.edit().putString(PHASE_PREFIX + appWidgetId, RefreshPhase.CONFIRMED.name).commit()
                    RefreshPhase.CONFIRMED
                }
                else -> { clear(context, appWidgetId); RefreshPhase.IDLE }
            }
            RefreshPhase.CONFIRMED -> if (startedAt > 0L && age in 0 until CONFIRMATION_WINDOW_MS) {
                RefreshPhase.CONFIRMED
            } else {
                clear(context, appWidgetId)
                RefreshPhase.IDLE
            }
            RefreshPhase.IDLE -> RefreshPhase.IDLE
        }
    }

    @Synchronized
    fun displayText(context: Context, appWidgetId: Int, fallback: String, nowMillis: Long = System.currentTimeMillis()): String {
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return fallback
        val prefs = preferences(context)
        val confirmedAt = prefs.getLong(KEY_PREFIX + appWidgetId, 0L)
        val age = nowMillis - confirmedAt
        return when (phase(context, appWidgetId, nowMillis)) {
            RefreshPhase.SCANNING -> "Memindai..."
            RefreshPhase.CONFIRMED -> if (confirmedAt > 0L && age in 0 until CONFIRMATION_WINDOW_MS) {
                val stamp = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
                    .format(java.util.Date(confirmedAt))
                "✓ $stamp"
            } else {
                clear(context, appWidgetId)
                fallback
            }
            RefreshPhase.IDLE -> fallback
        }
    }

    @Synchronized
    fun clear(context: Context, appWidgetId: Int) {
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return
        preferences(context).edit().remove(KEY_PREFIX + appWidgetId).remove(GENERATION_PREFIX + appWidgetId)
            .putString(PHASE_PREFIX + appWidgetId, RefreshPhase.IDLE.name).commit()
    }

    @Synchronized
    fun clear(context: Context, appWidgetId: Int, generation: Long) {
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return
        val prefs = preferences(context)
        if (prefs.getLong(GENERATION_PREFIX + appWidgetId, Long.MIN_VALUE) == generation) clear(context, appWidgetId)
    }

    @Synchronized
    fun clearAll(context: Context) { preferences(context).edit().clear().commit() }
}

private fun WidgetCardTapAction.toAction(): WidgetDeepLinkContract.Action? = when (this) {
    WidgetCardTapAction.OVERVIEW -> WidgetDeepLinkContract.Action.OVERVIEW
    WidgetCardTapAction.CHARGING -> WidgetDeepLinkContract.Action.CHARGING
    WidgetCardTapAction.ANALYSIS -> WidgetDeepLinkContract.Action.ANALYSIS
    WidgetCardTapAction.POPUP_CHECK -> WidgetDeepLinkContract.Action.POPUP_DETECTOR
    WidgetCardTapAction.CHARGER_30D -> WidgetDeepLinkContract.Action.CHARGER_BENCHMARK_30D
    WidgetCardTapAction.REFRESH_WIDGET, WidgetCardTapAction.OFF -> null
}
