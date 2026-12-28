package com.loggym.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.loggym.ui.theme.LogGymSpacing

/** O assunto do desenho de uma tela vazia. */
enum class EmptyArt { STATISTICS, HISTORY, PLANS, WORKOUT, SEARCH }

/** Ação de uma tela vazia. */
class EmptyAction(val label: String, val enabled: Boolean = true, val onClick: () -> Unit)

/**
 * UX-FB-46: a tela inteira quando ainda não há nada para mostrar: desenho, título, uma frase e a ação que resolve. Ocupa o
 * espaço disponível, centralizada, e rola quando a fonte grande ou a tela deitada não deixam caber. Dentro de um cartão ou de
 * um filtro sem resultado, use [EmptyState].
 */
@Composable
fun EmptyScreen(art: EmptyArt, title: String, body: String, modifier: Modifier = Modifier, action: EmptyAction? = null, secondary: EmptyAction? = null) =
    BoxWithConstraints(modifier.fillMaxSize().testTag("empty-screen")) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = maxHeight).padding(horizontal = LogGymSpacing.section, vertical = LogGymSpacing.screen),
            verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            // Pouca altura para o tamanho da letra: o desenho cede espaço para o texto e o botão.
            EmptyArtwork(art, if (this@BoxWithConstraints.maxHeight / LocalDensity.current.fontScale < 360.dp) 88.dp else 144.dp)
            Spacer(Modifier.height(LogGymSpacing.section))
            Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
            Spacer(Modifier.height(LogGymSpacing.small))
            Text(body, Modifier.widthIn(max = 360.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            if (action != null) {
                Spacer(Modifier.height(LogGymSpacing.section))
                Button(action.onClick, Modifier.heightIn(min = LogGymSpacing.touchTarget).testTag("empty-action"), enabled = action.enabled) { Text(action.label, textAlign = TextAlign.Center) }
            }
            if (secondary != null) TextButton(secondary.onClick, Modifier.heightIn(min = LogGymSpacing.touchTarget), enabled = secondary.enabled) { Text(secondary.label, textAlign = TextAlign.Center) }
        }
    }

/** A versão curta, para um cartão, uma folha ou um filtro sem resultado. */
@Composable
fun EmptyState(message: String, modifier: Modifier = Modifier, art: EmptyArt = EmptyArt.HISTORY) =
    Column(modifier.fillMaxWidth().padding(vertical = LogGymSpacing.screen), verticalArrangement = Arrangement.spacedBy(LogGymSpacing.small),
        horizontalAlignment = Alignment.CenterHorizontally) {
        EmptyArtwork(art, 72.dp)
        Text(message, Modifier.widthIn(max = 360.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
    }

/** Só decoração: o texto ao lado diz tudo o que o leitor de tela precisa. */
@Composable
private fun EmptyArtwork(art: EmptyArt, size: Dp) {
    val strong = MaterialTheme.colorScheme.primary
    val soft = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
    val paper = MaterialTheme.colorScheme.surface
    val back = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
    Canvas(Modifier.size(size)) {
        drawCircle(back)
        // Desenhado numa grade de 96 e ampliado para o tamanho pedido.
        scale(this.size.width / GRID, Offset.Zero) {
            when (art) {
                EmptyArt.STATISTICS -> statistics(strong, soft, paper)
                EmptyArt.HISTORY -> history(strong, soft, paper)
                EmptyArt.PLANS -> plans(strong, soft, paper)
                EmptyArt.WORKOUT -> workout(strong, soft)
                EmptyArt.SEARCH -> search(strong, soft, paper)
            }
        }
    }
}

private const val GRID = 96f

private fun DrawScope.box(color: Color, x: Float, y: Float, width: Float, height: Float, radius: Float = 3f) =
    drawRoundRect(color, Offset(x, y), Size(width, height), CornerRadius(radius))

private fun DrawScope.line(color: Color, fromX: Float, fromY: Float, toX: Float, toY: Float, width: Float = 3f) =
    drawLine(color, Offset(fromX, fromY), Offset(toX, toY), width, StrokeCap.Round)

/** Colunas que crescem e a linha da evolução. */
private fun DrawScope.statistics(strong: Color, soft: Color, paper: Color) {
    box(paper, 20f, 22f, 56f, 52f, 6f)
    listOf(27f to 14f, 39f to 20f, 51f to 27f).forEach { (x, height) -> box(soft, x, 67f - height, 8f, height, 2f) }
    box(strong, 63f, 33f, 8f, 34f, 2f)
    line(strong, 31f, 45f, 43f, 38f, 2.5f); line(strong, 43f, 38f, 55f, 31f, 2.5f)
    listOf(31f to 45f, 43f to 38f, 55f to 31f).forEach { (x, y) -> drawCircle(strong, 2.6f, Offset(x, y)) }
}

/** Um mês com o primeiro dia marcado. */
private fun DrawScope.history(strong: Color, soft: Color, paper: Color) {
    box(paper, 22f, 24f, 52f, 50f, 6f)
    box(strong, 22f, 24f, 52f, 12f, 6f); drawRect(strong, Offset(22f, 30f), Size(52f, 6f))
    line(strong, 34f, 19f, 34f, 27f); line(strong, 62f, 19f, 62f, 27f)
    for (row in 0..2) for (column in 0..3) if (row != 1 || column != 2) drawCircle(soft, 3f, Offset(31f + column * 11.3f, 44f + row * 10f))
    drawCircle(strong, 5.5f, Offset(31f + 2 * 11.3f, 54f))
}

/** Uma ficha com os exercícios em lista. */
private fun DrawScope.plans(strong: Color, soft: Color, paper: Color) {
    box(soft, 32f, 20f, 40f, 50f, 6f); box(paper, 25f, 26f, 42f, 50f, 6f)
    listOf(37f, 50f, 63f).forEachIndexed { index, y ->
        box(if (index == 0) strong else soft, 31f, y - 4f, 8f, 8f, 2f)
        line(if (index == 0) strong else soft, 45f, y, if (index == 1) 56f else 60f, y)
    }
}

/** Um halter. */
private fun DrawScope.workout(strong: Color, soft: Color) {
    line(soft, 20f, 48f, 76f, 48f, 5f)
    box(strong, 28f, 31f, 8f, 34f); box(strong, 60f, 31f, 8f, 34f)
    box(soft, 20f, 38f, 6f, 20f, 2f); box(soft, 70f, 38f, 6f, 20f, 2f)
}

private fun DrawScope.search(strong: Color, soft: Color, paper: Color) {
    drawCircle(paper, 17f, Offset(43f, 43f)); drawCircle(strong, 17f, Offset(43f, 43f), style = Stroke(4f))
    line(strong, 56f, 56f, 70f, 70f, 6f); line(soft, 36f, 43f, 50f, 43f)
}
