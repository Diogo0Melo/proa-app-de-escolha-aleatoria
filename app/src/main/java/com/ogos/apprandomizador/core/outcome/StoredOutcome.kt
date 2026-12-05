package com.ogos.apprandomizador.core.outcome

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
sealed interface StoredOutcome {
    /**
     * Resposta do oráculo.
     * - [sourceTopic] é nulo no oráculo clássico.
     * - [question] existe só quando o usuário escreveu ou ditou uma pergunta. Registros antigos não a têm.
     * - [answerColor] é a cor ARGB da resposta na revelação. Nulo em registros antigos.
     * - [aiReading] é anexada depois da revelação, quando a IA entrega a leitura.
     * Campos novos são opcionais: o JSON antigo continua válido sem migração.
     */
    @Serializable @SerialName("oracle")
    data class Oracle(
        val answer: String,
        val sourceTopic: String? = null,
        val question: String? = null,
        val answerColor: Long? = null,
        val aiReading: StoredAiReading? = null,
        val sourceListId: Long? = null,
        val resultItemId: String? = null
    ) : StoredOutcome

    @Serializable @SerialName("tarot")
    data class Tarot(
        val spread: String,
        val cards: List<StoredTarotCard>,
        val offlineReading: StoredTarotReading,
        val question: String? = null,
        val aiReading: StoredTarotAiReading? = null
    ) : StoredOutcome

    /**
     * Sorteio por dedos. [fingerIndex] é a posição do vencedor na lista de dedos no
     * momento da revelação (0-based). [direction] é o `name` de FingersDirection.
     * Nenhuma coordenada é salva: só o necessário para estatística.
     */
    @Serializable @SerialName("fingers")
    data class Fingers(
        val fingerIndex: Int,
        val direction: String,
        val fingerCount: Int
    ) : StoredOutcome
}

@Serializable
data class StoredTarotCard(val cardId: String, val reversed: Boolean)

@Serializable
data class StoredTarotReadingSection(val position: String, val title: String, val text: String)

@Serializable
data class StoredTarotReading(
    val summary: String,
    val sections: List<StoredTarotReadingSection>,
    val title: String? = null,
    val opening: String? = null,
    val guidance: String? = null,
    val synthesis: String? = null
)

@Serializable
data class StoredTarotAiReading(val reading: StoredTarotReading, val model: String? = null)

/** Leitura da IA guardada junto de um uso do oráculo. [model] é o id do modelo que respondeu. */
@Serializable
data class StoredAiReading(
    val title: String? = null,
    val essence: String? = null,
    val reading: String,
    val affirmation: String? = null,
    val model: String? = null
)
