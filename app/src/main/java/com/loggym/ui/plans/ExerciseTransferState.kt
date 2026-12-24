package com.loggym.ui.plans

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import com.loggym.domain.model.WorkoutExercise
import com.loggym.ui.components.ExerciseReorderDefaults
import com.loggym.ui.components.ExerciseReorderState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Onde o card de uma divisão está na tela, em coordenadas da raiz. */
@Stable
internal class DivisionGeometry(val workoutId: Long, val rowHeights: () -> List<Int>) {
    var top by mutableFloatStateOf(0f)
    var bottom by mutableFloatStateOf(0f)
    /** Topo da área de exercícios, abaixo do cabeçalho. */
    var rowsTop by mutableFloatStateOf(0f)

    /** Entra antes do primeiro exercício cuja metade está abaixo de [centerY]. */
    fun indexAt(centerY: Float): Int {
        var rowTop = rowsTop
        return rowHeights().takeWhile { height -> (rowTop + height / 2f < centerY).also { rowTop += height } }.size
    }

    fun slotTop(index: Int): Float = rowsTop + rowHeights().take(index).sum()
}

/** Divisão sob o exercício e posição em que ele entraria; [blocked] quando ela já tem o exercício. */
internal data class TransferTarget(val workoutId: Long, val index: Int, val blocked: Boolean)

/**
 * UX-FB-32: arraste de um exercício para outra divisão do plano.
 *
 * Dentro da própria divisão quem manda é o [ExerciseReorderState] dela. Quando o centro do exercício sai do card, ele
 * passa a ser desenhado numa camada acima da lista ([floating]), porque o card corta o que sai dele, e a ordem da
 * divisão de origem volta ao que era. Ao soltar, a camada leva o exercício até o destino ou de volta à origem.
 */
@Stable
internal class ExerciseTransferState(
    private val scope: CoroutineScope,
    private val haptic: HapticFeedback?,
    private val reattachMargin: Float,
    private val isVisible: (Long) -> Boolean,
    private val viewport: () -> Pair<Float, Float>?,
    private val hasExercise: (workoutId: Long, exerciseId: Long) -> Boolean,
) {
    private val divisions = mutableStateMapOf<Long, DivisionGeometry>()
    private var reorder: ExerciseReorderState? = null
    private var animation: Job? = null

    var item by mutableStateOf<WorkoutExercise?>(null)
        private set
    var sourceId by mutableStateOf<Long?>(null)
        private set
    /** O exercício está na mão, fora da própria divisão. */
    var detached by mutableStateOf(false)
        private set
    var target by mutableStateOf<TransferTarget?>(null)
        private set
    /** Já foi solto e está a caminho do lugar. */
    var landing by mutableStateOf(false)
        private set
    /** Divisão que vai receber o exercício solto; nulo quando ele volta à origem. */
    var landingOn by mutableStateOf<TransferTarget?>(null)
        private set
    /** Chegou ao destino e espera o plano gravado aparecer na tela. */
    var landed by mutableStateOf(false)
        private set

    private var height = 0
    private var landingFrom by mutableFloatStateOf(0f)
    /** 0 no limite do card de origem, 1 sob o dedo. */
    private val escape = Animatable(0f)
    private val flight = Animatable(0f)
    val landingProgress: Float get() = flight.value
    val escapeProgress: Float get() = escape.value

    /** O exercício é desenhado na camada acima da lista, e não na linha dele. */
    val floating by derivedStateOf { item != null && (detached || landing || escape.value > 0f) }

    /** Topo do exercício na camada, em coordenadas da raiz. */
    val floatingTop: Float
        get() {
            if (landing) {
                val to = landingOn?.let { divisions[it.workoutId]?.slotTop(it.index) } ?: homeTop() ?: landingFrom
                return landingFrom + (to - landingFrom) * flight.value
            }
            val free = reorder?.freeTop ?: return landingFrom
            val bound = homeTop() ?: free
            return bound + (free - bound) * escape.value
        }

    fun register(division: DivisionGeometry) { divisions[division.workoutId] = division }
    fun unregister(division: DivisionGeometry) {
        if (divisions[division.workoutId] === division) divisions.remove(division.workoutId)
    }

    fun start(item: WorkoutExercise, workoutId: Long, reorder: ExerciseReorderState) {
        clear()
        this.item = item
        this.reorder = reorder
        sourceId = workoutId
        height = reorder.heightOf(item.id)
    }

    /** Reavalia a divisão sob o exercício; chamada quando o dedo anda, a lista rola ou um card muda de lugar. */
    fun refresh() {
        val reorder = reorder ?: return
        val exercise = item ?: return
        if (landing) return
        val center = (reorder.freeTop ?: return) + height / 2f
        val home = divisions[sourceId]
        // Volta à divisão só depois de entrar um pouco nela, para não alternar na borda.
        val margin = if (detached) reattachMargin else 0f
        val inside = home != null && isVisible(home.workoutId) && center >= home.top + margin && center <= home.bottom - margin
        if (inside == detached) {
            detached = !inside
            reorder.setDetached(detached)
            animation?.cancel()
            animation = scope.launch(start = CoroutineStart.UNDISPATCHED) { escape.animateTo(if (detached) 1f else 0f, tween(ESCAPE_MILLIS)) }
        }
        val (start, end) = viewport() ?: (Float.NEGATIVE_INFINITY to Float.POSITIVE_INFINITY)
        val next = if (!detached || center < start || center > end) null else divisions.values
            .firstOrNull { it.workoutId != sourceId && isVisible(it.workoutId) && center >= it.top && center <= it.bottom }
            ?.let { TransferTarget(it.workoutId, it.indexAt(center), hasExercise(it.workoutId, exercise.exercise.id)) }
        if (next != target) {
            if (next != null) haptic?.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            target = next
        }
    }

    /** Solta fora da origem: vai até [destination] ou, se nulo, volta de onde saiu. */
    fun land(destination: TransferTarget?) {
        if (item == null) return
        animation?.cancel()
        landingFrom = floatingTop
        landingOn = destination
        landing = true
        landed = false
        detached = false
        target = null
        animation = scope.launch(start = CoroutineStart.UNDISPATCHED) {
            flight.snapTo(0f)
            flight.animateTo(1f, ExerciseReorderDefaults.SettleSpring)
            if (landingOn == null) clear() else landed = true
        }
    }

    fun clear() {
        val running = animation
        animation = null
        item = null
        reorder = null
        sourceId = null
        detached = false
        target = null
        landing = false
        landingOn = null
        landed = false
        running?.cancel()
        scope.launch(start = CoroutineStart.UNDISPATCHED) { escape.snapTo(0f) }
    }

    /** Lugar do exercício na origem: o limite do card durante o arraste, a posição inicial depois de solto. */
    private fun homeTop(): Float? {
        val home = divisions[sourceId] ?: return null
        val reorder = reorder ?: return null
        return home.rowsTop + (if (landing) reorder.startTop else reorder.boundedTop)
    }

    private companion object { const val ESCAPE_MILLIS = 120 }
}
