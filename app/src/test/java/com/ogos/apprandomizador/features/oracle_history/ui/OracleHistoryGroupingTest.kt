package com.ogos.apprandomizador.features.oracle_history.ui

import com.ogos.apprandomizador.features.oracle_history.domain.OracleHistoryItem
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OracleHistoryGroupingTest {
    private val zone = ZoneId.of("America/Sao_Paulo")
    // Sábado, 14 de novembro de 2026: a semana começa no domingo, 8 de novembro.
    private val now = ZonedDateTime.of(2026, 11, 14, 15, 0, 0, 0, zone).toInstant()

    private fun at(day: Int, hour: Int, minute: Int = 0) =
        ZonedDateTime.of(2026, 11, day, hour, minute, 0, 0, zone).toInstant()

    private fun item(id: Long, drawnAt: java.time.Instant, question: String? = "pergunta $id") =
        OracleHistoryItem(id, drawnAt, "SIM", null, null, question, null)

    @Test fun `agrupa em hoje, ontem, esta semana e anteriores, mantendo a ordem dentro de cada secao`() {
        val items = listOf(
            item(1, at(14, 9)),          // hoje
            item(2, at(13, 21)),         // ontem
            item(3, at(11, 18, 5)),      // quarta, nesta semana
            item(4, at(8, 10)),          // domingo, início da semana
            item(5, at(7, 23)),          // sábado da semana anterior
            item(6, at(14, 8)),          // hoje, mais antigo que o item 1 mas listado depois
        )

        val groups = groupHistory(items, now, zone)

        assertEquals(
            listOf(HistorySection.TODAY, HistorySection.YESTERDAY, HistorySection.THIS_WEEK, HistorySection.OLDER),
            groups.map { it.section }
        )
        assertEquals(listOf(1L, 6L), groups[0].items.map { it.id })
        assertEquals(listOf(2L), groups[1].items.map { it.id })
        assertEquals(listOf(3L, 4L), groups[2].items.map { it.id })
        assertEquals(listOf(5L), groups[3].items.map { it.id })
    }

    @Test fun `lista vazia nao gera secoes`() {
        assertTrue(groupHistory(emptyList(), now, zone).isEmpty())
    }

    @Test fun `busca pega so perguntas, sem diferenciar maiusculas e ignorando espacos nas bordas`() {
        val items = listOf(
            item(1, at(14, 9), "Devo aceitar a PROPOSTA?"),
            item(2, at(14, 10), "Vale a pena insistir?"),
            item(3, at(14, 11), question = null),
        )

        assertEquals(listOf(1L), filterByQuery(items, "  proposta ").map { it.id })
        assertEquals(3, filterByQuery(items, "").size)
        assertTrue(filterByQuery(items, "sem resultado").isEmpty())
    }

    @Test fun `hora de hoje e so o horario, dias anteriores mostram dia e hora`() {
        assertEquals("09:00", historyTimeLabel(at(14, 9), now, zone))
        val older = historyTimeLabel(at(11, 18, 5), now, zone)
        assertTrue(older.startsWith("11 "))
        assertTrue(older.endsWith("18:05"))
    }
}
