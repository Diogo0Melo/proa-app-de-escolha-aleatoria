package com.ogos.apprandomizador.features.tarot.domain

import com.ogos.apprandomizador.features.tarot.data.FullTarotDeck
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OfflineReadingInterpreterTest {
    @Test fun `todas as orientacoes produzem texto util e a leitura usa pergunta e posicoes`() = runBlocking {
        val interpreter = OfflineReadingInterpreter()
        val deck = FullTarotDeck.getDeck()

        deck.forEach { card ->
            listOf(card.upright, card.reversed).forEachIndexed { index, meaning ->
                val drawn = DrawnCard(card, index == 1, SpreadPosition.SINGLE)
                val reading = interpreter.interpret(null, listOf(drawn))
                assertTrue(reading.summary.isNotBlank())
                assertTrue(reading.sections.single().text.isNotBlank())
                assertFalse(reading.sections.single().text.contains('{'))
                assertFalse(reading.sections.single().text.contains('}'))
                assertTrue(meaning.essence.isNotBlank())
            }
        }

        // Contexto da pergunta e rótulos de posição aparecem na leitura.
        val reading = interpreter.interpret("Devo mudar?", listOf(
            DrawnCard(deck[0], false, SpreadPosition.PAST),
            DrawnCard(deck[1], true, SpreadPosition.PRESENT),
            DrawnCard(deck[2], false, SpreadPosition.FUTURE)
        ))
        assertTrue(reading.summary.contains("Devo mudar?"))
        assertTrue(reading.sections.map { it.title }.any { it.startsWith("Passado") })
        assertTrue(reading.sections.map { it.title }.any { it.startsWith("Presente") })
        assertTrue(reading.sections.map { it.title }.any { it.startsWith("Futuro") })
    }
}
