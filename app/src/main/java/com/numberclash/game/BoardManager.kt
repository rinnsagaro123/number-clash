package com.numberclash.game

import kotlin.random.Random

/**
 * Manages a single player's 4×4 grid: spawning, movement, merging, and local score.
 */
class BoardManager(
    private val random: Random = Random.Default,
) {
    private val size = GameConfig.BOARD_SIZE
    private val cells = Array(size) { IntArray(size) }
    val scoreManager = ScoreManager()

    val score: Int get() = scoreManager.totalScore

    fun cell(row: Int, col: Int): Int = cells[row][col]

    fun snapshot(): Array<IntArray> = cells.map { it.clone() }.toTypedArray()

    fun highestTile(): Int {
        var max = 0
        for (row in cells) {
            for (value in row) {
                if (value > max) max = value
            }
        }
        return max
    }

    fun reset() {
        for (row in cells) {
            row.fill(0)
        }
        scoreManager.reset()
        repeat(GameConfig.INITIAL_TILE_COUNT) {
            spawnRandomTile()
        }
    }

    fun hasEmptyCell(): Boolean {
        for (row in cells) {
            for (value in row) {
                if (value == 0) return true
            }
        }
        return false
    }

    fun canMove(): Boolean {
        if (hasEmptyCell()) return true
        for (row in 0 until size) {
            for (col in 0 until size) {
                val value = cells[row][col]
                if (col + 1 < size && cells[row][col + 1] == value) return true
                if (row + 1 < size && cells[row + 1][col] == value) return true
            }
        }
        return false
    }

    fun move(direction: Direction): MoveResult {
        val before = snapshot()
        var totalScoreGain = 0
        val producedValues = mutableListOf<Int>()

        when (direction) {
            Direction.LEFT -> {
                for (row in 0 until size) {
                    val line = cells[row].copyOf()
                    val result = TileEngine.slideAndMergeLeft(line)
                    cells[row] = result.line
                    totalScoreGain += result.scoreGained
                    producedValues.addAll(result.producedValues)
                }
            }
            Direction.RIGHT -> {
                for (row in 0 until size) {
                    val line = cells[row].reversedArray()
                    val result = TileEngine.slideAndMergeLeft(line)
                    cells[row] = result.line.reversedArray()
                    totalScoreGain += result.scoreGained
                    producedValues.addAll(result.producedValues)
                }
            }
            Direction.UP -> {
                for (col in 0 until size) {
                    val line = IntArray(size) { row -> cells[row][col] }
                    val result = TileEngine.slideAndMergeLeft(line)
                    for (row in 0 until size) {
                        cells[row][col] = result.line[row]
                    }
                    totalScoreGain += result.scoreGained
                    producedValues.addAll(result.producedValues)
                }
            }
            Direction.DOWN -> {
                for (col in 0 until size) {
                    val line = IntArray(size) { row -> cells[size - 1 - row][col] }
                    val result = TileEngine.slideAndMergeLeft(line)
                    for (row in 0 until size) {
                        cells[size - 1 - row][col] = result.line[row]
                    }
                    totalScoreGain += result.scoreGained
                    producedValues.addAll(result.producedValues)
                }
            }
        }

        val moved = !boardsEqual(before, cells)
        if (moved) {
            scoreManager.applyMergePoints(totalScoreGain)
            spawnRandomTile()
        }

        val milestonesCreated = producedValues
            .filter { isMilestoneValue(it) }
            .distinct()
            .sorted()

        return MoveResult(
            moved = moved,
            scoreGained = if (moved) totalScoreGain else 0,
            highestTile = highestTile(),
            newMilestoneValues = milestonesCreated,
        )
    }

    fun spawnRandomTile(): Boolean {
        val empty = mutableListOf<Pair<Int, Int>>()
        for (row in 0 until size) {
            for (col in 0 until size) {
                if (cells[row][col] == 0) {
                    empty.add(row to col)
                }
            }
        }
        if (empty.isEmpty()) return false
        val (row, col) = empty[random.nextInt(empty.size)]
        cells[row][col] = if (random.nextDouble() < GameConfig.SPAWN_FOUR_PROBABILITY) 4 else 2
        return true
    }

    private fun boardsEqual(a: Array<IntArray>, b: Array<IntArray>): Boolean {
        for (row in a.indices) {
            if (!a[row].contentEquals(b[row])) return false
        }
        return true
    }

    companion object {
        val MILESTONE_VALUES = listOf(32, 64, 128, 256, 512, 1024, 2048, 4096)

        fun isMilestoneValue(value: Int): Boolean = value in MILESTONE_VALUES
    }
}