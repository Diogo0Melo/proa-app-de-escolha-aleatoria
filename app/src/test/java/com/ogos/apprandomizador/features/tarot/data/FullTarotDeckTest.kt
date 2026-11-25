package com.ogos.apprandomizador.features.tarot.data

import com.ogos.apprandomizador.features.tarot.domain.Suit
import org.junit.Assert.*
import org.junit.Test

/** Integridade do baralho completo: 22 Maiores + 56 Menores = 78 cartas, ids únicos e conteúdo são. */
class FullTarotDeckTest {
    @Test fun `baralho completo tem 78 cartas com ids unicos numeracao e conteudo saos`() {
        val full = FullTarotDeck.getDeck()
        assertEquals(MajorArcanaDeck.getDeck() + MinorArcanaDeck.getDeck(), full)
        assertEquals(78, full.size)
        assertEquals(full.size, full.map { it.id }.distinct().size)

        val majors = full.filter { it.suit == Suit.MAJOR }
        val minors = full.filter { it.suit != Suit.MAJOR }
        assertEquals(22, majors.size)
        assertEquals(56, minors.size)

        // Compatibilidade com histórico: Maiores mantêm ids e numeração originais (0..21).
        assertEquals((0..21).map { it.toString().padStart(2, '0') }, majors.map { it.id })
        assertEquals((0..21).toList(), majors.map { it.number })

        // Menores: 14 por naipe, numeração 1..14 e id com prefixo do naipe.
        assertEquals(setOf(Suit.WANDS, Suit.CUPS, Suit.SWORDS, Suit.PENTACLES), minors.map { it.suit }.toSet())
        val prefixes = mapOf(Suit.WANDS to "w", Suit.CUPS to "c", Suit.SWORDS to "s", Suit.PENTACLES to "p")
        prefixes.forEach { (suit, prefix) ->
            val cards = full.filter { it.suit == suit }
            assertEquals(14, cards.size)
            assertEquals((1..14).toList(), cards.map { it.number }.sorted())
            assertEquals((1..14).map { prefix + "%02d".format(it) }, cards.map { it.id })
        }

        // Nomes únicos e não vazios em todo o baralho.
        assertEquals(full.size, full.map { it.name }.distinct().size)
        assertTrue(full.all { it.name.isNotBlank() })

        // Orientações sãs: três palavras-chave não vazias e essência não vazia em ambas as posições.
        full.forEach { card ->
            listOf(card.upright, card.reversed).forEach { meaning ->
                assertEquals("${card.id} keywords", 3, meaning.keywords.size)
                assertTrue("${card.id} keyword vazia", meaning.keywords.all { it.isNotBlank() })
                assertFalse("${card.id} essence vazia", meaning.essence.isBlank())
            }
        }
    }
}
