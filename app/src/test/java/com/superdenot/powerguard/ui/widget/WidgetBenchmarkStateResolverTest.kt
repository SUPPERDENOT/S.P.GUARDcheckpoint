package com.superdenot.powerguard.ui.widget

import org.junit.Assert.assertEquals
import org.junit.Test

class WidgetBenchmarkStateResolverTest {
    @Test
    fun bentoShowsStandbyWhenDischargingOrIdle() {
        val result = WidgetBenchmarkStateResolver.resolve(
            isCharging = false,
            currentMa = 800,
            benchmark = WidgetBenchmarkSnapshot("Profile A", 12.0, 92)
        )
        assertEquals("Siaga Benchmark", result.title)
        assertEquals("Uji 30d", result.detail)
    }

    @Test
    fun bentoShowsActiveChargerAndActualStabilityWhileCharging() {
        val result = WidgetBenchmarkStateResolver.resolve(
            isCharging = true,
            currentMa = 640,
            benchmark = WidgetBenchmarkSnapshot("Profile A", 12.0, 92)
        )
        assertEquals("#1 Profile A", result.title)
        assertEquals("92% Stabilitas", result.detail)
    }

    @Test
    fun bentoDoesNotLabelStabilityAsEfficiency() {
        val result = WidgetBenchmarkStateResolver.resolve(
            isCharging = true,
            currentMa = 640,
            benchmark = WidgetBenchmarkSnapshot("Profile A", 12.0, null)
        )
        assertEquals("Stabilitas —", result.detail)
    }
}
