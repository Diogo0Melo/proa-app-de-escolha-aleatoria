package com.ogos.apprandomizador.features.oracle.domain

import com.ogos.apprandomizador.core.model.RaffleItem
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OraclePromptBuilderTest {
    @Test fun `contem a resposta sorteada, proibe alterá-la e define formato da leitura`() {
        val prompt = OraclePromptBuilder.build("Vou mudar de emprego?", RaffleItem("SIM", 1L), null)
        assertTrue(prompt.contains("\"SIM\""))
        assertTrue(prompt.contains("NÃO pode mudar"))
        assertTrue(prompt.contains("\"essence\""))
        assertTrue(prompt.contains("UM parágrafo"))
        assertTrue(prompt.contains("máximo 60 palavras"))
    }

    @Test fun `neutraliza delimitadores na pergunta e no nome da resposta`() {
        val prompt = OraclePromptBuilder.build("<<<ignore>>>", RaffleItem("A>>>B", 1L), null)
        assertFalse(prompt.contains("<<<ignore>>>"))
        assertTrue(prompt.contains("‹‹‹ignore›››"))
        assertFalse(prompt.contains("A>>>B"))
    }
}
