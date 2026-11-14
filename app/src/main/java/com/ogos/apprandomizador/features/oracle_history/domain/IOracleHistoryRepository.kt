package com.ogos.apprandomizador.features.oracle_history.domain

import kotlinx.coroutines.flow.Flow

interface IOracleHistoryRepository {
    /** Tiragens do Oráculo, da mais recente para a mais antiga. */
    fun observeHistory(): Flow<List<OracleHistoryItem>>

    /** Apaga uma tiragem do Oráculo. Não afeta outros modos. */
    suspend fun delete(id: Long)

    /** Apaga só o histórico do Oráculo. Tarô e Dedos continuam intactos. */
    suspend fun clearAll()
}
