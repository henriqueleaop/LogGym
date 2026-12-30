package com.loggym.ui.exercises.picker

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Desenho próprio de uma opção. Só ilustra o texto ao lado, por isso o leitor de tela não o anuncia. A altura vai de 0 a [height], e a
 * largura acompanha a proporção de [width] por [size].
 */
@Composable
internal fun SketchCanvas(modifier: Modifier = Modifier, width: Dp = 36.dp, size: Dp = 36.dp, height: Int = 100, draw: Sketch.() -> Unit) {
    val line = MaterialTheme.colorScheme.primary; val base = MaterialTheme.colorScheme.outline
    // Em camada própria, [Sketch.cut] mostra o fundo que houver, seja menu, diálogo ou cartão.
    Canvas(modifier.size(width, size).graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }) { Sketch(this, line, base, height).draw() }
}

/** [line] é o que diferencia uma opção da outra; [base], o resto. */
internal class Sketch(private val scope: DrawScope, val line: Color, val base: Color, height: Int) {
    private val unit = scope.size.height / height
    val thick = 9f; val thin = 6f

    private fun at(x: Float, y: Float) = Offset(x * unit, y * unit)

    fun line(x1: Int, y1: Int, x2: Int, y2: Int, color: Color = line, width: Float = thick) =
        scope.drawLine(color, at(x1.toFloat(), y1.toFloat()), at(x2.toFloat(), y2.toFloat()), width * unit, StrokeCap.Round)
    /** Risco vazado, que separa partes da mesma cor. */
    fun cut(x1: Int, y1: Int, x2: Int, y2: Int, width: Float = 2.8f) =
        scope.drawLine(Color.Black, at(x1.toFloat(), y1.toFloat()), at(x2.toFloat(), y2.toFloat()), width * unit, StrokeCap.Round, blendMode = BlendMode.Clear)
    fun path(color: Color, width: Float, vararg points: Int) = points.toList().chunked(2).zipWithNext { (x1, y1), (x2, y2) -> line(x1, y1, x2, y2, color, width) }
    fun dot(x: Int, y: Int, radius: Int, color: Color = line) = scope.drawCircle(color, radius * unit, at(x.toFloat(), y.toFloat()))
    fun ring(x: Int, y: Int, radius: Int, color: Color = line, width: Float = thin) = scope.drawCircle(color, radius * unit, at(x.toFloat(), y.toFloat()), style = Stroke(width * unit))
    /** Sem [radius], as pontas são redondas; com [stroke], só o contorno. */
    fun box(x: Int, y: Int, width: Int, height: Int, color: Color = line, stroke: Float? = null, radius: Float = minOf(width, height) / 2f) =
        scope.drawRoundRect(color, at(x.toFloat(), y.toFloat()), Size(width * unit, height * unit), CornerRadius(radius * unit), style = stroke?.let { Stroke(it * unit) } ?: Fill)
    fun arc(x: Int, y: Int, width: Int, height: Int, start: Float, sweep: Float, color: Color = line, stroke: Float = thick) =
        scope.drawArc(color, start, sweep, false, at(x.toFloat(), y.toFloat()), Size(width * unit, height * unit), style = Stroke(stroke * unit, cap = StrokeCap.Round))
    /** Anilha vista de lado, com centro em ([x], [y]). */
    fun plate(x: Int, y: Int, height: Int, width: Int = 10) =
        scope.drawRoundRect(line, at(x - width / 2f, y - height / 2f), Size(width * unit, height * unit), CornerRadius(width / 2.4f * unit))

    fun turned(degrees: Float, x: Int, y: Int, draw: () -> Unit) = scope.rotate(degrees, at(x.toFloat(), y.toFloat())) { draw() }
    /** Repete [draw] espelhado do outro lado de [x]. */
    fun mirrored(x: Int, draw: () -> Unit) { draw(); other(x, draw) }
    fun other(x: Int, draw: () -> Unit) = scope.scale(-1f, 1f, at(x.toFloat(), 0f)) { draw() }
    fun shrunk(factor: Float, x: Int, y: Int, draw: () -> Unit) = scope.scale(factor, factor, at(x.toFloat(), y.toFloat())) { draw() }
}
