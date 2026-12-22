package com.numberclash.game

/**
 * Pure 2048-style line operations. Negative values are immovable block cells.
 */
internal object TileEngine {

    data class LineResult(
        val line: IntArray,
        val scoreGained: Int,
        val producedValues: List<Int>,
    )

    fun slideAndMergeLeft(line: IntArray): LineResult {
        if (line.any { it == GameConfig.CELL_BLOCKED }) {
            return slideLineWithBlocks(line)
        }
        return slideLineSimple(line)
    }

    private fun slideLineSimple(line: IntArray): LineResult {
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

    private fun slideLineWithBlocks(line: IntArray): LineResult {
        var totalScore = 0
        val produced = mutableListOf<Int>()
        val result = line.copyOf()
        var start = 0
        while (start < line.size) {
            var end = start
            while (end < line.size && line[end] != GameConfig.CELL_BLOCKED) end++
            val segment = line.copyOfRange(start, end)
            val segmentResult = slideLineSimple(segment)
            totalScore += segmentResult.scoreGained
            produced.addAll(segmentResult.producedValues)
            for (i in segmentResult.line.indices) {
                result[start + i] = segmentResult.line[i]
            }
            start = if (end < line.size) {
                result[end] = GameConfig.CELL_BLOCKED
                end + 1
            } else {
                line.size
            }
        }
        return LineResult(result, totalScore, produced)
    }
}