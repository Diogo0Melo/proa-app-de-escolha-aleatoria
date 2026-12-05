package com.ogos.apprandomizador.features.randomize.data

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.ogos.apprandomizador.core.data.IAppSettings
import com.ogos.apprandomizador.core.database.AppDatabase
import com.ogos.apprandomizador.core.datastore.DataStoreManager
import com.ogos.apprandomizador.core.model.ItemList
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
        val database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        try {
            val cleanupAttempts = mutableListOf<Long>()
            val settings = object : IAppSettings by DataStoreManager(context) {
                override suspend fun clearOracleSourceReferences(id: Long) {
                    cleanupAttempts += id
                    throw IOException("Falha de escrita simulada")
                }
            }
            val repository = ItemListRepository(database, database.itemDao(), database.drawHistoryDao(), settings)
            val first = ItemList(id = 1, topic = "Primeira", createdAt = Instant.EPOCH)
            val second = ItemList(id = 2, topic = "Segunda", createdAt = Instant.EPOCH)
            repository.save(first)
            repository.save(second)
            repository.recordDraw(first.id, "A")
            repository.recordDraw(second.id, "B")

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
}
