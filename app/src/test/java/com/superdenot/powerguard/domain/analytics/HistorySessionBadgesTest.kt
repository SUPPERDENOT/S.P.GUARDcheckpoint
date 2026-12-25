package com.superdenot.powerguard.domain.analytics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HistorySessionBadgesTest {
    @Test
    fun completedZeroDeltaSessionRendersOneZeroPercentBadge() {
        val state = resolveHistorySessionBadges(
            isActive = false,
            deltaPercent = 0,
            anomalies = listOf(SessionAnomaly.ZERO_PERCENT_GAIN, SessionAnomaly.CHARGE_SPIKE)
        )
        assertTrue(state.showZeroPercentGain)
        assertEquals(listOf(SessionAnomaly.CHARGE_SPIKE), state.visibleAnomalies)
    }

    @Test
    fun activeOrPositiveDeltaSessionDoesNotRenderExplicitZeroGainBadge() {
        assertEquals(
            false,
            resolveHistorySessionBadges(false, 5, listOf(SessionAnomaly.ZERO_PERCENT_GAIN)).showZeroPercentGain
        )
        assertEquals(
            false,
            resolveHistorySessionBadges(true, 0, listOf(SessionAnomaly.ZERO_PERCENT_GAIN)).showZeroPercentGain
        )
    }
}
