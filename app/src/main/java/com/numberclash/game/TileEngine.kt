package com.numberclash.game

/**
 * Pure 2048-style line operations. [GameConfig.CELL_BLOCKED] is immovable.
 * [GameConfig.CELL_MYSTERY_GIFT] pairs merge into a card pick (no score).
 */
internal object TileEngine {

    data class LineResult(
        val line: IntArray,
        val scoreGained: Int,
        val producedValues: List<Int>,
        val mysteryPairsMerged: Int = 0,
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
        var mysteryPairs = 0
        var index = 0
        while (index < tiles.size - 1) {
            val a = tiles[index]
            val b = tiles[index + 1]
            if (a == b) {
                if (a == GameConfig.CELL_MYSTERY_GIFT) {
                    tiles.removeAt(index + 1)
                    tiles.removeAt(index)
                    mysteryPairs++
                    continue
                }
                if (a != GameConfig.CELL_BLOCKED) {
                    val merged = a * 2
                    tiles[index] = merged
                    tiles.removeAt(index + 1)
                    score += merged
                    produced.add(merged)
                }
            }
            index++
        }
        val result = IntArray(line.size)
        for (i in tiles.indices) {
            result[i] = tiles[i]
        }
        return LineResult(result, score, produced, mysteryPairs)
    }

    private fun slideLineWithBlocks(line: IntArray): LineResult {
        var totalScore = 0
        val produced = mutableListOf<Int>()
        var mysteryPairs = 0
        val result = line.copyOf()
        var start = 0
        while (start < line.size) {
            var end = start
            while (end < line.size && line[end] != GameConfig.CELL_BLOCKED) end++
            val segment = line.copyOfRange(start, end)
            val segmentResult = slideLineSimple(segment)
            totalScore += segmentResult.scoreGained
            produced.addAll(segmentResult.producedValues)
            mysteryPairs += segmentResult.mysteryPairsMerged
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
        return LineResult(result, totalScore, produced, mysteryPairs)
    }
}