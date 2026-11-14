package com.ogos.apprandomizador.features.oracle_history.domain

import com.ogos.apprandomizador.core.outcome.StoredAiReading
import java.time.Instant

/**
 * Uma tiragem do Oráculo como o histórico a mostra. Não carrega nada de tela.
 * [sourceTopic] nulo significa oráculo clássico. [answerColor] nulo significa registro antigo sem cor.
 */
data class OracleHistoryItem(
    val id: Long,
    val drawnAt: Instant,
    val answer: String,
    val answerColor: Long?,
    val sourceTopic: String?,
    val question: String?,
    val aiReading: StoredAiReading?
)
