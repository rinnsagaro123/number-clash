package com.numberclash.game

import kotlin.random.Random

/**
 * Each match rolls hidden tile values that grant card picks. Values stay secret until claimed.
 */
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
        fun generateSinglePlayer(random: Random): CardMilestoneSchedule {
            val personal = GameConfig.PERSONAL_MILESTONE_POOL
                .shuffled(random)
                .take(GameConfig.SINGLE_PLAYER_PERSONAL_MILESTONES)
                .toSet()
            return CardMilestoneSchedule(
                personalTargets = mapOf(PlayerSlot.One to personal),
                globalTargets = emptySet(),
            )
        }

        fun generate(random: Random): CardMilestoneSchedule {
            val personalOne = GameConfig.PERSONAL_MILESTONE_POOL
                .shuffled(random)
                .take(GameConfig.PERSONAL_CARD_MILESTONES_PER_MATCH)
                .toSet()
            val personalTwo = GameConfig.PERSONAL_MILESTONE_POOL
                .shuffled(random)
                .take(GameConfig.PERSONAL_CARD_MILESTONES_PER_MATCH)
                .toSet()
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