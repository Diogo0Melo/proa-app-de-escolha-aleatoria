package com.ogos.apprandomizador.features.tarot.domain

import org.junit.Assert.*
import org.junit.Test

class ReadingJsonParserTest {
    private val fool = TarotCard("00", 0, "O Louco", CardMeaning(listOf("começo"), "essência"), CardMeaning(listOf("medo"), "essência invertida"))
    private val magician = TarotCard("01", 1, "O Mago", CardMeaning(listOf("foco"), "essência"), CardMeaning(listOf("bloqueio"), "essência invertida"))
    private val tower = TarotCard("16", 16, "A Torre", CardMeaning(listOf("ruptura"), "essência"), CardMeaning(listOf("tensão"), "essência invertida"))
    private val single = listOf(DrawnCard(fool, false, SpreadPosition.SINGLE))
    private val threeCards = listOf(
        DrawnCard(magician, false, SpreadPosition.PAST),
        DrawnCard(tower, true, SpreadPosition.PRESENT),
        DrawnCard(fool, false, SpreadPosition.FUTURE)
    )

    @Test fun `parse tolerante aceita JSON cercado e rejeita texto livre ou sem secoes`() {
        val raw = "antes ```json\n{\"summary\":\"Resumo\",\"sections\":[{\"position\":\"SINGLE\",\"text\":\"Texto\"}]}\n``` depois"
        val result = ReadingJsonParser.parse(raw, single)
        assertNotNull(result)
        assertEquals("Resumo", result!!.summary)
        assertEquals("Texto", result.sections.single().text)

        assertNull(ReadingJsonParser.parse("Leitura em texto livre", single))
        assertNull(ReadingJsonParser.parse("{\"other\":true}", single))
        assertNull(ReadingJsonParser.parse("{\"sections\":[{\"position\":\"SINGLE\",\"text\":\"   \"}]}", single))
    }

    @Test fun `titulo da secao vem da carta sorteada e nao do modelo`() {
        val raw = "{\"sections\":[{\"position\":\"SINGLE\",\"title\":\"Titulo inventado\",\"text\":\"Texto\"}]}"
        assertEquals("O Louco", ReadingJsonParser.parse(raw, single)!!.sections.single().title)
    }

    @Test fun `secoes seguem a ordem do sorteio descartam posicoes inventadas ou repetidas`() {
        val invented = ReadingJsonParser.parse(
            "{\"sections\":[{\"position\":\"FUTURE\",\"text\":\"inventada\"},{\"position\":\"SINGLE\",\"text\":\"valida\"}]}",
            single
        )!!
        assertEquals(1, invented.sections.size)
        assertEquals("valida", invented.sections.single().text)

        val raw = "{\"sections\":[" +
            "{\"position\":\"FUTURE\",\"text\":\"f\"}," +
            "{\"position\":\"PAST\",\"text\":\"p1\"}," +
            "{\"position\":\"PAST\",\"text\":\"p2\"}," +
            "{\"position\":\"PRESENT\",\"text\":\"pr\"}]}"
        val sections = ReadingJsonParser.parse(raw, threeCards)!!.sections
        assertEquals(listOf(SpreadPosition.PAST, SpreadPosition.PRESENT, SpreadPosition.FUTURE), sections.map { it.position })
        assertEquals("p1", sections.first().text)

        // Posição ausente cai na ordem do sorteio.
        val fallback = ReadingJsonParser.parse("{\"sections\":[{\"text\":\"Texto\"}]}", single)!!
        assertEquals(SpreadPosition.SINGLE, fallback.sections.single().position)
        assertEquals("O Louco", fallback.sections.single().title)
    }
}
