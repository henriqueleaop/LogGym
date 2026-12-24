package com.loggym.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Constantes, cálculo de autoscroll nas bordas e feedback visual compartilhados
 * entre a reordenação de exercícios na sessão e nas divisões do editor de plano.
 */
internal object ExerciseReorderDefaults {
    const val EDGE_ZONE_DP = 80f
    const val EDGE_ZONE_VIEWPORT_FRACTION = 0.20f
    const val HANDLE_CENTER_OFFSET_DP = 36f
    const val BOTTOM_PROBE_EXTRA_DP = 24f
    const val MIN_AUTOSCROLL_DP_PER_SEC = 220f
    const val MAX_AUTOSCROLL_DP_PER_SEC = 1050f
    /** No treino os cards são altos: a lista precisa correr mais para atravessá-los no mesmo tempo. */
    const val SESSION_MAX_AUTOSCROLL_DP_PER_SEC = 1700f
    const val SWAP_HYSTERESIS_DP = 8f
    const val SWAP_HYSTERESIS_FRACTION = 0.15f
    const val MAX_FRAME_DT_SECONDS = 0.05f

    val DragElevation = 6.dp
    const val DRAG_SCALE = 1.02f
    const val INACTIVE_ITEM_ALPHA = 0.58f
    private const val LIFT_MILLIS = 150
    val DragShape = RoundedCornerShape(12.dp)

    val SettleSpring = spring<Float>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow,
    )

    fun swapHysteresisPx(neighborSizePx: Float, baseHysteresisPx: Float): Float =
        minOf(baseHysteresisPx, neighborSizePx * SWAP_HYSTERESIS_FRACTION)

    /** Quanto o item precisa entrar no lugar do vizinho para trocar com ele. */
    fun swapThresholdPx(neighborSizePx: Float, baseHysteresisPx: Float): Float =
        neighborSizePx / 2f + swapHysteresisPx(neighborSizePx, baseHysteresisPx)

    fun computeEdgeAutoscrollSpeed(
        draggedTop: Float,
        bottomProbeY: Float,
        viewportStart: Float,
        viewportEnd: Float,
        edgeZone: Float,
        minSpeed: Float,
        maxSpeed: Float,
        allowDown: Boolean,
        allowUp: Boolean,
        canScrollForward: Boolean,
        canScrollBackward: Boolean,
    ): Float {
        if (edgeZone <= 0f) return 0f
        if (allowDown && canScrollForward) {
            val penetration = (bottomProbeY - (viewportEnd - edgeZone)).coerceAtLeast(0f)
            if (penetration > 0f) {
                val fraction = (penetration / edgeZone).coerceIn(0f, 1f)
                return minSpeed + (maxSpeed - minSpeed) * (fraction * fraction)
            }
        }
        if (allowUp && canScrollBackward) {
            val penetration = ((viewportStart + edgeZone) - draggedTop).coerceAtLeast(0f)
            if (penetration > 0f) {
                val fraction = (penetration / edgeZone).coerceIn(0f, 1f)
                return -(minSpeed + (maxSpeed - minSpeed) * (fraction * fraction))
            }
        }
        return 0f
    }

    @Composable
    fun draggedBorder(): BorderStroke = BorderStroke(
        2.dp,
        MaterialTheme.colorScheme.primary,
    )

    /** Fundo do exercício em reordenação: tom da marca enquanto está com o dedo, some ao se acomodar. */
    @Composable
    fun containerColor(lifted: Boolean): Color {
        val lift = MaterialTheme.colorScheme.primaryContainer
        // Opaco enquanto houver sombra, que apareceria por dentro de um fundo translúcido: entra de uma vez e só some
        // depois que a elevação volta a zero.
        return animateColorAsState(if (lifted) lift else lift.copy(alpha = 0f),
            if (lifted) snap() else tween(LIFT_MILLIS, delayMillis = LIFT_MILLIS), label = "drag-container").value
    }

    @Composable
    fun elevation(lifted: Boolean): Dp =
        animateDpAsState(if (lifted) DragElevation else 0.dp, tween(LIFT_MILLIS), label = "drag-elevation").value

    /** Alça em destaque enquanto o exercício está selecionado. */
    @Composable
    fun handleColor(enabled: Boolean, lifted: Boolean): Color = animateColorAsState(
        if (lifted) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (enabled) 1f else 0.38f),
        tween(LIFT_MILLIS), label = "drag-handle").value
}

/**
 * UX-FB-32: progresso, de 0 a 1, do toque longo que habilita o arraste. Conta o tempo real do toque, e não o das
 * animações do sistema, para terminar junto com ele; cresce devagar no começo, para um toque rápido quase não aparecer.
 */
@Composable
internal fun rememberHoldProgress(held: Boolean, dragging: Boolean): State<Float> {
    val timeout = LocalViewConfiguration.current.longPressTimeoutMillis
    val progress = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(held, dragging) {
        when {
            dragging -> progress.floatValue = 1f
            held -> {
                val start = withFrameNanos { it }
                do {
                    val elapsed = withFrameNanos { it - start } / 1_000_000f / timeout
                    progress.floatValue = maxOf(progress.floatValue, (elapsed * elapsed).coerceAtMost(1f))
                } while (elapsed < 1f)
            }
            progress.floatValue > 0f -> animate(progress.floatValue, 0f, animationSpec = tween(HOLD_RELEASE_MILLIS)) { value, _ -> progress.floatValue = value }
        }
    }
    return progress
}

private const val HOLD_RELEASE_MILLIS = 150

/** As animações do sistema estão desligadas: o toque longo só muda a cor. */
@Composable
internal fun rememberAnimationsDisabled(): Boolean {
    val scope = rememberCoroutineScope()
    return scope.coroutineContext[MotionDurationScale]?.scaleFactor == 0f
}

/** Indicador discreto da posição de destino onde o exercício será acomodado ao soltar. */
@Composable
internal fun ExerciseDragPlaceholder(modifier: Modifier = Modifier) {
    Box(
        modifier
            .background(
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
                ExerciseReorderDefaults.DragShape,
            )
            .border(
                1.dp,
                MaterialTheme.colorScheme.primary.copy(alpha = 0.38f),
                ExerciseReorderDefaults.DragShape,
            ),
    )
}

/**
 * Deslize até o novo lugar. O valor muda no mesmo instante em que o layout muda, mesmo com um deslize em andamento:
 * esperar o anterior ser cancelado, como faria um `Animatable`, mostraria um quadro com o item fora do lugar.
 */
@Stable
internal class NeighborSlide(private val scope: CoroutineScope) {
    var value by mutableFloatStateOf(0f)
        private set
    var isRunning by mutableStateOf(false)
        private set
    private var velocity = 0f
    private var job: Job? = null

    fun shift(delta: Float) {
        job?.cancel()
        value += delta
        isRunning = true
        job = scope.launch(start = CoroutineStart.UNDISPATCHED) {
            animate(value, 0f, velocity, ExerciseReorderDefaults.SettleSpring) { current, speed -> value = current; velocity = speed }
            velocity = 0f
            isRunning = false
        }
    }

    fun stop() {
        job?.cancel()
        value = 0f
        velocity = 0f
        isRunning = false
    }
}

/**
 * Deslocamento dos vizinhos: quando a ordem muda durante a reordenação, cada um desliza até o novo lugar.
 * Só a mudança de [index] dispara o movimento; cards que recolhem ou abrem já são animados pelo próprio layout.
 */
@Composable
internal fun rememberNeighborSlide(index: Int, slotTop: Int, lifted: Boolean, reordering: Boolean): NeighborSlide {
    val scope = rememberCoroutineScope()
    val slide = remember { NeighborSlide(scope) }
    var lastIndex by remember { mutableIntStateOf(index) }
    var lastTop by remember { mutableIntStateOf(slotTop) }
    SideEffect {
        val delta = (lastTop - slotTop).toFloat()
        val moved = lastIndex != index
        lastIndex = index
        lastTop = slotTop
        if (moved && !lifted && reordering && abs(delta) > 0.5f) slide.shift(delta) else if (moved && slide.value != 0f) slide.stop()
    }
    return slide
}
