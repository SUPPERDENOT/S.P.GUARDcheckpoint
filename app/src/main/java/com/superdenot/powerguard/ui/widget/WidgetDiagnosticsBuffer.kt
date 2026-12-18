package com.superdenot.powerguard.ui.widget

import android.os.Process
import android.os.SystemClock
import android.util.Log
import java.util.ArrayDeque

/** Process-local bounded diagnostics. Raw log messages and arbitrary payloads are never retained. */
internal object WidgetDiagnosticsBuffer {
    const val ACTION_CAPACITY = 128
    const val TELEMETRY_CAPACITY = 32
    internal data class Snapshot(val text: String, val lineCount: Int, val pid: Int, val emissionCount: Long, val staleSkipCount: Long)
    private data class Entry(val elapsedRealtime: Long, val text: String)
    private val lock = Any()
    private val actionEntries = ArrayDeque<Entry>(ACTION_CAPACITY - 1)
    private var processStartedEntry: Entry? = null
    private val telemetryEntries = ArrayDeque<Entry>(TELEMETRY_CAPACITY)
    private var processPid = Process.myPid()
    private var emissionCount = 0L
    private var staleSkipCount = 0L
    private val telemetryEvents = setOf("observer_flow_emitted", "observer_battery_broadcast_received", "observer_stale_fallback")
    private val safeFieldNames = setOf(
        "pid", "provider", "appWidgetId", "source", "result", "exceptionType", "forceImmediate", "isCharging",
        "progressStarted", "fallback", "bluetoothConnectPermission", "batteryLevelAvailable", "resultCount",
        "totalDevices", "batteryLevelUnavailable", "profileCount", "serviceRunning", "sampleAgeMs",
        "stalePredicate", "dispatchSource", "snapshotUpdatedAt", "elapsedRealtime", "hasWidgetAction"
    )
    private val numericFields = setOf(
        "pid", "appWidgetId", "resultCount", "totalDevices", "batteryLevelAvailable", "batteryLevelUnavailable",
        "profileCount", "sampleAgeMs", "snapshotUpdatedAt", "elapsedRealtime"
    )
    private val booleanFields = setOf(
        "forceImmediate", "isCharging", "progressStarted", "fallback", "bluetoothConnectPermission",
        "serviceRunning", "stalePredicate", "hasWidgetAction"
    )
    init { recordActionAt("process_started", SystemClock.elapsedRealtime(), mapOf("pid" to processPid.toString())) }

    fun recordAction(event: String, vararg fields: Pair<String, Any?>) {
        if (!isActionEvent(event)) return
        recordActionAt(event, SystemClock.elapsedRealtime(), sanitizeFields(fields.toMap()))
    }
    fun recordTelemetry(
        event: String, serviceRunning: Boolean, sampleAgeMs: Long, stalePredicate: Boolean,
        dispatchSource: String, snapshotUpdatedAt: Long? = null, staleSkip: Boolean = false
    ) {
        if (event !in telemetryEvents) return
        val fields = linkedMapOf(
            "serviceRunning" to serviceRunning.toString(),
            "sampleAgeMs" to sampleAgeMs.coerceAtLeast(0L).toString(),
            "stalePredicate" to stalePredicate.toString(),
            "dispatchSource" to (safeToken(dispatchSource) ?: "unknown")
        )
        snapshotUpdatedAt?.let { fields["snapshotUpdatedAt"] = it.coerceAtLeast(0L).toString() }
        val now = SystemClock.elapsedRealtime()
        synchronized(lock) {
            if (event == "observer_flow_emitted") emissionCount++
            if (staleSkip) staleSkipCount++
            appendBounded(telemetryEntries, Entry(now, formatEntry(now, event, fields)), TELEMETRY_CAPACITY)
        }
    }
    /** Copies only allowlisted event names and scalar fields from a structured Log message. */
    fun recordLogMessage(message: String) {
        val event = Regex("""(?:^|\s)event=([A-Za-z0-9_]+)""").find(message)?.groupValues?.getOrNull(1) ?: return
        if (event !in telemetryEvents && !isActionEvent(event)) return
        val fields = linkedMapOf<String, String>()
        Regex("""([A-Za-z][A-Za-z0-9_]*)=([^\s]+)""").findAll(message).forEach { match ->
            val key = match.groupValues[1]
            if (key in safeFieldNames && key != "elapsedRealtime") sanitizeField(key, match.groupValues[2])?.let { fields[key] = it }
        }
        val elapsed = Regex("""(?:^|\s)elapsedRealtime=(\d+)""").find(message)?.groupValues?.getOrNull(1)?.toLongOrNull()
            ?: SystemClock.elapsedRealtime()
        synchronized(lock) {
            val entry = Entry(elapsed, formatEntry(elapsed, event, fields))
            if (event in telemetryEvents) {
                if (event == "observer_flow_emitted") emissionCount++
                appendBounded(telemetryEntries, entry, TELEMETRY_CAPACITY)
            } else if (event == "process_started") processStartedEntry = entry
            else appendBounded(actionEntries, entry, ACTION_CAPACITY - 1)
        }
    }
    fun snapshot(cl: String, sha: String, branch: String): Snapshot = synchronized(lock) {
        val entries = (listOfNotNull(processStartedEntry) + actionEntries.toList() + telemetryEntries.toList()).sortedBy { it.elapsedRealtime }
        val lines = buildList {
            add("SUPERD POWER GUARD — IN-APP DIAGNOSTICS")
            add("CL=${safeHeader(cl)} SHA=${safeHeader(sha)} branch=${safeHeader(branch)} pid=$processPid")
            add("process-local=true; log resets when Android terminates the app process")
            add("action=${actionEntries.size + if (processStartedEntry != null) 1 else 0}/$ACTION_CAPACITY telemetry=${telemetryEntries.size}/$TELEMETRY_CAPACITY emissions=$emissionCount staleSkips=$staleSkipCount")
            entries.forEach { add(it.text) }
        }
        Snapshot(lines.joinToString("\n"), lines.size, processPid, emissionCount, staleSkipCount)
    }
    internal fun resetForTests(pid: Int = 4242, nowElapsedRealtime: Long = 1L) {
        synchronized(lock) {
            actionEntries.clear(); telemetryEntries.clear()
            processPid = pid; emissionCount = 0L; staleSkipCount = 0L
            processStartedEntry = Entry(nowElapsedRealtime, formatEntry(nowElapsedRealtime, "process_started", mapOf("pid" to pid.toString())))
        }
    }
    private fun isActionEvent(event: String): Boolean =
        event == "process_started" || event == "unknown_provider" || event == "widget_not_pinned" ||
            event.startsWith("widget_config_") || event.startsWith("dispatch_") ||
            event.startsWith("update_widget") || event.startsWith("update_app_widget") ||
            event.startsWith("options_changed") || event.startsWith("manual_tap") ||
            event.startsWith("manual_widget") || event.startsWith("manual_refresh") ||
            event.startsWith("power_receiver") || event.startsWith("observer_receiver") ||
            event.startsWith("bluetooth_") || event.startsWith("main_activity_")
    private fun sanitizeFields(fields: Map<String, Any?>): Map<String, String> = fields.mapNotNull { (key, value) ->
        if (key !in safeFieldNames || value == null) null else sanitizeField(key, value.toString())?.let { key to it }
    }.toMap()
    private fun sanitizeField(key: String, value: String): String? {
        if (key !in safeFieldNames) return null
        if (key in numericFields) return value.toLongOrNull()?.takeIf { it >= 0L }?.toString()
        if (key in booleanFields) return value.takeIf { it == "true" || it == "false" }
        return when (key) {
            "provider", "exceptionType", "source", "dispatchSource", "result" -> safeToken(value)
            else -> null
        }
    }
    private fun safeToken(value: String): String? = value.takeIf { it.length in 1..64 && it.matches(Regex("""[A-Za-z0-9_.-]+""")) }
    private fun recordActionAt(event: String, elapsedRealtime: Long, fields: Map<String, String>) {
        synchronized(lock) {
            val entry = Entry(elapsedRealtime, formatEntry(elapsedRealtime, event, fields))
            if (event == "process_started") processStartedEntry = entry
            else appendBounded(actionEntries, entry, ACTION_CAPACITY - 1)
        }
    }
    private fun formatEntry(elapsedRealtime: Long, event: String, fields: Map<String, String>): String = buildString {
        append("t=").append(elapsedRealtime).append(" event=").append(event)
        fields.forEach { (key, value) -> append(' ').append(key).append('=').append(value) }
    }
    private fun appendBounded(queue: ArrayDeque<Entry>, entry: Entry, capacity: Int) {
        while (queue.size >= capacity) queue.removeFirst()
        queue.addLast(entry)
    }
    private fun safeHeader(value: String): String = value.take(96).replace(Regex("""[^A-Za-z0-9._/-]"""), "_").ifBlank { "unknown" }
}
internal fun widgetDiagnosticInfo(tag: String, message: String) {
    WidgetDiagnosticsBuffer.recordLogMessage(message); Log.i(tag, message)
}
internal fun widgetDiagnosticWarn(tag: String, message: String, throwable: Throwable? = null) {
    WidgetDiagnosticsBuffer.recordLogMessage(message)
    if (throwable == null) Log.w(tag, message) else Log.w(tag, message, throwable)
}
