package com.numberclash.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.numberclash.game.Direction
import com.numberclash.game.GameManager
import com.numberclash.game.MatchFinishReason
import com.numberclash.game.MatchPhase
import com.numberclash.game.MatchWinner
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class PlayerBoardUiState(
    val cells: List<List<Int>>,
    val score: Int,
    val highestTile: Int,
    val canMove: Boolean,
)

data class MatchUiState(
    val phase: MatchPhase,
    val remainingSeconds: Int,
    val playerOne: PlayerBoardUiState,
    val playerTwo: PlayerBoardUiState,
    val winner: MatchWinner?,
    val finishReason: MatchFinishReason?,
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
            while (isActive && gameManager.phase == MatchPhase.Running) {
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
        val p1 = gameManager.session.playerOneBoard
        val p2 = gameManager.session.playerTwoBoard
        return MatchUiState(
            phase = gameManager.phase,
            remainingSeconds = gameManager.remainingSeconds,
            playerOne = p1.toUi(),
            playerTwo = p2.toUi(),
            winner = gameManager.resolveWinner(),
            finishReason = gameManager.finishReason,
        )
    }

    private fun com.numberclash.game.BoardManager.toUi(): PlayerBoardUiState {
        val grid = snapshot().map { row -> row.toList() }
        return PlayerBoardUiState(
            cells = grid,
            score = score,
            highestTile = highestTile(),
            canMove = canMove(),
        )
    }
}