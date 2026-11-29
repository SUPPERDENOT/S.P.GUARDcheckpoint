package com.superdenot.powerguard.ui.analytics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PopupDetectorOpenTriggerTest {
    @Test
    fun pendingTileLaunchTargetsAnalyticsActivityAndOpensDetectorSheet() {
        val route = popupDetectorLaunchRoute(requestId = 1)

        assertEquals(2, route?.bottomNavigationTab)
        assertEquals(2, route?.analyticsSubTab)
        assertEquals(2, resolveInitialAnalyticsSubTab(listOf(1, 2), 1, 1))
        assertEquals(1, resolveInitialAnalyticsSubTab(listOf(1, 2), 1, 0))
        assertTrue(route?.opensDetectorSheet == true)
    }

    @Test
    fun consumedTileLaunchHasNoNavigationRoute() {
        assertNull(popupDetectorLaunchRoute(requestId = 0))
    }

    @Test
    fun consumedTileRequestCannotBeDeliveredAgain() {
        val issued = PopupDetectorOpenTrigger().issue()
        val requestId = issued.pendingRequestId

        assertEquals(1, requestId)
        val consumed = issued.consume(requestId)

        assertEquals(0, consumed.pendingRequestId)
        assertEquals(consumed, consumed.consume(requestId))
        assertEquals(0, consumed.consume(requestId).pendingRequestId)

        val nextLaunch = consumed.issue()
        assertEquals(2, nextLaunch.pendingRequestId)
    }

    @Test
    fun staleAcknowledgementCannotConsumeANewerTileRequest() {
        val firstLaunch = PopupDetectorOpenTrigger().issue()
        val secondLaunch = firstLaunch.issue()

        val afterStaleAcknowledgement = secondLaunch.consume(firstLaunch.pendingRequestId)

        assertEquals(2, afterStaleAcknowledgement.pendingRequestId)
        assertEquals(2, afterStaleAcknowledgement.consume(2).consumedRequestId)
        assertEquals(0, afterStaleAcknowledgement.consume(2).pendingRequestId)
    }
}
