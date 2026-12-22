package com.numberclash.ui

import com.numberclash.game.MatchWinner

sealed interface MatchEndPresentation {
    data object LocalSameDevice : MatchEndPresentation

    data class Bluetooth(
        val isHost: Boolean,
        val opponentName: String,
    ) : MatchEndPresentation
}

enum class MatchEndOutcome {
    Victory,
    Defeat,
    Draw,
    Neutral,
}

fun resolveMatchEndOutcome(
    winner: MatchWinner?,
    presentation: MatchEndPresentation,
): MatchEndOutcome {
    if (winner == null) return MatchEndOutcome.Neutral
    return when (presentation) {
        MatchEndPresentation.LocalSameDevice -> when (winner) {
            MatchWinner.Draw -> MatchEndOutcome.Draw
            else -> MatchEndOutcome.Neutral
        }
        is MatchEndPresentation.Bluetooth -> when (winner) {
            MatchWinner.Draw -> MatchEndOutcome.Draw
            MatchWinner.PlayerOne -> if (presentation.isHost) MatchEndOutcome.Victory else MatchEndOutcome.Defeat
            MatchWinner.PlayerTwo -> if (presentation.isHost) MatchEndOutcome.Defeat else MatchEndOutcome.Victory
        }
    }
}