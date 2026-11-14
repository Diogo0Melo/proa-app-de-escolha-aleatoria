package com.ogos.apprandomizador.features.oracle.domain

import com.ogos.apprandomizador.core.outcome.StoredAiReading

/** Leitura da IA sobre uma resposta já sorteada. Comenta a resposta e nunca a substitui. */
data class OracleReading(
    val title: String?,
    val essence: String?,
    val reading: String,
    val affirmation: String?
)

/** Forma guardada da leitura, anexada ao uso do oráculo no histórico. [model] é o modelo que respondeu. */
fun OracleReading.toStored(model: String?): StoredAiReading = StoredAiReading(
    title = title,
    essence = essence,
    reading = reading,
    affirmation = affirmation,
    model = model
)
