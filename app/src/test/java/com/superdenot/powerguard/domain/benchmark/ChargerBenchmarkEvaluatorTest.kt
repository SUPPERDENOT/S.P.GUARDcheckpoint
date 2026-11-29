package com.superdenot.powerguard.domain.benchmark

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChargerBenchmarkEvaluatorTest {
    private fun sample(
        elapsed: Long,
        current: Int = 1_500,
        voltage: Int = 4_000,
        temp: Float? = 32f
    ) = ChargerBenchmarkSample(elapsed, current, voltage, temp, true)

    private fun stableSamples(
        count: Int = 30,
        current: Int = 2_000,
        voltage: Int = 4_000,
        temp: Float = 32f
    ) = (0 until count).map { sample(it * 1_000L, current, voltage, temp) }

    @Test
    fun verdictPriorityOneNoPositiveIntakeWinsAndStabilityIsZero() {
        val result = ChargerBenchmarkEvaluator.evaluate(
            listOf(sample(0, current = 0, temp = 42f), sample(1_000, current = -250, temp = 42f), sample(2_000, current = 0, temp = 42f)),
            30
        )
        assertEquals(ChargerBenchmarkVerdict.NET_NEGATIVE, result.verdict)
        assertEquals(0, result.currentStabilityPercent)
        assertEquals(0, result.positiveSampleCount)
    }

    @Test
    fun verdictPriorityTwoThermalThresholdWinsOverLowPowerAndRipple() {
        val samples = stableSamples(current = 1_000, voltage = 3_900).toMutableList()
        samples[20] = sample(20_000, current = 1_000, voltage = 4_100, temp = 41f)
        val result = ChargerBenchmarkEvaluator.evaluate(samples, 80)
        assertEquals(ChargerBenchmarkVerdict.THERMAL_LIMIT, result.verdict)
    }

    @Test
    fun verdictPriorityTwoTemperatureRiseWinsOverHighSoc() {
        val samples = stableSamples(current = 1_500, voltage = 4_000, temp = 35f).mapIndexed { index, item ->
            item.copy(temperatureCelsius = if (index == 29) 38f else item.temperatureCelsius)
        }
        assertEquals(
            ChargerBenchmarkVerdict.THERMAL_LIMIT,
            ChargerBenchmarkEvaluator.evaluate(samples, 80).verdict
        )
    }

    @Test
    fun verdictPriorityThreeHighSocLowSustainedPowerWinsOverInstability() {
        val unstableHighSoc = stableSamples(count = 30, current = 1_500, voltage = 4_000).mapIndexed { index, item ->
            item.copy(currentMa = if (index % 2 == 0) 1_000 else 2_000)
        }
        val result = ChargerBenchmarkEvaluator.evaluate(unstableHighSoc, 51)
        assertEquals(6.0, result.sustainedPowerW, 0.001)
        assertEquals(ChargerBenchmarkVerdict.STANDARD_OR_HIGH_SOC, result.verdict)
    }

    @Test
    fun verdictPriorityThreeUsbStandardPowerWinsOverCableInstability() {
        val samples = stableSamples(count = 30, current = 1_000, voltage = 4_000).mapIndexed { index, item ->
            if (index % 2 == 0) item.copy(voltageMv = 3_900) else item.copy(voltageMv = 4_100)
        }
        assertEquals(
            ChargerBenchmarkVerdict.STANDARD_OR_HIGH_SOC,
            ChargerBenchmarkEvaluator.evaluate(samples, 30).verdict
        )
    }

    @Test
    fun verdictPriorityFourCurrentInstabilityOrVoltageSpreadFlagsCable() {
        val unstable = stableSamples().mapIndexed { index, item ->
            item.copy(currentMa = if (index % 2 == 0) 1_000 else 3_000)
        }
        assertEquals(
            ChargerBenchmarkVerdict.CHECK_CABLE,
            ChargerBenchmarkEvaluator.evaluate(unstable, 30).verdict
        )
        val ripple = stableSamples().mapIndexed { index, item ->
            item.copy(voltageMv = if (index % 2 == 0) 3_900 else 4_050)
        }
        assertEquals(
            ChargerBenchmarkVerdict.CHECK_CABLE,
            ChargerBenchmarkEvaluator.evaluate(ripple, 30).verdict
        )
    }

    @Test
    fun stabilityThresholdIsStrictlyBelowEightyFivePercent() {
        val exactlyEightyFive = stableSamples().mapIndexed { index, item ->
            item.copy(currentMa = if (index % 2 == 0) 1_700 else 2_300)
        }
        val belowEightyFive = stableSamples().mapIndexed { index, item ->
            item.copy(currentMa = if (index % 2 == 0) 1_698 else 2_302)
        }
        assertEquals(85, ChargerBenchmarkEvaluator.evaluate(exactlyEightyFive, 30).currentStabilityPercent)
        assertEquals(ChargerBenchmarkVerdict.OPTIMAL, ChargerBenchmarkEvaluator.evaluate(exactlyEightyFive, 30).verdict)
        assertEquals(84, ChargerBenchmarkEvaluator.evaluate(belowEightyFive, 30).currentStabilityPercent)
        assertEquals(ChargerBenchmarkVerdict.CHECK_CABLE, ChargerBenchmarkEvaluator.evaluate(belowEightyFive, 30).verdict)
    }

    @Test
    fun verdictPriorityFiveOptimalRequiresStableCurrentAndLowVoltageSpread() {
        val result = ChargerBenchmarkEvaluator.evaluate(stableSamples(), 30)
        assertEquals(100, result.currentStabilityPercent)
        assertEquals(0, result.voltageSpreadMv)
        assertEquals(ChargerBenchmarkVerdict.OPTIMAL, result.verdict)
    }

    @Test
    fun positiveSurgeAtZeroIsRecordedAndNonPositiveSettlingTicksAreIgnored() {
        val surge = sample(0, current = 3_000)
        val transitional = sample(1_000, current = 0)
        assertTrue(ChargerBenchmarkEvaluator.shouldRecord(surge, 0L))
        assertFalse(ChargerBenchmarkEvaluator.shouldRecord(transitional, 0L))
        assertTrue(ChargerBenchmarkEvaluator.shouldRecord(transitional.copy(elapsedMs = 3_000L), 0L))
    }

    @Test
    fun fewerThanTwoSamplesAndZeroMeanNeverProduceNanOrInfinity() {
        val one = ChargerBenchmarkEvaluator.evaluate(listOf(sample(0)), 20)
        assertEquals(0, one.currentStabilityPercent)
        assertTrue(one.sustainedPowerW.isFinite())
        assertTrue(one.peakPowerW.isFinite())
        val empty = ChargerBenchmarkEvaluator.evaluate(emptyList(), 20)
        assertEquals(0, empty.currentStabilityPercent)
        assertTrue(empty.sustainedPowerW.isFinite())
    }

    @Test
    fun peakCapturesInitialSurgeWhileSustainedUsesTrimmedMean() {
        val samples = stableSamples().toMutableList()
        samples[0] = sample(0, current = 5_000)
        samples[1] = sample(1_000, current = 6_000, voltage = 3_000)
        val result = ChargerBenchmarkEvaluator.evaluate(samples, 30)
        assertEquals(20.0, result.peakPowerW, 0.001)
        assertEquals(6_000, result.peakCurrentMa)
        assertTrue(result.sustainedPowerW < result.peakPowerW)
    }
}

class ChargerBenchmarkLifecycleTest {
    private val result = ChargerBenchmarkEvaluator.evaluate(
        (0 until 30).map {
            ChargerBenchmarkSample(it * 1_000L, 2_000, 4_000, 32f, true)
        },
        40
    )

    @Test
    fun armedAutoStartBeginsOnFalseToTrueChargingObservation() {
        val armed = ChargerBenchmarkLifecycleState()
        assertFalse(ChargerBenchmarkLifecycle.shouldAutoStart(false, false))
        assertFalse(ChargerBenchmarkLifecycle.shouldAutoStart(true, true))
        assertTrue(ChargerBenchmarkLifecycle.shouldAutoStart(false, true))
        val running = ChargerBenchmarkLifecycle.start(armed, 5_000L)
        assertEquals(ChargerBenchmarkPhase.RUNNING, running.phase)
        assertEquals(5_000L, running.startedAtElapsedMs)
    }

    @Test
    fun unplugDuringRunningAbortsButUnplugAfterCompletionPreservesResult() {
        val running = ChargerBenchmarkLifecycle.start(ChargerBenchmarkLifecycleState(), 0L)
        val completed = ChargerBenchmarkLifecycle.complete(running, 30_000L, result)
        assertEquals(ChargerBenchmarkPhase.COMPLETED, completed.phase)
        assertEquals(completed, ChargerBenchmarkLifecycle.observeCharging(completed, false))
        assertEquals(result, completed.result)
        val aborted = ChargerBenchmarkLifecycle.observeCharging(running, false)
        assertEquals(ChargerBenchmarkPhase.ABORTED, aborted.phase)
        assertEquals(ChargerBenchmarkAbortReason.CHARGER_DISCONNECTED, aborted.abortReason)
    }

    @Test
    fun appLeavingDuringRunningAbortsWithDedicatedReason() {
        val running = ChargerBenchmarkLifecycle.start(ChargerBenchmarkLifecycleState(), 0L)
        val aborted = ChargerBenchmarkLifecycle.appStopped(running)
        assertEquals(ChargerBenchmarkPhase.ABORTED, aborted.phase)
        assertEquals(ChargerBenchmarkAbortReason.APP_LEFT, aborted.abortReason)
    }

    @Test
    fun retryResetsSavedState() {
        val completed = ChargerBenchmarkLifecycle.markSaved(
            ChargerBenchmarkLifecycle.complete(
                ChargerBenchmarkLifecycle.start(ChargerBenchmarkLifecycleState(), 0L),
                30_000L,
                result
            )
        )
        assertTrue(completed.isSaved)
        assertFalse(ChargerBenchmarkLifecycle.retry().isSaved)
    }
}
