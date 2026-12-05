package com.ogos.apprandomizador.core.ai.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import java.security.KeyStore
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class KeystoreSecretStoreTest {
    @Test fun encryptsAndDecryptsWithAndroidKeystore() {
        val alias = "aleastra_test_secret_roundtrip_v1"
        val store = KeystoreSecretStore(alias)
        try {
            val encrypted = store.encrypt("test-api-key")
            assertNotEquals("test-api-key", encrypted)
            assertEquals("test-api-key", KeystoreSecretStore(alias).decrypt(encrypted))
        } finally {
            keyStore().deleteEntry(alias)
        }
    }

    @Test fun invalidCiphertextReturnsNullWithoutCreatingMissingKey() {
        val sourceAlias = "aleastra_test_secret_source_v1"
        val missingAlias = "aleastra_test_secret_missing_v1"
        try {
            keyStore().deleteEntry(missingAlias)
            val ciphertext = KeystoreSecretStore(sourceAlias).encrypt("test-value")
            val missing = KeystoreSecretStore(missingAlias)
            assertNull(missing.decrypt(ciphertext))
            assertNull(missing.decrypt("not-valid-ciphertext"))
            assertFalse(keyStore().containsAlias(missingAlias))
        } finally {
            keyStore().deleteEntry(sourceAlias)
            keyStore().deleteEntry(missingAlias)
        }
    }

    private fun keyStore(): KeyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
}
