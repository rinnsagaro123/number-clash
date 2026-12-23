package com.numberclash.game

data class CardSelectionState(
    val player: PlayerSlot,
    val milestoneValue: Int,
    val offers: List<CardType>,
    val secondsRemaining: Int,
    /** 1v1: first player to merge this tier gets stronger offers. */
    val premiumUnlock: Boolean = true,
)