package com.ogos.apprandomizador.core.ai.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.ogos.apprandomizador.core.ai.domain.AiConfig
import com.ogos.apprandomizador.core.ai.domain.AiSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.aiSettingsStore by preferencesDataStore(name = "ai_settings")

internal data class StoredAiSettings(
    val settings: AiSettings,
    val encryptedKey: String?,
)

class AiSettingsDataStore internal constructor(private val store: DataStore<Preferences>) {
    constructor(context: Context) : this(context.aiSettingsStore)

    internal val values: Flow<StoredAiSettings> = store.data.map { prefs ->
        val base = prefs[BASE_URL].orEmpty()
        val model = prefs[MODEL].orEmpty()
        val encrypted = prefs[ENCRYPTED_KEY]?.takeIf(String::isNotBlank)
        StoredAiSettings(
            settings = AiSettings(
                config = if (base.isNotBlank() && model.isNotBlank()) AiConfig(base, model, prefs[ENABLED] ?: true) else null,
                hasSavedKey = encrypted != null,
                consentedAuthority = prefs[CONSENT_AUTHORITY]
            ),
            encryptedKey = encrypted
        )
    }

    suspend fun save(config: AiConfig, encryptedKey: String?) {
        store.edit { prefs ->
            prefs[BASE_URL] = config.baseUrl
            prefs[MODEL] = config.model
            prefs[ENABLED] = config.enabled
            if (!encryptedKey.isNullOrBlank()) prefs[ENCRYPTED_KEY] = encryptedKey
        }
    }

    suspend fun encryptedKey(): String? = store.data.first()[ENCRYPTED_KEY]
    suspend fun saveConsent(authority: String) { store.edit { it[CONSENT_AUTHORITY] = authority } }
    suspend fun remove() { store.edit { it.clear() } }

    private companion object {
        val BASE_URL = stringPreferencesKey("base_url")
        val MODEL = stringPreferencesKey("model")
        val ENABLED = booleanPreferencesKey("enabled")
        val ENCRYPTED_KEY = stringPreferencesKey("encrypted_api_key")
        val CONSENT_AUTHORITY = stringPreferencesKey("consent_authority")
    }
}
