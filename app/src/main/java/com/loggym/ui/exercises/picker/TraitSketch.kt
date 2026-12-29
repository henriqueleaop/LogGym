package com.loggym.ui.exercises.picker

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.loggym.domain.model.TraitKind
import com.loggym.domain.model.VariationTrait
import com.loggym.domain.model.VariationTrait.*
import kotlin.math.cos
import kotlin.math.sin

/** UX-FB-60: características que um desenho explica melhor que o nome. */
internal val TraitKind.hasSketch: Boolean get() = this == TraitKind.ELBOW || this == TraitKind.GRIP || this == TraitKind.HANDLE || this == TraitKind.FEET || this == TraitKind.STANCE

/** Esquema próprio, em linhas. Só ilustra o texto ao lado, por isso o leitor de tela não o anuncia; sem desenho, guarda o lugar. */
@Composable
internal fun TraitSketch(trait: VariationTrait?, modifier: Modifier = Modifier) {
    val line = MaterialTheme.colorScheme.primary; val base = MaterialTheme.colorScheme.outline
    Canvas(modifier.size(36.dp)) { if (trait != null) Sketch(this, line, base).draw(trait) }
}

/** Coordenadas de 0 a 100. [line] é o que muda de uma opção para outra; [base], o resto. */
private class Sketch(private val scope: DrawScope, private val line: Color, private val base: Color) {
    private val unit = scope.size.minDimension / 100
    private val thick = 9f; private val thin = 6f

    private fun line(x1: Int, y1: Int, x2: Int, y2: Int, color: Color = line, width: Float = thick) =
        scope.drawLine(color, Offset(x1 * unit, y1 * unit), Offset(x2 * unit, y2 * unit), width * unit, StrokeCap.Round)
    private fun path(color: Color, width: Float, vararg points: Int) = points.toList().chunked(2).zipWithNext { (x1, y1), (x2, y2) -> line(x1, y1, x2, y2, color, width) }
    private fun dot(x: Int, y: Int, radius: Int, color: Color = line) = scope.drawCircle(color, radius * unit, Offset(x * unit, y * unit))
    private fun ring(x: Int, y: Int, radius: Int, color: Color = line, width: Float = thin) = scope.drawCircle(color, radius * unit, Offset(x * unit, y * unit), style = Stroke(width * unit))
    private fun box(x: Int, y: Int, width: Int, height: Int, color: Color, stroke: Float? = null) = scope.drawRoundRect(color, Offset(x * unit, y * unit), Size(width * unit, height * unit),
        CornerRadius(minOf(width, height) / 2f * unit), style = stroke?.let { Stroke(it * unit) } ?: androidx.compose.ui.graphics.drawscope.Fill)
    /** O mosquetão, em cima. */
    private fun hook() = ring(50, 12, 7, base)

    fun draw(trait: VariationTrait) { when (trait) {
        ELBOW_TUCKED -> elbows(12.0); ELBOW_MID -> elbows(45.0); ELBOW_FLARED -> elbows(80.0)
        // As duas mãos à frente, vistas pela própria pessoa: a ponta marcada é o polegar.
        PRONATED -> hands(0.0); SEMI_PRONATED -> hands(45.0); NEUTRAL -> hands(90.0); SEMI_SUPINATED -> hands(135.0); SUPINATED -> hands(180.0)
        MIXED -> { hand(28, 0.0, 1); hand(72, 180.0, -1) }
        ROTATING -> { hands(90.0); scope.drawArc(base, 200f, 140f, false, Offset(12 * unit, 4 * unit), Size(76 * unit, 40 * unit), style = Stroke(thin * unit, cap = StrokeCap.Round)) }
        FEET_HIGH -> plate(18); FEET_CENTERED -> plate(38); FEET_LOW -> plate(58)
        FEET_CLOSE -> stance(8); STANCE_HIP -> stance(17); STANCE_SHOULDER -> stance(27); FEET_APART -> stance(40)
        SINGLE_HANDLE -> { hook(); stirrup(50, 20, 24) }
        SWIVEL_HANDLE -> { hook(); stirrup(50, 20, 24); ring(50, 82, 11, base) }
        STRAP_HANDLE -> { hook(); scope.drawArc(line, 0f, 360f, false, Offset(30 * unit, 22 * unit), Size(40 * unit, 66 * unit), style = Stroke(thick * unit)) }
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
        else -> Unit
    } }

    /** De costas: só o braço, do ombro ao cotovelo, muda de lugar. */
    private fun elbows(degrees: Double) {
        dot(50, 14, 10, base); box(37, 30, 26, 56, base, thin)
        val angle = Math.toRadians(degrees); val x = (34 * sin(angle)).toInt(); val y = (34 * cos(angle)).toInt()
        line(35, 35, 35 - x, 35 + y); line(65, 35, 65 + x, 35 + y); dot(35 - x, 35 + y, 8); dot(65 + x, 35 + y, 8)
    }
    private fun hands(degrees: Double) { hand(28, degrees, 1); hand(72, degrees, -1) }
    /** [degrees] é para onde aponta o polegar: 0 para dentro, 90 para cima e 180 para fora. */
    private fun hand(x: Int, degrees: Double, inward: Int) {
        val angle = Math.toRadians(degrees); val dx = (17 * cos(angle)).toInt() * inward; val dy = (17 * sin(angle)).toInt()
        line(x, 50, x, 88, base, thin); line(x - dx, 40 + dy, x + dx, 40 - dy); dot(x + dx, 40 - dy, 8)
    }
    private fun foot(x: Int, y: Int, color: Color = line) = box(x - 6, y, 12, 26, color)
    private fun plate(y: Int) { box(14, 8, 72, 84, base, thin); foot(37, y); foot(63, y) }
    private fun stance(half: Int) { line(6, 80, 94, 80, base, thin); foot(50 - half, 42); foot(50 + half, 42) }
    /** Manopla em estribo: o que a mão segura é a barra de baixo. */
    private fun stirrup(x: Int, top: Int, half: Int) { path(base, thin, x - half, 80, x, top, x + half, 80); line(x - half, 82, x + half, 82) }
}
