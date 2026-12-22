package com.loggym.ui.session

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Density
import androidx.compose.ui.util.lerp
import com.loggym.ui.theme.LogGymSpacing
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Recolhe e expande os cards durante a reordenação sem tirar o exercício debaixo do dedo.
 *
 * Recolher encurta a lista, e a rolagem sozinha não consegue compensar perto do início ou do fim. Por isso a área dos
 * exercícios mantém a altura que tinha ([frozenHeight]) e o grupo recolhido é posicionado dentro dela ([lead]) de modo
 * que o cabeçalho escolhido fique onde estava. Tudo é resolvido na fase de layout, no mesmo quadro.
 */
@Stable
internal class SessionReorderMotion(density: Density, private val scope: CoroutineScope) {
    private enum class Phase { IDLE, DRAGGING, SETTLING }

    private val expandedPadding = with(density) { LogGymSpacing.medium.toPx() }
    private val collapsedPadding = with(density) { LogGymSpacing.extraSmall.toPx() }
    private var phase by mutableStateOf(Phase.IDLE)
    private val expansion = Animatable(1f)
    private val expanded = mutableStateMapOf<Long, Int>()
    private val collapsed = mutableStateMapOf<Long, Int>()

    private var anchorTop by mutableFloatStateOf(0f)
    private var aboveAnchor by mutableStateOf<List<Long>>(emptyList())
    private var settleLead by mutableFloatStateOf(0f)
    private var settleFrom by mutableFloatStateOf(0f)
    private var frozenHeight by mutableIntStateOf(0)

    /** 1 com os cards abertos, 0 recolhidos. */
    val progress: Float get() = expansion.value

    /** Espaço acima e abaixo do conteúdo do card. */
    val padding: Int get() = lerp(collapsedPadding, expandedPadding, progress).roundToInt()

    /** Altura do bloco inteiro do exercício neste quadro. */
    fun heightOf(id: Long): Int = contentHeight(id) + padding * 2

    fun contentHeight(id: Long): Int {
        val open = expanded[id] ?: return collapsed[id] ?: 0
        return lerp(collapsed[id] ?: open, open, progress)
    }

    /** Altura do bloco recolhido, usada para decidir as trocas. */
    fun collapsedHeightOf(id: Long): Int = (collapsed[id] ?: 0) + collapsedPadding.roundToInt() * 2

    fun onMeasured(id: Long, header: Int, body: Int, dragging: Boolean) {
        if (!dragging && phase != Phase.DRAGGING) expanded.putIfChanged(id, header + body)
        // Fora do arraste, o cabeçalho completo é a estimativa do card recolhido.
        if (dragging || phase == Phase.IDLE) collapsed.putIfChanged(id, header)
    }

    /** Distância entre o topo da área e o primeiro exercício. */
    val lead: Float
        get() = when (phase) {
            Phase.IDLE -> 0f
            Phase.DRAGGING -> anchorTop - padding - aboveAnchor.sumOf(::heightOf)
            Phase.SETTLING -> settleLead * (1f - (progress - settleFrom) / (1f - settleFrom))
        }

    fun containerHeight(natural: Int): Int = if (phase == Phase.IDLE) natural else frozenHeight

    /** Topo do cabeçalho de [id] em relação ao topo da área. */
    fun headerTop(id: Long, order: List<Long>): Float = lead + order.takeWhile { it != id }.sumOf(::heightOf) + padding

    fun collapse(id: Long, order: List<Long>) {
        val anchor = headerTop(id, order)
        frozenHeight = order.sumOf(::openHeight)
        aboveAnchor = order.takeWhile { it != id }
        anchorTop = anchor
        phase = Phase.DRAGGING
        scope.launch { expansion.animateTo(0f, tween(COLLAPSE_MILLIS, easing = FastOutSlowInEasing)) }
    }

    /**
     * Abre os cards na ordem [order]. [scrollBy] recebe quanto a lista precisa rolar para [id] terminar em
     * [targetTop] (relativo ao topo atual da área) e devolve quanto rolou; o que faltar é percorrido na animação.
     */
    fun expand(id: Long, order: List<Long>, targetTop: Float, scrollBy: (Float) -> Float) {
        if (phase != Phase.DRAGGING) return
        val openTop = order.takeWhile { it != id }.sumOf(::openHeight) + expandedPadding
        val lead = lead + scrollBy(openTop - targetTop)
        settleFrom = progress
        if (settleFrom >= 1f) { phase = Phase.IDLE; return }
        settleLead = lead
        phase = Phase.SETTLING
        scope.launch {
            expansion.animateTo(1f, tween(EXPAND_MILLIS, easing = FastOutSlowInEasing))
            phase = Phase.IDLE
        }
    }

    private fun openHeight(id: Long): Int = (expanded[id] ?: 0) + expandedPadding.roundToInt() * 2

    private fun MutableMap<Long, Int>.putIfChanged(id: Long, value: Int) { if (this[id] != value) this[id] = value }

    private companion object {
        const val COLLAPSE_MILLIS = 180
        const val EXPAND_MILLIS = 260
    }
}

/** Empilha os exercícios e, durante a reordenação, posiciona o grupo recolhido em torno do dedo. */
@Composable
internal fun SessionReorderColumn(motion: SessionReorderMotion, modifier: Modifier = Modifier, content: @Composable () -> Unit) =
    Layout(content, modifier) { measurables, constraints ->
        val blocks = measurables.map { it.measure(constraints.copy(minHeight = 0)) }
        layout(constraints.maxWidth, motion.containerHeight(blocks.sumOf { it.height })) {
            var y = motion.lead.roundToInt()
            blocks.forEach { it.place(0, y); y += it.height }
        }
    }

/** Cabeçalho sempre visível e corpo recolhível. O corpo continua composto: abrir e fechar não recria as séries. */
@Composable
internal fun CollapsibleExercise(
    motion: SessionReorderMotion,
    id: Long,
    dragging: Boolean,
    modifier: Modifier = Modifier,
    header: @Composable () -> Unit,
    body: @Composable () -> Unit,
) = Layout(listOf(header, body), modifier) { (headers, bodies), constraints ->
    val loose = constraints.copy(minHeight = 0)
    val head = headers.single().measure(loose)
    val rest = bodies.single().measure(loose)
    motion.onMeasured(id, head.height, rest.height, dragging)
    layout(constraints.maxWidth, motion.contentHeight(id)) {
        head.place(0, 0)
        rest.placeWithLayer(0, head.height) { alpha = motion.progress }
    }
}
