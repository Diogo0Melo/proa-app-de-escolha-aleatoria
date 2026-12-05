package com.ogos.apprandomizador.core.database.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.ogos.apprandomizador.core.model.ItemList
import com.ogos.apprandomizador.core.model.RaffleItem
import java.time.Instant
import kotlinx.coroutines.flow.Flow

@Dao
interface ItemDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertItem(item: ItemList)

    @Update(onConflict = OnConflictStrategy.REPLACE)
    suspend fun updateItem(item: ItemList)

    @Delete
    suspend fun deleteItem(item: ItemList)

    @Query("DELETE FROM item_list WHERE id = :id")
    suspend fun deleteItemById(id: Long)

    @Query("SELECT * FROM item_list")
    fun readAllItems(): Flow<List<ItemList>>


    @Query("SELECT * FROM item_list WHERE id = :id")
    fun getItemFlow(id: Long): Flow<ItemList?>

    @Query("SELECT * FROM item_list WHERE id = :id")
    suspend fun getItemById(id: Long): ItemList?

    @Query("UPDATE item_list SET items = :items WHERE id = :id")
    suspend fun updateItems(id: Long, items: List<RaffleItem>)

    @Query("UPDATE item_list SET topic = :topic, items = :items WHERE id = :id")
    suspend fun updateDefinition(id: Long, topic: String, items: List<RaffleItem>)

    @Query("UPDATE item_list SET hiddenModes = CASE WHEN :visible THEN hiddenModes & ~:mask ELSE hiddenModes | :mask END WHERE id = :id")
    suspend fun setVisibility(id: Long, mask: Int, visible: Boolean)

    @Query("UPDATE item_list SET shuffleUses = shuffleUses + 1, shuffleLastUsedAt = :now WHERE id = :id")
    suspend fun incrementShuffleUses(id: Long, now: Instant)

    @Query("UPDATE item_list SET uses = uses + 1, lastUsedAt = :now WHERE id = :id")
    suspend fun incrementUses(id: Long, now: Instant)
}
