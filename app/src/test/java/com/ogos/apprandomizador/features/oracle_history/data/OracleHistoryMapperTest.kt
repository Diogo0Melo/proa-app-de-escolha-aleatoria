package com.ogos.apprandomizador.features.oracle_history.data

import com.ogos.apprandomizador.core.database.OracleReadingEntity
import com.ogos.apprandomizador.core.outcome.ORACLE_MODE_ID
import com.ogos.apprandomizador.core.outcome.StoredAiReading
import com.ogos.apprandomizador.core.outcome.StoredOutcome
import com.ogos.apprandomizador.core.outcome.StoredOutcomeCodec
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class OracleHistoryMapperTest {
    private val drawnAt = Instant.parse("2026-11-11T21:05:00Z")

    private fun row(id: Long, json: String) =
        OracleReadingEntity(id = id, modeId = ORACLE_MODE_ID, outcomeJson = json, drawnAt = drawnAt)

    @Test fun `converte oracle com pergunta e leitura, e tolera registros antigos e do Sim ou Nao`() {
        val rich = row(
            1,
            StoredOutcomeCodec.encode(
                StoredOutcome.Oracle(
                    answer = "SIM",
                    question = "Devo mudar?",
                    answerColor = 0xFF009600L,
                    aiReading = StoredAiReading(reading = "Leitura", title = "Título")
                )
            )
        )
        val legacyOracle = row(2, """{"type":"oracle","answer":"NÃO"}""")
        val legacyYesNo = row(3, """{"type":"yes_no","answer":"YES"}""")

        val items = listOf(rich, legacyOracle, legacyYesNo).mapNotNull { it.toHistoryItemOrNull() }

        assertEquals(3, items.size)
        assertEquals("Devo mudar?", items[0].question)
        assertEquals(0xFF009600L, items[0].answerColor)
        assertEquals("Leitura", items[0].aiReading?.reading)
        assertNull(items[1].question)
        assertNull(items[1].answerColor)
        assertNull(items[1].aiReading)
        assertEquals("YES", items[2].answer)
        assertNull(items[2].question)
    }

    @Test fun `json ilegivel e registros de tarô ou dedos sao ignorados`() {
        assertNull(row(4, "{quebrado").toHistoryItemOrNull())
        assertNull(row(5, """{"type":"tarot","spread":"X","cards":[]}""").toHistoryItemOrNull())
        assertNull(row(6, """{"type":"fingers","fingerIndex":1,"direction":"CLOCKWISE","fingerCount":3}""").toHistoryItemOrNull())
    }
}
