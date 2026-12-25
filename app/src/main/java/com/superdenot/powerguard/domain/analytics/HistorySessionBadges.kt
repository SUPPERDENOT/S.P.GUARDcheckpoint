package com.superdenot.powerguard.domain.analytics

internal data class HistorySessionBadgeState(
    val showZeroPercentGain: Boolean,
    val visibleAnomalies: List<SessionAnomaly>
)

internal fun resolveHistorySessionBadges(
    isActive: Boolean,
    deltaPercent: Int?,
    anomalies: List<SessionAnomaly>
): HistorySessionBadgeState {
    val showZeroGain = !isActive && deltaPercent == 0
    return HistorySessionBadgeState(
        showZeroPercentGain = showZeroGain,
        visibleAnomalies = if (showZeroGain) anomalies.filterNot { it == SessionAnomaly.ZERO_PERCENT_GAIN } else anomalies
    )
}
