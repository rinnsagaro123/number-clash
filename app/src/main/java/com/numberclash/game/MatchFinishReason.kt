package com.numberclash.game

enum class MatchFinishReason {
    /** Match ended on the clock; winner by score (or draw). */
    TimeExpired,
    /** One player never made a valid swipe after their opponent did. */
    NeverMoved,
    /** One player's board has no legal moves left. */
    BoardLocked,
    /** Both boards are stuck; winner decided by score. */
    BothBoardsLocked,
}