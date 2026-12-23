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
                if (value > 0 && value > max) {
                    max = value
                }
            }
        }
        return max
    }

    fun addBonusScore(points: Int) {
        scoreManager.addBonus(points)
    }

    fun emptyCells(): List<Pair<Int, Int>> {
        val list = mutableListOf<Pair<Int, Int>>()
        for (row in 0 until size) {
            for (col in 0 until size) {
                if (cells[row][col] == 0) list += row to col
            }
        }
        return list
    }

    fun setBlocked(row: Int, col: Int) {
        cells[row][col] = GameConfig.CELL_BLOCKED
    }

    fun clearBlocked(row: Int, col: Int) {
        if (cells[row][col] == GameConfig.CELL_BLOCKED) {
            cells[row][col] = 0
        }
    }

    fun upgradeHighestTile() {
        var bestRow = -1
        var bestCol = -1
        var best = 0
        for (row in 0 until size) {
            for (col in 0 until size) {
                val value = cells[row][col]
                if (value > 0 && value > best) {
                    best = value
                    bestRow = row
                    bestCol = col
                }
            }
        }
        if (bestRow >= 0 && best < 4096) {
            cells[bestRow][bestCol] = best * 2
        }
    }

    fun shuffleTilesPreservingValues() {
        val values = mutableListOf<Int>()
        val positions = mutableListOf<Pair<Int, Int>>()
        for (row in 0 until size) {
            for (col in 0 until size) {
                val value = cells[row][col]
                if (value > 0) {
                    values += value
                    positions += row to col
                }
            }
        }
        if (values.isEmpty()) return
        values.shuffle(random)
        for (position in positions) {
            cells[position.first][position.second] = 0
        }
        for (i in values.indices) {
            val (row, col) = positions[i]
            cells[row][col] = values[i]
        }
    }

    fun reset() {
        for (row in cells) {
            row.fill(0)
        }
        scoreManager.reset()
        repeat(GameConfig.INITIAL_TILE_COUNT) {
            spawnTileValue(GameConfig.SPAWN_MIN_VALUE)
        }
    }

    fun hasEmptyCell(): Boolean = emptyCells().isNotEmpty()

    fun canMove(): Boolean {
        if (hasEmptyCell()) return true
        for (row in 0 until size) {
            for (col in 0 until size) {
                val value = cells[row][col]
                if (value == 0 || value == GameConfig.CELL_BLOCKED) continue
                if (col + 1 < size && cells[row][col + 1] == value) return true
                if (row + 1 < size && cells[row + 1][col] == value) return true
            }
        }
        return false
    }

    fun move(
        direction: Direction,
        scoreMultiplier: Int = 1,
        suppressSpawn: Boolean = false,
        luckySpawnActive: Boolean = false,
    ): MoveResult {
        val before = snapshot()
        var totalScoreGain = 0
        val producedValues = mutableListOf<Int>()
        var mysteryMerges = 0

        when (direction) {
            Direction.LEFT -> {
                for (row in 0 until size) {
                    val line = cells[row].copyOf()
                    val result = TileEngine.slideAndMergeLeft(line)
                    cells[row] = result.line
                    totalScoreGain += result.scoreGained
                    producedValues.addAll(result.producedValues)
                    mysteryMerges += result.mysteryPairsMerged
                }
            }
            Direction.RIGHT -> {
                for (row in 0 until size) {
                    val line = cells[row].reversedArray()
                    val result = TileEngine.slideAndMergeLeft(line)
                    cells[row] = result.line.reversedArray()
                    totalScoreGain += result.scoreGained
                    producedValues.addAll(result.producedValues)
                    mysteryMerges += result.mysteryPairsMerged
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
                    mysteryMerges += result.mysteryPairsMerged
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
                    mysteryMerges += result.mysteryPairsMerged
                }
            }
        }

        val moved = !boardsEqual(before, cells)
        if (moved) {
            val points = totalScoreGain * scoreMultiplier.coerceAtLeast(1)
            scoreManager.applyMergePoints(points)
            if (!suppressSpawn) {
                spawnRandomTile(luckySpawnActive)
            }
        }

        val milestonesCreated = producedValues
            .filter { isMilestoneValue(it) }
            .distinct()
            .sorted()

        return MoveResult(
            moved = moved,
            scoreGained = if (moved) totalScoreGain * scoreMultiplier.coerceAtLeast(1) else 0,
            highestTile = highestTile(),
            newMilestoneValues = milestonesCreated,
            mysteryGiftsMerged = if (moved) mysteryMerges else 0,
        )
    }

    fun spawnRandomTile(luckySpawnActive: Boolean = false): Boolean {
        val value = if (luckySpawnActive) {
            val boosted = chooseSpawnValue().coerceAtLeast(4)
            if (random.nextDouble() < GameConfig.SPAWN_FOUR_PROBABILITY) boosted * 2 else boosted
        } else {
            chooseSpawnValue()
        }
        return spawnTileValue(value)
    }

    private fun spawnTileValue(value: Int): Boolean {
        val candidates = if (GameConfig.SPAWN_ADJACENT_TO_SAME_VALUE) {
            val beside = emptyCellsAdjacentToValue(value)
            if (beside.isNotEmpty()) beside else emptyCells()
        } else {
            emptyCells()
        }
        if (candidates.isEmpty()) return false
        val (row, col) = candidates[random.nextInt(candidates.size)]
        cells[row][col] = value
        return true
    }

    private fun emptyCellsAdjacentToValue(value: Int): List<Pair<Int, Int>> =
        findAdjacentEmptyCells(cells, size, value)

    private fun tileValuesOnBoard(): Set<Int> {
        val values = mutableSetOf<Int>()
        for (row in cells) {
            for (value in row) {
                if (value > 0) values.add(value)
            }
        }
        return values
    }

    private fun chooseSpawnValue(): Int = chooseSpawnValue(tileValuesOnBoard())

    private fun boardsEqual(a: Array<IntArray>, b: Array<IntArray>): Boolean {
        for (row in a.indices) {
            if (!a[row].contentEquals(b[row])) return false
        }
        return true
    }

    companion object {
        /**
         * 2 on board → spawn 2. No 2 but 4 on board → spawn 4. No 2/4 but 8 on board → spawn 2.
         * Higher tiers only (16+) → spawn 2.
         */
        internal fun chooseSpawnValue(present: Set<Int>): Int = when {
            GameConfig.SPAWN_MIN_VALUE in present -> GameConfig.SPAWN_MIN_VALUE
            4 in present -> 4
            8 in present -> GameConfig.SPAWN_MIN_VALUE
            else -> GameConfig.SPAWN_MIN_VALUE
        }

        val MILESTONE_CANDIDATE_VALUES = listOf(
            32, 48, 64, 96, 128, 192, 256, 384, 512, 1024, 2048, 4096,
        )

        fun isMilestoneValue(value: Int): Boolean = value in MILESTONE_CANDIDATE_VALUES

        internal fun findAdjacentEmptyCells(
            grid: Array<IntArray>,
            boardSize: Int,
            value: Int,
        ): List<Pair<Int, Int>> {
            val list = mutableListOf<Pair<Int, Int>>()
            for (row in 0 until boardSize) {
                for (col in 0 until boardSize) {
                    if (grid[row][col] != 0) continue
                    if (orthogonalNeighbors(boardSize, row, col).any { (r, c) -> grid[r][c] == value }) {
                        list += row to col
                    }
                }
            }
            return list
        }

        private fun orthogonalNeighbors(
            boardSize: Int,
            row: Int,
            col: Int,
        ): List<Pair<Int, Int>> = listOfNotNull(
            if (row > 0) row - 1 to col else null,
            if (row + 1 < boardSize) row + 1 to col else null,
            if (col > 0) row to col - 1 else null,
            if (col + 1 < boardSize) row to col + 1 else null,
        )

        internal fun emptyCellsAdjacentToValueForTest(
            grid: Array<IntArray>,
            boardSize: Int,
            value: Int,
        ): List<Pair<Int, Int>> = findAdjacentEmptyCells(grid, boardSize, value)
    }
}