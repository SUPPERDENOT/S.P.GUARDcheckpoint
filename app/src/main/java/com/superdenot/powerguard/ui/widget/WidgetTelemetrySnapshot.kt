package com.superdenot.powerguard.ui.widget
import com.superdenot.powerguard.domain.model.BatteryChargeStatus
import com.superdenot.powerguard.domain.model.LiveBatteryState
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.math.ceil
/** Immutable, sensor-provenance-preserving data consumed by launcher widgets. */
data class WidgetTelemetrySnapshot(
    val batteryPercent: Int? = null, val currentMa: Int? = null, val voltageMv: Int? = null,
    val powerWatt: Float? = null, val temperatureCelsius: Float? = null, val sohPercent: Float? = null,
    val sleepPercent: Float? = null, val currentSparklineMa: List<Float> = emptyList(),
    val sparklineSamples: Map<String, List<Float>> = emptyMap(), val isCharging: Boolean = false,
    val batteryChargeStatus: BatteryChargeStatus = BatteryChargeStatus.UNKNOWN,
    val isChargingStatusAvailable: Boolean = false,
    val designCapacityMah: Int? = null,
    val chargingEtaMinutes: Long? = null,
    val isChargingEtaTracking: Boolean = false,
    val averageDischargeCurrentMa: Double? = null,
    val averageDischargeCurrentUpdatedAtMillis: Long? = null,
    val dischargingEtaMinutes: Long? = null,
    val dischargingEtaUpdatedAtMillis: Long? = null,
    val isPowerConnected: Boolean = false
) {
    fun normalizedForDisplay(): WidgetTelemetrySnapshot {
        fun signedCurrent(value: Int?): Int? = value?.let {
            when {
                it == 0 -> 0
                batteryChargeStatus == BatteryChargeStatus.CHARGING ||
                    (batteryChargeStatus == BatteryChargeStatus.FULL && isPowerConnected) ->
                    kotlin.math.abs(it.toLong()).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
                batteryChargeStatus == BatteryChargeStatus.DISCHARGING ||
                    (batteryChargeStatus == BatteryChargeStatus.FULL && !isPowerConnected) ->
                    -kotlin.math.abs(it.toLong()).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
                else -> it
            }
        }
        fun signedPower(value: Float?): Float? = value?.takeIf { it.isFinite() }?.let {
            when {
                it == 0f -> 0f
                batteryChargeStatus == BatteryChargeStatus.CHARGING ||
                    (batteryChargeStatus == BatteryChargeStatus.FULL && isPowerConnected) -> kotlin.math.abs(it)
                batteryChargeStatus == BatteryChargeStatus.DISCHARGING ||
                    (batteryChargeStatus == BatteryChargeStatus.FULL && !isPowerConnected) -> -kotlin.math.abs(it)
                else -> it
            }
        }
        return copy(currentMa = signedCurrent(currentMa), powerWatt = signedPower(powerWatt))
    }

    companion object {
        const val MAX_SPARKLINE_SAMPLES = 24
        private fun resolvedPowerWatt(state: LiveBatteryState): Float? {
            val raw = state.powerWatt.takeIf { state.isPowerAvailable && it.isFinite() && it != 0f }
            if (raw != null) return raw
            if (!state.isCurrentAvailable || !state.isVoltageAvailable || state.currentMa == 0 || state.voltageMv <= 0) return null
            return (state.currentMa.toDouble() * state.voltageMv.toDouble() / 1_000_000.0).toFloat().takeIf { it.isFinite() && it != 0f }
        }
        fun from(
            state: LiveBatteryState,
            sohPercent: Float?,
            averageDischargeCurrentMa: Double? = null,
            averageDischargeCurrentUpdatedAtMillis: Long? = null
        ): WidgetTelemetrySnapshot = WidgetTelemetrySnapshot(
            batteryPercent = state.level.takeIf { state.isLevelAvailable && it in 0..100 },
            currentMa = state.currentMa.takeIf { state.isCurrentAvailable },
            voltageMv = state.voltageMv.takeIf { state.isVoltageAvailable },
            powerWatt = resolvedPowerWatt(state),
            temperatureCelsius = state.tempCelsius.takeIf { state.isTemperatureAvailable && it.isFinite() },
            sohPercent = sohPercent?.takeIf { it.isFinite() && it in 0f..200f },
            isCharging = state.isCharging, batteryChargeStatus = state.batteryChargeStatus,
            isPowerConnected = state.isPowerConnected,
            isChargingStatusAvailable = state.isChargingStatusAvailable,
            designCapacityMah = state.designCapacityMah.takeIf { it in 1_000..20_000 },
            chargingEtaMinutes = state.chargingEtaMinutes?.takeIf { it > 0L && state.isChargingEtaTracking }
                ?: state.osChargingEtaMillis?.takeIf { it > 0L }?.let { ceil(it / 60_000.0).toLong().coerceAtLeast(1L) },
            isChargingEtaTracking = state.isChargingEtaTracking || (state.osChargingEtaMillis ?: 0L) > 0L,
            averageDischargeCurrentMa = averageDischargeCurrentMa?.takeIf { it.isFinite() && it > 50.0 },
            averageDischargeCurrentUpdatedAtMillis = averageDischargeCurrentUpdatedAtMillis
        )
    }
}
internal fun WidgetTelemetrySnapshot.sanitizedForWidget(): WidgetTelemetrySnapshot = copy(
    batteryPercent = batteryPercent?.takeIf { it in 0..100 },
    voltageMv = voltageMv?.takeIf { it > 0 },
    powerWatt = powerWatt?.takeIf { it.isFinite() },
    temperatureCelsius = temperatureCelsius?.takeIf { it.isFinite() },
    sohPercent = sohPercent?.takeIf { it.isFinite() && it in 0f..200f },
    sleepPercent = sleepPercent?.takeIf { it.isFinite() && it in 0f..100f },
    designCapacityMah = designCapacityMah?.takeIf { it in 1_000..20_000 },
    chargingEtaMinutes = chargingEtaMinutes?.takeIf { it > 0L },
    averageDischargeCurrentMa = averageDischargeCurrentMa?.takeIf { it.isFinite() && it > 50.0 },
    dischargingEtaMinutes = dischargingEtaMinutes?.takeIf { it > 0L },
    currentSparklineMa = currentSparklineMa.filter { it.isFinite() }
        .takeLast(WidgetTelemetrySnapshot.MAX_SPARKLINE_SAMPLES),
    sparklineSamples = sparklineSamples.mapValues { (_, samples) ->
        samples.filter { it.isFinite() }.takeLast(WidgetTelemetrySnapshot.MAX_SPARKLINE_SAMPLES)
    }
)

data class WidgetBenchmarkSnapshot(val topChargerName: String? = null, val topSustainedPowerW: Double? = null, val stabilityPercent: Int? = null)
object WidgetTelemetryFormatter {
    const val PLACEHOLDER_DASH = "—"

    fun current(v: Int?): String = v?.let { if (it == 0) "0 mA" else String.format(Locale.US, "%+d mA", it) } ?: "—"
    fun currentForStatus(v: Int?, status: BatteryChargeStatus, powerConnected: Boolean, compact: Boolean): String {
        if (v == null) return "—"
        val normalized = WidgetTelemetrySnapshot(
            currentMa = v,
            batteryChargeStatus = status,
            isPowerConnected = powerConnected
        ).normalizedForDisplay().currentMa ?: return "—"
        val value = if (normalized == 0) "0" else String.format(Locale.US, "%+d", normalized)
        return if (compact) "${value}mA" else "${value} mA"
    }
    fun power(v: Float?): String = v?.takeIf { it.isFinite() }?.let { if (it == 0f) "0.0 W" else String.format(Locale.US, "%+.1f W", it) } ?: "—"
    fun powerForStatus(v: Float?, status: BatteryChargeStatus, powerConnected: Boolean, compact: Boolean): String {
        if (v == null || !v.isFinite()) return "—"
        val normalized = WidgetTelemetrySnapshot(
            powerWatt = v,
            batteryChargeStatus = status,
            isPowerConnected = powerConnected
        ).normalizedForDisplay().powerWatt ?: return "—"
        val value = if (normalized == 0f) "0.0" else String.format(Locale.US, "%+.1f", normalized)
        return if (compact) "${value}W" else "${value} W"
    }
    fun compactTelemetryLine(currentMa: Int?, powerWatt: Float?, temperatureCelsius: Float?): String {
        val a=currentMa?.let { if (it == 0) "0mA" else String.format(Locale.US,"%+dmA",it) } ?: "—"
        val b=powerWatt?.takeIf { it.isFinite() }?.let { if (it == 0f) "0.0W" else String.format(Locale.US,"%+.1fW",it) } ?: "—"
        val c=temperatureCelsius?.takeIf { it.isFinite() }?.let { String.format(Locale.US,"%.1f°C",it) } ?: "—"
        return "$a · $b · $c"
    }
    fun voltage(v: Int?): String = v?.takeIf { it>0 }?.let { String.format(Locale.US,"%.2f V",it/1000f) } ?: "—"
    fun voltageCompact(v: Int?): String = voltage(v).replace(" ", "")
    fun temperature(v: Float?): String = v?.takeIf { it.isFinite() }?.let { String.format(Locale.US,"%.1f °C",it) } ?: "—"
    fun temperatureCompact(v: Float?): String = temperature(v).replace(" ", "")
    fun batteryChargeLabel(s: WidgetTelemetrySnapshot): String =
        if (!s.isChargingStatusAvailable) "Unknown" else when (s.batteryChargeStatus) {
            BatteryChargeStatus.CHARGING -> "Charging"
            BatteryChargeStatus.DISCHARGING -> "Discharging"
            BatteryChargeStatus.FULL -> "Full"
            BatteryChargeStatus.NOT_CHARGING -> "Not charging"
            BatteryChargeStatus.UNKNOWN -> "Unknown"
        }
    fun batteryPercentText(value: Int?): String =
        value?.takeIf { it in 0..100 }?.let { "$it%" } ?: "--%"

    fun tacticalHudCompactStatus(s: WidgetTelemetrySnapshot): String =
        if (!s.isChargingStatusAvailable) "Unknown" else when (s.batteryChargeStatus) {
            BatteryChargeStatus.CHARGING -> "Charge"
            BatteryChargeStatus.DISCHARGING -> "Disch."
            BatteryChargeStatus.FULL -> "Full"
            BatteryChargeStatus.NOT_CHARGING -> "Not chg."
            BatteryChargeStatus.UNKNOWN -> "Unknown"
        }

    fun tacticalHudCompactCurrentAndTemperature(s: WidgetTelemetrySnapshot): String {
        val temperature = s.temperatureCelsius?.takeIf { it.isFinite() }?.let(::temperatureCompact) ?: "—"
        return "• $temperature"
    }

    fun tacticalHudCompactPowerAndVoltage(s: WidgetTelemetrySnapshot): String {
        val power = powerForStatus(s.powerWatt, s.batteryChargeStatus, s.isPowerConnected, compact = true)
        return "$power · ${voltageCompact(s.voltageMv)}"
    }

    /** Compact Tactical HUD shows an ETA only while charging; shared ETA formatters remain untouched. */
    fun tacticalHudCompactEta(s: WidgetTelemetrySnapshot): String? {
        if (s.batteryChargeStatus != BatteryChargeStatus.CHARGING) return null
        val eta = chargingEta(s)
        return when {
            eta.startsWith("~") -> eta.removeSuffix(" penuh").replace(" ", "")
            eta == "Penuh" || eta == "Nonaktif" || eta == PLACEHOLDER_DASH -> null
            else -> eta
        }
    }

    fun batteryStatus(s: WidgetTelemetrySnapshot): String {
        val level = batteryPercentText(s.batteryPercent)
        return level + " · " + batteryChargeLabel(s)
    }
    fun metricLabel(metric: WidgetMetric, compact: Boolean): String = when (metric) {
        WidgetMetric.CHARGING_ETA -> "Estimasi Penuh"
        WidgetMetric.BATTERY_ETA -> "Estimasi Pakai"
        else -> metric.label
    }
    fun chargingEta(s: WidgetTelemetrySnapshot): String {
        if (s.batteryChargeStatus == BatteryChargeStatus.FULL) {
            return if (s.isPowerConnected) "Penuh" else "Nonaktif"
        }
        if (s.isPowerConnected && s.batteryPercent == 100) return "Penuh"
        return when (s.batteryChargeStatus) {
            BatteryChargeStatus.DISCHARGING, BatteryChargeStatus.NOT_CHARGING -> "Nonaktif"
            BatteryChargeStatus.CHARGING -> s.chargingEtaMinutes?.takeIf { it > 0L }?.let { formatCompactEta(it, charging = true) } ?: if (s.isChargingEtaTracking) "Menghitung…" else PLACEHOLDER_DASH
            BatteryChargeStatus.FULL -> "Nonaktif"
            BatteryChargeStatus.UNKNOWN -> "Belum tersedia"
        }
    }
    fun batteryEta(s: WidgetTelemetrySnapshot, nowMillis: Long = System.currentTimeMillis()): String {
        if (s.isPowerConnected && s.batteryChargeStatus == BatteryChargeStatus.FULL) return "Penuh"
        if (!s.isPowerConnected && s.isChargingStatusAvailable &&
            s.batteryChargeStatus != BatteryChargeStatus.CHARGING
        ) {
            val age = s.dischargingEtaUpdatedAtMillis?.let { nowMillis - it }
            return if (s.dischargingEtaMinutes?.let { it > 0L } == true && age != null && age in 0L..MAX_DISCHARGE_ETA_AGE_MS) {
                formatCompactEta(s.dischargingEtaMinutes, charging = false)
            } else if (s.batteryPercent != null && s.designCapacityMah != null) "Menghitung…" else PLACEHOLDER_DASH
        }
        return when (s.batteryChargeStatus) {
            BatteryChargeStatus.FULL -> "Penuh"
            BatteryChargeStatus.CHARGING -> "Mengisi daya"
            BatteryChargeStatus.DISCHARGING -> if (s.batteryPercent != null && s.designCapacityMah != null) "Menghitung…" else PLACEHOLDER_DASH
            BatteryChargeStatus.NOT_CHARGING, BatteryChargeStatus.UNKNOWN -> PLACEHOLDER_DASH
        }
    }

    private fun formatCompactEta(minutes: Long, charging: Boolean): String {
        if (minutes <= 0L) return if (charging) "Penuh" else "~0m"
        val hours = minutes / 60L
        val remaining = minutes % 60L
        return if (hours > 0L) {
            "~${hours}j ${remaining}m" + if (charging) " penuh" else ""
        } else if (charging) {
            "~${minutes}m penuh"
        } else {
            "~${minutes}m"
        }
    }
    const val MAX_DISCHARGE_AVERAGE_AGE_MS = 24L * 60L * 60L * 1_000L
    const val MAX_DISCHARGE_ETA_AGE_MS = 5L * 60L * 1_000L

    fun companionMetricValue(metric: WidgetMetric, s: WidgetTelemetrySnapshot): String = when (metric) {
        WidgetMetric.SOH_PERCENT -> "SOH ${sohValue(s.sohPercent)}"
        else -> metricValue(metric, s)
    }
    fun metricValue(metric: WidgetMetric, s: WidgetTelemetrySnapshot): String = when(metric) {
        WidgetMetric.BATTERY_STATUS -> batteryStatus(s)
        WidgetMetric.CURRENT_MA -> current(s.currentMa)
        WidgetMetric.POWER_W -> power(s.powerWatt)
        WidgetMetric.TEMPERATURE_C -> temperature(s.temperatureCelsius)
        WidgetMetric.VOLTAGE_V -> voltage(s.voltageMv)
        WidgetMetric.SOH_PERCENT -> sohValue(s.sohPercent)
        WidgetMetric.DEEP_SLEEP_PERCENT -> s.sleepPercent?.takeIf { it.isFinite() && it in 0f..100f }?.let { "Sleep ${it.roundToInt()}%" } ?: "Sleep --"
        WidgetMetric.CHARGING_ETA -> chargingEta(s)
        WidgetMetric.BATTERY_ETA -> batteryEta(s)
        WidgetMetric.TIME_REMAINING, WidgetMetric.PEAK_SESSION, WidgetMetric.POPUP_GUARD_STATUS -> ""
    }
    fun soh(v: Float?): String = percentage(v,"SOH")
    fun sohValue(v: Float?): String = v?.takeIf { it.isFinite() && it in 0f..200f }?.let { "${it.roundToInt()}%" } ?: "--%"
    fun sleep(v: Float?): String = v?.takeIf { it.isFinite() && it in 0f..100f }?.let { "Sleep ${it.roundToInt()}%" } ?: "Sleep --"
    fun percentage(v: Float?, prefix: String): String = v?.takeIf { it.isFinite() && it in 0f..200f }?.let { "$prefix ${String.format(Locale.US,"%.1f",it)}%" } ?: "$prefix --"
    fun chargerRank(s: WidgetBenchmarkSnapshot): String = s.topChargerName?.takeIf { it.isNotBlank() }?.let { "#1 $it" } ?: "Siaga Benchmark"
    fun benchmarkStability(s: WidgetBenchmarkSnapshot): String = s.stabilityPercent?.takeIf { it in 0..100 }?.let { "$it% Stabilitas" } ?: "Uji 30d"
    fun benchmarkActionLabel(s: WidgetBenchmarkSnapshot): String = if(s.topChargerName.isNullOrBlank()) "Uji 30d" else "Uji Charger"
}
class WidgetSparklineBuffer(private val capacity: Int=WidgetTelemetrySnapshot.MAX_SPARKLINE_SAMPLES, initialValues: List<Float> = emptyList()) {
    private val values=ArrayDeque<Float>(capacity.coerceAtLeast(1)).apply { initialValues.filter { it.isFinite() }.takeLast(capacity.coerceAtLeast(1)).forEach(::addLast) }
    init { require(capacity>0) { "Sparkline capacity must be positive" } }
    fun append(value: Float): List<Float> { if(value.isFinite()){ if(values.size==capacity) values.removeFirst(); values.addLast(value) }; return snapshot() }
    fun snapshot(): List<Float> = values.toList()
}


internal fun resolveWidgetBatteryRingColor(
    temperatureCelsius: Float?,
    chargeStatus: BatteryChargeStatus,
    normalAccent: Int
): Int = when {
    temperatureCelsius?.let { it.isFinite() && it > 40f } == true -> WidgetStyleResolver.THERMAL_AMBER
    chargeStatus == BatteryChargeStatus.CHARGING -> 0xFF10B981.toInt()
    chargeStatus == BatteryChargeStatus.DISCHARGING -> 0xFF38BDF8.toInt()
    else -> normalAccent
}


internal fun WidgetPalette.instrumentGaugeOutline(): Int =
    if (isDark) 0xFF94A3B8.toInt() else 0xFF64748B.toInt()
