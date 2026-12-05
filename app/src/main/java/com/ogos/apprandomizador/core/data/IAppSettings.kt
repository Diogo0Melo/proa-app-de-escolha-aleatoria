package com.ogos.apprandomizador.core.data

import kotlinx.coroutines.flow.Flow
import com.ogos.apprandomizador.core.color.ItemColorStrategy

interface IAppSettings {
    val itemColorStrategy: Flow<ItemColorStrategy>
    suspend fun saveItemColorStrategy(strategy: ItemColorStrategy)
    val oracleSourcePreference: Flow<OracleSourcePreference>
    suspend fun saveOracleInitialSource(mode: OracleInitialSource, customId: Long? = null)
    suspend fun saveLastOracleSource(id: Long?)
    suspend fun clearOracleSourceReferences(id: Long)

    val navigationPreferences: Flow<NavigationPreferences>
    suspend fun setNavigationShortcut(position: Int, modeId: String?)
    suspend fun resetNavigationShortcuts()
    suspend fun saveStartupScreen(modeId: String)

    val needsSeed: Flow<Boolean>
    suspend fun markSeeded()

    val themePalette: Flow<String>
    suspend fun saveThemePalette(key: String)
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
