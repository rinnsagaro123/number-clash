package com.numberclash.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.numberclash.ui.FeedbackKind
import com.numberclash.ui.GameUiFeedback
import com.numberclash.ui.audio.GameSound
import com.numberclash.ui.audio.LocalGameAudio
import com.numberclash.ui.audio.playOrSkip
import kotlinx.coroutines.delay

@Composable
fun PlayerFeedbackToast(
    feedback: GameUiFeedback?,
    onConsumed: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val audio = LocalGameAudio.current
    val visible = feedback != null

    LaunchedEffect(feedback?.nonce) {
        val item = feedback ?: return@LaunchedEffect
        if (item.kind == FeedbackKind.Milestone) {
            audio.playOrSkip(GameSound.Milestone)
        }
        delay(1_400)
        onConsumed()
    }

    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn() + slideInVertically { -it / 2 },
            exit = fadeOut() + slideOutVertically { -it / 2 },
        ) {
            val accent = when (feedback?.kind) {
                FeedbackKind.Milestone -> Color(0xFFFFB84D)
                FeedbackKind.BigMerge -> Color(0xFF7CFF9E)
                FeedbackKind.Merge -> Color(0xFF3D7CFF)
                FeedbackKind.Move, null -> Color(0xFF6B7A99)
            }
            Text(
                text = feedback?.message.orEmpty(),
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .padding(top = 4.dp)
                    .background(accent.copy(alpha = 0.92f), RoundedCornerShape(20.dp))
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }
    }
}