package com.ogos.apprandomizador.features.tarot.history.data

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.ogos.apprandomizador.core.ai.data.KeystoreSecretStore
import com.ogos.apprandomizador.core.database.AppDatabase
import com.ogos.apprandomizador.core.entropy.WallClock
import com.ogos.apprandomizador.core.outcome.*
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TarotHistoryPersistenceTest {
    @Test fun attachesOnlyToOriginalEncryptedRecordAndDeletesOnlyTarot() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        try {
            val dao = database.oracleDao()
            val store = KeystoreSecretStore("aleastra_history_instrumentation_v1")
            val repository = OracleRepository(database, store, WallClock { Instant.EPOCH }, Dispatchers.IO)
            val history = TarotHistoryRepositoryImpl(database, store, Dispatchers.IO)
            val snapshot = StoredTarotReading("Resumo offline", emptyList())
            val outcome = StoredOutcome.Tarot("SINGLE", listOf(StoredTarotCard("16", true)), snapshot, "Pergunta")
            val id = repository.record(TAROT_MODE_ID, outcome)
            val second = repository.record(TAROT_MODE_ID, outcome)
            val oracle = repository.record(ORACLE_MODE_ID, StoredOutcome.Oracle("SIM"))
            val fingers = repository.record("fingers", StoredOutcome.Fingers(0, "CLOCKWISE", 2))
            val ai = StoredTarotAiReading(snapshot.copy(summary = "Resposta"), "modelo")
            assertNull(StoredOutcomeCodec.decode(checkNotNull(dao.getById(id)).outcomeJson))
            assertFalse(repository.attachTarotAiReading(oracle, ai))
            assertTrue(repository.attachTarotAiReading(id, ai))
            assertFalse(repository.attachTarotAiReading(id, ai))
            val records = history.observe().first().items
            assertEquals(listOf(second, id), records.map { it.id })
            assertEquals(outcome, records[0].outcome)
            assertEquals(outcome.copy(aiReading = ai), records[1].outcome)
            assertEquals(Instant.EPOCH, records[1].drawnAt)
            val usage = repository.stats.first().single { it.modeId == TAROT_MODE_ID }
            assertEquals(2, usage.uses)
            history.delete(setOf(id, oracle, fingers))
            assertNull(dao.getById(id))
            assertFalse(repository.attachTarotAiReading(id, ai))
            history.clear()
            assertTrue(history.observe().first().items.isEmpty())
            assertEquals(usage, repository.stats.first().single { it.modeId == TAROT_MODE_ID })
            repository.record(TAROT_MODE_ID, outcome)
            assertEquals(3, repository.stats.first().single { it.modeId == TAROT_MODE_ID }.uses)
            assertNotNull(dao.getById(oracle))
            assertNotNull(dao.getById(fingers))
        } finally {
            database.close()
        }
    }
}
