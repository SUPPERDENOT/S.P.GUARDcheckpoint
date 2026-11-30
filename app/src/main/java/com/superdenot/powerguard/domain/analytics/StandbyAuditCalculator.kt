package com.superdenot.powerguard.domain.analytics

import kotlin.math.abs

/**
 * A persisted battery-history observation used by the standby audit.
 *
 * Wall-clock timestamps are used only to measure the spacing between stored samples.
 * A sample is considered non-charging only when Android explicitly exposed that status.
 */
data class StandbyAuditSample(
    val timestampMs: Long,
    val batteryLevelPercent: Int?,
    val currentMa: Int?,
    val isChargingStatusAvailable: Boolean,
    val isCharging: Boolean
)

interface StandbyAuditClock {
    fun elapsedRealtimeMillis(): Long
    fun uptimeMillis(): Long
}

data class StandbyDrainResult(
    val hasSufficientData: Boolean,
    val drainPercentPerHour: Double?,
    val averageCurrentMa: Double?,
    val analyzedDurationMs: Long,
    val currentCoverageDurationMs: Long,
    val contributingSegmentCount: Int
)

data class DeepSleepRatioResult(
    val deepSleepPercent: Double?,
    val awakePercent: Double?,
    val elapsedRealtimeMs: Long,
    val uptimeMs: Long
)

object StandbyAuditCalculator {
    const val MINIMUM_ANALYSIS_DURATION_MS = 30L * 60L * 1_000L
    const val MAX_CONTIGUOUS_SAMPLE_GAP_MS = 5L * 60L * 1_000L

    fun calculateDrain(
        samples: List<StandbyAuditSample>,
        minimumDurationMs: Long = MINIMUM_ANALYSIS_DURATION_MS,
        maximumSampleGapMs: Long = MAX_CONTIGUOUS_SAMPLE_GAP_MS
    ): StandbyDrainResult {
        val minimumDuration = minimumDurationMs.coerceAtLeast(1L)
        val maximumGap = maximumSampleGapMs.coerceAtLeast(1L)
        val segments = splitContiguousNonChargingSegments(samples, maximumGap)

        var analyzedDurationMs = 0L
        var totalBatteryDropPercent = 0.0
        var currentCoverageDurationMs = 0L
        var currentWeightedMilliampMs = 0.0
        var contributingSegments = 0

        segments.forEach { segment ->
            var segmentContributed = false
            for (index in 1 until segment.size) {
                val previous = segment[index - 1]
                val current = segment[index]
                val durationMs = current.timestampMs - previous.timestampMs
                if (durationMs <= 0L || durationMs > maximumGap) continue

                val previousLevel = previous.batteryLevelPercent?.takeIf { it in 0..100 } ?: continue
                val currentLevel = current.batteryLevelPercent?.takeIf { it in 0..100 } ?: continue
                val batteryDrop = previousLevel - currentLevel

                // A rising level while explicitly discharging is anomalous; do not count
                // this interval as either standby drain or current coverage.
                if (batteryDrop < 0) continue

                analyzedDurationMs += durationMs
                totalBatteryDropPercent += batteryDrop.toDouble()
                segmentContributed = true

                val previousCurrent = previous.currentMa
                val currentCurrent = current.currentMa
                if (previousCurrent != null && currentCurrent != null) {
                    val averageIntervalCurrent = (
                        abs(previousCurrent.toLong()) + abs(currentCurrent.toLong())
                    ) / 2.0
                    currentWeightedMilliampMs += averageIntervalCurrent * durationMs.toDouble()
                    currentCoverageDurationMs += durationMs
                }
            }
            if (segmentContributed) contributingSegments++
        }

        val durationHours = analyzedDurationMs / 3_600_000.0
        val drainRate = if (analyzedDurationMs > 0L) {
            totalBatteryDropPercent / durationHours
        } else {
            Double.NaN
        }
        val averageCurrent = if (currentCoverageDurationMs >= minimumDuration) {
            currentWeightedMilliampMs / currentCoverageDurationMs.toDouble()
        } else {
            null
        }
        val enoughData = analyzedDurationMs >= minimumDuration &&
            analyzedDurationMs > 0L &&
            drainRate.isFinite() &&
            drainRate >= 0.0

        return StandbyDrainResult(
            hasSufficientData = enoughData,
            drainPercentPerHour = drainRate.takeIf { enoughData && it.isFinite() },
            averageCurrentMa = averageCurrent?.takeIf { it.isFinite() && it >= 0.0 },
            analyzedDurationMs = analyzedDurationMs,
            currentCoverageDurationMs = currentCoverageDurationMs,
            contributingSegmentCount = contributingSegments
        )
    }

    fun calculateDeepSleepRatio(clock: StandbyAuditClock): DeepSleepRatioResult {
        val elapsedRealtime = clock.elapsedRealtimeMillis()
        val uptime = clock.uptimeMillis()
        if (elapsedRealtime <= 0L || uptime < 0L) {
            return DeepSleepRatioResult(
                deepSleepPercent = null,
                awakePercent = null,
                elapsedRealtimeMs = elapsedRealtime,
                uptimeMs = uptime
            )
        }

        // elapsedRealtime includes deep sleep; uptimeMillis excludes time spent in deep sleep.
        val boundedUptime = uptime.coerceAtMost(elapsedRealtime)
        val deepSleepMs = (elapsedRealtime - boundedUptime).coerceAtLeast(0L)
        val deepSleepPercent = deepSleepMs.toDouble() / elapsedRealtime.toDouble() * 100.0
        val awakePercent = boundedUptime.toDouble() / elapsedRealtime.toDouble() * 100.0

        return DeepSleepRatioResult(
            deepSleepPercent = deepSleepPercent.takeIf { it.isFinite() }?.coerceIn(0.0, 100.0),
            awakePercent = awakePercent.takeIf { it.isFinite() }?.coerceIn(0.0, 100.0),
            elapsedRealtimeMs = elapsedRealtime,
            uptimeMs = uptime
        )
    }

    private fun splitContiguousNonChargingSegments(
        samples: List<StandbyAuditSample>,
        maximumSampleGapMs: Long
    ): List<List<StandbyAuditSample>> {
        val sorted = samples.sortedBy { it.timestampMs }
        val segments = mutableListOf<List<StandbyAuditSample>>()
        var currentSegment = mutableListOf<StandbyAuditSample>()

        fun finishSegment() {
            if (currentSegment.size >= 2) segments += currentSegment.toList()
            currentSegment = mutableListOf()
        }

        sorted.forEach { sample ->
            if (!sample.isChargingStatusAvailable || sample.isCharging) {
                finishSegment()
                return@forEach
            }

            val previous = currentSegment.lastOrNull()
            if (previous != null) {
                val gap = sample.timestampMs - previous.timestampMs
                if (gap <= 0L || gap > maximumSampleGapMs) finishSegment()
            }
            currentSegment += sample
        }
        finishSegment()
        return segments
    }
}
