package com.ogos.apprandomizador.features.oracle.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class OracleJsonParserTest {
    @Test fun `json valido com cerca e texto fora e cortado nos limites`() {
        val raw = "Claro! ```json\n" +
            "{\"title\":\"${"t".repeat(80)}\"," +
            "\"essence\":\"${"e".repeat(80)}\"," +
            "\"reading\":\"${"r".repeat(700)}\"," +
            "\"affirmation\":\"${"a".repeat(150)}\"}\n" +
            "``` Espero ajudar."
        val parsed = OracleJsonParser.parse(raw)

        assertEquals(60, parsed?.title?.length)
        assertEquals(40, parsed?.essence?.length)
        assertEquals(600, parsed?.reading?.length)
        assertEquals(100, parsed?.affirmation?.length)
    }

    @Test fun `json ilegivel nao gera leitura`() {
        assertNull(OracleJsonParser.parse("texto sem json"))
        assertNull(OracleJsonParser.parse("""{"title":"T"}"""))
        assertNull(OracleJsonParser.parse("""{"reading":"   "}"""))
    }
}
