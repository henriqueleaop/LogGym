package com.loggym.ui.plans

import androidx.compose.runtime.MonotonicFrameClock
import com.loggym.domain.model.Exercise
import com.loggym.domain.model.InputRules
import com.loggym.domain.model.MuscleParticipations
import com.loggym.domain.model.WorkoutExercise
import com.loggym.ui.components.ExerciseReorderState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** UX-FB-32: três cards de 200 px com cabeçalho de 40 px, linhas de 50 px e 10 px entre eles. */
class ExerciseTransferStateTest {
    private object InstantFrames : MonotonicFrameClock {
        private var now = 0L
        override suspend fun <R> withFrameNanos(onFrame: (Long) -> R): R { now += 1_000_000_000L; return onFrame(now) }
    }
    private val scope = CoroutineScope(Dispatchers.Unconfined + Job() + InstantFrames)
    private val hidden = mutableSetOf<Long>()
    private val duplicates = mutableSetOf<Long>()
    private val committed = mutableListOf<List<Long>>()
    private val transfer = ExerciseTransferState(scope, null, reattachMargin = 8f, isVisible = { it !in hidden },
        viewport = { 0f to 600f }, hasExercise = { workout, _ -> workout in duplicates })
    private val source = listOf(1L, 2L)
    private val reorder = ExerciseReorderState(onCommit = { committed += it }, containerTopProvider = { 40f },
        canLeave = { true }, onMoved = { transfer.refresh() }).apply { source.forEach { onMeasured(it, 50) } }
    private val item = WorkoutExercise(1, Exercise(10, "Supino", MuscleParticipations.NONE, null, null, false), 0, InputRules.DEFAULT_TARGET)

    init {
        division(100, 0f, listOf(50, 50)); division(200, 210f, listOf(50, 50)); division(300, 420f, emptyList())
    }
    @After fun close() { scope.cancel() }

    private fun division(id: Long, top: Float, rows: List<Int>) = transfer.register(
        DivisionGeometry(id) { rows }.apply { this.top = top; bottom = top + 200f; rowsTop = top + 40f })
    private fun grab() { reorder.start(1, source); transfer.start(item, 100, reorder) }

    @Test fun `dentro do card a propria divisao reordena e nada flutua`() {
        grab(); reorder.dragBy(60f)
        assertFalse(transfer.floating); assertNull(transfer.target)
        assertEquals(listOf(2L, 1L), reorder.currentOrder)
    }

    @Test fun `fora do card a origem volta a ordem inicial e o destino segue a metade das linhas`() {
        grab()
        // Centro inicial em 65; o card de origem termina em 200.
        reorder.dragBy(140f)
        assertTrue(transfer.detached); assertTrue(transfer.floating); assertNull(transfer.target)
        assertEquals(source, reorder.currentOrder)
        assertEquals(180f, transfer.floatingTop, 0.01f)
        reorder.dragBy(10f)
        assertEquals(TransferTarget(200, 0, false), transfer.target)
        reorder.dragBy(65f); assertEquals(1, transfer.target!!.index)
        reorder.dragBy(50f); assertEquals(2, transfer.target!!.index)
        reorder.dragBy(110f); assertEquals(TransferTarget(300, 0, false), transfer.target)
    }

    @Test fun `voltar exige entrar um pouco no card e retoma a reordenacao`() {
        grab(); reorder.dragBy(140f)
        reorder.dragBy(-10f); assertTrue(transfer.detached)
        reorder.dragBy(-5f); assertFalse(transfer.detached)
        assertEquals(listOf(2L, 1L), reorder.currentOrder)
        assertTrue(reorder.end(source)); assertEquals(listOf(listOf(2L, 1L)), committed)
    }

    @Test fun `divisao com o exercicio fica bloqueada e a que saiu da tela nao recebe`() {
        duplicates += 200; hidden += 300
        grab(); reorder.dragBy(200f)
        assertTrue(transfer.target!!.blocked)
        reorder.dragBy(250f)
        assertTrue(transfer.detached); assertNull(transfer.target)
        hidden += 100
        reorder.dragBy(-430f)
        assertTrue("a origem fora da tela não retoma o arraste", transfer.detached)
    }

    @Test fun `soltar leva ao destino e espera a gravacao ou devolve a origem`() {
        grab(); reorder.dragBy(215f)
        transfer.land(transfer.target); reorder.release()
        assertTrue(transfer.landed); assertTrue(transfer.floating)
        assertEquals(300f, transfer.floatingTop, 0.01f)
        assertTrue(committed.isEmpty())
        transfer.clear()
        assertFalse(transfer.floating); assertNull(transfer.item)

        grab(); reorder.dragBy(200f); transfer.land(null); reorder.release()
        assertFalse(transfer.floating); assertNull(transfer.sourceId)
    }

    @Test fun `item sozinho so pode ser pego quando ha outra divisao`() {
        fun single(leave: Boolean) = ExerciseReorderState(onCommit = {}, containerTopProvider = { 0f }, canLeave = { leave }).apply { onMeasured(1, 50); start(1, listOf(1L)) }
        assertEquals(1L, single(true).draggedId); assertNull(single(false).draggedId)
    }
}
