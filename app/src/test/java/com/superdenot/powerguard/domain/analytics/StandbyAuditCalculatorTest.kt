package com.superdenot.powerguard.domain.analytics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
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
        val result = StandbyAuditCalculator.calculateDrain(
            listOf(sample(60, 78), sample(30, 79), sample(0, 80))
        )

        assertTrue(result.hasSufficientData)
        assertEquals(2.0, result.drainPercentPerHour!!, 0.0001)
        assertEquals(150, result.averageCurrentMa!!, 0.0001)
        assertEquals(60L * 60_000L, result.analyzedDurationMs)
    }

    @Test
    fun chargingOnlySamplesAreExcluded() {
        val result = StandbyAuditCalculator.calculateDrain(
            listOf(
                sample(0, 80, charging = true),
                sample(30, 81, charging = true),
                sample(60, 82, charging = true)
            )
        )

        assertFalse(result.hasSufficientData)
        assertEquals(0L, result.analyzedDurationMs)
    }

    @Test
    fun chargingSamplesSplitNonChargingSegmentsWithoutJoiningTheirDeltas() {
        val result = StandbyAuditCalculator.calculateDrain(
            listOf(
                sample(0, 70, currentMa = -100),
                sample(10, 70, currentMa = -100),
                sample(20, 69, currentMa = -100),
                sample(25, 75, charging = true),
                sample(30, 68, currentMa = -200),
                sample(40, 68, currentMa = -200),
                sample(50, 67, currentMa = -200)
            )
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
            listOf(sample(0, 60), sample(10, 60), sample(20, 59))
        )

        assertFalse(result.hasSufficientData)
        assertEquals(20L * 60_000L, result.analyzedDurationMs)
        assertNull(result.drainPercentPerHour)
    }

    @Test
    fun anomalousUpwardLevelIntervalIsIgnored() {
        val result = StandbyAuditCalculator.calculateDrain(
            listOf(
                sample(0, 70),
                sample(10, 72),
                sample(20, 71),
                sample(40, 70),
                sample(60, 69)
            )
        )

        assertTrue(result.hasSufficientData)
        assertEquals(3.6, result.drainPercentPerHour!!, 0.0001)
        assertEquals(50L * 60_000L, result.analyzedDurationMs)
    }

    @Test
    fun normalStandbyDrainUsesLevelDeltaAndTimeWeightedCurrent() {
        val result = StandbyAuditCalculator.calculateDrain(
            listOf(
                sample(0, 80, currentMa = -100),
                sample(30, 79, currentMa = -200),
                sample(60, 78, currentMa = -100)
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
            listOf(
                sample(0, 80, currentMa = -100),
                sample(10, 80, currentMa = -100),
                sample(20, 79, currentMa = null),
                sample(30, 79, currentMa = null),
                sample(40, 79, currentMa = null)
            )
        )

        assertTrue(result.hasSufficientData)
        assertNull(result.averageCurrentMa)
    }

    @Test
    fun unavailableChargingStatusAndLargeGapsBreakContiguousWindows() {
        val result = StandbyAuditCalculator.calculateDrain(
            listOf(
                sample(0, 70),
                sample(10, 70, chargingStatusAvailable = false),
                sample(20, 69),
                sample(60, 68)
            )
        )

        assertFalse(result.hasSufficientData)
        assertEquals(0L, result.analyzedDurationMs)
    }

    @Test
    fun duplicateTimestampsDoNotCreateZeroDurationOrNan() {
        val result = StandbyAuditCalculator.calculateDrain(
            listOf(sample(0, 70), sample(0, 69), sample(30, 68))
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
}
