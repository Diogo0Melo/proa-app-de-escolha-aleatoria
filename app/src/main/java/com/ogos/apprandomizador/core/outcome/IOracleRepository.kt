package com.ogos.apprandomizador.core.outcome

import com.ogos.apprandomizador.core.database.OracleModeStats
import com.ogos.apprandomizador.core.model.ListConfiguration
import kotlinx.coroutines.flow.Flow

interface IOracleRepository {
    val stats: Flow<List<OracleModeStats>>

    /** Grava um uso e devolve o id do registro, para que a leitura da IA possa ser anexada depois. */
    suspend fun record(modeId: String, outcome: StoredOutcome): Long

    suspend fun recordListOutcome(outcome: StoredOutcome.Oracle, configuration: ListConfiguration?): Long

    /** Anexa a leitura da IA a um registro de oráculo já gravado. Sem efeito se o registro não existir. */
    suspend fun attachAiReading(recordId: Long, reading: StoredAiReading)

    /** Retorna true se a leitura foi anexada ao registro original do Tarô. */
    suspend fun attachTarotAiReading(recordId: Long, reading: StoredTarotAiReading): Boolean
}
