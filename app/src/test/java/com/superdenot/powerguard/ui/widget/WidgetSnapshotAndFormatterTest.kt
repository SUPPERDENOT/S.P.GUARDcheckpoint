package com.superdenot.powerguard.ui.widget

import android.content.Context
import com.superdenot.powerguard.PowerGuardTestApplication
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import com.superdenot.powerguard.domain.model.LiveBatteryState
import com.superdenot.powerguard.ui.theme.BasicAppearanceMode
import com.superdenot.powerguard.ui.theme.ThemePackConfig
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = PowerGuardTestApplication::class, manifest = Config.NONE)
class WidgetSnapshotAndFormatterTest {
    @Test
    fun formatsElectricalAndBatteryMetricsWithoutInventingUnavailableValues() {
        assertEquals("+1850 mA", WidgetTelemetryFormatter.current(1850))
        assertEquals("-320 mA", WidgetTelemetryFormatter.current(-320))
        assertEquals("+7.4 W", WidgetTelemetryFormatter.power(7.4f))
        assertEquals("4.21 V", WidgetTelemetryFormatter.voltage(4210))
        assertEquals("34.2°C", WidgetTelemetryFormatter.temperature(34.2f))
        assertEquals("SOH 88.5%", WidgetTelemetryFormatter.soh(88.5f))
        assertEquals("Sleep 72%", WidgetTelemetryFormatter.sleep(72.4f))
        assertEquals("Sleep --", WidgetTelemetryFormatter.sleep(null))
        assertEquals("— mA", WidgetTelemetryFormatter.current(null))
        assertEquals("— V", WidgetTelemetryFormatter.voltage(null))
    }

    @Test
    fun preservesNegativeDischargingPowerAndDerivesPowerWhenRawValueIsZero() {
        val discharge = WidgetTelemetrySnapshot.from(
            LiveBatteryState(
                currentMa = -846,
                voltageMv = 2100,
                powerWatt = 0f,
                isCurrentAvailable = true,
                isVoltageAvailable = true,
                isPowerAvailable = false
            ),
            sohPercent = null
        )

        assertEquals(-1.7766f, discharge.powerWatt!!, 0.0001f)
        assertEquals("-1.8 W", WidgetTelemetryFormatter.power(discharge.powerWatt))

        val rawSigned = WidgetTelemetrySnapshot.from(
            LiveBatteryState(
                currentMa = -846,
                voltageMv = 2100,
                powerWatt = -1.8f,
                isCurrentAvailable = true,
                isVoltageAvailable = true,
                isPowerAvailable = true
            ),
            sohPercent = null
        )
        assertEquals(-1.8f, rawSigned.powerWatt!!, 0.0f)
    }

    @Test
    fun compactTelemetryLineFitsSingleLineWithSignedCurrentAndPower() {
        assertEquals(
            "-846mA · -1.8W · 37.0°C",
            WidgetTelemetryFormatter.compactTelemetryLine(-846, -1.8f, 37.0f)
        )
        assertEquals(
            "+1850mA · +7.4W · 34.2°C",
            WidgetTelemetryFormatter.compactTelemetryLine(1850, 7.4f, 34.2f)
        )
    }

    @Test
    fun unavailableSensorsRemainNullInsteadOfBecomingZero() {
        val snapshot = WidgetTelemetrySnapshot.from(
            LiveBatteryState(
                level = 0,
                currentMa = 0,
                voltageMv = 0,
                powerWatt = 0f,
                tempCelsius = 0f,
                isLevelAvailable = false,
                isCurrentAvailable = false,
                isVoltageAvailable = false,
                isPowerAvailable = false,
                isTemperatureAvailable = false
            ),
            sohPercent = null
        )
        assertNull(snapshot.batteryPercent)
        assertNull(snapshot.currentMa)
        assertNull(snapshot.voltageMv)
        assertNull(snapshot.powerWatt)
        assertNull(snapshot.temperatureCelsius)
        assertNull(snapshot.sohPercent)
    }

    @Test
    fun minimalPrecisionSkinSupportsAllRequestedGridSizes() {
        assertEquals(
            setOf(WidgetGridSize.TWO_BY_TWO, WidgetGridSize.FOUR_BY_ONE, WidgetGridSize.FOUR_BY_TWO),
            WidgetSkin.MINIMAL_PRECISION.supportedSizes
        )
    }

    @Test
    fun sparklineRingBufferIsBoundedAndIgnoresNonFiniteSamples() {
        val buffer = WidgetSparklineBuffer(capacity = 3, initialValues = listOf(1f, 2f))
        assertEquals(listOf(1f, 2f, 3f), buffer.append(3f))
        assertEquals(listOf(2f, 3f, 4f), buffer.append(4f))
        assertEquals(listOf(2f, 3f, 4f), buffer.append(Float.NaN))
        assertEquals(listOf(2f, 3f, 4f), buffer.snapshot())
    }

    @Test
    fun snapshotStorePersistsIndependentEventUpdatesAndKeepsRingBufferBounded() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences(WidgetSnapshotStore.PREFERENCES_NAME, Context.MODE_PRIVATE)
            .edit().clear().commit()
        val store = WidgetSnapshotStore(context)

        repeat(WidgetTelemetrySnapshot.MAX_SPARKLINE_SAMPLES + 5) { index ->
            store.updateTelemetry(WidgetTelemetrySnapshot(currentMa = index))
        }
        store.updateBenchmark(WidgetBenchmarkSnapshot("Charger A", 12.5, stabilityPercent = 94))
        store.updateStandbyAudit(67.0)
        val palette = WidgetPalette.fromTheme(
            ThemePackConfig.Basic(appearanceMode = BasicAppearanceMode.LIGHT),
            systemDark = true
        )
        store.updateTheme(palette)

        val snapshot = store.readSnapshot()
        assertEquals(WidgetTelemetrySnapshot.MAX_SPARKLINE_SAMPLES, snapshot.telemetry.currentSparklineMa.size)
        assertEquals(5f, snapshot.telemetry.currentSparklineMa.first())
        assertEquals(28f, snapshot.telemetry.currentSparklineMa.last())
        assertEquals(28, snapshot.telemetry.currentMa)
        assertEquals("Charger A", snapshot.benchmark.topChargerName)
        assertEquals(12.5, snapshot.benchmark.topSustainedPowerW!!, 0.0)
        assertEquals(94, snapshot.benchmark.stabilityPercent)
        assertEquals("94% Stabilitas", WidgetTelemetryFormatter.benchmarkStability(snapshot.benchmark))
        assertEquals(67f, snapshot.telemetry.sleepPercent!!, 0.0f)
        assertEquals(palette, snapshot.palette)
    }

    @Test
    fun canvasPrimitivesAndLruCacheStayBelowBinderBudget() {
        WidgetCanvasRenderer.clearCache()
        val palette = WidgetPalette.fallback()
        val arc = WidgetCanvasRenderer.renderSohArc(88f, 480, palette)
        val sparkline = WidgetCanvasRenderer.renderCurrentSparkline(listOf(1f, 4f, 2f), 480, 180, palette)
        val segments = WidgetCanvasRenderer.renderSegmentedProgress(72f, 480, 24, palette)

        assertTrue(arc.byteCount < 1024 * 1024)
        assertTrue(sparkline.byteCount < 1024 * 1024)
        assertTrue(segments.byteCount < 1024 * 1024)
        assertTrue(WidgetCanvasRenderer.cacheSizeBytes() <= WidgetCanvasRenderer.MAX_CACHE_BYTES)
    }

    @Test
    fun combinedBentoRemoteViewsBitmapPayloadStaysBelowBinderBudget() {
        WidgetCanvasRenderer.clearCache()
        val palette = WidgetPalette.fallback()
        val bitmaps = listOf(
            WidgetCanvasRenderer.renderWidgetSurface(palette, aspectRatio = 280f / 164f),
            WidgetCanvasRenderer.renderTileSurface(palette, wide = true),
            WidgetCanvasRenderer.renderTileSurface(palette, wide = true),
            WidgetCanvasRenderer.renderTileSurface(palette, wide = false),
            WidgetCanvasRenderer.renderTileSurface(palette, wide = false),
            WidgetCanvasRenderer.renderPillBackground(palette, aspectRatio = 120f / 48f),
            WidgetCanvasRenderer.renderPillBackground(palette, aspectRatio = 120f / 48f),
            WidgetCanvasRenderer.renderSegmentedProgress(96f, 220, 20, palette)
        )
        assertTrue(bitmaps.sumOf { it.byteCount } < 1024 * 1024)
        assertTrue(WidgetCanvasRenderer.cacheSizeBytes() <= WidgetCanvasRenderer.MAX_CACHE_BYTES)
    }

    @Test
    fun benchmarkFallbackUsesStandbyLabelAndThirtyDayAction() {
        val empty = WidgetBenchmarkSnapshot()
        assertEquals("Siaga Benchmark", WidgetTelemetryFormatter.chargerRank(empty))
        assertEquals("Uji 30d", WidgetTelemetryFormatter.benchmarkActionLabel(empty))
        assertNull(empty.topChargerName)
        assertEquals("#1 Profile 1", WidgetTelemetryFormatter.chargerRank(WidgetBenchmarkSnapshot("Profile 1")))
    }
}
