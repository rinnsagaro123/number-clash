package com.numberclash.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MilestoneManagerTest {

    @Test
    fun firstClaimWinsMilestone() {
        val manager = MilestoneManager()
        assertEquals(PlayerSlot.One, manager.tryClaim(32, PlayerSlot.One))
        assertNull(manager.tryClaim(32, PlayerSlot.Two))
        assertEquals(PlayerSlot.One, manager.claimedBy(32))
    }

    @Test
    fun laterMilestonesIndependent() {
        val manager = MilestoneManager()
        manager.tryClaim(32, PlayerSlot.Two)
        assertEquals(PlayerSlot.One, manager.tryClaim(64, PlayerSlot.One))
    }
}