package com.numberclash.game

/** Central gameplay tuning values for Phase 1+. */
object GameConfig {
    const val BOARD_SIZE = 4
    const val INITIAL_TILE_COUNT = 2

    /** Chance (0–1) that a new tile is 4 instead of 2. */
    const val SPAWN_FOUR_PROBABILITY = 0.1

    /** Competitive match length in seconds. */
    const val MATCH_DURATION_SECONDS = 120
}