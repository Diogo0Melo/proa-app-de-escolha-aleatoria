package com.ogos.apprandomizador.core.datastore

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.ogos.apprandomizador.core.data.IAppSettings
import com.ogos.apprandomizador.core.data.IRouletteSettings
import com.ogos.apprandomizador.core.data.NavigationPreferences
import com.ogos.apprandomizador.core.data.OracleInitialSource
import com.ogos.apprandomizador.core.data.OracleSourcePreference
import com.ogos.apprandomizador.core.ui.navigation.ModeCatalog
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import com.ogos.apprandomizador.core.color.ItemColorStrategy

val Context.dataStore by preferencesDataStore(name = "settings")

class DataStoreManager(private val context: Context) : IRouletteSettings, IAppSettings {
    private val dataStore = context.dataStore

    companion object {
        private val ITEM_COLOR_STRATEGY = stringPreferencesKey("item_color_strategy")
        private val ORACLE_INITIAL_SOURCE = stringPreferencesKey("oracle_initial_source")
        private val ORACLE_CUSTOM_SOURCE = longPreferencesKey("oracle_custom_source")
        private val ORACLE_LAST_SOURCE = longPreferencesKey("oracle_last_source")
        private val NAVIGATION_SHORTCUTS = stringPreferencesKey("navigation_shortcuts")
        private val STARTUP_SCREEN = stringPreferencesKey("startup_screen")
        private val DEFAULT_SHORTCUTS = listOf("draw", "shuffle", "fingers", null)

        val IS_FIRST_TIME = booleanPreferencesKey("is_first_time")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val THEME_PALETTE = stringPreferencesKey("theme_palette")
        val IS_SOUND_ON = booleanPreferencesKey("is_sound_on")
        private val FINGERS_VOICE_ENABLED = booleanPreferencesKey("fingers_voice_enabled")
        val SPEECH_RATE = floatPreferencesKey("speech_rate")
        val AUTO_TTS = booleanPreferencesKey("auto_tts")
        private val HISTORY_PROTECTION = booleanPreferencesKey("history_protection")
        val ROULETTE_RESET_ON_ENTER = booleanPreferencesKey("roulette_reset_on_enter")

        internal fun decodeShortcuts(encoded: String?): List<String?> {
            if (encoded == null) return DEFAULT_SHORTCUTS
            val slots = try {
                Json.parseToJsonElement(encoded) as? JsonArray
            } catch (_: SerializationException) {
                null
            }
            if (slots == null || slots.size != DEFAULT_SHORTCUTS.size) return DEFAULT_SHORTCUTS
            val used = mutableSetOf<String>()
            return slots.map { slot ->
                when {
                    slot == JsonNull -> null
                    slot is JsonPrimitive && slot.isString ->
                        ModeCatalog.find(slot.content)?.id?.takeIf(used::add)
                    else -> return DEFAULT_SHORTCUTS
                }
            }
        }
    }

    override val itemColorStrategy = dataStore.data.map { preferences ->
        ItemColorStrategy.entries.firstOrNull { it.name == preferences[ITEM_COLOR_STRATEGY] }
            ?: ItemColorStrategy.SPECTRUM
    }

    override suspend fun saveItemColorStrategy(strategy: ItemColorStrategy) {
        dataStore.edit { it[ITEM_COLOR_STRATEGY] = strategy.name }
    }

    override val oracleSourcePreference = dataStore.data.map { preferences ->
        OracleSourcePreference(
            mode = OracleInitialSource.entries.firstOrNull { it.name == preferences[ORACLE_INITIAL_SOURCE] }
                ?: OracleInitialSource.CLASSIC,
            customId = preferences[ORACLE_CUSTOM_SOURCE],
            lastId = preferences[ORACLE_LAST_SOURCE],
        )
    }

    override suspend fun saveOracleInitialSource(mode: OracleInitialSource, customId: Long?) {
        dataStore.edit {
            it[ORACLE_INITIAL_SOURCE] = mode.name
            if (mode == OracleInitialSource.CUSTOM && customId != null) it[ORACLE_CUSTOM_SOURCE] = customId
        }
    }

    override suspend fun saveLastOracleSource(id: Long?) {
        dataStore.edit {
            if (id == null) it.remove(ORACLE_LAST_SOURCE) else it[ORACLE_LAST_SOURCE] = id
        }
    }

    override suspend fun clearOracleSourceReferences(id: Long) {
        dataStore.edit {
            if (it[ORACLE_CUSTOM_SOURCE] == id) it.remove(ORACLE_CUSTOM_SOURCE)
            if (it[ORACLE_LAST_SOURCE] == id) it.remove(ORACLE_LAST_SOURCE)
        }
    }

    override val navigationPreferences: Flow<NavigationPreferences> = dataStore.data.map {
        NavigationPreferences(
            shortcuts = decodeShortcuts(it[NAVIGATION_SHORTCUTS]),
            startupScreen = ModeCatalog.find(it[STARTUP_SCREEN])?.id ?: ModeCatalog.MODES_ID
        )
    }

    override suspend fun setNavigationShortcut(position: Int, modeId: String?) {
        require(position in DEFAULT_SHORTCUTS.indices)
        val id = ModeCatalog.find(modeId)?.id
        dataStore.edit { preferences ->
            val slots = decodeShortcuts(preferences[NAVIGATION_SHORTCUTS]).toMutableList()
            val previous = slots[position]
            if (previous != id) {
                if (id != null) {
                    val other = slots.indexOf(id)
                    if (other >= 0) slots[other] = previous
                }
                slots[position] = id
                preferences[NAVIGATION_SHORTCUTS] = Json.encodeToString(slots.toList())
            }
        }
    }

    override suspend fun resetNavigationShortcuts() {
        dataStore.edit { it[NAVIGATION_SHORTCUTS] = Json.encodeToString(DEFAULT_SHORTCUTS) }
    }

    override suspend fun saveStartupScreen(modeId: String) {
        dataStore.edit {
            it[STARTUP_SCREEN] = ModeCatalog.find(modeId)?.id ?: ModeCatalog.MODES_ID
        }
    }

    /** Marca o conteúdo inicial como semeado. Depois disso a inicialização não roda de novo. */
    override suspend fun markSeeded() {
        dataStore.edit {
            it[IS_FIRST_TIME] = false
        }
    }

    /** true enquanto o conteúdo inicial não foi semeado. A chave gravada mantém o nome antigo para não re-semear quem já usa o app. */
    override val needsSeed: Flow<Boolean> = dataStore.data.map {
        it[IS_FIRST_TIME] ?: true
    }

    override val themePalette: Flow<String> = dataStore.data.map { it[THEME_PALETTE] ?: "prisma_neon" }

    override suspend fun saveThemePalette(key: String) {
        dataStore.edit { it[THEME_PALETTE] = key }
    }

    override val themeMode: Flow<String> = dataStore.data.map {
        it[THEME_MODE] ?: "system"
    }

    override suspend fun saveThemeMode(mode: String) {
        dataStore.edit {
            it[THEME_MODE] = mode
        }
    }

    override val isSoundOn: Flow<Boolean> = dataStore.data.map {
        it[IS_SOUND_ON] ?: true
    }

    override suspend fun saveSoundOn(enabled: Boolean) {
        dataStore.edit {
            it[IS_SOUND_ON] = enabled
        }
    }

    override val fingersVoiceEnabled: Flow<Boolean> = dataStore.data.map {
        it[FINGERS_VOICE_ENABLED] ?: true
    }

    override suspend fun saveFingersVoiceEnabled(enabled: Boolean) {
        dataStore.edit { it[FINGERS_VOICE_ENABLED] = enabled }
    }

    override val speechRate: Flow<Float> = dataStore.data.map {
        (it[SPEECH_RATE] ?: 1.0f).coerceIn(0.5f, 1.5f)
    }

    override suspend fun saveSpeechRate(rate: Float) {
        dataStore.edit {
            it[SPEECH_RATE] = rate.coerceIn(0.5f, 1.5f)
        }
    }

    override val autoTts: Flow<Boolean> = dataStore.data.map {
        it[AUTO_TTS] ?: false
    }

    override suspend fun saveAutoTts(enabled: Boolean) {
        dataStore.edit {
            it[AUTO_TTS] = enabled
        }
    }

    override val historyProtection: Flow<Boolean> = dataStore.data.map {
        it[HISTORY_PROTECTION] ?: false
    }

    override suspend fun saveHistoryProtection(enabled: Boolean) {
        dataStore.edit { it[HISTORY_PROTECTION] = enabled }
    }

    override val rouletteResetOnEnter: Flow<Boolean> = dataStore.data.map {
        it[ROULETTE_RESET_ON_ENTER] ?: false
    }

    override suspend fun saveRouletteResetOnEnter(enabled: Boolean) {
        dataStore.edit {
            it[ROULETTE_RESET_ON_ENTER] = enabled
        }
    }

    override suspend fun resetOnEnterEnabled(): Boolean = rouletteResetOnEnter.first()

}
