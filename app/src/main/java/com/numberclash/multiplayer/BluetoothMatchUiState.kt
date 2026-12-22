package com.numberclash.multiplayer

import com.numberclash.game.CardSelectionState
import com.numberclash.game.MatchFinishReason
import com.numberclash.game.MatchPhase
import com.numberclash.game.MatchWinner
import com.numberclash.ui.PlayerBoardUiState

data class BluetoothDeviceUi(
    val name: String,
    val address: String,
)

data class BluetoothLobbyUiState(
    val status: String = "Not connected",
    val isHost: Boolean = false,
    val isConnected: Boolean = false,
    val localName: String = "Player",
    val remoteName: String? = null,
    val hostReady: Boolean = false,
    val clientReady: Boolean = false,
    val discoveredDevices: List<BluetoothDeviceUi> = emptyList(),
    val showMatch: Boolean = false,
)

data class BluetoothMatchUiState(
    /** True on the phone that created the room. */
    val isHost: Boolean,
    val opponentName: String,
    val phase: MatchPhase,
    val remainingSeconds: Int,
    /** Player 1 / host — always blue in UI. */
    val hostBoard: PlayerBoardUiState,
    /** Player 2 / guest — always red in UI. */
    val guestBoard: PlayerBoardUiState,
    val cardSelection: CardSelectionState?,
    val canPickCard: Boolean,
    val winner: MatchWinner?,
    val finishReason: MatchFinishReason?,
    val statusLine: String,
    val timedEventBanner: String? = null,
)