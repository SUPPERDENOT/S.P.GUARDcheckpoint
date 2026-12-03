package com.superdenot.powerguard.ui.widget

import com.superdenot.powerguard.domain.model.LiveBatteryState
import java.util.Locale
import kotlin.math.roundToInt

/** Immutable, sensor-provenance-preserving data consumed by launcher widgets. */
data class WidgetTelemetrySnapshot(
    val batteryPercent: Int? = null,
    val currentMa: Int? = null,
    val voltageMv: Int? = null,
    val powerWatt: Float? = null,
    val temperatureCelsius: Float? = null,
    val sohPercent: Float? = null,
    val sleepPercent: Float? = null,
    val currentSparklineMa: List<Float> = emptyList(),
    val sparklineSamples: Map<String, List<Float>> = emptyMap(),
    val isCharging: Boolean = false
) {
    companion object {
        const val MAX_SPARKLINE_SAMPLES = 24

        /**
         * Keeps battery-side power signed: positive while charging, negative while discharging.
         * The engine normally supplies signed power; current × voltage is a fallback when that
         * reading is unavailable or zero but both source measurements are valid.
         */
        private fun resolvedPowerWatt(state: LiveBatteryState): Float? {
            val rawPower = state.powerWatt.takeIf {
                state.isPowerAvailable && it.isFinite() && it != 0f
            }
            if (rawPower != null) return rawPower

            if (!state.isCurrentAvailable || !state.isVoltageAvailable ||
                state.currentMa == 0 || state.voltageMv <= 0
            ) return null

            return (state.currentMa.toDouble() * state.voltageMv.toDouble() / 1_000_000.0)
                .toFloat()
                .takeIf { it.isFinite() && it != 0f }
        }

        fun from(state: LiveBatteryState, sohPercent: Float?): WidgetTelemetrySnapshot =
            WidgetTelemetrySnapshot(
                batteryPercent = state.level.takeIf { state.isLevelAvailable && it in 0..100 },
                currentMa = state.currentMa.takeIf { state.isCurrentAvailable },
                voltageMv = state.voltageMv.takeIf { state.isVoltageAvailable },
                powerWatt = resolvedPowerWatt(state),
                temperatureCelsius = state.tempCelsius.takeIf { state.isTemperatureAvailable && it.isFinite() },
                sohPercent = sohPercent?.takeIf { it.isFinite() && it in 0f..200f },
                isCharging = state.isCharging
            )
    }
}

data class WidgetBenchmarkSnapshot(
    val topChargerName: String? = null,
    val topSustainedPowerW: Double? = null,
    val stabilityPercent: Int? = null
)

object WidgetTelemetryFormatter {
    fun current(valueMa: Int?): String = valueMa?.let { String.format(Locale.US, "%+d mA", it) } ?: "— mA"
    fun power(valueWatt: Float?): String = valueWatt?.takeIf { it.isFinite() }
        ?.let { String.format(Locale.US, "%+.1f W", it) } ?: "— W"

    /** Single-line telemetry tuned for narrow launcher cells; no optional spaces inside units. */
    fun compactTelemetryLine(currentMa: Int?, powerWatt: Float?, temperatureCelsius: Float?): String {
        val current = currentMa?.let { (if (it >= 0) "+" else "") + it + "mA" } ?: "—mA"
        val power = powerWatt?.takeIf { it.isFinite() }
            ?.let { String.format(Locale.US, "%+.1fW", it) } ?: "—W"
        val temperature = temperatureCelsius?.takeIf { it.isFinite() }
            ?.let { String.format(Locale.US, "%.1f°C", it) } ?: "—°C"
        return "$current · $power · $temperature"
    }
    fun voltage(valueMv: Int?): String = valueMv?.takeIf { it > 0 }
        ?.let { String.format(Locale.US, "%.2f V", it / 1000f) } ?: "— V"
    fun temperature(valueCelsius: Float?): String = valueCelsius?.takeIf { it.isFinite() }
        ?.let { String.format(Locale.US, "%.1f°C", it) } ?: "—°C"
    fun metricValue(metric: WidgetMetric, snapshot: WidgetTelemetrySnapshot): String = when (metric) {
        WidgetMetric.CURRENT_MA -> current(snapshot.currentMa)
        WidgetMetric.POWER_W -> power(snapshot.powerWatt)
        WidgetMetric.TEMPERATURE_C -> temperature(snapshot.temperatureCelsius)
        WidgetMetric.VOLTAGE_V -> voltage(snapshot.voltageMv)
        WidgetMetric.SOH_PERCENT -> sohValue(snapshot.sohPercent)
        WidgetMetric.DEEP_SLEEP_PERCENT -> snapshot.sleepPercent?.takeIf { it.isFinite() && it in 0f..100f }
            ?.let { "Sleep ${it.roundToInt()}%" } ?: "Sleep --"
    }

    fun soh(valuePercent: Float?): String = percentage(valuePercent, "SOH")
    fun sohValue(valuePercent: Float?): String = valuePercent
        ?.takeIf { it.isFinite() && it in 0f..200f }
        ?.let { "${it.roundToInt()}%" } ?: "--%"
    fun sleep(valuePercent: Float?): String = valuePercent?.takeIf { it.isFinite() && it in 0f..100f }
        ?.let { "Sleep ${it.roundToInt()}%" } ?: "Sleep --"

    fun percentage(value: Float?, prefix: String): String = value
        ?.takeIf { it.isFinite() && it in 0f..200f }
        ?.let { "$prefix ${String.format(Locale.US, "%.1f", it)}%" }
        ?: "$prefix --"

    fun chargerRank(snapshot: WidgetBenchmarkSnapshot): String =
        snapshot.topChargerName?.takeIf { it.isNotBlank() }?.let { "#1 $it" } ?: "Siaga Benchmark"

    fun benchmarkStability(snapshot: WidgetBenchmarkSnapshot): String =
        snapshot.stabilityPercent?.takeIf { it in 0..100 }?.let { "$it% Stabilitas" } ?: "Uji 30d"

    fun benchmarkActionLabel(snapshot: WidgetBenchmarkSnapshot): String =
        if (snapshot.topChargerName.isNullOrBlank()) "Uji 30d" else "Uji Charger"
}

/** Fixed-capacity rolling window; the oldest sample is evicted on overflow. */
class WidgetSparklineBuffer(
    private val capacity: Int = WidgetTelemetrySnapshot.MAX_SPARKLINE_SAMPLES,
    initialValues: List<Float> = emptyList()
) {
    private val values = ArrayDeque<Float>(capacity.coerceAtLeast(1)).apply {
        initialValues.filter { it.isFinite() }.takeLast(capacity.coerceAtLeast(1)).forEach(::addLast)
    }

    init { require(capacity > 0) { "Sparkline capacity must be positive" } }

    fun append(value: Float): List<Float> {
        if (value.isFinite()) {
            if (values.size == capacity) values.removeFirst()
            values.addLast(value)
        }
        return snapshot()
    }

    fun snapshot(): List<Float> = values.toList()
}
