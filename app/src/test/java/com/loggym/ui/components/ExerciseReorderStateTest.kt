package com.loggym.ui.components

import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import com.loggym.ui.components.ExerciseReorderDefaults
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExerciseReorderStateTest {
    private val committed = mutableListOf<List<Long>>()
    private val haptics = mutableListOf<HapticFeedbackType>()
    private val fakeHaptic = object : HapticFeedback {
        override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
            haptics += hapticFeedbackType
        }
    }
    private val state = ExerciseReorderState(
        onCommit = { committed += it },
        haptic = fakeHaptic,
    ).apply {
        onMeasured(1, 100); onMeasured(2, 60); onMeasured(3, 140)
    }
    private val source = listOf(1L, 2L, 3L)

    @Test fun `troca so depois de metade da altura do vizinho mais histerese e aciona haptico`() {
        state.start(1, source)
        assertEquals(1, haptics.size)
        // Vizinho 2 tem altura 60px -> limiar = 30 + min(8, 60 * 0.15) = 38px.
        state.dragBy(37f)
        assertEquals(source, state.displayed(source) { it })
        assertEquals(1, haptics.size)

        state.dragBy(2f)
        assertEquals(listOf(2L, 1L, 3L), state.displayed(source) { it })
        assertEquals(-21f, state.dragOffsetY, 0.01f)
        assertEquals(2, haptics.size)
    }

    @Test fun `movimento rapido atravessa varios itens e confirma a ordem ao soltar`() {
        state.start(1, source)
        state.dragBy(145f)
        assertEquals(listOf(2L, 3L, 1L), state.displayed(source) { it })
        assertTrue(state.end(source))
        assertEquals(listOf(listOf(2L, 3L, 1L)), committed)
        assertNull(state.draggedId)
        // Mantém a ordem otimista até o repositório devolver a nova ordem.
        assertEquals(listOf(2L, 3L, 1L), state.displayed(source) { it })
        assertEquals(listOf(2L, 3L, 1L), state.displayed(listOf(2L, 3L, 1L)) { it })
        assertEquals(source, state.displayed(source) { it })
    }

    @Test fun `subir troca com o anterior e cancelar descarta a ordem`() {
        state.start(3, source)
        state.dragBy(-39f)
        assertEquals(listOf(1L, 3L, 2L), state.displayed(source) { it })
        state.cancel()
        assertEquals(source, state.displayed(source) { it })
        assertTrue(committed.isEmpty())
    }

    @Test fun `arraste permanece estritamente contido dentro dos limites da divisao`() {
        // Primeiro item não pode ultrapassar o topo da divisão.
        state.start(1, source)
        state.dragBy(-120f)
        assertEquals(0f, state.dragOffsetY, 0.01f)
        assertEquals(source, state.displayed(source) { it })

        // Excesso para baixo atravessa até a última posição e trava em 0f (base da divisão).
        state.dragBy(500f)
        assertEquals(listOf(2L, 3L, 1L), state.displayed(source) { it })
        assertEquals(0f, state.dragOffsetY, 0.01f)
        state.cancel()

        // Último item não pode ultrapassar a base da divisão.
        state.start(3, source)
        state.dragBy(150f)
        assertEquals(0f, state.dragOffsetY, 0.01f)
        assertEquals(source, state.displayed(source) { it })

        // Excesso para cima atravessa até a primeira posição e trava em 0f (topo da divisão).
        state.dragBy(-500f)
        assertEquals(listOf(3L, 1L, 2L), state.displayed(source) { it })
        assertEquals(0f, state.dragOffsetY, 0.01f)
        state.cancel()
    }

    @Test fun `passar do limite e voltar mantem o item no mesmo ponto do dedo`() {
        state.start(1, source)
        state.dragBy(-120f)
        // O dedo ainda está 20 px acima do ponto inicial: o item segue encostado no topo.
        state.dragBy(100f)
        assertEquals(0f, state.dragOffsetY, 0.01f)
        state.dragBy(30f)
        assertEquals(10f, state.dragOffsetY, 0.01f)
    }

    /** No treino só o cabeçalho sai na mão: ele vai do topo do primeiro lugar à base do último, e não além. */
    @Test fun `parte menor que o item fica entre o topo e a base do conteiner`() {
        source.forEach { state.onDraggedPartMeasured(it, 40) }
        fun top() = state.topOf(3, state.currentOrder) + state.dragOffsetY
        state.start(3, source)
        assertEquals(160f, top(), 0.01f)
        state.dragBy(70f)
        assertEquals("segue o dedo dentro do próprio lugar", 230f, top(), 0.01f)
        state.dragBy(200f)
        assertEquals("para com a base no fim do contêiner", 300f - 40f, top(), 0.01f)
        assertEquals(source, state.currentOrder)
        // O excesso não se perde: o item volta a andar quando o dedo retorna ao mesmo ponto.
        state.dragBy(-170f)
        assertEquals(260f, top(), 0.01f)
        state.dragBy(-60f)
        assertEquals(200f, top(), 0.01f)
        state.dragBy(-900f)
        assertEquals("para no topo", 0f, top(), 0.01f)
        assertEquals(listOf(3L, 1L, 2L), state.currentOrder)
    }

    @Test fun `soltar na mesma posicao nao grava e lista unica nao arrasta`() {
        state.start(2, source)
        state.dragBy(10f)
        assertFalse(state.end(source))
        state.start(1, listOf(1L))
        assertNull(state.draggedId)
        assertTrue(committed.isEmpty())
    }

    @Test fun `falha na gravacao volta para a ordem persistida`() {
        state.start(1, source)
        state.dragBy(60f)
        state.end(source)
        state.clearPending()
        assertEquals(source, state.displayed(source) { it })
    }

    @Test fun `autoscroll compartilhado acelera nas bordas e respeita permissoes de direcao`() {
        val down = ExerciseReorderDefaults.computeEdgeAutoscrollSpeed(
            draggedTop = 700f,
            bottomProbeY = 780f,
            viewportStart = 0f,
            viewportEnd = 800f,
            edgeZone = 80f,
            minSpeed = 200f,
            maxSpeed = 1000f,
            allowDown = true,
            allowUp = false,
            canScrollForward = true,
            canScrollBackward = true,
        )
        assertTrue(down > 200f)

        val blockedDown = ExerciseReorderDefaults.computeEdgeAutoscrollSpeed(
            draggedTop = 700f,
            bottomProbeY = 780f,
            viewportStart = 0f,
            viewportEnd = 800f,
            edgeZone = 80f,
            minSpeed = 200f,
            maxSpeed = 1000f,
            allowDown = true,
            allowUp = false,
            canScrollForward = false,
            canScrollBackward = true,
        )
        assertEquals(0f, blockedDown, 0.01f)

        val up = ExerciseReorderDefaults.computeEdgeAutoscrollSpeed(
            draggedTop = 20f,
            bottomProbeY = 90f,
            viewportStart = 0f,
            viewportEnd = 800f,
            edgeZone = 80f,
            minSpeed = 200f,
            maxSpeed = 1000f,
            allowDown = false,
            allowUp = true,
            canScrollForward = true,
            canScrollBackward = true,
        )
        assertTrue(up < -200f)

        val middle = ExerciseReorderDefaults.computeEdgeAutoscrollSpeed(
            draggedTop = 300f,
            bottomProbeY = 380f,
            viewportStart = 0f,
            viewportEnd = 800f,
            edgeZone = 80f,
            minSpeed = 200f,
            maxSpeed = 1000f,
            allowDown = true,
            allowUp = true,
            canScrollForward = true,
            canScrollBackward = true,
        )
        assertEquals(0f, middle, 0.01f)
    }
}
