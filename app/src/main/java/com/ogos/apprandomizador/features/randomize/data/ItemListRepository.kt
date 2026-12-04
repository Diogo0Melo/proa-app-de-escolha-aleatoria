package com.ogos.apprandomizador.features.randomize.data

import androidx.room.withTransaction
import com.ogos.apprandomizador.core.data.IRepository
import com.ogos.apprandomizador.core.data.IAppSettings
import com.ogos.apprandomizador.core.database.AppDatabase
import com.ogos.apprandomizador.core.database.dao.DrawHistoryDao
import com.ogos.apprandomizador.core.database.dao.ItemDao
import com.ogos.apprandomizador.core.entropy.SystemWallClock
import com.ogos.apprandomizador.core.entropy.WallClock
import com.ogos.apprandomizador.core.model.DrawHistoryEntry
import com.ogos.apprandomizador.core.model.ItemList
import java.io.IOException
import kotlinx.coroutines.flow.Flow

class ItemListRepository(
    private val database: AppDatabase,
    private val itemDao: ItemDao,
    private val drawHistoryDao: DrawHistoryDao,
    private val appSettings: IAppSettings,
    private val wallClock: WallClock = SystemWallClock
) : IRepository {

    override val allItems: Flow<List<ItemList>> = itemDao.readAllItems()

    override suspend fun save(item: ItemList) {
        itemDao.insertItem(item)
    }

    override suspend fun update(item: ItemList) {
        itemDao.updateItem(item)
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

    override suspend fun recordDraw(listId: Long, itemName: String) {
        val now = wallClock.now()
        database.withTransaction {
            itemDao.incrementUses(listId, now)
            drawHistoryDao.insert(
                DrawHistoryEntry(itemListId = listId, resultName = itemName, drawnAt = now)
            )
        }
    }

    override fun getDrawHistory(itemListId: Long): Flow<List<DrawHistoryEntry>> =
        drawHistoryDao.getHistoryForItem(itemListId)
}
