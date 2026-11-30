package com.superdenot.powerguard.domain.benchmark

enum class ChargerBenchmarkPhase { IDLE, RUNNING, ABORTED, COMPLETED }
enum class ChargerBenchmarkAbortReason { CHARGER_DISCONNECTED, APP_LEFT, USER_CANCELLED }

data class ChargerBenchmarkLifecycleState(
    val phase: ChargerBenchmarkPhase = ChargerBenchmarkPhase.IDLE,
    val startedAtElapsedMs: Long? = null,
    val completedAtElapsedMs: Long? = null,
    val abortReason: ChargerBenchmarkAbortReason? = null,
    val result: ChargerBenchmarkResult? = null,
    val isSaved: Boolean = false
)

object ChargerBenchmarkLifecycle {
    fun shouldAutoStart(previousCharging: Boolean, currentCharging: Boolean): Boolean =
        !previousCharging && currentCharging

    fun start(state: ChargerBenchmarkLifecycleState, nowElapsedMs: Long): ChargerBenchmarkLifecycleState =
        if (state.phase == ChargerBenchmarkPhase.IDLE || state.phase == ChargerBenchmarkPhase.ABORTED) {
            ChargerBenchmarkLifecycleState(
                phase = ChargerBenchmarkPhase.RUNNING,
                startedAtElapsedMs = nowElapsedMs
            )
        } else state

    fun observeCharging(state: ChargerBenchmarkLifecycleState, isCharging: Boolean): ChargerBenchmarkLifecycleState =
        when {
            state.phase == ChargerBenchmarkPhase.RUNNING && !isCharging ->
                state.copy(phase = ChargerBenchmarkPhase.ABORTED, abortReason = ChargerBenchmarkAbortReason.CHARGER_DISCONNECTED)
            else -> state
        }

    fun appStopped(state: ChargerBenchmarkLifecycleState): ChargerBenchmarkLifecycleState =
        if (state.phase == ChargerBenchmarkPhase.RUNNING) {
            state.copy(phase = ChargerBenchmarkPhase.ABORTED, abortReason = ChargerBenchmarkAbortReason.APP_LEFT)
        } else state

    fun complete(
        state: ChargerBenchmarkLifecycleState,
        nowElapsedMs: Long,
        result: ChargerBenchmarkResult
    ): ChargerBenchmarkLifecycleState =
        if (state.phase == ChargerBenchmarkPhase.RUNNING) {
            state.copy(
                phase = ChargerBenchmarkPhase.COMPLETED,
                completedAtElapsedMs = nowElapsedMs,
                result = result,
                abortReason = null
            )
        } else state

    fun retry(): ChargerBenchmarkLifecycleState = ChargerBenchmarkLifecycleState()
    fun markSaved(state: ChargerBenchmarkLifecycleState): ChargerBenchmarkLifecycleState =
        if (state.phase == ChargerBenchmarkPhase.COMPLETED) state.copy(isSaved = true) else state
}
