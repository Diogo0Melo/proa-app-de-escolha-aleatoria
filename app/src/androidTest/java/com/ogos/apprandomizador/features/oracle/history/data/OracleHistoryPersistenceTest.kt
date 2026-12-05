package com.ogos.apprandomizador.features.oracle.history.data

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.ogos.apprandomizador.core.ai.data.KeystoreSecretStore
import com.ogos.apprandomizador.core.database.AppDatabase
import com.ogos.apprandomizador.core.database.OracleReadingEntity
import com.ogos.apprandomizador.core.entropy.WallClock
import com.ogos.apprandomizador.core.model.ListConfiguration
import com.ogos.apprandomizador.core.model.RaffleItem
import kotlinx.serialization.json.Json
import com.ogos.apprandomizador.core.outcome.OracleRepository
import com.ogos.apprandomizador.core.outcome.StoredAiReading
import com.ogos.apprandomizador.core.outcome.StoredOutcome
import com.ogos.apprandomizador.core.outcome.StoredOutcomeCodec
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class OracleHistoryPersistenceTest {
    @Test fun oracleHistoryAndStatsUseSameModeWithEncryptedPayload() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).addCallback(AppDatabase.snapshotCleanupCallback).build()
        try {
            val dao = database.oracleDao()
            val store = KeystoreSecretStore("aleastra_history_instrumentation_v1")
            val clock = WallClock { Instant.EPOCH }
            val results = OracleRepository(database, store, clock, Dispatchers.IO)
            val history = OracleHistoryRepositoryImpl(database, store, Dispatchers.IO)

            assertEquals(emptyList<Any>(), history.observeHistory().first().items)
            assertFalse(history.observeHistory().first().unreadable)
            val outcome = StoredOutcome.Oracle(answer = "SIM", question = "Devo mudar?")
            val id = dao.insert(OracleReadingEntity(
                modeId = "oracle",
                outcomeJson = store.encrypt(StoredOutcomeCodec.encode(outcome)),
                drawnAt = Instant.EPOCH
            ))
            val reading = StoredAiReading(reading = "Considere outras opções.")
            results.attachAiReading(id, reading)

            val row = checkNotNull(dao.getById(id))
            assertNull(StoredOutcomeCodec.decode(row.outcomeJson))
            assertEquals(outcome.copy(aiReading = reading), StoredOutcomeCodec.decode(checkNotNull(store.decrypt(row.outcomeJson))))
            val item = history.observeHistory().first().items.single()
            assertEquals(outcome.question, item.question)
            assertEquals(reading, item.aiReading)
            val stats = results.stats.first().single()
            assertEquals("oracle", stats.modeId)
            assertEquals(1, stats.uses)

            val unreadableId = dao.insert(OracleReadingEntity(modeId = "oracle", outcomeJson = "invalid", drawnAt = Instant.EPOCH))
            val mixed = history.observeHistory().first()
            assertTrue(mixed.unreadable)
            assertEquals(listOf(id), mixed.items.map { it.id })
            history.delete(id)
            assertNull(dao.getById(id))
            assertTrue(history.observeHistory().first().unreadable)
            assertTrue(history.observeHistory().first().items.isEmpty())
            assertEquals("invalid", dao.getById(unreadableId)?.outcomeJson)
            history.clearAll()
            assertFalse(history.observeHistory().first().unreadable)
            assertEquals(stats.copy(uses = 2), results.stats.first().single())
        } finally {
            database.close()
        }
    }

    @Test fun linkedConfigurationIsEncryptedAndBatchDeletionKeepsOtherModes() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .addCallback(AppDatabase.snapshotCleanupCallback).build()
        try {
            val dao = database.oracleDao()
            val store = KeystoreSecretStore("aleastra_history_instrumentation_v1")
            val results = OracleRepository(database, store, WallClock { Instant.EPOCH }, Dispatchers.IO)
            val history = OracleHistoryRepositoryImpl(database, store, Dispatchers.IO)
            val configuration = ListConfiguration(17, "Fonte", listOf(RaffleItem("A", 1, itemId = "a")))
            val outcome = StoredOutcome.Oracle(answer = "A", sourceTopic = configuration.topic,
                sourceListId = configuration.listId, resultItemId = "a")
            val first = results.recordListOutcome(outcome, configuration)
            val second = results.recordListOutcome(outcome, configuration)
            val other = dao.insert(OracleReadingEntity(modeId = "tarot", outcomeJson = "other", drawnAt = Instant.EPOCH))
            val snapshotId = checkNotNull(dao.getById(first)?.snapshotId)
            assertEquals(snapshotId, dao.getById(second)?.snapshotId)
            val encrypted = checkNotNull(database.listSnapshotDao().get(snapshotId))
            assertFalse(encrypted.configurationJson.contains("Fonte"))
            assertEquals(configuration, Json.decodeFromString<ListConfiguration>(checkNotNull(store.decrypt(encrypted.configurationJson))))
            history.deleteMany(setOf(first, other))
            assertNull(dao.getById(first))
            assertEquals("other", dao.getById(other)?.outcomeJson)
            assertEquals(encrypted, database.listSnapshotDao().get(snapshotId))
            history.deleteMany(setOf(second))
            results.attachAiReading(second, StoredAiReading(reading = "Tardia"))
            assertNull(dao.getById(second))
            assertNull(database.listSnapshotDao().get(snapshotId))
            assertEquals(2, results.stats.first().single { it.modeId == "oracle" }.uses)
        } finally {
            database.close()
        }
    }

}
