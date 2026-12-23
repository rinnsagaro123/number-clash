package com.numberclash.game

import kotlin.random.Random

enum class SinglePlayerSurprise {
    UpgradeTop,
    DoubleLucky,
    ScoreFever,
    MergeBonus,
    ;

    fun apply(board: BoardManager, abilities: AbilityManager, random: Random): String = when (this) {
        UpgradeTop -> {
            board.upgradeHighestTile()
            "Minute surprise — top tile upgraded!"
        }
        DoubleLucky -> {
            abilities.addLuckySpawn(PlayerSlot.One, 2)
            "Minute surprise — 2 lucky spawns!"
        }
        ScoreFever -> {
            abilities.extendDoublePoints(PlayerSlot.One, GameConfig.DOUBLE_POINTS_SECONDS)
            "${GameConfig.DOUBLE_POINTS_SECONDS}s 2× merge score!"
        }
        MergeBonus -> {
            abilities.addNextMergeBonus(PlayerSlot.One, GameConfig.TIMED_EVENT_MERGE_BONUS_POINTS)
            "Minute surprise — +${GameConfig.TIMED_EVENT_MERGE_BONUS_POINTS} on your next merge!"
        }
    }

    companion object {
        fun random(random: Random): SinglePlayerSurprise =
            entries[random.nextInt(entries.size)]
    }
}