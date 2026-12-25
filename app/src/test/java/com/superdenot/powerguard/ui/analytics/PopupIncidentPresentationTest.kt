package com.superdenot.powerguard.ui.analytics

import com.superdenot.powerguard.domain.security.PopupIncident
import com.superdenot.powerguard.domain.security.PopupRiskStatus
import com.superdenot.powerguard.domain.security.PopupSignalReason
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PopupIncidentPresentationTest {
    @Test
    fun simulatedPostUnlockReasonIsNotRepeatedBelowItsSummary() {
        val incident = PopupIncident(
            packageName = "com.android.vending",
            riskScore = 55,
            status = PopupRiskStatus.NEEDS_REVIEW,
            reasons = listOf(PopupSignalReason.POST_UNLOCK_AMBUSH),
            eventTimesMs = listOf(1_000L),
            isSimulated = true
        )

        assertEquals("Muncul segera setelah layar dibuka", incidentSummary(incident))
        assertTrue(incidentReasonLabels(incident).isEmpty())
    }
}
