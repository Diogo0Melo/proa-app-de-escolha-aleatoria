package com.ogos.apprandomizador.features.oracle_history.ui

import com.ogos.apprandomizador.core.testing.MainDispatcherRule
import com.ogos.apprandomizador.features.oracle_history.domain.IOracleHistoryRepository
import com.ogos.apprandomizador.features.oracle_history.domain.OracleHistoryItem
import java.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class OracleHistoryViewModelTest {
    @get:Rule val mainDispatcher = MainDispatcherRule()

    private class FakeHistoryRepository : IOracleHistoryRepository {
        val items = MutableStateFlow<List<OracleHistoryItem>>(emptyList())
        val deleted = mutableListOf<Long>()
        var clearedCount = 0

        override fun observeHistory(): Flow<List<OracleHistoryItem>> = items
        override suspend fun delete(id: Long) {
            deleted += id
            items.value = items.value.filterNot { it.id == id }
        }
        override suspend fun clearAll() {
            clearedCount++
            items.value = emptyList()
        }
    }

    private fun item(id: Long) = OracleHistoryItem(
        id = id,
        drawnAt = Instant.parse("2026-11-10T12:00:00Z"),
        answer = "SIM",
        answerColor = null,
        sourceTopic = null,
        question = "pergunta $id",
        aiReading = null
    )

    @Test fun `estado comeca carregando e recebe as tiragens do repositorio`() = runTest(mainDispatcher.dispatcher) {
        val repository = FakeHistoryRepository()
        val vm = OracleHistoryViewModel(repository)
        backgroundScope.launch { vm.uiState.collect {} }
        advanceUntilIdle()
        assertFalse(vm.uiState.value.isLoading)
        assertTrue(vm.uiState.value.items.isEmpty())

        repository.items.value = listOf(item(1), item(2))
        advanceUntilIdle()
        assertEquals(listOf(1L, 2L), vm.uiState.value.items.map { it.id })
    }

    @Test fun `excluir chama o repositorio com o id certo e limpar tudo esvazia o historico`() = runTest(mainDispatcher.dispatcher) {
        val repository = FakeHistoryRepository()
        repository.items.value = listOf(item(1), item(2))
        val vm = OracleHistoryViewModel(repository)
        backgroundScope.launch { vm.uiState.collect {} }
        advanceUntilIdle()

        vm.delete(2L)
        advanceUntilIdle()
        assertEquals(listOf(2L), repository.deleted)
        assertEquals(listOf(1L), vm.uiState.value.items.map { it.id })

        vm.clearAll()
        advanceUntilIdle()
        assertEquals(1, repository.clearedCount)
        assertTrue(vm.uiState.value.items.isEmpty())
    }
}
