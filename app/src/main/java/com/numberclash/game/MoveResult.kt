package com.numberclash.game

data class MoveResult(
    val moved: Boolean,
    val scoreGained: Int,
    val highestTile: Int,
    val newMilestoneValues: List<Int>,
    val mysteryGiftsMerged: Int = 0,
)