package com.ogos.apprandomizador.core.database

import com.ogos.apprandomizador.core.model.RaffleItem
import java.time.Instant
import org.junit.Assert.*
import org.junit.Test

class ConvertersTest {
    private val converters = Converters()

    @Test fun `round trip de itens sobrevive ao codec e chave desconhecida e ignorada`() {
        val items = listOf(RaffleItem("Pizza", 0xFF112233L), RaffleItem("Sushi", 0xFF445566L))
        val encoded = converters.fromRaffleItemList(items)
        assertEquals(items, converters.toRaffleItemList(encoded))

        val registroAntigo = """[{"name":"Cara","color":42,"campoAntigo":"ignorar"}]"""
        assertEquals(listOf(RaffleItem("Cara", 42L)), converters.toRaffleItemList(registroAntigo))
    }

    @Test fun `round trip de Instant para Long preserva o valor e nulos passam direto`() {
        val epochMilli = 1_700_000_000_000L
        val instant = Instant.ofEpochMilli(epochMilli)
        assertEquals(epochMilli, converters.fromInstant(instant))
        assertEquals(instant, converters.toInstant(epochMilli))
        assertNull(converters.fromInstant(null))
        assertNull(converters.toInstant(null))
    }
}
