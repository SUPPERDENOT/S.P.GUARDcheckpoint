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
import android.widget.Toast
import com.superdenot.powerguard.data.repository.BatteryCurrentScaleSettings
import com.superdenot.powerguard.domain.engine.BatteryMonitorEngine
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

internal fun widgetTapRefreshRequestCode(appWidgetId: Int): Int = appWidgetId + 20_000

internal fun createWidgetTapRefreshIntent(context: Context, providerClass: Class<*>, appWidgetId: Int): Intent? {
    if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return null
    return Intent(context, providerClass)
        .setAction(InstrumentWidgetProvider.ACTION_MANUAL_REFRESH_WIDGET)
        .setData(Uri.parse("powerguard://widget/tap-refresh/$appWidgetId"))
        .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
}

abstract class InstrumentWidgetProvider : AppWidgetProvider() {
    final override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_WIDGET_TAP_REFRESH) {
            super.onReceive(context, intent)
            return
        }
        val app = context.applicationContext
        val appWidgetId = intent.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        )
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return

        val manager = AppWidgetManager.getInstance(app)
        val providerClass = javaClass
        if (appWidgetId !in manager.getAppWidgetIds(ComponentName(app, providerClass))) return

        val pending = goAsync()
        val handler = Handler(Looper.getMainLooper())
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val config = WidgetConfigStore(app).read(appWidgetId)
                val initialSnapshot = runCatching { WidgetSnapshotStore(app).readSnapshot() }.getOrNull()
                if (config.cardTapAction != WidgetCardTapAction.REFRESH_WIDGET) {
                    val latestChargingState = initialSnapshot?.telemetry?.isCharging ?: false
                    withContext(Dispatchers.Main) {
                        WidgetManualRefreshWave.cancel(appWidgetId)
                        WidgetManualRefreshFeedback.clear(app, appWidgetId)
                        applyRippleStage(app, providerClass, appWidgetId, null, config)
                        WidgetRefreshDispatcher.requestRefresh(app, latestChargingState, forceImmediate = true)
                    }
                    return@launch
                }

                val isDarkSurface = initialSnapshot?.let { snapshot ->
                    WidgetStyleResolver.resolve(
                        config.forProvider(providerClass.name), snapshot.palette, snapshot.telemetry.temperatureCelsius
                    ).palette.isDark
                } ?: true
                val (generation, startedAt) = withContext(Dispatchers.Main) {
                    val waveStartedAt = SystemClock.uptimeMillis()
                    val token = WidgetManualRefreshWave.begin(appWidgetId, waveStartedAt, isDarkSurface)
                    WidgetManualRefreshFeedback.mark(app, appWidgetId, System.currentTimeMillis())
                    val firstFrame = WidgetManualRefreshWave.frameFor(appWidgetId, waveStartedAt)
                        ?: R.drawable.widget_water_wave_step1
                    applyRippleStage(
                        app, providerClass, appWidgetId, firstFrame, config,
                        updateConfirmation = true
                    )
                    WidgetManualRefreshWave.schedule(handler, appWidgetId, token) { drawableId ->
                        applyRippleStage(app, providerClass, appWidgetId, drawableId, config)
                    }
                    token to waveStartedAt
                }

                var refreshSucceeded = false
                var isCharging = runCatching {
                    WidgetSnapshotStore(app).readSnapshot().telemetry.isCharging
                }.getOrDefault(false)
                try {
                    // Start the passive observer before the one-shot sample so its initial StateFlow emission cannot overwrite fresh sensor data.
                    WidgetTelemetryObserver.ensureStarted(app)
                    val store = WidgetSnapshotStore(app)
                    val engine = BatteryMonitorEngine(app) {
                        BatteryCurrentScaleSettings.read(app).multiplier
                    }
                    val state = engine.readCurrentState(includeProtocolDetection = false)
                    isCharging = state.isCharging
                    val soh = store.readSnapshot().telemetry.sohPercent
                    val (averageDischargeCurrentMa, averageDischargeCurrentUpdatedAtMillis) =
                        WidgetStandbyEtaReader.read(app)

                    BluetoothAccessorySnapshotStore(app).write(
                        BluetoothAccessoryReader(app).readConnectedDevices()
                    )
                    if (WidgetManualRefreshWave.isCurrent(appWidgetId, generation)) {
                        store.updateTelemetry(
                            WidgetTelemetrySnapshot.from(
                                state,
                                soh,
                                averageDischargeCurrentMa,
                                averageDischargeCurrentUpdatedAtMillis
                            ),
                            forceImmediate = true,
                            dispatchRefresh = false
                        )
                        refreshSucceeded = true
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    Log.w("PowerGuard", "Manual widget refresh failed", error)
                }

                val restoreDelay = (
                    WidgetManualRefreshWave.RESTORE_AT_MS -
                        (SystemClock.uptimeMillis() - startedAt)
                    ).coerceAtLeast(0L)
                delay(restoreDelay)
                withContext(Dispatchers.Main) {
                    if (WidgetManualRefreshWave.isCurrent(appWidgetId, generation)) {
                        WidgetManualRefreshWave.endWave(appWidgetId, generation)
                        applyRippleStage(app, providerClass, appWidgetId, null, config)
                        if (!refreshSucceeded) WidgetManualRefreshFeedback.clear(app, appWidgetId)
                        WidgetRefreshDispatcher.requestRefresh(app, isCharging, forceImmediate = true)
                        Toast.makeText(
                            app,
                            if (refreshSucceeded) "Widget diperbarui" else "Gagal memperbarui widget",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }

                val confirmationDelay = (
                    WidgetManualRefreshWave.CONFIRMATION_WINDOW_MS -
                        (SystemClock.uptimeMillis() - startedAt)
                    ).coerceAtLeast(0L)
                delay(confirmationDelay)
                withContext(Dispatchers.Main) {
                    if (WidgetManualRefreshWave.isCurrent(appWidgetId, generation)) {
                        WidgetManualRefreshFeedback.clear(app, appWidgetId)
                        WidgetRefreshDispatcher.requestRefresh(app, isCharging, forceImmediate = true)
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                Log.w("PowerGuard", "Unable to complete manual widget refresh", error)
            } finally {
                pending.finish()
            }
        }
    }

    private fun applyRippleStage(
        context: Context,
        providerClass: Class<*>,
        appWidgetId: Int,
        drawableId: Int?,
        config: WidgetConfig,
        updateConfirmation: Boolean = false
    ) {
        val matrixTwoMetricLayout = providerClass == TelemetryMatrixWidgetProvider::class.java &&
            config.orderedVisibleMetrics().take(4).size == 2
        val layoutId = when {
            matrixTwoMetricLayout -> R.layout.widget_telemetry_matrix_two
            providerClass == PrecisionTelemetryWidgetProvider::class.java -> R.layout.widget_precision_telemetry
            providerClass == TelemetryMatrixWidgetProvider::class.java -> R.layout.widget_telemetry_matrix
            providerClass == BentoDeckWidgetProvider::class.java -> R.layout.widget_bento_deck
            providerClass == TacticalHudWidgetProvider::class.java -> R.layout.widget_tactical_hud
            else -> return
        }
        val partial = RemoteViews(context.packageName, layoutId).apply {
            if (matrixTwoMetricLayout) {
                if (drawableId == null) {
                    setViewVisibility(R.id.widget_rim, View.GONE)
                } else {
                    setImageViewResource(R.id.widget_rim, drawableId)
                    setViewVisibility(R.id.widget_rim, View.VISIBLE)
                }
            } else if (drawableId == null) {
                setViewVisibility(R.id.widget_water_wave_overlay, View.GONE)
                setViewVisibility(R.id.widget_action_overlay, View.GONE)
            } else {
                setImageViewResource(R.id.widget_water_wave_overlay, drawableId)
                setViewVisibility(R.id.widget_water_wave_overlay, View.VISIBLE)
                setViewVisibility(R.id.widget_action_overlay, View.VISIBLE)
            }
            if (updateConfirmation) {
                val footerId = when (providerClass) {
                    PrecisionTelemetryWidgetProvider::class.java -> R.id.battery_updated_at
                    TelemetryMatrixWidgetProvider::class.java -> R.id.matrix_updated_at
                    BentoDeckWidgetProvider::class.java -> R.id.hub_updated_at
                    else -> 0
                }
                if (footerId != 0) {
                    setTextViewText(footerId, WidgetManualRefreshFeedback.displayText(context, appWidgetId, ""))
                }
            }
        }
        AppWidgetManager.getInstance(context).partiallyUpdateAppWidget(appWidgetId, partial)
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
                val snapshot = WidgetSnapshotStore(context).readSnapshot()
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

    final override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, appWidgetId: Int, newOptions: Bundle) {
        super.onAppWidgetOptionsChanged(context, manager, appWidgetId, newOptions)
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                beforeRender(context)
                val snapshot = WidgetSnapshotStore(context).readSnapshot()
                val config = WidgetConfigStore(context).read(appWidgetId)
                val views = createRemoteViews(context, snapshot, appWidgetId, config)
                val scale = WidgetResizeScale.from(newOptions, resizeBaseWidthDp, resizeBaseHeightDp)
                applyResizeScale(views, scale)
                manager.updateAppWidget(appWidgetId, views)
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
                        WidgetManualRefreshWave.cancel(it)
                    }
                } finally { onWidgetDeleted(context, appWidgetIds) }
            } finally { WidgetTelemetryObserver.stopIfNoWidgets(context); pending.finish() }
        }
    }

    final override fun onDisabled(context: Context) {
        super.onDisabled(context)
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
        val activeWaveFrame = if (normalizedConfig.cardTapAction == WidgetCardTapAction.REFRESH_WIDGET) {
            WidgetManualRefreshWave.frameFor(appWidgetId)
        } else {
            WidgetManualRefreshWave.cancel(appWidgetId)
            null
        }
        return RemoteViews(context.packageName, layoutId).apply {
            if (!legacyTwoMetricMatrix) {
                setViewVisibility(R.id.widget_ripple_overlay, View.GONE)
                setViewVisibility(R.id.widget_action_overlay, View.GONE)
                setViewVisibility(R.id.widget_water_wave_overlay, View.GONE)
                if (activeWaveFrame != null) {
                    setImageViewResource(R.id.widget_water_wave_overlay, activeWaveFrame)
                    setViewVisibility(R.id.widget_water_wave_overlay, View.VISIBLE)
                    setViewVisibility(R.id.widget_action_overlay, View.VISIBLE)
                }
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
            if (legacyTwoMetricMatrix && activeWaveFrame != null) {
                setImageViewResource(R.id.widget_rim, activeWaveFrame)
                setViewVisibility(R.id.widget_rim, View.VISIBLE)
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
                        val refresh = PendingIntent.getBroadcast(context, widgetTapRefreshRequestCode(appWidgetId), refreshIntent,
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                        setOnClickPendingIntent(R.id.widget_root, refresh)
                        if (layoutId == R.layout.widget_bento_deck) {
                            setOnClickPendingIntent(R.id.hub_body_container, refresh)
                            setOnClickPendingIntent(R.id.hub_empty_container, refresh)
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
        private const val REQUEST_CONFIG_BASE = 520000
        private const val REQUEST_CARD_TAP_BASE = 530000
    }
}

/** Per-widget, tap-scoped six-frame wave. No Handler work is queued while idle. */
internal object WidgetManualRefreshWave {
    const val FRAME_INTERVAL_MS = 120L
    const val RESTORE_AT_MS = 720L
    const val CONFIRMATION_WINDOW_MS = 2_000L

    private val generations = java.util.concurrent.ConcurrentHashMap<Int, java.util.concurrent.atomic.AtomicLong>()
    private val startedAtByWidget = java.util.concurrent.ConcurrentHashMap<Int, Long>()
    private val framesByWidget = java.util.concurrent.ConcurrentHashMap<Int, IntArray>()
    private val handlersByWidget = java.util.concurrent.ConcurrentHashMap<Int, Handler>()
    private val callbacksByWidget = java.util.concurrent.ConcurrentHashMap<Int, java.util.concurrent.CopyOnWriteArrayList<Runnable>>()
    private val darkFrames = intArrayOf(
        R.drawable.widget_water_wave_step1,
        R.drawable.widget_water_wave_step2,
        R.drawable.widget_water_wave_step3,
        R.drawable.widget_water_wave_step4,
        R.drawable.widget_water_wave_step5,
        R.drawable.widget_water_wave_step6
    )
    private val lightFrames = intArrayOf(
        R.drawable.widget_water_wave_light_step1,
        R.drawable.widget_water_wave_light_step2,
        R.drawable.widget_water_wave_light_step3,
        R.drawable.widget_water_wave_light_step4,
        R.drawable.widget_water_wave_light_step5,
        R.drawable.widget_water_wave_light_step6
    )

    fun begin(
        appWidgetId: Int,
        startedAtElapsedRealtime: Long = SystemClock.uptimeMillis(),
        isDarkSurface: Boolean = true
    ): Long {
        clearScheduledCallbacks(appWidgetId)
        val generation = generations.getOrPut(appWidgetId) { java.util.concurrent.atomic.AtomicLong(0L) }
            .incrementAndGet()
        startedAtByWidget[appWidgetId] = startedAtElapsedRealtime
        framesByWidget[appWidgetId] = if (isDarkSurface) darkFrames else lightFrames
        return generation
    }

    fun isCurrent(appWidgetId: Int, generation: Long): Boolean =
        generations[appWidgetId]?.get() == generation

    fun frameFor(appWidgetId: Int, nowElapsedRealtime: Long = SystemClock.uptimeMillis()): Int? {
        val startedAt = startedAtByWidget[appWidgetId] ?: return null
        val frames = framesByWidget[appWidgetId] ?: return null
        val elapsed = nowElapsedRealtime - startedAt
        if (elapsed !in 0 until RESTORE_AT_MS) return null
        return frames[(elapsed / FRAME_INTERVAL_MS).toInt().coerceIn(frames.indices)]
    }

    fun schedule(handler: Handler, appWidgetId: Int, generation: Long, applyStage: (Int?) -> Unit) {
        clearScheduledCallbacks(appWidgetId)
        handlersByWidget[appWidgetId] = handler
        val callbacks = java.util.concurrent.CopyOnWriteArrayList<Runnable>()
        callbacksByWidget[appWidgetId] = callbacks
        val frames = framesByWidget[appWidgetId] ?: darkFrames

        fun post(delayMillis: Long, action: () -> Unit) {
            val callback = Runnable {
                if (isCurrent(appWidgetId, generation)) action()
            }
            callbacks += callback
            handler.postDelayed(callback, delayMillis)
        }

        for (frameIndex in 1 until frames.size) {
            post(FRAME_INTERVAL_MS * frameIndex) { applyStage(frames[frameIndex]) }
        }
        post(RESTORE_AT_MS) {
            endWave(appWidgetId, generation)
            applyStage(null)
        }
    }

    fun endWave(appWidgetId: Int, generation: Long) {
        if (isCurrent(appWidgetId, generation)) {
            startedAtByWidget.remove(appWidgetId)
            framesByWidget.remove(appWidgetId)
            clearScheduledCallbacks(appWidgetId)
        }
    }

    fun cancel(appWidgetId: Int) {
        generations[appWidgetId]?.incrementAndGet()
        startedAtByWidget.remove(appWidgetId)
        framesByWidget.remove(appWidgetId)
        clearScheduledCallbacks(appWidgetId)
    }

    private fun clearScheduledCallbacks(appWidgetId: Int) {
        val handler = handlersByWidget.remove(appWidgetId)
        callbacksByWidget.remove(appWidgetId)?.forEach { callback ->
            handler?.removeCallbacks(callback)
        }
    }
}

internal object WidgetManualRefreshFeedback {
    const val CONFIRMATION_WINDOW_MS = 2_000L
    private const val PREFERENCES = "spg_widget_manual_refresh_feedback"
    private const val KEY_PREFIX = "confirmed_at_"

    fun mark(context: Context, appWidgetId: Int, nowMillis: Long = System.currentTimeMillis()) {
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return
        context.applicationContext.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
            .edit().putLong(KEY_PREFIX + appWidgetId, nowMillis).apply()
    }

    fun displayText(context: Context, appWidgetId: Int, fallback: String, nowMillis: Long = System.currentTimeMillis()): String {
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return fallback
        val prefs = context.applicationContext.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
        val key = KEY_PREFIX + appWidgetId
        val confirmedAt = prefs.getLong(key, 0L)
        val age = nowMillis - confirmedAt
        if (confirmedAt > 0L && age in 0 until CONFIRMATION_WINDOW_MS) {
            val stamp = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()).format(java.util.Date(confirmedAt))
            return "✓ $stamp"
        }
        if (confirmedAt > 0L && age >= CONFIRMATION_WINDOW_MS) prefs.edit().remove(key).apply()
        return fallback
    }

    fun clear(context: Context, appWidgetId: Int) {
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return
        context.applicationContext.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
            .edit().remove(KEY_PREFIX + appWidgetId).apply()
    }
}

private fun WidgetCardTapAction.toAction(): WidgetDeepLinkContract.Action? = when (this) {
    WidgetCardTapAction.OVERVIEW -> WidgetDeepLinkContract.Action.OVERVIEW
    WidgetCardTapAction.CHARGING -> WidgetDeepLinkContract.Action.CHARGING
    WidgetCardTapAction.ANALYSIS -> WidgetDeepLinkContract.Action.ANALYSIS
    WidgetCardTapAction.POPUP_CHECK -> WidgetDeepLinkContract.Action.POPUP_DETECTOR
    WidgetCardTapAction.CHARGER_30D -> WidgetDeepLinkContract.Action.CHARGER_BENCHMARK_30D
    WidgetCardTapAction.REFRESH_WIDGET, WidgetCardTapAction.OFF -> null
}
