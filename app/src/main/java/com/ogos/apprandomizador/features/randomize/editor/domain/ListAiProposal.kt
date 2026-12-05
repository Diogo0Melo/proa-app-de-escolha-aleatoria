package com.ogos.apprandomizador.features.randomize.editor.domain

import com.ogos.apprandomizador.core.color.AutomaticItemColors
import com.ogos.apprandomizador.core.color.ItemColorStrategy

data class ProposedItem(val name: String, val quantity: Int, val color: Long?, val key: Long? = null)
data class ListAiProposal(val topic: String, val items: List<ProposedItem>)
data class ListAiPreview(val topic: String, val rows: List<EditorRow>, val fallbackColors: Int)

/** Resolve as cores da proposta e valida com as mesmas regras do editor manual. */
fun ListAiProposal.resolve(
    existing: List<EditorRow>,
    generateColors: Boolean,
    strategy: ItemColorStrategy,
    colors: AutomaticItemColors,
): ListAiPreview? {
    val existingByKey = existing.filterNot { it.isEmpty }.associateBy { it.key }
    val seenKeys = mutableSetOf<Long>()
    val matches = items.map { item ->
        val key = item.key ?: return@map null
        if (!seenKeys.add(key)) return null
        existingByKey[key] ?: return null
    }
    val preferredColors = items.mapIndexed { index, item ->
        if (generateColors) item.color else matches[index]?.color
    }
    val rows = mutableListOf<EditorRow>()
    for ((index, item) in items.withIndex()) {
        if (item.name.isBlank()) return null
        val color = preferredColors[index] ?: colors.nextColor(
            strategy, rows.map { it.color }, preferredColors.drop(index + 1).filterNotNull(),
        )
        rows += EditorRow(
            key = item.key ?: -(index.toLong() + 1), name = item.name, quantity = item.quantity, color = color,
            enabled = matches[index]?.enabled ?: true,
            itemId = matches[index]?.itemId.orEmpty(),
        )
    }
    if (!ListValidator.validate(topic, rows).isValid) return null
    return ListAiPreview(topic, rows, if (generateColors) items.count { it.color == null } else 0)
}
