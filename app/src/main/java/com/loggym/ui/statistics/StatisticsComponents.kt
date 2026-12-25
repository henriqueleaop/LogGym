package com.loggym.ui.statistics

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.loggym.R
import com.loggym.domain.logic.SessionMetrics
import com.loggym.domain.logic.StatisticsWindow
import com.loggym.ui.components.LegendItem
import com.loggym.ui.components.LogGymCardDefaults
import com.loggym.ui.theme.LogGymSpacing
import java.math.BigDecimal
import java.time.LocalDate
import java.time.temporal.ChronoUnit

@Composable
internal fun StatisticsCard(title: String?, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    OutlinedCard(modifier.fillMaxWidth(), colors = LogGymCardDefaults.colors()) {
        Column(Modifier.padding(LogGymSpacing.screen), verticalArrangement = Arrangement.spacedBy(LogGymSpacing.small)) {
            if (title != null) Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            content()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun <T> ChoiceChips(options: List<Pair<T, String>>, selected: T, tag: String, onSelect: (T) -> Unit) {
    FlowRow(Modifier.testTag(tag), horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.small)) {
        options.forEach { (value, label) -> FilterChip(value == selected, { onSelect(value) }, label = { Text(label) }) }
    }
}

@Composable
internal fun WindowChips(selected: StatisticsWindow, onSelect: (StatisticsWindow) -> Unit) =
    ChoiceChips(StatisticsWindow.entries.map { it to stringResource(R.string.statistics_window_days, it.days) }, selected, "statistics-window", onSelect)

@Composable
internal fun Hint(text: String, modifier: Modifier = Modifier) =
    Text(text, modifier, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

/**
 * Barra horizontal: a parte cheia, a parte clara com contorno e o traço da referência. É só reforço visual: quem usa
 * escreve os mesmos valores em texto.
 */
@Composable
internal fun StatisticsBar(full: Float, light: Float, mark: Float?, max: Float, modifier: Modifier = Modifier) {
    val color = MaterialTheme.colorScheme.primary
    val track = MaterialTheme.colorScheme.surfaceVariant
    val ink = MaterialTheme.colorScheme.onSurface
    Canvas(modifier.fillMaxWidth().height(14.dp)) {
        val inset = 2.dp.toPx()
        val area = Size(size.width, size.height - 2 * inset)
        val radius = CornerRadius(3.dp.toPx())
        drawRoundRect(track, Offset(0f, inset), area, radius)
        if (max <= 0f) return@Canvas
        fun x(value: Float) = (value / max).coerceIn(0f, 1f) * size.width
        if (full > 0f) drawRoundRect(color, Offset(0f, inset), Size(x(full), area.height), radius)
        if (light > 0f) lightPart(color, Offset(x(full), inset), Size(x(full + light) - x(full), area.height), radius)
        if (mark != null && mark > 0f) {
            val at = x(mark).coerceIn(1.dp.toPx(), size.width - 1.dp.toPx())
            drawLine(ink, Offset(at, 0f), Offset(at, size.height), 2.dp.toPx())
        }
    }
}

/** Indiretas: tom claro com contorno, para não depender só da cor. */
internal fun DrawScope.lightPart(color: androidx.compose.ui.graphics.Color, topLeft: Offset, size: Size, radius: CornerRadius) {
    val stroke = 1.dp.toPx()
    drawRoundRect(color.copy(alpha = 0.25f), topLeft, size, radius)
    if (size.width > 2 * stroke && size.height > 2 * stroke) drawRoundRect(color, topLeft + Offset(stroke / 2, stroke / 2),
        Size(size.width - stroke, size.height - stroke), radius, Stroke(stroke))
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MuscleLegend(withPlan: Boolean) {
    val color = MaterialTheme.colorScheme.primary
    val shape = RoundedCornerShape(2.dp)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.medium), verticalArrangement = Arrangement.spacedBy(LogGymSpacing.extraSmall)) {
        LegendItem(color, stringResource(R.string.muscles_direct), shape)
        LegendItem(color.copy(alpha = 0.25f), stringResource(R.string.muscles_indirect), shape, outlined = true, outline = color)
        if (withPlan) Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            val ink = MaterialTheme.colorScheme.onSurface
            Canvas(Modifier.size(width = 2.dp, height = 12.dp)) { drawRect(ink) }
            Text(stringResource(R.string.muscles_plan_mark), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

internal fun average(value: BigDecimal): String = SessionMetrics.formatAverage(value)

/** "hoje", "ontem" ou "há 9 dias". */
@Composable
internal fun daysAgo(day: LocalDate, today: LocalDate): String = when (val days = ChronoUnit.DAYS.between(day, today).toInt()) {
    0 -> stringResource(R.string.days_ago_today)
    1 -> stringResource(R.string.days_ago_yesterday)
    else -> stringResource(R.string.days_ago, days)
}
