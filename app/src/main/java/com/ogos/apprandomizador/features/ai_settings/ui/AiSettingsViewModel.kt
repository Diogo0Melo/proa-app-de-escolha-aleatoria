package com.ogos.apprandomizador.features.ai_settings.ui

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ogos.apprandomizador.core.ai.domain.AiConfig
import com.ogos.apprandomizador.core.ai.domain.AiSettingsRepository
import com.ogos.apprandomizador.core.ai.domain.ApiErrorMapper
import com.ogos.apprandomizador.core.ai.domain.BaseUrlNormalizer
import com.ogos.apprandomizador.core.ai.domain.LlmClient
import com.ogos.apprandomizador.core.ai.domain.LlmHttpException
import com.ogos.apprandomizador.core.ai.domain.Secret
import com.ogos.apprandomizador.core.entropy.MonotonicClock
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

private const val DEFAULT_BASE_URL = "https://api.openai.com/v1"

/** Autoridade (host:porta) da URL, ou null se inválida. Calculada no ViewModel, nunca na composição. */
internal fun authorityOrNull(baseUrl: String): String? = runCatching { BaseUrlNormalizer.authority(baseUrl) }.getOrNull()

sealed interface AiSettingsMessage {
    data object ConsentRequired : AiSettingsMessage
    data object ApiKeyRequired : AiSettingsMessage
    data object SavedKeyUnavailable : AiSettingsMessage
    data object ModelIdRequired : AiSettingsMessage
    data object ConnectedNoModels : AiSettingsMessage
    data object Saved : AiSettingsMessage
    data class Raw(val text: String) : AiSettingsMessage
}

sealed interface ConnectionState {
    data object Idle : ConnectionState
    data object Testing : ConnectionState
    data class Success(val modelCount: Int, val elapsedMillis: Long) : ConnectionState
    data class Error(val message: AiSettingsMessage) : ConnectionState
}

@Immutable
data class AiSettingsUiState(
    val baseUrl: String = DEFAULT_BASE_URL,
    val baseUrlAuthority: String? = authorityOrNull(DEFAULT_BASE_URL),
    val model: String = "",
    val apiKeyInput: Secret? = null,
    val hasSavedKey: Boolean = false,
    val consentedAuthority: String? = null,
    val enabled: Boolean = true,
    val models: List<String> = emptyList(),
    val showAllModels: Boolean = false,
    val connection: ConnectionState = ConnectionState.Idle,
    val message: AiSettingsMessage? = null,
    val isSaving: Boolean = false
) {
    val hasConsent: Boolean
        get() = consentedAuthority != null && baseUrlAuthority == consentedAuthority
}

class AiSettingsViewModel(
    private val repository: AiSettingsRepository,
    private val client: LlmClient,
    private val monotonicClock: MonotonicClock
) : ViewModel() {
    private val _state = MutableStateFlow(AiSettingsUiState())
    private var settingsLoaded = false
    private var connectionJob: kotlinx.coroutines.Job? = null
    val state: StateFlow<AiSettingsUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            repository.settings.collect { settings ->
                val config = settings.config
                val firstLoad = !settingsLoaded
                settingsLoaded = true
                val loadedBaseUrl = if (firstLoad) config?.baseUrl ?: _state.value.baseUrl else _state.value.baseUrl
                _state.value = _state.value.copy(
                    baseUrl = loadedBaseUrl,
                    baseUrlAuthority = authorityOrNull(loadedBaseUrl),
                    model = if (firstLoad) config?.model ?: _state.value.model else _state.value.model,
                    enabled = if (firstLoad) config?.enabled ?: true else _state.value.enabled,
                    hasSavedKey = settings.hasSavedKey,
                    consentedAuthority = settings.consentedAuthority
                )
            }
        }
    }

    fun updateBaseUrl(value: String) {
        connectionJob?.cancel()
        _state.value = _state.value.copy(baseUrl = value, baseUrlAuthority = authorityOrNull(value), models = emptyList(), connection = ConnectionState.Idle, message = null)
    }
    fun updateModel(value: String) { connectionJob?.cancel(); _state.value = _state.value.copy(model = value, connection = ConnectionState.Idle) }
    fun updateApiKey(value: String) { connectionJob?.cancel(); _state.value = _state.value.copy(apiKeyInput = value.takeIf(String::isNotEmpty)?.let(::Secret), connection = ConnectionState.Idle) }
    fun toggleEnabled(value: Boolean) { _state.value = _state.value.copy(enabled = value) }
    fun toggleShowAll(value: Boolean) { _state.value = _state.value.copy(showAllModels = value) }

    fun acceptConsentAndTest() {
        viewModelScope.launch {
            try {
                val authority = BaseUrlNormalizer.authority(_state.value.baseUrl)
                repository.saveConsent(authority)
                _state.value = _state.value.copy(consentedAuthority = authority)
                testConnection()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _state.value = _state.value.copy(message = AiSettingsMessage.Raw(ApiErrorMapper.message(error)))
            }
        }
    }

    fun testConnection() {
        if (_state.value.connection == ConnectionState.Testing || connectionJob?.isActive == true) return
        val input = _state.value
        if (!input.hasConsent) {
            _state.value = input.copy(message = AiSettingsMessage.ConsentRequired)
            return
        }
        connectionJob = viewModelScope.launch {
            _state.value = input.copy(connection = ConnectionState.Testing, message = null)
            val started = monotonicClock.nowMillis()
            try {
                val base = BaseUrlNormalizer.normalize(input.baseUrl)
                val key = input.apiKeyInput?.value?.takeIf(String::isNotBlank) ?: repository.apiKey()
                if (key == null) {
                    val message = if (input.hasSavedKey) AiSettingsMessage.SavedKeyUnavailable
                    else AiSettingsMessage.ApiKeyRequired
                    _state.value = _state.value.copy(connection = ConnectionState.Error(message), message = null)
                    return@launch
                }
                val models = try {
                    client.listModels(base, key)
                } catch (status: LlmHttpException) {
                    if (status.statusCode !in setOf(404, 405)) throw status
                    if (input.model.isBlank()) {
                        _state.value = _state.value.copy(connection = ConnectionState.Error(AiSettingsMessage.ModelIdRequired), message = null)
                        return@launch
                    }
                    client.ping(base, key, input.model.trim())
                    emptyList()
                }
                _state.value = _state.value.copy(
                    models = models,
                    connection = ConnectionState.Success(models.size, monotonicClock.nowMillis() - started),
                    message = if (models.isEmpty()) AiSettingsMessage.ConnectedNoModels else null
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _state.value = _state.value.copy(connection = ConnectionState.Error(AiSettingsMessage.Raw(ApiErrorMapper.message(error))), message = null)
            }
        }
    }

    fun save() {
        connectionJob?.cancel()
        val current = _state.value.copy(connection = ConnectionState.Idle)
        viewModelScope.launch {
            _state.value = current.copy(isSaving = true, message = null)
            try {
                repository.save(AiConfig(current.baseUrl, current.model, current.enabled), current.apiKeyInput?.value)
                _state.value = _state.value.copy(isSaving = false, apiKeyInput = null, message = AiSettingsMessage.Saved)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _state.value = _state.value.copy(isSaving = false, message = AiSettingsMessage.Raw(ApiErrorMapper.message(error)))
            }
        }
    }

    fun removeCredentials() {
        connectionJob?.cancel()
        viewModelScope.launch {
            try {
                repository.removeCredentials()
                settingsLoaded = true
                _state.value = AiSettingsUiState()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _state.value = _state.value.copy(message = AiSettingsMessage.Raw(ApiErrorMapper.message(error)))
            }
        }
    }

    fun visibleModels(): List<String> = _state.value.models.filter { model ->
        _state.value.showAllModels || listOf("embedding", "whisper", "tts", "image").none { model.contains(it, true) }
    }
}
