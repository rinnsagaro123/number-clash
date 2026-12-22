package com.numberclash.game

/** Central gameplay tuning values. */
object GameConfig {
    const val BOARD_SIZE = 4
    const val INITIAL_TILE_COUNT = 2

    const val SPAWN_FOUR_PROBABILITY = 0.1
    const val MATCH_DURATION_SECONDS = 120

    const val CARD_SELECTION_SECONDS = 10
    const val CARD_OFFER_COUNT = 2
    const val CARD_OFFER_BOOST_COUNT = 1
    const val CARD_OFFER_ATTACK_COUNT = 1
    const val MAX_CARD_INVENTORY = 4

    const val DOUBLE_POINTS_SECONDS = 10
    const val QUICK_MOVE_SECONDS = 5
    const val LUCKY_SPAWN_USES = 1
    const val FREEZE_SECONDS = 2
    const val BLOCK_SECONDS = 5
    const val CONFUSION_SECONDS = 3

    /** Grid sentinel for temporary block obstacles. */
    const val CELL_BLOCKED = -1
}