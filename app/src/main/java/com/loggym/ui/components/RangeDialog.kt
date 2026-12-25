package com.loggym.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.loggym.R
import com.loggym.domain.model.WeekStart
import com.loggym.ui.theme.LogGymSpacing
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

private val RangeFormat: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yy")

private val HeadlineFormat: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", java.util.Locale.forLanguageTag("pt-BR"))

/** "01/11/26 a 30/11/26". */
@Composable
internal fun rangeLabel(from: LocalDate, to: LocalDate): String =
    stringResource(R.string.history_filter_range, RangeFormat.format(from), RangeFormat.format(to))

private fun LocalDate.millis() = atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
private fun Long.date(): LocalDate = Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()

/** Escolha de um período no calendário do Material, usada pelo Histórico e pelas Estatísticas. Com [latest], dias depois dele não podem ser tocados. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RangeDialog(from: LocalDate?, to: LocalDate?, weekStart: WeekStart, latest: LocalDate? = null, onDismiss: () -> Unit,
    onApply: (LocalDate, LocalDate) -> Unit) {
    val state = rememberRangeState(from?.millis(), to?.millis(), weekStart, latest)
    val start = state.selectedStartDateMillis
    // A janela pronta do Material tem 360 dp fixos e perde as bordas em telas mais estreitas.
    BasicAlertDialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.widthIn(max = RANGE_WIDTH).heightIn(max = 568.dp).testTag("history-range"), shape = DatePickerDefaults.shape,
            color = DatePickerDefaults.colors().containerColor, tonalElevation = DatePickerDefaults.TonalElevation) {
            val density = LocalDensity.current
            Column {
                FitRangeWidth(Modifier.weight(1f, fill = false)) {
                    DateRangePicker(state, title = null, headline = {
                        CompositionLocalProvider(LocalDensity provides density) { RangeHeadline(start?.date(), state.selectedEndDateMillis?.date()) }
                    })
                }
                Row(Modifier.align(Alignment.End).padding(horizontal = LogGymSpacing.small, vertical = LogGymSpacing.extraSmall)) {
                    TextButton(onClick = onDismiss) { Text(stringResource(R.string.ui_cancelar)) }
                    // Um único dia tocado vale como início e fim.
                    TextButton(onClick = { if (start != null) onApply(start.date(), (state.selectedEndDateMillis ?: start).date()) }, enabled = start != null) {
                        Text(stringResource(R.string.history_filter_apply))
                    }
                }
            }
        }
    }
}

/**
 * O calendário do Material tira o primeiro dia da semana da região do idioma. O texto continua em português; só a
 * região muda, para uma em que a semana começa no dia escolhido.
 */
internal fun rangeLocale(weekStart: WeekStart): Locale = Locale.Builder().setLanguage("pt").setRegion(when (weekStart) {
    WeekStart.SUNDAY -> "BR"
    WeekStart.MONDAY -> "FR"
    WeekStart.SATURDAY -> "EG"
}).build()

/** Como `rememberDateRangePickerState`, que não aceita idioma. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun rememberRangeState(from: Long?, to: Long?, weekStart: WeekStart, latest: LocalDate?): DateRangePickerState {
    val locale = rangeLocale(weekStart)
    val selectable = remember(latest) { UpTo(latest) }
    val saver = listSaver<DateRangePickerState, Any?>(
        save = { listOf(it.selectedStartDateMillis, it.selectedEndDateMillis, it.displayedMonthMillis, it.displayMode == DisplayMode.Input) },
        restore = { DateRangePickerState(locale, it[0] as Long?, it[1] as Long?, it[2] as Long?,
            initialDisplayMode = if (it[3] == true) DisplayMode.Input else DisplayMode.Picker, selectableDates = selectable) },
    )
    return rememberSaveable(weekStart, saver = saver) { DateRangePickerState(locale, from, to, selectableDates = selectable) }
}

/** Dias até [latest], inclusive; nulo não limita. */
@OptIn(ExperimentalMaterial3Api::class)
private class UpTo(private val latest: LocalDate?) : SelectableDates {
    override fun isSelectableDate(utcTimeMillis: Long) = latest == null || !utcTimeMillis.date().isAfter(latest)
    override fun isSelectableYear(year: Int) = latest == null || year <= latest.year
}

private val RANGE_WIDTH = 360.dp

/** Acima disso, dois algarismos já não cabem no círculo de um dia. */
private const val RANGE_MAX_FONT_SCALE = 1.5f

/** Sete colunas de 48 dp não cabem abaixo de 360 dp: ali a grade encolhe na proporção exata e o texto mantém o tamanho. */
@Composable
private fun FitRangeWidth(modifier: Modifier, content: @Composable () -> Unit) = BoxWithConstraints(modifier) {
    val density = LocalDensity.current
    val fit = maxWidth / RANGE_WIDTH
    if (fit >= 1f) content() else CompositionLocalProvider(
        LocalDensity provides Density(density.density * fit, density.fontScale.coerceAtMost(RANGE_MAX_FONT_SCALE) / fit), content = content)
}

/**
 * UX-FB-28: o cabeçalho padrão divide a largura em colunas fixas ao lado do botão de modo e quebra as datas letra a letra.
 * Aqui o fim passa para a linha de baixo quando os dois não cabem lado a lado.
 */
@Composable
internal fun RangeHeadline(start: LocalDate?, end: LocalDate?) {
    FlowRow(Modifier.padding(start = LogGymSpacing.screen, top = LogGymSpacing.medium, end = LogGymSpacing.small, bottom = LogGymSpacing.small)
        .testTag("history-range-headline").semantics { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.screen), verticalArrangement = Arrangement.spacedBy(LogGymSpacing.extraSmall)) {
        listOf(R.string.history_range_start to start, R.string.history_range_end to end).forEach { (label, date) ->
            Column(Modifier.semantics(mergeDescendants = true) {}) {
                Text(stringResource(label), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(date?.let(HeadlineFormat::format) ?: stringResource(R.string.history_range_none), style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}
