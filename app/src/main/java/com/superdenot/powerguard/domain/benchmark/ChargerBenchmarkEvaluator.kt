package com.superdenot.powerguard.domain.benchmark

import kotlin.math.sqrt

const val CHARGER_BENCHMARK_DURATION_MS = 30_000L
const val CHARGER_BENCHMARK_SAMPLE_INTERVAL_MS = 1_000L
const val CHARGER_BENCHMARK_SETTLING_MS = 3_000L
const val CHARGER_BENCHMARK_THERMAL_LIMIT_C = 41.0f

data class ChargerBenchmarkSample(
    val elapsedMs: Long,
    val currentMa: Int,
    val voltageMv: Int,
    val temperatureCelsius: Float?,
    val isCharging: Boolean
) {
    val intakePowerW: Double
        get() = if (currentMa > 0 && voltageMv > 0) {
            (currentMa / 1000.0) * (voltageMv / 1000.0)
        } else 0.0
}

enum class ChargerBenchmarkVerdict(val label: String) {
    NET_NEGATIVE("Arus Net Negatif · Tidak Mengisi"),
    THERMAL_LIMIT("Dibatasi Suhu / Layar Aktif"),
    STANDARD_OR_HIGH_SOC("Daya Standar / Terbatas SoC Tinggi"),
    CHECK_CABLE("Cukup Stabil · Periksa Kabel/Konektor"),
    OPTIMAL("Optimal & Stabil")
}

data class ChargerBenchmarkResult(
    val peakPowerW: Double,
    val peakCurrentMa: Int,
    val sustainedPowerW: Double,
    val sustainedCurrentMa: Int,
    val voltageSpreadMv: Int,
    val currentStabilityPercent: Int,
    val temperatureDeltaCelsius: Float,
    val startingSocPercent: Int,
    val positiveSampleCount: Int,
    val verdict: ChargerBenchmarkVerdict
)

object ChargerBenchmarkEvaluator {
    /**
     * Evaluates battery-side intake only. It does not identify a charger protocol,
     * cable rating, input-side wattage, or prove that Android thermal throttling occurred.
     */
    fun evaluate(
        samples: List<ChargerBenchmarkSample>,
        startingSocPercent: Int
    ): ChargerBenchmarkResult {
        val ordered = samples.sortedBy { it.elapsedMs }
        val positive = ordered.filter { it.currentMa > 0 && it.voltageMv > 0 }
        val peak = positive.maxByOrNull { it.intakePowerW }
        val sustainedPower = trimmedMean(positive.map { it.intakePowerW })
        val sustainedCurrent = trimmedMean(positive.map { it.currentMa.toDouble() })
        val currents = positive.map { it.currentMa.toDouble() }
        val meanCurrent = mean(currents)
        val stability = if (currents.size < 2 || meanCurrent <= 0.0) {
            0
        } else {
            val variance = currents.sumOf { value ->
                val difference = value - meanCurrent
                difference * difference
            } / currents.size
            val coefficientOfVariation = sqrt(variance) / meanCurrent
            ((1.0 - coefficientOfVariation) * 100.0)
                .takeIf { it.isFinite() }
                ?.toInt()
                ?.coerceIn(0, 100) ?: 0
        }
        val voltages = positive.map { it.voltageMv }
        val voltageSpread = if (voltages.isEmpty()) 0 else voltages.max() - voltages.min()
        val temperatures = ordered.mapNotNull { it.temperatureCelsius?.takeIf(Float::isFinite) }
        val temperatureDelta = if (temperatures.size < 2) 0f else temperatures.max() - temperatures.first()
        val verdict = when {
            positive.isEmpty() -> ChargerBenchmarkVerdict.NET_NEGATIVE
            temperatures.any { it >= CHARGER_BENCHMARK_THERMAL_LIMIT_C } ||
                temperatureDelta >= 3.0f -> ChargerBenchmarkVerdict.THERMAL_LIMIT
            (startingSocPercent > 50 && sustainedPower < 7.5) ||
                sustainedPower < 5.0 -> ChargerBenchmarkVerdict.STANDARD_OR_HIGH_SOC
            stability < 85 || voltageSpread >= 150 -> ChargerBenchmarkVerdict.CHECK_CABLE
            else -> ChargerBenchmarkVerdict.OPTIMAL
        }
        return ChargerBenchmarkResult(
            peakPowerW = peak?.intakePowerW ?: 0.0,
            peakCurrentMa = peak?.currentMa ?: 0,
            sustainedPowerW = sustainedPower,
            sustainedCurrentMa = sustainedCurrent.toInt(),
            voltageSpreadMv = voltageSpread,
            currentStabilityPercent = stability,
            temperatureDeltaCelsius = temperatureDelta,
            startingSocPercent = startingSocPercent.coerceIn(0, 100),
            positiveSampleCount = positive.size,
            verdict = verdict
        )
    }

    /** Captures every positive tick immediately; negative/zero ticks are ignored. */
    fun shouldRecord(sample: ChargerBenchmarkSample, chargingTransitionElapsedMs: Long): Boolean =
        sample.currentMa > 0 && sample.voltageMv > 0 &&
            (sample.elapsedMs >= 0L || sample.elapsedMs < CHARGER_BENCHMARK_SETTLING_MS ||
                sample.elapsedMs >= chargingTransitionElapsedMs + CHARGER_BENCHMARK_SETTLING_MS)

    private fun trimmedMean(values: List<Double>): Double {
        if (values.isEmpty()) return 0.0
        val sorted = values.sorted()
        val trimEachSide = if (sorted.size >= 7) (sorted.size * 0.15).toInt() else 0
        val retained = sorted.subList(trimEachSide, sorted.size - trimEachSide)
        return mean(retained)
    }

    private fun mean(values: List<Double>): Double =
        if (values.isEmpty()) 0.0 else values.average().takeIf(Double::isFinite) ?: 0.0
}
