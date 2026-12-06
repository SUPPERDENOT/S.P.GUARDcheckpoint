package com.superdenot.powerguard.domain.engine

import com.superdenot.powerguard.domain.model.BatteryChargeStatus
import com.superdenot.powerguard.domain.model.LiveBatteryState
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.exp
import kotlin.math.roundToInt

/** Pure runtime estimator over the existing calibrated battery-side current stream. */
internal class DischargingEtaEstimator(
    private val windowMs: Long = DEFAULT_WINDOW_MS,
    private val halfLifeMs: Double = DEFAULT_HALF_LIFE_MS,
    private val smoothingSamples: Int = SMOOTHING_SAMPLES
) {
    private data class Sample(val currentMa: Double, val elapsedRealtimeMs: Long)
    private val samples = ArrayDeque<Sample>()

    init { require(windowMs > 0L && halfLifeMs > 0.0 && smoothingSamples >= 1) }

    fun addSample(state: LiveBatteryState, effectiveCapacityMah: Int?, elapsedRealtimeMs: Long): Long? {
        // EXTRA_PLUGGED availability is metadata availability, not connection state.
        // Android may retain STATUS_FULL briefly after unplugging at 97–100%.
        val isUnplugged = !state.isPowerConnected &&
            state.batteryChargeStatus != BatteryChargeStatus.CHARGING
        if (!isUnplugged || !state.isChargingStatusAvailable ||
            !state.isLevelAvailable || state.level !in 1..100 ||
            !state.isCurrentAvailable ||
            state.currentMa !in -MAXIMUM_CURRENT_MA.toInt()..-MINIMUM_CURRENT_MA.toInt()
        ) {
            reset()
            return null
        }
        val current = abs(state.currentMa.toLong()).toDouble()
        if (!current.isFinite() || current < MINIMUM_CURRENT_MA) {
            reset()
            return null
        }
        val previous = samples.lastOrNull()
        if (previous != null && elapsedRealtimeMs <= previous.elapsedRealtimeMs) {
            return estimateMinutes(state.level, effectiveCapacityMah, elapsedRealtimeMs)
        }
        samples.addLast(Sample(current, elapsedRealtimeMs))
        prune(elapsedRealtimeMs)
        while (samples.size > smoothingSamples) samples.removeFirst()
        return estimateMinutes(state.level, effectiveCapacityMah, elapsedRealtimeMs)
    }

    fun estimateMinutes(level: Int, effectiveCapacityMah: Int?, nowElapsedRealtimeMs: Long): Long? {
        val capacity = effectiveCapacityMah?.takeIf { it in MIN_CAPACITY_MAH..MAX_CAPACITY_MAH } ?: return null
        if (level !in 1..100) return null
        prune(nowElapsedRealtimeMs)
        if (samples.isEmpty()) return null
        val latest = samples.lastOrNull() ?: return null
        if (nowElapsedRealtimeMs - latest.elapsedRealtimeMs !in 0L..MAX_SAMPLE_AGE_MS) return null

        var weightedCurrent = 0.0
        var totalWeight = 0.0
        var minimum = Double.POSITIVE_INFINITY
        var maximum = 0.0
        samples.forEach { sample ->
            minimum = minOf(minimum, sample.currentMa)
            maximum = maxOf(maximum, sample.currentMa)
            val age = (nowElapsedRealtimeMs - sample.elapsedRealtimeMs).coerceAtLeast(0L)
            val weight = exp(-LN_2 * age.toDouble() / halfLifeMs)
            weightedCurrent += sample.currentMa * weight
            totalWeight += weight
        }
        if (totalWeight <= 0.0) return null
        val averageCurrent = weightedCurrent / totalWeight
        if (!averageCurrent.isFinite() || averageCurrent < MINIMUM_CURRENT_MA) return null
        if (maximum - minimum > averageCurrent * MAX_RELATIVE_SPREAD) return null

        val safeCurrent = averageCurrent.coerceIn(MINIMUM_CURRENT_MA, MAXIMUM_CURRENT_MA)
        val remainingMah = capacity.toDouble() * level / 100.0
        if (!remainingMah.isFinite() || remainingMah <= 0.0) return null
        val rawMinutes = remainingMah * 60.0 / safeCurrent
        if (!rawMinutes.isFinite()) return null
        return ceil(rawMinutes - 1e-9).toLong().coerceIn(MINIMUM_ETA_MINUTES, MAXIMUM_ETA_MINUTES)
    }

    fun reset() = samples.clear()
    internal fun sampleCount(): Int = samples.size

    private fun prune(nowElapsedRealtimeMs: Long) {
        while (samples.isNotEmpty() && nowElapsedRealtimeMs - samples.first().elapsedRealtimeMs > windowMs) {
            samples.removeFirst()
        }
    }

    companion object {
        const val MINIMUM_CURRENT_MA = 50.0
        const val MAXIMUM_CURRENT_MA = 6_000.0
        const val MINIMUM_ETA_MINUTES = 1L
        const val MAXIMUM_ETA_MINUTES = 72L * 60L
        const val MIN_CAPACITY_MAH = 1_000
        const val MAX_CAPACITY_MAH = 20_000
        const val SMOOTHING_SAMPLES = 3
        const val DEFAULT_WINDOW_MS = 120_000L
        const val DEFAULT_HALF_LIFE_MS = 30_000.0
        const val MAX_SAMPLE_AGE_MS = 5_000L
        private const val MAX_RELATIVE_SPREAD = 0.75
        private const val LN_2 = 0.6931471805599453

        fun effectiveCapacityMah(designCapacityMah: Int?, sohPercentage: Float?): Int? {
            val design = designCapacityMah?.takeIf { it in MIN_CAPACITY_MAH..MAX_CAPACITY_MAH } ?: return null
            val soh = sohPercentage?.takeIf { it.isFinite() && it in 1f..100f } ?: return null
            return (design * soh / 100f).roundToInt().takeIf { it in MIN_CAPACITY_MAH..MAX_CAPACITY_MAH }
        }

        fun formatCompact(minutes: Long?): String {
            if (minutes == null || minutes <= 0L) return "~..."
            val safe = minutes.coerceIn(MINIMUM_ETA_MINUTES, MAXIMUM_ETA_MINUTES)
            val hours = safe / 60L
            val remainder = safe % 60L
            return if (hours > 0L) "~${hours}j ${remainder}m tersisa" else "~${remainder}m tersisa"
        }
    }
}
