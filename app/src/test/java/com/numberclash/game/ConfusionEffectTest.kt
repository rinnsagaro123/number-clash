package com.numberclash.game

import org.junit.Assert.assertTrue
import org.junit.Test

class ConfusionEffectTest {

    @Test
    fun confuseReversesOpponentMoveDirection() {
        val baseline = CompetitiveMatch(seed = 100)
        baseline.startMatch()
        val baselineMove = baseline.movePlayerTwo(Direction.RIGHT)
        assertTrue(baselineMove?.moved == true)
        val baselineGrid = baseline.session.playerTwoBoard.snapshot()

        val confused = CompetitiveMatch(seed = 100)
        confused.startMatch()
        confused.abilities.applyCard(
            user = PlayerSlot.One,
            card = CardType.CONFUSION,
            userBoard = confused.session.playerOneBoard,
            opponentBoard = confused.session.playerTwoBoard,
        )
        assertTrue(confused.abilities.isConfused(PlayerSlot.Two))

        val reversedMove = confused.movePlayerTwo(Direction.LEFT)
        assertTrue(reversedMove?.moved == true)
        val confusedGrid = confused.session.playerTwoBoard.snapshot()

        assertTrue(gridsEqual(baselineGrid, confusedGrid))
    }

    private fun gridsEqual(a: Array<IntArray>, b: Array<IntArray>): Boolean {
        for (row in a.indices) {
            if (!a[row].contentEquals(b[row])) return false
        }
        return true
    }
}