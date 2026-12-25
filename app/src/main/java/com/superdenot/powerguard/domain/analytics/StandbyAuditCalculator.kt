package com.superdenot.powerguard.domain.analytics

import kotlin.math.abs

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

data class StandbyCheckpoint(
    val timestampMs: Long,
    val elapsedRealtimeMs: Long,
    val bootEpochMs: Long,
    val uptimeMs: Long,
    val levelPercent: Int,
    val chargeCounterUah: Long?
)

data class StandbyChargingSession(
    val startTimeMs: Long,
    val endTimeMs: Long?
)

data class StandbyAuditSnapshot(
    val timestampMs: Long,
    val elapsedRealtimeMs: Long,
    val bootEpochMs: Long,
    val uptimeMs: Long,
    val levelNow: Int,
    val isCharging: Boolean,
    val isChargingStatusAvailable: Boolean,
    val chargeCounterNowUah: Long?,
    val calibratedFullChargeCounterUah: Long?,
    val chargingSessions: List<StandbyChargingSession> = emptyList()
)

enum class StandbyDrainPrecision(val displayLabel: String) {
    CHARGE_COUNTER("Sub-1%"),
    BATTERY_LEVEL("Level %")
}

data class StandbyCompletedWindow(
    val drainPercentPerHour: Double,
    val averageCurrentMa: Double?,
    val durationMs: Long,
    val deepSleepPercent: Double?,
    val precision: StandbyDrainPrecision
)

data class StandbyDrainSummary(
    val bestDrainPctPerHour: Double? = null,
    val worstDrainPctPerHour: Double? = null,
    val completedWindowCount: Int = 0,
    val lastWindow: StandbyCompletedWindow? = null
)

sealed interface StandbyCheckpointAction {
    data class SetNewAnchor(val checkpoint: StandbyCheckpoint) : StandbyCheckpointAction
    data object KeepAnchor : StandbyCheckpointAction
    data class RollAndRecordWindow(
        val completedWindow: StandbyCompletedWindow,
        val nextAnchor: StandbyCheckpoint?
    ) : StandbyCheckpointAction
    data object ClearAnchor : StandbyCheckpointAction
    data object DiscardStaleAnchor : StandbyCheckpointAction
    data class ResetAnchor(val checkpoint: StandbyCheckpoint) : StandbyCheckpointAction
}

data class StandbyAuditEvaluation(
    val checkpointAction: StandbyCheckpointAction,
    val nextCheckpoint: StandbyCheckpoint?,
    val summary: StandbyDrainSummary,
    val activeElapsedMinutes: Long,
    val activeWindowDurationMs: Long,
    val activeWindowDeepSleepPercent: Double?,
    val latestWindow: StandbyCompletedWindow?,
    val estimatedRemainingStandbyHours: Double?,
    val statusMessage: String
)

object StandbyAuditCalculator {
    const val MINIMUM_WINDOW_DURATION_MS = 30L * 60L * 1_000L
    const val MAXIMUM_WINDOW_DURATION_MS = 24L * 60L * 60L * 1_000L
    const val CHARGE_COUNTER_MIN_UAH = 100_000L
    const val CHARGE_COUNTER_MAX_UAH = 20_000_000L
    const val BOOT_EPOCH_DRIFT_TOLERANCE_MS = 5_000L
    const val MINIMUM_AUTONOMY_DRAIN_PERCENT_PER_HOUR = 0.05
    const val MINIMUM_STANDBY_DEEP_SLEEP_PERCENT = 50.0
    const val MAXIMUM_STANDBY_DRAIN_PERCENT_PER_HOUR = 8.0

    fun evaluate(
        snapshot: StandbyAuditSnapshot,
        checkpoint: StandbyCheckpoint?,
        historySummary: StandbyDrainSummary
    ): StandbyAuditEvaluation {
        val safeHistorySummary = sanitizeHistorySummary(historySummary)
        val safeLevel = snapshot.levelNow.takeIf { it in 0..100 }
        if (!snapshot.isChargingStatusAvailable || safeLevel == null) {
            return evaluation(
                action = StandbyCheckpointAction.KeepAnchor,
                checkpoint = checkpoint,
                summary = safeHistorySummary,
                elapsedMs = 0L,
                activeDeepSleep = null,
                latestWindow = null,
                levelNow = safeLevel,
                status = "Status baterai belum tersedia; checkpoint dipertahankan."
            )
        }

        val freshAnchor = snapshot.toCheckpoint(safeLevel)
        if (checkpoint == null) {
            return if (snapshot.isCharging) {
                evaluation(
                    StandbyCheckpointAction.ClearAnchor, null, safeHistorySummary, 0L,
                    null, null, safeLevel, "Standby tidak dilacak saat charger terhubung."
                )
            } else {
                evaluation(
                    StandbyCheckpointAction.SetNewAnchor(freshAnchor), freshAnchor,
                    safeHistorySummary, 0L, null, null, safeLevel,
                    "Checkpoint standby baru dibuat."
                )
            }
        }

        val elapsedDelta = snapshot.elapsedRealtimeMs - checkpoint.elapsedRealtimeMs
        val bootEpochDelta = snapshot.bootEpochMs - checkpoint.bootEpochMs
        if (elapsedDelta < 0L || abs(bootEpochDelta) > BOOT_EPOCH_DRIFT_TOLERANCE_MS) {
            return evaluation(
                StandbyCheckpointAction.DiscardStaleAnchor, null, safeHistorySummary, 0L,
                null, null, safeLevel, "Checkpoint lama dibuang karena perangkat terdeteksi reboot."
            )
        }
        if (elapsedDelta == 0L) {
            return evaluation(
                StandbyCheckpointAction.KeepAnchor, checkpoint, safeHistorySummary, 0L,
                0.0, null, safeLevel, "Menunggu interval pengukuran berikutnya."
            )
        }

        val sessionOverlap = snapshot.chargingSessions.any { session ->
            session.startTimeMs < snapshot.timestampMs &&
                (session.endTimeMs == null || session.endTimeMs > checkpoint.timestampMs)
        }
        val counterIncreased = isSaneCounter(checkpoint.chargeCounterUah) &&
            isSaneCounter(snapshot.chargeCounterNowUah) &&
            snapshot.chargeCounterNowUah!! > checkpoint.chargeCounterUah!!
        if (sessionOverlap || safeLevel > checkpoint.levelPercent || counterIncreased) {
            val action = if (snapshot.isCharging) {
                StandbyCheckpointAction.ClearAnchor
            } else {
                StandbyCheckpointAction.ResetAnchor(freshAnchor)
            }
            val next = if (snapshot.isCharging) null else freshAnchor
            return evaluation(
                action, next, safeHistorySummary, 0L, null, null, safeLevel,
                "Checkpoint direset karena terdeteksi indikasi pengisian di tengah jendela."
            )
        }

        val activeDeepSleep = calculateWindowDeepSleepPercent(
            deltaElapsedRealtimeMs = elapsedDelta,
            deltaUptimeMs = snapshot.uptimeMs - checkpoint.uptimeMs
        )
        val elapsedMinutes = elapsedDelta / 60_000L
        val reachesMinimum = elapsedDelta >= MINIMUM_WINDOW_DURATION_MS
        val reachedCap = elapsedDelta >= MAXIMUM_WINDOW_DURATION_MS
        val validCounterDelta = isSaneCounter(checkpoint.chargeCounterUah) &&
            isSaneCounter(snapshot.chargeCounterNowUah) &&
            snapshot.chargeCounterNowUah!! <= checkpoint.chargeCounterUah!!
        val counterShowsDrain = validCounterDelta &&
            snapshot.chargeCounterNowUah!! < checkpoint.chargeCounterUah!!
        val levelShowsDrain = safeLevel < checkpoint.levelPercent
        val shouldComplete = reachesMinimum && (snapshot.isCharging || reachedCap || levelShowsDrain || counterShowsDrain)

        if (!shouldComplete) {
            return evaluation(
                StandbyCheckpointAction.KeepAnchor, checkpoint, safeHistorySummary,
                elapsedDelta, activeDeepSleep, null, safeLevel,
                if (reachesMinimum) "Jendela valid; menunggu perubahan drain atau batas 24 jam."
                else "Pelacakan aktif: $elapsedMinutes / 30 mnt."
            )
        }

        val completed = calculateCompletedWindow(
            checkpoint = checkpoint,
            snapshot = snapshot,
            durationMs = elapsedDelta,
            deepSleepPercent = activeDeepSleep
        )
        val updatedSummary = completed?.let { recordWindow(safeHistorySummary, it) } ?: safeHistorySummary
        val nextAnchor = if (snapshot.isCharging || reachedCap) {
            if (snapshot.isCharging) null else freshAnchor
        } else {
            freshAnchor
        }
        val action = if (completed != null) {
            StandbyCheckpointAction.RollAndRecordWindow(completed, nextAnchor)
        } else if (snapshot.isCharging) {
            StandbyCheckpointAction.ClearAnchor
        } else {
            StandbyCheckpointAction.ResetAnchor(freshAnchor)
        }
        return evaluation(
            action, nextAnchor, updatedSummary, 0L, null, completed, safeLevel,
            when {
                snapshot.isCharging -> "Jendela standby selesai; checkpoint dibersihkan saat charger terhubung."
                reachedCap -> "Batas 24 jam tercapai; jendela dicatat dan checkpoint digulirkan."
                completed != null -> "Jendela standby valid berhasil dicatat."
                else -> "Jendela tidak menghasilkan data drain yang valid; checkpoint direset."
            }
        )
    }

    fun calculateWindowDeepSleepPercent(
        deltaElapsedRealtimeMs: Long,
        deltaUptimeMs: Long
    ): Double? {
        if (deltaElapsedRealtimeMs <= 0L || deltaUptimeMs < 0L) return null
        val deepSleepMs = (deltaElapsedRealtimeMs - deltaUptimeMs).coerceAtLeast(0L)
        return (deepSleepMs.toDouble() / deltaElapsedRealtimeMs.toDouble() * 100.0)
            .takeIf { it.isFinite() }
            ?.coerceIn(0.0, 100.0)
    }

    fun calculateDeepSleepRatio(clock: StandbyAuditClock): DeepSleepRatioResult =
        calculateDeepSleepRatio(clock.elapsedRealtimeMillis(), clock.uptimeMillis())

    fun calculateDeepSleepRatio(elapsedRealtimeMs: Long, uptimeMs: Long): DeepSleepRatioResult {
        if (elapsedRealtimeMs <= 0L || uptimeMs < 0L) {
            return DeepSleepRatioResult(null, null, elapsedRealtimeMs, uptimeMs)
        }
        val boundedUptime = uptimeMs.coerceAtMost(elapsedRealtimeMs)
        val deepSleepMs = (elapsedRealtimeMs - boundedUptime).coerceAtLeast(0L)
        return DeepSleepRatioResult(
            deepSleepPercent = (deepSleepMs.toDouble() / elapsedRealtimeMs.toDouble() * 100.0)
                .takeIf { it.isFinite() }?.coerceIn(0.0, 100.0),
            awakePercent = (boundedUptime.toDouble() / elapsedRealtimeMs.toDouble() * 100.0)
                .takeIf { it.isFinite() }?.coerceIn(0.0, 100.0),
            elapsedRealtimeMs = elapsedRealtimeMs,
            uptimeMs = uptimeMs
        )
    }

    fun calculateDrain(
        samples: List<StandbyAuditSample>,
        minimumDurationMs: Long = MINIMUM_WINDOW_DURATION_MS,
        maximumSampleGapMs: Long = 5L * 60L * 1_000L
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
        val drainRate = if (analyzedDurationMs > 0L) totalBatteryDropPercent / durationHours else Double.NaN
        val averageCurrent = if (currentCoverageDurationMs >= minimumDuration) {
            currentWeightedMilliampMs / currentCoverageDurationMs.toDouble()
        } else null
        val enoughData = analyzedDurationMs >= minimumDuration &&
            analyzedDurationMs > 0L && drainRate.isFinite() && drainRate >= 0.0
        return StandbyDrainResult(
            hasSufficientData = enoughData,
            drainPercentPerHour = drainRate.takeIf { enoughData && it.isFinite() },
            averageCurrentMa = averageCurrent?.takeIf { it.isFinite() && it >= 0.0 },
            analyzedDurationMs = analyzedDurationMs,
            currentCoverageDurationMs = currentCoverageDurationMs,
            contributingSegmentCount = contributingSegments
        )
    }

    private fun calculateCompletedWindow(
        checkpoint: StandbyCheckpoint,
        snapshot: StandbyAuditSnapshot,
        durationMs: Long,
        deepSleepPercent: Double?
    ): StandbyCompletedWindow? {
        if (durationMs < MINIMUM_WINDOW_DURATION_MS || durationMs <= 0L) return null
        val durationHours = durationMs / 3_600_000.0
        val startCounter = checkpoint.chargeCounterUah
        val endCounter = snapshot.chargeCounterNowUah
        val fullReference = snapshot.calibratedFullChargeCounterUah
            ?.takeIf(::isSaneCounter)
            ?: if (checkpoint.levelPercent in 5..100 && isSaneCounter(startCounter)) {
                (startCounter!! / (checkpoint.levelPercent / 100.0)).toLong()
                    .takeIf { it in CHARGE_COUNTER_MIN_UAH..CHARGE_COUNTER_MAX_UAH }
            } else null
        val useCounter = isSaneCounter(startCounter) &&
            isSaneCounter(endCounter) &&
            endCounter!! <= startCounter!! &&
            fullReference != null
        val precision = if (useCounter) StandbyDrainPrecision.CHARGE_COUNTER else StandbyDrainPrecision.BATTERY_LEVEL
        val dropPercent = if (useCounter) {
            (startCounter!! - endCounter!!).toDouble() / fullReference!!.toDouble() * 100.0
        } else {
            (checkpoint.levelPercent - snapshot.levelNow).toDouble()
        }
        if (!dropPercent.isFinite() || dropPercent < 0.0) return null
        val drainRate = dropPercent / durationHours
        if (!drainRate.isFinite() || drainRate < 0.0) return null
        val averageCurrent = when {
            useCounter -> (startCounter!! - endCounter!!).toDouble() / 1_000.0 / durationHours
            fullReference != null -> (dropPercent * fullReference.toDouble() / 100.0) / 1_000.0 / durationHours
            else -> null
        }?.takeIf { it.isFinite() && it >= 0.0 }
        val completedWindow = StandbyCompletedWindow(
            drainPercentPerHour = drainRate,
            averageCurrentMa = averageCurrent,
            durationMs = durationMs,
            deepSleepPercent = deepSleepPercent,
            precision = precision
        )
        return completedWindow.takeIf(::isEligibleStandbyWindow)
    }

    private fun recordWindow(
        previous: StandbyDrainSummary,
        window: StandbyCompletedWindow
    ) = StandbyDrainSummary(
        bestDrainPctPerHour = minOfNullable(previous.bestDrainPctPerHour, window.drainPercentPerHour),
        worstDrainPctPerHour = maxOfNullable(previous.worstDrainPctPerHour, window.drainPercentPerHour),
        completedWindowCount = previous.completedWindowCount + 1,
        lastWindow = window
    )

    private fun evaluation(
        action: StandbyCheckpointAction,
        checkpoint: StandbyCheckpoint?,
        summary: StandbyDrainSummary,
        elapsedMs: Long,
        activeDeepSleep: Double?,
        latestWindow: StandbyCompletedWindow?,
        levelNow: Int?,
        status: String
    ): StandbyAuditEvaluation {
        val rate = latestWindow?.drainPercentPerHour ?: summary.lastWindow?.drainPercentPerHour
        val autonomy = rate?.takeIf {
            it.isFinite() && it >= MINIMUM_AUTONOMY_DRAIN_PERCENT_PER_HOUR && levelNow != null
        }?.let { levelNow!!.toDouble() / it }?.takeIf { it.isFinite() && it >= 0.0 }
        return StandbyAuditEvaluation(
            checkpointAction = action,
            nextCheckpoint = checkpoint,
            summary = summary,
            activeElapsedMinutes = elapsedMs / 60_000L,
            activeWindowDurationMs = elapsedMs,
            activeWindowDeepSleepPercent = activeDeepSleep,
            latestWindow = latestWindow ?: summary.lastWindow,
            estimatedRemainingStandbyHours = autonomy,
            statusMessage = status
        )
    }

    private fun StandbyAuditSnapshot.toCheckpoint(level: Int) = StandbyCheckpoint(
        timestampMs = timestampMs,
        elapsedRealtimeMs = elapsedRealtimeMs,
        bootEpochMs = bootEpochMs,
        uptimeMs = uptimeMs,
        levelPercent = level,
        chargeCounterUah = chargeCounterNowUah
    )

    private fun sanitizeHistorySummary(summary: StandbyDrainSummary): StandbyDrainSummary {
        val hasPollutedAggregate = listOfNotNull(
            summary.bestDrainPctPerHour,
            summary.worstDrainPctPerHour
        ).any { !isEligibleStandbyDrainRate(it) }
        val hasPollutedLastWindow = summary.lastWindow?.let { !isEligibleStandbyWindow(it) } == true
        return if (hasPollutedAggregate || hasPollutedLastWindow) {
            // Aggregate-only persistence cannot reconstruct a trustworthy count or ranking.
            StandbyDrainSummary()
        } else {
            summary
        }
    }

    private fun isEligibleStandbyWindow(window: StandbyCompletedWindow): Boolean =
        window.durationMs >= MINIMUM_WINDOW_DURATION_MS &&
            isEligibleStandbyDrainRate(window.drainPercentPerHour) &&
            window.deepSleepPercent?.let {
                it.isFinite() && it >= MINIMUM_STANDBY_DEEP_SLEEP_PERCENT
            } == true

    private fun isEligibleStandbyDrainRate(rate: Double): Boolean =
        rate.isFinite() && rate >= 0.0 && rate <= MAXIMUM_STANDBY_DRAIN_PERCENT_PER_HOUR

    private fun isSaneCounter(value: Long?): Boolean =
        value != null && value in CHARGE_COUNTER_MIN_UAH..CHARGE_COUNTER_MAX_UAH

    private fun minOfNullable(current: Double?, next: Double): Double =
        current?.let { minOf(it, next) } ?: next

    private fun maxOfNullable(current: Double?, next: Double): Double =
        current?.let { maxOf(it, next) } ?: next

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
