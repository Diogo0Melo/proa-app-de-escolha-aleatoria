package com.ogos.apprandomizador.core.ui.navigation

import com.ogos.apprandomizador.core.surprise.domain.SurpriseDraw
import org.junit.Assert.assertEquals
import org.junit.Test

class SurpriseDrawTest {
    @Test
    fun `winner segment ends centered under fixed pointer for every index`() {
        for (count in 1..24) {
            val ids = List(count) { "mode-$it" }
            for (index in ids.indices) {
                val result = SurpriseDraw(ids, index)
                val rotation = result.finalRotation % 360f
                val center = result.segmentCenter(index, rotation)
                val offset = ((center + 90f) % 360f + 360f) % 360f
                assertEquals(0f, minOf(offset, 360f - offset), 0.001f)
            }
        }
    }
}
