package com.ogos.apprandomizador.features.randomize.domain

import kotlin.math.max
import kotlin.math.roundToInt

private const val TRAVEL_MIN_SLOTS = 18
private const val TRAVEL_MAX_SLOTS = 28

private const val SPIN_DURATION_MIN_MS = 2500
private const val SPIN_DURATION_MAX_MS = 3500

private const val HESITATION_AMPLITUDE_MIN = 0.22f
private const val HESITATION_AMPLITUDE_MAX = 0.40f
private const val HESITATION_CYCLES_MIN = 3.5f
private const val HESITATION_CYCLES_MAX = 6f

// Probabilidade do excesso: ~45% dos giros param exatamente no ponto, ~33%
// passam 1 carta, ~22% passam 2. Sorteado do fluxo, nunca de padrão fixo.
private const val OVERSHOOT_NONE_THRESHOLD = 0.45f
private const val OVERSHOOT_ONE_THRESHOLD = 0.78f

internal data class SpinPlan(
    val start: Float,
    val winner: Float,
    val hesitationAmplitude: Float,
    val hesitationCycles: Float,
    val overshootSlots: Float
)

/**
 * Converte as unidades sorteadas em `[0,1)` do roteiro concreto deste giro.
 * Puro: recebe posição, tamanho da roda e as unidades criptográficas; devolve o
 * plano com o pouso já corrigido modularmente no slot do vencedor.
 */
internal fun buildSpinPlan(
    cosmetics: SpinCosmetics,
    startPosition: Float,
    winnerIndex: Int,
    totalSlots: Int
): SpinPlan {
    val slots = max(1, totalSlots)
    val currentInt = startPosition.roundToInt()

    // Percurso uniforme em cartas (TRAVEL_MIN_SLOTS..TRAVEL_MAX_SLOTS),
    // independente do tamanho da lista, para manter velocidade e ritmo
    // consistentes entre roletas pequenas e grandes.
    val travel = (TRAVEL_MIN_SLOTS + cosmetics.travelUnit * (TRAVEL_MAX_SLOTS - TRAVEL_MIN_SLOTS))
        .roundToInt()
        .coerceIn(TRAVEL_MIN_SLOTS, TRAVEL_MAX_SLOTS)

    val rawTarget = currentInt + travel
    val remainder = ((rawTarget % slots) + slots) % slots
    val delta = ((winnerIndex - remainder) % slots + slots) % slots
    val forward = rawTarget + delta
    val backward = forward - slots
    val minTarget = currentInt + TRAVEL_MIN_SLOTS
    val winner = if (backward >= minTarget && (forward - rawTarget) > (rawTarget - backward)) {
        backward.toFloat()
    } else {
        forward.toFloat()
    }

    val overshoot = when {
        cosmetics.overshootUnit < OVERSHOOT_NONE_THRESHOLD -> 0f
        cosmetics.overshootUnit < OVERSHOOT_ONE_THRESHOLD -> 1f
        else -> 2f
    }

    return SpinPlan(
        start = startPosition,
        winner = winner,
        hesitationAmplitude = HESITATION_AMPLITUDE_MIN +
            cosmetics.hesitationAmplitudeUnit * (HESITATION_AMPLITUDE_MAX - HESITATION_AMPLITUDE_MIN),
        hesitationCycles = HESITATION_CYCLES_MIN +
            cosmetics.hesitationCyclesUnit * (HESITATION_CYCLES_MAX - HESITATION_CYCLES_MIN),
        overshootSlots = overshoot
    )
}

internal fun spinDurationMillis(cosmetics: SpinCosmetics): Int =
    (SPIN_DURATION_MIN_MS + cosmetics.durationUnit *
        (SPIN_DURATION_MAX_MS - SPIN_DURATION_MIN_MS)).roundToInt()
