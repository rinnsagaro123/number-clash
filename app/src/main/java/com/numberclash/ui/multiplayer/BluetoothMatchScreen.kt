package com.numberclash.ui.multiplayer

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Alignment
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.numberclash.game.CardType
import com.numberclash.game.Direction
import com.numberclash.game.MatchPhase
import com.numberclash.game.PlayerSlot
import com.numberclash.multiplayer.BluetoothMatchUiState
import com.numberclash.ui.CardSelectionOverlay
import com.numberclash.ui.MatchEndPresentation
import com.numberclash.ui.MatchEndScreen
import com.numberclash.ui.MatchUiState
import com.numberclash.ui.PlayerBoardUiState
import com.numberclash.ui.components.AnimatedScoreText
import com.numberclash.ui.components.BoardFeedbackEffect
import com.numberclash.ui.components.NumberClashBoardSize
import com.numberclash.ui.components.TimedEventFeedbackEffect

private val HostAccent = Color(0xFF3D7CFF)
private val GuestAccent = Color(0xFFFF3D5C)

@Composable
fun BluetoothMatchScreen(
    state: BluetoothMatchUiState,
    onMove: (Direction) -> Unit,
    onSelectCard: (CardType) -> Unit,
    onLeave: () -> Unit,
) {
    when (state.phase) {
        MatchPhase.Finished -> {
            val legacy = MatchUiState(
                phase = state.phase,
                remainingSeconds = state.remainingSeconds,
                playerOne = state.hostBoard,
                playerTwo = state.guestBoard,
                winner = state.winner,
                finishReason = state.finishReason,
                cardSelection = null,
            )
            MatchEndScreen(
                state = legacy,
                onPlayAgain = onLeave,
                onMainMenu = onLeave,
                presentation = MatchEndPresentation.Bluetooth(
                    isHost = state.isHost,
                    opponentName = state.opponentName,
                ),
            )
        }
        else -> Box(Modifier.fillMaxSize()) {
            TimedEventFeedbackEffect(state.timedEventBanner)
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = "NUMBER CLASH",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                )
                if (state.statusLine.isNotBlank()) {
                    Text(
                        state.statusLine,
                        color = Color(0xFFFFB84D),
                        fontSize = 11.sp,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                    )
                }
                state.timedEventBanner?.let { banner ->
                    Text(
                        banner,
                        color = Color(0xFF7CFF9E),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                    )
                }
                val paused = state.phase == MatchPhase.CardSelection
                Text(
                    text = formatTime(state.remainingSeconds) + if (paused) " · PAUSED" else "",
                    color = if (state.remainingSeconds <= 10) Color(0xFFFFB84D) else Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                )
                val inputEnabled = state.phase == MatchPhase.Running
                val yourBoard = if (state.isHost) state.hostBoard else state.guestBoard
                val opponentBoard = if (state.isHost) state.guestBoard else state.hostBoard
                val yourAccent = if (state.isHost) HostAccent else GuestAccent
                val opponentAccent = if (state.isHost) GuestAccent else HostAccent
                val opponentTitle = if (state.isHost) {
                    state.opponentName.ifBlank { "Guest" }
                } else {
                    "Host"
                }
                OpponentMiniBoardSection(
                    title = opponentTitle,
                    accent = opponentAccent,
                    board = opponentBoard,
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    YourBoardSection(
                        accent = yourAccent,
                        board = yourBoard,
                        inputEnabled = inputEnabled,
                        onMove = onMove,
                    )
                }
            }
            state.cardSelection?.let { selection ->
                val mySlot = if (state.isHost) PlayerSlot.One else PlayerSlot.Two
                if (selection.player == mySlot && state.canPickCard) {
                    CardSelectionOverlay(state = selection, onPickCard = onSelectCard)
                } else {
                    WaitingForPickOverlay(selection, state.isHost)
                }
            }
        }
    }
}

@Composable
private fun OpponentMiniBoardSection(
    title: String,
    accent: Color,
    board: PlayerBoardUiState,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = buildString {
                    append("Opponent · ")
                    append(title)
                    if (board.frozen) append(" · Frozen")
                    if (board.confused) append(" · Confused")
                },
                color = accent,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp,
            )
            Text(
                "Score ${board.score}",
                color = Color.White.copy(alpha = 0.75f),
                fontSize = 11.sp,
            )
        }
        if (board.activeEffects.isNotEmpty()) {
            Text(
                board.activeEffects.joinToString(" · ") { e ->
                    e.secondsLeft?.let { "${e.label} ${it}s" } ?: e.label
                },
                color = accent.copy(alpha = 0.75f),
                fontSize = 9.sp,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
        }
        Box(
            Modifier
                .fillMaxWidth()
                .alpha(0.9f),
            contentAlignment = Alignment.Center,
        ) {
            BluetoothGameBoard(
                cells = board.cells,
                accent = accent,
                frozen = false,
                inputEnabled = false,
                onMove = {},
                size = NumberClashBoardSize.Compact,
            )
        }
    }
}

@Composable
private fun YourBoardSection(
    accent: Color,
    board: PlayerBoardUiState,
    inputEnabled: Boolean,
    onMove: (Direction) -> Unit,
) {
    val canSwipe = inputEnabled && !board.frozen
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        BoardFeedbackEffect(cells = board.cells, enabled = canSwipe)
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = buildString {
                    append("Your board")
                    if (board.frozen) append(" · Frozen")
                    if (board.confused) append(" · Confused")
                },
                color = accent,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
            )
            Row {
                Text(
                    "Score ",
                    color = Color.White,
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp,
                )
                AnimatedScoreText(
                    score = board.score,
                    color = Color.White,
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp,
                )
            }
        }
        if (board.activeEffects.isNotEmpty()) {
            Text(
                board.activeEffects.joinToString(" · ") { e ->
                    e.secondsLeft?.let { "${e.label} ${it}s" } ?: e.label
                },
                color = accent.copy(alpha = 0.85f),
                fontSize = 11.sp,
            )
        }
        BluetoothGameBoard(
            cells = board.cells,
            accent = accent,
            frozen = board.frozen,
            inputEnabled = canSwipe,
            onMove = onMove,
            size = NumberClashBoardSize.Full,
        )
    }
}

@Composable
private fun WaitingForPickOverlay(
    selection: com.numberclash.game.CardSelectionState,
    isHost: Boolean,
) {
    val name = when (selection.player) {
        PlayerSlot.One -> if (isHost) "Host" else "Host"
        PlayerSlot.Two -> if (isHost) "Guest" else "You"
    }
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.75f)),
        contentAlignment = androidx.compose.ui.Alignment.Center,
    ) {
        Text(
            "$name choosing a card… ${selection.secondsRemaining}s",
            color = Color.White,
            fontSize = 16.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(24.dp),
        )
    }
}

private fun formatTime(seconds: Int): String {
    val m = seconds / 60
    val s = seconds % 60
    return "%d:%02d".format(m, s)
}