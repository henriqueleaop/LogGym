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

    @Test fun `sem contencao o item segue o dedo alem do primeiro e do ultimo lugar`() {
        val free = ExerciseReorderState(onCommit = { committed += it }, containToBounds = false)
            .apply { onMeasured(1, 100); onMeasured(2, 60); onMeasured(3, 140) }
        free.start(3, source)
        free.dragBy(-260f)
        assertEquals(listOf(3L, 1L, 2L), free.displayed(source) { it })
        assertEquals(-100f, free.dragOffsetY, 0.01f)
        free.dragBy(560f)
        assertEquals(source, free.displayed(source) { it })
        assertEquals(300f, free.dragOffsetY, 0.01f)
    }

    @Test fun `card que recolhe durante o arraste nao tira o item do dedo`() {
        val drawn = mutableMapOf(1L to 300, 2L to 300, 3L to 300)
        val folding = ExerciseReorderState(onCommit = {}, containToBounds = false, swapHeightOf = { 60 }, layoutHeightOf = drawn::getValue)
        folding.start(3, source)
        folding.dragBy(-90f)
        val order = folding.displayed(source) { it }
        assertEquals(listOf(1L, 3L, 2L), order)
        // Posição na tela a partir do lugar de origem: sempre o que o dedo andou.
        fun travelled() = order.takeWhile { it != 3L }.sumOf(drawn::getValue) + folding.dragOffsetY -
            source.takeWhile { it != 3L }.sumOf(drawn::getValue)
        assertEquals(-90f, travelled(), 0.01f)
        drawn[1] = 140; drawn[2] = 60
        assertEquals(-90f, travelled(), 0.01f)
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
