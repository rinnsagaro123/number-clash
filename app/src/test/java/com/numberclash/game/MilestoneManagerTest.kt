package com.numberclash.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MilestoneManagerTest {

    private fun schedule(
        p1: Set<Int> = setOf(32, 64),
        p2: Set<Int> = setOf(48, 96),
        global: Set<Int> = setOf(128, 256),
    ) = CardMilestoneSchedule(
        personalTargets = mapOf(
            PlayerSlot.One to p1,
            PlayerSlot.Two to p2,
        ),
        globalTargets = global,
    )

    @Test
    fun personalMilestonesArePerPlayerOnSchedule() {
        val manager = MilestoneManager()
        manager.reset(schedule(p1 = setOf(32), p2 = setOf(32)))
        assertEquals(PlayerSlot.One, manager.tryClaim(32, PlayerSlot.One))
        assertEquals(PlayerSlot.Two, manager.tryClaim(32, PlayerSlot.Two))
        assertNull(manager.tryClaim(32, PlayerSlot.One))
        assertEquals(0, manager.remainingPersonal(PlayerSlot.One))
    }

    @Test
    fun offScheduleValuesDoNotGrantCards() {
        val manager = MilestoneManager()
        manager.reset(schedule(p1 = setOf(32), global = setOf(128)))
        assertNull(manager.tryClaim(64, PlayerSlot.One))
        assertNull(manager.tryClaim(256, PlayerSlot.One))
    }

    @Test
    fun globalMilestonesAreFirstClaimOnly() {
        val manager = MilestoneManager()
        manager.reset(schedule(global = setOf(128)))
        assertEquals(PlayerSlot.One, manager.tryClaim(128, PlayerSlot.One))
        assertNull(manager.tryClaim(128, PlayerSlot.Two))
        assertEquals(0, manager.remainingGlobal())
    }
}