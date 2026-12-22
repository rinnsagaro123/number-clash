package com.numberclash.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MatchTimerTest {

    @Test
    fun startsAtMatchDuration() {
        val timer = MatchTimer(totalSeconds = 120)
        assertEquals(120, timer.remainingSeconds)
        assertFalse(timer.isExpired)
    }

    @Test
    fun tickReachesZero() {
        val timer = MatchTimer(totalSeconds = 3)
        assertFalse(timer.tick())
        assertEquals(2, timer.remainingSeconds)
        assertFalse(timer.tick())
        assertEquals(1, timer.remainingSeconds)
        assertTrue(timer.tick())
        assertEquals(0, timer.remainingSeconds)
        assertTrue(timer.isExpired)
        assertFalse(timer.tick())
        assertEquals(0, timer.remainingSeconds)
    }

    @Test
    fun resetRestoresFullDuration() {
        val timer = MatchTimer(totalSeconds = 10)
        repeat(10) { timer.tick() }
        timer.reset()
        assertEquals(10, timer.remainingSeconds)
    }
}