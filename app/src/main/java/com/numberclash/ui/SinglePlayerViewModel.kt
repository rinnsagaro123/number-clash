package com.numberclash.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.numberclash.game.CardType
import com.numberclash.game.Direction
import com.numberclash.game.MatchFinishReason
import com.numberclash.game.MatchPhase
import com.numberclash.game.MoveResult
import com.numberclash.game.SinglePlayerMatch
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class SinglePlayerUiState(
    val phase: MatchPhase,
    val elapsedSeconds: Int,
    val board: PlayerBoardUiState,
    val finishReason: MatchFinishReason?,
    val cardSelection: com.numberclash.game.CardSelectionState?,
    val feedback: GameUiFeedback? = null,
    val mysteryHint: String = "",
    val timedEventBanner: String? = null,
    val bestScore: Int = 0,
    val isNewBest: Boolean = false,
)

class SinglePlayerViewModel(
    application: Application,
) : AndroidViewModel(application) {
    private val match = SinglePlayerMatch()
    private val prefs = application.getSharedPreferences(PREFS_NAME, 0)

    var uiState by mutableStateOf(buildUiState())
        private set

    private var matchTicker: Job? = null

    fun onMove(direction: Direction): Boolean {
        val result = match.move(direction) ?: return false
        uiState = buildUiState(moveFeedback(result))
        return true
    }

    fun clearFeedback() {
        if (uiState.feedback != null) {
            uiState = uiState.copy(feedback = null)
        }
    }

    fun onSelectCard(card: CardType) {
        match.selectOfferedCard(card)
        uiState = buildUiState()
    }

    fun startMatch() {
        match.startMatch()
        uiState = buildUiState(isNewBest = false)
        startMatchTicker()
    }

    fun returnToPreMatch() {
        stopMatchTicker()
        match.returnToPreMatch()
        uiState = buildUiState(isNewBest = false)
    }

    fun playAgain() {
        startMatch()
    }

    private fun startMatchTicker() {
        stopMatchTicker()
        matchTicker = viewModelScope.launch {
            while (isActive && match.phase in tickerPhases) {
                delay(1_000)
                match.tickSecond()
                val finished = match.phase == MatchPhase.Finished
                uiState = if (finished) {
                    buildUiStateWithBest()
                } else {
                    buildUiState()
                }
            }
        }
    }

    private fun buildUiStateWithBest(): SinglePlayerUiState {
        val score = match.finalScore()
        val previousBest = prefs.getInt(KEY_BEST_SCORE, 0)
        val isNewBest = score > previousBest
        if (isNewBest) {
            prefs.edit().putInt(KEY_BEST_SCORE, score).apply()
        }
        return buildUiState(isNewBest = isNewBest).copy(bestScore = maxOf(score, previousBest))
    }

    private fun stopMatchTicker() {
        matchTicker?.cancel()
        matchTicker = null
    }

    override fun onCleared() {
        stopMatchTicker()
        super.onCleared()
    }

    private fun moveFeedback(result: MoveResult): GameUiFeedback? =
        feedbackFromMove(result) ?: revealFeedback()

    private fun revealFeedback(): GameUiFeedback? {
        val tier = match.takeMilestoneReveal() ?: return null
        return GameUiFeedback(
            nonce = System.nanoTime(),
            kind = FeedbackKind.Milestone,
            message = "Secret tier $tier — pick a boost!",
        )
    }

    private fun buildUiState(
        feedback: GameUiFeedback? = null,
        isNewBest: Boolean = false,
    ): SinglePlayerUiState {
        val grid = match.board.snapshot().map { row -> row.toList() }
        val running = match.phase == MatchPhase.Running || match.phase == MatchPhase.CardSelection
        return SinglePlayerUiState(
            phase = match.phase,
            elapsedSeconds = match.elapsedSeconds,
            board = PlayerBoardUiState(
                cells = grid,
                score = match.board.score,
                highestTile = match.board.highestTile(),
                canMove = match.board.canMove(),
                inventory = emptyList(),
                activeEffects = match.abilities.snapshots(com.numberclash.game.PlayerSlot.One).map {
                    ActiveEffectUi(it.label, it.secondsLeft)
                },
                frozen = match.abilities.isFrozen(com.numberclash.game.PlayerSlot.One),
                confused = match.abilities.isConfused(com.numberclash.game.PlayerSlot.One),
            ),
            finishReason = match.finishReason,
            cardSelection = match.cardSelection,
            feedback = feedback,
            mysteryHint = if (running) match.mysteryHintLine() else "",
            timedEventBanner = match.timedEventBanner,
            bestScore = prefs.getInt(KEY_BEST_SCORE, 0),
            isNewBest = isNewBest,
        )
    }

    private fun feedbackFromMove(result: MoveResult): GameUiFeedback? {
        if (!result.moved) return null
        val nonce = System.nanoTime()
        if (result.mysteryGiftsMerged > 0) {
            return GameUiFeedback(
                nonce = nonce,
                kind = FeedbackKind.Milestone,
                message = "Mystery ? merged — boost pick!",
            )
        }
        if (result.newMilestoneValues.isNotEmpty()) {
            return GameUiFeedback(
                nonce = nonce,
                kind = FeedbackKind.Milestone,
                message = "Secret tier reached — pick a boost!",
            )
        }
        if (result.scoreGained >= 64) {
            return GameUiFeedback(
                nonce = nonce,
                kind = FeedbackKind.BigMerge,
                message = "+${result.scoreGained} · Big merge!",
            )
        }
        if (result.scoreGained > 0) {
            return GameUiFeedback(
                nonce = nonce,
                kind = FeedbackKind.Merge,
                message = "+${result.scoreGained}",
            )
        }
        return null
    }

    companion object {
        private const val PREFS_NAME = "number_clash"
        private const val KEY_BEST_SCORE = "solo_best_score"
        private val tickerPhases = setOf(MatchPhase.Running, MatchPhase.CardSelection)

        fun factory(application: Application) = viewModelFactory {
            initializer { SinglePlayerViewModel(application) }
        }
    }
}