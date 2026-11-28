package com.ogos.apprandomizador.core.datastore

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.ogos.apprandomizador.core.data.IRouletteSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

val Context.dataStore by preferencesDataStore(name = "settings")

class DataStoreManager(private val context: Context) : IRouletteSettings {
    private val dataStore = context.dataStore

    companion object {
        val IS_FIRST_TIME = booleanPreferencesKey("is_first_time")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val IS_SOUND_ON = booleanPreferencesKey("is_sound_on")
        val SPEECH_RATE = floatPreferencesKey("speech_rate")
        val AUTO_TTS = booleanPreferencesKey("auto_tts")
        val ROULETTE_RESET_ON_ENTER = booleanPreferencesKey("roulette_reset_on_enter")
    }

    /** Marca o conteúdo inicial como semeado. Depois disso a inicialização não roda de novo. */
    suspend fun markSeeded() {
        dataStore.edit {
            it[IS_FIRST_TIME] = false
        }
    }

    /** true enquanto o conteúdo inicial não foi semeado. A chave gravada mantém o nome antigo para não re-semear quem já usa o app. */
    val needsSeed: Flow<Boolean> = dataStore.data.map {
        it[IS_FIRST_TIME] ?: true
    }

    val themeMode: Flow<String> = dataStore.data.map {
        it[THEME_MODE] ?: "system"
    }

    suspend fun saveThemeMode(mode: String) {
        dataStore.edit {
            it[THEME_MODE] = mode
        }
    }

    val isSoundOn: Flow<Boolean> = dataStore.data.map {
        it[IS_SOUND_ON] ?: true
    }

    suspend fun saveSoundOn(enabled: Boolean) {
        dataStore.edit {
            it[IS_SOUND_ON] = enabled
        }
    }

    val speechRate: Flow<Float> = dataStore.data.map {
        (it[SPEECH_RATE] ?: 1.0f).coerceIn(0.5f, 1.5f)
    }

    suspend fun saveSpeechRate(rate: Float) {
        dataStore.edit {
            it[SPEECH_RATE] = rate.coerceIn(0.5f, 1.5f)
        }
    }

    val autoTts: Flow<Boolean> = dataStore.data.map {
        it[AUTO_TTS] ?: false
    }

    suspend fun saveAutoTts(enabled: Boolean) {
        dataStore.edit {
            it[AUTO_TTS] = enabled
        }
    }

    val rouletteResetOnEnter: Flow<Boolean> = dataStore.data.map {
        it[ROULETTE_RESET_ON_ENTER] ?: false
    }

    suspend fun saveRouletteResetOnEnter(enabled: Boolean) {
        dataStore.edit {
            it[ROULETTE_RESET_ON_ENTER] = enabled
        }
    }

    override suspend fun resetOnEnterEnabled(): Boolean = rouletteResetOnEnter.first()

}