package com.numberclash.game

import kotlin.random.Random

class CardManager(
    private val random: Random = Random.Default,
) {
    private val inventories = mutableMapOf(
        PlayerSlot.One to mutableListOf<CardType>(),
        PlayerSlot.Two to mutableListOf<CardType>(),
    )

    fun reset() {
        inventories[PlayerSlot.One]?.clear()
        inventories[PlayerSlot.Two]?.clear()
    }

    fun inventory(player: PlayerSlot): List<CardType> =
        inventories[player]?.toList() ?: emptyList()

    fun generateBoostOnlyOffer(): List<CardType> =
        CardType.boostCards.shuffled(random).take(GameConfig.CARD_OFFER_COUNT)

    fun generateOffer(trailingPlayer: Boolean = false): List<CardType> {
        if (trailingPlayer && random.nextFloat() < GameConfig.TRAILING_DOUBLE_ATTACK_OFFER_CHANCE) {
            return CardType.attackCards.shuffled(random).take(GameConfig.CARD_OFFER_COUNT)
        }
        val boosts = CardType.boostCards.shuffled(random).take(GameConfig.CARD_OFFER_BOOST_COUNT)
        val attacks = CardType.attackCards.shuffled(random).take(GameConfig.CARD_OFFER_ATTACK_COUNT)
        return (boosts + attacks).shuffled(random).take(GameConfig.CARD_OFFER_COUNT)
    }

    /** Second player to merge the same tier in 1v1 — weaker mix, no top boosts. */
    fun generateLateUnlockOffer(): List<CardType> {
        val mildBoosts = listOf(CardType.LUCKY_SPAWN, CardType.QUICK_MOVE)
        val boost = mildBoosts[random.nextInt(mildBoosts.size)]
        val attack = CardType.attackCards.random(random)
        return listOf(boost, attack).shuffled(random)
    }

    fun addCard(player: PlayerSlot, card: CardType): Boolean {
        val list = inventories[player] ?: return false
        if (list.size >= GameConfig.MAX_CARD_INVENTORY) return false
        list.add(card)
        return true
    }

    fun removeCard(player: PlayerSlot, card: CardType): Boolean {
        val list = inventories[player] ?: return false
        return list.remove(card)
    }

    fun hasInventorySpace(player: PlayerSlot): Boolean =
        (inventories[player]?.size ?: 0) < GameConfig.MAX_CARD_INVENTORY
}