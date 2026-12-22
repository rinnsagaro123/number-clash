package com.numberclash.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.numberclash.game.GameConfig
import com.numberclash.game.MatchFinishReason
import com.numberclash.game.MatchWinner

private val Background = NumberClashBackground
private val PlayerOneAccent = Color(0xFF3D7CFF)
private val PlayerTwoAccent = Color(0xFFFF3D5C)

@Composable
fun MatchStartScreen(
    onStartMatch: () -> Unit,
    onBluetoothPlay: (() -> Unit)? = null,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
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
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "2 players · 2 boards · 2 minutes",
            color = Color.White.copy(alpha = 0.7f),
            fontSize = 16.sp,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(32.dp))
        Text(
            text = "Reach milestones first to pick a card — it activates right away. Boosts help you; attacks disrupt your opponent. Highest score wins when time is up.",
            color = Color.White.copy(alpha = 0.65f),
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp),
        )
        Spacer(modifier = Modifier.height(40.dp))
        Button(
            onClick = onStartMatch,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = PlayerOneAccent),
        ) {
            Text(
                text = "Same device · practice (${GameConfig.MATCH_DURATION_SECONDS / 60}:00)",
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
) {
    val winner = state.winner
    val headline = when (winner) {
        MatchWinner.PlayerOne -> "Player 1 wins!"
        MatchWinner.PlayerTwo -> "Player 2 wins!"
        MatchWinner.Draw -> "Draw!"
        null -> "Match over"
    }
    val headlineColor = when (winner) {
        MatchWinner.PlayerOne -> PlayerOneAccent
        MatchWinner.PlayerTwo -> PlayerTwoAccent
        MatchWinner.Draw, null -> Color.White
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = endScreenSubtitle(state.finishReason),
            color = Color.White.copy(alpha = 0.6f),
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = headline,
            color = headlineColor,
            fontWeight = FontWeight.Bold,
            fontSize = 28.sp,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(24.dp))
        ScoreLine("Player 1", state.playerOne.score, PlayerOneAccent, winner == MatchWinner.PlayerOne)
        Spacer(modifier = Modifier.height(8.dp))
        ScoreLine("Player 2", state.playerTwo.score, PlayerTwoAccent, winner == MatchWinner.PlayerTwo)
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

private fun endScreenSubtitle(reason: MatchFinishReason?): String {
    return when (reason) {
        MatchFinishReason.NeverMoved -> "A player never moved"
        MatchFinishReason.BoardLocked -> "A player ran out of moves"
        MatchFinishReason.BothBoardsLocked -> "Both boards are full"
        MatchFinishReason.TimeExpired, null -> "Time's up"
    }
}

@Composable
private fun ScoreLine(label: String, score: Int, accent: Color, isWinner: Boolean) {
    Text(
        text = buildString {
            append(label)
            append(": ")
            append(score)
            if (isWinner) append("  ★")
        },
        color = if (isWinner) accent else Color.White.copy(alpha = 0.85f),
        fontWeight = if (isWinner) FontWeight.Bold else FontWeight.Normal,
        fontSize = 18.sp,
    )
}