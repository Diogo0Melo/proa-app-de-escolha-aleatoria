package com.ogos.apprandomizador.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.ogos.apprandomizador.core.database.OracleModeStats
import com.ogos.apprandomizador.core.database.OracleReadingEntity
import java.time.Instant
import kotlinx.coroutines.flow.Flow

@Dao
interface OracleDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(reading: OracleReadingEntity): Long

    // The reserved mode keeps usage metadata outside histories without a schema change.
    @Query("""
        SELECT SUBSTR(modeId, 7) AS modeId, CAST(outcomeJson AS INTEGER) AS uses, drawnAt AS lastUsedAt
        FROM oracle_readings WHERE modeId GLOB 'usage:*'
        UNION ALL
        SELECT history.modeId, COUNT(*) AS uses, MAX(history.drawnAt) AS lastUsedAt
        FROM oracle_readings AS history
        WHERE history.modeId NOT GLOB 'usage:*'
          AND NOT EXISTS (
              SELECT 1 FROM oracle_readings AS usage WHERE usage.modeId = 'usage:' || history.modeId
          )
        GROUP BY history.modeId
    """)
    fun observeStats(): Flow<List<OracleModeStats>>

    @Query("SELECT * FROM oracle_readings WHERE modeId = :modeId ORDER BY drawnAt DESC, id DESC")
    fun observeByMode(modeId: String): Flow<List<OracleReadingEntity>>

    @Query("SELECT * FROM oracle_readings WHERE id = :id")
    suspend fun getById(id: Long): OracleReadingEntity?

    @Query("UPDATE oracle_readings SET outcomeJson = :outcomeJson WHERE id = :id")
    suspend fun updateOutcomeJson(id: Long, outcomeJson: String)

    @Query("UPDATE oracle_readings SET outcomeJson = :updated WHERE id = :id AND modeId = :modeId AND outcomeJson = :expected")
    suspend fun updateOutcomeIfUnchanged(id: Long, modeId: String, expected: String, updated: String): Int

    @Query("""
        INSERT INTO oracle_readings (modeId, outcomeJson, drawnAt)
        SELECT 'usage:' || :modeId, CAST(COUNT(*) AS TEXT), MAX(drawnAt)
        FROM oracle_readings
        WHERE modeId = :modeId
          AND NOT EXISTS (SELECT 1 FROM oracle_readings WHERE modeId = 'usage:' || :modeId)
        GROUP BY modeId
    """)
    suspend fun initializeUsage(modeId: String)

    @Query("""
        UPDATE oracle_readings
        SET outcomeJson = CAST(CAST(outcomeJson AS INTEGER) + 1 AS TEXT), drawnAt = MAX(drawnAt, :drawnAt)
        WHERE modeId = 'usage:' || :modeId
    """)
    suspend fun incrementUsage(modeId: String, drawnAt: Instant): Int

    @Transaction
    suspend fun record(reading: OracleReadingEntity): Long {
        require(!reading.modeId.startsWith("usage:"))
        val id = insert(reading)
        if (incrementUsage(reading.modeId, reading.drawnAt) == 0) {
            initializeUsage(reading.modeId)
        }
        return id
    }

    @Query("DELETE FROM oracle_readings WHERE modeId = :modeId AND (:all OR id IN (:ids))")
    suspend fun deleteHistoryRows(modeId: String, ids: List<Long>, all: Boolean)

    @Transaction
    suspend fun deleteByMode(modeId: String, ids: Set<Long>? = null) {
        require(!modeId.startsWith("usage:"))
        if (ids?.isEmpty() == true) return
        initializeUsage(modeId)
        if (ids == null) {
            deleteHistoryRows(modeId, emptyList(), all = true)
        } else {
            ids.chunked(900).forEach { deleteHistoryRows(modeId, it, all = false) }
        }
    }
}
