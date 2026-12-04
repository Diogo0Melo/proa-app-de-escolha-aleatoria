package com.ogos.apprandomizador.core.di

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.ogos.apprandomizador.core.ai.domain.AiSettingsRepository
import com.ogos.apprandomizador.core.ai.domain.LlmClient
import com.ogos.apprandomizador.core.data.IAppSettings
import com.ogos.apprandomizador.core.data.IDefaultInitialization
import com.ogos.apprandomizador.core.data.IRepository
import com.ogos.apprandomizador.core.data.IRouletteSettings
import com.ogos.apprandomizador.core.entropy.EntropySource
import com.ogos.apprandomizador.core.entropy.MonotonicClock
import com.ogos.apprandomizador.core.entropy.AndroidMonotonicClock
import com.ogos.apprandomizador.core.entropy.SystemWallClock
import com.ogos.apprandomizador.core.entropy.WallClock
import com.ogos.apprandomizador.core.outcome.IOracleRepository
import com.ogos.apprandomizador.core.ui.MainViewModel
import com.ogos.apprandomizador.features.fingers.ui.FingersViewModel
import com.ogos.apprandomizador.features.tarot.data.FullTarotDeck
import com.ogos.apprandomizador.features.tarot.domain.IAiReadingService
import com.ogos.apprandomizador.features.tarot.domain.DeckProvider
import com.ogos.apprandomizador.features.tarot.domain.OfflineReadingInterpreter
import com.ogos.apprandomizador.features.oracle.domain.IOracleAiService
import com.ogos.apprandomizador.features.tarot.domain.ReadingInterpreter
import com.ogos.apprandomizador.features.ai_settings.ui.AiSettingsViewModel
import com.ogos.apprandomizador.features.hub.ui.ModesHubViewModel
import com.ogos.apprandomizador.features.oracle.ui.OracleViewModel
import com.ogos.apprandomizador.features.tarot.history.domain.TarotHistoryRepository
import com.ogos.apprandomizador.features.tarot.history.ui.TarotHistoryViewModel
import com.ogos.apprandomizador.features.tarot.ui.TarotViewModel
import com.ogos.apprandomizador.features.randomize.ui.RandomizeViewModel
import com.ogos.apprandomizador.features.randomize.editor.ui.ListEditorViewModel
import com.ogos.apprandomizador.features.oracle.history.domain.IOracleHistoryRepository
import com.ogos.apprandomizador.features.oracle.history.ui.OracleHistoryViewModel
import com.ogos.apprandomizador.features.settings.ui.SettingsHubViewModel
import com.ogos.apprandomizador.features.randomize.editor.domain.ListAiService

class ViewModelFactory(
    private val repository: IRepository,
    private val appSettings: IAppSettings,
    private val rouletteSettings: IRouletteSettings,
    private val defaultInitialization: IDefaultInitialization,
    private val entropySource: EntropySource,
    private val deckProvider: DeckProvider = FullTarotDeck,
    private val readingInterpreter: ReadingInterpreter = OfflineReadingInterpreter(),
    private val oracleRepository: IOracleRepository,
    private val aiSettingsRepository: AiSettingsRepository,
    private val aiReadingService: IAiReadingService,
    private val aiClient: LlmClient,
    private val oracleAiService: IOracleAiService,
    private val oracleHistoryRepository: IOracleHistoryRepository,
    private val tarotHistoryRepository: TarotHistoryRepository,
    private val tarotFallbackSummary: String,
    private val monotonicClock: MonotonicClock = AndroidMonotonicClock,
    private val wallClock: WallClock = SystemWallClock,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(MainViewModel::class.java) ->
                MainViewModel(repository, appSettings, defaultInitialization, entropySource) as T
            modelClass.isAssignableFrom(RandomizeViewModel::class.java) ->
                RandomizeViewModel(repository, entropySource, rouletteSettings) as T
            modelClass.isAssignableFrom(ListEditorViewModel::class.java) ->
                ListEditorViewModel(repository, entropySource, wallClock, appSettings, aiSettingsRepository, ListAiService(aiClient, aiSettingsRepository)) as T
            modelClass.isAssignableFrom(FingersViewModel::class.java) ->
                FingersViewModel(
                    entropySource = entropySource,
                    oracleRepository = oracleRepository
                ) as T
            modelClass.isAssignableFrom(ModesHubViewModel::class.java) ->
                ModesHubViewModel(oracleRepository) as T
            modelClass.isAssignableFrom(OracleViewModel::class.java) ->
                OracleViewModel(
                    entropySource = entropySource,
                    rouletteSource = repository,
                    oracleRepository = oracleRepository,
                    aiSettingsRepository = aiSettingsRepository,
                    aiService = oracleAiService,
                    appSettings = appSettings
                ) as T
            modelClass.isAssignableFrom(TarotViewModel::class.java) ->
                TarotViewModel(entropySource, deckProvider, readingInterpreter, oracleRepository = oracleRepository, aiReadingService = aiReadingService, aiSettingsRepository = aiSettingsRepository, fallbackSummary = tarotFallbackSummary) as T
            modelClass.isAssignableFrom(com.ogos.apprandomizador.features.ai_settings.ui.AiSettingsViewModel::class.java) ->
                com.ogos.apprandomizador.features.ai_settings.ui.AiSettingsViewModel(aiSettingsRepository, aiClient, monotonicClock) as T
            modelClass.isAssignableFrom(TarotHistoryViewModel::class.java) ->
                TarotHistoryViewModel(tarotHistoryRepository, deckProvider) as T
            modelClass.isAssignableFrom(OracleHistoryViewModel::class.java) ->
                OracleHistoryViewModel(oracleHistoryRepository) as T
            modelClass.isAssignableFrom(SettingsHubViewModel::class.java) ->
                SettingsHubViewModel(aiSettingsRepository, appSettings, repository) as T
            else -> throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
