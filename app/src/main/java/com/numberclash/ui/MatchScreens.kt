package com.numberclash.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.numberclash.game.GameConfig
import com.numberclash.game.MatchFinishReason
import com.numberclash.game.MatchWinner
import com.numberclash.ui.audio.GameSound
import com.numberclash.ui.audio.LocalGameAudio
import com.numberclash.ui.audio.playOrSkip
import com.numberclash.ui.components.AnimatedScoreText

private val PlayerOneAccent = Color(0xFF3D7CFF)
private val PlayerTwoAccent = Color(0xFFFF3D5C)

@Composable
fun MatchStartScreen(
    onSinglePlayer: () -> Unit,
    onBluetoothPlay: (() -> Unit)? = null,
    singlePlayerOnly: Boolean = false,
) {
    val titleAlpha by animateFloatAsState(1f, tween(700), label = "title")
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "NUMBER CLASH",
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 32.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.alpha(titleAlpha),
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = if (singlePlayerOnly) {
                "Single player · chase your best score"
            } else {
                "Solo score attack or Bluetooth 1v1"
            },
            color = Color.White.copy(alpha = 0.7f),
            fontSize = 16.sp,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(32.dp))
        Text(
            text = if (singlePlayerOnly) {
                "Unlimited run until the board locks. Boost pick every 30s play time. Surprise every 60s. No attack cards."
            } else {
                "Solo: unlimited score chase until stuck. Bluetooth: 2:00 PvP with secret tiers and clock events."
            },
            color = Color.White.copy(alpha = 0.65f),
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp),
        )
        Spacer(modifier = Modifier.height(40.dp))
        Button(
            onClick = onSinglePlayer,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = PlayerOneAccent),
        ) {
            Text(
                text = "Single player · unlimited",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                modifier = Modifier.padding(vertical = 4.dp),
            )
        }
        if (onBluetoothPlay != null) {
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onBluetoothPlay,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PlayerTwoAccent),
            ) {
                Text(
                    text = "Bluetooth 1v1 (two phones)",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    modifier = Modifier.padding(vertical = 4.dp),
                )
            }
        }
    }
}

@Composable
fun MatchEndScreen(
    state: MatchUiState,
    onPlayAgain: () -> Unit,
    onMainMenu: () -> Unit,
    presentation: MatchEndPresentation = MatchEndPresentation.LocalSameDevice,
) {
    val audio = LocalGameAudio.current
    val outcome = resolveMatchEndOutcome(state.winner, presentation)
    val entered by animateFloatAsState(1f, tween(650, easing = FastOutSlowInEasing), label = "enter")
    val glow = rememberInfiniteTransition(label = "glow")
    val pulse by glow.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(1_200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse",
    )

    LaunchedEffect(state.phase, outcome) {
        when (outcome) {
            MatchEndOutcome.Victory -> audio.playOrSkip(GameSound.Victory)
            MatchEndOutcome.Defeat -> audio.playOrSkip(GameSound.Defeat)
            MatchEndOutcome.Draw -> audio.playOrSkip(GameSound.Draw)
            MatchEndOutcome.Neutral -> audio.playOrSkip(GameSound.Draw)
        }
    }

    val (headline, headlineColor, badge) = headlineFor(outcome, state.winner, presentation)
    val backdrop = when (outcome) {
        MatchEndOutcome.Victory -> Brush.verticalGradient(
            listOf(Color(0xFF1A3D2E), NumberClashBackground, NumberClashBackground),
        )
        MatchEndOutcome.Defeat -> Brush.verticalGradient(
            listOf(Color(0xFF3D1A22), NumberClashBackground, NumberClashBackground),
        )
        MatchEndOutcome.Draw -> Brush.verticalGradient(
            listOf(Color(0xFF2A2F3D), NumberClashBackground, NumberClashBackground),
        )
        MatchEndOutcome.Neutral -> Brush.verticalGradient(
            listOf(Color(0xFF1A2438), NumberClashBackground, NumberClashBackground),
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backdrop)
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .scale(0.92f + entered * 0.08f)
                .alpha(entered),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            if (badge.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .size((72 * pulse).dp)
                        .background(headlineColor.copy(alpha = 0.2f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(badge, fontSize = 32.sp)
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
            Text(
                text = endScreenSubtitle(state.finishReason),
                color = Color.White.copy(alpha = 0.55f),
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = headline,
                color = headlineColor,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 34.sp,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(28.dp))
            EndScoreCard(
                presentation = presentation,
                state = state,
                outcome = outcome,
            )
            Spacer(modifier = Modifier.height(40.dp))
            Button(
                onClick = onPlayAgain,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PlayerOneAccent),
            ) {
                Text("Play again", fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 4.dp))
            }
            Spacer(modifier = Modifier.height(12.dp))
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
}

@Composable
private fun EndScoreCard(
    presentation: MatchEndPresentation,
    state: MatchUiState,
    outcome: MatchEndOutcome,
) {
    val playerOneLabel: String
    val playerTwoLabel: String
    when (presentation) {
        MatchEndPresentation.LocalSameDevice -> {
            playerOneLabel = "Player 1"
            playerTwoLabel = "Player 2"
        }
        is MatchEndPresentation.Bluetooth -> {
            if (presentation.isHost) {
                playerOneLabel = "You"
                playerTwoLabel = presentation.opponentName.ifBlank { "Opponent" }
            } else {
                playerOneLabel = "Host"
                playerTwoLabel = "You"
            }
        }
    }
    val p1Winner = state.winner == MatchWinner.PlayerOne
    val p2Winner = state.winner == MatchWinner.PlayerTwo
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White.copy(alpha = 0.06f), RoundedCornerShape(16.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        EndScoreLine(playerOneLabel, state.playerOne.score, PlayerOneAccent, p1Winner, outcome)
        EndScoreLine(playerTwoLabel, state.playerTwo.score, PlayerTwoAccent, p2Winner, outcome)
    }
}

@Composable
private fun EndScoreLine(
    label: String,
    score: Int,
    accent: Color,
    isWinner: Boolean,
    outcome: MatchEndOutcome,
) {
    RowScore(
        label = label,
        score = score,
        accent = accent,
        highlight = isWinner && outcome != MatchEndOutcome.Draw,
    )
}

@Composable
private fun RowScore(label: String, score: Int, accent: Color, highlight: Boolean) {
    androidx.compose.foundation.layout.Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = buildString {
                append(label)
                if (highlight) append("  ★")
            },
            color = if (highlight) accent else Color.White.copy(alpha = 0.85f),
            fontWeight = if (highlight) FontWeight.Bold else FontWeight.Medium,
            fontSize = 18.sp,
        )
        AnimatedScoreText(
            score = score,
            color = if (highlight) accent else Color.White.copy(alpha = 0.9f),
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

private fun headlineFor(
    outcome: MatchEndOutcome,
    winner: MatchWinner?,
    presentation: MatchEndPresentation,
): Triple<String, Color, String> {
    return when (outcome) {
        MatchEndOutcome.Victory -> Triple("Victory!", Color(0xFF5EE89A), "🏆")
        MatchEndOutcome.Defeat -> Triple("Defeat", Color(0xFFFF6B88), "💔")
        MatchEndOutcome.Draw -> Triple("Draw", Color.White, "🤝")
        MatchEndOutcome.Neutral -> {
            val headline = when (winner) {
                MatchWinner.PlayerOne -> "Player 1 wins!"
                MatchWinner.PlayerTwo -> "Player 2 wins!"
                MatchWinner.Draw, null -> "Match over"
            }
            val color = when (winner) {
                MatchWinner.PlayerOne -> PlayerOneAccent
                MatchWinner.PlayerTwo -> PlayerTwoAccent
                MatchWinner.Draw, null -> Color.White
            }
            val badge = if (winner == MatchWinner.Draw) "🤝" else "★"
            Triple(headline, color, badge)
        }
    }
}

private fun endScreenSubtitle(reason: MatchFinishReason?): String {
    return when (reason) {
        MatchFinishReason.NeverMoved -> "A player never moved"
        MatchFinishReason.BoardLocked -> "A player ran out of moves"
        MatchFinishReason.BothBoardsLocked -> "Both boards are full"
        MatchFinishReason.TimeExpired, null -> "Time's up"
    }
}