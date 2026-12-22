package com.numberclash.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CompetitiveMatchTest {

    @Test
    fun movesBlockedBeforeStart() {
        val match = CompetitiveMatch(seed = 1)
        assertNull(match.movePlayerOne(Direction.LEFT))
    }

    @Test
    fun matchEndsWhenTimerExpires() {
        val match = CompetitiveMatch(seed = 1)
        match.startMatch()
        repeat(GameConfig.MATCH_DURATION_SECONDS) { match.tickSecond() }
        assertEquals(MatchPhase.Finished, match.phase)
        assertNotNull(match.resolveWinner())
    }

    @Test
    fun winnerByHighestScore() {
        val match = CompetitiveMatch(seed = 100)
        match.startMatch()
        performAnyValidMove(match, playerOne = true)
        performAnyValidMove(match, playerOne = false)
        match.session.playerOneBoard.scoreManager.applyMergePoints(50)
        match.session.playerTwoBoard.scoreManager.applyMergePoints(120)
        repeat(GameConfig.MATCH_DURATION_SECONDS) { match.tickSecond() }
        assertEquals(MatchWinner.PlayerTwo, match.resolveWinner())
    }

    @Test
    fun drawWhenScoresEqual() {
        val match = CompetitiveMatch(seed = 1)
        match.startMatch()
        repeat(GameConfig.MATCH_DURATION_SECONDS) { match.tickSecond() }
        assertEquals(MatchWinner.Draw, match.resolveWinner())
    }

    @Test
    fun runningMatchAcceptsMoves() {
        val match = CompetitiveMatch(seed = 100)
        match.startMatch()
        val result = match.movePlayerTwo(Direction.RIGHT)
        assertTrue(result != null)
    }

    @Test
    fun finishedMatchRejectsMoves() {
        val match = CompetitiveMatch(seed = 100)
        match.startMatch()
        repeat(GameConfig.MATCH_DURATION_SECONDS) { match.tickSecond() }
        assertNull(match.movePlayerOne(Direction.UP))
    }

    @Test
    fun playerWhoNeverMovesLosesWhenTimeRunsOut() {
        val match = CompetitiveMatch(seed = 100)
        match.startMatch()
        performAnyValidMove(match, playerOne = false)
        assertEquals(MatchPhase.Running, match.phase)
        repeat(GameConfig.MATCH_DURATION_SECONDS) { match.tickSecond() }
        assertEquals(MatchFinishReason.NeverMoved, match.finishReason)
        assertEquals(MatchWinner.PlayerTwo, match.resolveWinner())
    }

    private fun performAnyValidMove(match: CompetitiveMatch, playerOne: Boolean) {
        for (direction in Direction.entries) {
            val result = if (playerOne) {
                match.movePlayerOne(direction)
            } else {
                match.movePlayerTwo(direction)
            }
            if (result?.moved == true) return
        }
        error("No valid move found for test setup")
    }
}