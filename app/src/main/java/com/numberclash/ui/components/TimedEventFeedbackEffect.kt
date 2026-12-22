package com.numberclash.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalView
import com.numberclash.ui.audio.GameSound
import com.numberclash.ui.audio.LocalGameAudio
import com.numberclash.ui.audio.playOrSkip

@Composable
fun TimedEventFeedbackEffect(timedEventBanner: String?) {
    val audio = LocalGameAudio.current
    val view = LocalView.current
    LaunchedEffect(timedEventBanner) {
        if (timedEventBanner.isNullOrBlank()) return@LaunchedEffect
        audio.playOrSkip(GameSound.TimedEvent)
        view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
    }
}