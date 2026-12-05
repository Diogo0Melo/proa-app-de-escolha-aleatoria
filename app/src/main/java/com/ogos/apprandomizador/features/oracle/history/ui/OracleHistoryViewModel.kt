package com.ogos.apprandomizador.features.oracle.history.ui

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ogos.apprandomizador.features.oracle.history.domain.IOracleHistoryRepository
import com.ogos.apprandomizador.features.oracle.history.domain.OracleHistoryItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Só dados. Busca, seleção e confirmação são estado de tela e ficam na própria UI. */
@Immutable
data class OracleHistoryUiState(
    val items: List<OracleHistoryItem> = emptyList(),
    val isLoading: Boolean = true,
    val unreadable: Boolean = false
)

class OracleHistoryViewModel(
    private val repository: IOracleHistoryRepository
) : ViewModel() {
    val uiState: StateFlow<OracleHistoryUiState> = repository.observeHistory()
        .map { OracleHistoryUiState(items = it.items, isLoading = false, unreadable = it.unreadable) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), OracleHistoryUiState())

    fun delete(id: Long) = runWriteSafely { repository.delete(id) }

    fun clearAll() = runWriteSafely { repository.clearAll() }

    private fun runWriteSafely(block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                java.util.logging.Logger.getLogger("OracleHistoryViewModel")
                    .log(java.util.logging.Level.WARNING, "Não foi possível alterar o histórico do oráculo", error)
            }
        }
    }

    companion object {
        private const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
