package com.superdenot.powerguard.ui.widget

import com.superdenot.powerguard.PowerGuardTestApplication
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = PowerGuardTestApplication::class, manifest = Config.NONE)
class WidgetDiagnosticsBufferTest {
    @Test fun actionBufferIsBoundedAndChronologicalAfterWrap() {
        WidgetDiagnosticsBuffer.resetForTests()
        repeat(148) { WidgetDiagnosticsBuffer.recordAction("widget_config_store_save_started", "appWidgetId" to it) }
        val lines = WidgetDiagnosticsBuffer.snapshot("CL", "sha", "branch").text.lines().filter { it.contains("event=widget_config_store_save_started") }
        assertEquals(127, lines.size); assertTrue(lines.first().contains("appWidgetId=21")); assertTrue(lines.last().contains("appWidgetId=147"))
    }
    @Test fun telemetryBufferIsBoundedAndChronologicalAfterWrap() {
        WidgetDiagnosticsBuffer.resetForTests()
        repeat(40) { WidgetDiagnosticsBuffer.recordTelemetry("observer_flow_emitted", true, it.toLong(), false, "service_live_state_flow") }
        val lines = WidgetDiagnosticsBuffer.snapshot("CL", "sha", "branch").text.lines().filter { it.contains("event=observer_flow_emitted") }
        assertEquals(32, lines.size); assertTrue(lines.first().contains("sampleAgeMs=8")); assertTrue(lines.last().contains("sampleAgeMs=39"))
        WidgetDiagnosticsBuffer.recordTelemetry("observer_stale_fallback", true, 20L, true, "service_live_state_flow", staleSkip = true)
        assertEquals(1L, WidgetDiagnosticsBuffer.snapshot("CL", "sha", "branch").staleSkipCount)
    }
    @Test fun telemetryFloodDoesNotEvictConfigSaveAction() {
        WidgetDiagnosticsBuffer.resetForTests()
        WidgetDiagnosticsBuffer.recordAction("widget_config_store_save_started", "appWidgetId" to 77)
        repeat(200) { WidgetDiagnosticsBuffer.recordTelemetry("observer_flow_emitted", true, 2500L, false, "service_live_state_flow") }
        val snapshot = WidgetDiagnosticsBuffer.snapshot("CL", "sha", "branch")
        assertTrue(snapshot.text.contains("event=widget_config_store_save_started appWidgetId=77")); assertEquals(200L, snapshot.emissionCount)
    }
    @Test fun concurrentWritesAndSnapshotsRemainBoundedAndConsistent() {
        WidgetDiagnosticsBuffer.resetForTests()
        val workers = 8; val writes = 150
        val start = CountDownLatch(1); val done = CountDownLatch(workers); val pool = Executors.newFixedThreadPool(workers)
        repeat(workers) { worker ->
            pool.execute {
                start.await()
                repeat(writes) { index ->
                    WidgetDiagnosticsBuffer.recordAction("manual_tap_received", "appWidgetId" to (worker * writes + index))
                    WidgetDiagnosticsBuffer.recordTelemetry("observer_flow_emitted", true, index.toLong(), false, "service_live_state_flow")
                    WidgetDiagnosticsBuffer.snapshot("CL", "sha", "branch")
                }
                done.countDown()
            }
        }
        start.countDown(); assertTrue(done.await(10, TimeUnit.SECONDS)); pool.shutdownNow()
        val snapshot = WidgetDiagnosticsBuffer.snapshot("CL", "sha", "branch")
        assertTrue(snapshot.text.contains("event=process_started"))
        assertTrue(snapshot.text.lines().count { it.contains("event=manual_tap_received") } <= 128)
        assertTrue(snapshot.text.lines().count { it.contains("event=observer_flow_emitted") } <= 32)
        assertEquals(1200L, snapshot.emissionCount)
    }
    @Test fun snapshotContainsProcessStartPidAndProcessLocalNotice() {
        WidgetDiagnosticsBuffer.resetForTests(9876, 42L)
        val snapshot = WidgetDiagnosticsBuffer.snapshot("CL2033", "d1d938c", "pr24")
        assertTrue(snapshot.text.contains("CL=CL2033")); assertTrue(snapshot.text.contains("SHA=d1d938c"))
        assertTrue(snapshot.text.contains("branch=pr24")); assertTrue(snapshot.text.contains("pid=9876"))
        assertTrue(snapshot.text.contains("event=process_started")); assertTrue(snapshot.text.contains("process-local=true"))
        assertEquals(5, snapshot.lineCount)
    }

    @Test fun providerEarlyReturnEventsAreCaptured() {
        WidgetDiagnosticsBuffer.resetForTests()
        WidgetDiagnosticsBuffer.recordLogMessage("elapsedRealtime=50 event=unknown_provider appWidgetId=41")
        WidgetDiagnosticsBuffer.recordLogMessage("elapsedRealtime=51 event=widget_not_pinned appWidgetId=42")
        val text = WidgetDiagnosticsBuffer.snapshot("CL", "sha", "branch").text
        assertTrue(text.contains("event=unknown_provider appWidgetId=41"))
        assertTrue(text.contains("event=widget_not_pinned appWidgetId=42"))
    }
    @Test fun parserNeverCopiesBluetoothIdentityOrRawExceptionMessage() {
        WidgetDiagnosticsBuffer.resetForTests()
        WidgetDiagnosticsBuffer.recordLogMessage("elapsedRealtime=50 event=bluetooth_reader_completed resultCount=2 totalDevices=2 name=PrivateTws address=AA:BB:CC:DD:EE:FF exceptionMessage=secret_failure")
        val text = WidgetDiagnosticsBuffer.snapshot("CL", "sha", "branch").text
        assertTrue(text.contains("event=bluetooth_reader_completed")); assertTrue(text.contains("resultCount=2"))
        assertFalse(text.contains("PrivateTws")); assertFalse(text.contains("AA:BB:CC:DD:EE:FF"))
        assertFalse(text.contains("secret_failure")); assertFalse(text.contains("exceptionMessage"))
    }
}
