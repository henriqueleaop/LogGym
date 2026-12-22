package com.loggym.ui.session

import androidx.compose.runtime.BroadcastFrameClock
import androidx.compose.ui.unit.Density
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Medidas em px com densidade 1: aberto = 12 + conteúdo + 12; recolhido = 4 + cabeçalho + 4. */
class SessionReorderMotionTest {
    private val clock = BroadcastFrameClock()
    private val scope = CoroutineScope(Dispatchers.Unconfined + Job() + clock)
    private val motion = SessionReorderMotion(Density(1f), scope)
    private val order = listOf(1L, 2L, 3L)
    private var now = 0L

    init { order.forEach { motion.onMeasured(it, header = 52, body = 200, dragging = false) } }

    @After fun close() = scope.cancel()

    private fun frame(millis: Long = 16) { now += millis * 1_000_000; clock.sendFrame(now) }
    private fun finish() = repeat(40) { frame() }

    @Test fun `recolher mantem o cabecalho escolhido parado e a altura da area`() {
        val before = motion.headerTop(3, order)
        val height = order.sumOf(motion::heightOf)
        assertEquals(276 * 2 + 12f, before, 0.01f)

        motion.collapse(3, order)
        repeat(20) {
            frame()
            assertEquals(before, motion.headerTop(3, order), 0.01f)
            assertEquals(height, motion.containerHeight(order.sumOf(motion::heightOf)))
        }
        assertEquals(0f, motion.progress, 0.01f)
        assertEquals(60, motion.heightOf(1))
        // O grupo recolhido fica junto do dedo, não no topo da área.
        assertEquals(before - 4 - 120, motion.lead, 0.01f)
    }

    @Test fun `abrir parte de onde o item foi solto e termina na altura pedida`() {
        motion.collapse(3, order); finish()
        val moved = listOf(3L, 1L, 2L)
        val dropped = motion.headerTop(3, moved)
        var scrolled = 0f
        // Rolagem livre: a área anda junto e o item não sai do lugar na tela.
        motion.expand(3, moved, targetTop = dropped) { scrolled = it; it }
        assertEquals(dropped, motion.headerTop(3, moved) - scrolled, 0.5f)
        finish()
        assertEquals(1f, motion.progress, 0.01f)
        assertEquals(0f, motion.lead, 0.01f)
        assertEquals(dropped, motion.headerTop(3, moved) - scrolled, 0.5f)
    }

    @Test fun `sem rolagem disponivel o item desliza ate o lugar sem salto`() {
        motion.collapse(3, order); finish()
        val moved = listOf(3L, 1L, 2L)
        var previous = motion.headerTop(3, moved)
        motion.expand(3, moved, targetTop = previous) { 0f }
        assertEquals(previous, motion.headerTop(3, moved), 0.01f)
        repeat(30) {
            frame()
            val top = motion.headerTop(3, moved)
            assertTrue("sobe sem voltar nem saltar: $previous -> $top", top <= previous + 0.01f && previous - top < 100f)
            previous = top
        }
        assertEquals(12f, previous, 0.01f)
    }

    @Test fun `pegar outro exercicio enquanto os cards abrem nao causa salto`() {
        motion.collapse(3, order); finish()
        motion.expand(3, order, targetTop = motion.headerTop(3, order)) { 0f }
        repeat(5) { frame() }
        val before = motion.headerTop(2, order)
        assertTrue(motion.progress in 0.01f..0.99f)
        motion.collapse(2, order)
        assertEquals(before, motion.headerTop(2, order), 0.01f)
        finish()
        assertEquals(before, motion.headerTop(2, order), 0.01f)
        assertEquals(0f, motion.progress, 0.01f)
    }
}
