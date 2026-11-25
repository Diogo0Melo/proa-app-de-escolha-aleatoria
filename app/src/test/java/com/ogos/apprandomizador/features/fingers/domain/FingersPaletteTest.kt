package com.ogos.apprandomizador.features.fingers.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class FingersPaletteTest {

    @Test fun `os primeiros toques recebem cores todas distintas`() {
        val colors = (0 until FingersPalette.size).map { FingersPalette.colorAt(it) }
        assertEquals(FingersPalette.size, colors.toSet().size)
    }

    @Test fun `cicla depois de esgotar a paleta`() {
        assertEquals(FingersPalette.colorAt(0), FingersPalette.colorAt(FingersPalette.size))
    }
}
