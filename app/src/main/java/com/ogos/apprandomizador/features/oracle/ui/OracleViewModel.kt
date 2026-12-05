package com.ogos.apprandomizador.features.oracle.ui

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ogos.apprandomizador.core.ai.domain.AiServicePolicy
import com.ogos.apprandomizador.core.ai.domain.AiSettingsRepository
import com.ogos.apprandomizador.core.ai.domain.isAiReady
import com.ogos.apprandomizador.core.data.IRouletteSource
import com.ogos.apprandomizador.core.data.IAppSettings
import com.ogos.apprandomizador.core.entropy.EntropySource
import com.ogos.apprandomizador.core.entropy.deriveOracleStream
import com.ogos.apprandomizador.core.entropy.nextIntInRange
import com.ogos.apprandomizador.core.model.ItemList
import com.ogos.apprandomizador.core.model.RaffleItem
import com.ogos.apprandomizador.core.outcome.IOracleRepository
import com.ogos.apprandomizador.core.outcome.ORACLE_MODE_ID
import com.ogos.apprandomizador.core.outcome.StoredOutcome
import com.ogos.apprandomizador.core.ui.ai.AiAction
import com.ogos.apprandomizador.core.ui.ai.aiActionFor
import com.ogos.apprandomizador.features.oracle.domain.DefaultOracleReflections
import com.ogos.apprandomizador.features.oracle.domain.IOracleAiService
import com.ogos.apprandomizador.features.oracle.domain.OracleAiResult
import com.ogos.apprandomizador.features.oracle.domain.OracleDrawer
import com.ogos.apprandomizador.features.oracle.domain.OracleReading
import com.ogos.apprandomizador.features.oracle.domain.OracleSource
import com.ogos.apprandomizador.features.oracle.domain.asOracleSource
import com.ogos.apprandomizador.features.oracle.domain.toStored
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

enum class OraclePhase { Idle, Revealing, Recording, Revealed }

/** Aviso sobre a fonte. A interface escolhe o texto; a ViewModel não carrega strings. */
enum class OracleSourceNotice { RouletteRemoved }

@Immutable
data class OracleUiState(
    val question: String = "",
    val phase: OraclePhase = OraclePhase.Idle,
    val source: OracleSource = OracleSource.CLASSIC,
    val linkedRouletteId: Long? = null,
    val sourceReady: Boolean = true,
    val sourceNotice: OracleSourceNotice? = null,
    val availableSources: List<ItemList> = emptyList(),
    val answer: RaffleItem? = null,
    val requestId: Long = 0L,
    val durationMillis: Long = 0L,
    val aiEnabled: Boolean = false,
    val aiReading: OracleReading? = null,
    val aiModel: String? = null,
    val aiLoading: Boolean = false,
    val aiAttempt: Int = 0,
    val aiError: String? = null,
    val aiCancelled: Boolean = false,
    val recordId: Long? = null
) {
    val revealedAnswer: RaffleItem? get() = answer.takeIf { phase == OraclePhase.Revealed }

    val canAsk: Boolean get() = phase == OraclePhase.Idle && sourceReady && source.items.isNotEmpty()

    val aiAction: AiAction
        get() = aiActionFor(
            enabled = aiEnabled,
            revealed = phase == OraclePhase.Revealed,
            hasReading = aiReading != null,
            loading = aiLoading,
            error = aiError,
            cancelled = aiCancelled
        )

    val reflection: String? get() = revealedAnswer?.let(DefaultOracleReflections::forAnswer)

    val visibleReflection: String? get() = reflection.takeIf { aiReading == null }
}

/**
 * Oráculo: o sorteio decide a resposta; a IA, quando ativa, só a elabora.
 * Fases: Idle → Revealing (animação) → Recording (grava o uso) → Revealed.
 * Com IA ativa, a leitura sai sozinha uma única vez por tiragem.
 */
class OracleViewModel(
    private val entropySource: EntropySource,
    private val rouletteSource: IRouletteSource? = null,
    private val oracleRepository: IOracleRepository? = null,
    private val aiSettingsRepository: AiSettingsRepository? = null,
    private val aiService: IOracleAiService? = null,
    private val appSettings: IAppSettings? = null
) : ViewModel() {
    private val _uiState = MutableStateFlow(OracleUiState(sourceReady = appSettings == null))
    val uiState: StateFlow<OracleUiState> = _uiState.asStateFlow()

    private var nextRequestId = 0L
    private var linkJob: Job? = null
    private var aiJob: Job? = null
    private var sourceInitJob: Job? = null
    private var latestLinkedList: ItemList? = null

    init {
        rouletteSource?.let { source ->
            viewModelScope.launch {
                source.allItems.collect { lists ->
                    _uiState.value = _uiState.value.copy(availableSources = lists.filter(com.ogos.apprandomizador.core.model.ListVisibility.ORACLE::isVisible))
                }
            }
        }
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
        if (_uiState.value.phase != OraclePhase.Idle) return
        _uiState.value = _uiState.value.copy(question = value.take(AiServicePolicy.MAX_QUESTION_CHARS))
    }

    /** Restaura a preferência somente quando não há leitura em andamento. */
    fun onEnter() {
        val settings = appSettings ?: return
        if (_uiState.value.phase != OraclePhase.Idle) return
        sourceInitJob?.cancel()
        linkJob?.cancel()
        _uiState.value = _uiState.value.copy(sourceReady = false)
        sourceInitJob = viewModelScope.launch {
            val id = settings.oracleSourcePreference.first().initialId
            if (id == null) useClassic() else linkRoulette(id)
        }
    }

    /** Só vincula uma fonte em Idle para preservar o contexto da leitura. */
    fun onLinkRoulette(id: Long) {
        if (_uiState.value.phase != OraclePhase.Idle || !_uiState.value.sourceReady) return
        linkRoulette(id)
        viewModelScope.launch { appSettings?.saveLastOracleSource(id) }
    }

    private fun linkRoulette(id: Long) {
        val source = rouletteSource ?: run { useClassic(); return }
        linkJob?.cancel()
        _uiState.value = _uiState.value.copy(sourceReady = false)
        linkJob = viewModelScope.launch {
            source.getItemFlow(id).collect { list ->
                latestLinkedList = list
                if (_uiState.value.phase == OraclePhase.Idle) applyLinkedList(list)
            }
        }
    }

    private fun applyLinkedList(list: ItemList?) {
        _uiState.value = _uiState.value.copy(
            source = list?.asOracleSource() ?: OracleSource.CLASSIC,
            linkedRouletteId = list?.id,
            sourceNotice = if (list == null) OracleSourceNotice.RouletteRemoved else null,
            sourceReady = true,
        )
    }

    fun onUseClassic() {
        if (_uiState.value.phase != OraclePhase.Idle || !_uiState.value.sourceReady) return
        useClassic()
        viewModelScope.launch { appSettings?.saveLastOracleSource(null) }
    }

    private fun useClassic() {
        linkJob?.cancel()
        latestLinkedList = null
        _uiState.value = _uiState.value.copy(
            source = OracleSource.CLASSIC,
            linkedRouletteId = null,
            sourceNotice = null,
            sourceReady = true,
        )
    }

    fun onAsk() {
        val current = _uiState.value
        if (!current.canAsk) return
        aiJob?.cancel()
        val requestId = ++nextRequestId
        val stream = deriveOracleStream(entropySource.nextSeed(), requestId)
        val answer = OracleDrawer.draw(current.source.items, stream)
        val duration = stream.nextIntInRange(MIN_REVEAL_MILLIS, MAX_REVEAL_MILLIS)
        _uiState.value = current.copy(
            phase = OraclePhase.Revealing,
            answer = answer,
            requestId = requestId,
            recordId = null,
            durationMillis = duration.toLong(),
            aiReading = null,
            aiModel = null,
            aiLoading = false,
            aiAttempt = 0,
            aiError = null,
            aiCancelled = false
        )
    }

    /** A animação terminou: grava o uso e revela. Com IA ativa, a leitura curta começa sozinha. */
    fun onRevealFinished(requestId: Long) {
        val current = _uiState.value
        if (current.phase != OraclePhase.Revealing || current.requestId != requestId) return
        val answer = current.answer ?: return
        _uiState.value = current.copy(phase = OraclePhase.Recording)
        viewModelScope.launch {
            val recordId = try {
                oracleRepository?.recordListOutcome(
                    StoredOutcome.Oracle(
                        answer = answer.name,
                        sourceTopic = current.source.topic,
                        question = current.question.trim().ifBlank { null },
                        answerColor = answer.color,
                        sourceListId = current.source.configuration?.listId,
                        resultItemId = answer.itemId.ifEmpty { null }
                    ),
                    current.source.configuration
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                java.util.logging.Logger.getLogger("OracleViewModel")
                    .log(java.util.logging.Level.WARNING, "Não foi possível registrar o uso do oráculo", error)
                null
            }
            val latest = _uiState.value
            if (latest.phase == OraclePhase.Recording && latest.requestId == requestId) {
                _uiState.value = latest.copy(phase = OraclePhase.Revealed, recordId = recordId)
                if (latest.aiEnabled) onDeepenWithAi()
            }
        }
    }

    /**
     * Pede a leitura da IA para a tiragem atual. Só age quando a ação é Deepen ou Retry, ou seja,
     * sem leitura ainda, depois de erro ou depois de cancelamento. Com sucesso, a ação some.
     */
    fun onDeepenWithAi() {
        val current = _uiState.value
        if (current.aiAction != AiAction.Deepen && current.aiAction != AiAction.Retry) return
        val service = aiService ?: return
        val answer = current.answer ?: return
        aiJob?.cancel()
        val requestId = current.requestId
        aiJob = viewModelScope.launch {
            _uiState.value = _uiState.value.copy(aiLoading = true, aiAttempt = 1, aiError = null, aiCancelled = false)
            val onRetry: (Int) -> Unit = { attempt ->
                val latest = _uiState.value
                if (latest.aiLoading && latest.requestId == requestId) {
                    _uiState.value = latest.copy(aiAttempt = attempt)
                }
            }
            when (val result = service.deepen(current.question, answer, current.source.topic, onRetry)) {
                is OracleAiResult.Success -> {
                    val latest = _uiState.value
                    if (latest.phase == OraclePhase.Revealed && latest.requestId == requestId) {
                        _uiState.value = latest.copy(
                            aiLoading = false,
                            aiAttempt = 0,
                            aiReading = result.reading,
                            aiModel = result.modelId,
                            aiError = null
                        )
                        latest.recordId?.let { recordId -> attachReading(recordId, result.reading, result.modelId) }
                    }
                }
                is OracleAiResult.Failure -> {
                    val latest = _uiState.value
                    if (latest.phase == OraclePhase.Revealed && latest.requestId == requestId) {
                        _uiState.value = latest.copy(aiLoading = false, aiAttempt = 0, aiError = result.reason)
                    }
                }
            }
        }
    }

    /** Cancelar não é erro nem sucesso: o aprofundamento pode ser refeito. */
    fun onCancelAi() {
        if (!_uiState.value.aiLoading) return
        aiJob?.cancel()
        _uiState.value = _uiState.value.copy(aiLoading = false, aiAttempt = 0, aiCancelled = true)
    }

    /** Nova pergunta: bloqueada durante a revelação e durante a geração. A fonte vinculada persiste. */
    fun onReset() {
        val current = _uiState.value
        if (current.phase == OraclePhase.Revealing || current.phase == OraclePhase.Recording || current.aiLoading) return
        aiJob?.cancel()
        _uiState.value = current.copy(
            question = "",
            phase = OraclePhase.Idle,
            answer = null,
            recordId = null,
            aiReading = null,
            aiModel = null,
            aiLoading = false,
            aiAttempt = 0,
            aiError = null,
            aiCancelled = false
        )
        if (current.linkedRouletteId != null) applyLinkedList(latestLinkedList)
    }

    /** Grava a leitura no uso já salvo. Falha aqui não apaga a leitura que a tela já mostra. */
    private suspend fun attachReading(recordId: Long, reading: OracleReading, model: String) {
        val repository = oracleRepository ?: return
        try {
            repository.attachAiReading(recordId, reading.toStored(model))
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            java.util.logging.Logger.getLogger("OracleViewModel")
                .log(java.util.logging.Level.WARNING, "Não foi possível salvar a leitura da IA", error)
        }
    }

    private fun clearAiState() {
        aiJob?.cancel()
        _uiState.value = _uiState.value.copy(
            aiReading = null,
            aiModel = null,
            aiLoading = false,
            aiAttempt = 0,
            aiError = null,
            aiCancelled = false
        )
    }

    companion object {
        /** Mantém o identificador do modo: as estatísticas do hub já salvas continuam válidas. */
        const val MODE_ID = ORACLE_MODE_ID
        /** Revelação mais longa: dá tempo para a animação criar o momento. */
        const val MIN_REVEAL_MILLIS = 1_500
        const val MAX_REVEAL_MILLIS = 1_900
    }
}
