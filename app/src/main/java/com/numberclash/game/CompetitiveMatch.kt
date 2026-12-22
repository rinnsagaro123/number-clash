package com.numberclash.game

/**
 * Phase 2: two-player local match with a shared countdown and score-based winner.
 */
class CompetitiveMatch(
    seed: Long? = null,
) {
    val session = LocalDualBoardSession(seed)
    private val timer = MatchTimer()

    var phase: MatchPhase = MatchPhase.PreMatch
        private set

    var finishReason: MatchFinishReason? = null
        private set

    val remainingSeconds: Int
        get() = timer.remainingSeconds

    var playerOneValidMoves: Int = 0
        private set

    var playerTwoValidMoves: Int = 0
        private set

    private var decisiveWinner: MatchWinner? = null

    fun startMatch() {
        session.reset()
        timer.reset()
        phase = MatchPhase.Running
        finishReason = null
        decisiveWinner = null
        playerOneValidMoves = 0
        playerTwoValidMoves = 0
    }

    /** Called once per second while [phase] is [MatchPhase.Running]. */
    fun tickSecond() {
        if (phase != MatchPhase.Running) return
        timer.tick()
        if (timer.isExpired) {
            finishByTimer()
        }
    }

    fun returnToPreMatch() {
        phase = MatchPhase.PreMatch
        session.reset()
        timer.reset()
        finishReason = null
        decisiveWinner = null
        playerOneValidMoves = 0
        playerTwoValidMoves = 0
    }

    fun movesAllowed(): Boolean = phase == MatchPhase.Running && !timer.isExpired

    fun movePlayerOne(direction: Direction): MoveResult? {
        if (!movesAllowed()) return null
        val result = session.movePlayerOne(direction)
        if (result.moved) {
            playerOneValidMoves++
            evaluatePostMoveDefeat()
        }
        return result
    }

    fun movePlayerTwo(direction: Direction): MoveResult? {
        if (!movesAllowed()) return null
        val result = session.movePlayerTwo(direction)
        if (result.moved) {
            playerTwoValidMoves++
            evaluatePostMoveDefeat()
        }
        return result
    }

    fun resolveWinner(): MatchWinner? {
        if (phase != MatchPhase.Finished) return null
        decisiveWinner?.let { return it }
        return winnerByScore()
    }

    private fun evaluatePostMoveDefeat() {
        if (phase != MatchPhase.Running) return
        evaluateBoardLock()
    }

    private fun evaluateBoardLock() {
        val p1Stuck = !session.playerOneBoard.canMove()
        val p2Stuck = !session.playerTwoBoard.canMove()
        when {
            p1Stuck && p2Stuck -> {
                val byScore = winnerByScore()
                finishReason = MatchFinishReason.BothBoardsLocked
                decisiveWinner = byScore
                phase = MatchPhase.Finished
            }
            p1Stuck -> endMatch(MatchWinner.PlayerTwo, MatchFinishReason.BoardLocked)
            p2Stuck -> endMatch(MatchWinner.PlayerOne, MatchFinishReason.BoardLocked)
        }
    }

    private fun finishByTimer() {
        phase = MatchPhase.Finished
        val p1Inactive = playerOneValidMoves == 0
        val p2Inactive = playerTwoValidMoves == 0
        finishReason = when {
            p1Inactive && p2Inactive -> MatchFinishReason.TimeExpired
            p1Inactive || p2Inactive -> MatchFinishReason.NeverMoved
            else -> MatchFinishReason.TimeExpired
        }
        decisiveWinner = when {
            p1Inactive && p2Inactive -> MatchWinner.Draw
            p1Inactive && playerTwoValidMoves > 0 -> MatchWinner.PlayerTwo
            p2Inactive && playerOneValidMoves > 0 -> MatchWinner.PlayerOne
            else -> null
        }
        if (decisiveWinner == null) {
            decisiveWinner = winnerByScore()
        }
    }

    private fun endMatch(winner: MatchWinner, reason: MatchFinishReason) {
        phase = MatchPhase.Finished
        finishReason = reason
        decisiveWinner = winner
    }

    private fun winnerByScore(): MatchWinner {
        val s1 = session.playerOneBoard.score
        val s2 = session.playerTwoBoard.score
        return when {
            s1 > s2 -> MatchWinner.PlayerOne
            s2 > s1 -> MatchWinner.PlayerTwo
            else -> MatchWinner.Draw
        }
    }
}