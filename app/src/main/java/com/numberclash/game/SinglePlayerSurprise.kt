package com.numberclash.game

import kotlin.random.Random

enum class SinglePlayerSurprise {
    UpgradeTop,
    DoubleLucky,
    ScoreFever,
    MysteryDrop,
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
        MysteryDrop -> {
            repeat(2) { board.spawnMysteryGift(random) }
            "Minute surprise — ? tiles dropped on the board!"
        }
    }

    companion object {
        fun random(random: Random): SinglePlayerSurprise =
            entries[random.nextInt(entries.size)]
    }
}