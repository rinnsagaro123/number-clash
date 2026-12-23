package com.numberclash.game

class MilestoneManager {
    private var schedule: CardMilestoneSchedule = CardMilestoneSchedule(
        personalTargets = emptyMap(),
        globalTargets = emptySet(),
    )
    private val globalClaimed = mutableMapOf<Int, PlayerSlot>()
    private val personalClaimed = mutableSetOf<PersonalClaim>()
    /** Who merged each tile tier first this match (1v1 offer quality). */
    private val firstMergeOfTier = mutableMapOf<Int, PlayerSlot>()

    var lastRevealedTier: Int? = null
        private set

    fun reset(schedule: CardMilestoneSchedule) {
        this.schedule = schedule
        globalClaimed.clear()
        personalClaimed.clear()
        firstMergeOfTier.clear()
        lastRevealedTier = null
    }

    /** @return true if this player was first to merge [tierValue] in the match. */
    fun registerTierMerge(tierValue: Int, player: PlayerSlot): Boolean {
        return firstMergeOfTier.putIfAbsent(tierValue, player) == null
    }

    fun isGlobalTarget(tierValue: Int): Boolean = schedule.isGlobalTarget(tierValue)

    fun tryClaim(milestoneValue: Int, player: PlayerSlot): PlayerSlot? {
        if (milestoneValue !in BoardManager.MILESTONE_CANDIDATE_VALUES) return null
        return if (schedule.isPersonalTarget(player, milestoneValue)) {
            tryClaimPersonal(milestoneValue, player)
        } else if (schedule.isGlobalTarget(milestoneValue)) {
            tryClaimGlobal(milestoneValue, player)
        } else {
            null
        }
    }

    fun globalClaimedBy(milestoneValue: Int): PlayerSlot? = globalClaimed[milestoneValue]

    fun remainingPersonal(player: PlayerSlot): Int {
        val total = schedule.personalTargetCount(player)
        val claimed = personalClaimed.count { it.player == player }
        return (total - claimed).coerceAtLeast(0)
    }

    fun remainingGlobal(): Int {
        val claimed = globalClaimed.size
        return (schedule.globalTargetCount() - claimed).coerceAtLeast(0)
    }

    fun consumeRevealFlash(): Int? {
        val value = lastRevealedTier
        lastRevealedTier = null
        return value
    }

    /** Solo: toast when a merge triggers a card pick (no once-per-run cap). */
    fun flashReveal(milestoneValue: Int) {
        lastRevealedTier = milestoneValue
    }

    private fun tryClaimPersonal(milestoneValue: Int, player: PlayerSlot): PlayerSlot? {
        val key = PersonalClaim(player, milestoneValue)
        if (key in personalClaimed) return null
        personalClaimed.add(key)
        lastRevealedTier = milestoneValue
        return player
    }

    private fun tryClaimGlobal(milestoneValue: Int, player: PlayerSlot): PlayerSlot? {
        if (globalClaimed.containsKey(milestoneValue)) return null
        globalClaimed[milestoneValue] = player
        lastRevealedTier = milestoneValue
        return player
    }

    private data class PersonalClaim(val player: PlayerSlot, val value: Int)
}