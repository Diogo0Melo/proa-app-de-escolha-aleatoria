package com.ogos.apprandomizador.features.randomize.editor.domain

import com.ogos.apprandomizador.core.model.ItemList
import com.ogos.apprandomizador.core.model.RaffleItem
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ListValidatorTest {

    @Test
    fun `drawPool expande quantidades e respeita enabled`() {
        val a = RaffleItem("A", 0xFF111111L, enabled = true, quantity = 3)
        val b = RaffleItem("B", 0xFF222222L, enabled = false, quantity = 5)
        val c = RaffleItem("C", 0xFF333333L, enabled = true, quantity = 1)
        val list = ItemList(items = listOf(a, b, c), createdAt = Instant.EPOCH)

        assertEquals(listOf(a, a, a, c), list.drawPool)
    }

    @Test
    fun `validate rejeita titulo vazio minimo de itens limites e duplicata nome mais cor`() {
        val tooLong = "x".repeat(31)
        val dupColor = 0xFFAA0000L
        val diffColor = 0xFF00AA00L

        val invalid = ListValidator.validate(
            topic = "   ",
            rows = listOf(
                EditorRow(1L, "Pizza", dupColor, quantity = 1),
                EditorRow(2L, " pizza ", dupColor, quantity = 2),
                EditorRow(3L, "Pizza", diffColor, quantity = 100),
                EditorRow(4L, tooLong, diffColor, quantity = 1),
            ),
        )
        assertFalse(invalid.isValid)
        assertEquals(TitleError.EMPTY, invalid.titleError)
        assertEquals(RowError.DUPLICATE, invalid.rowErrors[2L])
        assertEquals(RowError.INVALID_QUANTITY, invalid.rowErrors[3L])
        assertEquals(RowError.TOO_LONG, invalid.rowErrors[4L])

        val fewItems = ListValidator.validate(
            topic = "Comida",
            rows = listOf(
                EditorRow(1L, "Pizza", dupColor, quantity = 1),
                EditorRow(2L, "   ", diffColor, quantity = 1),
            ),
        )
        assertFalse(fewItems.isValid)
        assertTrue(fewItems.tooFewItems)

        val valid = ListValidator.validate(
            topic = "Comida",
            rows = listOf(
                EditorRow(1L, "Pizza", dupColor, quantity = 2),
                EditorRow(2L, "Pizza", diffColor, quantity = 99),
                EditorRow(3L, "", diffColor, quantity = 1),
            ),
        )
        assertTrue(valid.isValid)
    }

    @Test
    fun `normalizeRows mantem ultima vazia e preserva vazias intermediarias`() {
        var nextKey = 10L
        val createEmpty = { EditorRow(key = nextKey++, color = 0xFF123456L) }

        val initial = ListValidator.normalizeRows(emptyList(), createEmpty)
        assertEquals(1, initial.size)
        assertTrue(initial.last().isEmpty)

        val typedFirst = initial.map { it.copy(name = "Item A") }
        val afterFirst = ListValidator.normalizeRows(typedFirst, createEmpty)
        assertEquals(2, afterFirst.size)
        assertFalse(afterFirst[0].isEmpty)
        assertTrue(afterFirst[1].isEmpty)

        val clearedMiddle = listOf(afterFirst[0].copy(name = ""), afterFirst[1])
        val afterClear = ListValidator.normalizeRows(clearedMiddle, createEmpty)
        assertEquals(2, afterClear.size)
        assertTrue(afterClear[0].isEmpty)
        assertTrue(afterClear[1].isEmpty)
    }

    @Test
    fun `hasUnsavedChanges ignora linhas vazias e detecta alteracoes reais`() {
        val originalItems = listOf(
            RaffleItem("A", 0xFF111111L, quantity = 1),
            RaffleItem("B", 0xFF222222L, quantity = 2),
        )
        val sameRowsWithBlanks = listOf(
            EditorRow(1L, "A", 0xFF111111L, quantity = 1),
            EditorRow(2L, "  ", 0xFF999999L, quantity = 1),
            EditorRow(3L, "B", 0xFF222222L, quantity = 2),
            EditorRow(4L, "", 0xFF888888L, quantity = 1),
        )
        assertFalse(
            ListValidator.hasUnsavedChanges(
                originalTopic = "Lista",
                originalItems = originalItems,
                currentTopic = "Lista",
                currentRows = sameRowsWithBlanks,
            )
        )

        val changedQty = sameRowsWithBlanks.map {
            if (it.key == 1L) it.copy(quantity = 2) else it
        }
        assertTrue(
            ListValidator.hasUnsavedChanges(
                originalTopic = "Lista",
                originalItems = originalItems,
                currentTopic = "Lista",
                currentRows = changedQty,
            )
        )
    }
}
