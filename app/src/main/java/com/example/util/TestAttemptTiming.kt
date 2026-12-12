package com.example.util

object TestAttemptTiming {
    fun calculateSeconds(
        stopwatchSeconds: Int,
        wallClockSeconds: Int,
        countdownSeconds: Int,
        durationSeconds: Int,
    ): Int {
        val safeDuration = durationSeconds.coerceAtLeast(0)
        val safeStopwatch = stopwatchSeconds.coerceAtLeast(0)
        val safeWallClock = wallClockSeconds.coerceAtLeast(0)
        val safeCountdown = countdownSeconds.coerceIn(0, safeDuration)
        return maxOf(safeStopwatch, safeWallClock, safeCountdown)
    }
}
