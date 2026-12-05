package com.ogos.apprandomizador.features.oracle.history.domain

import kotlinx.coroutines.flow.Flow

data class OracleHistory(val items: List<OracleHistoryItem>, val unreadable: Boolean)

interface IOracleHistoryRepository {
    /** Tiragens do Oráculo, da mais recente para a mais antiga. */
    fun observeHistory(): Flow<OracleHistory>

    /** Apaga uma tiragem do Oráculo. Não afeta outros modos. */
    suspend fun delete(id: Long)
    suspend fun deleteMany(ids: Set<Long>)

    /** Apaga só o histórico do Oráculo. Tarô e Dedos continuam intactos. */
    suspend fun clearAll()
}
