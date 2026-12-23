package com.numberclash.game

/** Central gameplay tuning values. */
object GameConfig {
    const val BOARD_SIZE = 4
    /** Numbered tiles on the board when a match starts. */
    const val INITIAL_TILE_COUNT = 1

    /** Solo: one new tile after each valid swipe (board actually changed). */
    const val SINGLE_PLAYER_SPAWN_AFTER_MOVE = true

    const val SPAWN_FOUR_PROBABILITY = 0.1
    const val MATCH_DURATION_SECONDS = 120

    const val CARD_SELECTION_SECONDS = 10
    const val CARD_OFFER_COUNT = 2
    const val CARD_OFFER_BOOST_COUNT = 1
    const val CARD_OFFER_ATTACK_COUNT = 1

    /** Legacy pool (unused in 1v1 personal — see [PVP_PERSONAL_MILESTONE_TILES]). */
    val PERSONAL_MILESTONE_POOL = listOf(32, 48, 64, 96)

    /** 1v1 rule: each player gets a card pick the first time they merge to 32 and 64. */
    val PVP_PERSONAL_MILESTONE_TILES = listOf(32, 64)

    /** 1v1: boost-only self card pick every N seconds of match time (no attacks). */
    const val PVP_SCHEDULED_BOOST_PICK_INTERVAL_SECONDS = 30
    const val PVP_SCHEDULED_BOOST_MILESTONE = -5

    /** 1v1: hidden global races for 128+ (two random tiers per match). */
    val GLOBAL_MILESTONE_POOL = listOf(128, 192, 256, 384, 512)
    const val PERSONAL_CARD_MILESTONES_PER_MATCH = 2
    const val GLOBAL_CARD_MILESTONES_PER_MATCH = 2

    /** Chance a behind-on-score player is offered two attack cards instead of boost + attack. */
    const val TRAILING_DOUBLE_ATTACK_OFFER_CHANCE = 0.45f
    const val MAX_CARD_INVENTORY = 4

    const val DOUBLE_POINTS_SECONDS = 10
    const val QUICK_MOVE_SECONDS = 7

    /** Quick-move length granted to both players on the 0:30 clock event. */
    const val TIMED_EVENT_QUICK_MOVE_SECONDS = 5

    /** Match clock (seconds left) for global events — 2:00, 1:30, 1:00, 0:30. */
    val TIMED_EVENT_AT_REMAINING_SECONDS = listOf(MATCH_DURATION_SECONDS, 90, 60, 30)

    const val TIMED_EVENT_MERGE_BONUS_POINTS = 16

    /** Solo: random surprise every N seconds of play time. */
    const val SINGLE_PLAYER_SURPRISE_INTERVAL_SECONDS = 60

    /** Solo: each merge that creates one of these tiles opens a boost-only card pick (every time). */
    val SINGLE_PLAYER_MILESTONE_TILES = listOf(
        32, 48, 64, 96, 128, 192, 256, 384, 512, 1024, 2048, 4096,
    )

    /** Lowest spawn tier when rolling new tiles after a move. */
    const val SPAWN_MIN_VALUE = 2

    /** Prefer empty cells beside a tile with the same value (easier merges). */
    const val SPAWN_ADJACENT_TO_SAME_VALUE = true
    const val LUCKY_SPAWN_USES = 1
    const val FREEZE_SECONDS = 4
    const val BLOCK_SECONDS = 7
    const val CONFUSION_SECONDS = 5

    /** Grid sentinel for temporary block obstacles. */
    const val CELL_BLOCKED = -1
}