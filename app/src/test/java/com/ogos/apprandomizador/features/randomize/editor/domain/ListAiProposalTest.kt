package com.ogos.apprandomizador.features.randomize.editor.domain

import com.ogos.apprandomizador.core.color.AutomaticItemColors
import com.ogos.apprandomizador.core.color.ItemColorStrategy
import com.ogos.apprandomizador.core.entropy.EntropySource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ListAiProposalTest {
    private val colors = AutomaticItemColors(object : EntropySource {
        override fun nextSeed(): ByteArray = error("Sem entropia de sorteio")
        override fun fallbackNextInt(bound: Int): Int = bound - 1
    })

    @Test fun `proposta preserva itens existentes e resolve cores validas e faltantes`() {
        val previous = listOf(EditorRow(15, "Pizza", 0xFF123456, quantity = 2, enabled = false))
        val proposal = ListAiProposal("Jantar", listOf(
            ProposedItem("Pizza", 3, null, key = 15),
            ProposedItem("Sopa", 1, 0xFFABCD00),
            ProposedItem("Massa", 1, null),
        ))
        val preview = proposal.resolve(previous, true, ItemColorStrategy.SPECTRUM, colors)!!
        assertEquals(listOf(ItemColorStrategy.SPECTRUM.palette.last(), 0xFFABCD00L, ItemColorStrategy.SPECTRUM.palette[1]), preview.rows.map { it.color })
        assertEquals(listOf(3, 1, 1), preview.rows.map { it.quantity })
        assertFalse(preview.rows.first().enabled)
        assertTrue(preview.rows[1].enabled)
        assertEquals(2, preview.fallbackColors)
        assertEquals(3, preview.rows.map { it.key }.distinct().size)
        val noAiColors = proposal.resolve(previous, false, ItemColorStrategy.SPECTRUM, colors)!!
        assertEquals(ItemColorStrategy.SPECTRUM.palette[0], noAiColors.rows[1].color)
        assertEquals(0xFF123456L, noAiColors.rows[0].color)
    }

    @Test fun `proposta invalida nao chega ao editor`() {
        val items = listOf(ProposedItem("A", 1, 0xFF123456), ProposedItem("A", 2, 0xFF123456))
        val invalid = ListAiProposal("Teste", items)
        assertNull(invalid.resolve(emptyList(), true, ItemColorStrategy.SPECTRUM, colors))
        assertNull(invalid.copy(items = listOf(ProposedItem("A", 1, null))).resolve(emptyList(), false, ItemColorStrategy.SPECTRUM, colors))
        assertNull(invalid.copy(items = listOf(ProposedItem("A", 0, null), ProposedItem("B", 1, null))).resolve(emptyList(), false, ItemColorStrategy.SPECTRUM, colors))
    }

    @Test fun `chaves preservam homonimos ao reordenar renomear e remover`() {
        val previous = listOf(
            EditorRow(11, "Pizza", 0xFF123456, enabled = false),
            EditorRow(12, "Pizza", 0xFF654321),
            EditorRow(13, "Pizza", 0xFF112233),
        )
        val raw = """{"title":"Jantar","items":[{"key":12,"name":"Pizza"},{"key":11,"name":"Pizza doce"},{"key":null,"name":"Pizza"}]}"""
        val proposal = ListAiProposalCodec.parse(raw, false)!!
        val rows = proposal.resolve(previous, false, ItemColorStrategy.SPECTRUM, colors)!!.rows

        assertEquals(listOf(12L, 11L), rows.take(2).map { it.key })
        assertEquals(listOf(0xFF654321, 0xFF123456, ItemColorStrategy.SPECTRUM.palette[1]), rows.map { it.color })
        assertEquals(listOf(true, false, true), rows.map { it.enabled })
        assertTrue(rows.last().key !in previous.map { it.key })

        for (invalid in listOf(raw.replace("key\":12", "key\":13").replace("key\":11", "key\":13"), raw.replace("key\":12", "key\":99"))) {
            assertNull(ListAiProposalCodec.parse(invalid, false)!!.resolve(previous, false, ItemColorStrategy.SPECTRUM, colors))
        }
    }

    @Test fun `codec solicita e aceita cores somente quando ativado`() {
        val raw = """{"title":"Lista","items":[{"key":1,"name":"A","color":"#00FFAB"},{"key":null,"name":"B","quantity":2,"color":"errada"}]}"""
        val enabled = ListAiProposalCodec.parse(raw, true)!!
        assertEquals(0xFF00FFABL, enabled.items[0].color)
        assertNull(enabled.items[1].color)
        assertEquals(1, enabled.items[0].quantity)
        assertTrue(ListAiProposalCodec.parse(raw, false)!!.items.all { it.color == null })
        assertNull(ListAiProposalCodec.parse("""{"title":"X","items":[{"key":null,"name":"A","quantity":"2"}]}""", true))
        assertNull(ListAiProposalCodec.parse(raw.replace("\"key\":1,", ""), true))
        for (invalidKey in listOf("\"1\"", "1.0", "true", "[]", "{}", "9223372036854775808")) {
            assertNull(ListAiProposalCodec.parse(raw.replace("\"key\":1", "\"key\":$invalidKey"), true))
        }
        val current = listOf(EditorRow(1, "A", 0xFF123456))
        val off = ListAiProposalCodec.prompt("Adicionar B", "Lista", current, false)
        val on = ListAiProposalCodec.prompt("Adicionar B", "Lista", current, true)
        assertTrue(off.contains("\"key\":1"))
        assertFalse(off.contains("\"color\""))
        assertTrue(on.contains("\"color\""))
        assertTrue(on.contains("#123456"))
        assertNotNull(ListAiProposalCodec.parse("```json\n$raw\n```", true))
    }
}
