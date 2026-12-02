package com.ogos.apprandomizador.features.tarot.ui

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ogos.apprandomizador.core.ai.domain.AiServicePolicy
import com.ogos.apprandomizador.core.ai.domain.AiSettingsRepository
import com.ogos.apprandomizador.core.ai.domain.isAiReady
import com.ogos.apprandomizador.core.entropy.EntropySource
import com.ogos.apprandomizador.core.entropy.deriveOracleStream
import com.ogos.apprandomizador.core.outcome.IOracleRepository
import com.ogos.apprandomizador.core.outcome.StoredOutcome
import com.ogos.apprandomizador.core.outcome.StoredTarotCard
import com.ogos.apprandomizador.core.ui.ai.AiAction
import com.ogos.apprandomizador.core.ui.ai.aiActionFor
import com.ogos.apprandomizador.features.tarot.domain.AiReadingResult
import com.ogos.apprandomizador.features.tarot.domain.IAiReadingService
import com.ogos.apprandomizador.features.tarot.domain.DeckProvider
import com.ogos.apprandomizador.features.tarot.domain.DrawnCard
import com.ogos.apprandomizador.features.tarot.domain.OfflineReadingInterpreter
import com.ogos.apprandomizador.features.tarot.domain.Reading
import com.ogos.apprandomizador.features.tarot.domain.ReadingInterpreter
import com.ogos.apprandomizador.features.tarot.domain.ReadingSection
import com.ogos.apprandomizador.features.tarot.domain.Spread
import com.ogos.apprandomizador.features.tarot.domain.TarotDrawer
import com.ogos.apprandomizador.core.outcome.StoredTarotAiReading
import com.ogos.apprandomizador.core.outcome.StoredTarotReading
import com.ogos.apprandomizador.core.outcome.StoredTarotReadingSection
import com.ogos.apprandomizador.core.outcome.TAROT_MODE_ID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface TarotPhase {
    data object Idle : TarotPhase
    data object Revealing : TarotPhase
    data object Interpreting : TarotPhase
    data object Revealed : TarotPhase
}

@Immutable
data class TarotUiState(
    val question: String = "",
    val spread: Spread = Spread.SINGLE,
    val allowReversed: Boolean = true,
    val phase: TarotPhase = TarotPhase.Idle,
    val requestId: Long = 0L,
    val drawn: List<DrawnCard> = emptyList(),
    val landedCount: Int = 0,
    val reading: Reading? = null,
    val aiEnabled: Boolean = false,
    val aiReading: Reading? = null,
    val aiModel: String? = null,
    val aiLoading: Boolean = false,
    val aiAttempt: Int = 0,
    val aiError: String? = null,
    val aiCancelled: Boolean = false,
    val aiSucceeded: Boolean = false,
    val historySaveFailed: Boolean = false
) {
    val aiAction: AiAction
        get() = aiActionFor(aiEnabled, phase == TarotPhase.Revealed, aiSucceeded, aiLoading, aiError, aiCancelled)
}

class TarotViewModel(
    private val entropySource: EntropySource,
    private val deckProvider: DeckProvider,
    private val readingInterpreter: ReadingInterpreter = OfflineReadingInterpreter(),
    private val oracleRepository: IOracleRepository? = null,
    private val aiReadingService: IAiReadingService? = null,
    aiSettingsRepository: AiSettingsRepository? = null,
    private val fallbackSummary: String = ""
) : ViewModel() {
    private val _uiState = MutableStateFlow(TarotUiState())
    val uiState: StateFlow<TarotUiState> = _uiState.asStateFlow()
    private var nextRequestId = 0L
    private var recordId: Long? = null
    private var attemptId = 0L
    private var aiJob: kotlinx.coroutines.Job? = null

    init {
        aiSettingsRepository?.let { repository ->
            viewModelScope.launch {
                repository.settings.collect { settings ->
                    val enabled = settings.isAiReady()
                    _uiState.value = _uiState.value.copy(aiEnabled = enabled)
                    if (!enabled) clearAiState()
                }
            }
        }
    }

    fun onQuestionChange(value: String) {
        if (_uiState.value.phase != TarotPhase.Idle) return
        _uiState.value = _uiState.value.copy(question = value.take(AiServicePolicy.MAX_QUESTION_CHARS))
    }

    fun onSpreadChange(spread: Spread) {
        if (_uiState.value.phase != TarotPhase.Idle) return
        _uiState.value = _uiState.value.copy(spread = spread)
    }

    fun onAllowReversedChange(allow: Boolean) {
        if (_uiState.value.phase != TarotPhase.Idle) return
        _uiState.value = _uiState.value.copy(allowReversed = allow)
    }

    fun onDraw() {
        if (_uiState.value.phase != TarotPhase.Idle) return
        val current = _uiState.value
        val requestId = ++nextRequestId
        val stream = deriveOracleStream(entropySource.nextSeed(), requestId)
        val drawn = TarotDrawer.draw(deckProvider.getDeck(), current.spread, stream, current.allowReversed)
        _uiState.value = current.copy(
            phase = TarotPhase.Revealing,
            requestId = requestId,
            drawn = drawn,
            landedCount = 0,
            reading = null
        )
    }

    /** Uma carta terminou a animação e foi fixada na tela. A leitura começa quando a última é fixada. */
    fun onCardLanded(requestId: Long, index: Int) {
        val current = _uiState.value
        if (current.phase != TarotPhase.Revealing || current.requestId != requestId) return
        if (index != current.landedCount) return
        val landed = current.copy(landedCount = current.landedCount + 1)
        _uiState.value = landed
        if (landed.landedCount == landed.drawn.size) beginInterpretation(landed)
    }

    /** Encerra a sequência de revelação de uma vez: usado com animações desligadas e em testes. */
    fun onRevealFinished(requestId: Long) {
        val current = _uiState.value
        if (current.phase != TarotPhase.Revealing || current.requestId != requestId) return
        beginInterpretation(current.copy(landedCount = current.drawn.size))
    }

    private fun beginInterpretation(current: TarotUiState) {
        val requestId = current.requestId
        _uiState.value = current.copy(phase = TarotPhase.Interpreting)
        viewModelScope.launch {

            val reading = try {
                readingInterpreter.interpret(current.question, current.drawn)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                Reading(
                    summary = "",
                    sections = current.drawn.map { card ->
                        ReadingSection(card.position, card.card.name, card.meaning.essence)
                    }
                )
            }
            val completed = reading.copy(summary = reading.summary.ifEmpty { fallbackSummary })
            if (_uiState.value.requestId != requestId) return@launch
            recordId = try {
                oracleRepository?.record(
                    TAROT_MODE_ID,
                    StoredOutcome.Tarot(
                        spread = current.spread.name,
                        cards = current.drawn.map { StoredTarotCard(it.card.id, it.reversed) },
                        offlineReading = completed.snapshot(),
                        question = current.question.takeUnless { it.isBlank() }
                    )
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                null
            }
            val latest = _uiState.value
            if (latest.phase == TarotPhase.Interpreting && latest.requestId == requestId) {
                _uiState.value = latest.copy(
                    phase = TarotPhase.Revealed,
                    reading = completed,
                    historySaveFailed = oracleRepository != null && recordId == null
                )
            }
        }
    }

    fun onDeepenWithAi() {
        val current = _uiState.value
        if (current.aiAction != AiAction.Deepen && current.aiAction != AiAction.Retry) return
        val service = aiReadingService ?: return
        val attempt = ++attemptId
        val originalRecord = recordId
        fun active() = attempt == attemptId && _uiState.value.requestId == current.requestId
        _uiState.value = current.copy(aiLoading = true, aiAttempt = 1, aiError = null, aiCancelled = false)
        aiJob = viewModelScope.launch {
            val result = service.deepen(current.question, current.drawn) { retry ->
                if (active()) _uiState.value = _uiState.value.copy(aiAttempt = retry)
            }
            if (!active()) return@launch
            when (result) {
                is AiReadingResult.Success -> {
                    _uiState.value = _uiState.value.copy(aiSucceeded = true)
                    val saved = try {
                        originalRecord != null && oracleRepository?.attachTarotAiReading(
                            originalRecord, StoredTarotAiReading(result.reading.snapshot(), result.modelId)
                        ) == true
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        false
                    }
                    if (active()) {
                        _uiState.value = _uiState.value.copy(
                            aiLoading = false, aiAttempt = 0, aiReading = result.reading,
                            aiModel = result.modelId, aiSucceeded = true,
                            historySaveFailed = oracleRepository != null && !saved
                        )
                    }
                }
                is AiReadingResult.Failure -> {
                    _uiState.value = _uiState.value.copy(aiLoading = false, aiAttempt = 0, aiError = result.reason)
                }
            }
        }
    }

    private fun Reading.snapshot() = StoredTarotReading(
        summary, sections.map { StoredTarotReadingSection(it.position.name, it.title, it.text) },
        title, opening, guidance, synthesis
    )

    private fun clearAiState() {
        attemptId++
        if (!_uiState.value.aiSucceeded) aiJob?.cancel()
        _uiState.value = _uiState.value.copy(aiReading = null, aiModel = null, aiLoading = false, aiAttempt = 0, aiError = null, aiCancelled = false)
    }

    fun onCancelAi() {
        if (!_uiState.value.aiLoading || _uiState.value.aiSucceeded) return
        attemptId++
        aiJob?.cancel()
        _uiState.value = _uiState.value.copy(aiLoading = false, aiAttempt = 0, aiCancelled = true)
    }

    fun onReset() {
        if (_uiState.value.phase == TarotPhase.Revealing || _uiState.value.phase == TarotPhase.Interpreting || _uiState.value.aiLoading) return
        attemptId++
        recordId = null
        _uiState.value = _uiState.value.copy(aiSucceeded = false, historySaveFailed = false, question = "", phase = TarotPhase.Idle, drawn = emptyList(), landedCount = 0, reading = null, aiReading = null, aiModel = null, aiLoading = false, aiAttempt = 0, aiError = null, aiCancelled = false)
    }
}
