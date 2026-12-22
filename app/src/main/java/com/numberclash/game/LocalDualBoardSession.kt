package com.numberclash.game

import kotlin.random.Random

/**
 * Phase 1 harness: two independent [BoardManager] instances for local testing.
 * Wired into [CompetitiveMatch] for timed PvP; milestones and networking come later.
 */
class LocalDualBoardSession(
    seed: Long? = null,
) {
    private val random = seed?.let { Random(it) } ?: Random.Default

    val playerOneBoard = BoardManager(random)
    val playerTwoBoard = BoardManager(Random(random.nextLong()))

    init {
        reset()
    }

    fun reset() {
        playerOneBoard.reset()
        playerTwoBoard.reset()
    }

    fun movePlayerOne(direction: Direction): MoveResult =
        playerOneBoard.move(direction)

    fun movePlayerTwo(direction: Direction): MoveResult =
        playerTwoBoard.move(direction)
}