package com.ogos.apprandomizador.features.randomize.data

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.ogos.apprandomizador.core.data.IAppSettings
import com.ogos.apprandomizador.core.database.AppDatabase
import com.ogos.apprandomizador.core.datastore.DataStoreManager
import com.ogos.apprandomizador.core.model.ItemList
import com.ogos.apprandomizador.core.model.ListConfiguration
import com.ogos.apprandomizador.core.model.RaffleItem
import com.ogos.apprandomizador.core.model.ListVisibility
import kotlinx.serialization.json.Json
import org.junit.Assert.assertTrue
import org.junit.Assert.assertNotEquals
import java.io.IOException
import java.time.Instant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ItemListRepositoryTest {
    @Test fun deleteSurvivesOracleReferenceCleanupFailure() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).addCallback(AppDatabase.snapshotCleanupCallback).build()
        try {
            val cleanupAttempts = mutableListOf<Long>()
            val settings = object : IAppSettings by DataStoreManager(context) {
                override suspend fun clearOracleSourceReferences(id: Long) {
                    cleanupAttempts += id
                    throw IOException("Falha de escrita simulada")
                }
            }
            val repository = ItemListRepository(database, database.itemDao(), database.drawHistoryDao(), settings)
            val first = ItemList(id = 1, topic = "Primeira", items = listOf(RaffleItem("A", 1)), createdAt = Instant.EPOCH)
            val second = ItemList(id = 2, topic = "Segunda", items = listOf(RaffleItem("B", 2)), createdAt = Instant.EPOCH)
            repository.save(first)
            repository.save(second)
            for (id in listOf(first.id, second.id)) {
                val list = checkNotNull(repository.getItemFlow(id).first())
                repository.recordDraw(ListConfiguration.from(list), list.items.single())
            }

            val beforeEdit = repository.getDrawHistory(first.id).first()
            val stored = checkNotNull(repository.getItemFlow(first.id).first())
            repository.update(stored.copy(topic = "Editada"))
            assertEquals(first.id, repository.getItemFlow(first.id).first()?.id)
            assertEquals("Editada", repository.getItemFlow(first.id).first()?.topic)
            assertEquals(beforeEdit, repository.getDrawHistory(first.id).first())
            assertEquals(1, repository.getItemFlow(first.id).first()?.uses)

            repository.delete(first)
            repository.deleteById(second.id)

            assertEquals(listOf(first.id, second.id), cleanupAttempts)
            for (id in cleanupAttempts) {
                assertNull(repository.getItemFlow(id).first())
                assertEquals(emptyList<Any>(), repository.getDrawHistory(id).first())
            }
        } finally {
            database.close()
        }
    }

    @Test fun snapshotsAndModeIndicatorsAreIndependent() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .addCallback(AppDatabase.snapshotCleanupCallback).build()
        try {
            val repository = ItemListRepository(database, database.itemDao(), database.drawHistoryDao(), DataStoreManager(context))
            repository.save(ItemList(id = 8, topic = "Original", createdAt = Instant.EPOCH,
                items = listOf(RaffleItem("Igual", 1), RaffleItem("Igual", 2, quantity = 3))))
            val original = checkNotNull(repository.getItemFlow(8).first())
            assertTrue(original.items.all { it.itemId.isNotEmpty() })
            assertNotEquals(original.items[0].itemId, original.items[1].itemId)
            val configuration = ListConfiguration.from(original)
            repository.setVisibility(8, ListVisibility.DRAW, false)
            repository.setVisibility(8, ListVisibility.ORACLE, false)
            // An older editor draft must not overwrite visibility, counters or identity.
            repository.recordDraw(configuration, original.items[1])
            repository.recordShuffle(configuration, "execution-1", original.items.reversed().map { it.itemId })
            repository.recordShuffle(configuration, "execution-1", original.items.reversed().map { it.itemId })
            repository.update(original.copy(topic = "Editada", items = listOf(original.items[1].copy(name = "Renomeado"), RaffleItem("Novo", 3))))
            val updated = checkNotNull(repository.getItemFlow(8).first())
            assertEquals(1, updated.uses)
            assertEquals(1, updated.shuffleUses)
            assertEquals(original.items[1].itemId, updated.items.first().itemId)
            assertNotEquals(original.items[0].itemId, updated.items.last().itemId)
            assertTrue(!ListVisibility.DRAW.isVisible(updated) && !ListVisibility.ORACLE.isVisible(updated) && ListVisibility.SHUFFLE.isVisible(updated))
            val draw = repository.getDrawHistory(8).first().single()
            assertEquals(original.items[1].itemId, draw.resultItemId)
            val snapshotId = checkNotNull(draw.snapshotId)
            val snapshot = checkNotNull(database.listSnapshotDao().get(snapshotId))
            assertEquals(configuration, Json.decodeFromString<ListConfiguration>(snapshot.configurationJson))
            assertEquals(1, database.openHelper.readableDatabase.query("SELECT COUNT(*) FROM list_snapshots").use { it.moveToFirst(); it.getInt(0) })
            database.drawHistoryDao().clearHistoryForItem(8)
            assertEquals(snapshot, database.listSnapshotDao().get(snapshotId))
            repository.deleteById(8)
            assertNull(database.listSnapshotDao().get(snapshotId))
        } finally {
            database.close()
        }
    }

}
