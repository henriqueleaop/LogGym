package com.loggym.ui.exercises.picker

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.loggym.domain.model.TraitKind
import com.loggym.domain.model.VariationTrait
import com.loggym.domain.model.VariationTrait.*
import kotlin.math.cos
import kotlin.math.sin

/** UX-FB-60: características que um desenho explica melhor que o nome. */
internal val TraitKind.hasSketch: Boolean get() = this == TraitKind.ELBOW || this == TraitKind.GRIP || this == TraitKind.HANDLE || this == TraitKind.FEET || this == TraitKind.STANCE

/** Sem [trait], guarda o lugar. As duas mãos da orientação da pegada pedem mais largura. */
@Composable
internal fun TraitSketch(kind: TraitKind, trait: VariationTrait?) =
    if (kind == TraitKind.GRIP) SketchCanvas(width = 52.dp, height = 90) { if (trait != null) grip(trait) }
    else SketchCanvas { if (trait != null) draw(trait) }

/** O que muda de uma opção para outra fica na cor principal. */
private fun Sketch.draw(trait: VariationTrait) { when (trait) {
    ELBOW_TUCKED -> elbows(12.0); ELBOW_MID -> elbows(45.0); ELBOW_FLARED -> elbows(80.0)
    FEET_HIGH -> platform(18); FEET_CENTERED -> platform(38); FEET_LOW -> platform(58)
    FEET_CLOSE -> stance(8); STANCE_HIP -> stance(17); STANCE_SHOULDER -> stance(27); FEET_APART -> stance(40)
    SINGLE_HANDLE -> { hook(); stirrup(50, 20, 24) }
    SWIVEL_HANDLE -> { hook(); stirrup(50, 20, 24); ring(50, 82, 11, base) }
    STRAP_HANDLE -> { hook(); arc(30, 22, 40, 66, 0f, 360f) }
    TRIANGLE -> { hook(); path(base, thin, 50, 20, 22, 62); path(base, thin, 50, 20, 78, 62); line(22, 62, 22, 90); line(78, 62, 78, 90); line(22, 62, 78, 62, base, thin) }
    STRAIGHT_BAR -> { hook(); line(50, 20, 50, 50, base, thin); line(20, 55, 80, 55) }
    LONG_BAR -> { hook(); line(50, 20, 50, 50, base, thin); line(5, 55, 95, 55) }
    ANGLED_BAR -> { hook(); line(50, 20, 50, 45, base, thin); path(line, thick, 5, 68, 24, 48, 76, 48, 95, 68) }
    W_BAR -> { hook(); line(50, 20, 50, 45, base, thin); path(line, thick, 6, 48, 24, 62, 40, 46, 60, 46, 76, 62, 94, 48) }
    V_BAR -> { hook(); path(line, thick, 20, 72, 50, 28, 80, 72) }
    NEUTRAL_BAR -> { hook(); line(50, 20, 50, 42, base, thin); line(14, 45, 86, 45, base, thin); line(14, 45, 14, 78); line(86, 45, 86, 78) }
    MULTI_BAR -> { hook(); line(50, 20, 50, 42, base, thin); line(5, 45, 95, 45, base, thin); listOf(20, 50, 80).forEach { line(it, 45, it, 74) } }
    ROPE -> { hook(); line(50, 20, 28, 78); line(50, 20, 72, 78); dot(26, 84, 9); dot(74, 84, 9) }
    SINGLE_ROPE -> { hook(); line(50, 20, 50, 78); dot(50, 84, 9) }
    HANDLE_PAIR -> { stirrup(25, 20, 18); stirrup(75, 20, 18); ring(25, 12, 6, base); ring(75, 12, 6, base) }
    RING -> { line(50, 5, 50, 32, base, thin); ring(50, 60, 27, width = thick) }
    CUFF, ANKLE_STRAP -> { hook(); line(50, 20, 50, 42, base, thin); box(20, 46, 60, 30, line, thick) }
    // Presos ao braço da máquina, sem mosquetão.
    FIXED_HANDLE -> { line(20, 8, 20, 92, base, 8f); line(20, 46, 66, 46, base, thin); line(66, 26, 66, 72, width = 12f) }
    PAD -> { line(20, 8, 20, 92, base, 8f); line(20, 50, 44, 50, base, thin); box(44, 22, 34, 56, radius = 12f) }
    else -> Unit
} }

/** O mosquetão, em cima. */
private fun Sketch.hook() = ring(50, 12, 7, base)

/** De costas: só o braço, do ombro ao cotovelo, muda de lugar. */
private fun Sketch.elbows(degrees: Double) {
    dot(50, 14, 10, base); box(37, 30, 26, 56, base, thin)
    val angle = Math.toRadians(degrees); val x = (34 * sin(angle)).toInt(); val y = (34 * cos(angle)).toInt()
    line(35, 35, 35 - x, 35 + y); line(65, 35, 65 + x, 35 + y); dot(35 - x, 35 + y, 8); dot(65 + x, 35 + y, 8)
}

/**
 * As duas mãos à frente, vistas pela própria pessoa, em 130 por 90. Com a palma para baixo aparece o dorso; com a palma para cima, os
 * dedos fechados e o polegar para fora; na neutra, as mãos ficam de lado, com o polegar em cima.
 */
private fun Sketch.grip(trait: VariationTrait) { when (trait) {
    PRONATED -> { bar(); mirrored(65) { arm(34); back(34) } }
    SEMI_PRONATED -> mirrored(65) { arm(31); turned(-45f, 31, 40) { line(3, 34, 59, 34, base, 7f); back(31) } }
    NEUTRAL -> mirrored(65) { side(35) }
    SEMI_SUPINATED -> mirrored(65) { arm(31); turned(45f, 31, 40) { line(5, 34, 57, 34, base, 7f); palm(31) } }
    SUPINATED -> { bar(); mirrored(65) { arm(34); palm(34) } }
    MIXED -> { bar(); arm(34); back(34); other(65) { arm(34); palm(34) } }
    ROTATING -> { shrunk(0.82f, 65, 90) { mirrored(65) { side(35) } }; arc(22, 4, 86, 30, 200f, 140f, base, 5f); path(base, 5f, 107, 5, 105, 14, 95, 14) }
    else -> Unit
} }

private fun Sketch.bar() = line(4, 34, 126, 34, base, 7f)
private fun Sketch.arm(x: Int) = line(x, 96, x, 62, base, 18f)
private fun Sketch.back(x: Int) { box(x - 18, 18, 36, 42, radius = 13f); line(x + 14, 44, x + 23, 31, width = 11f); cut(x - 7, 21, x - 7, 30); cut(x + 2, 21, x + 2, 30) }
private fun Sketch.palm(x: Int) {
    box(x - 18, 20, 36, 42, radius = 11f); line(x - 14, 52, x - 24, 35, width = 10f)
    listOf(-9, 0, 9).forEach { cut(x + it, 16, x + it, 43) }; cut(x - 9, 47, x + 18, 47)
}
private fun Sketch.side(x: Int) {
    line(x, 5, x, 40, base, 7f); arm(x); box(x - 15, 20, 27, 42, radius = 12f)
    listOf(32, 42, 52).forEach { cut(x - 3, it, x + 20, it) }
    cut(x - 2, 22, x + 9, 13, 13f); line(x - 3, 24, x + 9, 14)
}

private fun Sketch.foot(x: Int, y: Int, color: Color = line) = box(x - 6, y, 12, 26, color)
private fun Sketch.platform(y: Int) { box(14, 8, 72, 84, base, thin); foot(37, y); foot(63, y) }
private fun Sketch.stance(half: Int) { line(6, 80, 94, 80, base, thin); foot(50 - half, 42); foot(50 + half, 42) }
/** Manopla em estribo: o que a mão segura é a barra de baixo. */
private fun Sketch.stirrup(x: Int, top: Int, half: Int) { path(base, thin, x - half, 80, x, top, x + half, 80); line(x - half, 82, x + half, 82) }
