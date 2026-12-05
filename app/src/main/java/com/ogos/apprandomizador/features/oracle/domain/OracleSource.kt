package com.ogos.apprandomizador.features.oracle.domain

import com.ogos.apprandomizador.core.model.ItemList
import com.ogos.apprandomizador.core.model.RaffleItem

/** O que alimenta o sorteio: o oráculo clássico (topic nulo) ou uma roleta do usuário. */
data class OracleSource(val topic: String?, val items: List<RaffleItem>, val configuration: com.ogos.apprandomizador.core.model.ListConfiguration? = null) {
    companion object {
        val CLASSIC = OracleSource(topic = null, items = DefaultOracleAnswers.items)
    }
}

/** Itens em branco ou desativados nunca entram no sorteio; respeita quantidade via drawPool. */
fun ItemList.asOracleSource(): OracleSource =
    OracleSource(topic = topic, items = drawPool.filterNot(RaffleItem::isBlank), configuration = com.ogos.apprandomizador.core.model.ListConfiguration.from(this))
