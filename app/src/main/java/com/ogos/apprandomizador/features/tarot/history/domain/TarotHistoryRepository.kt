package com.ogos.apprandomizador.features.tarot.history.domain

import com.ogos.apprandomizador.core.outcome.StoredOutcome
import java.time.Instant
import kotlinx.coroutines.flow.Flow

data class TarotHistoryItem(val id: Long, val drawnAt: Instant, val outcome: StoredOutcome.Tarot)

data class TarotHistory(val items: List<TarotHistoryItem>, val unreadable: Boolean)

interface TarotHistoryRepository {
    fun observe(): Flow<TarotHistory>
    suspend fun delete(ids: Set<Long>)
    suspend fun clear()
}
