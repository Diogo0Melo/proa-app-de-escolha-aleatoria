package com.ogos.apprandomizador.features.randomize.editor.domain

import com.ogos.apprandomizador.core.ai.domain.AiServicePolicy
import com.ogos.apprandomizador.core.ai.domain.AiSettingsRepository
import com.ogos.apprandomizador.core.ai.domain.ApiErrorMapper
import com.ogos.apprandomizador.core.ai.domain.LlmClient
import com.ogos.apprandomizador.core.ai.domain.completeWithLlmRetry
import com.ogos.apprandomizador.core.ai.domain.settingsSnapshot
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout

sealed interface ListAiResult {
    data class Success(val proposal: ListAiProposal) : ListAiResult
    data class Failure(val message: String) : ListAiResult
    data object Unavailable : ListAiResult
    data object Invalid : ListAiResult
}

interface ListProposalGenerator {
    suspend fun generate(
        description: String, topic: String, rows: List<EditorRow>, generateColors: Boolean,
        onRetry: (Int) -> Unit,
    ): ListAiResult
}

class ListAiService(
    private val client: LlmClient,
    private val settings: AiSettingsRepository,
) : ListProposalGenerator {
    override suspend fun generate(
        description: String, topic: String, rows: List<EditorRow>, generateColors: Boolean,
        onRetry: (Int) -> Unit,
    ): ListAiResult = try {
        withTimeout(AiServicePolicy.TOTAL_BUDGET_MILLIS) {
            val config = settings.settingsSnapshot() ?: return@withTimeout ListAiResult.Unavailable
            val key = settings.apiKey() ?: return@withTimeout ListAiResult.Unavailable
            val prompt = ListAiProposalCodec.prompt(description, topic, rows, generateColors)
            val raw = completeWithLlmRetry(client, config, key, prompt,
                AiServicePolicy.DEFAULT_RETRY_DELAYS_MILLIS, onRetry, maxTokens = 4096)
            val proposal = ListAiProposalCodec.parse(raw, generateColors)
            if (proposal == null) ListAiResult.Invalid else ListAiResult.Success(proposal)
        }
    } catch (_: TimeoutCancellationException) {
        ListAiResult.Failure(AiServicePolicy.TIMEOUT_MESSAGE)
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        ListAiResult.Failure(ApiErrorMapper.message(error))
    }
}
