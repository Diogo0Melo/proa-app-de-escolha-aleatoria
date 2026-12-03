package com.ogos.apprandomizador.core.ui.voice

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import java.util.Locale
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withTimeoutOrNull

data class SpeechState(val available: Boolean = false, val speaking: Boolean = false)

/**
 * Narração por TextToSpeech do sistema. [state] informa se há voz pt-BR disponível e se
 * algo está sendo lido. Use [release] ao sair da tela para liberar o motor de voz.
 */
class SpeechPlayer(context: Context, private val locale: Locale = Locale.forLanguageTag("pt-BR")) {
    private val _state = MutableStateFlow(SpeechState())
    val state: StateFlow<SpeechState> = _state.asStateFlow()

    private var engine: TextToSpeech? = null
    private var lastUtteranceId: String? = null
    private var released = false
    private var speechRate: Float = 1.0f
    private var nextUtteranceId = 0L

    private enum class PlaybackEvent { Started, Finished }
    private class Playback(val id: String) {
        val events = Channel<PlaybackEvent>(Channel.UNLIMITED)
    }

    @Volatile
    private var playback: Playback? = null

    init {
        engine = TextToSpeech(context.applicationContext) { status -> onInit(status) }
    }

    fun setSpeechRate(rate: Float) {
        val clamped = rate.coerceIn(0.5f, 1.5f)
        speechRate = clamped
        engine?.setSpeechRate(clamped)
    }

    fun speak(text: String) {
        val tts = engine ?: return
        if (released || !_state.value.available) return
        val chunks = splitForSpeech(text)
        if (chunks.isEmpty()) return
        chunks.forEachIndexed { index, chunk ->
            val id = "reading-$index"
            val mode = if (index == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            tts.speak(chunk, mode, null, id)
        }
        lastUtteranceId = "reading-${chunks.lastIndex}"
        setSpeaking(true)
    }

    /**
     * Aguarda uma fala curta, com prazo para começar. Cancelar a espera interrompe a fala.
     * Se a voz falhar ou estiver indisponível, retorna sem chamar [onStart].
     */
    suspend fun speakShort(text: String, startTimeoutMillis: Long, onStart: () -> Unit = {}) {
        val tts = engine ?: return
        if (released || !_state.value.available) return
        val request = Playback("short-${++nextUtteranceId}")
        playback = request
        try {
            if (tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, request.id) != TextToSpeech.SUCCESS) return
            val start = withTimeoutOrNull(startTimeoutMillis) { request.events.receiveCatching().getOrNull() }
            if (start == PlaybackEvent.Started) {
                onStart()
                request.events.receiveCatching()
            }
        } finally {
            if (playback === request) stop()
        }
    }

    fun stop() {
        val request = playback
        playback = null
        request?.events?.close()
        engine?.stop()
        lastUtteranceId = null
        setSpeaking(false)
    }

    fun release() {
        if (released) return
        released = true
        stop()
        engine?.shutdown()
        engine = null
    }

    private fun onInit(status: Int) {
        val tts = engine ?: return
        if (status != TextToSpeech.SUCCESS) {
            _state.update { it.copy(available = false) }
            return
        }
        val result = tts.setLanguage(locale)
        val supported = result != TextToSpeech.LANG_MISSING_DATA && result != TextToSpeech.LANG_NOT_SUPPORTED
        if (supported) {
            tts.setSpeechRate(speechRate)
        }
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                val request = playback
                if (request?.id == utteranceId) request?.events?.trySend(PlaybackEvent.Started)
            }
            override fun onDone(utteranceId: String?) = finishIfLast(utteranceId)
            @Suppress("DEPRECATION", "OVERRIDE_DEPRECATION")
            override fun onError(utteranceId: String?) = finishIfLast(utteranceId)
            override fun onError(utteranceId: String?, errorCode: Int) = finishIfLast(utteranceId)
        })
        _state.update { it.copy(available = supported) }
    }

    /** Só encerra o estado "falando" quando a última parte da fala terminar. */
    private fun finishIfLast(utteranceId: String?) {
        val request = playback
        if (request?.id == utteranceId) request?.events?.trySend(PlaybackEvent.Finished)
        if (utteranceId == lastUtteranceId) setSpeaking(false)
    }

    private fun setSpeaking(value: Boolean) {
        _state.update { it.copy(speaking = value) }
    }
}

@Composable
fun rememberSpeechPlayer(speechRate: Float = 1.0f): SpeechPlayer {
    val context = LocalContext.current.applicationContext
    val player = remember(context) { SpeechPlayer(context) }
    LaunchedEffect(player, speechRate) {
        player.setSpeechRate(speechRate)
    }
    DisposableEffect(player) {
        onDispose { player.release() }
    }
    return player
}
