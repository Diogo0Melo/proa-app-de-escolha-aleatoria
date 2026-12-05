package com.ogos.apprandomizador.core.ai.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.ogos.apprandomizador.core.ai.domain.AiConfig
import com.ogos.apprandomizador.core.ai.domain.SecretStore
import com.ogos.apprandomizador.core.ai.domain.isAiReady
import java.nio.file.Files
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AiSettingsRepositoryPersistenceTest {
    @Test fun failedReadPreservesCredentialUntilExplicitRemoval() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val directory = Files.createTempDirectory(context.cacheDir.toPath(), "ai-settings-test").toFile()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        try {
            val store = AiSettingsDataStore(PreferenceDataStoreFactory.create(scope = scope) {
                directory.resolve("isolated.preferences_pb")
            })
            val secretStore = object : SecretStore {
                var readable = false
                override fun encrypt(secret: String) = "ciphertext:$secret"
                override fun decrypt(ciphertext: String) = if (readable) ciphertext.removePrefix("ciphertext:") else null
            }
            val repository = AiSettingsRepositoryImpl(store, secretStore, Dispatchers.IO)
            repository.save(AiConfig("https://example.com/v1", "test-model"), "fake-test-value")
            repository.saveConsent("example.com")
            val original = store.encryptedKey()
            assertNotNull(original)
            val beforeRetry = repository.settings.first()
            assertTrue(beforeRetry.hasSavedKey)
            assertFalse(beforeRetry.isAiReady())
            assertNull(repository.apiKey())
            assertEquals(original, store.encryptedKey())

            secretStore.readable = true
            assertEquals("fake-test-value", repository.apiKey())
            assertTrue(repository.settings.first().isAiReady())

            secretStore.readable = false
            assertNull(repository.apiKey())
            assertFalse(repository.settings.first().isAiReady())
            assertEquals(original, store.encryptedKey())

            repository.removeCredentials()
            assertNull(store.encryptedKey())
            assertFalse(repository.settings.first().hasSavedKey)
        } finally {
            scope.cancel()
            directory.deleteRecursively()
        }
    }
}
