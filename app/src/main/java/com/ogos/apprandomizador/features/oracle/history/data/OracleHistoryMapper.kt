package com.ogos.apprandomizador.features.oracle.history.data

import com.ogos.apprandomizador.core.database.OracleReadingEntity
import com.ogos.apprandomizador.core.outcome.StoredOutcome
import com.ogos.apprandomizador.core.outcome.StoredOutcomeCodec
import com.ogos.apprandomizador.features.oracle.history.domain.OracleHistoryItem

/**
 * Converte uma linha do banco em item do histórico. Retorna nulo para JSON ilegível e para
 * formatos que não são do oráculo, então uma linha ruim nunca derruba a lista inteira.
 */
internal fun OracleReadingEntity.toHistoryItemOrNull(): OracleHistoryItem? {
    val outcome = StoredOutcomeCodec.decode(outcomeJson) ?: return null
    return when (outcome) {
        is StoredOutcome.Oracle -> OracleHistoryItem(
            id = id,
            drawnAt = drawnAt,
            answer = outcome.answer,
            answerColor = outcome.answerColor,
            sourceTopic = outcome.sourceTopic,
            question = outcome.question,
            aiReading = outcome.aiReading
        )
        // Formato antigo do Sim ou Não: sem pergunta, sem cor e sem leitura.
        is StoredOutcome.YesNo -> OracleHistoryItem(
            id = id,
            drawnAt = drawnAt,
            answer = outcome.answer,
            answerColor = null,
            sourceTopic = null,
            question = null,
            aiReading = null
        )
        is StoredOutcome.Tarot, is StoredOutcome.Fingers -> null
    }
}
