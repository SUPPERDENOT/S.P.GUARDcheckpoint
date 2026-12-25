package com.superdenot.powerguard.ui.viewmodel

import com.superdenot.powerguard.domain.security.PopupIncident
import com.superdenot.powerguard.domain.security.PopupRiskStatus
import com.superdenot.powerguard.domain.security.PopupSignalReason
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PopupDetectorSimulationStateTest {
    @Test
    fun simulatedIncidentsAreVisibleOnlyInTheInMemoryTimeline() {
        val samples = listOf(
            PopupIncident(
                packageName = "com.example.installed.one",
                riskScore = 82,
                status = PopupRiskStatus.SUSPICIOUS,
                reasons = listOf(PopupSignalReason.BURST_LOOP_3_PLUS),
                eventTimesMs = listOf(1_000L),
                isSimulated = true
            ),
            PopupIncident(
                packageName = "com.example.installed.two",
                riskScore = 55,
                status = PopupRiskStatus.NEEDS_REVIEW,
                reasons = listOf(PopupSignalReason.POST_UNLOCK_AMBUSH),
                eventTimesMs = listOf(2_000L),
                isSimulated = true
            )
        )
        val state = PopupDetectorUiState(
            simulatedIncidents = samples,
            simulationActive = true
        )

        assertTrue(state.currentIncidents.isEmpty())
        assertTrue(state.archivedIncidents.isEmpty())
        assertTrue(state.suspects.isEmpty())
        assertEquals(2, state.timelineEvents.size)
        assertEquals(1, state.filteredTimelineEvents.count { it.status == PopupRiskStatus.SUSPICIOUS })
        assertEquals(1, state.filteredTimelineEvents.count { it.status == PopupRiskStatus.NEEDS_REVIEW })
    }

    @Test
    fun clearingSimulationRemovesAllSampleIncidentsFromTimeline() {
        val sample = PopupIncident(
            packageName = "com.example.installed",
            riskScore = 82,
            status = PopupRiskStatus.SUSPICIOUS,
            reasons = listOf(PopupSignalReason.BURST_LOOP_3_PLUS),
            eventTimesMs = listOf(1_000L),
            isSimulated = true
        )
        val active = PopupDetectorUiState(simulatedIncidents = listOf(sample), simulationActive = true)
        val cleared = active.copy(simulatedIncidents = emptyList(), simulationActive = false)

        assertTrue(cleared.timelineEvents.isEmpty())
        assertTrue(cleared.suspects.isEmpty())
    }
}
