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
import android.view.View
import android.widget.RemoteViews
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal fun widgetTapRefreshRequestCode(appWidgetId: Int): Int = appWidgetId + 20_000

internal fun createWidgetTapRefreshIntent(context: Context, providerClass: Class<*>, appWidgetId: Int): Intent? {
    if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return null
    return Intent(context, providerClass)
        .setAction(InstrumentWidgetProvider.ACTION_WIDGET_TAP_REFRESH)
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
        val appWidgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return
        val pending = goAsync()
        val providerClass = javaClass
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val manager = AppWidgetManager.getInstance(app)
                val component = ComponentName(app, providerClass)
                if (appWidgetId !in manager.getAppWidgetIds(component)) return@launch

                // Start the passive observer before the one-shot sample so its initial StateFlow emission cannot overwrite fresh sensor data.
                WidgetTelemetryObserver.ensureStarted(app)
                val store = WidgetSnapshotStore(app)
                val engine = BatteryMonitorEngine(app) { BatteryCurrentScaleSettings.read(app).multiplier }
                val state = engine.readCurrentState(includeProtocolDetection = false)
                val soh = store.readSnapshot().telemetry.sohPercent
                val (averageDischargeCurrentMa, averageDischargeCurrentUpdatedAtMillis) =
                    WidgetStandbyEtaReader.read(app)

                BluetoothAccessorySnapshotStore(app).write(BluetoothAccessoryReader(app).readConnectedDevices())
                store.updateTelemetry(
                    WidgetTelemetrySnapshot.from(
                        state,
                        soh,
                        averageDischargeCurrentMa,
                        averageDischargeCurrentUpdatedAtMillis
                    ),
                    forceImmediate = true
                )
                withContext(Dispatchers.Main) {
                    Toast.makeText(app, "Widget diperbarui", Toast.LENGTH_SHORT).show()
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                Log.w("PowerGuard", "Manual widget refresh failed", error)
                WidgetRefreshDispatcher.requestRefresh(
                    app,
                    isCharging = WidgetSnapshotStore(app).readSnapshot().telemetry.isCharging,
                    forceImmediate = true
                )
                withContext(Dispatchers.Main) {
                    Toast.makeText(app, "Gagal memperbarui widget", Toast.LENGTH_SHORT).show()
                }
            } finally {
                pending.finish()
            }
        }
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
                try { WidgetConfigStore(context).delete(appWidgetIds) }
                finally { onWidgetDeleted(context, appWidgetIds) }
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
        return RemoteViews(context.packageName, layoutId).apply {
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
            setTextViewText(R.id.widget_settings_button, "⚙")
            setTextColor(R.id.widget_settings_button, style.palette.accent)
            setTextViewTextSize(R.id.widget_settings_button, android.util.TypedValue.COMPLEX_UNIT_SP, 14f)
            setContentDescription(R.id.widget_settings_button, "Pengaturan widget")
            setOnClickPendingIntent(R.id.widget_settings_button, createConfigPendingIntent(context, appWidgetId))
            if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                val cardAction = config.cardTapAction.toAction()
                if (config.cardTapAction == WidgetCardTapAction.OFF) {
                    setOnClickPendingIntent(R.id.widget_root, null)
                } else if (config.cardTapAction == WidgetCardTapAction.REFRESH_WIDGET) {
                    val refreshIntent = requireNotNull(createWidgetTapRefreshIntent(context, javaClass, appWidgetId))
                    val refresh = PendingIntent.getBroadcast(context, widgetTapRefreshRequestCode(appWidgetId), refreshIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                    setOnClickPendingIntent(R.id.widget_root, refresh)
                } else {
                    setOnClickPendingIntent(R.id.widget_root,
                        WidgetDeepLinkContract.createPendingIntent(context, requireNotNull(cardAction), REQUEST_CARD_TAP_BASE + appWidgetId))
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
        const val ACTION_WIDGET_TAP_REFRESH = "com.superdenot.powerguard.ACTION_WIDGET_TAP_REFRESH"
        private const val REQUEST_CONFIG_BASE = 520000
        private const val REQUEST_CARD_TAP_BASE = 530000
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
