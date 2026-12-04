package com.ogos.apprandomizador.core.ui.navigation

import com.ogos.apprandomizador.core.surprise.domain.SurpriseDraw

internal val SurpriseDraw.segmentSweep: Float get() = 360f / modeIds.size

internal fun SurpriseDraw.segmentCenter(index: Int, rotation: Float): Float =
    -90f + index * segmentSweep + rotation

// Segment zero is centered at the fixed twelve-o'clock pointer.
internal val SurpriseDraw.finalRotation: Float
    get() = 4 * 360f + (360f - winnerIndex * segmentSweep) % 360f
