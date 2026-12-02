package com.ogos.apprandomizador.core.outcome

import com.ogos.apprandomizador.core.outcome.StoredOutcome
import com.ogos.apprandomizador.core.outcome.StoredTarotCard
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

class StoredOutcomeTest {
    @Test fun `tarot preserva pergunta, cartas ordenadas e snapshots completos`() {
        val offline = StoredTarotReading("Resumo apresentado", listOf(
            StoredTarotReadingSection("PAST", "A Torre", "Texto offline")
        ))
        val original = StoredOutcome.Tarot(
            spread = "PAST_PRESENT_FUTURE",
            cards = listOf(StoredTarotCard("16", true), StoredTarotCard("17", false), StoredTarotCard("18", true)),
            offlineReading = offline,
            question = "O que muda?",
            aiReading = StoredTarotAiReading(
                offline.copy(title = "Título", opening = "Abertura", guidance = "Orientação", synthesis = "Síntese"),
                "modelo"
            )
        )
        assertEquals(original, StoredOutcomeCodec.decode(StoredOutcomeCodec.encode(original)))
    }

    @Test fun `sorteio dos dedos salva so indice, quantidade e sentido`() {
        val original: StoredOutcome = StoredOutcome.Fingers(fingerIndex = 2, direction = "CLOCKWISE", fingerCount = 4)
        val encoded = Json.encodeToString(original)
        assertEquals(original, Json.decodeFromString<StoredOutcome>(encoded))
        assertTrue(encoded.contains("fingers"))
        assertFalse(encoded.contains("position"))
        assertFalse(encoded.contains("color"))
    }

    @Test fun `oracle com pergunta, cor e leitura da IA sobrevive ao codec`() {
        val original = StoredOutcome.Oracle(
            answer = "SIM",
            sourceTopic = "Carreira",
            question = "Devo mudar?",
            answerColor = 0xFF009600L,
            aiReading = StoredAiReading(
                title = "A ponte já está firme",
                essence = "movimento consciente",
                reading = "Leitura curta",
                affirmation = "Avance",
                model = "gpt-test"
            )
        )
        assertEquals(original, StoredOutcomeCodec.decode(StoredOutcomeCodec.encode(original)))
    }

    @Test fun `oracle sem pergunta nem leitura nao escreve esses campos no banco`() {
        val encoded = StoredOutcomeCodec.encode(StoredOutcome.Oracle(answer = "NÃO"))
        assertFalse(encoded.contains("question"))
        assertFalse(encoded.contains("aiReading"))
        assertFalse(encoded.contains("answerColor"))
    }

    @Test fun `registro antigo do oracle, sem os campos novos, continua legivel`() {
        val decoded = StoredOutcomeCodec.decode("""{"type":"oracle","answer":"SIM"}""")
        assertEquals(StoredOutcome.Oracle(answer = "SIM"), decoded)
    }

    @Test fun `json ilegivel vira nulo em vez de derrubar a leitura`() {
        assertNull(StoredOutcomeCodec.decode("{isto não é json"))
    }
}
