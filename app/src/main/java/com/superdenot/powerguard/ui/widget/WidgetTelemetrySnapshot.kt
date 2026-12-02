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
    val currentSparklineMa: List<Float> = emptyList()
) {
    companion object {
        const val MAX_SPARKLINE_SAMPLES = 24

        fun from(state: LiveBatteryState, sohPercent: Float?): WidgetTelemetrySnapshot =
            WidgetTelemetrySnapshot(
                batteryPercent = state.level.takeIf { state.isLevelAvailable && it in 0..100 },
                currentMa = state.currentMa.takeIf { state.isCurrentAvailable },
                voltageMv = state.voltageMv.takeIf { state.isVoltageAvailable },
                powerWatt = state.powerWatt.takeIf { state.isPowerAvailable && it.isFinite() && it >= 0f },
                temperatureCelsius = state.tempCelsius.takeIf { state.isTemperatureAvailable && it.isFinite() },
                sohPercent = sohPercent?.takeIf { it.isFinite() && it in 0f..200f }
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
    fun power(valueWatt: Float?): String = valueWatt?.takeIf { it.isFinite() && it >= 0f }
        ?.let { String.format(Locale.US, "%.1f W", it) } ?: "— W"
    fun voltage(valueMv: Int?): String = valueMv?.takeIf { it > 0 }
        ?.let { String.format(Locale.US, "%.2f V", it / 1000f) } ?: "— V"
    fun temperature(valueCelsius: Float?): String = valueCelsius?.takeIf { it.isFinite() }
        ?.let { String.format(Locale.US, "%.1f°C", it) } ?: "—°C"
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
