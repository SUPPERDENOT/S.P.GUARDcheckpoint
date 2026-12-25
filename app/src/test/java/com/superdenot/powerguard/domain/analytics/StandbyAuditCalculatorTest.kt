package com.superdenot.powerguard.domain.analytics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StandbyAuditCalculatorTest {
    private fun sample(
        minutes: Long,
        level: Int,
        currentMa: Int? = -100,
        charging: Boolean = false,
        chargingStatusAvailable: Boolean = true
    ) = StandbyAuditSample(
        timestampMs = minutes * 60_000L,
        batteryLevelPercent = level,
        currentMa = currentMa,
        isChargingStatusAvailable = chargingStatusAvailable,
        isCharging = charging
    )

    private fun regularSamples(
        startMinute: Long,
        endMinute: Long,
        levelAt: (Long) -> Int,
        currentAt: (Long) -> Int? = { -100 }
    ) = (startMinute..endMinute step 5L).map { minute ->
        sample(minute, levelAt(minute), currentAt(minute))
    }

    @Test
    fun emptyHistoryReturnsInsufficientData() {
        val result = StandbyAuditCalculator.calculateDrain(emptyList())

        assertFalse(result.hasSufficientData)
        assertNull(result.drainPercentPerHour)
        assertNull(result.averageCurrentMa)
        assertEquals(0L, result.analyzedDurationMs)
    }

    @Test
    fun descendingInputIsSortedBeforeCalculatingDrain() {
        val samples = regularSamples(
            0, 60,
            levelAt = { minute -> when { minute < 30 -> 80; minute < 60 -> 79; else -> 78 } },
            currentAt = { minute -> when { minute < 30 -> -100; minute < 60 -> -200; else -> -100 } }
        ).reversed()
        val result = StandbyAuditCalculator.calculateDrain(samples)

        assertTrue(result.hasSufficientData)
        assertEquals(2.0, result.drainPercentPerHour!!, 0.0001)
        assertEquals(150.0, result.averageCurrentMa!!, 0.0001)
        assertEquals(60L * 60_000L, result.analyzedDurationMs)
    }

    @Test
    fun chargingOnlySamplesAreExcluded() {
        val result = StandbyAuditCalculator.calculateDrain(
            listOf(
                sample(0, 80, charging = true),
                sample(5, 81, charging = true),
                sample(10, 82, charging = true)
            )
        )

        assertFalse(result.hasSufficientData)
        assertEquals(0L, result.analyzedDurationMs)
    }

    @Test
    fun chargingSamplesSplitNonChargingSegmentsWithoutJoiningTheirDeltas() {
        val firstSegment = regularSamples(0, 20, levelAt = { if (it < 20) 70 else 69 })
        val secondSegment = regularSamples(
            30, 50,
            levelAt = { if (it < 50) 68 else 67 },
            currentAt = { -200 }
        )
        val result = StandbyAuditCalculator.calculateDrain(
            firstSegment + sample(25, 75, charging = true) + secondSegment
        )

        assertTrue(result.hasSufficientData)
        assertEquals(3.0, result.drainPercentPerHour!!, 0.0001)
        assertEquals(150.0, result.averageCurrentMa!!, 0.0001)
        assertEquals(40L * 60_000L, result.analyzedDurationMs)
        assertEquals(2, result.contributingSegmentCount)
    }

    @Test
    fun shortWindowsBelowThirtyMinutesRemainInsufficient() {
        val result = StandbyAuditCalculator.calculateDrain(
            regularSamples(0, 20, levelAt = { if (it < 20) 60 else 59 })
        )

        assertFalse(result.hasSufficientData)
        assertEquals(20L * 60_000L, result.analyzedDurationMs)
        assertNull(result.drainPercentPerHour)
    }

    @Test
    fun anomalousUpwardLevelIntervalIsIgnored() {
        val levels = mapOf(0L to 70, 5L to 72, 10L to 71, 15L to 71, 20L to 70, 25L to 70, 30L to 69)
        val result = StandbyAuditCalculator.calculateDrain(
            regularSamples(0, 60, levelAt = { levels[it] ?: 69 })
        )

        assertTrue(result.hasSufficientData)
        assertEquals(3.0 / (55.0 / 60.0), result.drainPercentPerHour!!, 0.0001)
        assertEquals(55L * 60_000L, result.analyzedDurationMs)
    }

    @Test
    fun normalStandbyDrainUsesLevelDeltaAndTimeWeightedCurrent() {
        val result = StandbyAuditCalculator.calculateDrain(
            regularSamples(
                0, 60,
                levelAt = { minute -> when { minute < 30 -> 80; minute < 60 -> 79; else -> 78 } },
                currentAt = { minute -> when { minute < 30 -> -100; minute < 60 -> -200; else -> -100 } }
            )
        )

        assertTrue(result.hasSufficientData)
        assertEquals(2.0, result.drainPercentPerHour!!, 0.0001)
        assertEquals(150.0, result.averageCurrentMa!!, 0.0001)
        assertEquals(60L * 60_000L, result.analyzedDurationMs)
    }

    @Test
    fun currentAverageIsUnavailableWhenCurrentCoverageIsTooShort() {
        val result = StandbyAuditCalculator.calculateDrain(
            regularSamples(
                0, 40,
                levelAt = { if (it < 20) 80 else 79 },
                currentAt = { if (it <= 10) -100 else null }
            )
        )

        assertTrue(result.hasSufficientData)
        assertNull(result.averageCurrentMa)
        assertEquals(10L * 60_000L, result.currentCoverageDurationMs)
    }

    @Test
    fun unavailableChargingStatusAndLargeGapsBreakContiguousWindows() {
        val result = StandbyAuditCalculator.calculateDrain(
            listOf(
                sample(0, 70),
                sample(5, 70),
                sample(10, 70, chargingStatusAvailable = false),
                sample(20, 69),
                sample(30, 68)
            )
        )

        assertFalse(result.hasSufficientData)
        assertEquals(5L * 60_000L, result.analyzedDurationMs)
    }

    @Test
    fun duplicateTimestampsDoNotCreateZeroDurationOrNan() {
        val result = StandbyAuditCalculator.calculateDrain(
            listOf(sample(0, 70), sample(0, 69), sample(5, 68))
        )

        assertFalse(result.hasSufficientData)
        assertNull(result.drainPercentPerHour)
        assertTrue(result.analyzedDurationMs >= 0L)
    }

    @Test
    fun deepSleepRatioSplitsElapsedTimeIntoSleepAndAwake() {
        val result = StandbyAuditCalculator.calculateDeepSleepRatio(
            clock(elapsed = 1_000L, uptime = 400L)
        )

        assertEquals(60.0, result.deepSleepPercent!!, 0.0001)
        assertEquals(40.0, result.awakePercent!!, 0.0001)
    }

    @Test
    fun deepSleepRatioAlwaysStaysWithinZeroAndOneHundredPercent() {
        val allAwake = StandbyAuditCalculator.calculateDeepSleepRatio(
            clock(elapsed = 1_000L, uptime = 1_000L)
        )
        val allSleep = StandbyAuditCalculator.calculateDeepSleepRatio(
            clock(elapsed = 1_000L, uptime = 0L)
        )
        val uptimeBeyondElapsed = StandbyAuditCalculator.calculateDeepSleepRatio(
            clock(elapsed = 1_000L, uptime = 2_000L)
        )

        listOf(allAwake, allSleep, uptimeBeyondElapsed).forEach { result ->
            assertTrue(result.deepSleepPercent!! in 0.0..100.0)
            assertTrue(result.awakePercent!! in 0.0..100.0)
        }
        assertEquals(0.0, allAwake.deepSleepPercent!!, 0.0)
        assertEquals(100.0, allSleep.deepSleepPercent!!, 0.0)
        assertEquals(0.0, uptimeBeyondElapsed.deepSleepPercent!!, 0.0)
    }

    @Test
    fun zeroElapsedTimeAndNegativeUptimeReturnUnavailableRatio() {
        val zeroElapsed = StandbyAuditCalculator.calculateDeepSleepRatio(
            clock(elapsed = 0L, uptime = 0L)
        )
        val negativeUptime = StandbyAuditCalculator.calculateDeepSleepRatio(
            clock(elapsed = 1_000L, uptime = -1L)
        )

        assertNull(zeroElapsed.deepSleepPercent)
        assertNull(zeroElapsed.awakePercent)
        assertNull(negativeUptime.deepSleepPercent)
        assertNull(negativeUptime.awakePercent)
    }

    private fun clock(elapsed: Long, uptime: Long) = object : StandbyAuditClock {
        override fun elapsedRealtimeMillis(): Long = elapsed
        override fun uptimeMillis(): Long = uptime
    }

    private fun anchor(
        level: Int = 80,
        counter: Long? = 5_000_000L,
        elapsedMs: Long = 1_000_000L,
        timestampMs: Long = 1_700_000_000_000L,
        bootEpochMs: Long = timestampMs - elapsedMs,
        uptimeMs: Long = 900_000L
    ) = StandbyCheckpoint(
        timestampMs = timestampMs,
        elapsedRealtimeMs = elapsedMs,
        bootEpochMs = bootEpochMs,
        uptimeMs = uptimeMs,
        levelPercent = level,
        chargeCounterUah = counter
    )

    private fun snapshot(
        level: Int = 80,
        counter: Long? = 5_000_000L,
        elapsedDeltaMs: Long = 30L * 60L * 1_000L,
        bootDriftMs: Long = 0L,
        uptimeDeltaMs: Long = elapsedDeltaMs / 4L,
        charging: Boolean = false,
        sessions: List<StandbyChargingSession> = emptyList(),
        calibratedFullUah: Long? = 5_000_000L
    ): StandbyAuditSnapshot {
        val start = anchor()
        return StandbyAuditSnapshot(
            timestampMs = start.timestampMs + elapsedDeltaMs,
            elapsedRealtimeMs = start.elapsedRealtimeMs + elapsedDeltaMs,
            bootEpochMs = start.bootEpochMs + bootDriftMs,
            uptimeMs = start.uptimeMs + uptimeDeltaMs,
            levelNow = level,
            isCharging = charging,
            isChargingStatusAvailable = true,
            chargeCounterNowUah = counter,
            calibratedFullChargeCounterUah = calibratedFullUah,
            chargingSessions = sessions
        )
    }

    @Test
    fun unpluggedWithoutAnchorCreatesNewCheckpoint() {
        val result = StandbyAuditCalculator.evaluate(
            snapshot(elapsedDeltaMs = 0L),
            checkpoint = null,
            historySummary = StandbyDrainSummary()
        )

        assertTrue(result.checkpointAction is StandbyCheckpointAction.SetNewAnchor)
        assertEquals(80, result.nextCheckpoint?.levelPercent)
    }

    @Test
    fun unpluggedWindowBelowThirtyMinutesKeepsAnchorAndReportsProgress() {
        val start = anchor()
        val result = StandbyAuditCalculator.evaluate(
            snapshot(elapsedDeltaMs = 12L * 60_000L),
            checkpoint = start,
            historySummary = StandbyDrainSummary()
        )

        assertEquals(StandbyCheckpointAction.KeepAnchor, result.checkpointAction)
        assertEquals(start, result.nextCheckpoint)
        assertEquals(12L, result.activeElapsedMinutes)
        assertTrue(result.statusMessage.contains("12 / 30"))
    }

    @Test
    fun validThirtyMinuteLevelDropRecordsWindowAndRollsAnchor() {
        val result = StandbyAuditCalculator.evaluate(
            snapshot(level = 79, counter = 4_950_000L),
            checkpoint = anchor(),
            historySummary = StandbyDrainSummary()
        )

        assertTrue(result.checkpointAction is StandbyCheckpointAction.RollAndRecordWindow)
        assertEquals(2.0, result.latestWindow!!.drainPercentPerHour, 0.0001)
        assertEquals(StandbyDrainPrecision.CHARGE_COUNTER, result.latestWindow!!.precision)
        assertEquals(1, result.summary.completedWindowCount)
        assertNotNull(result.nextCheckpoint)
    }

    @Test
    fun chargeCounterCapturesSubOnePercentDrainWithoutIntegerLevelChange() {
        val result = StandbyAuditCalculator.evaluate(
            snapshot(level = 80, counter = 4_975_000L),
            checkpoint = anchor(),
            historySummary = StandbyDrainSummary()
        )

        assertEquals(1.0, result.latestWindow!!.drainPercentPerHour, 0.0001)
        assertEquals(StandbyDrainPrecision.CHARGE_COUNTER, result.latestWindow!!.precision)
        assertEquals(50.0, result.latestWindow!!.averageCurrentMa!!, 0.0001)
    }

    @Test
    fun zeroNegativeAndOutOfRangeChargeCountersFallBackToLevelPercent() {
        listOf(0L, -1L, 25_000_000L).forEach { invalidCounter ->
            val result = StandbyAuditCalculator.evaluate(
                snapshot(level = 79, counter = invalidCounter),
                checkpoint = anchor(),
                historySummary = StandbyDrainSummary()
            )

            assertEquals(2.0, result.latestWindow!!.drainPercentPerHour, 0.0001)
            assertEquals(StandbyDrainPrecision.BATTERY_LEVEL, result.latestWindow!!.precision)
        }
    }

    @Test
    fun fiveSecondBootEpochDriftIsToleratedButLargerDriftDiscardsAnchor() {
        val tolerated = StandbyAuditCalculator.evaluate(
            snapshot(elapsedDeltaMs = 5L * 60_000L, bootDriftMs = 5_000L),
            checkpoint = anchor(),
            historySummary = StandbyDrainSummary()
        )
        val rebooted = StandbyAuditCalculator.evaluate(
            snapshot(elapsedDeltaMs = 5L * 60_000L, bootDriftMs = 5_001L),
            checkpoint = anchor(),
            historySummary = StandbyDrainSummary()
        )

        assertEquals(StandbyCheckpointAction.KeepAnchor, tolerated.checkpointAction)
        assertEquals(StandbyCheckpointAction.DiscardStaleAnchor, rebooted.checkpointAction)
        assertNull(rebooted.nextCheckpoint)
    }

    @Test
    fun elapsedRealtimeRegressionDiscardsStaleAnchorAfterReboot() {
        val start = anchor(elapsedMs = 2_000_000L)
        val rebooted = snapshot(elapsedDeltaMs = -1_000L).copy(
            elapsedRealtimeMs = start.elapsedRealtimeMs - 1L,
            bootEpochMs = start.bootEpochMs
        )
        val result = StandbyAuditCalculator.evaluate(
            rebooted,
            checkpoint = start,
            historySummary = StandbyDrainSummary()
        )

        assertEquals(StandbyCheckpointAction.DiscardStaleAnchor, result.checkpointAction)
    }

    @Test
    fun upwardLevelJumpResetsAnchorWithoutRecordingWindow() {
        val result = StandbyAuditCalculator.evaluate(
            snapshot(level = 81, counter = 5_000_000L),
            checkpoint = anchor(),
            historySummary = StandbyDrainSummary()
        )

        assertTrue(result.checkpointAction is StandbyCheckpointAction.ResetAnchor)
        assertEquals(0, result.summary.completedWindowCount)
        assertEquals(81, result.nextCheckpoint?.levelPercent)
    }

    @Test
    fun chargingSessionOverlappingAnchorWindowInvalidatesIt() {
        val start = anchor()
        val result = StandbyAuditCalculator.evaluate(
            snapshot(
                level = 79,
                counter = 4_950_000L,
                sessions = listOf(
                    StandbyChargingSession(
                        startTimeMs = start.timestampMs + 5L * 60_000L,
                        endTimeMs = start.timestampMs + 10L * 60_000L
                    )
                )
            ),
            checkpoint = start,
            historySummary = StandbyDrainSummary()
        )

        assertTrue(result.checkpointAction is StandbyCheckpointAction.ResetAnchor)
        assertEquals(0, result.summary.completedWindowCount)
    }

    @Test
    fun windowDeepSleepRatioIsBoundedFromZeroToOneHundredPercent() {
        assertEquals(
            0.0,
            StandbyAuditCalculator.calculateWindowDeepSleepPercent(100L, 150L)!!,
            0.0001
        )
        assertEquals(
            100.0,
            StandbyAuditCalculator.calculateWindowDeepSleepPercent(100L, 0L)!!,
            0.0001
        )
        assertNull(StandbyAuditCalculator.calculateWindowDeepSleepPercent(0L, 0L))
    }

    @Test
    fun bestAndWorstDrainUpdateAcrossCompletedWindows() {
        val first = StandbyAuditCalculator.evaluate(
            snapshot(level = 79, counter = 4_950_000L),
            checkpoint = anchor(),
            historySummary = StandbyDrainSummary()
        )
        val secondAnchor = first.nextCheckpoint!!
        val secondSnapshot = StandbyAuditSnapshot(
            timestampMs = secondAnchor.timestampMs + 30L * 60_000L,
            elapsedRealtimeMs = secondAnchor.elapsedRealtimeMs + 30L * 60_000L,
            bootEpochMs = secondAnchor.bootEpochMs,
            uptimeMs = secondAnchor.uptimeMs,
            levelNow = 78,
            isCharging = false,
            isChargingStatusAvailable = true,
            chargeCounterNowUah = 4_850_000L,
            calibratedFullChargeCounterUah = 5_000_000L
        )
        val second = StandbyAuditCalculator.evaluate(
            secondSnapshot,
            checkpoint = secondAnchor,
            historySummary = first.summary
        )

        assertEquals(2.0, second.summary.bestDrainPctPerHour!!, 0.0001)
        assertEquals(4.0, second.summary.worstDrainPctPerHour!!, 0.0001)
        assertEquals(2, second.summary.completedWindowCount)
    }

    @Test
    fun screenOnWindowBelowFiftyPercentDeepSleepDoesNotCreateStandbySummaryOrAutonomy() {
        // 314,000 µAh over 30 minutes on a 5,000,000 µAh reference = 12.56%/hour.
        val result = StandbyAuditCalculator.evaluate(
            snapshot(
                level = 77,
                counter = 4_686_000L,
                elapsedDeltaMs = 30L * 60_000L,
                uptimeDeltaMs = 22L * 60_000L + 30_000L
            ),
            checkpoint = anchor(),
            historySummary = StandbyDrainSummary()
        )

        assertEquals(
            25.0,
            StandbyAuditCalculator.calculateWindowDeepSleepPercent(
                30L * 60_000L,
                22L * 60_000L + 30_000L
            )!!,
            0.0001
        )
        assertTrue(result.checkpointAction is StandbyCheckpointAction.ResetAnchor)
        assertNull(result.summary.bestDrainPctPerHour)
        assertNull(result.summary.worstDrainPctPerHour)
        assertNull(result.summary.lastWindow)
        assertEquals(0, result.summary.completedWindowCount)
        assertNull(result.estimatedRemainingStandbyHours)
    }

    @Test
    fun rejectedScreenOnWindowDoesNotReplaceExistingStandbyBenchmarksOrAutonomyRate() {
        val previousWindow = StandbyCompletedWindow(
            drainPercentPerHour = 4.0,
            averageCurrentMa = 200.0,
            durationMs = 30L * 60_000L,
            deepSleepPercent = 60.0,
            precision = StandbyDrainPrecision.CHARGE_COUNTER
        )
        val previousSummary = StandbyDrainSummary(
            bestDrainPctPerHour = 2.0,
            worstDrainPctPerHour = 4.0,
            completedWindowCount = 2,
            lastWindow = previousWindow
        )
        val result = StandbyAuditCalculator.evaluate(
            snapshot(
                level = 77,
                counter = 4_686_000L,
                uptimeDeltaMs = 22L * 60_000L + 30_000L
            ),
            checkpoint = anchor(),
            historySummary = previousSummary
        )

        assertEquals(2.0, result.summary.bestDrainPctPerHour!!, 0.0001)
        assertEquals(4.0, result.summary.worstDrainPctPerHour!!, 0.0001)
        assertEquals(2, result.summary.completedWindowCount)
        assertEquals(4.0, result.summary.lastWindow!!.drainPercentPerHour, 0.0001)
        assertEquals(19.25, result.estimatedRemainingStandbyHours!!, 0.0001)
    }

    @Test
    fun drainAboveEightPercentPerHourIsRejectedEvenWithSufficientDeepSleep() {
        val result = StandbyAuditCalculator.evaluate(
            snapshot(level = 77, counter = 4_686_000L, uptimeDeltaMs = 0L),
            checkpoint = anchor(),
            historySummary = StandbyDrainSummary()
        )

        assertEquals(
            100.0,
            StandbyAuditCalculator.calculateWindowDeepSleepPercent(30L * 60_000L, 0L)!!,
            0.0001
        )
        assertNull(result.summary.bestDrainPctPerHour)
        assertNull(result.summary.worstDrainPctPerHour)
        assertNull(result.summary.lastWindow)
        assertEquals(0, result.summary.completedWindowCount)
        assertNull(result.estimatedRemainingStandbyHours)
    }

    @Test
    fun persistedSummaryWithPollutedDrainRateIsClearedOnEvaluation() {
        val pollutedWindow = StandbyCompletedWindow(
            drainPercentPerHour = 12.56,
            averageCurrentMa = 628.0,
            durationMs = 30L * 60_000L,
            deepSleepPercent = 75.0,
            precision = StandbyDrainPrecision.CHARGE_COUNTER
        )
        val result = StandbyAuditCalculator.evaluate(
            snapshot(elapsedDeltaMs = 0L),
            checkpoint = anchor(),
            historySummary = StandbyDrainSummary(
                bestDrainPctPerHour = 2.0,
                worstDrainPctPerHour = 12.56,
                completedWindowCount = 4,
                lastWindow = pollutedWindow
            )
        )

        assertEquals(StandbyDrainSummary(), result.summary)
        assertNull(result.estimatedRemainingStandbyHours)
    }

    @Test
    fun zeroDrainDoesNotProduceStandbyAutonomyEstimate() {
        val result = StandbyAuditCalculator.evaluate(
            snapshot(
                level = 80,
                counter = 5_000_000L,
                elapsedDeltaMs = 24L * 60L * 60L * 1_000L
            ),
            checkpoint = anchor(),
            historySummary = StandbyDrainSummary()
        )

        assertEquals(0.0, result.latestWindow!!.drainPercentPerHour, 0.0001)
        assertNull(result.estimatedRemainingStandbyHours)
    }


    @Test
    fun risingChargeCounterInvalidatesWindowWithoutRecordingDrain() {
        val result = StandbyAuditCalculator.evaluate(
            snapshot(level = 80, counter = 5_100_000L),
            checkpoint = anchor(),
            historySummary = StandbyDrainSummary()
        )

        assertTrue(result.checkpointAction is StandbyCheckpointAction.ResetAnchor)
        assertEquals(0, result.summary.completedWindowCount)
        assertEquals(80, result.nextCheckpoint?.levelPercent)
    }


    @Test
    fun chargingResumeAfterValidWindowRecordsAndClearsAnchor() {
        val result = StandbyAuditCalculator.evaluate(
            snapshot(level = 79, counter = 4_950_000L, charging = true),
            checkpoint = anchor(),
            historySummary = StandbyDrainSummary()
        )

        assertTrue(result.checkpointAction is StandbyCheckpointAction.RollAndRecordWindow)
        assertNull(result.nextCheckpoint)
        assertEquals(1, result.summary.completedWindowCount)
    }

    @Test
    fun twentyFourHourCapRollsAnchorEvenWhenLevelHasNotChanged() {
        val result = StandbyAuditCalculator.evaluate(
            snapshot(
                level = 80,
                counter = 5_000_000L,
                elapsedDeltaMs = StandbyAuditCalculator.MAXIMUM_WINDOW_DURATION_MS,
                uptimeDeltaMs = 0L
            ),
            checkpoint = anchor(),
            historySummary = StandbyDrainSummary()
        )

        assertTrue(result.checkpointAction is StandbyCheckpointAction.RollAndRecordWindow)
        assertNotNull(result.nextCheckpoint)
        assertEquals(1, result.summary.completedWindowCount)
    }

    @Test
    fun uncalibratedCounterFallsBackToIntegerLevelDelta() {
        val result = StandbyAuditCalculator.evaluate(
            snapshot(level = 79, counter = 0L, calibratedFullUah = null),
            checkpoint = anchor(counter = null),
            historySummary = StandbyDrainSummary()
        )

        assertEquals(2.0, result.latestWindow!!.drainPercentPerHour, 0.0001)
        assertEquals(StandbyDrainPrecision.BATTERY_LEVEL, result.latestWindow!!.precision)
    }

    @Test
    fun autonomyEstimateIsAvailableOnlyAboveMinimumDrainThreshold() {
        val result = StandbyAuditCalculator.evaluate(
            snapshot(level = 79, counter = 4_950_000L),
            checkpoint = anchor(),
            historySummary = StandbyDrainSummary()
        )

        assertEquals(39.5, result.estimatedRemainingStandbyHours!!, 0.0001)
    }


    @Test
    fun activeWindowDeepSleepUsesElapsedMinusUptimeDelta() {
        val result = StandbyAuditCalculator.evaluate(
            snapshot(
                level = 80,
                counter = 5_000_000L,
                elapsedDeltaMs = 30L * 60_000L,
                uptimeDeltaMs = 15L * 60_000L
            ),
            checkpoint = anchor(),
            historySummary = StandbyDrainSummary()
        )

        assertEquals(50.0, result.activeWindowDeepSleepPercent!!, 0.0001)
    }


    @Test
    fun autonomyEstimateRemainsUnavailableBelowPointZeroFivePercentPerHour() {
        val result = StandbyAuditCalculator.evaluate(
            snapshot(level = 80, counter = 4_999_000L),
            checkpoint = anchor(),
            historySummary = StandbyDrainSummary()
        )

        assertEquals(0.04, result.latestWindow!!.drainPercentPerHour, 0.0001)
        assertNull(result.estimatedRemainingStandbyHours)
    }

    @Test
    fun autonomyEstimateUsesCurrentLevelWhenDrainMeetsPointZeroFiveThreshold() {
        val result = StandbyAuditCalculator.evaluate(
            snapshot(level = 80, counter = 4_998_750L),
            checkpoint = anchor(),
            historySummary = StandbyDrainSummary()
        )

        assertEquals(0.05, result.latestWindow!!.drainPercentPerHour, 0.0001)
        assertEquals(1_600.0, result.estimatedRemainingStandbyHours!!, 0.0001)
    }

}
