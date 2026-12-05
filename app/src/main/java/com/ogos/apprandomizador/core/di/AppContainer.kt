package com.ogos.apprandomizador.core.di

import android.content.Context
import com.ogos.apprandomizador.core.ai.data.AiSettingsDataStore
import com.ogos.apprandomizador.core.ai.data.AiSettingsRepositoryImpl
import com.ogos.apprandomizador.core.ai.data.KeystoreSecretStore
import com.ogos.apprandomizador.core.ai.data.OpenAiCompatibleClient
import com.ogos.apprandomizador.core.data.IDefaultInitialization
import com.ogos.apprandomizador.core.database.AppDatabase
import com.ogos.apprandomizador.core.datastore.DataStoreManager
import com.ogos.apprandomizador.core.entropy.EntropySource
import com.ogos.apprandomizador.core.entropy.SecureEntropySource
import com.ogos.apprandomizador.core.entropy.SystemWallClock
import com.ogos.apprandomizador.core.entropy.WallClock
import com.ogos.apprandomizador.core.outcome.OracleRepository
import com.ogos.apprandomizador.features.randomize.data.DefaultInitialize
import com.ogos.apprandomizador.features.randomize.data.ItemListRepository
import com.ogos.apprandomizador.features.tarot.domain.AiReadingService
import com.ogos.apprandomizador.features.tarot.history.data.TarotHistoryRepositoryImpl
import com.ogos.apprandomizador.features.oracle.domain.OracleAiService
import com.ogos.apprandomizador.features.oracle.history.data.OracleHistoryRepositoryImpl
import kotlinx.coroutines.Dispatchers

/** Grafo de dependências da aplicação (composition root dos serviços). */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val wallClock: WallClock by lazy { SystemWallClock }
    val defaultInitialization: IDefaultInitialization by lazy { DefaultInitialize(wallClock) }
    val database by lazy { AppDatabase.getDatabase(appContext) }
    val repository by lazy {
        ItemListRepository(
            database,
            database.itemDao(),
            database.drawHistoryDao(),
            dataStoreManager,
            wallClock,
            entropySource
        )
    }
    val dataStoreManager by lazy { DataStoreManager(appContext) }
    private val historyStore by lazy { KeystoreSecretStore("aleastra_history_v1") }
    val oracleRepository by lazy {
        OracleRepository(database, historyStore, wallClock, Dispatchers.IO)
    }
    val oracleHistoryRepository by lazy {
        OracleHistoryRepositoryImpl(database, historyStore, Dispatchers.IO)
    }
    val tarotHistoryRepository by lazy {
        TarotHistoryRepositoryImpl(database, historyStore, Dispatchers.IO)
    }
    val aiSettingsRepository by lazy {
        AiSettingsRepositoryImpl(AiSettingsDataStore(appContext), KeystoreSecretStore(), Dispatchers.IO)
    }
    val llmClient by lazy { OpenAiCompatibleClient() }
    val aiReadingService by lazy { AiReadingService(llmClient, aiSettingsRepository) }
    val oracleAiService by lazy { OracleAiService(llmClient, aiSettingsRepository) }
    val entropySource: EntropySource by lazy { SecureEntropySource() }
}
