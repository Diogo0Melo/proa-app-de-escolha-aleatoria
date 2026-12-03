package com.ogos.apprandomizador.core.data

import kotlinx.coroutines.flow.Flow

interface IAppSettings {
    val navigationPreferences: Flow<NavigationPreferences>
    suspend fun setNavigationShortcut(position: Int, modeId: String?)
    suspend fun resetNavigationShortcuts()
    suspend fun saveStartupScreen(modeId: String)

    val needsSeed: Flow<Boolean>
    suspend fun markSeeded()

    val themeMode: Flow<String>
    suspend fun saveThemeMode(mode: String)

    val isSoundOn: Flow<Boolean>
    suspend fun saveSoundOn(enabled: Boolean)

    val fingersVoiceEnabled: Flow<Boolean>
    suspend fun saveFingersVoiceEnabled(enabled: Boolean)

    val speechRate: Flow<Float>
    suspend fun saveSpeechRate(rate: Float)

    val autoTts: Flow<Boolean>
    suspend fun saveAutoTts(enabled: Boolean)

    val historyProtection: Flow<Boolean>
    suspend fun saveHistoryProtection(enabled: Boolean)

    val rouletteResetOnEnter: Flow<Boolean>
    suspend fun saveRouletteResetOnEnter(enabled: Boolean)
}
