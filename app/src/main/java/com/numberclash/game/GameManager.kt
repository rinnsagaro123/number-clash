package com.numberclash.game

/**
 * Top-level match coordinator for local competitive play.
 */
class GameManager(
    seed: Long? = null,
) {
    val match = CompetitiveMatch(seed)

    val session: LocalDualBoardSession
        get() = match.session

    val phase: MatchPhase
        get() = match.phase

    val remainingSeconds: Int
        get() = match.remainingSeconds

    val finishReason: MatchFinishReason?
        get() = match.finishReason

    fun startMatch() = match.startMatch()

    fun tickSecond() = match.tickSecond()

    fun returnToPreMatch() = match.returnToPreMatch()

    fun movePlayerOne(direction: Direction): MoveResult? =
        match.movePlayerOne(direction)

    fun movePlayerTwo(direction: Direction): MoveResult? =
        match.movePlayerTwo(direction)

    fun resolveWinner(): MatchWinner? = match.resolveWinner()
}