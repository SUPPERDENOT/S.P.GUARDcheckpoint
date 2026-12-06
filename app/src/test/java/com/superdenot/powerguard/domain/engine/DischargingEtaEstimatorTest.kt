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

    @Test fun requiresThreeStableSamples() {
        val estimator = DischargingEtaEstimator()
        assertNull(estimator.addSample(state(), 5_000, 1_000L))
        assertNull(estimator.addSample(state(), 5_000, 2_000L))
        assertEquals(300L, estimator.addSample(state(), 5_000, 3_000L))
    }

    @Test fun rejectsUnavailableZeroAndNonDischargingCurrent() {
        val estimator = DischargingEtaEstimator()
        assertNull(estimator.addSample(state(0), 5_000, 1_000L))
        assertNull(estimator.addSample(state().copy(isCurrentAvailable = false), 5_000, 2_000L))
        assertNull(estimator.addSample(state().copy(batteryChargeStatus = BatteryChargeStatus.CHARGING), 5_000, 3_000L))
        assertNull(estimator.addSample(state().copy(batteryChargeStatus = BatteryChargeStatus.FULL), 5_000, 4_000L))
        assertEquals(0, estimator.sampleCount())
    }

    @Test fun clampsExtremeCurrentAndEtaDuration() {
        val high = DischargingEtaEstimator()
        repeat(3) { high.addSample(state(-9_000), 5_000, (it + 1) * 1_000L) }
        assertEquals(50L, high.estimateMinutes(100, 5_000, 3_000L))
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
        assertEquals("Menghitung...", DischargingEtaEstimator.formatCompact(null))
    }
}
