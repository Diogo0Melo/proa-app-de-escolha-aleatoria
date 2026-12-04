package com.ogos.apprandomizador.core.color

import com.ogos.apprandomizador.core.entropy.EntropySource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AutomaticItemColorsTest {
    private var entropyCalls = 0
    private val colors = AutomaticItemColors(object : EntropySource {
        override fun nextSeed(): ByteArray = error("Atribuição de cores não precisa de semente de sorteio")
        override fun fallbackNextInt(bound: Int): Int {
            entropyCalls++
            return bound / 2
        }
    })

    @Test fun `paletas fixas sorteiam o inicio e repetem a ordem`() {
        for (strategy in ItemColorStrategy.entries.filter { it != ItemColorStrategy.RANDOM }) {
            val palette = strategy.palette
            val generated = mutableListOf<Long>()
            repeat(palette.size * 2) { generated += colors.nextColor(strategy, generated) }
            val startIndex = palette.size / 2
            val rotated = palette.drop(startIndex) + palette.take(startIndex)
            assertEquals(rotated + rotated, generated)
            assertTrue(generated.all { it ushr 24 == 0xFFL })
            assertEquals(generated.first(), colors.nextColor(strategy, emptyList()))
        }
        assertEquals(4, entropyCalls)
        colors.resetSequence()
        colors.nextColor(ItemColorStrategy.SPECTRUM, emptyList())
        assertEquals(5, entropyCalls)
    }

    @Test fun `multicolor evita cores ocupadas incluindo edicoes e reservas de proposta`() {
        val palette = ItemColorStrategy.MULTICOLOR.palette
        val startIndex = palette.size / 2
        val existing = listOf(palette[startIndex + 1])
        val reserved = listOf(palette[startIndex + 2], palette[startIndex + 3])
        val next = colors.nextColor(ItemColorStrategy.MULTICOLOR, existing, reserved)
        assertEquals(palette[startIndex + 4], next)
        assertFalse(next in existing + reserved)
        assertEquals(palette[startIndex], colors.nextColor(ItemColorStrategy.MULTICOLOR, palette))
    }

    @Test fun `aleatoria usa a entropia existente e retorna ARGB opaco`() {
        val color = colors.nextColor(ItemColorStrategy.RANDOM, emptyList())
        assertEquals(3, entropyCalls)
        assertEquals(0xFFL, color ushr 24)
    }
}
