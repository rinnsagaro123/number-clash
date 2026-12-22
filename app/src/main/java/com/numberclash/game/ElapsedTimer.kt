package com.numberclash.game

/** Counts up session time; pauses during card selection. Never expires. */
class ElapsedTimer {
    var elapsedSeconds: Int = 0
        private set

    var isPaused: Boolean = false
        private set

    fun reset() {
        elapsedSeconds = 0
        isPaused = false
    }

    fun pause() {
        isPaused = true
    }

    fun resume() {
        isPaused = false
    }

    /** @return new elapsed total after tick, or null if paused. */
    fun tick(): Int? {
        if (isPaused) return null
        elapsedSeconds++
        return elapsedSeconds
    }
}