package com.numberclash.game

/**
 * Pure 2048-style line operations. Each line is processed left-to-right;
 * callers map the board so the player's slide direction becomes LEFT.
 */
internal object TileEngine {

    data class LineResult(
        val line: IntArray,
        val scoreGained: Int,
        val producedValues: List<Int>,
    )

    fun slideAndMergeLeft(line: IntArray): LineResult {
        val tiles = mutableListOf<Int>()
        for (value in line) {
            if (value != 0) tiles.add(value)
        }

        var score = 0
        val produced = mutableListOf<Int>()
        var index = 0
        while (index < tiles.size - 1) {
            if (tiles[index] == tiles[index + 1]) {
                val merged = tiles[index] * 2
                tiles[index] = merged
                tiles.removeAt(index + 1)
                score += merged
                produced.add(merged)
            }
            index++
        }

        val result = IntArray(line.size)
        for (i in tiles.indices) {
            result[i] = tiles[i]
        }
        return LineResult(result, score, produced)
    }
}