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
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Controla o arraste de exercícios num contêiner único (divisão do plano ou treino em andamento):
 *
 * - início imediato pela alça dedicada com retorno háptico no início e em cada troca;
 * - troca baseada nas alturas medidas com histerese (evita oscilação em itens de alturas distintas);
 * - contenção estrita dentro dos limites da própria divisão (nunca sai do card da divisão);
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
) {
    var draggedId by mutableStateOf<Long?>(null)
        private set
    var dragOffsetY by mutableFloatStateOf(0f)
        private set
    var settlingId by mutableStateOf<Long?>(null)
        private set
    private val settlingOffset = Animatable(0f)
    val settlingOffsetY: Float
        get() = settlingOffset.value

    private val heights = mutableStateMapOf<Long, Int>()
    private var localOrder by mutableStateOf<List<Long>?>(null)
    /** Ordem enviada para gravação e ainda não confirmada pelo repositório. */
    var pendingOrder by mutableStateOf<List<Long>?>(null)
        private set
    private var autoscrollJob: Job? = null
    private var settleJob: Job? = null
    private var lastDragDirection: Int = 0
    private var cumulativeDragY: Float = 0f

    fun onMeasured(id: Long, height: Int) {
        if (height > 0) heights[id] = height
    }

    fun heightOf(id: Long): Int = heights[id] ?: 0

    fun <T> displayed(source: List<T>, idOf: (T) -> Long): List<T> {
        val sourceIds = source.map(idOf)
        if (pendingOrder == sourceIds) pendingOrder = null
        val order = localOrder ?: pendingOrder ?: return source
        val byId = source.associateBy(idOf)
        if (order.size != source.size || order.any { it !in byId }) return source
        return order.map { byId.getValue(it) }
    }

    fun start(id: Long, currentIds: List<Long>) {
        if (currentIds.size < 2 || id !in currentIds) return
        stopAutoscroll()
        settleJob?.cancel()
        settleJob = null
        settlingId = null
        draggedId = id
        dragOffsetY = 0f
        localOrder = currentIds
        pendingOrder = null
        lastDragDirection = 0
        cumulativeDragY = 0f
        haptic?.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    fun dragBy(delta: Float) {
        if (draggedId == null || localOrder == null) return
        cumulativeDragY += delta
        if (delta > 0.5f) {
            lastDragDirection = 1
        } else if (delta < -0.5f) {
            lastDragDirection = -1
        }
        applyDeltaAndEvaluateSwaps(delta)
        updateAutoscrollState()
    }

    /** Encerra o arraste e retorna true quando a ordem mudou e foi enviada para persistência. */
    fun end(originalIds: List<Long>): Boolean {
        stopAutoscroll()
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
        val residualOffset = dragOffsetY
        resetDragState()
        if (activeId != null && abs(residualOffset) > 0.5f) {
            animateSettle(activeId, residualOffset)
        }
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
        dragOffsetY = 0f
        localOrder = null
        lastDragDirection = 0
        cumulativeDragY = 0f
    }

    private fun stopAutoscroll() {
        autoscrollJob?.cancel()
        autoscrollJob = null
    }

    private fun applyDeltaAndEvaluateSwaps(delta: Float): Boolean {
        val id = draggedId ?: return false
        var current = localOrder ?: return false
        val baseHysteresis = with(density) { ExerciseReorderDefaults.SWAP_HYSTERESIS_DP.dp.toPx() }
        dragOffsetY += delta
        var swapped = false
        while (true) {
            val index = current.indexOf(id)
            if (index < 0) break
            val next = current.getOrNull(index + 1)
            val previous = current.getOrNull(index - 1)
            val nextHeight = next?.let { heights[it] }?.toFloat()
            val previousHeight = previous?.let { heights[it] }?.toFloat()
            val nextThreshold = nextHeight?.let {
                it / 2f + ExerciseReorderDefaults.swapHysteresisPx(it, baseHysteresis)
            }
            val previousThreshold = previousHeight?.let {
                it / 2f + ExerciseReorderDefaults.swapHysteresisPx(it, baseHysteresis)
            }
            current = when {
                dragOffsetY > 0f && nextThreshold != null && dragOffsetY > nextThreshold -> {
                    dragOffsetY -= nextHeight
                    swapped = true
                    haptic?.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    current.swap(index, index + 1)
                }
                dragOffsetY < 0f && previousThreshold != null && -dragOffsetY > previousThreshold -> {
                    dragOffsetY += previousHeight
                    swapped = true
                    haptic?.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    current.swap(index, index - 1)
                }
                else -> break
            }
        }
        localOrder = current
        // Mantém o exercício estritamente contido entre o topo e a base da própria divisão.
        dragOffsetY = clampOffsetToDivisionBounds(id, current, dragOffsetY)
        return swapped
    }

    private fun clampOffsetToDivisionBounds(id: Long, order: List<Long>, offset: Float): Float {
        val index = order.indexOf(id)
        if (index < 0) return 0f
        val minOffset = if (index == 0) {
            0f
        } else {
            val above = order.subList(0, index)
            if (above.all { heights[it] != null }) {
                -above.sumOf { heights.getValue(it) }.toFloat()
            } else {
                Float.NEGATIVE_INFINITY
            }
        }
        val maxOffset = if (index == order.lastIndex) {
            0f
        } else {
            val below = order.subList(index + 1, order.size)
            if (below.all { heights[it] != null }) {
                below.sumOf { heights.getValue(it) }.toFloat()
            } else {
                Float.POSITIVE_INFINITY
            }
        }
        return offset.coerceIn(minOffset, maxOffset)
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
                    applyDeltaAndEvaluateSwaps(consumed)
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
        val draggedHeight = heights[activeId]?.toFloat() ?: return 0f
        val viewportHeight = (viewportEnd - viewportStart).coerceAtLeast(1f)
        val edgeZone = minOf(
            with(density) { ExerciseReorderDefaults.EDGE_ZONE_DP.dp.toPx() },
            viewportHeight * ExerciseReorderDefaults.EDGE_ZONE_VIEWPORT_FRACTION,
        )

        val slotTopOffset = order.subList(0, index).sumOf { heights[it] ?: 0 }.toFloat()
        val totalDivisionHeight = order.sumOf { heights[it] ?: 0 }.toFloat()
        val divisionBottom = containerTop + totalDivisionHeight
        val draggedTop = containerTop + slotTopOffset + dragOffsetY
        val draggedBottom = draggedTop + draggedHeight
        val handleCenterY = draggedTop + with(density) { ExerciseReorderDefaults.HANDLE_CENTER_OFFSET_DP.dp.toPx() }
        val bottomProbeY = minOf(
            draggedBottom,
            handleCenterY + with(density) { ExerciseReorderDefaults.BOTTOM_PROBE_EXTRA_DP.dp.toPx() },
        )

        val minSpeed = with(density) { ExerciseReorderDefaults.MIN_AUTOSCROLL_DP_PER_SEC.dp.toPx() }
        val maxSpeed = with(density) { ExerciseReorderDefaults.MAX_AUTOSCROLL_DP_PER_SEC.dp.toPx() }

        val allowDown = lastDragDirection > 0 || (lastDragDirection == 0 && cumulativeDragY > 0f)
        val allowUp = lastDragDirection < 0 || (lastDragDirection == 0 && cumulativeDragY < 0f)
        // Só rola enquanto ainda houver itens ou extensão da própria divisão na direção do arraste.
        val canScrollWithinDivisionDown = targetListState.canScrollForward &&
            (index < order.lastIndex || divisionBottom > viewportEnd)
        val canScrollWithinDivisionUp = targetListState.canScrollBackward &&
            (index > 0 || containerTop < viewportStart)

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
        settleJob = targetScope.launch {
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
