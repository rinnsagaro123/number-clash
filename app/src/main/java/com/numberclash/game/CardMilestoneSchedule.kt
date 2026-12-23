package com.numberclash.game

import kotlin.random.Random

/** 1v1 personal tiers are fixed ([GameConfig.PVP_PERSONAL_MILESTONE_TILES]); globals are rolled per match. */
data class CardMilestoneSchedule(
    val personalTargets: Map<PlayerSlot, Set<Int>>,
    val globalTargets: Set<Int>,
) {
    fun isPersonalTarget(player: PlayerSlot, value: Int): Boolean =
        value in (personalTargets[player] ?: emptySet())

    fun isGlobalTarget(value: Int): Boolean = value in globalTargets

    fun personalTargetCount(player: PlayerSlot): Int = personalTargets[player]?.size ?: 0

    fun globalTargetCount(): Int = globalTargets.size

    fun vagueHintLine(): String {
        val allPersonal = personalTargets.values.flatten()
        if (allPersonal.isEmpty()) return ""
        val under = allPersonal.count { it < 100 }
        val over = allPersonal.count { it >= 100 }
        return when {
            under > 0 && over > 0 -> "Hint: some secrets are under 100, some are higher."
            under > 0 -> "Hint: at least one secret tier is under 100."
            else -> "Hint: at least one secret tier is 100 or higher."
        }
    }

    fun soloSecretsRemaining(): Int =
        personalTargets[PlayerSlot.One]?.size ?: 0

    companion object {
        fun generateSinglePlayer(@Suppress("UNUSED_PARAMETER") random: Random): CardMilestoneSchedule =
            CardMilestoneSchedule(
                personalTargets = mapOf(
                    PlayerSlot.One to GameConfig.SINGLE_PLAYER_MILESTONE_TILES.toSet(),
                ),
                globalTargets = emptySet(),
            )

        fun generate(random: Random): CardMilestoneSchedule {
            val personal = GameConfig.PVP_PERSONAL_MILESTONE_TILES.toSet()
            val personalOne = personal
            val personalTwo = personal
            val global = GameConfig.GLOBAL_MILESTONE_POOL
                .shuffled(random)
                .take(GameConfig.GLOBAL_CARD_MILESTONES_PER_MATCH)
                .toSet()
            return CardMilestoneSchedule(
                personalTargets = mapOf(
                    PlayerSlot.One to personalOne,
                    PlayerSlot.Two to personalTwo,
                ),
                globalTargets = global,
            )
        }
    }
}