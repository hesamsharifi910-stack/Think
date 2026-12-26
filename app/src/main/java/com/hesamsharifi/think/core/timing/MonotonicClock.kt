package com.hesamsharifi.think.core.timing

import android.os.SystemClock
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/**
 * Injectable monotonic clock so timing calculations never drift and remain deterministic in tests.
 */
fun interface MonotonicClock {
    fun elapsedRealtimeMs(): Long

    companion object {
        val System: MonotonicClock = MonotonicClock { SystemClock.elapsedRealtime() }
    }
}

/**
 * Utility producing monotonic remaining-time ticks from a fixed start time.
 */
object MonotonicTimer {
    fun remainingFlow(
        durationMs: Long,
        clock: MonotonicClock = MonotonicClock.System,
        tickIntervalMs: Long = 50L
    ): Flow<Long> = flow {
        val start = clock.elapsedRealtimeMs()
        while (true) {
            val elapsed = (clock.elapsedRealtimeMs() - start).coerceAtLeast(0L)
            val remaining = (durationMs - elapsed).coerceAtLeast(0L)
            emit(remaining)
            if (remaining <= 0L) break
            delay(minOf(tickIntervalMs, remaining))
        }
    }

    fun remainingFromPaused(
        initialRemainingMs: Long,
        resumeTimestampMs: Long,
        nowMs: Long
    ): Long {
        val elapsed = (nowMs - resumeTimestampMs).coerceAtLeast(0L)
        return (initialRemainingMs - elapsed).coerceAtLeast(0L)
    }

    fun countdownFlow(stepDurationMs: Long = 750L): Flow<Int> = flow {
        for (value in 3 downTo 1) {
            emit(value)
            delay(stepDurationMs)
        }
        emit(0)
    }
}
