package com.numberclash.ui.audio

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext

enum class GameSound {
    Move,
    Merge,
    BigMerge,
    Milestone,
    Victory,
    Defeat,
    Draw,
    Invalid,
    TimedEvent,
}

class GameAudio(context: Context) {
    private val toneGenerator = ToneGenerator(AudioManager.STREAM_MUSIC, 72)

    var enabled: Boolean = true

    fun play(sound: GameSound) {
        if (!enabled) return
        val tone: Int
        val durationMs: Int
        when (sound) {
            GameSound.Move -> {
                tone = ToneGenerator.TONE_DTMF_1
                durationMs = 35
            }
            GameSound.Merge -> {
                tone = ToneGenerator.TONE_DTMF_6
                durationMs = 55
            }
            GameSound.BigMerge -> {
                tone = ToneGenerator.TONE_DTMF_9
                durationMs = 85
            }
            GameSound.Milestone -> {
                tone = ToneGenerator.TONE_CDMA_CONFIRM
                durationMs = 120
            }
            GameSound.Victory -> {
                tone = ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD
                durationMs = 180
            }
            GameSound.Defeat -> {
                tone = ToneGenerator.TONE_CDMA_SOFT_ERROR_LITE
                durationMs = 150
            }
            GameSound.Draw -> {
                tone = ToneGenerator.TONE_CDMA_CALLDROP_LITE
                durationMs = 140
            }
            GameSound.Invalid -> {
                tone = ToneGenerator.TONE_PROP_NACK
                durationMs = 40
            }
            GameSound.TimedEvent -> {
                tone = ToneGenerator.TONE_CDMA_ALERT_NETWORK_LITE
                durationMs = 100
            }
        }
        toneGenerator.startTone(tone, durationMs)
    }

    fun release() {
        toneGenerator.release()
    }
}

val LocalGameAudio = staticCompositionLocalOf<GameAudio?> { null }

@Composable
fun RememberGameAudio(): GameAudio {
    val context = LocalContext.current
    val audio = remember { GameAudio(context.applicationContext) }
    DisposableEffect(audio) {
        onDispose { audio.release() }
    }
    return audio
}

fun GameAudio?.playOrSkip(sound: GameSound) {
    this?.play(sound)
}