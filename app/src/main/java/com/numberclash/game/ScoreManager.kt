package com.numberclash.game

/** Tracks accumulated merge points for one player board. */
class ScoreManager {
    var totalScore: Int = 0
        private set

    fun applyMergePoints(points: Int) {
        if (points > 0) {
            totalScore += points
        }
    }

    fun addBonus(points: Int) {
        if (points > 0) totalScore += points
    }

    fun reset() {
        totalScore = 0
    }
}