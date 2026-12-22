package com.numberclash.game

data class CardSelectionState(
    val player: PlayerSlot,
    val milestoneValue: Int,
    val offers: List<CardType>,
    val secondsRemaining: Int,
)