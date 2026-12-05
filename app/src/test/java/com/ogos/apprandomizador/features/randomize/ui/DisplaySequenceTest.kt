package com.ogos.apprandomizador.features.randomize.ui

import com.ogos.apprandomizador.core.model.RaffleItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class DisplaySequenceTest {
    @Test fun manualShufflePreservesSlotIdentityQuantityAndDisabledPositions() {
        val items = listOf(
            RaffleItem("A", 1L, quantity = 3),
            RaffleItem("A", 2L),
            RaffleItem("B", 3L, enabled = false, quantity = 2)
        )
        val slots = buildDisplaySequence(items)
        val original = slots.indices.toList()
        val shuffled = shuffleDisplayOrder(original, slots, ByteArray(32) { it.toByte() })
        assertNotEquals(original, shuffled)
        assertEquals(original, shuffled.sorted())
        assertEquals(listOf(4, 5), shuffled.filter { !slots[it].item.enabled })
        assertEquals(4, shuffled[4])
        assertEquals(5, shuffled[5])
        val updated = buildDisplaySequence(items.map { it.copy(enabled = true) })
        assertEquals(shuffled.map { slots[it].itemIndex }, shuffled.map { updated[it].itemIndex })
        assertEquals(items, buildDisplaySequence(items).distinctBy { it.itemIndex }.map { it.item })
        val two = buildDisplaySequence(items.take(1).map { it.copy(quantity = 1) } + items[1])
        assertEquals(listOf(0, 1, 0, 1), two.map { it.itemIndex })
    }
}
