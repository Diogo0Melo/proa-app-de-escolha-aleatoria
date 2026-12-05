package com.ogos.apprandomizador.core.ai.data

import com.ogos.apprandomizador.core.ai.domain.AiConfig
import com.ogos.apprandomizador.core.ai.domain.AiSettings
import com.ogos.apprandomizador.core.ai.domain.AiSettingsRepository
import com.ogos.apprandomizador.core.ai.domain.BaseUrlNormalizer
import com.ogos.apprandomizador.core.ai.domain.SecretStore
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext

class AiSettingsRepositoryImpl(
    private val dataStore: AiSettingsDataStore,
    private val secretStore: SecretStore,
    private val dispatcher: CoroutineDispatcher,
) : AiSettingsRepository {
    private data class KeyRead(val ciphertext: String, val readable: Boolean)

    private val lastKeyRead = MutableStateFlow<KeyRead?>(null)

    override val settings: Flow<AiSettings> = dataStore.values.combine(lastKeyRead) { stored, lastRead ->
        val ciphertext = stored.encryptedKey
        val readable = ciphertext != null && (
            lastRead?.takeIf { it.ciphertext == ciphertext }?.readable
                ?: (secretStore.decrypt(ciphertext) != null)
        )
        stored.settings.copy(canReadKey = readable)
    }.distinctUntilChanged().flowOn(dispatcher)

    override suspend fun save(config: AiConfig, apiKey: String?) {
        val normalized = AiConfig(BaseUrlNormalizer.normalize(config.baseUrl), config.model.trim(), config.enabled)
        require(normalized.model.isNotBlank()) { "Informe o model ID." }
        val encrypted = apiKey?.takeIf(String::isNotBlank)?.let(secretStore::encrypt)
        dataStore.save(normalized, encrypted)
    }

    override suspend fun removeCredentials() = dataStore.remove()

    override suspend fun saveConsent(authority: String) {
        require(authority.isNotBlank())
        dataStore.saveConsent(authority)
    }

    override suspend fun apiKey(): String? = withContext(dispatcher) {
        val encrypted = dataStore.encryptedKey() ?: return@withContext null
        val key = secretStore.decrypt(encrypted)
        lastKeyRead.value = KeyRead(encrypted, readable = key != null)
        key
    }
}
