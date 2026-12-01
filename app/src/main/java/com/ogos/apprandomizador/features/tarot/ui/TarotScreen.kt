package com.ogos.apprandomizador.features.tarot.ui

import android.animation.ValueAnimator
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ogos.apprandomizador.R
import com.ogos.apprandomizador.core.ui.theme.AppRandomizadorTheme
import com.ogos.apprandomizador.core.ui.voice.TickPlayer
import com.ogos.apprandomizador.core.ui.voice.rememberSpeechInput
import com.ogos.apprandomizador.core.ui.voice.rememberSpeechPlayer
import com.ogos.apprandomizador.features.tarot.domain.Reading
import com.ogos.apprandomizador.features.tarot.domain.Spread

@Composable
fun TarotRoute(
    viewModel: TarotViewModel,
    soundEnabled: Boolean = true,
    speechRate: Float = 1.0f,
    autoTtsEnabled: Boolean = false,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val keyboard = LocalSoftwareKeyboardController.current
    val context = LocalContext.current
    val tickPlayer = remember(context.applicationContext) {
        TickPlayer(context.applicationContext, R.raw.roleta_audio)
    }
    DisposableEffect(tickPlayer) {
        onDispose { tickPlayer.release() }
    }
    val speechPlayer = rememberSpeechPlayer(speechRate)
    val speech by speechPlayer.state.collectAsStateWithLifecycle()
    var lastAutoSpokenOfflineKey by remember { mutableStateOf<Pair<Long, Reading>?>(null) }
    var lastAutoSpokenAiKey by remember { mutableStateOf<Pair<Long, Reading>?>(null) }
    val voiceInput = rememberSpeechInput(prompt = stringResource(R.string.voice_prompt)) { spoken ->
        viewModel.onQuestionChange(listOf(state.question, spoken).filter(String::isNotBlank).joinToString(" "))
    }
    LaunchedEffect(state.phase) {
        if (state.phase != TarotPhase.Revealed) speechPlayer.stop()
    }
    LaunchedEffect(state.requestId, state.phase, state.reading, state.aiReading, autoTtsEnabled, speech.available) {
        if (!autoTtsEnabled || !speech.available || state.phase != TarotPhase.Revealed) return@LaunchedEffect
        val aiReading = state.aiReading
        if (aiReading != null) {
            val key = state.requestId to aiReading
            if (lastAutoSpokenAiKey != key) {
                lastAutoSpokenAiKey = key
                speechPlayer.speak(aiReading.toSpeechText())
            }
        } else {
            val offlineReading = state.reading
            if (offlineReading != null) {
                val key = state.requestId to offlineReading
                if (lastAutoSpokenOfflineKey != key) {
                    lastAutoSpokenOfflineKey = key
                    speechPlayer.speak(offlineReading.toSpeechText())
                }
            }
        }
    }
    // Com animações desligadas no sistema, a sequência de revelação é encerrada de uma vez.
    LaunchedEffect(state.requestId, state.phase) {
        if (state.phase == TarotPhase.Revealing && !ValueAnimator.areAnimatorsEnabled()) {
            viewModel.onRevealFinished(state.requestId)
        }
    }
    LaunchedEffect(state.historySaveFailed, state.aiSucceeded) {
        if (state.historySaveFailed) {
            android.widget.Toast.makeText(context, R.string.tarot_history_save_error, android.widget.Toast.LENGTH_SHORT).show()
        }
    }
    TarotScreen(
        state = state,
        onFlip = { index -> if (soundEnabled) tickPlayer.play(volume = 0.42f, pitch = 0.92f + (index * 0.08f)) },
        onQuestionChange = viewModel::onQuestionChange,
        onSpreadChange = viewModel::onSpreadChange,
        onAllowReversedChange = viewModel::onAllowReversedChange,
        onDraw = { keyboard?.hide(); viewModel.onDraw() },
        onReset = viewModel::onReset,
        onDeepenAi = viewModel::onDeepenWithAi,
        onCancelAi = viewModel::onCancelAi,
        onCardLanded = { index -> viewModel.onCardLanded(state.requestId, index) },
        voiceInputAvailable = voiceInput.available,
        onVoiceInput = voiceInput.start,
        speechAvailable = speech.available,
        speaking = speech.speaking,
        onSpeakReading = { reading -> speechPlayer.speak(reading.toSpeechText()) },
        onStopSpeaking = speechPlayer::stop,
        modifier = modifier
    )
}

/**
 * Tela do Tarô em três fases. Na configuração, tudo rola. Durante a tiragem, as cartas ficam
 * fixadas no topo e a rolagem só é liberada depois que a última carta for fixada.
 */
@Composable
fun TarotScreen(
    state: TarotUiState,
    onFlip: (Int) -> Unit,
    onQuestionChange: (String) -> Unit,
    onSpreadChange: (Spread) -> Unit,
    onAllowReversedChange: (Boolean) -> Unit,
    onDraw: () -> Unit,
    onReset: () -> Unit,
    onDeepenAi: () -> Unit = {},
    onCancelAi: () -> Unit = {},
    onCardLanded: (Int) -> Unit = {},
    voiceInputAvailable: Boolean = false,
    onVoiceInput: () -> Unit = {},
    speechAvailable: Boolean = false,
    speaking: Boolean = false,
    onSpeakReading: (Reading) -> Unit = {},
    onStopSpeaking: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val setup = state.phase == TarotPhase.Idle
    // Só libera a rolagem depois que todas as cartas da tiragem foram fixadas.
    val scrollUnlocked = state.drawn.isNotEmpty() && state.landedCount == state.drawn.size
    var detailIndex by rememberSaveable { mutableIntStateOf(-1) }

    Box(modifier = modifier.fillMaxSize()) {
        if (setup) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                SetupContent(
                    state = state,
                    onQuestionChange = onQuestionChange,
                    onSpreadChange = onSpreadChange,
                    onAllowReversedChange = onAllowReversedChange,
                    onDraw = onDraw,
                    voiceInputAvailable = voiceInputAvailable,
                    onVoiceInput = onVoiceInput
                )
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                if (state.drawn.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            stringResource(R.string.tarot_your_cards),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.semantics { heading() }
                        )
                        TarotSpreadSlots(
                            cards = state.drawn,
                            landedCount = state.landedCount,
                            onOpen = { detailIndex = it }
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState(), enabled = scrollUnlocked)
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    when (state.phase) {
                        TarotPhase.Idle -> Unit
                        TarotPhase.Revealing -> RevealingStatus()
                        TarotPhase.Interpreting -> InterpretingStatus()
                        TarotPhase.Revealed -> ReadingContent(
                            state = state,
                            speechAvailable = speechAvailable,
                            speaking = speaking,
                            onSpeakReading = onSpeakReading,
                            onStopSpeaking = onStopSpeaking,
                            onDeepenAi = onDeepenAi,
                            onCancelAi = onCancelAi,
                            onReset = onReset
                        )
                    }
                }
            }
        }

        val pending = state.drawn.getOrNull(state.landedCount)
        if (state.phase == TarotPhase.Revealing && pending != null) {
            TarotRevealOverlay(
                card = pending,
                index = state.landedCount,
                onFlipped = onFlip,
                onLanded = onCardLanded
            )
        }

        val detail = state.drawn.getOrNull(detailIndex)
        if (detail != null && detailIndex < state.landedCount) {
            TarotCardDetailSheet(drawn = detail, onDismiss = { detailIndex = -1 })
        }
    }
}

@androidx.compose.ui.tooling.preview.Preview(showBackground = true, name = "Tarô · configuração")
@Composable
private fun TarotScreenPreview() {
    com.ogos.apprandomizador.core.ui.theme.AppRandomizadorTheme {
        TarotScreen(state = TarotUiState(), onFlip = {}, onQuestionChange = {}, onSpreadChange = {}, onAllowReversedChange = {}, onDraw = {}, onReset = {})
    }
}
