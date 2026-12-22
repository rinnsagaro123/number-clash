package com.numberclash.game

class MilestoneManager {
    private val claimedByValue = mutableMapOf<Int, PlayerSlot>()

    fun reset() {
        claimedByValue.clear()
    }

    /**
     * @return The claiming player if this milestone was unclaimed; null if already taken.
     */
    fun tryClaim(milestoneValue: Int, player: PlayerSlot): PlayerSlot? {
        if (milestoneValue !in BoardManager.MILESTONE_VALUES) return null
        if (claimedByValue.containsKey(milestoneValue)) return null
        claimedByValue[milestoneValue] = player
        return player
    }

    fun claimedBy(milestoneValue: Int): PlayerSlot? = claimedByValue[milestoneValue]
}