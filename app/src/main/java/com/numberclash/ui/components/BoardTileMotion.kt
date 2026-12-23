package com.numberclash.ui.components

import com.numberclash.game.Direction
import com.numberclash.game.GameConfig

data class TileMotionPlan(
    val value: Int,
    val fromRow: Int,
    val fromCol: Int,
    val toRow: Int,
    val toCol: Int,
    val mergePop: Boolean,
    val isSpawn: Boolean,
    val endValue: Int = value,
)

internal fun planBoardMotions(
    before: List<List<Int>>,
    after: List<List<Int>>,
    direction: Direction,
): List<TileMotionPlan> {
    val size = GameConfig.BOARD_SIZE
    val motions = mutableListOf<TileMotionPlan>()
    when (direction) {
        Direction.LEFT -> for (r in 0 until size) {
            motions += planLineMotions(before[r], after[r], r, isRow = true)
        }
        Direction.RIGHT -> for (r in 0 until size) {
            motions += planLineMotions(before[r].reversed(), after[r].reversed(), r, isRow = true, mirrorIndex = size - 1)
        }
        Direction.UP -> for (c in 0 until size) {
            motions += planLineMotions(List(size) { before[it][c] }, List(size) { after[it][c] }, c, isRow = false)
        }
        Direction.DOWN -> for (c in 0 until size) {
            motions += planLineMotions(
                List(size) { before[size - 1 - it][c] },
                List(size) { after[size - 1 - it][c] },
                c,
                isRow = false,
                mirrorIndex = size - 1,
            )
        }
    }
    val destinations = motions.filter { !it.isSpawn }.map { it.toRow to it.toCol }.toMutableSet()
    for (r in 0 until size) {
        for (c in 0 until size) {
            val v = after[r][c]
            if (v <= 0 || v == GameConfig.CELL_BLOCKED) continue
            if (r to c in destinations) continue
            if (before[r][c] != 0) continue
            motions += TileMotionPlan(v, r, c, r, c, mergePop = false, isSpawn = true, endValue = v)
            destinations += r to c
        }
    }
    return motions
}

private data class LinePiece(
    var value: Int,
    val originIndices: MutableList<Int>,
    var slot: Int,
)

private fun planLineMotions(
    prev: List<Int>,
    next: List<Int>,
    fixed: Int,
    isRow: Boolean,
    mirrorIndex: Int = -1,
): List<TileMotionPlan> {
    if (prev.any { it == GameConfig.CELL_BLOCKED }) return emptyList()
    val pieces = mutableListOf<LinePiece>()
    prev.forEachIndexed { index, value ->
        if (value > 0) pieces += LinePiece(value, mutableListOf(index), index)
    }
    var i = 0
    while (i < pieces.size - 1) {
        if (pieces[i].value == pieces[i + 1].value) {
            pieces[i].value *= 2
            pieces[i].originIndices.addAll(pieces[i + 1].originIndices)
            pieces.removeAt(i + 1)
        } else {
            i++
        }
    }
    pieces.forEachIndexed { slot, piece -> piece.slot = slot }

    fun mapIndex(lineIndex: Int): Int = if (mirrorIndex >= 0) mirrorIndex - lineIndex else lineIndex

    val motions = mutableListOf<TileMotionPlan>()
    for (piece in pieces) {
        val dest = mapIndex(piece.slot)
        val merged = piece.originIndices.size > 1
        val mergePop = merged && next.getOrElse(piece.slot) { 0 } == piece.value
        for (origin in piece.originIndices) {
            val from = mapIndex(origin)
            val startValue = prev[origin]
            motions += if (isRow) {
                TileMotionPlan(startValue, fixed, from, fixed, dest, mergePop && origin == piece.originIndices.first(), false, piece.value)
            } else {
                TileMotionPlan(startValue, from, fixed, dest, fixed, mergePop && origin == piece.originIndices.first(), false, piece.value)
            }
        }
    }
    return motions
}