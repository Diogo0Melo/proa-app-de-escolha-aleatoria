package com.ogos.apprandomizador.features.fingers.ui

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.ogos.apprandomizador.R
import com.ogos.apprandomizador.core.ui.voice.rememberSpeechPlayer
import kotlin.math.PI
import kotlin.math.sin
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

private const val SAMPLE_RATE = 48_000
private const val NUMBER_START_TIMEOUT_MILLIS = 350L
private const val INSTRUCTION_START_TIMEOUT_MILLIS = 1_000L

@Composable
internal fun FingersAudio(
    viewModel: FingersViewModel,
    soundEnabled: Boolean,
    voiceEnabled: Boolean,
    speechRate: Float
) {
    val player = if (voiceEnabled) rememberSpeechPlayer(speechRate) else null
    val currentPlayer by rememberUpdatedState(player)
    val playEffects by rememberUpdatedState(soundEnabled)
    val instruction = stringResource(R.string.fingers_voice_instruction)
    val numbers = stringArrayResource(R.array.fingers_voice_numbers)
    val lifecycle = LocalLifecycleOwner.current.lifecycle

    LaunchedEffect(viewModel, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            val beep = if (playEffects) createTrack(note(800.0, 80)) else null
            val result = if (playEffects) {
                createTrack(note(1046.5, 120) + note(1568.0, 200))
            } else {
                null
            }
            try {
                viewModel.uiState
                    .map { Triple(it.phase, it.attemptId, it.countdown) }
                    .distinctUntilChanged()
                    .collectLatest { (phase, attemptId, countdown) ->
                        beep?.stop()
                        result?.stop()
                        when (phase) {
                            FingersPhase.Idle -> Unit
                            FingersPhase.Preparing -> {
                                currentPlayer?.speakShort(instruction, INSTRUCTION_START_TIMEOUT_MILLIS)
                                viewModel.onPreparationFinished(attemptId)
                            }
                            FingersPhase.Counting -> {
                                var beepPlayed = false
                                fun playBeep() {
                                    val current = viewModel.uiState.value
                                    if (beepPlayed || !playEffects ||
                                        current.phase != phase || current.attemptId != attemptId ||
                                        current.countdown != countdown
                                    ) return
                                    beepPlayed = true
                                    beep?.playFromStart()
                                }

                                currentPlayer?.speakShort(
                                    numbers[countdown - 1],
                                    NUMBER_START_TIMEOUT_MILLIS,
                                    onStart = ::playBeep
                                )
                                playBeep()
                            }
                            FingersPhase.Revealed -> if (playEffects) result?.playFromStart() else Unit
                        }
                    }
            } finally {
                beep?.release()
                result?.release()
                viewModel.onReset()
            }
        }
    }
}

private fun note(frequency: Double, durationMillis: Int): ShortArray {
    val frames = SAMPLE_RATE * durationMillis / 1_000
    val fadeFrames = SAMPLE_RATE * 8 / 1_000
    return ShortArray(frames) { frame ->
        val envelope = minOf(frame, frames - 1 - frame, fadeFrames).toDouble() / fadeFrames
        val wave = sin(2 * PI * frequency * frame / SAMPLE_RATE)
        (wave * envelope * Short.MAX_VALUE * 0.22).toInt().toShort()
    }
}

private fun createTrack(samples: ShortArray): AudioTrack? {
    val track = try {
        AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setSampleRate(SAMPLE_RATE)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(samples.size * Short.SIZE_BYTES)
            .build()
    } catch (_: UnsupportedOperationException) {
        return null
    }
    if (track.write(samples, 0, samples.size) == samples.size) return track
    track.release()
    return null
}

private fun AudioTrack.playFromStart() {
    if (reloadStaticData() == AudioTrack.SUCCESS) play()
}
