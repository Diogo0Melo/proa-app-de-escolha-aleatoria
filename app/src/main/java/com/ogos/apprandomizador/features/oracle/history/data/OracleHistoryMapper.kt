package com.ogos.apprandomizador.features.oracle.history.data

import com.ogos.apprandomizador.core.database.OracleReadingEntity
import com.ogos.apprandomizador.core.outcome.StoredOutcome
import com.ogos.apprandomizador.core.outcome.StoredOutcomeCodec
import com.ogos.apprandomizador.features.oracle.history.domain.OracleHistoryItem

/**
 * Converte uma linha do banco em item do histórico. Retorna nulo para JSON ilegível e para
 * formatos que não são do oráculo, então uma linha ruim nunca derruba a lista inteira.
 */
internal fun OracleReadingEntity.toHistoryItemOrNull(decryptedJson: String): OracleHistoryItem? {
    val outcome = StoredOutcomeCodec.decode(decryptedJson) ?: return null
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
        is StoredOutcome.Tarot, is StoredOutcome.Fingers -> null
    }
}
