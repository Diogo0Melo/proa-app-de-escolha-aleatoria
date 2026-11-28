package com.ogos.apprandomizador.features.randomize.ui.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.ogos.apprandomizador.R
import com.ogos.apprandomizador.core.model.RaffleItem
import com.ogos.apprandomizador.core.ui.format.ColorUtils
import com.ogos.apprandomizador.core.ui.theme.LocalRouletteBackground
import com.ogos.apprandomizador.core.ui.voice.TickPlayer
import com.ogos.apprandomizador.features.randomize.domain.SpinCosmetics
import com.ogos.apprandomizador.features.randomize.domain.SpinTarget
import com.ogos.apprandomizador.features.randomize.ui.DisplaySlot
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

internal const val MAX_DISPLAY_SLOTS = 24

// Física do giro: ver SpinMotion.kt. O roteiro (percurso, excesso, vacilo,
// duração) é sorteado por rodada a partir do mesmo fluxo criptográfico do
// vencedor; a curva é amostrada quadro a quadro dentro da coroutine do driver.

// Fracão do percurso reservada ao cruzeiro em listas curtas: listas pequenas
// giram menos cartas absolutas, então o percurso é escalado pelo tamanho.
private const val TRAVEL_SIZE_REFERENCE = MAX_DISPLAY_SLOTS.toFloat()
private const val TRAVEL_SIZE_FLOOR = 0.4f

// Probabilidade do excesso: ~45% dos giros param exatamente no ponto, ~33%
// passam 1 carta, ~22% passam 2. Sorteado do fluxo, nunca de padrão fixo.
private const val OVERSHOOT_NONE_THRESHOLD = 0.45f
private const val OVERSHOOT_ONE_THRESHOLD = 0.78f

// Roleta por JANELA DE POSIÇÃO: position é contínua em unidades de item
// (0f = item 0 centralizado). A janela visível cobre
// abs(distância) <= 4.5 (<=10 cartões); o render usa um CONJUNTO FIXO de
// shells (SHELL_COUNT) ancorado em floor(pos - 4.5), publicado discretamente
// via snapshotFlow — composição estática durante o giro.
private const val VISIBLE_WINDOW_HALF = 4.5f

// Shells fixas: cobre a janela de ±4.5 (pior caso 10 visíveis) + margem.
// Shell `off` ancora no slot absoluto floor(pos-4.5)+off; a shell central
// (off = CENTER_SHELL_OFFSET) coincide com roundToInt(pos) — mesma
// quantização do tick — então conteúdo/zIndex destacam apenas em cruzamentos.
private const val SHELL_COUNT = 12
private const val CENTER_SHELL_OFFSET = 5

// Pitch vertical = slotHeight * PITCH_MULTIPLIER
private const val PITCH_MULTIPLIER = 0.92f

// Escala suavizada: 1.00 → 0.95 → 0.90; além de 2 mantém 0.88.
private val SCALE_KEYS = floatArrayOf(0f, 1f, 2f)
private val SCALE_VALUES = floatArrayOf(1f, 0.95f, 0.90f)
private const val SCALE_BEYOND_WINDOW = 0.88f

// Escuridão: agora usada como ALPHA de um overlay preto (crossfade) em vez de
// mistura de cor por frame; matematicamente idêntica em repouso para cores
// opacas (cor*(1-t) + preto*t).
// 0→0.00, 1→0.40, 2→0.70, 3→0.85, 4→0.92; além de 4 segura em 0.97
private val DARKNESS_KEYS = floatArrayOf(0f, 1f, 2f, 3f, 4f)
private val DARKNESS_VALUES = floatArrayOf(0f, 0.40f, 0.70f, 0.85f, 0.92f)
private const val DARKNESS_BEYOND_WINDOW = 0.97f

private val CardShape = RoundedCornerShape(20.dp)
private val ITEM_VERTICAL_GAP = 12.dp

// Margem lateral dos cartões dentro da roleta
private val ITEM_HORIZONTAL_PADDING = 20.dp

// Métrica do cartão: base 104dp, limitado pelo container e clampado em [96, 110]
private val CARD_HEIGHT_BASE = 104.dp
private val CARD_HEIGHT_MIN = 96.dp
private val CARD_HEIGHT_MAX = 110.dp

// Micro-assentamento do vencedor: respiração amortecida em escala + balanço
// vertical, ambos dirigidos por SpinMotion.settleScale/settleBob. A duração é
// derivada do amortecimento (envelope abaixo do limiar).
private val SETTLE_DURATION_MS =
    ((settleDurationSeconds(SETTLE_SCALE_AMPLITUDE)) * 1000f).roundToInt().coerceAtLeast(1)
private val SETTLE_DURATION_SECONDS = SETTLE_DURATION_MS / 1000f

// Realce do cartão central: glow esmeralda sob a borda.
private val CENTER_SHADOW_ELEVATION = 18.dp
private val WINNER_EMERALD = Color(0xFF34D399)

// Cores da sombra hoistadas — nunca alocar por recomposição/frame.
private val CENTER_SHADOW_AMBIENT = WINNER_EMERALD.copy(alpha = 0.38f)
private val CENTER_SHADOW_SPOT = WINNER_EMERALD.copy(alpha = 0.28f)

private const val FLING_HORIZON_S = 0.16f
private const val SNAP_MS = 260
private const val DISABLED_OVERLAY_ALPHA = 0.58f
private const val DISABLED_TEXT_ALPHA = 0.6f

// Interpolação linear entre chaves; abaixo da 1ª chave usa o 1º valor,
// acima da última usa o último.
private fun ramp(keys: FloatArray, values: FloatArray, x: Float): Float {
    if (x <= keys.first()) return values.first()
    if (x >= keys.last()) return values.last()
    var i = 1
    while (x > keys[i]) i++
    val t = (x - keys[i - 1]) / (keys[i] - keys[i - 1])
    return values[i - 1] + (values[i] - values[i - 1]) * t
}

// Como ramp(), mas acima da última chave segura em `beyond` (não no último valor)
private fun rampBeyond(keys: FloatArray, values: FloatArray, beyond: Float, x: Float): Float =
    if (x > keys.last()) beyond else ramp(keys, values, x)

// Dados visuais ESTÁTICOS por item do sequência: brush de repouso + classe de
// texto. Computados uma vez por mudança de sequência (nunca por frame).
private class ShellVisuals(val brush: Brush, val lightBase: Boolean)

/**
 * Estado vivo do giro para o relógio de som. Guarda apenas escalares (roteiro,
 * instante inicial, duração) — nada de snapshots por frame. O pitch é calculado
 * sob demanda no cruzamento de slot (~uma dezena de vezes por giro), lendo o
 * relógio passado por argumento, nunca o Animatable.
 */
private class SpinRuntime {
    private var plan: SpinMotionPlan? = null
    private var startNanos: Long = -1L
    private var durationNanos: Long = 1L

    fun begin(motionPlan: SpinMotionPlan, motionDurationNanos: Long) {
        plan = motionPlan
        durationNanos = motionDurationNanos.coerceAtLeast(1L)
        startNanos = -1L
    }

    fun markStart(frameNanos: Long) {
        startNanos = frameNanos
    }

    fun end() {
        plan = null
        startNanos = -1L
    }

    /** Pitch atual do tick: 1.2 no cruzeiro, 0.8 no fim da dúvida. 1f em repouso. */
    fun currentPitch(nowNanos: Long): Float {
        val active = plan ?: return 1f
        if (startNanos < 0L) return 1f
        val elapsed = nowNanos - startNanos
        if (elapsed <= 0L) return TickPlayer.MAX_PITCH
        val t = if (elapsed >= durationNanos) 1f
        else elapsed.toFloat() / durationNanos.toFloat()
        return tickPitchForSpeed(normalizedAdvanceSpeed(active, t))
    }

    /** Suprime o tick nos últimos 80 ms do giro para não encavalar com o som de pouso. */
    fun isNearLanding(nowNanos: Long): Boolean {
        if (plan == null || startNanos < 0L) return false
        val elapsed = nowNanos - startNanos
        return elapsed >= durationNanos - 80_000_000L
    }
}

/**
 * Converte as unidades sorteadas em `[0,1)` do roteiro concreto deste giro.
 * Puro: recebe posição, tamanho da roda e as unidades criptográficas; devolve o
 * plano com o pouso já corrigido modularmente no slot do vencedor.
 */
private fun buildSpinPlan(
    cosmetics: SpinCosmetics,
    startPosition: Float,
    winnerIndex: Int,
    totalSlots: Int
): SpinMotionPlan {
    val slots = max(1, totalSlots)
    val currentInt = startPosition.roundToInt()

    // Percurso assimétrico 10..28 cartas, escalado pelo tamanho da roda: listas
    // curtas giram menos cartas absolutas (mas ainda várias voltas), listas
    // cheias têm o alcance completo. Nunca o mesmo número duas vezes seguidas,
    // porque a unidade vem do fluxo criptográfico da rodada.
    val sizeScale = (slots / TRAVEL_SIZE_REFERENCE).coerceIn(TRAVEL_SIZE_FLOOR, 1f)
    val travelCeiling = TRAVEL_MIN_SLOTS +
        (TRAVEL_MAX_SLOTS - TRAVEL_MIN_SLOTS) * sizeScale
    val travel = (TRAVEL_MIN_SLOTS + cosmetics.travelUnit * (travelCeiling - TRAVEL_MIN_SLOTS))
        .roundToInt()
        .coerceIn(TRAVEL_MIN_SLOTS, TRAVEL_MAX_SLOTS)

    // Correção modular idêntica à da onda 1: o resultado é fixo, a roda é teatro.
    val rawTarget = currentInt + travel
    val remainder = ((rawTarget % slots) + slots) % slots
    val delta = ((winnerIndex - remainder) % slots + slots) % slots
    val winner = (rawTarget + delta).toFloat()

    // Excesso probabilístico: ~45% param no ponto, ~33% passam 1 carta, ~22% 2.
    val overshoot = when {
        cosmetics.overshootUnit < OVERSHOOT_NONE_THRESHOLD -> 0f
        cosmetics.overshootUnit < OVERSHOOT_ONE_THRESHOLD -> 1f
        else -> 2f
    }

    return SpinMotionPlan(
        start = startPosition,
        winner = winner,
        hesitationAmplitude = HESITATION_AMPLITUDE_MIN +
            cosmetics.hesitationAmplitudeUnit * (HESITATION_AMPLITUDE_MAX - HESITATION_AMPLITUDE_MIN),
        hesitationCycles = HESITATION_CYCLES_MIN +
            cosmetics.hesitationCyclesUnit * (HESITATION_CYCLES_MAX - HESITATION_CYCLES_MIN),
        overshootSlots = overshoot
    )
}

/** Duração deste giro, 2,5–3,5 s, sorteada do mesmo fluxo. */
private fun spinDurationMillis(cosmetics: SpinCosmetics): Int =
    (SPIN_DURATION_MIN_MS + cosmetics.durationUnit *
        (SPIN_DURATION_MAX_MS - SPIN_DURATION_MIN_MS)).roundToInt()

@Composable
internal fun RouletteWheel(
    items: List<DisplaySlot>,
    spinTarget: SpinTarget?,
    centerHighlighted: Boolean,
    canDrag: Boolean,
    onSpinFinished: () -> Unit,
    onSlotCrossed: ((pitch: Float) -> Unit)? = null,
    onLanded: (() -> Unit)? = null,
    onCenterChanged: ((slotIndex: Int) -> Unit)? = null,
    onDraggingChanged: ((Boolean) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val totalItems = items.size
    val scope = rememberCoroutineScope()

    // Posição contínua em unidades de item: position = 0f centraliza o item 0.
    // O giro anima position; TODOS os transforms por frame leem position apenas
    // dentro de graphicsLayer (draw phase) — composição não toca no Animatable.
    val position = remember { Animatable(0f) }

    // Relogio vivo do giro para o pitch do tick. Escalares apenas; escrito pela
    // coroutine do driver, lido nos cruzamentos de slot - nunca pela composicao.
    val spinRuntime = remember { SpinRuntime() }

    val currentOnSlotCrossed by rememberUpdatedState(onSlotCrossed)
    val currentOnLanded by rememberUpdatedState(onLanded)
    val currentOnCenterChanged by rememberUpdatedState(onCenterChanged)
    val currentOnDraggingChanged by rememberUpdatedState(onDraggingChanged)
    val currentCanDrag by rememberUpdatedState(canDrag)

    var isInteracting by remember { mutableStateOf(false) }
    var gestureToken by remember { mutableIntStateOf(0) }
    var snapJob by remember { mutableStateOf<Job?>(null) }
    val dragChannel = remember { Channel<Float>(Channel.UNLIMITED) }

    // Âncora discreta das shells: floor(pos - 4.5). Muda só em cruzamentos de
    // slot (~uma vez por unidade de position), nunca por frame.
    var firstSlot by remember { mutableIntStateOf(floor(-VISIBLE_WINDOW_HALF).toInt()) }
    LaunchedEffect(totalItems) {
        if (totalItems == 0) return@LaunchedEffect
        snapshotFlow { position.value }
            .map { pos -> floor(pos - VISIBLE_WINDOW_HALF).toInt() }
            .distinctUntilChanged()
            .collect { firstSlot = it }
    }

    LaunchedEffect(totalItems) {
        if (totalItems == 0) return@LaunchedEffect
        snapshotFlow { position.value.roundToInt() }
            .map { ((it % totalItems) + totalItems) % totalItems }
            .distinctUntilChanged()
            .collect { currentOnCenterChanged?.invoke(it) }
    }

    LaunchedEffect(totalItems) {
        for (firstDelta in dragChannel) {
            var sumDelta = firstDelta
            while (true) {
                sumDelta += dragChannel.tryReceive().getOrNull() ?: break
            }
            position.snapTo(position.value + sumDelta)
        }
    }

    LaunchedEffect(isInteracting, spinTarget, totalItems) {
        if (!isInteracting && spinTarget == null && totalItems > 0) {
            val currentPos = position.value
            if (abs(currentPos) > 10f * totalItems) {
                val normalized = currentPos - floor(currentPos / totalItems) * totalItems
                position.snapTo(normalized)
            }
        }
    }

    // Tick sonoro: fronteira inteira (roundToInt), exatamente como antes —
    // só chama o callback, sem estado lido em composição. O pitch acompanha a
    // velocidade real do giro naquele instante: agudo e apressado no cruzeiro,
    // fino e hesitante na aproximação. Leitura de relógio dentro da coroutine,
    // nunca da composição.
    LaunchedEffect(totalItems) {
        if (totalItems == 0) return@LaunchedEffect
        snapshotFlow { position.value }
            .map { pos -> ((pos.roundToInt()) % totalItems + totalItems) % totalItems }
            .distinctUntilChanged()
            .collect {
                val nowNanos = System.nanoTime()
                if (!spinRuntime.isNearLanding(nowNanos)) {
                    val pitch = spinRuntime.currentPitch(nowNanos)
                    currentOnSlotCrossed?.invoke(pitch)
                }
            }
    }

    // Sinal de pouso: true somente após animateTo completar (assentamento usa isso)
    var justLanded by remember { mutableStateOf(false) }

    // Driver do giro: roteiro sorteado por rodada (percurso escalado pelo
    // tamanho da lista, excesso probabilístico, vacilo, duração 2,5–3,5 s) a
    // partir do MESMO fluxo criptográfico do vencedor, mais a correção modular
    // de sempre para pousar exatamente no slot do vencedor.
    //
    // A curva é amostrada quadro a quadro dentro desta coroutine: cada frame faz
    // um snapTo do valor contínuo. Isso mantém o contrato da onda 1 — a
    // composição nunca lê `position`, só os graphicsLayer leem (draw phase) — e
    // nenhuma estrutura é alocada por frame: o roteiro nasce aqui, uma vez.
    LaunchedEffect(spinTarget?.requestId, totalItems) {
        val target = spinTarget ?: return@LaunchedEffect
        if (totalItems == 0) {
            onSpinFinished(); return@LaunchedEffect
        }
        val winnerIndex = items.indexOfFirst { it.item == target.targetItem }
        if (winnerIndex < 0) {
            onSpinFinished(); return@LaunchedEffect
        }
        justLanded = false  // reset no início do giro
        val plan = buildSpinPlan(
            cosmetics = target.cosmetics,
            startPosition = position.value,
            winnerIndex = winnerIndex,
            totalSlots = totalItems
        )
        val durationNanos = spinDurationMillis(target.cosmetics) * 1_000_000L
        spinRuntime.begin(plan, durationNanos)
        // Estado do laço vivo uma única vez por giro: nada é alocado por frame.
        var firstFrameNanos = -1L
        var frameValue = plan.start
        var settled = false
        try {
            while (!settled) {
                withFrameNanos { frameNanos ->
                    if (firstFrameNanos < 0L) {
                        firstFrameNanos = frameNanos
                        spinRuntime.markStart(frameNanos)
                    }
                    val elapsed = frameNanos - firstFrameNanos
                    val t = if (elapsed >= durationNanos) 1f
                    else elapsed.toFloat() / durationNanos.toFloat()
                    frameValue = evaluatePose(plan, t)
                    if (t >= 1f) settled = true
                }
                // snapTo fora do callback (que não é suspend), mas ainda dentro do
                // mesmo frame: a coroutine retoma dentro de doFrame, antes do draw.
                // O valor por frame vem da curva sorteada, não de uma AnimationSpec.
                position.snapTo(frameValue)
            }
        } finally {
            spinRuntime.end()
        }
        justLanded = true  // pouso completo — assentamento pode disparar
        currentOnLanded?.invoke()
        onSpinFinished()
    }

    BoxWithConstraints(modifier.background(LocalRouletteBackground.current)) {
        if (totalItems > 0) {
            val containerHeightPx = constraints.maxHeight.toFloat()
            // Altura do cartão: base 104dp, teto responsivo (11% do container),
            // clamp final em [96dp, 110dp]
            val cardHeightPx = with(density) {
                min(CARD_HEIGHT_BASE.toPx(), containerHeightPx * 0.11f)
                    .coerceIn(CARD_HEIGHT_MIN.toPx(), CARD_HEIGHT_MAX.toPx())
            }
            val gapPx = with(density) { ITEM_VERTICAL_GAP.toPx() }
            // slotHeight = altura do cartão + gap → pitch uniforme do carrossel
            val slotHeightPx = cardHeightPx + gapPx
            val pitchPx = slotHeightPx * PITCH_MULTIPLIER
            // O render usa uma pilha plana com pitch uniforme.
            // Conversão dp uma única vez por mudança de métricas (não por frame)
            val cardHeightDp = with(density) { cardHeightPx.toDp() }

            // Visuais estáticos: gradiente e classe de contraste por item da
            // sequência, calculados só quando a sequência muda.
            val visualsByIndex = remember(items) {
                items.mapIndexed { index, slot ->
                    val gradient = ColorUtils.curatedGradientFor(slot.item, index)
                    ShellVisuals(
                        brush = Brush.verticalGradient(colors = gradient.map { Color(it) }),
                        lightBase = ColorUtils.isLightBase(gradient[1])
                    )
                }
            }

            val currentPitchPx by rememberUpdatedState(pitchPx)

            // CONJUNTO FIXO de SHELL_COUNT shells compostas uma vez por âncora
            // discretizada (cruzamento de slot), nunca por frame. Cada shell lê
            // position apenas dentro de graphicsLayer.
            val anchor = firstSlot
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(totalItems) {
                        val velocityTracker = VelocityTracker()
                        var dragAccepted = false
                        detectVerticalDragGestures(
                            onDragStart = {
                                dragAccepted = currentCanDrag
                                if (!dragAccepted) return@detectVerticalDragGestures
                                gestureToken++
                                snapJob?.cancel()
                                justLanded = false
                                velocityTracker.resetTracking()
                                isInteracting = true
                                currentOnDraggingChanged?.invoke(true)
                            },
                            onVerticalDrag = { change, dragAmount ->
                                if (!dragAccepted) return@detectVerticalDragGestures
                                change.consume()
                                velocityTracker.addPosition(change.uptimeMillis, change.position)
                                dragChannel.trySend(-dragAmount / currentPitchPx)
                            },
                            onDragEnd = {
                                if (!dragAccepted) return@detectVerticalDragGestures
                                dragAccepted = false
                                val token = gestureToken
                                val velocity = velocityTracker.calculateVelocity().y
                                snapJob = scope.launch {
                                    try {
                                        val projected = position.value - (velocity / currentPitchPx) * FLING_HORIZON_S
                                        val target = projected.roundToInt().toFloat()
                                        position.animateTo(
                                            targetValue = target,
                                            animationSpec = tween(durationMillis = SNAP_MS, easing = LinearOutSlowInEasing)
                                        )
                                    } finally {
                                        if (token == gestureToken) {
                                            isInteracting = false
                                            currentOnDraggingChanged?.invoke(false)
                                        }
                                    }
                                }
                            },
                            onDragCancel = {
                                if (!dragAccepted) return@detectVerticalDragGestures
                                dragAccepted = false
                                val token = gestureToken
                                snapJob = scope.launch {
                                    try {
                                        position.animateTo(
                                            targetValue = position.value.roundToInt().toFloat(),
                                            animationSpec = tween(durationMillis = SNAP_MS, easing = LinearOutSlowInEasing)
                                        )
                                    } finally {
                                        if (token == gestureToken) {
                                            isInteracting = false
                                            currentOnDraggingChanged?.invoke(false)
                                        }
                                    }
                                }
                            }
                        )
                    }
            ) {
                for (off in 0 until SHELL_COUNT) {
                    val absSlot = anchor + off
                    val itemIndex = ((absSlot % totalItems) + totalItems) % totalItems
                    // key = offset da shell (identidade fixa): o mesmo cartão
                    // desliza de shell em shell sem churn de composição.
                    key(off) {
                        RouletteShell(
                            absoluteSlot = absSlot,
                            zIndexDepth = abs(off - CENTER_SHELL_OFFSET).toFloat(),
                            position = position,
                            pitchPx = pitchPx,
                            cardHeightDp = cardHeightDp,
                            visuals = visualsByIndex[itemIndex],
                            item = items[itemIndex].item,
                            isCenterShell = off == CENTER_SHELL_OFFSET,
                            centerHighlighted = centerHighlighted,
                            justLanded = justLanded,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RouletteShell(
    absoluteSlot: Int,
    zIndexDepth: Float,
    position: Animatable<Float, AnimationVector1D>,
    pitchPx: Float,
    cardHeightDp: Dp,
    visuals: ShellVisuals,
    item: RaffleItem,
    isCenterShell: Boolean,
    centerHighlighted: Boolean,
    justLanded: Boolean,
    modifier: Modifier = Modifier
) {
    // Destaque do centro: derivado da shell discreta (off == CENTER_SHELL_OFFSET),
    // que coincide com roundToInt(position) — muda só em cruzamentos.
    val highlighted = isCenterShell && centerHighlighted
    // Contraste estático por item, derivado do stop central do gradiente.
    // O resultado curado tem luminância baixa e, portanto, recebe texto branco;
    // paletas claras personalizadas continuam recebendo texto preto.
    val textColor = (if (visuals.lightBase) Color.Black else Color.White)
        .let { if (item.enabled) it else it.copy(alpha = DISABLED_TEXT_ALPHA) }
    val disabledStateDescription = stringResource(R.string.roulette_item_disabled)

    // Micro-assentamento do vencedor: dispara SOMENTE ao pousar (justLanded), não
    // durante o giro. O Animatable é um relógio 0→1; a onda amortecida de escala e
    // o balanço vertical são derivados dele dentro de graphicsLayer (draw phase),
    // então a composição continua estática.
    //
    // A amplitude é zerada fora da shell central: as outras shells nunca rodam o
    // relógio e ficariam presas no pico da onda. O relógio nasce em 1 (onda já
    // extinta) para o repouso ser neutro — idêntico ao visual de repouso da onda 1.
    val settle = remember { Animatable(1f) }
    val pulse = remember { Animatable(1f) }
    LaunchedEffect(justLanded, highlighted) {
        if (justLanded && highlighted) {
            while (true) {
                pulse.animateTo(1.02f, tween(durationMillis = 1_000))
                pulse.animateTo(1f, tween(durationMillis = 1_000))
            }
        } else {
            pulse.snapTo(1f)
        }
    }
    val settleScaleAmp = if (isCenterShell) SETTLE_SCALE_AMPLITUDE else 0f
    val settleBobAmp = if (isCenterShell) SETTLE_BOB_SLOTS else 0f
    LaunchedEffect(justLanded, isCenterShell) {
        if (justLanded && isCenterShell) {
            settle.snapTo(0f)
            settle.animateTo(1f, tween(durationMillis = SETTLE_DURATION_MS, easing = LinearEasing))
        }
    }

    Box(
        modifier = modifier
            // zIndex discreto por profundidade de shell (substitui -abs(distância)
            // contínuo): ordem relativa idêntica em repouso; durante o giro a
            // quantização por cruzamento é imperceptível sob o translation contínuo.
            .zIndex(-zIndexDepth)
            .padding(horizontal = ITEM_HORIZONTAL_PADDING)
            .height(cardHeightDp)
            .fillMaxWidth()
            .graphicsLayer {
                // Leitura de position SOMENTE na draw phase: transforms e cull
                // acompanham position a cada frame sem recomposição.
                val d = absoluteSlot.toFloat() - position.value
                val ad = abs(d)
                // Cull por frame: shells fora da janela ±4.5 ficam invisíveis
                // (alpha 0) — substitui o `continue` que antes era composição.
                alpha = if (ad <= VISIBLE_WINDOW_HALF) 1f else 0f
                // Cartões planos: a distância controla apenas deslocamento,
                // escala e escurecimento; a física continua operando em slots.
                // Pilha vertical uniforme (window picker); sem soft-cap dentro de ±4.5
                // Mais o balanço amortecido do assentamento, quando este cartão é o
                // vencedor recém-pousado.
                val settleSeconds = settle.value * SETTLE_DURATION_SECONDS
                translationY = d * pitchPx +
                    settleBob(settleSeconds, settleBobAmp) * pitchPx
                // Escala contínua por distância; respiração amortecida no centro
                val pulseScale = if (highlighted && justLanded) pulse.value else 1f
                val scale =
                    rampBeyond(SCALE_KEYS, SCALE_VALUES, SCALE_BEYOND_WINDOW, ad) *
                        settleScale(settleSeconds, settleScaleAmp) * pulseScale
                scaleX = scale
                scaleY = scale
            }
            .then(
                if (highlighted) {
                    // Glow abaixo do cartão; a borda é desenhada acima do fundo.
                    Modifier.shadow(
                        elevation = CENTER_SHADOW_ELEVATION,
                        shape = CardShape,
                        ambientColor = CENTER_SHADOW_AMBIENT,
                        spotColor = CENTER_SHADOW_SPOT
                    )
                } else {
                    Modifier
                }
            )
            .background(
                brush = visuals.brush,
                shape = CardShape
            )
            .then(if (highlighted) Modifier.border(2.dp, WINNER_EMERALD, CardShape) else Modifier)
            .semantics {
                if (!item.enabled) {
                    stateDescription = disabledStateDescription
                }
            },
        contentAlignment = Alignment.Center
    ) {
        // Escurecimento por profundidade como CROSSFADE: overlay preto estático
        // (zero alocação por frame) cujo ALPHA segue a rampa de darkness dentro
        // de graphicsLayer. Para cores opacas, preto sobre cor com alpha t é
        // matematicamente igual ao lerpArgb(cor, preto, t) anterior.
        // Deve ser desenhado ANTES do texto: o overlay escurece o cartão sem
        // cobrir as letras e destruir o contraste dos itens vizinhos.
        Box(
            Modifier
                .matchParentSize()
                .graphicsLayer {
                    val ad = abs(absoluteSlot.toFloat() - position.value)
                    val depthAlpha = rampBeyond(
                        DARKNESS_KEYS, DARKNESS_VALUES, DARKNESS_BEYOND_WINDOW, ad
                    )
                    alpha = if (item.enabled) depthAlpha else max(depthAlpha, DISABLED_OVERLAY_ALPHA)
                }
                .clip(CardShape)
                .background(Color.Black)
        )
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 12.dp)
        ) {
            Text(
                text = item.name,
                color = textColor,
                fontWeight = if (highlighted) FontWeight.Black else FontWeight.Bold,
                fontSize = if (highlighted) 30.sp else 20.sp,
                letterSpacing = if (highlighted) 0.1.em else 0.em,
                lineHeight = if (highlighted) 1.05.em else 1.2.em,
                maxLines = if (highlighted) 2 else 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
            if (!item.enabled) {
                Text(
                    text = disabledStateDescription,
                    color = textColor,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.sp,
                    letterSpacing = 0.08.em,
                    maxLines = 1,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
        if (highlighted) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 8.dp)
                    .size(width = 32.dp, height = 4.dp)
                    .background(Color.White.copy(alpha = 0.65f), CircleShape)
            )
        }
    }
}
