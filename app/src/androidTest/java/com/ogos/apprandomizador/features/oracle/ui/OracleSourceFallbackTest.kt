package com.ogos.apprandomizador.features.oracle.ui

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.ogos.apprandomizador.core.data.IAppSettings
import com.ogos.apprandomizador.core.data.IRouletteSource
import com.ogos.apprandomizador.core.data.OracleInitialSource
import com.ogos.apprandomizador.core.data.OracleSourcePreference
import com.ogos.apprandomizador.core.datastore.DataStoreManager
import com.ogos.apprandomizador.core.entropy.EntropySource
import com.ogos.apprandomizador.core.model.ItemList
import com.ogos.apprandomizador.features.oracle.domain.OracleSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class OracleSourceFallbackTest {
    @Test fun missingPreferredRouletteUsesClassicSource() = runBlocking(Dispatchers.Main) {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val settings = object : IAppSettings by DataStoreManager(context) {
            override val oracleSourcePreference = flowOf(
                OracleSourcePreference(mode = OracleInitialSource.CUSTOM, customId = 42)
            )
        }
        val roulettes = object : IRouletteSource {
            override val allItems = flowOf(emptyList<ItemList>())

            override fun getItemFlow(id: Long) = flowOf<ItemList?>(null).also {
                assertEquals(42L, id)
            }
        }
        val entropy = object : EntropySource {
            override fun nextSeed(): ByteArray = error("Sem sorteio")
            override fun fallbackNextInt(bound: Int): Int = error("Sem sorteio")
        }
        val viewModel = OracleViewModel(entropy, rouletteSource = roulettes, appSettings = settings)

        viewModel.onEnter()
        val state = withTimeout(5_000) { viewModel.uiState.first { it.sourceReady } }

        assertEquals(OracleSource.CLASSIC, state.source)
        assertEquals(OracleSourceNotice.RouletteRemoved, state.sourceNotice)
        assertNull(state.linkedRouletteId)
        assertTrue(state.canAsk)
    }
}
