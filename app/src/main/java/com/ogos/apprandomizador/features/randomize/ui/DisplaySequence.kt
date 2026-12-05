package com.ogos.apprandomizador.features.randomize.ui

import com.ogos.apprandomizador.core.entropy.EntropyStream
import com.ogos.apprandomizador.core.entropy.cryptoShuffled
import com.ogos.apprandomizador.core.entropy.uniformInt
import com.ogos.apprandomizador.core.model.RaffleItem

private const val MIN_SEQUENCE_SLOTS = 4

internal data class DisplaySlot(
    val itemIndex: Int,
    val item: RaffleItem,
)

/**
 * Builds the display sequence handed to the wheel.
 *
 * Every real item is always included so lists of any size can be browsed and
 * toggled; lists smaller than MIN_SEQUENCE_SLOTS are cycled up to avoid
 * degenerate cylinder math.
 *
 * The initial order is deterministic. Manual shuffling permutes these slots
 * without changing the source list or the draw pool.
 */
internal fun buildDisplaySequence(
    items: List<RaffleItem>
): List<DisplaySlot> {
    if (items.isEmpty()) return emptyList()

    val base = items.flatMapIndexed { index, item ->
        List(item.quantity.coerceAtLeast(1)) { DisplaySlot(index, item) }
    }
    if (base.size >= MIN_SEQUENCE_SLOTS) return base
    return buildList {
        while (size < MIN_SEQUENCE_SLOTS) {
            addAll(base)
        }
    }
}

/**
 * Ordem do pop-up de lista embaralhada: cada item aparece exatamente uma vez,
 * sem expansão por quantidade nem preenchimento mínimo de [buildDisplaySequence].
 * O índice original viaja no slot para a cor bater com a fatia do card.
 */
internal fun buildShuffledList(
    items: List<RaffleItem>,
    seed: ByteArray,
): List<DisplaySlot> {
    if (items.isEmpty()) return emptyList()
    val stream = EntropyStream(seed)
    return cryptoShuffled(items.mapIndexed { index, item -> DisplaySlot(index, item) }) { bound ->
        stream.uniformInt(bound)
    }
}

/** Permuta apenas os slots ativos, mantendo os índices da lista original. */
internal fun shuffleDisplayOrder(
    order: List<Int>,
    slots: List<DisplaySlot>,
    seed: ByteArray
): List<Int> {
    val stream = EntropyStream(seed)
    val active = cryptoShuffled(order.filter { slots[it].item.enabled }) { stream.uniformInt(it) }.iterator()
    return order.map { if (slots[it].item.enabled) active.next() else it }
}

internal fun calculateShuffleOffsets(previousSlotOrder: List<Int>, slotOrder: List<Int>): List<Int> {
    val previousPositions = previousSlotOrder.withIndex().associate { it.value to it.index }
    val size = slotOrder.size
    return slotOrder.mapIndexed { index, slot ->
        val offset = previousPositions.getValue(slot) - index
        when {
            offset > size / 2 -> offset - size
            offset < -size / 2 -> offset + size
            else -> offset
        }
    }
}
