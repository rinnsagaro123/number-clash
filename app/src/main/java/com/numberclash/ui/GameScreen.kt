package com.numberclash.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.numberclash.game.CardCategory
import com.numberclash.game.CardType
import com.numberclash.game.Direction
import com.numberclash.game.MatchPhase
import com.numberclash.ui.audio.GameSound
import com.numberclash.ui.audio.LocalGameAudio
import com.numberclash.ui.audio.playOrSkip
import com.numberclash.ui.components.AnimatedScoreText
import com.numberclash.ui.components.BoardFeedbackEffect
import com.numberclash.ui.components.NumberClashBoard
import com.numberclash.ui.components.PlayerFeedbackToast
import com.numberclash.ui.components.TimedEventFeedbackEffect

private val Background = NumberClashBackground
private val PlayerOneAccent = Color(0xFF3D7CFF)
private val PlayerTwoAccent = Color(0xFFFF3D5C)

@Composable
fun GameScreen(
    state: MatchUiState,
    onPlayerOneMove: (Direction) -> Boolean,
    onPlayerTwoMove: (Direction) -> Boolean,
    onStartMatch: () -> Unit,
    onPlayAgain: () -> Unit,
    onMainMenu: () -> Unit,
    onSelectCard: (CardType) -> Unit,
    onPlayerOneActivateCard: (CardType) -> Unit,
    onPlayerTwoActivateCard: (CardType) -> Unit,
    onClearFeedback: () -> Unit,
) {
    when (state.phase) {
        MatchPhase.PreMatch -> MatchStartScreen(
            onSinglePlayer = onStartMatch,
            onBluetoothPlay = null,
        )
        MatchPhase.Running, MatchPhase.CardSelection -> Box(Modifier.fillMaxSize()) {
            TimedEventFeedbackEffect(state.timedEventBanner)
            ActiveMatchScreen(
                state = state,
                boardsPaused = state.phase == MatchPhase.CardSelection,
                onPlayerOneMove = onPlayerOneMove,
                onPlayerTwoMove = onPlayerTwoMove,
                onPlayerOneActivateCard = onPlayerOneActivateCard,
                onPlayerTwoActivateCard = onPlayerTwoActivateCard,
            )
            PlayerFeedbackToast(
                feedback = state.feedback,
                onConsumed = onClearFeedback,
            )
            state.cardSelection?.let { selection ->
                CardSelectionOverlay(state = selection, onPickCard = onSelectCard)
            }
        }
        MatchPhase.Finished -> MatchEndScreen(
            state = state,
            onPlayAgain = onPlayAgain,
            onMainMenu = onMainMenu,
        )
    }
}

@Composable
private fun ActiveMatchScreen(
    state: MatchUiState,
    boardsPaused: Boolean,
    onPlayerOneMove: (Direction) -> Boolean,
    onPlayerTwoMove: (Direction) -> Boolean,
    onPlayerOneActivateCard: (CardType) -> Unit,
    onPlayerTwoActivateCard: (CardType) -> Unit,
) {
    val p1Leading = state.playerOne.score > state.playerTwo.score
    val p2Leading = state.playerTwo.score > state.playerOne.score

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        MatchHud(
            remainingSeconds = state.remainingSeconds,
            playerOneScore = state.playerOne.score,
            playerTwoScore = state.playerTwo.score,
            playerOneLeading = p1Leading,
            playerTwoLeading = p2Leading,
            paused = boardsPaused,
        )
        if (state.cardMysteryHint.isNotBlank()) {
            Text(
                state.cardMysteryHint,
                color = Color(0xFFFFB84D).copy(alpha = 0.9f),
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
                fontSize = 12.sp,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
        }

        PlayerSection(
            title = "Player 1",
            accent = PlayerOneAccent,
            board = state.playerOne,
            isLeading = p1Leading,
            inputEnabled = !boardsPaused && !state.playerOne.frozen,
            onMove = onPlayerOneMove,
            onActivateCard = onPlayerOneActivateCard,
        )

        PlayerSection(
            title = "Player 2",
            accent = PlayerTwoAccent,
            board = state.playerTwo,
            isLeading = p2Leading,
            inputEnabled = !boardsPaused && !state.playerTwo.frozen,
            onMove = onPlayerTwoMove,
            onActivateCard = onPlayerTwoActivateCard,
        )
    }
}

@Composable
private fun MatchHud(
    remainingSeconds: Int,
    playerOneScore: Int,
    playerTwoScore: Int,
    playerOneLeading: Boolean,
    playerTwoLeading: Boolean,
    paused: Boolean,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = "NUMBER CLASH",
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
        )
        Text(
            text = if (paused) formatMatchTime(remainingSeconds) + " · PAUSED" else formatMatchTime(remainingSeconds),
            color = if (remainingSeconds <= 10) Color(0xFFFFB84D) else Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 26.sp,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HudScore("P1", playerOneScore, PlayerOneAccent, playerOneLeading)
            Text("VS", color = Color.White.copy(alpha = 0.5f), fontWeight = FontWeight.Bold)
            HudScore("P2", playerTwoScore, PlayerTwoAccent, playerTwoLeading)
        }
    }
}

@Composable
private fun HudScore(label: String, score: Int, accent: Color, leading: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = "$label ",
            color = accent,
            fontWeight = if (leading) FontWeight.Bold else FontWeight.SemiBold,
            fontSize = if (leading) 18.sp else 16.sp,
        )
        AnimatedScoreText(
            score = score,
            color = accent,
            fontWeight = if (leading) FontWeight.Bold else FontWeight.SemiBold,
            fontSize = if (leading) 18.sp else 16.sp,
        )
    }
}

private fun formatMatchTime(seconds: Int): String {
    val m = seconds / 60
    val s = seconds % 60
    return "%d:%02d".format(m, s)
}

@Composable
private fun PlayerSection(
    title: String,
    accent: Color,
    board: PlayerBoardUiState,
    isLeading: Boolean,
    inputEnabled: Boolean,
    onMove: (Direction) -> Boolean,
    onActivateCard: (CardType) -> Unit,
) {
    val audio = LocalGameAudio.current
    val handleMove: (Direction) -> Unit = { direction ->
        if (!onMove(direction)) {
            audio.playOrSkip(GameSound.Invalid)
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        BoardFeedbackEffect(cells = board.cells, enabled = inputEnabled)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = buildString {
                    append(if (isLeading) "$title · Leading" else title)
                    if (board.frozen) append(" · Frozen")
                    if (board.confused) append(" · Confused")
                },
                color = accent,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
            )
            Text(
                "Best ${board.highestTile}",
                color = Color.White.copy(alpha = 0.75f),
                fontSize = 12.sp,
            )
        }
        if (board.activeEffects.isNotEmpty()) {
            Text(
                text = board.activeEffects.joinToString(" · ") { effect ->
                    effect.secondsLeft?.let { "${effect.label} ${it}s" } ?: effect.label
                },
                color = accent.copy(alpha = 0.85f),
                fontSize = 11.sp,
            )
        }
        if (board.inventory.isNotEmpty()) {
            CardInventoryRow(
                cards = board.inventory,
                accent = accent,
                enabled = inputEnabled,
                onActivate = onActivateCard,
            )
        }
        if (!board.canMove) {
            Text("No moves left", color = accent.copy(alpha = 0.8f), fontSize = 12.sp)
        }
        NumberClashBoard(
            cells = board.cells,
            accent = accent,
            frozen = board.frozen,
            inputEnabled = inputEnabled,
            onMove = handleMove,
        )
    }
}

@Composable
private fun CardInventoryRow(
    cards: List<CardType>,
    accent: Color,
    enabled: Boolean,
    onActivate: (CardType) -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        cards.forEach { card ->
            val chipColor = when (card.category) {
                CardCategory.Boost -> accent
                CardCategory.Attack -> Color(0xFFFFB84D)
            }
            Text(
                text = card.displayName,
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .background(chipColor.copy(alpha = if (enabled) 0.45f else 0.2f), RoundedCornerShape(8.dp))
                    .then(if (enabled) Modifier.clickable { onActivate(card) } else Modifier)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
    }
}
