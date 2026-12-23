package com.numberclash.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import com.numberclash.game.CardSelectionState
import com.numberclash.game.CardType
import com.numberclash.game.GameConfig
import com.numberclash.game.PlayerSlot

@Composable
fun CardSelectionOverlay(
    state: CardSelectionState,
    onPickCard: (CardType) -> Unit,
    singlePlayer: Boolean = false,
) {
    val accent = when (state.player) {
        PlayerSlot.One -> Color(0xFF3D7CFF)
        PlayerSlot.Two -> Color(0xFFFF3D5C)
    }
    val playerLabel = when {
        singlePlayer -> "You"
        state.player == PlayerSlot.One -> "Player 1"
        else -> "Player 2"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.82f))
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        val headline = when {
            singlePlayer -> "Milestone ${state.milestoneValue} — pick a boost!"
            state.milestoneValue == GameConfig.PVP_SCHEDULED_BOOST_MILESTONE ->
                "30s boost pick — self only!"
            state.milestoneValue in GameConfig.PVP_PERSONAL_MILESTONE_TILES ->
                "Personal milestone ${state.milestoneValue}!"
            else -> "Global race ${state.milestoneValue}!"
        }
        Text(
            text = headline,
            color = accent,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            textAlign = TextAlign.Center,
        )
        if (!singlePlayer && state.milestoneValue != GameConfig.PVP_SCHEDULED_BOOST_MILESTONE) {
            val subtitle = if (state.premiumUnlock) {
                "First to this tier — stronger cards!"
            } else {
                "Opponent reached it first — weaker picks"
            }
            Text(
                text = subtitle,
                color = if (state.premiumUnlock) Color(0xFF7CFF9E) else Color.White.copy(alpha = 0.65f),
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Pick a card · ${state.secondsRemaining}s / ${GameConfig.CARD_SELECTION_SECONDS}s",
            color = Color.White.copy(alpha = 0.85f),
            fontSize = 16.sp,
        )
        Text(
            text = "Your pick activates immediately",
            color = Color.White.copy(alpha = 0.55f),
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(24.dp))
        state.offers.chunked(2).forEach { rowCards ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                rowCards.forEach { card ->
                    CardOfferChip(
                        card = card,
                        accent = accent,
                        modifier = Modifier.weight(1f),
                        onClick = { onPickCard(card) },
                    )
                }
                if (rowCards.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun CardOfferChip(
    card: CardType,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val categoryColor = when (card.category) {
        CardCategory.Boost -> accent
        CardCategory.Attack -> Color(0xFFFFB84D)
    }
    Column(
        modifier = modifier
            .background(categoryColor.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(card.displayName, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        Text(
            card.effectSummary(),
            color = Color.White.copy(alpha = 0.7f),
            fontSize = 11.sp,
            textAlign = TextAlign.Center,
        )
    }
}