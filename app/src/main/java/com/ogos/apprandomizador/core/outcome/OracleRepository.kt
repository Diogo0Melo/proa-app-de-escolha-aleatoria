package com.ogos.apprandomizador.core.outcome

import com.ogos.apprandomizador.core.database.OracleReadingEntity
import com.ogos.apprandomizador.core.database.dao.OracleDao

class OracleRepository(private val dao: OracleDao) : IOracleRepository {
    override val stats = dao.observeStats()

    override suspend fun record(modeId: String, outcome: StoredOutcome): Long {
        require(modeId.isNotBlank())
        return dao.insert(
            OracleReadingEntity(modeId = modeId, outcomeJson = StoredOutcomeCodec.encode(outcome))
        )
    }

    override suspend fun attachAiReading(recordId: Long, reading: StoredAiReading) {
        val entity = dao.getById(recordId) ?: return
        // Só registros de oráculo recebem leitura. Qualquer outro formato é ignorado.
        val outcome = StoredOutcomeCodec.decode(entity.outcomeJson) as? StoredOutcome.Oracle ?: return
        dao.updateOutcomeJson(recordId, StoredOutcomeCodec.encode(outcome.copy(aiReading = reading)))
    }
}
