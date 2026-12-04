package com.ogos.apprandomizador.features.oracle.domain

import com.ogos.apprandomizador.core.model.RaffleItem

/**
 * As duas respostas do Sim ou Não clássico. Ficam fora do banco de propósito: uma roleta do
 * usuário pode ser editada ou apagada, mas o oráculo clássico não.
 */
object DefaultOracleAnswers {
    val items: List<RaffleItem> = listOf(
        RaffleItem("SIM", 0xFF009600L),
        RaffleItem("NÃO", 0xFF960000L),
    )
}
