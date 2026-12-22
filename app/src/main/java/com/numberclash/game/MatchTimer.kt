package com.numberclash.game

/**
 * Counts down match time in whole seconds. Pauses during milestone card selection.
 */
class MatchTimer(
    private val totalSeconds: Int = GameConfig.MATCH_DURATION_SECONDS,
) {
    var remainingSeconds: Int = totalSeconds
        private set

    var isPaused: Boolean = false
        private set

    val isExpired: Boolean
        get() = remainingSeconds <= 0

    fun reset() {
        remainingSeconds = totalSeconds
        isPaused = false
    }

    fun pause() {
        isPaused = true
    }

    fun resume() {
        isPaused = false
    }

    fun tick(): Boolean {
        if (isPaused || remainingSeconds <= 0) return false
        remainingSeconds--
        return remainingSeconds <= 0
    }
}