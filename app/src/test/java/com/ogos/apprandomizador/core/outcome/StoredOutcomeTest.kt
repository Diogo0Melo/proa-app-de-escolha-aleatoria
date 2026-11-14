package com.ogos.apprandomizador.core.outcome

import com.ogos.apprandomizador.core.outcome.StoredOutcome
import com.ogos.apprandomizador.core.outcome.StoredTarotCard
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

class StoredOutcomeTest {
    @Test fun `round trip salva somente spread id da carta e orientacao`() {
        val original: StoredOutcome = StoredOutcome.Tarot("PAST_PRESENT_FUTURE", listOf(StoredTarotCard("tower", true)))
        val encoded = Json.encodeToString(original)
        assertEquals(original, Json.decodeFromString<StoredOutcome>(encoded))
        assertFalse(encoded.contains("question"))
        assertFalse(encoded.contains("essence"))
        assertFalse(encoded.contains("reading"))
    }

    @Test fun `sorteio dos dedos salva so indice, quantidade e sentido`() {
        val original: StoredOutcome = StoredOutcome.Fingers(fingerIndex = 2, direction = "CLOCKWISE", fingerCount = 4)
        val encoded = Json.encodeToString(original)
        assertEquals(original, Json.decodeFromString<StoredOutcome>(encoded))
        assertTrue(encoded.contains("fingers"))
        assertFalse(encoded.contains("position"))
        assertFalse(encoded.contains("color"))
    }

    @Test fun `resposta sim nao usa apenas o identificador da resposta`() {
        val encoded = Json.encodeToString<StoredOutcome>(StoredOutcome.YesNo("YES"))
        assertTrue(encoded.contains("YES"))
        assertFalse(encoded.contains("question"))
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
