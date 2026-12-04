package com.ogos.apprandomizador.features.oracle.domain

import com.ogos.apprandomizador.core.model.RaffleItem

/**
 * Frase de reflexão para cada resposta do oráculo clássico. Aparece quando a IA está desligada
 * ou indisponível, para que a resposta sempre venha com um contexto breve.
 */
object DefaultOracleReflections {
    private val byName = mapOf(
        "SIM" to "A resposta é positiva. Siga com confiança.",
        "NÃO" to "A resposta é negativa. Considere outras rotas."
    )

    fun forAnswer(answer: RaffleItem): String =
        byName[answer.name] ?: "O oráculo escolheu: ${answer.name}. Reflita sobre o que isso significa para você."
}
