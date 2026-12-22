package com.numberclash.game

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class TileEngineTest {

    @Test
    fun mergeAdjacentEqualTilesOnce() {
        val result = TileEngine.slideAndMergeLeft(intArrayOf(2, 2, 0, 0))
        assertArrayEquals(intArrayOf(4, 0, 0, 0), result.line)
        assertEquals(4, result.scoreGained)
        assertEquals(listOf(4), result.producedValues)
    }

    @Test
    fun doesNotMergeTwiceInOneMove() {
        val result = TileEngine.slideAndMergeLeft(intArrayOf(2, 2, 4, 4))
        assertArrayEquals(intArrayOf(4, 8, 0, 0), result.line)
        assertEquals(12, result.scoreGained)
    }

    @Test
    fun classicTrapCase() {
        val result = TileEngine.slideAndMergeLeft(intArrayOf(2, 2, 2, 0))
        assertArrayEquals(intArrayOf(4, 2, 0, 0), result.line)
    }
}