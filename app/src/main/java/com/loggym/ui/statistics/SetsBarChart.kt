package com.loggym.ui.statistics

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.loggym.R
import com.loggym.domain.logic.ExerciseProgress
import com.loggym.domain.logic.MuscleWeek
import com.loggym.ui.components.ChartCallout
import java.math.BigDecimal
import kotlin.math.roundToInt

/**
 * Colunas de séries. Tocar em uma mostra os valores dela em cima do gráfico; tocar de novo, ou fora das colunas, fecha.
 * O traço é a meta da semana. O TalkBack lê os valores de todas.
 */
@Composable
internal fun SetsBarChart(columns: List<MuscleWeek>, selected: Int?, onSelect: (Int?) -> Unit, label: (MuscleWeek) -> String,
    name: @Composable (MuscleWeek) -> String, idle: @Composable () -> Unit) {
    val max = columns.maxOf { maxOf(it.sets.total, it.planned ?: BigDecimal.ZERO) }.toDouble()
    val ticks = remember(max) { ExerciseProgress.ticks(0.0, max) }
    val spoken = columns.map { column ->
        name(column) + ": " + stringResource(R.string.muscles_split, average(column.sets.direct), average(column.sets.indirect)) +
            (column.planned?.let { " · " + stringResource(R.string.muscles_plan_value, average(it)) } ?: "")
    }.joinToString(". ")
    val color = MaterialTheme.colorScheme.primary
    val grid = MaterialTheme.colorScheme.outlineVariant
    val ink = MaterialTheme.colorScheme.onSurfaceVariant
    val mark = MaterialTheme.colorScheme.onSurface
    val style = MaterialTheme.typography.labelSmall.copy(color = ink)
    val measurer = rememberTextMeasurer()
    val tickLabels = remember(ticks, style) { ticks.map { measurer.measure(average(BigDecimal.valueOf(it)), style) } }
    val dates = remember(columns, style) { listOf(columns.first(), columns.last()).map { measurer.measure(label(it), style) } }
    val gutter = tickLabels.maxOf { it.size.width }
    val dateHeight = dates.maxOf { it.size.height }
    val left = gutter + with(LocalDensity.current) { 8.dp.toPx() }
    val current by rememberUpdatedState(selected)
    val select by rememberUpdatedState(onSelect)
    val open = selected?.takeIf { it in columns.indices }

    Column {
        ChartCallout(open?.let { index -> { width -> left + (width - left) / columns.size * (index + 0.5f) } }, lines = 2, idle = idle) {
            open?.let { columns[it] }?.let { column ->
                Text(name(column), style = MaterialTheme.typography.labelMedium)
                SetsValues(column.sets, column.planned)
            }
        }
        Canvas(Modifier.fillMaxWidth().height(160.dp).testTag("muscle-weeks-chart").semantics { contentDescription = spoken }
            .pointerInput(columns, left) {
                detectTapGestures { tap ->
                    val index = ((tap.x - left) / (size.width - left) * columns.size).toInt()
                    select(index.takeIf { tap.x >= left && it in columns.indices && it != current })
                }
            }) {
            val top = 8.dp.toPx()
            val bottom = size.height - dateHeight - 6.dp.toPx()
            fun y(value: Double) = (bottom - value / ticks.last() * (bottom - top)).toFloat()
            ticks.forEachIndexed { index, tick ->
                drawLine(grid, Offset(left, y(tick)), Offset(size.width, y(tick)), 1.dp.toPx())
                drawText(tickLabels[index], topLeft = Offset((gutter - tickLabels[index].size.width).toFloat(), y(tick) - tickLabels[index].size.height / 2f))
            }
            val slot = (size.width - left) / columns.size
            // Poucas colunas não se alargam até virar blocos.
            val width = minOf(slot * 0.7f, 32.dp.toPx())
            val radius = CornerRadius(3.dp.toPx())
            columns.forEachIndexed { index, column ->
                val x = left + slot * index + (slot - width) / 2
                val split = y(column.sets.direct.toDouble()).roundToInt().toFloat().coerceAtMost(bottom)
                val end = y(column.sets.total.toDouble())
                if (index == open) drawLine(ink, Offset(x + width / 2, 0f), Offset(x + width / 2, end), 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx())))
                // A escolhida mantém a cor; as outras recuam.
                composedBar(if (open == null || index == open) color else color.copy(alpha = 0.4f),
                    Rect(x, split, x + width, bottom), Rect(x, end, x + width, split), radius)
                // O traço ocupa quase toda a faixa da coluna: em semanas seguidas ele mostra o degrau quando a meta mudou.
                column.planned?.takeIf { it.signum() > 0 }?.let { planned ->
                    drawLine(mark, Offset(left + slot * index + 1.dp.toPx(), y(planned.toDouble())), Offset(left + slot * (index + 1) - 1.dp.toPx(), y(planned.toDouble())), 2.dp.toPx())
                }
            }
            drawText(dates[0], topLeft = Offset(left, size.height - dateHeight))
            if (columns.size > 1) drawText(dates[1], topLeft = Offset(size.width - dates[1].size.width, size.height - dateHeight))
        }
    }
}
