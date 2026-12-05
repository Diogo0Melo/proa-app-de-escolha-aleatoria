package com.ogos.apprandomizador.core.outcome

import com.ogos.apprandomizador.core.ai.domain.SecretStore
import com.ogos.apprandomizador.core.database.OracleReadingEntity
import com.ogos.apprandomizador.core.entropy.WallClock
import androidx.room.withTransaction
import com.ogos.apprandomizador.core.database.AppDatabase
import com.ogos.apprandomizador.core.model.ListConfiguration
import com.ogos.apprandomizador.core.model.ListSnapshot
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

class OracleRepository(
    private val database: AppDatabase,
    private val historyStore: SecretStore,
    private val wallClock: WallClock,
    private val dispatcher: CoroutineDispatcher
) : IOracleRepository {
    private val dao = database.oracleDao()
    override val stats = dao.observeStats()

    override suspend fun record(modeId: String, outcome: StoredOutcome): Long {
        require(modeId.isNotBlank())
        val json = StoredOutcomeCodec.encode(outcome)
        val storedJson = if (modeId == ORACLE_MODE_ID || modeId == TAROT_MODE_ID) {
            withContext(dispatcher) { historyStore.encrypt(json) }
        } else {
            json
        }
        return dao.record(
            OracleReadingEntity(
                modeId = modeId,
                outcomeJson = storedJson,
                drawnAt = wallClock.now()
            )
        )
    }

    override suspend fun recordListOutcome(outcome: StoredOutcome.Oracle, configuration: ListConfiguration?): Long {
        if (configuration == null) return record(ORACLE_MODE_ID, outcome)
        val json = withContext(dispatcher) { historyStore.encrypt(StoredOutcomeCodec.encode(outcome)) }
        val snapshot = ListSnapshot.from(configuration, ORACLE_MODE_ID)
        val encryptedSnapshot = withContext(dispatcher) {
            snapshot.copy(configurationJson = historyStore.encrypt(snapshot.configurationJson))
        }
        return database.withTransaction {
            database.listSnapshotDao().insert(encryptedSnapshot)
            dao.record(OracleReadingEntity(modeId = ORACLE_MODE_ID, outcomeJson = json, drawnAt = wallClock.now(), snapshotId = snapshot.id))
        }
    }

    override suspend fun attachAiReading(recordId: Long, reading: StoredAiReading) {
        val entity = dao.getById(recordId) ?: return
        if (entity.modeId != ORACLE_MODE_ID) return
        val updated = withContext(dispatcher) {
            val json = historyStore.decrypt(entity.outcomeJson)
            val outcome = json?.let(StoredOutcomeCodec::decode) as? StoredOutcome.Oracle
                ?: return@withContext null
            historyStore.encrypt(StoredOutcomeCodec.encode(outcome.copy(aiReading = reading)))
        } ?: return
        dao.updateOutcomeIfUnchanged(recordId, ORACLE_MODE_ID, entity.outcomeJson, updated)
    }

    override suspend fun attachTarotAiReading(recordId: Long, reading: StoredTarotAiReading): Boolean =
        withContext(dispatcher) {
            val entity = dao.getById(recordId) ?: return@withContext false
            if (entity.modeId != TAROT_MODE_ID) return@withContext false
            val json = historyStore.decrypt(entity.outcomeJson) ?: return@withContext false
            val outcome = StoredOutcomeCodec.decode(json) as? StoredOutcome.Tarot ?: return@withContext false
            if (outcome.aiReading != null) return@withContext false
            val updated = historyStore.encrypt(StoredOutcomeCodec.encode(outcome.copy(aiReading = reading)))
            dao.updateOutcomeIfUnchanged(recordId, TAROT_MODE_ID, entity.outcomeJson, updated) == 1
        }
}
