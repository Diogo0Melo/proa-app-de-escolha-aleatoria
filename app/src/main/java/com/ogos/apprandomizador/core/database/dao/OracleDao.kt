package com.ogos.apprandomizador.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.ogos.apprandomizador.core.database.OracleModeStats
import com.ogos.apprandomizador.core.database.OracleReadingEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface OracleDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(reading: OracleReadingEntity): Long

    @Query("SELECT modeId, COUNT(*) AS uses, MAX(drawnAt) AS lastUsedAt FROM oracle_readings GROUP BY modeId")
    fun observeStats(): Flow<List<OracleModeStats>>

    @Query("SELECT * FROM oracle_readings WHERE modeId = :modeId ORDER BY drawnAt DESC, id DESC")
    fun observeByMode(modeId: String): Flow<List<OracleReadingEntity>>

    @Query("SELECT * FROM oracle_readings WHERE id = :id")
    suspend fun getById(id: Long): OracleReadingEntity?

    @Query("UPDATE oracle_readings SET outcomeJson = :outcomeJson WHERE id = :id")
    suspend fun updateOutcomeJson(id: Long, outcomeJson: String)

    /** Só apaga se o registro for do modo informado: o histórico do oráculo nunca toca tarô ou dedos. */
    @Query("DELETE FROM oracle_readings WHERE id = :id AND modeId = :modeId")
    suspend fun deleteByIdAndMode(id: Long, modeId: String)

    @Query("UPDATE oracle_readings SET outcomeJson = :updated WHERE id = :id AND modeId = :modeId AND outcomeJson = :expected")
    suspend fun updateOutcomeIfUnchanged(id: Long, modeId: String, expected: String, updated: String): Int

    @Query("DELETE FROM oracle_readings WHERE modeId = :modeId AND id IN (:ids)")
    suspend fun deleteManyByMode(modeId: String, ids: List<Long>)

    @Query("DELETE FROM oracle_readings WHERE modeId = :modeId")
    suspend fun deleteByMode(modeId: String)
}
