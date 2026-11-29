package com.superdenot.powerguard.domain.engine

import com.superdenot.powerguard.data.local.entity.BatterySampleEntity
import com.superdenot.powerguard.data.local.entity.ChargingSessionEntity
import com.superdenot.powerguard.data.local.relation.ChargingSessionWithSamples
import kotlin.math.roundToInt

/** Estimasi kapasitas efektif berbasis sesi, bukan pengukuran laboratorium. */
data class BatteryHealthEstimate(
    val estimatedCapacityMah: Int,
    val healthPercentage: Float
)

data class BatteryHealthAggregate(
    val estimate: BatteryHealthEstimate,
    val latestSessionId: Long,
    val timestamp: Long
)

object BatteryHealthEstimator {
    const val MIN_DESIGN_CAPACITY_MAH = 1_000
    const val MAX_DESIGN_CAPACITY_MAH = 20_000
    const val MIN_ESTIMATED_CAPACITY_MAH = 500
    const val MAX_ESTIMATED_CAPACITY_MAH = 20_000
    const val MIN_CHARGE_DELTA_PERCENT = 30
    const val MIN_DELIVERED_MAH = 250.0
    const val MIN_HEALTH_PERCENT = 50f
    const val MAX_HEALTH_PERCENT = 100f
    const val RECENT_SESSION_WINDOW = 8
    private const val MAX_SAMPLE_GAP_MS = 5_000L
    private const val MILLIS_PER_HOUR = 3_600_000.0

    fun estimate(
        totalMahDelivered: Double,
        startLevel: Int,
        endLevel: Int,
        designCapacityMah: Int
    ): BatteryHealthEstimate? {
        if (!totalMahDelivered.isFinite() || totalMahDelivered <= MIN_DELIVERED_MAH) return null
        if (startLevel !in 0..100 || endLevel !in 0..100) return null
        val deltaPercent = endLevel - startLevel
        if (deltaPercent < MIN_CHARGE_DELTA_PERCENT || startLevel > 70) return null
        if (designCapacityMah !in MIN_DESIGN_CAPACITY_MAH..MAX_DESIGN_CAPACITY_MAH) return null

        val rawCapacityMah = totalMahDelivered * 100.0 / deltaPercent.toDouble()
        if (!rawCapacityMah.isFinite() || rawCapacityMah <= 0.0) return null
        return clampToPhysicalBounds(rawCapacityMah, designCapacityMah)
    }

    /** Trim CV/trickle charge after the first persisted sample that reaches 100%. */
    fun estimate(
        session: ChargingSessionEntity,
        samples: List<BatterySampleEntity>,
        designCapacityMah: Int
    ): BatteryHealthEstimate? {
        val endLevel = session.endLevel ?: return null
        val effectiveMah = if (endLevel >= 100) {
            // Prefer integration through the first 100% sample to exclude post-full trickle.
            // If no pre-100% interval was persisted, fall back to the completed session aggregate.
            integrateChargeUntilFirstFullSample(samples) ?: session.totalMahDelivered
        } else {
            session.totalMahDelivered
        }
        return estimate(effectiveMah, session.startLevel, endLevel, designCapacityMah)
    }

    fun estimateRecentSessions(
        sessions: List<ChargingSessionWithSamples>,
        designCapacityMah: Int,
        maxSessions: Int = RECENT_SESSION_WINDOW
    ): BatteryHealthAggregate? {
        if (designCapacityMah !in MIN_DESIGN_CAPACITY_MAH..MAX_DESIGN_CAPACITY_MAH) return null
        val valid = sessions.asSequence()
            .filter { it.session.endTime != null && it.session.endLevel != null }
            .sortedByDescending { it.session.endTime ?: Long.MIN_VALUE }
            .take(maxSessions.coerceAtLeast(1))
            .mapNotNull { row ->
                val estimate = estimate(row.session, row.samples, designCapacityMah) ?: return@mapNotNull null
                val delta = (row.session.endLevel ?: return@mapNotNull null) - row.session.startLevel
                val endTime = row.session.endTime ?: return@mapNotNull null
                if (delta < MIN_CHARGE_DELTA_PERCENT || row.session.startLevel > 70) return@mapNotNull null
                Triple(row.session, estimate, delta)
            }
            .toList()
        if (valid.isEmpty()) return null

        val totalWeight = valid.sumOf { it.third }.toDouble()
        if (totalWeight <= 0.0) return null
        val weightedCapacity = valid.sumOf { it.second.estimatedCapacityMah.toDouble() * it.third } / totalWeight
        val aggregate = clampToPhysicalBounds(weightedCapacity, designCapacityMah) ?: return null
        val latest = valid.first().first
        return BatteryHealthAggregate(
            estimate = aggregate,
            latestSessionId = latest.id,
            timestamp = latest.endTime ?: return null
        )
    }

    internal fun integrateChargeUntilFirstFullSample(samples: List<BatterySampleEntity>): Double? {
        val ordered = samples.sortedBy { it.timestamp }
        val firstFullIndex = ordered.indexOfFirst { it.isLevelAvailable && it.batteryLevel >= 100 }
        if (firstFullIndex <= 0) return null

        var previous: BatterySampleEntity? = null
        var accumulatedMah = 0.0
        for (sample in ordered.take(firstFullIndex + 1)) {
            if (!sample.isCurrentAvailable) {
                previous = null
                continue
            }
            val before = previous
            if (before != null) {
                val deltaMs = sample.timestamp - before.timestamp
                if (deltaMs in 1L..MAX_SAMPLE_GAP_MS) {
                    val previousMa = before.currentMa.coerceAtLeast(0)
                    val currentMa = sample.currentMa.coerceAtLeast(0)
                    accumulatedMah += (previousMa + currentMa) / 2.0 * deltaMs / MILLIS_PER_HOUR
                }
            }
            previous = sample
        }
        return accumulatedMah.takeIf { it.isFinite() && it > 0.0 }
    }

    fun isValidStoredSnapshot(
        estimatedCapacityMah: Int,
        designCapacityMah: Int,
        healthPercentage: Float
    ): Boolean {
        if (estimatedCapacityMah !in MIN_ESTIMATED_CAPACITY_MAH..MAX_ESTIMATED_CAPACITY_MAH) return false
        if (designCapacityMah !in MIN_DESIGN_CAPACITY_MAH..MAX_DESIGN_CAPACITY_MAH) return false
        if (!healthPercentage.isFinite() || healthPercentage !in MIN_HEALTH_PERCENT..MAX_HEALTH_PERCENT) return false
        val expected = estimatedCapacityMah.toFloat() / designCapacityMah.toFloat() * 100f
        return expected.isFinite() && kotlin.math.abs(expected - healthPercentage) < 0.2f
    }

    private fun clampToPhysicalBounds(rawCapacityMah: Double, designCapacityMah: Int): BatteryHealthEstimate? {
        if (!rawCapacityMah.isFinite() || designCapacityMah !in MIN_DESIGN_CAPACITY_MAH..MAX_DESIGN_CAPACITY_MAH) return null
        val minimumCapacity = designCapacityMah * MIN_HEALTH_PERCENT / 100.0
        val maximumCapacity = designCapacityMah * MAX_HEALTH_PERCENT / 100.0
        val capacityMah = rawCapacityMah.coerceIn(minimumCapacity, maximumCapacity).roundToInt()
        val health = capacityMah.toFloat() / designCapacityMah.toFloat() * 100f
        if (!health.isFinite()) return null
        return BatteryHealthEstimate(capacityMah, health.coerceIn(MIN_HEALTH_PERCENT, MAX_HEALTH_PERCENT))
    }
}
