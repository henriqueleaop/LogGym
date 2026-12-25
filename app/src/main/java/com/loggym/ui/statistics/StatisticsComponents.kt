package com.loggym.ui.statistics

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.loggym.R
import com.loggym.domain.logic.CustomPeriod
import com.loggym.domain.logic.SessionMetrics
import com.loggym.domain.logic.StatisticsPeriod
import com.loggym.domain.logic.StatisticsWindow
import com.loggym.domain.model.WeekStart
import com.loggym.ui.components.InfoTip
import com.loggym.ui.components.LogGymCardDefaults
import com.loggym.ui.components.DateFilterChip
import com.loggym.ui.components.DateRangeDialog
import com.loggym.ui.components.rangeLabel
import com.loggym.ui.theme.LogGymSpacing
import java.math.BigDecimal
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

/** [info] explica o cartão em um toque, ao lado do título. */
@Composable
internal fun StatisticsCard(title: String?, modifier: Modifier = Modifier, info: String? = null, action: (@Composable () -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    OutlinedCard(modifier.fillMaxWidth(), colors = LogGymCardDefaults.colors()) {
        Column(Modifier.padding(LogGymSpacing.screen), verticalArrangement = Arrangement.spacedBy(LogGymSpacing.small)) {
            if (title != null) TitleWithAction(title, info, action)
            content()
        }
    }
}

/** Título da seção e, no fim da linha, uma ação sobre ela; a ação desce quando os dois não cabem lado a lado. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TitleWithAction(title: String, info: String? = null, action: (@Composable () -> Unit)? = null) {
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, itemVerticalAlignment = Alignment.CenterVertically) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, Modifier.weight(1f, fill = false).semantics { heading() }, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (info != null) InfoTip(title, info)
        }
        action?.invoke()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun <T> ChoiceChips(options: List<Pair<T, String>>, selected: T, tag: String, onSelect: (T) -> Unit) {
    FlowRow(Modifier.testTag(tag), horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.small)) {
        options.forEach { (value, label) -> FilterChip(value == selected, { onSelect(value) }, label = { Text(label) }) }
    }
}

/** Janelas prontas e datas escolhidas, em uma única seleção. Com datas, o próprio botão mostra quais, e limpar volta à janela padrão. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PeriodChips(selected: StatisticsPeriod, today: LocalDate, weekStart: WeekStart, onSelect: (StatisticsPeriod) -> Unit) {
    var choosing by rememberSaveable { mutableStateOf(false) }
    val custom = selected as? CustomPeriod
    val clear = { onSelect(StatisticsPeriod.DEFAULT) }
    FlowRow(Modifier.testTag("statistics-window"), horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.small)) {
        StatisticsWindow.entries.forEach { window ->
            FilterChip(window == selected, { onSelect(window) }, label = { Text(stringResource(R.string.statistics_window_days, window.days)) })
        }
        DateFilterChip("statistics-custom-period", stringResource(R.string.history_filter_custom), custom?.let { rangeLabel(it.from, it.to) },
            onClick = { choosing = true }, onClear = clear)
    }
    if (choosing) DateRangeDialog(custom?.from, custom?.to, today, weekStart, latest = today, onDismiss = { choosing = false }, onClear = clear) { from, to ->
        choosing = false
        onSelect(CustomPeriod(from, to))
    }
}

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
        val split = x(full).roundToInt().toFloat()
        composedBar(color, Rect(0f, inset, split, inset + area.height), Rect(split, inset, x(full + light), inset + area.height), radius)
        if (mark != null && mark > 0f) {
            val at = x(mark).coerceIn(1.dp.toPx(), size.width - 1.dp.toPx())
            drawLine(ink, Offset(at, 0f), Offset(at, size.height), 2.dp.toPx())
        }
    }
}

/**
 * Barra de duas partes encostadas, deitada ou em pé: cheia nas diretas; clara com contorno nas indiretas, para não depender
 * só da cor. O formato é um só, com a barra inteira arredondada, e cada parte pinta apenas o seu trecho dele. Assim o
 * encontro fica reto em qualquer proporção, sem vão, e uma parte sozinha tem as quatro pontas arredondadas.
 */
internal fun DrawScope.composedBar(color: Color, direct: Rect, indirect: Rect, radius: CornerRadius) {
    val parts = listOf(direct, indirect).filter { it.width > 0f && it.height > 0f }
    if (parts.isEmpty()) return
    val whole = Rect(parts.minOf { it.left }, parts.minOf { it.top }, parts.maxOf { it.right }, parts.maxOf { it.bottom })
    if (direct in parts) clipRect(direct.left, direct.top, direct.right, direct.bottom) { drawRoundRect(color, whole.topLeft, whole.size, radius) }
    if (indirect in parts) clipRect(indirect.left, indirect.top, indirect.right, indirect.bottom) {
        drawRoundRect(color.copy(alpha = color.alpha * 0.25f), whole.topLeft, whole.size, radius)
        val stroke = 1.dp.toPx()
        if (whole.width > 2 * stroke && whole.height > 2 * stroke) drawRoundRect(color, whole.topLeft + Offset(stroke / 2, stroke / 2),
            Size(whole.width - stroke, whole.height - stroke), CornerRadius(radius.x - stroke / 2), Stroke(stroke))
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
