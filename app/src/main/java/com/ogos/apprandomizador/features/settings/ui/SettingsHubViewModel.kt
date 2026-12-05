package com.ogos.apprandomizador.features.settings.ui

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ogos.apprandomizador.core.ai.domain.AiSettingsRepository
import com.ogos.apprandomizador.core.ai.domain.isAiReady
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import com.ogos.apprandomizador.core.color.ItemColorStrategy
import com.ogos.apprandomizador.core.data.IAppSettings
import com.ogos.apprandomizador.core.data.IRepository
import com.ogos.apprandomizador.core.model.ListVisibility
import com.ogos.apprandomizador.core.data.OracleInitialSource
import com.ogos.apprandomizador.core.data.OracleSourcePreference
import com.ogos.apprandomizador.core.model.ItemList

enum class AiHubStatus {
    NOT_CONFIGURED,
    DISABLED,
    KEY_UNAVAILABLE,
    READY
}

@Immutable
data class SettingsHubUiState(
    val aiStatus: AiHubStatus = AiHubStatus.NOT_CONFIGURED,
    val colorStrategy: ItemColorStrategy = ItemColorStrategy.SPECTRUM,
    val oraclePreference: OracleSourcePreference = OracleSourcePreference(),
    val lists: List<ItemList> = emptyList(),
    val preferencesReady: Boolean = false,
)

class SettingsHubViewModel(
    aiSettingsRepository: AiSettingsRepository,
    private val appSettings: IAppSettings,
    private val rouletteSource: IRepository,
) : ViewModel() {
    val uiState: StateFlow<SettingsHubUiState> = combine(
        aiSettingsRepository.settings, appSettings.itemColorStrategy,
        appSettings.oracleSourcePreference, rouletteSource.allItems,
    ) { settings, strategy, preference, lists ->
            val status = when {
                settings.isAiReady() -> AiHubStatus.READY
                settings.config != null && !settings.config.enabled -> AiHubStatus.DISABLED
                settings.hasSavedKey && !settings.canReadKey -> AiHubStatus.KEY_UNAVAILABLE
                else -> AiHubStatus.NOT_CONFIGURED
            }
            SettingsHubUiState(status, strategy, preference, lists, preferencesReady = true)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = SettingsHubUiState()
        )

    fun setVisibility(id: Long, mode: ListVisibility, visible: Boolean) {
        viewModelScope.launch { rouletteSource.setVisibility(id, mode, visible) }
    }

    fun setColorStrategy(strategy: ItemColorStrategy) {
        viewModelScope.launch { appSettings.saveItemColorStrategy(strategy) }
    }

    fun setOracleSource(mode: OracleInitialSource, id: Long?) {
        viewModelScope.launch { appSettings.saveOracleInitialSource(mode, id) }
    }
}
