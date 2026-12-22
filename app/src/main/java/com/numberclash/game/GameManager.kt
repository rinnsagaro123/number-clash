package com.numberclash.game

/**
 * Top-level match coordinator for local competitive play.
 */
class GameManager(
    seed: Long? = null,
) {
    val match = CompetitiveMatch(seed)

    val session: LocalDualBoardSession
        get() = match.session

    val phase: MatchPhase
        get() = match.phase

    val remainingSeconds: Int
        get() = match.remainingSeconds

    val finishReason: MatchFinishReason?
        get() = match.finishReason

    val cardSelection: CardSelectionState?
        get() = match.cardSelection

    fun startMatch() = match.startMatch()

    fun tickSecond() = match.tickSecond()

    fun returnToPreMatch() = match.returnToPreMatch()

    fun movePlayerOne(direction: Direction): MoveResult? =
        match.movePlayerOne(direction)

    fun movePlayerTwo(direction: Direction): MoveResult? =
        match.movePlayerTwo(direction)

    fun selectOfferedCard(card: CardType) = match.selectOfferedCard(card)

    fun activateCard(player: PlayerSlot, card: CardType): Boolean =
        match.activateInventoryCard(player, card)

    fun inventory(player: PlayerSlot): List<CardType> = match.inventory(player)

    fun activeEffects(player: PlayerSlot): List<ActiveEffectSnapshot> =
        match.activeEffects(player)

    fun isFrozen(player: PlayerSlot): Boolean = match.abilities.isFrozen(player)

    fun isConfused(player: PlayerSlot): Boolean = match.abilities.isConfused(player)

    fun resolveWinner(): MatchWinner? = match.resolveWinner()

    fun cardMysteryHintLine(player: PlayerSlot): String {
        val personal = match.secretCardsRemainingPersonal(player)
        val global = match.secretCardsRemainingGlobal()
        return "?? Card secrets · $personal yours · $global races left"
    }

    fun cardMysteryHintLineCombined(): String {
        val left = match.secretCardsRemainingPersonal(PlayerSlot.One) +
            match.secretCardsRemainingPersonal(PlayerSlot.Two) +
            match.secretCardsRemainingGlobal()
        return "?? Card secrets · $left hidden tiers left"
    }

    fun takeMilestoneReveal(): Int? = match.takeMilestoneReveal()

    fun timedEventBanner(): String? = match.timedEventBanner
}