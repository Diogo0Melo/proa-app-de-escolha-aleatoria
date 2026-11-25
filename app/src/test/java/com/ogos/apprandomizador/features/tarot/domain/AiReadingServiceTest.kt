package com.ogos.apprandomizador.features.tarot.domain

import com.ogos.apprandomizador.core.ai.domain.AiConfig
import com.ogos.apprandomizador.core.ai.domain.AiServicePolicy
import com.ogos.apprandomizador.core.ai.domain.AiSettings
import com.ogos.apprandomizador.core.ai.domain.AiSettingsRepository
import com.ogos.apprandomizador.core.ai.domain.LlmClient
import com.ogos.apprandomizador.core.ai.domain.LlmHttpException
import javax.net.ssl.SSLException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

class AiReadingServiceTest {
    private val card = TarotCard("00", 0, "O Louco", CardMeaning(listOf("começo"), "essência"), CardMeaning(listOf("medo"), "essência invertida"))
    private val draw = listOf(DrawnCard(card, false, SpreadPosition.SINGLE))
    private val validJson = """{"summary":"Resumo","sections":[{"position":"SINGLE","text":"Texto"}]}"""

    @Test fun `erro transitorio e limite de taxa sao retentados ate obter sucesso`() = runTest {
        val busy = ScriptedClient(LlmHttpException(503, "busy"), validJson)
        val attempts = mutableListOf<Int>()
        val result = service(busy).deepen("Pergunta", draw) { attempts += it }
        assertTrue(result is AiReadingResult.Success)
        assertEquals(2, busy.calls)
        assertEquals(listOf(2), attempts)

        val rateLimited = ScriptedClient(LlmHttpException(429, "rate"), validJson)
        assertTrue(service(rateLimited).deepen(null, draw) is AiReadingResult.Success)
        assertEquals(2, rateLimited.calls)
    }

    @Test fun `falhas permanentes nao sao retentadas e esgotar tentativas ou ausencia de config desiste`() = runTest {
        val unauthorized = ScriptedClient(LlmHttpException(401, "unauthorized"), validJson)
        val keyResult = service(unauthorized).deepen(null, draw) as AiReadingResult.Failure
        assertEquals("A chave foi recusada pelo provedor.", keyResult.reason)
        assertEquals(1, unauthorized.calls)

        val cert = ScriptedClient(SSLException("bad cert"), validJson)
        assertTrue(service(cert).deepen(null, draw) is AiReadingResult.Failure)
        assertEquals(1, cert.calls)

        val invalid = ScriptedClient("texto livre sem json")
        val invalidResult = service(invalid).deepen(null, draw) as AiReadingResult.Failure
        assertEquals(AiServicePolicy.INVALID_RESPONSE, invalidResult.reason)
        assertEquals(1, invalid.calls)

        val exhausted = ScriptedClient(LlmHttpException(500, "down"), LlmHttpException(500, "down"), LlmHttpException(500, "down"))
        assertTrue(service(exhausted).deepen(null, draw) is AiReadingResult.Failure)
        assertEquals(3, exhausted.calls)

        val unconfigured = ScriptedClient(validJson)
        val notConfigured = service(unconfigured, configured = false).deepen(null, draw) as AiReadingResult.Failure
        assertEquals(AiServicePolicy.NOT_CONFIGURED, notConfigured.reason)
        assertEquals(0, unconfigured.calls)
    }

    @Test fun `orcamento total estourado vira mensagem de tempo`() = runTest {
        val slow = object : LlmClient by ScriptedClient() {
            override suspend fun complete(baseUrl: String, apiKey: String, model: String, prompt: String): String {
                delay(60_000)
                return validJson
            }
        }
        val service = AiReadingService(slow, FakeSettings(), retryDelaysMillis = emptyList(), totalBudgetMillis = 100L)
        val result = service.deepen(null, draw) as AiReadingResult.Failure
        assertEquals(AiServicePolicy.TIMEOUT_MESSAGE, result.reason)
    }

    private fun service(client: LlmClient, configured: Boolean = true) =
        AiReadingService(client, FakeSettings(configured), retryDelaysMillis = listOf(1L, 1L))

    /** Respostas roteirizadas: um Throwable é lançado, uma String é devolvida. */
    private class ScriptedClient(vararg responses: Any) : LlmClient {
        private val queue = ArrayDeque(responses.toList())
        var calls = 0
            private set

        override suspend fun listModels(baseUrl: String, apiKey: String): List<String> = emptyList()
        override suspend fun ping(baseUrl: String, apiKey: String, model: String) = Unit
        override suspend fun complete(baseUrl: String, apiKey: String, model: String, prompt: String): String {
            calls++
            return when (val next = queue.removeFirst()) {
                is Throwable -> throw next
                else -> next as String
            }
        }
    }

    private class FakeSettings(configured: Boolean = true) : AiSettingsRepository {
        override val settings = MutableStateFlow(
            if (configured) AiSettings(AiConfig("https://api.openai.com/v1", "model"), true, "api.openai.com")
            else AiSettings()
        )
        override suspend fun save(config: AiConfig, apiKey: String?) = Unit
        override suspend fun removeCredentials() = Unit
        override suspend fun apiKey(): String? = "fake-key"
        override suspend fun saveConsent(authority: String) = Unit
    }
}
