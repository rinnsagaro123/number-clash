package com.numberclash.game

enum class CardCategory {
    Boost,
    Attack,
}

enum class CardType(
    val category: CardCategory,
    val displayName: String,
    val description: String,
    val effectSeconds: Int,
) {
    DOUBLE_POINTS(CardCategory.Boost, "2× Points", "Double merge score", GameConfig.DOUBLE_POINTS_SECONDS),
    QUICK_MOVE(CardCategory.Boost, "Quick", "Chain moves", GameConfig.QUICK_MOVE_SECONDS),
    UPGRADE_TILE(CardCategory.Boost, "Upgrade", "Double top tile", 0),
    LUCKY_SPAWN(CardCategory.Boost, "Lucky", "Bigger spawn", GameConfig.LUCKY_SPAWN_USES),
    FREEZE(CardCategory.Attack, "Freeze", "Stop opponent", GameConfig.FREEZE_SECONDS),
    BLOCK(CardCategory.Attack, "Block", "Block a cell", GameConfig.BLOCK_SECONDS),
    CONFUSION(CardCategory.Attack, "Confuse", "Flip controls", GameConfig.CONFUSION_SECONDS),
    SHUFFLE(CardCategory.Attack, "Shuffle", "Mix their tiles", 0),
    ;

    companion object {
        val boostCards: List<CardType> = entries.filter { it.category == CardCategory.Boost }
        val attackCards: List<CardType> = entries.filter { it.category == CardCategory.Attack }
    }
}