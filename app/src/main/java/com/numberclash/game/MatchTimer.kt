package com.numberclash.game

/**
 * Counts down match time in whole seconds. Pausing for card selection (Phase 3) will hook here.
 */
class MatchTimer(
    private val totalSeconds: Int = GameConfig.MATCH_DURATION_SECONDS,
) {
    var remainingSeconds: Int = totalSeconds
        private set

    val isExpired: Boolean
        get() = remainingSeconds <= 0

    fun reset() {
        remainingSeconds = totalSeconds
    }

    /** Advances one second while the match is running. Returns true if time just hit zero. */
    fun tick(): Boolean {
        if (remainingSeconds <= 0) return false
        remainingSeconds--
        return remainingSeconds <= 0
    }
}