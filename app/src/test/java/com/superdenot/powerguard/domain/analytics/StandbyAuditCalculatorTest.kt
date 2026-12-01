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
}
