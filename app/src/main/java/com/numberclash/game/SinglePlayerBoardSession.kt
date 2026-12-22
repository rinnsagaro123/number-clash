package com.numberclash.game

import kotlin.random.Random

/** One board for Bluetooth client (player 2) using the same seed derivation as [LocalDualBoardSession]. */
class SinglePlayerBoardSession(
    matchSeed: Long,
) {
    private val root = Random(matchSeed)
    private val boardRandom = Random(root.nextLong())

    val board = BoardManager(boardRandom)

    init {
        reset()
    }

    fun reset() {
        board.reset()
    }
}