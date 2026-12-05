package com.ogos.apprandomizador.core.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ogos.apprandomizador.core.data.IAppSettings
import com.ogos.apprandomizador.core.data.IDefaultInitialization
import com.ogos.apprandomizador.core.data.IRepository
import com.ogos.apprandomizador.core.data.NavigationPreferences
import com.ogos.apprandomizador.core.entropy.EntropySource
import com.ogos.apprandomizador.core.surprise.domain.drawSurpriseMode
import com.ogos.apprandomizador.core.ui.theme.ThemeMode
import com.ogos.apprandomizador.core.ui.theme.ThemePalette
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(
    private val repository: IRepository,
    private val appSettings: IAppSettings,
    defaultInitilization: IDefaultInitialization,
    private val entropySource: EntropySource
) : ViewModel() {
    private val _isReady = MutableStateFlow(false)
    val isReady = _isReady.asStateFlow()

    val navigationPreferences: StateFlow<NavigationPreferences?> = appSettings.navigationPreferences
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    internal fun surpriseDraw(modeIds: List<String>, currentId: String?) =
        drawSurpriseMode(modeIds, currentId, entropySource)

    fun setNavigationShortcut(position: Int, modeId: String?) {
        viewModelScope.launch { appSettings.setNavigationShortcut(position, modeId) }
    }

    fun resetNavigationShortcuts() {
        viewModelScope.launch { appSettings.resetNavigationShortcuts() }
    }

    fun setStartupScreen(modeId: String) {
        viewModelScope.launch { appSettings.saveStartupScreen(modeId) }
    }

    val themePalette = appSettings.themePalette.map { ThemePalette.fromKey(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ThemePalette.PRISMA_NEON)

    fun setThemePalette(palette: ThemePalette) {
        viewModelScope.launch { appSettings.saveThemePalette(palette.key) }
    }

    val themeMode: StateFlow<ThemeMode?> = appSettings.themeMode
        .map<String, ThemeMode?> { ThemeMode.fromKey(it) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null
        )

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            appSettings.saveThemeMode(mode.key)
        }
    }

    val soundEnabled: StateFlow<Boolean> = appSettings.isSoundOn
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = true
        )

    fun setSoundEnabled(enabled: Boolean) {
        viewModelScope.launch {
            appSettings.saveSoundOn(enabled)
        }
    }

    val fingersVoiceEnabled: StateFlow<Boolean> = appSettings.fingersVoiceEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    fun setFingersVoiceEnabled(enabled: Boolean) {
        viewModelScope.launch { appSettings.saveFingersVoiceEnabled(enabled) }
    }

    val speechRate: StateFlow<Float> = appSettings.speechRate
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = 1.0f
        )

    fun setSpeechRate(rate: Float) {
        viewModelScope.launch {
            appSettings.saveSpeechRate(rate)
        }
    }

    val autoTtsEnabled: StateFlow<Boolean> = appSettings.autoTts
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = false
        )

    fun setAutoTtsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            appSettings.saveAutoTts(enabled)
        }
    }

    val historyProtection: StateFlow<Boolean?> = appSettings.historyProtection
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun setHistoryProtection(enabled: Boolean) {
        viewModelScope.launch {
            appSettings.saveHistoryProtection(enabled)
        }
    }

    val rouletteResetOnEnter: StateFlow<Boolean> = appSettings.rouletteResetOnEnter
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = false
        )

    fun setRouletteResetOnEnter(enabled: Boolean) {
        viewModelScope.launch {
            appSettings.saveRouletteResetOnEnter(enabled)
        }
    }

    init {
        // Seeding runs in the background; isReady flips immediately so the first
        // screen renders as soon as the theme resolves. Room flows stream the
        // seeded lists into the UI as each insert lands.
        viewModelScope.launch {
            val needsSeed = appSettings.needsSeed.first()
            defaultInitilization.initializeDatabase(needsSeed, appSettings, repository)
        }
        _isReady.value = true
    }
}
