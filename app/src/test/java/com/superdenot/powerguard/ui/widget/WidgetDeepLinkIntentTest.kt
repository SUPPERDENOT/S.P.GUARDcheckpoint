package com.superdenot.powerguard.ui.widget

import android.content.Context
import androidx.compose.runtime.MutableState
import com.superdenot.powerguard.MainActivity
import com.superdenot.powerguard.PowerGuardTestApplication
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = PowerGuardTestApplication::class, manifest = Config.NONE)
class WidgetDeepLinkIntentTest {
    @Test
    fun bentoPermissionDeepLinkOpensMainActivityPermissionModal() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val intent = WidgetDeepLinkContract.createPermissionIntent(context)
        assertEquals(MainActivity::class.java.name, intent.component?.className)
        assertTrue(intent.getBooleanExtra(WidgetDeepLinkContract.EXTRA_OPEN_PERMISSIONS, false))
        assertTrue(intent.flags and android.content.Intent.FLAG_ACTIVITY_SINGLE_TOP != 0)
    }

    @Test
    fun popupActionIsExplicitAndTargetsPopupDetectorRoute() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val intent = WidgetDeepLinkContract.createIntent(context, WidgetDeepLinkContract.Action.POPUP_DETECTOR)

        assertEquals("com.superdenot.powerguard.MainActivity", intent.component?.className)
        assertEquals(
            WidgetDeepLinkContract.ACTION_POPUP_DETECTOR,
            intent.getStringExtra(WidgetDeepLinkContract.EXTRA_WIDGET_ACTION)
        )
        assertTrue(intent.flags and android.content.Intent.FLAG_ACTIVITY_SINGLE_TOP != 0)
        assertEquals(2, WidgetDeepLinkContract.Action.POPUP_DETECTOR.destinationTab)
        assertTrue(WidgetDeepLinkContract.Action.POPUP_DETECTOR.opensPopupDetector)
        assertEquals(WidgetDeepLinkContract.Action.POPUP_DETECTOR, WidgetDeepLinkContract.consumeAction(intent))
        assertEquals(null, WidgetDeepLinkContract.consumeAction(intent))
    }

    @Test
    fun onNewIntentDispatchesOverviewToAnAlreadyExistingActivityInstance() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val activity = MainActivity()
        val intent = WidgetDeepLinkContract.createIntent(context, WidgetDeepLinkContract.Action.OVERVIEW)

        val onNewIntent = MainActivity::class.java
            .getDeclaredMethod("onNewIntent", android.content.Intent::class.java)
            .apply { isAccessible = true }
        onNewIntent.invoke(activity, intent)

        val actionField = MainActivity::class.java.getDeclaredField("lastWidgetAction").apply { isAccessible = true }
        val requestField = MainActivity::class.java.getDeclaredField("widgetActionRequest").apply { isAccessible = true }
        @Suppress("UNCHECKED_CAST")
        val actionState = actionField.get(activity) as MutableState<WidgetDeepLinkContract.Action?>
        @Suppress("UNCHECKED_CAST")
        val requestState = requestField.get(activity) as MutableState<Int>

        assertEquals(WidgetDeepLinkContract.Action.OVERVIEW, actionState.value)
        assertEquals(1, requestState.value)
        assertEquals(null, activity.intent.getStringExtra(WidgetDeepLinkContract.EXTRA_WIDGET_ACTION))
    }

    @Test
    fun allThreeWidgetActionsUseImmutableActivityPendingIntents() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val actions = listOf(
            WidgetDeepLinkContract.Action.POPUP_DETECTOR,
            WidgetDeepLinkContract.Action.CHARGER_BENCHMARK_30D,
            WidgetDeepLinkContract.Action.CHARGER_BENCHMARK
        )
        actions.forEachIndexed { index, action ->
            val pendingIntent = WidgetDeepLinkContract.createPendingIntent(context, action, 5100 + index)
            assertTrue(pendingIntent.isImmutable)
            assertEquals(context.packageName, pendingIntent.creatorPackage)
        }
    }

    @Test
    fun benchmarkActionsRemainDistinctAndCreateImmutablePendingIntents() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val thirtyDayIntent = WidgetDeepLinkContract.createIntent(
            context,
            WidgetDeepLinkContract.Action.CHARGER_BENCHMARK_30D
        )
        val chargerIntent = WidgetDeepLinkContract.createIntent(
            context,
            WidgetDeepLinkContract.Action.CHARGER_BENCHMARK
        )
        assertEquals(
            WidgetDeepLinkContract.ACTION_CHARGER_BENCHMARK_30D,
            thirtyDayIntent.getStringExtra(WidgetDeepLinkContract.EXTRA_WIDGET_ACTION)
        )
        assertEquals(
            WidgetDeepLinkContract.ACTION_CHARGER_BENCHMARK,
            chargerIntent.getStringExtra(WidgetDeepLinkContract.EXTRA_WIDGET_ACTION)
        )
        assertEquals(1, WidgetDeepLinkContract.Action.CHARGER_BENCHMARK_30D.destinationTab)
        assertEquals(1, WidgetDeepLinkContract.Action.CHARGER_BENCHMARK.destinationTab)
        assertTrue(WidgetDeepLinkContract.Action.CHARGER_BENCHMARK_30D.opensChargerBenchmark)
        assertTrue(WidgetDeepLinkContract.Action.CHARGER_BENCHMARK.opensChargerBenchmark)

        val pendingIntent = WidgetDeepLinkContract.createPendingIntent(
            context,
            WidgetDeepLinkContract.Action.CHARGER_BENCHMARK,
            requestCode = 401
        )
        assertNotNull(pendingIntent)
        assertTrue(pendingIntent.isImmutable)
    }
}
