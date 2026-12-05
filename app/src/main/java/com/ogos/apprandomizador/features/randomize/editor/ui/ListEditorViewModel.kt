package com.ogos.apprandomizador.features.randomize.editor.ui

import android.database.sqlite.SQLiteException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ogos.apprandomizador.core.data.IRepository
import com.ogos.apprandomizador.core.data.IAppSettings
import com.ogos.apprandomizador.core.entropy.EntropySource
import com.ogos.apprandomizador.core.entropy.WallClock
import com.ogos.apprandomizador.core.model.ItemList
import com.ogos.apprandomizador.core.model.RaffleItem
import com.ogos.apprandomizador.features.randomize.editor.domain.EditorRow
import com.ogos.apprandomizador.features.randomize.editor.domain.ListValidator
import com.ogos.apprandomizador.features.randomize.editor.domain.ListAiProposalCodec
import com.ogos.apprandomizador.features.randomize.editor.domain.ListAiResult
import com.ogos.apprandomizador.features.randomize.editor.domain.ListProposalGenerator
import com.ogos.apprandomizador.features.randomize.editor.domain.resolve
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import com.ogos.apprandomizador.core.ai.domain.AiSettingsRepository
import com.ogos.apprandomizador.core.ai.domain.isAiReady
import com.ogos.apprandomizador.core.color.AutomaticItemColors
import com.ogos.apprandomizador.core.color.ItemColorStrategy

class ListEditorViewModel(
    private val repository: IRepository,
    entropySource: EntropySource,
    private val wallClock: WallClock,
    private val appSettings: IAppSettings,
    aiSettings: AiSettingsRepository,
    private val aiService: ListProposalGenerator,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {

    private val colorFactory = AutomaticItemColors(entropySource)
    private var aiJob: Job? = null
    private var initJob: Job? = null
    private var strategy = ItemColorStrategy.SPECTRUM
    private var nextRowKey = 1L
    private var initializedKey: String? = null
    private var originalList: ItemList? = null
    private var originalTopic: String = ""
    private var originalItems: List<RaffleItem> = emptyList()

    private val _uiState = MutableStateFlow(ListEditorUiState(isLoading = true))
    val uiState: StateFlow<ListEditorUiState> = _uiState.asStateFlow()

    private val _events = Channel<ListEditorEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    init {
        viewModelScope.launch {
            aiSettings.settings.collect { settings ->
                val ready = settings.isAiReady()
                _uiState.update { it.copy(aiReady = ready) }
                if (!ready && _uiState.value.aiSheet?.loading == true) {
                    cancelAiGeneration()
                    updateAiSheet { it.copy(error = ListAiError.UNAVAILABLE) }
                }
            }
        }
    }

    fun initForCreate() {
        if (initializedKey == "create") return
        initializedKey = "create"
        colorFactory.resetSequence()
        originalList = null
        originalTopic = ""
        originalItems = emptyList()
        closeAiSheet()
        initJob?.cancel()
        _uiState.value = ListEditorUiState(isLoading = true, aiReady = _uiState.value.aiReady)
        initJob = viewModelScope.launch {
            strategy = appSettings.itemColorStrategy.first()
            _uiState.update { it.copy(isLoading = false, rows = listOf(createEmptyRow(emptyList()))) }
            appSettings.itemColorStrategy.collect { strategy = it }
        }
    }

    fun initForEdit(listId: Long) {
        val key = "edit:$listId"
        if (initializedKey == key) return
        initializedKey = key
        colorFactory.resetSequence()
        closeAiSheet()
        initJob?.cancel()
        _uiState.value = ListEditorUiState(isEditMode = true, isLoading = true, aiReady = _uiState.value.aiReady)
        initJob = viewModelScope.launch {
            strategy = appSettings.itemColorStrategy.first()
            val loaded = withContext(ioDispatcher) {
                repository.getItemFlow(listId).firstOrNull()
            }
            if (loaded == null) {
                _uiState.value = ListEditorUiState(
                    isEditMode = true,
                    isLoading = false,
                    notFound = true,
                    aiReady = _uiState.value.aiReady,
                )
                return@launch
            }
            originalList = loaded
            originalTopic = loaded.topic
            originalItems = loaded.items
            val mappedRows = loaded.items.map { item ->
                EditorRow(
                    key = nextRowKey++,
                    name = item.name,
                    color = item.color,
                    quantity = item.quantity.coerceIn(
                        ListValidator.MIN_QUANTITY,
                        ListValidator.MAX_QUANTITY,
                    ),
                    enabled = item.enabled,
                    itemId = item.itemId,
                )
            }
            val normalized = ListValidator.normalizeRows(mappedRows) { createEmptyRow(mappedRows) }
            _uiState.value = ListEditorUiState(
                isEditMode = true,
                isLoading = false,
                topic = loaded.topic,
                rows = normalized,
                aiReady = _uiState.value.aiReady,
            )
            appSettings.itemColorStrategy.collect { strategy = it }
        }
    }

    fun openAiSheet() {
        val current = _uiState.value
        if (current.isLoading || current.isSaving || current.notFound || current.aiSheet != null || current.showDeleteDialog || current.showDiscardDialog || current.pendingRemoveRowKey != null || current.colorPickerRowKey != null) return
        _uiState.update { it.copy(aiSheet = ListAiSheetState()) }
    }

    fun closeAiSheet() {
        aiJob?.cancel()
        _uiState.update { it.copy(aiSheet = null) }
    }

    fun changeAiDescription(value: String) {
        updateAiSheet { if (it.loading) it else it.copy(description = value.takeWithoutSplittingSurrogate(ListAiProposalCodec.MAX_DESCRIPTION_LENGTH), preview = null, error = null, providerError = null) }
    }

    fun changeAiColors(enabled: Boolean) {
        updateAiSheet { if (it.loading) it else it.copy(generateColors = enabled, preview = null, error = null, providerError = null) }
    }

    fun editAiDescription() {
        updateAiSheet { it.copy(preview = null, error = null, providerError = null) }
    }

    fun cancelAiGeneration() {
        aiJob?.cancel()
        updateAiSheet { it.copy(loading = false, attempt = 1) }
    }

    fun generateAiProposal() {
        val current = _uiState.value
        val sheet = current.aiSheet ?: return
        if (sheet.loading || sheet.description.isBlank() || !current.aiReady) return
        updateAiSheet { it.copy(loading = true, preview = null, error = null, providerError = null, attempt = 1) }
        aiJob = viewModelScope.launch {
            val result = aiService.generate(sheet.description.trim(), current.topic, current.rows, sheet.generateColors) { attempt ->
                updateAiSheet { it.copy(attempt = attempt) }
            }
            coroutineContext.ensureActive()
            when (result) {
                is ListAiResult.Success -> {
                    val preview = result.proposal.resolve(current.rows, sheet.generateColors, strategy, colorFactory)
                    updateAiSheet { it.copy(loading = false, preview = preview, error = if (preview == null) ListAiError.INVALID else null) }
                }
                is ListAiResult.Failure -> updateAiSheet { it.copy(loading = false, providerError = result.message) }
                ListAiResult.Invalid -> updateAiSheet { it.copy(loading = false, error = ListAiError.INVALID) }
                ListAiResult.Unavailable -> updateAiSheet { it.copy(loading = false, error = ListAiError.UNAVAILABLE) }
            }
        }
    }

    fun applyAiProposal() {
        val preview = _uiState.value.aiSheet?.preview ?: return
        val proposedRows = preview.rows.map { row ->
            if (row.key < 0) row.copy(key = nextRowKey++) else row
        }
        val rows = proposedRows + createEmptyRow(proposedRows)
        updateDraft(topic = preview.topic, rows = rows)
        closeAiSheet()
    }

    private fun updateAiSheet(transform: (ListAiSheetState) -> ListAiSheetState) {
        _uiState.update { state -> state.copy(aiSheet = state.aiSheet?.let(transform)) }
    }

    fun onTopicChange(newTopic: String) {
        val capped = newTopic.takeWithoutSplittingSurrogate(ListValidator.TITLE_MAX_LENGTH)
        updateDraft(topic = capped)
    }

    fun onItemNameChange(rowKey: Long, newName: String) {
        val capped = newName.takeWithoutSplittingSurrogate(ListValidator.ITEM_NAME_MAX_LENGTH)
        val updatedRows = _uiState.value.rows.map { row ->
            if (row.key != rowKey) {
                row
            } else if (capped.trim().isEmpty()) {
                // Ao esvaziar o nome, a quantidade volta a 1 e a cor é mantida.
                row.copy(name = capped, quantity = ListValidator.MIN_QUANTITY)
            } else {
                row.copy(name = capped)
            }
        }
        val normalized = ListValidator.normalizeRows(updatedRows) { createEmptyRow(updatedRows) }
        updateDraft(rows = normalized)
    }

    fun onIncrementQuantity(rowKey: Long, step: Int) {
        val updatedRows = _uiState.value.rows.map { row ->
            if (row.key == rowKey && !row.isEmpty && row.quantity < ListValidator.MAX_QUANTITY) {
                row.copy(quantity = (row.quantity + step).coerceAtMost(ListValidator.MAX_QUANTITY))
            } else {
                row
            }
        }
        updateDraft(rows = updatedRows)
    }

    fun onDecrementQuantity(rowKey: Long, step: Int) {
        val target = _uiState.value.rows.find { it.key == rowKey } ?: return
        if (target.isEmpty) return
        if (target.quantity <= ListValidator.MIN_QUANTITY) {
            if (step == 1) _uiState.update { it.copy(pendingRemoveRowKey = rowKey) }
            return
        }
        val updatedRows = _uiState.value.rows.map { row ->
            if (row.key == rowKey) {
                row.copy(quantity = (row.quantity - step).coerceAtLeast(ListValidator.MIN_QUANTITY))
            } else {
                row
            }
        }
        updateDraft(rows = updatedRows)
    }

    fun onConfirmRemoveRow() {
        val key = _uiState.value.pendingRemoveRowKey ?: return
        val remaining = _uiState.value.rows.filterNot { it.key == key }
        val normalized = ListValidator.normalizeRows(remaining) { createEmptyRow(remaining) }
        _uiState.update { it.copy(pendingRemoveRowKey = null) }
        updateDraft(rows = normalized)
    }

    fun onDismissRemoveRow() {
        _uiState.update { it.copy(pendingRemoveRowKey = null) }
    }

    fun onOpenColorPicker(rowKey: Long) {
        _uiState.update { it.copy(colorPickerRowKey = rowKey) }
    }

    fun onDismissColorPicker() {
        _uiState.update { it.copy(colorPickerRowKey = null) }
    }

    fun onColorSelected(rowKey: Long, color: Long) {
        val updatedRows = _uiState.value.rows.map { row ->
            if (row.key == rowKey) row.copy(color = color) else row
        }
        _uiState.update { it.copy(colorPickerRowKey = null) }
        updateDraft(rows = updatedRows)
    }

    fun onSaveClick() {
        val current = _uiState.value
        if (current.isSaving || current.isLoading) return
        val validation = ListValidator.validate(current.topic, current.rows)
        if (!validation.isValid) {
            _uiState.update {
                it.copy(
                    showValidationErrors = true,
                    validationResult = validation,
                )
            }
            return
        }
        val items = current.rows
            .filterNot { it.isEmpty }
            .map { row ->
                RaffleItem(
                    name = row.name.trim(),
                    color = row.color,
                    enabled = row.enabled,
                    quantity = row.quantity,
                    itemId = row.itemId,
                )
            }
        // A roleta exige pelo menos um item ativo.
        val finalItems = if (items.none { it.enabled }) {
            items.map { it.copy(enabled = true) }
        } else {
            items
        }
        _uiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            withContext(ioDispatcher) {
                val existing = originalList
                if (existing != null) {
                    // Atualiza sem usar save() para evitar REPLACE e CASCADE no histórico.
                    repository.update(
                        existing.copy(
                            topic = current.topic.trim(),
                            items = finalItems,
                        )
                    )
                } else {
                    repository.save(
                        ItemList(
                            topic = current.topic.trim(),
                            items = finalItems,
                            createdAt = wallClock.now(),
                        )
                    )
                }
            }
            _uiState.update { it.copy(isSaving = false) }
            _events.send(ListEditorEvent.Saved)
        }
    }

    fun onDeleteClick() {
        _uiState.update { it.copy(showDeleteDialog = true) }
    }

    fun onDismissDelete() {
        _uiState.update { it.copy(showDeleteDialog = false) }
    }

    fun onConfirmDelete() {
        val existing = originalList ?: return
        if (_uiState.value.isSaving) return
        _uiState.update { it.copy(showDeleteDialog = false, isSaving = true) }
        viewModelScope.launch {
            val event = try {
                withContext(ioDispatcher) { repository.deleteById(existing.id) }
                ListEditorEvent.Deleted
            } catch (_: SQLiteException) {
                ListEditorEvent.DeleteFailed
            } finally {
                _uiState.update { it.copy(isSaving = false) }
            }
            _events.send(event)
        }
    }

    fun onDiscardClick() {
        if (_uiState.value.hasUnsavedChanges) {
            _uiState.update { it.copy(showDiscardDialog = true) }
        } else {
            viewModelScope.launch {
                _events.send(ListEditorEvent.Discarded)
            }
        }
    }

    fun onDismissDiscard() {
        _uiState.update { it.copy(showDiscardDialog = false) }
    }

    fun onConfirmDiscard() {
        _uiState.update { it.copy(showDiscardDialog = false) }
        viewModelScope.launch {
            _events.send(ListEditorEvent.Discarded)
        }
    }

    private fun updateDraft(
        topic: String = _uiState.value.topic,
        rows: List<EditorRow> = _uiState.value.rows,
    ) {
        val showErrors = _uiState.value.showValidationErrors
        val validation = if (showErrors) {
            ListValidator.validate(topic, rows)
        } else {
            _uiState.value.validationResult
        }
        val dirty = ListValidator.hasUnsavedChanges(
            originalTopic = originalTopic,
            originalItems = originalItems,
            currentTopic = topic,
            currentRows = rows,
        )
        _uiState.update {
            it.copy(
                topic = topic,
                rows = rows,
                validationResult = validation,
                hasUnsavedChanges = dirty,
            )
        }
    }

    private fun createEmptyRow(rows: List<EditorRow>): EditorRow = EditorRow(
        key = nextRowKey++,
        color = colorFactory.nextColor(strategy, rows.filterNot { it.isEmpty }.map { it.color }),
    )

    private fun String.takeWithoutSplittingSurrogate(maxChars: Int): String {
        if (length <= maxChars) return this
        val end = if (maxChars > 0 && this[maxChars - 1].isHighSurrogate()) {
            maxChars - 1
        } else {
            maxChars
        }
        return substring(0, end)
    }
}
