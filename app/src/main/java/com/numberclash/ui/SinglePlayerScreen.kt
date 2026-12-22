package com.numberclash.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.numberclash.game.Direction
import com.numberclash.game.GameConfig
import com.numberclash.game.MatchFinishReason
import com.numberclash.game.MatchPhase
import com.numberclash.ui.audio.GameSound
import com.numberclash.ui.audio.LocalGameAudio
import com.numberclash.ui.audio.playOrSkip
import com.numberclash.ui.components.AnimatedScoreText
import com.numberclash.ui.components.BoardFeedbackEffect
import com.numberclash.ui.components.NumberClashBoard
import com.numberclash.ui.components.PlayerFeedbackToast
import com.numberclash.ui.components.TimedEventFeedbackEffect

private val Accent = Color(0xFF3D7CFF)

@Composable
fun SinglePlayerScreen(
    state: SinglePlayerUiState,
    onMove: (Direction) -> Boolean,
    onStartMatch: () -> Unit,
    onPlayAgain: () -> Unit,
    onMainMenu: () -> Unit,
    onSelectCard: (com.numberclash.game.CardType) -> Unit,
    onClearFeedback: () -> Unit,
) {
    when (state.phase) {
        MatchPhase.PreMatch -> SinglePlayerStartScreen(
            onStartMatch = onStartMatch,
            onMainMenu = onMainMenu,
        )
        MatchPhase.Running, MatchPhase.CardSelection -> Box(Modifier.fillMaxSize()) {
            TimedEventFeedbackEffect(state.timedEventBanner)
            SoloActiveScreen(
                state = state,
                boardsPaused = state.phase == MatchPhase.CardSelection,
                onMove = onMove,
                onMainMenu = onMainMenu,
            )
            PlayerFeedbackToast(feedback = state.feedback, onConsumed = onClearFeedback)
            state.cardSelection?.let { selection ->
                CardSelectionOverlay(
                    state = selection,
                    onPickCard = onSelectCard,
                    singlePlayer = true,
                )
            }
        }
        MatchPhase.Finished -> SinglePlayerEndScreen(
            state = state,
            onPlayAgain = onPlayAgain,
            onMainMenu = onMainMenu,
        )
    }
}

@Composable
private fun SinglePlayerStartScreen(
    onStartMatch: () -> Unit,
    onMainMenu: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NumberClashBackground)
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            "Solo score attack",
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 26.sp,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            "Unlimited time — play until no moves left. Boost-only cards every 30s — no attacks.",
            color = Color.White.copy(alpha = 0.65f),
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(32.dp))
        Button(
            onClick = onStartMatch,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Accent),
        ) {
            Text("Start run", fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 4.dp))
        }
        Spacer(Modifier.height(12.dp))
        OutlinedButton(
            onClick = onMainMenu,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
        ) {
            Text("Main menu", modifier = Modifier.padding(vertical = 4.dp))
        }
    }
}

@Composable
private fun SoloActiveScreen(
    state: SinglePlayerUiState,
    boardsPaused: Boolean,
    onMove: (Direction) -> Boolean,
    onMainMenu: () -> Unit,
) {
    val audio = LocalGameAudio.current
    val board = state.board
    val inputEnabled = !boardsPaused && !board.frozen
    val handleMove: (Direction) -> Unit = { direction ->
        if (!onMove(direction)) {
            audio.playOrSkip(GameSound.Invalid)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NumberClashBackground)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedButton(
            onClick = onMainMenu,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
        ) {
            Text("Main menu")
        }
        Text(
            "SOLO SCORE ATTACK",
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
        )
        val paused = boardsPaused
        Text(
            text = "Time " + formatTime(state.elapsedSeconds) + if (paused) " · PAUSED" else "",
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 28.sp,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
        )
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            StatChip("Score", board.score)
            StatChip("Best tile", board.highestTile)
            StatChip("Record", state.bestScore)
        }
        if (state.mysteryHint.isNotBlank()) {
            Text(
                state.mysteryHint,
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
        if (board.activeEffects.isNotEmpty()) {
            Text(
                board.activeEffects.joinToString(" · ") { e ->
                    e.secondsLeft?.let { "${e.label} ${it}s" } ?: e.label
                },
                color = Accent.copy(alpha = 0.9f),
                fontSize = 12.sp,
            )
        }
        Spacer(Modifier.weight(1f))
        BoardFeedbackEffect(cells = board.cells, enabled = inputEnabled)
        NumberClashBoard(
            cells = board.cells,
            accent = Accent,
            frozen = board.frozen,
            inputEnabled = inputEnabled,
            onMove = handleMove,
        )
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun StatChip(label: String, value: Int) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp)
        AnimatedScoreText(
            score = value,
            color = Accent,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
fun SinglePlayerEndScreen(
    state: SinglePlayerUiState,
    onPlayAgain: () -> Unit,
    onMainMenu: () -> Unit,
) {
    val subtitle = when (state.finishReason) {
        MatchFinishReason.BoardLocked -> "No moves left — board full"
        else -> "Run over"
    }
  Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NumberClashBackground)
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(subtitle, color = Color.White.copy(alpha = 0.6f), fontSize = 14.sp)
        Spacer(Modifier.height(8.dp))
        Text(
            "Run complete",
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 28.sp,
        )
        Spacer(Modifier.height(20.dp))
        Text(
            "Score ${state.board.score}",
            color = Accent,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 36.sp,
        )
        Text(
            "Highest tile ${state.board.highestTile}",
            color = Color.White.copy(alpha = 0.85f),
            fontSize = 18.sp,
        )
        if (state.isNewBest) {
            Spacer(Modifier.height(8.dp))
            Text("New personal best!", color = Color(0xFF7CFF9E), fontWeight = FontWeight.Bold, fontSize = 16.sp)
        } else if (state.bestScore > 0) {
            Spacer(Modifier.height(8.dp))
            Text("Best score ${state.bestScore}", color = Color.White.copy(alpha = 0.7f), fontSize = 14.sp)
        }
        Spacer(Modifier.height(40.dp))
        Button(
            onClick = onPlayAgain,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Accent),
        ) {
            Text("Play again", fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 4.dp))
        }
        Spacer(Modifier.height(12.dp))
        Button(
            onClick = onMainMenu,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2A3142)),
        ) {
            Text("Main menu")
        }
    }
}

private fun formatTime(seconds: Int): String {
    val m = seconds / 60
    val s = seconds % 60
    return "%d:%02d".format(m, s)
}