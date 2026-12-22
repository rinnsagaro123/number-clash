package com.numberclash.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalView
import com.numberclash.ui.audio.GameSound
import com.numberclash.ui.audio.LocalGameAudio
import com.numberclash.ui.audio.playOrSkip

@Composable
fun BoardFeedbackEffect(
    cells: List<List<Int>>,
    enabled: Boolean,
) {
    val audio = LocalGameAudio.current
    val view = LocalView.current
    var previous by remember { mutableStateOf<List<List<Int>>?>(null) }

    LaunchedEffect(cells, enabled) {
        val prev = previous
        previous = cells
        if (!enabled || prev == null || prev == cells) return@LaunchedEffect

        val feedback = analyzeBoardChange(prev, cells)
        when (feedback) {
            BoardChangeKind.None -> Unit
            BoardChangeKind.Move -> {
                audio.playOrSkip(GameSound.Move)
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            }
            BoardChangeKind.Merge -> {
                audio.playOrSkip(GameSound.Merge)
                view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
            }
            BoardChangeKind.BigMerge -> {
                audio.playOrSkip(GameSound.BigMerge)
                view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            }
        }
    }
}

private enum class BoardChangeKind {
    None,
    Move,
    Merge,
    BigMerge,
}

private fun analyzeBoardChange(
    prev: List<List<Int>>,
    next: List<List<Int>>,
): BoardChangeKind {
    if (prev == next) return BoardChangeKind.None
    val prevMax = prev.flatten().maxOrNull() ?: 0
    val nextMax = next.flatten().maxOrNull() ?: 0
  val sumDelta = next.flatten().sum() - prev.flatten().sum()
    return when {
        nextMax > prevMax -> BoardChangeKind.BigMerge
        sumDelta > 8 -> BoardChangeKind.Merge
        else -> BoardChangeKind.Move
    }
}