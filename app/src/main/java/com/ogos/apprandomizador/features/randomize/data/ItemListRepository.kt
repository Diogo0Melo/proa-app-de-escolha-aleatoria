package com.ogos.apprandomizador.features.randomize.data

import androidx.room.withTransaction
import com.ogos.apprandomizador.core.data.IRepository
import com.ogos.apprandomizador.core.data.IAppSettings
import com.ogos.apprandomizador.core.database.AppDatabase
import com.ogos.apprandomizador.core.database.dao.DrawHistoryDao
import com.ogos.apprandomizador.core.database.dao.ItemDao
import com.ogos.apprandomizador.core.entropy.SystemWallClock
import com.ogos.apprandomizador.core.entropy.EntropySource
import com.ogos.apprandomizador.core.entropy.SecureEntropySource
import com.ogos.apprandomizador.core.entropy.WallClock
import com.ogos.apprandomizador.core.model.DrawHistoryEntry
import com.ogos.apprandomizador.core.model.ItemList
import com.ogos.apprandomizador.core.model.ListConfiguration
import com.ogos.apprandomizador.core.model.ListSnapshot
import com.ogos.apprandomizador.core.model.ListVisibility
import com.ogos.apprandomizador.core.model.RaffleItem
import com.ogos.apprandomizador.core.model.ShuffleHistoryEntry
import kotlinx.serialization.json.Json
import java.util.UUID
import java.io.IOException
import kotlinx.coroutines.flow.Flow

class ItemListRepository(
    private val database: AppDatabase,
    private val itemDao: ItemDao,
    private val drawHistoryDao: DrawHistoryDao,
    private val appSettings: IAppSettings,
    private val wallClock: WallClock = SystemWallClock,
    private val entropySource: EntropySource = SecureEntropySource()
) : IRepository {

    override val allItems: Flow<List<ItemList>> = itemDao.readAllItems()

    override suspend fun save(item: ItemList) {
        itemDao.insertItem(item.copy(items = withItemIds(item.items)))
    }

    override suspend fun update(item: ItemList) {
        itemDao.updateDefinition(item.id, item.topic, withItemIds(item.items))
    }

    override suspend fun delete(item: ItemList) {
        itemDao.deleteItem(item)
        clearOracleSourceReferences(item.id)
    }

    override suspend fun deleteById(id: Long) {
        itemDao.deleteItemById(id)
        clearOracleSourceReferences(id)
    }

    private suspend fun clearOracleSourceReferences(id: Long) {
        try {
            appSettings.clearOracleSourceReferences(id)
        } catch (_: IOException) {
            // O Room já excluiu a roleta. O Oráculo usa a fonte clássica se a referência ficar órfã.
        }
    }


    override fun getItemFlow(id: Long): Flow<ItemList?> = itemDao.getItemFlow(id)

    override suspend fun setItemEnabled(listId: Long, index: Int, enabled: Boolean) {
        database.withTransaction {
            val list = itemDao.getItemById(listId) ?: return@withTransaction
            if (index !in list.items.indices) return@withTransaction
            if (list.items[index].enabled == enabled) return@withTransaction
            if (!enabled && !list.canDisable(index)) return@withTransaction

            val updated = list.items.toMutableList()
            updated[index] = updated[index].copy(enabled = enabled)
            itemDao.updateItems(listId, updated)
        }
    }

    override suspend fun setAllEnabled(listId: Long, enabled: Boolean) {
        database.withTransaction {
            val list = itemDao.getItemById(listId) ?: return@withTransaction
            if (list.items.all { it.enabled == enabled }) return@withTransaction
            itemDao.updateItems(listId, list.items.map { it.copy(enabled = enabled) })
        }
    }

    private fun withItemIds(items: List<RaffleItem>): List<RaffleItem> {
        val used = mutableSetOf<String>()
        return items.map { item ->
            if (item.itemId.isNotEmpty() && used.add(item.itemId)) item
            else item.copy(itemId = UUID.nameUUIDFromBytes(entropySource.nextSeed()).toString()).also { used.add(it.itemId) }
        }
    }

    override suspend fun setVisibility(id: Long, mode: ListVisibility, visible: Boolean) =
        itemDao.setVisibility(id, mode.mask, visible)

    override suspend fun recordDraw(configuration: ListConfiguration, result: RaffleItem) {
        val now = wallClock.now()
        database.withTransaction {
            if (itemDao.getItemById(configuration.listId) == null) return@withTransaction
            val snapshot = ListSnapshot.from(configuration)
            database.listSnapshotDao().insert(snapshot)
            drawHistoryDao.insert(DrawHistoryEntry(itemListId = configuration.listId,
                resultName = result.name, drawnAt = now, snapshotId = snapshot.id, resultItemId = result.itemId))
            itemDao.incrementUses(configuration.listId, now)
        }
    }

    override suspend fun recordShuffle(configuration: ListConfiguration, executionId: String, resultIds: List<String>) {
        val now = wallClock.now()
        database.withTransaction {
            if (itemDao.getItemById(configuration.listId) == null) return@withTransaction
            val snapshot = ListSnapshot.from(configuration)
            val dao = database.listSnapshotDao()
            // Check the execution before inserting a snapshot, so replay cannot leave an orphan.
            val entry = ShuffleHistoryEntry(executionId, configuration.listId, snapshot.id,
                Json.encodeToString(resultIds), now)
            if (dao.insertShuffle(entry) != -1L) {
                dao.insert(snapshot)
                itemDao.incrementShuffleUses(configuration.listId, now)
            }
        }
    }

    override fun getDrawHistory(itemListId: Long): Flow<List<DrawHistoryEntry>> =
        drawHistoryDao.getHistoryForItem(itemListId)
}
