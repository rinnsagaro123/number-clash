package com.numberclash.game

enum class CardCategory {
    Boost,
    Attack,
}

enum class CardType(
    val category: CardCategory,
    val displayName: String,
    val effectSeconds: Int,
) {
    DOUBLE_POINTS(CardCategory.Boost, "2× Points", GameConfig.DOUBLE_POINTS_SECONDS),
    QUICK_MOVE(CardCategory.Boost, "Quick", GameConfig.QUICK_MOVE_SECONDS),
    UPGRADE_TILE(CardCategory.Boost, "Upgrade", 0),
    LUCKY_SPAWN(CardCategory.Boost, "Lucky", GameConfig.LUCKY_SPAWN_USES),
    FREEZE(CardCategory.Attack, "Freeze", GameConfig.FREEZE_SECONDS),
    BLOCK(CardCategory.Attack, "Block", GameConfig.BLOCK_SECONDS),
    CONFUSION(CardCategory.Attack, "Confuse", GameConfig.CONFUSION_SECONDS),
    SHUFFLE(CardCategory.Attack, "Shuffle", 0),
    ;

    /** Shown in UI — always reads current [GameConfig] durations. */
    fun effectSummary(): String = when (this) {
        DOUBLE_POINTS -> "2× merge score · ${GameConfig.DOUBLE_POINTS_SECONDS}s"
        QUICK_MOVE -> "Chain moves · ${GameConfig.QUICK_MOVE_SECONDS}s"
        UPGRADE_TILE -> "Double your highest tile"
        LUCKY_SPAWN -> "Next spawn 4 or 8"
        FREEZE -> "Freeze opponent · ${GameConfig.FREEZE_SECONDS}s"
        BLOCK -> "Block a cell · ${GameConfig.BLOCK_SECONDS}s"
        CONFUSION -> "Reversed controls · ${GameConfig.CONFUSION_SECONDS}s"
        SHUFFLE -> "Shuffle opponent board"
    }

    companion object {
        val boostCards: List<CardType> = entries.filter { it.category == CardCategory.Boost }
        val attackCards: List<CardType> = entries.filter { it.category == CardCategory.Attack }
    }
}