package com.ogos.apprandomizador.core.data

import com.ogos.apprandomizador.core.model.DrawHistoryEntry
import com.ogos.apprandomizador.core.model.ItemList
import com.ogos.apprandomizador.core.model.ListConfiguration
import com.ogos.apprandomizador.core.model.RaffleItem
import com.ogos.apprandomizador.core.model.ListVisibility
import kotlinx.coroutines.flow.Flow

interface IRepository : IRouletteSource {
    override val allItems: Flow<List<ItemList>>
    suspend fun save(item: ItemList)
    suspend fun update(item: ItemList)
    suspend fun delete(item: ItemList)
    suspend fun deleteById(id: Long)
    override fun getItemFlow(id: Long): Flow<ItemList?>
    suspend fun setItemEnabled(listId: Long, index: Int, enabled: Boolean)
    suspend fun setAllEnabled(listId: Long, enabled: Boolean)
    suspend fun recordDraw(configuration: ListConfiguration, result: RaffleItem)
    suspend fun recordShuffle(configuration: ListConfiguration, executionId: String, resultIds: List<String>)
    suspend fun setVisibility(id: Long, mode: ListVisibility, visible: Boolean)
    fun getDrawHistory(itemListId: Long): Flow<List<DrawHistoryEntry>>
}
