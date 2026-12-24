package com.loggym.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Controla o arraste de exercícios num contêiner único (divisão do plano ou treino em andamento):
 *
 * - início pela alça dedicada (veja [exerciseDragHandle]) com retorno háptico no início e em cada troca;
 * - o deslocamento é a soma do que o dedo andou com o que a lista rolou desde o início ([travel]). Nada é
 *   descartado, então o item volta ao mesmo ponto do dedo mesmo depois de passar do limite;
 * - troca baseada nas alturas medidas com histerese (evita oscilação em itens de alturas distintas);
 * - o item nunca sai do contêiner (card da divisão ou área de exercícios do treino);
 * - autoscroll contínuo sincronizado por frame (`withFrameNanos`) na LazyColumn do plano apenas
 *   enquanto houver espaço/itens da própria divisão na direção do arraste;
 * - acomodação suave por mola (`Animatable`) ao soltar ou cancelar;
 * - ordem otimista preservada até a emissão do repositório, descartada em caso de falha.
 */
@Stable
internal class ExerciseReorderState(
    private val onCommit: (List<Long>) -> Unit,
    private val listState: LazyListState? = null,
    private val scope: CoroutineScope? = null,
    private val haptic: HapticFeedback? = null,
    private val density: Density = Density(1f),
    private val viewportBoundsProvider: () -> Pair<Float, Float>? = { null },
    private val containerTopProvider: () -> Float? = { null },
    private val maxAutoscrollDpPerSec: Float = ExerciseReorderDefaults.MAX_AUTOSCROLL_DP_PER_SEC,
    /**
     * UX-FB-32: o item pode ser levado para outro contêiner. Um item sozinho também pode ser pego, a rolagem automática
     * segue além do próprio contêiner e [onMoved] avisa cada mudança de posição.
     */
    private val canLeave: () -> Boolean = { false },
    private val onMoved: () -> Unit = {},
) {
    var draggedId by mutableStateOf<Long?>(null)
        private set

    /** Quanto o item arrastado está fora da posição que ocupa na ordem atual. */
    val dragOffsetY: Float get() = dragOffsetIn(localOrder.orEmpty())

    /**
     * Deslocamento do item em relação ao lugar que ele ocupa em [order]. A tela passa a ordem que está desenhando:
     * uma troca durante a rolagem automática só é composta no quadro seguinte, e usar a ordem nova antes disso
     * faria o item saltar por um quadro.
     */
    fun dragOffsetIn(order: List<Long>): Float {
        val id = draggedId ?: return 0f
        if (id !in order) return 0f
        val offset = topOf(id, startOrder) + travel - topOf(id, order)
        return clampToContainer(id, order, offset)
    }
    var settlingId by mutableStateOf<Long?>(null)
        private set
    /** Há item na mão ou se acomodando. */
    val isActive: Boolean get() = draggedId != null || settlingId != null
    private val settlingOffset = Animatable(0f)
    val settlingOffsetY: Float
        get() = settlingOffset.value

    private val heights = mutableStateMapOf<Long, Int>()
    private val draggedHeights = mutableStateMapOf<Long, Int>()
    private var localOrder by mutableStateOf<List<Long>?>(null)
    private var startOrder by mutableStateOf<List<Long>>(emptyList())
    private var travel by mutableFloatStateOf(0f)
    /** Só o que o dedo andou: situa o item na tela mesmo com o contêiner de origem fora dela. */
    private var fingerTravel by mutableFloatStateOf(0f)
    private var startContainerTop by mutableStateOf<Float?>(null)
    /** O item está fora do contêiner: a ordem daqui não muda até ele voltar. */
    private var detached = false

    /** Topo do item sob o dedo, sem o limite do contêiner, em coordenadas da raiz. */
    val freeTop: Float?
        get() {
            val id = draggedId ?: return null
            return startContainerTop?.let { it + topOf(id, startOrder) + fingerTravel }
        }
    /** Topo do item preso ao contêiner, a partir do topo dele. */
    val boundedTop: Float get() = draggedId?.let { topOf(it, currentOrder) + dragOffsetY } ?: startTop
    /** Topo do lugar de onde o último item saiu. */
    var startTop = 0f
        private set

    fun setDetached(value: Boolean) {
        if (draggedId == null || detached == value) return
        detached = value
        if (value) localOrder = startOrder else { followContainer(); evaluateSwaps() }
    }

    /**
     * Recalcula o deslocamento pela posição atual do contêiner: o espaço que se abre ou fecha em outra divisão pode
     * tê-lo empurrado sem que o dedo ou a lista andassem.
     */
    fun followContainer() {
        val id = draggedId ?: return
        val top = containerTopProvider() ?: return
        travel = (freeTop ?: return) - top - topOf(id, startOrder)
    }
    /** Ordem enviada para gravação e ainda não confirmada pelo repositório. */
    var pendingOrder by mutableStateOf<List<Long>?>(null)
        private set
    private var autoscrollJob: Job? = null
    private var settleJob: Job? = null
    private var lastDragDirection: Int = 0
    private var reverseTravel: Float = 0f

    fun onMeasured(id: Long, height: Int) {
        if (height > 0) heights[id] = height
    }

    /** Altura do que sai na mão, quando é só uma parte do item (o cabeçalho, no treino). */
    fun onDraggedPartMeasured(id: Long, height: Int) {
        if (height > 0) draggedHeights[id] = height
    }

    fun heightOf(id: Long): Int = heights[id] ?: 0

    /** Topo do lugar de [id] em [order], a partir do topo do contêiner. */
    fun topOf(id: Long, order: List<Long>): Int = order.takeWhile { it != id }.sumOf(::heightOf)

    fun <T> displayed(source: List<T>, idOf: (T) -> Long): List<T> {
        val sourceIds = source.map(idOf)
        if (pendingOrder == sourceIds) pendingOrder = null
        val order = localOrder ?: pendingOrder ?: return source
        val byId = source.associateBy(idOf)
        if (order.size != source.size || order.any { it !in byId }) return source
        return order.map { byId.getValue(it) }
    }

    fun start(id: Long, currentIds: List<Long>, feedback: HapticFeedbackType = HapticFeedbackType.TextHandleMove) {
        if ((currentIds.size < 2 && !canLeave()) || id !in currentIds) return
        // Pegar de novo um item que ainda se acomoda continua de onde ele está.
        val grabbedAt = if (settlingId == id) settlingOffset.value else 0f
        stopAutoscroll()
        settleJob?.cancel()
        settleJob = null
        settlingId = null
        draggedId = id
        travel = grabbedAt
        fingerTravel = grabbedAt
        startContainerTop = containerTopProvider()
        startOrder = currentIds
        startTop = topOf(id, currentIds).toFloat()
        detached = false
        localOrder = currentIds
        pendingOrder = null
        lastDragDirection = 0
        reverseTravel = 0f
        haptic?.performHapticFeedback(feedback)
    }

    fun dragBy(delta: Float) {
        if (draggedId == null || localOrder == null) return
        updateDirection(delta)
        travel += delta
        fingerTravel += delta
        evaluateSwaps()
        onMoved()
        updateAutoscrollState()
    }

    /** O tremor do dedo parado na borda não interrompe a rolagem: só uma volta clara inverte a direção. */
    private fun updateDirection(delta: Float) {
        if (abs(delta) <= 0.5f) return
        val direction = if (delta > 0f) 1 else -1
        if (lastDragDirection == 0 || direction == lastDragDirection) {
            lastDragDirection = direction
            reverseTravel = 0f
            return
        }
        reverseTravel += abs(delta)
        if (reverseTravel > with(density) { ExerciseReorderDefaults.SWAP_HYSTERESIS_DP.dp.toPx() }) {
            lastDragDirection = direction
            reverseTravel = 0f
        }
    }

    /** Ordem mostrada durante o arraste. */
    val currentOrder: List<Long> get() = localOrder.orEmpty()

    /** Aplica as trocas pendentes antes de soltar, com as alturas já medidas. */
    fun settleOrder() = evaluateSwaps()

    /** Encerra o arraste e retorna true quando a ordem mudou e foi enviada para persistência. */
    fun end(originalIds: List<Long>): Boolean {
        stopAutoscroll()
        evaluateSwaps()
        val activeId = draggedId
        val residualOffset = dragOffsetY
        val finalOrder = localOrder
        resetDragState()
        val changed = finalOrder != null && finalOrder != originalIds
        if (changed) {
            pendingOrder = finalOrder
            onCommit(finalOrder)
        }
        if (activeId != null && abs(residualOffset) > 0.5f) {
            animateSettle(activeId, residualOffset)
        }
        return changed
    }

    fun cancel() {
        stopAutoscroll()
        val activeId = draggedId
        // A lista volta à ordem inicial: a acomodação parte de onde o item está em relação ao lugar de origem.
        val residualOffset = if (activeId == null) 0f else
            topOf(activeId, localOrder.orEmpty()) + dragOffsetY - topOf(activeId, startOrder)
        resetDragState()
        if (activeId != null && abs(residualOffset) > 0.5f) {
            animateSettle(activeId, residualOffset)
        }
    }

    /** O item foi entregue a outro contêiner ou volta por outra animação: encerra sem gravar nem acomodar. */
    fun release() {
        stopAutoscroll()
        resetDragState()
    }

    fun dispose() {
        stopAutoscroll()
        settleJob?.cancel()
        settleJob = null
        settlingId = null
        resetDragState()
    }

    /** Descarta a ordem otimista, por exemplo quando a gravação falhou ou foi rejeitada. */
    fun clearPending() {
        pendingOrder = null
    }

    private fun resetDragState() {
        draggedId = null
        travel = 0f
        fingerTravel = 0f
        detached = false
        localOrder = null
        lastDragDirection = 0
        reverseTravel = 0f
    }

    private fun stopAutoscroll() {
        autoscrollJob?.cancel()
        autoscrollJob = null
    }

    private fun evaluateSwaps() {
        val id = draggedId ?: return
        if (detached) return
        var current = localOrder ?: return
        val baseHysteresis = with(density) { ExerciseReorderDefaults.SWAP_HYSTERESIS_DP.dp.toPx() }
        fun threshold(height: Float) = ExerciseReorderDefaults.swapThresholdPx(height, baseHysteresis)
        var offset = topOf(id, startOrder) + travel - topOf(id, current)
        while (true) {
            val index = current.indexOf(id)
            if (index < 0) break
            val nextHeight = current.getOrNull(index + 1)?.let(::heightOf)?.takeIf { it > 0 }?.toFloat()
            val previousHeight = current.getOrNull(index - 1)?.let(::heightOf)?.takeIf { it > 0 }?.toFloat()
            current = when {
                nextHeight != null && offset > threshold(nextHeight) -> {
                    offset -= nextHeight
                    current.swap(index, index + 1)
                }
                previousHeight != null && -offset > threshold(previousHeight) -> {
                    offset += previousHeight
                    current.swap(index, index - 1)
                }
                else -> break
            }
            haptic?.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
        localOrder = current
    }

    /** Mantém o que está na mão entre o topo e a base do contêiner. */
    private fun clampToContainer(id: Long, order: List<Long>, offset: Float): Float {
        val index = order.indexOf(id)
        if (index < 0) return 0f
        val above = order.subList(0, index)
        val below = order.subList(index + 1, order.size)
        val min = if (above.all { heightOf(it) > 0 }) -above.sumOf(::heightOf).toFloat() else Float.NEGATIVE_INFINITY
        // O que sai na mão pode ser menor que o lugar do item: ele desce até a base do último lugar.
        val slack = (heightOf(id) - (draggedHeights[id] ?: heightOf(id))).coerceAtLeast(0)
        val max = if (below.all { heightOf(it) > 0 }) (below.sumOf(::heightOf) + slack).toFloat() else Float.POSITIVE_INFINITY
        return offset.coerceIn(min, max)
    }

    private fun updateAutoscrollState() {
        val velocity = computeAutoscrollVelocityPxPerSec()
        if (draggedId != null && velocity != 0f && listState != null && scope != null) {
            if (autoscrollJob?.isActive != true) {
                startAutoscrollLoop()
            }
        } else if (autoscrollJob?.isActive == true && velocity == 0f) {
            stopAutoscroll()
        }
    }

    private fun startAutoscrollLoop() {
        val targetListState = listState ?: return
        val targetScope = scope ?: return
        stopAutoscroll()
        autoscrollJob = targetScope.launch {
            var lastFrameNanos = 0L
            try {
                while (isActive && draggedId != null) {
                    val frameNanos = withFrameNanos { it }
                    val dtSeconds = if (lastFrameNanos == 0L) {
                        0f
                    } else {
                        ((frameNanos - lastFrameNanos) / 1_000_000_000f)
                            .coerceIn(0f, ExerciseReorderDefaults.MAX_FRAME_DT_SECONDS)
                    }
                    lastFrameNanos = frameNanos
                    if (dtSeconds <= 0f) continue

                    val speedPxPerSec = computeAutoscrollVelocityPxPerSec()
                    if (speedPxPerSec == 0f) break
                    val consumed = targetListState.scrollBy(speedPxPerSec * dtSeconds)
                    if (consumed == 0f) break
                    travel += consumed
                    evaluateSwaps()
                    onMoved()
                }
            } finally {
                autoscrollJob = null
            }
        }
    }

    private fun computeAutoscrollVelocityPxPerSec(): Float {
        val targetListState = listState ?: return 0f
        val activeId = draggedId ?: return 0f
        val order = localOrder ?: return 0f
        val (viewportStart, viewportEnd) = viewportBoundsProvider() ?: return 0f
        val containerTop = containerTopProvider() ?: return 0f
        val index = order.indexOf(activeId)
        if (index < 0) return 0f
        val draggedHeight = heightOf(activeId).toFloat()
        val viewportHeight = (viewportEnd - viewportStart).coerceAtLeast(1f)
        val edgeZone = minOf(
            with(density) { ExerciseReorderDefaults.EDGE_ZONE_DP.dp.toPx() },
            viewportHeight * ExerciseReorderDefaults.EDGE_ZONE_VIEWPORT_FRACTION,
        )

        val slotTopOffset = topOf(activeId, order).toFloat()
        val totalDivisionHeight = order.sumOf(::heightOf).toFloat()
        val divisionBottom = containerTop + totalDivisionHeight
        val free = canLeave()
        val draggedTop = freeTop.takeIf { free } ?: (containerTop + slotTopOffset + dragOffsetY)
        val draggedBottom = draggedTop + draggedHeight
        val handleCenterY = draggedTop + with(density) { ExerciseReorderDefaults.HANDLE_CENTER_OFFSET_DP.dp.toPx() }
        val bottomProbeY = minOf(
            draggedBottom,
            handleCenterY + with(density) { ExerciseReorderDefaults.BOTTOM_PROBE_EXTRA_DP.dp.toPx() },
        )

        val minSpeed = with(density) { ExerciseReorderDefaults.MIN_AUTOSCROLL_DP_PER_SEC.dp.toPx() }
        val maxSpeed = with(density) { maxAutoscrollDpPerSec.dp.toPx() }

        val allowDown = lastDragDirection > 0
        val allowUp = lastDragDirection < 0
        // Só rola enquanto ainda houver itens ou extensão da própria divisão na direção do arraste.
        val canScrollWithinDivisionDown = targetListState.canScrollForward &&
            (free || index < order.lastIndex || divisionBottom > viewportEnd)
        val canScrollWithinDivisionUp = targetListState.canScrollBackward &&
            (free || index > 0 || containerTop < viewportStart)

        return ExerciseReorderDefaults.computeEdgeAutoscrollSpeed(
            draggedTop = draggedTop,
            bottomProbeY = bottomProbeY,
            viewportStart = viewportStart,
            viewportEnd = viewportEnd,
            edgeZone = edgeZone,
            minSpeed = minSpeed,
            maxSpeed = maxSpeed,
            allowDown = allowDown,
            allowUp = allowUp,
            canScrollForward = canScrollWithinDivisionDown,
            canScrollBackward = canScrollWithinDivisionUp,
        )
    }

    private fun animateSettle(exerciseId: Long, startOffset: Float) {
        val targetScope = scope ?: return
        settleJob?.cancel()
        settlingId = exerciseId
        // Sem espera: o primeiro quadro depois de soltar já parte de onde o item estava.
        settleJob = targetScope.launch(start = CoroutineStart.UNDISPATCHED) {
            try {
                settlingOffset.snapTo(startOffset)
                settlingOffset.animateTo(
                    targetValue = 0f,
                    animationSpec = ExerciseReorderDefaults.SettleSpring,
                )
            } finally {
                if (settlingId == exerciseId) {
                    settlingId = null
                }
            }
        }
    }

    private fun List<Long>.swap(a: Int, b: Int): List<Long> =
        toMutableList().also { val tmp = it[a]; it[a] = it[b]; it[b] = tmp }
}
