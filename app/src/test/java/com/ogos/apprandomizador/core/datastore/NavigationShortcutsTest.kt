package com.ogos.apprandomizador.core.datastore

import org.junit.Assert.assertEquals
import org.junit.Test

class NavigationShortcutsTest {
    @Test
    fun `mantem as posicoes de uma barra vazia ou parcialmente preenchida`() {
        assertEquals(
            listOf(null, null, null, null),
            DataStoreManager.decodeShortcuts("""[null,null,null,null]""")
        )
        assertEquals(
            listOf(null, "oracle", null, "draw"),
            DataStoreManager.decodeShortcuts("""[null,"oracle",null,"draw"]""")
        )
    }

    @Test
    fun `remove IDs desconhecidos e preserva a primeira ocorrencia de cada modo`() {
        assertEquals(
            listOf("tarot", null, null, "fingers"),
            DataStoreManager.decodeShortcuts("""["tarot","desconhecido","tarot","fingers"]""")
        )
    }

    @Test
    fun `usa o padrao quando a preferencia esta ausente ou estruturalmente invalida`() {
        val defaults = listOf("draw", "shuffle", "fingers", null)
        for (invalid in listOf(null, """["oracle"]""", """[null,2,null,null]""", "[")) {
            assertEquals(defaults, DataStoreManager.decodeShortcuts(invalid))
        }
    }
}
