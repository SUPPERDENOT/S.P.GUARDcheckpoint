package com.superdenot.powerguard.receiver

import android.content.Intent
import com.superdenot.powerguard.ui.widget.WidgetRefreshThrottle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], manifest = Config.NONE)
class WidgetPowerEventReceiverTest {
    @Test
    fun chargerBroadcastActionsResolveToImmediateWidgetTransitions() {
        assertEquals(
            WidgetPowerTransition(isCharging = true, forceImmediate = true),
            widgetPowerTransitionForAction(Intent.ACTION_POWER_CONNECTED)
        )
        assertEquals(
            WidgetPowerTransition(isCharging = false, forceImmediate = true),
            widgetPowerTransitionForAction(Intent.ACTION_POWER_DISCONNECTED)
        )
        assertNull(widgetPowerTransitionForAction(Intent.ACTION_BATTERY_CHANGED))
        assertNull(widgetPowerTransitionForAction(null))
    }

    @Test
    fun chargerTransitionBypassesChargingThrottleAndResetsTheWindow() {
        val throttle = WidgetRefreshThrottle(minimumChargingIntervalMs = 2_500L)
        assertTrue(throttle.shouldDispatch(1_000L, isCharging = true))
        assertTrue(
            "A charger transition must bypass the active charging throttle",
            throttle.shouldDispatch(1_100L, isCharging = true, forceImmediate = true)
        )
        assertFalse(throttle.shouldDispatch(1_200L, isCharging = true))
        assertTrue(throttle.shouldDispatch(1_300L, isCharging = false, forceImmediate = true))
    }
}
