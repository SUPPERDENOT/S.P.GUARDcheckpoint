package com.superdenot.powerguard.domain.engine

import com.superdenot.powerguard.data.local.entity.BatterySampleEntity
import com.superdenot.powerguard.data.local.entity.ChargingSessionEntity
import com.superdenot.powerguard.data.local.relation.ChargingSessionWithSamples
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BatteryHealthEstimatorTest {
    @Test
    fun acceptsThirtyPercentWindowAndChargeStrictlyAbove250Mah() {
        val estimate = BatteryHealthEstimator.estimate(250.1, 70, 100, 5_000)
        assertNotNull(estimate)
        assertNull(BatteryHealthEstimator.estimate(250.0, 70, 100, 5_000))
        assertNull(BatteryHealthEstimator.estimate(500.0, 71, 100, 5_000))
    }

    @Test
    fun rejectsInvalidLevelsDesignCapacityAndNonFiniteCharge() {
        assertNull(BatteryHealthEstimator.estimate(Double.NaN, 20, 70, 5_000))
        assertNull(BatteryHealthEstimator.estimate(Double.POSITIVE_INFINITY, 20, 70, 5_000))
        assertNull(BatteryHealthEstimator.estimate(500.0, -1, 70, 5_000))
        assertNull(BatteryHealthEstimator.estimate(500.0, 70, 20, 5_000))
        assertNull(BatteryHealthEstimator.estimate(500.0, 20, 70, 999))
        assertNull(BatteryHealthEstimator.estimate(500.0, 20, 70, 20_001))
    }

    @Test
    fun clampsIndividualSnapshotToFiftyThroughOneHundredPercent() {
        val low = BatteryHealthEstimator.estimate(300.0, 0, 100, 5_000)
        val high = BatteryHealthEstimator.estimate(8_000.0, 20, 70, 5_000)
        assertNotNull(low)
        assertNotNull(high)
        assertEquals(50f, low!!.healthPercentage, 0.01f)
        assertEquals(100f, high!!.healthPercentage, 0.01f)
        assertEquals(5_000, high.estimatedCapacityMah)
        assertTrue(BatteryHealthEstimator.isValidStoredSnapshot(low.estimatedCapacityMah, 5_000, low.healthPercentage))
        assertFalse(BatteryHealthEstimator.isValidStoredSnapshot(4_500, 5_000, 49f))
        assertFalse(BatteryHealthEstimator.isValidStoredSnapshot(5_250, 5_000, 105f))
    }

    @Test
    fun missingPreFullSamplesFallBackToCompletedSessionMahAndClampAboveOneHundredPercent() {
        val hotCompletedSession = session(
            start = 64,
            end = 100,
            totalMah = 1_926.0
        ).copy(isAnomaly = true, anomalyReason = "HIGH_TEMPERATURE")

        val estimate = BatteryHealthEstimator.estimate(
            session = hotCompletedSession,
            samples = emptyList(),
            designCapacityMah = 5_000
        )

        assertNotNull(estimate)
        assertEquals(5_000, estimate!!.estimatedCapacityMah)
        assertEquals(100f, estimate.healthPercentage, 0.01f)
    }

    @Test
    fun fullChargeUsesCurrentIntegrationOnlyUntilFirstHundredPercentSample() {
        val session = session(start = 64, end = 100, totalMah = 2_000.0)
        val samples = fullChargeSamples()
        val trimmed = BatteryHealthEstimator.integrateChargeUntilFirstFullSample(samples)
        assertNotNull(trimmed)
        assertEquals(275.0, trimmed!!, 0.001)
        val result = BatteryHealthEstimator.estimate(session, samples, 5_000)
        assertNotNull(result)
        assertTrue(trimmed!! < session.totalMahDelivered)
    }

    @Test
    fun weightedRecentSessionsUseSocDeltaAsWeightAndIncludeThirtyPercentBackfill() {
        val a = session(id = 1, start = 64, end = 100, totalMah = 1_800.0, endTime = 2_000L)
        val b = session(id = 2, start = 20, end = 60, totalMah = 2_400.0, endTime = 3_000L)
        val rows = listOf(
            ChargingSessionWithSamples(a, fullChargeSamples()),
            ChargingSessionWithSamples(b, emptyList())
        )
        val aggregate = BatteryHealthEstimator.estimateRecentSessions(rows, 5_000)
        assertNotNull(aggregate)
        assertEquals(2L, aggregate!!.latestSessionId)
        assertEquals(3_816, aggregate.estimate.estimatedCapacityMah)
        assertEquals(76.32f, aggregate.estimate.healthPercentage, 0.02f)
        assertTrue(aggregate.estimate.healthPercentage in 50f..100f)
    }

    @Test
    fun completedThirtyPercentFullChargeCanBackfillWithoutAnotherChargeCycle() {
        val completedSession = session(
            id = 64L,
            start = 70,
            end = 100,
            totalMah = 1_900.0,
            endTime = 64_000L
        )

        val aggregate = BatteryHealthEstimator.estimateRecentSessions(
            sessions = listOf(ChargingSessionWithSamples(completedSession, fullChargeSamples())),
            designCapacityMah = 5_000
        )

        assertNotNull(aggregate)
        assertEquals(64L, aggregate!!.latestSessionId)
        assertEquals(50f, aggregate.estimate.healthPercentage, 0.01f)
    }

    @Test
    fun validatesStoredSnapshotAgainstPhysicalBoundsAndDesignCapacity() {
        assertTrue(BatteryHealthEstimator.isValidStoredSnapshot(4_500, 5_000, 90f))
        assertFalse(BatteryHealthEstimator.isValidStoredSnapshot(4_500, 5_000, 80f))
        assertFalse(BatteryHealthEstimator.isValidStoredSnapshot(4_500, 0, 90f))
    }

    private fun fullChargeSamples(): List<BatterySampleEntity> =
        (0..37).map { index ->
            sample(
                timestamp = index * 5_000L,
                level = if (index >= 36) 100 else 64 + index,
                currentMa = if (index >= 37) 20_000 else 5_500
            )
        }

    private fun session(
        id: Long = 1L,
        start: Int,
        end: Int,
        totalMah: Double,
        endTime: Long = 2_000L
    ) = ChargingSessionEntity(
        id = id, startTime = 1_000L, endTime = endTime, startLevel = start, endLevel = end,
        totalMahDelivered = totalMah, chargerType = "AC Adapter"
    )

    private fun sample(timestamp: Long, level: Int, currentMa: Int) = BatterySampleEntity(
        sessionId = 1L, timestamp = timestamp, batteryLevel = level, currentMa = currentMa,
        voltageMv = 4_000, tempCelsius = 36f, powerWatt = 20f, isScreenOn = false,
        isLevelAvailable = true, isCurrentAvailable = true
    )
}
