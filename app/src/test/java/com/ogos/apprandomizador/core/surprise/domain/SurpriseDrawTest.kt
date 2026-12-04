package com.ogos.apprandomizador.core.surprise.domain

import com.ogos.apprandomizador.core.entropy.EntropySource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SurpriseDrawTest {
    @Test
    fun `empty and single mode do not request entropy`() {
        val entropy = FixedEntropy(0)
        assertNull(drawSurpriseMode(emptyList(), null, entropy))
        assertEquals("draw", drawSurpriseMode(listOf("draw"), "draw", entropy)?.winnerId)
        assertEquals("tarot", drawSurpriseMode(listOf("draw", "tarot"), "draw", entropy)?.winnerId)
        assertEquals(0, entropy.calls)
    }

    @Test
    fun `current mode is excluded and each remaining index can win exactly once per draw`() {
        val ids = listOf("draw", "shuffle", "fingers", "oracle", "tarot")
        val candidates = ids.filterNot { it == "shuffle" }
        candidates.forEachIndexed { index, expected ->
            val entropy = FixedEntropy(index)
            val result = requireNotNull(drawSurpriseMode(ids, "shuffle", entropy))
            assertEquals(candidates, result.modeIds)
            assertEquals(expected, result.winnerId)
            assertEquals(1, entropy.calls)
        }
    }

    private class FixedEntropy(private val value: Int) : EntropySource {
        var calls = 0
            private set
        override fun nextSeed() = ByteArray(32).also { it[3] = value.toByte(); calls++ }
        override fun fallbackNextInt(bound: Int): Int = error("Unexpected fallback")
    }
}
