package com.ogos.apprandomizador.core.outcome

import kotlinx.serialization.json.Json

/**
 * Único ponto que converte [StoredOutcome] de e para JSON. O discriminador é "type" e campos
 * nulos não são escritos, então registros antigos continuam legíveis sem migração.
 */
object StoredOutcomeCodec {
    private val json = Json {
        classDiscriminator = "type"
        ignoreUnknownKeys = true
    }

    fun encode(outcome: StoredOutcome): String =
        json.encodeToString(StoredOutcome.serializer(), outcome)

    /** Nulo quando o JSON não pode ser lido. Quem chama decide o que fazer com o registro. */
    fun decode(raw: String): StoredOutcome? = try {
        json.decodeFromString(StoredOutcome.serializer(), raw)
    } catch (_: IllegalArgumentException) {
        // SerializationException herda de IllegalArgumentException, então cobre JSON inválido.
        null
    }
}
