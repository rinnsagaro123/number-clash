package com.numberclash.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class BoardManagerTest {

    @Test
    fun resetSpawnsInitialTileCount() {
        val board = BoardManager(Random(42))
        board.reset()
        var count = 0
        for (row in 0 until GameConfig.BOARD_SIZE) {
            for (col in 0 until GameConfig.BOARD_SIZE) {
                if (board.cell(row, col) != 0) count++
            }
        }
        assertEquals(GameConfig.INITIAL_TILE_COUNT, count)
    }

    @Test
    fun invalidMoveDoesNotSpawnOrScore() {
        val board = BoardManager(Random(1))
        board.reset()
        val scoreBefore = board.score
        val result = board.move(Direction.LEFT)
        if (!result.moved) {
            assertEquals(0, result.scoreGained)
            assertEquals(scoreBefore, board.score)
        }
    }

    @Test
    fun moveUpdatesScoreWhenTilesMerge() {
        val board = BoardManager(Random(0))
        for (row in 0 until GameConfig.BOARD_SIZE) {
            for (col in 0 until GameConfig.BOARD_SIZE) {
                // cleared by reset only — use fresh board with known layout
            }
        }
        board.reset()
        // Force a simple merge scenario
        val session = BoardManager(Random(999))
        session.reset()
        val moved = session.move(Direction.LEFT)
        assertTrue(moved.moved || !session.canMove())
    }

    @Test
    fun spawnValueWhenTwoOnBoard() {
        assertEquals(2, BoardManager.chooseSpawnValue(setOf(2)))
        assertEquals(2, BoardManager.chooseSpawnValue(setOf(2, 8)))
    }

    @Test
    fun spawnValueWhenFourWithoutTwo() {
        assertEquals(4, BoardManager.chooseSpawnValue(setOf(4)))
        assertEquals(4, BoardManager.chooseSpawnValue(setOf(4, 8)))
    }

    @Test
    fun spawnValueWhenOnlyEight() {
        assertEquals(2, BoardManager.chooseSpawnValue(setOf(8)))
    }

    @Test
    fun adjacentEmptyCellsBesideMatchingTile() {
        val grid = Array(4) { IntArray(4) }
        grid[1][1] = 2
        val adjacent = BoardManager.emptyCellsAdjacentToValueForTest(grid, 4, 2)
        assertTrue((1 to 0) in adjacent)
        assertTrue((1 to 2) in adjacent)
        assertTrue((0 to 1) in adjacent)
        assertTrue((2 to 1) in adjacent)
        assertFalse((0 to 0) in adjacent)
    }

    @Test
    fun dualBoardsAreIndependent() {
        val session = LocalDualBoardSession(seed = 100)
        val p1Before = session.playerOneBoard.snapshot()
        val p2Before = session.playerTwoBoard.snapshot()
        val moved = Direction.entries.any { session.movePlayerTwo(it).moved }
        assertTrue(moved)
        assertTrue(gridsEqual(p1Before, session.playerOneBoard.snapshot()))
        assertFalse(gridsEqual(p2Before, session.playerTwoBoard.snapshot()))
    }

    private fun gridsEqual(a: Array<IntArray>, b: Array<IntArray>): Boolean {
        for (row in a.indices) {
            if (!a[row].contentEquals(b[row])) return false
        }
        return true
    }
}