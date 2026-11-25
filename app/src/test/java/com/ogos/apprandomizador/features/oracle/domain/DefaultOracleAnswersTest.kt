package com.ogos.apprandomizador.features.oracle.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DefaultOracleAnswersTest {
    @Test
    fun classicAnswersAreSixDistinctNonBlank() {
        val names = DefaultOracleAnswers.items.map { it.name }

        assertEquals(6, DefaultOracleAnswers.items.size)
        assertEquals(6, names.distinct().size)
        assertTrue(names.all { it.isNotBlank() })
    }
}
