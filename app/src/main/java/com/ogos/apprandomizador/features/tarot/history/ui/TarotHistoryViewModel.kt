package com.ogos.apprandomizador.features.tarot.history.ui

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ogos.apprandomizador.features.tarot.domain.DeckProvider
import com.ogos.apprandomizador.features.tarot.history.domain.TarotHistory
import com.ogos.apprandomizador.features.tarot.history.domain.TarotHistoryRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

@Immutable
data class TarotHistoryUiState(
    val history: TarotHistory? = null,
    val loadFailed: Boolean = false,
    val deleteFailed: Boolean = false,
    val deleting: Boolean = false
)

class TarotHistoryViewModel(
    private val repository: TarotHistoryRepository,
    deckProvider: DeckProvider
) : ViewModel() {
    val cards = deckProvider.getDeck().associateBy { it.id }
    private val state = MutableStateFlow(TarotHistoryUiState())
    val uiState = state.asStateFlow()
    private var observation: Job? = null

    init { reload() }

    fun reload() {
        observation?.cancel()
        state.value = state.value.copy(loadFailed = false)
        observation = viewModelScope.launch {
            repository.observe()
                .catch { state.value = state.value.copy(loadFailed = true) }
                .collect { state.value = state.value.copy(history = it) }
        }
    }

    fun delete(ids: Set<Long>?) {
        if (state.value.deleting) return
        state.value = state.value.copy(deleting = true, deleteFailed = false)
        viewModelScope.launch {
            try {
                if (ids == null) repository.clear() else repository.delete(ids)
                state.value = state.value.copy(deleting = false)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                state.value = state.value.copy(deleting = false, deleteFailed = true)
            }
        }
    }
}
