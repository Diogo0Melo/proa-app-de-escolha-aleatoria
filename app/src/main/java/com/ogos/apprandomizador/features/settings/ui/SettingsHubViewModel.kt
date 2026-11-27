package com.ogos.apprandomizador.features.settings.ui

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ogos.apprandomizador.core.ai.domain.AiSettingsRepository
import com.ogos.apprandomizador.core.ai.domain.isAiReady
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

enum class AiHubStatus {
    NOT_CONFIGURED,
    DISABLED,
    READY
}

@Immutable
data class SettingsHubUiState(
    val aiStatus: AiHubStatus = AiHubStatus.NOT_CONFIGURED
)

class SettingsHubViewModel(
    aiSettingsRepository: AiSettingsRepository
) : ViewModel() {
    val uiState: StateFlow<SettingsHubUiState> = aiSettingsRepository.settings
        .map { settings ->
            val status = when {
                settings.isAiReady() -> AiHubStatus.READY
                settings.config != null && !settings.config.enabled -> AiHubStatus.DISABLED
                else -> AiHubStatus.NOT_CONFIGURED
            }
            SettingsHubUiState(aiStatus = status)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = SettingsHubUiState()
        )
}
