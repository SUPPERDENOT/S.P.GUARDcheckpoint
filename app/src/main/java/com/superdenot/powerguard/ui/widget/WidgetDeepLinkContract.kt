package com.superdenot.powerguard.ui.widget

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.superdenot.powerguard.MainActivity

/** Explicit, immutable launcher-widget actions. No implicit broadcasts are used. */
object WidgetDeepLinkContract {
    const val EXTRA_WIDGET_ACTION = "com.superdenot.powerguard.widget.ACTION"
    const val EXTRA_OPEN_PERMISSIONS = "com.superdenot.powerguard.extra.OPEN_PERMISSIONS"
    const val ACTION_OVERVIEW = "overview"
    const val ACTION_CHARGING = "charging"
    const val ACTION_ANALYSIS = "analysis"
    const val ACTION_POPUP_DETECTOR = "popup_detector"
    const val ACTION_CHARGER_BENCHMARK_30D = "charger_benchmark_30d"
    const val ACTION_CHARGER_BENCHMARK = "charger_benchmark"

    enum class Action(val value: String, val destinationTab: Int) {
        OVERVIEW(ACTION_OVERVIEW, 0),
        CHARGING(ACTION_CHARGING, 1),
        ANALYSIS(ACTION_ANALYSIS, 2),
        POPUP_DETECTOR(ACTION_POPUP_DETECTOR, 2),
        CHARGER_BENCHMARK_30D(ACTION_CHARGER_BENCHMARK_30D, 1),
        CHARGER_BENCHMARK(ACTION_CHARGER_BENCHMARK, 1);

        val opensPopupDetector: Boolean get() = this == POPUP_DETECTOR
        val opensChargerBenchmark: Boolean
            get() = this == CHARGER_BENCHMARK_30D || this == CHARGER_BENCHMARK
    }

    fun createPermissionIntent(context: Context): Intent = Intent(context, MainActivity::class.java).apply { putExtra(EXTRA_OPEN_PERMISSIONS, true); flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP }

    fun createIntent(context: Context, action: Action): Intent =
        Intent(context, MainActivity::class.java).apply {
            putExtra(EXTRA_WIDGET_ACTION, action.value)
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }

    fun createPendingIntent(context: Context, action: Action, requestCode: Int): PendingIntent =
        PendingIntent.getActivity(
            context,
            requestCode,
            createIntent(context, action),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    fun consumeAction(intent: Intent?): Action? {
        val raw = intent?.getStringExtra(EXTRA_WIDGET_ACTION) ?: return null
        intent.removeExtra(EXTRA_WIDGET_ACTION)
        return Action.values().firstOrNull { it.value == raw }
    }
}
