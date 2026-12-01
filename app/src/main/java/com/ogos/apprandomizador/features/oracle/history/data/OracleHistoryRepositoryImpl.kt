package com.ogos.apprandomizador.features.oracle.history.data

import com.ogos.apprandomizador.core.ai.domain.SecretStore
import com.ogos.apprandomizador.core.database.dao.OracleDao
import com.ogos.apprandomizador.core.outcome.ORACLE_MODE_ID
import com.ogos.apprandomizador.features.oracle.history.domain.IOracleHistoryRepository
import com.ogos.apprandomizador.features.oracle.history.domain.OracleHistoryItem
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map

class OracleHistoryRepositoryImpl(
    private val dao: OracleDao,
    private val historyStore: SecretStore,
    private val dispatcher: CoroutineDispatcher
) : IOracleHistoryRepository {
    override fun observeHistory(): Flow<List<OracleHistoryItem>> =
        dao.observeByMode(ORACLE_MODE_ID).map { rows ->
            rows.mapNotNull { row ->
                historyStore.decrypt(row.outcomeJson)?.let(row::toHistoryItemOrNull)
            }
        }.flowOn(dispatcher)

    override suspend fun delete(id: Long) {
        dao.deleteByIdAndMode(id, ORACLE_MODE_ID)
    }

    override suspend fun clearAll() {
        dao.deleteByMode(ORACLE_MODE_ID)
    }
}
