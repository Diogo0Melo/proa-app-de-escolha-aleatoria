package com.ogos.apprandomizador.features.randomize.ui

import com.ogos.apprandomizador.core.entropy.cryptoShuffled
import com.ogos.apprandomizador.core.model.RaffleItem
import com.ogos.apprandomizador.features.randomize.ui.component.MAX_DISPLAY_SLOTS

private const val MIN_SEQUENCE_SLOTS = 4

internal data class DisplaySlot(
    val itemIndex: Int,
    val item: RaffleItem,
)

/**
 * Builds the per-spin display sequence handed to the wheel.
 *
 * - <= maxDisplaySlots items: every real item once; lists smaller than
 *   MIN_SEQUENCE_SLOTS are cycled up to avoid degenerate cylinder math.
 * - > maxDisplaySlots items: a subset of maxDisplaySlots unique indices that
 *   ALWAYS includes [target] (the winner picked by the ViewModel), so the spin
 *   can land on the exact winning item.
 *
 * Ordering comes from [randomBound] when supplied — a uniform integer generator
 * backed by the spin's cryptographic stream, so the card order is part of the
 * same chance as the winner. With no generator (idle state) it preserves the
 * list order deterministically.
 */
internal fun buildDisplaySequence(
    items: List<RaffleItem>,
    target: RaffleItem?,
    maxDisplaySlots: Int = MAX_DISPLAY_SLOTS,
    randomBound: ((Int) -> Int)? = null
): List<DisplaySlot> {
    if (items.isEmpty()) return emptyList()

    if (items.size <= maxDisplaySlots) {
        val orderedIndices = orderOf(items.indices.toList(), randomBound)
        val base = orderedIndices.map { DisplaySlot(it, items[it]) }
        if (base.size >= MIN_SEQUENCE_SLOTS) return base
        return buildList {
            while (size < MIN_SEQUENCE_SLOTS) {
                addAll(base)
            }
        }
    }

    if (target == null) {
        return orderOf(items.indices.toList(), randomBound)
            .take(maxDisplaySlots)
            .map { DisplaySlot(it, items[it]) }
    }

    val targetIndex = items.indexOf(target)
    if (targetIndex < 0) {
        return orderOf(items.indices.toList(), randomBound)
            .take(maxDisplaySlots)
            .map { DisplaySlot(it, items[it]) }
    }

    val otherIndices = orderOf(
        items.indices.filter { it != targetIndex },
        randomBound
    ).take(maxDisplaySlots - 1)

    return orderOf(listOf(targetIndex) + otherIndices, randomBound)
        .map { DisplaySlot(it, items[it]) }
}

private fun <T> orderOf(source: List<T>, randomBound: ((Int) -> Int)?): List<T> =
    if (randomBound != null) cryptoShuffled(source, randomBound) else source
