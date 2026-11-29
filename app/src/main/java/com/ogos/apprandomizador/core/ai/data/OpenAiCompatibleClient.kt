package com.ogos.apprandomizador.core.ai.data

import android.util.Log
import com.ogos.apprandomizador.core.ai.domain.BaseUrlNormalizer
import com.ogos.apprandomizador.core.ai.domain.LlmClient
import com.ogos.apprandomizador.core.ai.domain.LlmHttpException
import com.ogos.apprandomizador.core.ai.domain.LlmResponseFormatException
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.InternalCoroutinesApi
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response

private const val TAG = "OpenAiClient"
private const val SYSTEM_INSTRUCTION = "Responda em português brasileiro. Seja cuidadosa e reflexiva."

@OptIn(ExperimentalCoroutinesApi::class, InternalCoroutinesApi::class)
class OpenAiCompatibleClient(
    private val http: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .callTimeout(65, TimeUnit.SECONDS)
        .followRedirects(false)
        .followSslRedirects(false)
        .build(),
    private val normalizeBaseUrl: (String) -> String = BaseUrlNormalizer::normalize,
    private val logWarning: (String) -> Unit = { message -> Log.w(TAG, message) }
) : LlmClient {
    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun listModels(baseUrl: String, apiKey: String): List<String> {
        val root = json.parseToJsonElement(request("GET", endpoint(baseUrl, "/models"), apiKey)).jsonObject
        throwIfErrorBody(root)
        return root["data"]?.jsonArray.orEmpty().mapNotNull { item ->
            runCatching { item.jsonObject["id"]?.jsonPrimitive?.contentOrNull }.getOrNull()
        }.distinct().sorted()
    }

    override suspend fun ping(baseUrl: String, apiKey: String, model: String) {
        chatCompletion(baseUrl, apiKey, model, "Responda apenas: OK", maxTokens = 32)
    }

    override suspend fun complete(baseUrl: String, apiKey: String, model: String, prompt: String): String =
        chatCompletion(baseUrl, apiKey, model, prompt, maxTokens = 1200)

    private suspend fun chatCompletion(
        baseUrl: String,
        apiKey: String,
        model: String,
        prompt: String,
        maxTokens: Int
    ): String {
        val responseText = try {
            sendChatRequest(baseUrl, apiKey, model, prompt, maxTokens, includeSystemRole = true)
        } catch (error: LlmHttpException) {
            if (!isUnsupportedSystemRole(error)) throw error
            logWarning("System role unsupported for model=$model; retrying without system role")
            sendChatRequest(baseUrl, apiKey, model, prompt, maxTokens, includeSystemRole = false)
        }
        val root = json.parseToJsonElement(responseText).jsonObject
        throwIfErrorBody(root)
        val firstChoice = root["choices"]?.jsonArray?.firstOrNull()?.jsonObject
        val content = firstChoice?.get("message")?.jsonObject?.get("content")?.jsonPrimitive?.contentOrNull
            ?.takeIf(String::isNotBlank)
        if (content == null) {
            val finishReason = firstChoice?.get("finish_reason")?.jsonPrimitive?.contentOrNull
            logWarning("Unexpected response format (model=$model, finish_reason=$finishReason): ${responseText.take(250)}")
            throw LlmResponseFormatException("Formato inesperado do provedor")
        }
        return content
    }

    private suspend fun sendChatRequest(
        baseUrl: String,
        apiKey: String,
        model: String,
        prompt: String,
        maxTokens: Int,
        includeSystemRole: Boolean
    ): String {
        val payload = buildJsonObject {
            put("model", model)
            put("temperature", 0.7)
            put("max_tokens", maxTokens)
            putJsonArray("messages") {
                if (includeSystemRole) {
                    addJsonObject { put("role", "system"); put("content", SYSTEM_INSTRUCTION) }
                    addJsonObject { put("role", "user"); put("content", prompt) }
                } else {
                    addJsonObject { put("role", "user"); put("content", "$SYSTEM_INSTRUCTION\n\n$prompt") }
                }
            }
        }.toString()
        return request("POST", endpoint(baseUrl, "/chat/completions"), apiKey, payload)
    }

    private fun throwIfErrorBody(root: JsonObject) {
        val errorObj = root["error"] as? JsonObject ?: return
        val code = errorObj["code"]?.jsonPrimitive?.intOrNull ?: 502
        val message = errorObj["message"]?.jsonPrimitive?.contentOrNull ?: "Erro do provedor"
        logWarning("Provider returned error object in 200 response (code=$code): ${message.take(250)}")
        throw LlmHttpException(code, message.take(300))
    }

    private fun isUnsupportedSystemRole(error: LlmHttpException): Boolean {
        if (error.statusCode != 400) return false
        val detail = error.message.orEmpty()
        return detail.contains("system", ignoreCase = true) ||
            detail.contains("developer", ignoreCase = true)
    }

    private suspend fun request(method: String, url: String, apiKey: String, body: String? = null): String {
        val requestBody = body?.toRequestBody("application/json; charset=utf-8".toMediaType())
        val request = Request.Builder().url(url).header("Authorization", "Bearer $apiKey")
            .header("Accept", "application/json").method(method, requestBody).build()
        val call = http.newCall(request)
        return suspendCancellableCoroutine { continuation ->
            continuation.invokeOnCancellation { call.cancel() }
            call.enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    logWarning("Network failure on $method ${request.url.encodedPath}: ${e.javaClass.simpleName}: ${e.message}")
                    continuation.tryResumeWithException(e)?.let(continuation::completeResume)
                }

                override fun onResponse(call: Call, response: Response) {
                    response.use {
                        val responseText = it.body.string()
                        if (!it.isSuccessful) {
                            logWarning("HTTP ${it.code} on $method ${it.request.url.encodedPath}: ${responseText.take(300)}")
                            continuation.tryResumeWithException(LlmHttpException(it.code, responseText.take(300)))?.let(continuation::completeResume)
                        } else {
                            continuation.tryResume(responseText)?.let(continuation::completeResume)
                        }
                    }
                }
            })
        }
    }

    private fun endpoint(base: String, path: String): String = normalizeBaseUrl(base) + path
}
