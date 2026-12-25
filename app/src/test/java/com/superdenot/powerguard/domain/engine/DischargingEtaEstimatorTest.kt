package com.superdenot.powerguard.domain.engine

import com.superdenot.powerguard.domain.model.BatteryChargeStatus
import com.superdenot.powerguard.domain.model.LiveBatteryState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DischargingEtaEstimatorTest {
    private fun state(currentMa: Int = -500, level: Int = 50) = LiveBatteryState(
        level = level, currentMa = currentMa,
        batteryChargeStatus = BatteryChargeStatus.DISCHARGING,
        isChargingStatusAvailable = true, isLevelAvailable = true, isCurrentAvailable = true
    )

    @Test fun emitsEtaFromFirstValidSampleAndSmoothsUpToThreeSamples() {
        val estimator = DischargingEtaEstimator()
        assertEquals(300L, estimator.addSample(state(), 5_000, 1_000L))
        assertEquals(300L, estimator.addSample(state(), 5_000, 2_000L))
        assertEquals(300L, estimator.addSample(state(), 5_000, 3_000L))
        assertEquals(3, estimator.sampleCount())
        assertEquals(300L, estimator.addSample(state(), 5_000, 4_000L))
        assertEquals(3, estimator.sampleCount())
    }

    @Test fun rejectsUnavailableZeroAndNonDischargingCurrent() {
        val estimator = DischargingEtaEstimator()
        assertNull(estimator.addSample(state(0), 5_000, 1_000L))
        assertNull(estimator.addSample(state().copy(isCurrentAvailable = false), 5_000, 2_000L))
        assertNull(estimator.addSample(state().copy(batteryChargeStatus = BatteryChargeStatus.CHARGING), 5_000, 3_000L))
        assertNull(estimator.addSample(state().copy(batteryChargeStatus = BatteryChargeStatus.FULL, isPowerConnected = true), 5_000, 4_000L))
        assertNull(estimator.addSample(state().copy(batteryChargeStatus = BatteryChargeStatus.CHARGING, isPowerConnected = false), 5_000, 5_000L))
        assertEquals(0, estimator.sampleCount())
    }

    @Test fun fullStatusAfterUnplugProducesEtaAtNinetySevenAndOneHundredPercent() {
        listOf(97, 100).forEach { level ->
            val estimator = DischargingEtaEstimator()
            val unpluggedFull = state(currentMa = -328, level = level).copy(
                batteryChargeStatus = BatteryChargeStatus.FULL,
                isPowerConnected = false,
                isChargeSourceAvailable = true
            )
            val expected = kotlin.math.ceil(5_000.0 * level / 100.0 * 60.0 / 328.0).toLong()
            assertEquals(expected, estimator.addSample(unpluggedFull, 5_000, 1_000L))
            assertEquals(expected, estimator.addSample(unpluggedFull, 5_000, 2_000L))
        }
    }

    @Test fun fullStatusWhileChargerConnectedIsRejected() {
        val estimator = DischargingEtaEstimator()
        val connectedFull = state(-328, 100).copy(
            batteryChargeStatus = BatteryChargeStatus.FULL,
            isPowerConnected = true,
            isChargeSourceAvailable = true
        )
        assertNull(estimator.addSample(connectedFull, 5_000, 1_000L))
        assertEquals(0, estimator.sampleCount())
    }

    @Test fun rejectsCurrentOutsideCalibratedDischargeRange() {
        val estimator = DischargingEtaEstimator()
        assertNull(estimator.addSample(state(-49), 5_000, 1_000L))
        assertNull(estimator.addSample(state(-6_001), 5_000, 2_000L))
    }

    @Test fun rejectsExtremeCurrentAndClampsEtaDuration() {
        val high = DischargingEtaEstimator()
        assertNull(high.addSample(state(-9_000), 5_000, 1_000L))
        assertNull(high.addSample(state(-6_001), 5_000, 2_000L))
        val long = DischargingEtaEstimator()
        repeat(3) { long.addSample(state(-50), 20_000, (it + 1) * 1_000L) }
        assertEquals(4_320L, long.estimateMinutes(100, 20_000, 3_000L))
    }

    @Test fun rejectsUnstableAndStaleSamples() {
        val estimator = DischargingEtaEstimator()
        estimator.addSample(state(-100), 5_000, 1_000L)
        estimator.addSample(state(-1_000), 5_000, 2_000L)
        assertNull(estimator.addSample(state(-100), 5_000, 3_000L))
        assertNull(estimator.estimateMinutes(50, 5_000, 10_000L))
    }

    @Test fun requiresEffectiveCapacityAndValidLevel() {
        val estimator = DischargingEtaEstimator()
        repeat(3) { estimator.addSample(state(), 5_000, (it + 1) * 1_000L) }
        assertNull(estimator.estimateMinutes(50, null, 3_000L))
        assertNull(estimator.estimateMinutes(50, 500, 3_000L))
        assertNull(estimator.estimateMinutes(0, 5_000, 3_000L))
    }

    @Test fun effectiveCapacityUsesDesignCapacityAndStoredSoh() {
        assertEquals(4_250, DischargingEtaEstimator.effectiveCapacityMah(5_000, 85f))
        assertEquals(5_000, DischargingEtaEstimator.effectiveCapacityMah(5_000, 100f))
        assertNull(DischargingEtaEstimator.effectiveCapacityMah(null, 85f))
        assertNull(DischargingEtaEstimator.effectiveCapacityMah(500, 85f))
        assertNull(DischargingEtaEstimator.effectiveCapacityMah(5_000, null))
        assertNull(DischargingEtaEstimator.effectiveCapacityMah(5_000, 0f))
    }

    @Test fun formatsCompactDuration() {
        assertEquals("~7j 25m tersisa", DischargingEtaEstimator.formatCompact(445L))
        assertEquals("~5m tersisa", DischargingEtaEstimator.formatCompact(5L))
        assertEquals("~...", DischargingEtaEstimator.formatCompact(null))
    }
}
