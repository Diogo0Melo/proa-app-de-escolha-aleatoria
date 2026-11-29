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
 * Ordering comes from [randomBound] when supplied — a uniform integer generator
 * backed by the spin's cryptographic stream, so the card order is part of the
 * same chance as the winner. With no generator (idle state) it preserves the
 * list order deterministically.
 */
internal fun buildDisplaySequence(
    items: List<RaffleItem>,
    randomBound: ((Int) -> Int)? = null
): List<DisplaySlot> {
    if (items.isEmpty()) return emptyList()

    val expandedSlots = items.flatMapIndexed { index, item ->
        List(item.quantity.coerceAtLeast(1)) { DisplaySlot(index, item) }
    }
    val base = if (randomBound != null) {
        cryptoShuffled(expandedSlots, randomBound)
    } else {
        expandedSlots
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
