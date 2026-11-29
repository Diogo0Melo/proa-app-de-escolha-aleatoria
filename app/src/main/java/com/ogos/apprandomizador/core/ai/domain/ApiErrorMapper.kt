package com.ogos.apprandomizador.core.ai.domain

import java.io.IOException
import java.net.SocketTimeoutException
import javax.net.ssl.SSLException

object ApiErrorMapper {
    fun message(error: Throwable): String {
        if (error is LlmHttpException) return httpMessage(error.statusCode)
        val detail = error.message.orEmpty()
        return when {
            error is SSLException -> "Falha de segurança na conexão (certificado)."
            error is SocketTimeoutException -> "A conexão com o provedor expirou. Tente novamente."
            detail.contains("401") || detail.contains("403") -> "A chave foi recusada pelo provedor."
            detail.contains("429") -> "Limite do provedor atingido. Tente mais tarde."
            detail.contains("404") -> "Endereço ou modelo não encontrado. Confira a URL e o model ID."
            detail.contains("HTTPS") -> "Só endereços HTTPS são aceitos."
            detail.contains("chave", ignoreCase = true) -> "Informe a chave da API."
            detail.contains("model ID", ignoreCase = true) -> "Informe o model ID para testar este provedor."
            detail.startsWith("HTTP") -> "O provedor respondeu num formato inesperado."
            error is LlmResponseFormatException -> "O provedor respondeu num formato inesperado."
            error is IOException -> "Sem conexão com o provedor."
            else -> "O provedor respondeu num formato inesperado."
        }
    }

    private fun httpMessage(statusCode: Int): String = when (statusCode) {
        401, 403 -> "A chave foi recusada pelo provedor."
        402 -> "Saldo ou créditos insuficientes no provedor."
        404 -> "Endereço ou modelo não encontrado. Confira a URL e o model ID."
        408, 504 -> "O provedor demorou para responder. Tente novamente."
        429 -> "Limite do provedor atingido. Tente mais tarde."
        400, 422 -> "Requisição recusada pelo provedor (HTTP $statusCode). Confira o modelo configurado."
        in 500..599 -> "O provedor está temporariamente indisponível (HTTP $statusCode)."
        else -> "Erro do provedor (HTTP $statusCode)."
    }
}
