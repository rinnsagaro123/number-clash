package com.numberclash.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.numberclash.game.CardSelectionState
import com.numberclash.game.CardType
import com.numberclash.game.Direction
import com.numberclash.game.GameManager
import com.numberclash.game.MatchFinishReason
import com.numberclash.game.MatchPhase
import com.numberclash.game.MatchWinner
import com.numberclash.game.PlayerSlot
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class ActiveEffectUi(
    val label: String,
    val secondsLeft: Int?,
)

data class PlayerBoardUiState(
    val cells: List<List<Int>>,
    val score: Int,
    val highestTile: Int,
    val canMove: Boolean,
    val inventory: List<CardType>,
    val activeEffects: List<ActiveEffectUi>,
    val frozen: Boolean,
    val confused: Boolean,
)

data class MatchUiState(
    val phase: MatchPhase,
    val remainingSeconds: Int,
    val playerOne: PlayerBoardUiState,
    val playerTwo: PlayerBoardUiState,
    val winner: MatchWinner?,
    val finishReason: MatchFinishReason?,
    val cardSelection: CardSelectionState?,
)

class GameViewModel : ViewModel() {
    private val gameManager = GameManager()

    var uiState by mutableStateOf(buildUiState())
        private set

    private var matchTicker: Job? = null

    fun onPlayerOneMove(direction: Direction) {
        gameManager.movePlayerOne(direction) ?: return
        uiState = buildUiState()
    }

    fun onPlayerTwoMove(direction: Direction) {
        gameManager.movePlayerTwo(direction) ?: return
        uiState = buildUiState()
    }

    fun onSelectCard(card: CardType) {
        gameManager.selectOfferedCard(card)
        uiState = buildUiState()
    }

    fun onActivatePlayerOneCard(card: CardType) {
        if (gameManager.activateCard(PlayerSlot.One, card)) {
            uiState = buildUiState()
        }
    }

    fun onActivatePlayerTwoCard(card: CardType) {
        if (gameManager.activateCard(PlayerSlot.Two, card)) {
            uiState = buildUiState()
        }
    }

    fun startMatch() {
        gameManager.startMatch()
        uiState = buildUiState()
        startMatchTicker()
    }

    fun returnToPreMatch() {
        stopMatchTicker()
        gameManager.returnToPreMatch()
        uiState = buildUiState()
    }

    fun playAgain() {
        startMatch()
    }

    private fun startMatchTicker() {
        stopMatchTicker()
        matchTicker = viewModelScope.launch {
            while (isActive && gameManager.phase in tickerPhases) {
                delay(1_000)
                gameManager.tickSecond()
                uiState = buildUiState()
            }
        }
    }

    private fun stopMatchTicker() {
        matchTicker?.cancel()
        matchTicker = null
    }

    override fun onCleared() {
        stopMatchTicker()
        super.onCleared()
    }

    private fun buildUiState(): MatchUiState {
        return MatchUiState(
            phase = gameManager.phase,
            remainingSeconds = gameManager.remainingSeconds,
            playerOne = buildPlayerUi(PlayerSlot.One),
            playerTwo = buildPlayerUi(PlayerSlot.Two),
            winner = gameManager.resolveWinner(),
            finishReason = gameManager.finishReason,
            cardSelection = gameManager.cardSelection,
        )
    }

    private fun buildPlayerUi(player: PlayerSlot): PlayerBoardUiState {
        val board = when (player) {
            PlayerSlot.One -> gameManager.session.playerOneBoard
            PlayerSlot.Two -> gameManager.session.playerTwoBoard
        }
        val grid = board.snapshot().map { row -> row.toList() }
        return PlayerBoardUiState(
            cells = grid,
            score = board.score,
            highestTile = board.highestTile(),
            canMove = board.canMove(),
            inventory = gameManager.inventory(player),
            activeEffects = gameManager.activeEffects(player).map {
                ActiveEffectUi(it.label, it.secondsLeft)
            },
            frozen = gameManager.isFrozen(player),
            confused = gameManager.isConfused(player),
        )
    }

    companion object {
        private val tickerPhases = setOf(MatchPhase.Running, MatchPhase.CardSelection)
    }
}