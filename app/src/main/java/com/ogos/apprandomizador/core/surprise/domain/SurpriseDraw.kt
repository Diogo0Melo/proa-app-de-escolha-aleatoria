package com.ogos.apprandomizador.core.surprise.domain

import com.ogos.apprandomizador.core.entropy.EntropySource
import com.ogos.apprandomizador.core.entropy.EntropyStream
import com.ogos.apprandomizador.core.entropy.pickWinnerIndex

internal data class SurpriseDraw(val modeIds: List<String>, val winnerIndex: Int) {
    val winnerId: String get() = modeIds[winnerIndex]
}

internal fun drawSurpriseMode(
    modeIds: List<String>,
    currentId: String?,
    entropy: EntropySource
): SurpriseDraw? {
    if (modeIds.isEmpty()) return null
    val candidates = modeIds.filterNot { it == currentId }.ifEmpty { modeIds.toList() }
    val index = if (candidates.size == 1) 0 else pickWinnerIndex(
        EntropyStream(entropy.nextSeed()), candidates.size, entropy::fallbackNextInt
    )
    return SurpriseDraw(candidates, index)
}
