package com.ogos.apprandomizador.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.ogos.apprandomizador.core.model.ListSnapshot
import com.ogos.apprandomizador.core.model.ShuffleHistoryEntry

@Dao
interface ListSnapshotDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(snapshot: ListSnapshot): Long

    @Query("SELECT * FROM list_snapshots WHERE id = :id")
    suspend fun get(id: String): ListSnapshot?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertShuffle(entry: ShuffleHistoryEntry): Long
}
