package com.ogos.apprandomizador.features.tarot.history.data

import androidx.room.withTransaction
import com.ogos.apprandomizador.core.ai.domain.SecretStore
import com.ogos.apprandomizador.core.database.AppDatabase
import com.ogos.apprandomizador.core.outcome.StoredOutcome
import com.ogos.apprandomizador.core.outcome.StoredOutcomeCodec
import com.ogos.apprandomizador.core.outcome.TAROT_MODE_ID
import com.ogos.apprandomizador.features.tarot.domain.Spread
import com.ogos.apprandomizador.features.tarot.history.domain.TarotHistory
import com.ogos.apprandomizador.features.tarot.history.domain.TarotHistoryItem
import com.ogos.apprandomizador.features.tarot.history.domain.TarotHistoryRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map

class TarotHistoryRepositoryImpl(
    private val database: AppDatabase,
    private val store: SecretStore,
    private val dispatcher: CoroutineDispatcher
) : TarotHistoryRepository {
    private val dao = database.oracleDao()

    override fun observe(): Flow<TarotHistory> =
        dao.observeByMode(TAROT_MODE_ID).map { rows ->
            val items = rows.mapNotNull { row ->
                val outcome = store.decrypt(row.outcomeJson)?.let(StoredOutcomeCodec::decode)
                    as? StoredOutcome.Tarot ?: return@mapNotNull null
                val spread = Spread.entries.firstOrNull { it.name == outcome.spread }
                if (spread?.cardCount != outcome.cards.size) return@mapNotNull null
                TarotHistoryItem(row.id, row.drawnAt, outcome)
            }
            TarotHistory(items, items.size != rows.size)
        }.flowOn(dispatcher)

    override suspend fun delete(ids: Set<Long>) {
        if (ids.isEmpty()) return
        database.withTransaction {
            ids.chunked(900).forEach { dao.deleteManyByMode(TAROT_MODE_ID, it) }
        }
    }

    override suspend fun clear() = dao.deleteByMode(TAROT_MODE_ID)
}
