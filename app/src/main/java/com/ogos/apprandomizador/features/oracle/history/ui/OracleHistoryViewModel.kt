package com.ogos.apprandomizador.features.oracle.history.ui

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ogos.apprandomizador.features.oracle.history.domain.IOracleHistoryRepository
import com.ogos.apprandomizador.features.oracle.history.domain.OracleHistoryItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Só dados. Busca, seleção e confirmação são estado de tela e ficam na própria UI. */
@Immutable
data class OracleHistoryUiState(
    val items: List<OracleHistoryItem> = emptyList(),
    val isLoading: Boolean = true,
    val unreadable: Boolean = false,
    val deleting: Boolean = false,
    val deleteFailed: Boolean = false
)

class OracleHistoryViewModel(
    private val repository: IOracleHistoryRepository
) : ViewModel() {
    private val writing = MutableStateFlow(false)
    private val writeFailed = MutableStateFlow(false)
    val uiState: StateFlow<OracleHistoryUiState> = combine(repository.observeHistory(), writing, writeFailed) { history, deleting, failed ->
        OracleHistoryUiState(items = history.items, isLoading = false, unreadable = history.unreadable,
            deleting = deleting, deleteFailed = failed)
    }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), OracleHistoryUiState())

    fun delete(id: Long) = runWriteSafely { repository.delete(id) }

    fun deleteMany(ids: Set<Long>) = runWriteSafely { repository.deleteMany(ids) }

    fun clearAll() = runWriteSafely { repository.clearAll() }

    private fun runWriteSafely(block: suspend () -> Unit) {
        if (writing.value) return
        writing.value = true
        writeFailed.value = false
        viewModelScope.launch {
            try {
                block()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                writeFailed.value = true
                java.util.logging.Logger.getLogger("OracleHistoryViewModel")
                    .log(java.util.logging.Level.WARNING, "Não foi possível alterar o histórico do oráculo", error)
            } finally {
                writing.value = false
            }
        }
    }

    companion object {
        private const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
