package com.loggym.ui.history

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.loggym.R
import com.loggym.domain.logic.HistoryFilter
import com.loggym.domain.logic.HistoryFilterResult
import com.loggym.domain.logic.HistoryPeriod
import com.loggym.domain.logic.SessionMetrics
import com.loggym.domain.model.MuscleGroupId
import com.loggym.domain.model.WeekStart
import com.loggym.ui.components.LogGymCardDefaults
import com.loggym.ui.components.ClearMissingGroup
import com.loggym.ui.components.label
import com.loggym.ui.components.optionLabel
import com.loggym.ui.components.LocalMuscleGroups
import com.loggym.ui.components.rememberMuscleGroupOptions
import com.loggym.ui.theme.LogGymSpacing
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

private val RangeFormat: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yy")

private val HeadlineFormat: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", java.util.Locale.forLanguageTag("pt-BR"))

private fun HistoryPeriod.labelRes(): Int = when (this) {
    HistoryPeriod.WEEK -> R.string.history_filter_week
    HistoryPeriod.MONTH -> R.string.history_filter_month
    HistoryPeriod.LAST_30_DAYS -> R.string.history_filter_30_days
    HistoryPeriod.CUSTOM -> R.string.history_filter_custom
}

/** UX-FB-09: uma linha de filtros combináveis; cada um abre a própria lista de opções. */
@Composable
internal fun HistoryFilterBar(state: HistoryUiState, onChange: (HistoryFilter) -> Unit, onClear: () -> Unit) {
    val filter = state.filter
    var open by rememberSaveable { mutableStateOf<String?>(null) }
    val range = filter.range(state.today, state.weekStart)
    val periodLabel = when {
        filter.period == null -> null
        filter.period == HistoryPeriod.CUSTOM && range != null ->
            stringResource(R.string.history_filter_range, RangeFormat.format(range.start), RangeFormat.format(range.endInclusive))
        else -> stringResource(filter.period.labelRes())
    }
    val exerciseTitle = stringResource(R.string.history_filter_exercise)
    val exerciseLabel = filter.exerciseId?.let { id -> state.exerciseOptions.firstOrNull { it.first == id }?.second ?: exerciseTitle }
    ClearMissingGroup(filter.group) { onChange(filter.copy(group = null)) }
    val scroll = rememberScrollState()
    LaunchedEffect(filter.isActive) { if (!filter.isActive) scroll.scrollTo(0) }
    Row(Modifier.fillMaxWidth().horizontalScroll(scroll).testTag("history-filters"),
        horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.small), verticalAlignment = Alignment.CenterVertically) {
        FilterButton("period", stringResource(R.string.history_filter_period), periodLabel) { open = "period" }
        FilterButton("group", stringResource(R.string.history_filter_group), filter.group?.label()) { open = "group" }
        FilterButton("exercise", exerciseTitle, exerciseLabel) { open = "exercise" }
        FilterButton("workout", stringResource(R.string.history_filter_workout), filter.workoutName) { open = "workout" }
        if (filter.isActive) {
            FilterChip(selected = filter.includePartials, onClick = { onChange(filter.copy(includePartials = !filter.includePartials)) },
                label = { Text(stringResource(R.string.history_filter_partials)) }, modifier = Modifier.testTag("history-filter-partials"))
            TextButton(onClick = onClear, modifier = Modifier.testTag("history-filter-clear")) {
                Text(stringResource(R.string.history_filter_clear))
            }
        }
    }
    val close = { open = null }
    when (open) {
        "period" -> ChoiceDialog(stringResource(R.string.history_filter_period),
            HistoryPeriod.entries.map { it to stringResource(it.labelRes()) }, filter.period, close) {
            if (it == HistoryPeriod.CUSTOM) open = "range"
            else { onChange(filter.copy(period = it, from = null, to = null)); close() }
        }
        "range" -> RangeDialog(filter, state.weekStart, close) { from, to ->
            onChange(filter.copy(period = HistoryPeriod.CUSTOM, from = from, to = to)); close()
        }
        "group" -> GroupDialog(state.usedGroups, filter.group, close) { onChange(filter.copy(group = it)); close() }
        "exercise" -> ChoiceDialog(exerciseTitle, state.exerciseOptions, filter.exerciseId, close) { onChange(filter.copy(exerciseId = it)); close() }
        "workout" -> ChoiceDialog(stringResource(R.string.history_filter_workout), state.workoutOptions.map { it to it },
            filter.workoutName, close) { onChange(filter.copy(workoutName = it)); close() }
    }
}

@Composable
private fun FilterButton(tag: String, title: String, value: String?, onClick: () -> Unit) {
    FilterChip(selected = value != null, onClick = onClick,
        label = { Text(value ?: title, Modifier.widthIn(max = 200.dp), maxLines = 1, overflow = TextOverflow.Ellipsis) },
        trailingIcon = { Icon(Icons.Filled.ArrowDropDown, contentDescription = null, Modifier.size(18.dp)) },
        modifier = Modifier.testTag("history-filter-$tag")
            .then(if (value == null) Modifier else Modifier.semantics { contentDescription = "$title: $value" }))
}

/** Escolha única; "Todos" remove o filtro. Listas longas ganham busca. */
@Composable
private fun <T> ChoiceDialog(title: String, options: List<Pair<T, String>>, selected: T?, onDismiss: () -> Unit, onPick: (T?) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val key = com.loggym.domain.logic.ExerciseNames.searchKey(query)
    val visible = if (key.isEmpty()) options else options.filter { com.loggym.domain.logic.ExerciseNames.searchKey(it.second).contains(key) }
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("history-filter-dialog"),
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(LogGymSpacing.small)) {
                if (options.size > 15) OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.history_filter_search)) }, singleLine = true)
                LazyColumn(Modifier.heightIn(max = 360.dp)) {
                    if (key.isEmpty()) item { ChoiceRow(stringResource(R.string.history_filter_any), selected == null) { onPick(null) } }
                    items(visible) { (value, label) -> ChoiceRow(label, value == selected) { onPick(value) } }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.ui_cancelar)) } },
    )
}

/** UX-FB-34: grupos principais; os subgrupos que aparecem nos treinos abrem na seta do grupo. */
@Composable
private fun GroupDialog(used: Set<MuscleGroupId>, selected: MuscleGroupId?, onDismiss: () -> Unit, onPick: (MuscleGroupId?) -> Unit) {
    val options = rememberMuscleGroupOptions(used)
    val hierarchy = LocalMuscleGroups.current.hierarchy
    var expanded by rememberSaveable { mutableStateOf(selected?.takeIf { hierarchy.parentOf(it) != null }?.let { hierarchy.rootOf(it).key }) }
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("history-filter-dialog"),
        title = { Text(stringResource(R.string.history_filter_group)) },
        text = {
            LazyColumn(Modifier.heightIn(max = 360.dp)) {
                item { ChoiceRow(stringResource(R.string.history_filter_any), selected == null) { onPick(null) } }
                options.forEach { (group, all) ->
                    val subgroups = all.filter { it in used }
                    val open = expanded == group.key
                    item(key = group.key) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ChoiceRow(group.optionLabel(), selected == group, Modifier.weight(1f)) { onPick(group) }
                            if (subgroups.isNotEmpty()) IconButton(onClick = { expanded = group.key.takeUnless { open } },
                                modifier = Modifier.size(LogGymSpacing.touchTarget).testTag("history-group-expand-${group.key}")) {
                                Icon(if (open) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                                    stringResource(if (open) R.string.muscle_groups_collapse else R.string.muscle_groups_expand, group.label()))
                            }
                        }
                    }
                    if (open) items(subgroups, key = { it.key }) { subgroup ->
                        ChoiceRow(subgroup.optionLabel(), selected == subgroup, Modifier.padding(start = LogGymSpacing.screen)) { onPick(subgroup) }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.ui_cancelar)) } },
    )
}

@Composable
private fun ChoiceRow(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Row(modifier.fillMaxWidth().heightIn(min = 48.dp).selectable(selected, role = Role.RadioButton, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.medium)) {
        RadioButton(selected, onClick = null)
        Text(label, style = MaterialTheme.typography.bodyLarge)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RangeDialog(filter: HistoryFilter, weekStart: WeekStart, onDismiss: () -> Unit, onApply: (LocalDate, LocalDate) -> Unit) {
    fun LocalDate.millis() = atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    fun Long.date(): LocalDate = Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()
    val state = rememberRangeState(filter.from?.millis(), filter.to?.millis(), weekStart)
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
private fun rememberRangeState(from: Long?, to: Long?, weekStart: WeekStart): DateRangePickerState {
    val locale = rangeLocale(weekStart)
    val saver = listSaver<DateRangePickerState, Any?>(
        save = { listOf(it.selectedStartDateMillis, it.selectedEndDateMillis, it.displayedMonthMillis, it.displayMode == DisplayMode.Input) },
        restore = { DateRangePickerState(locale, it[0] as Long?, it[1] as Long?, it[2] as Long?,
            initialDisplayMode = if (it[3] == true) DisplayMode.Input else DisplayMode.Picker) },
    )
    return rememberSaveable(weekStart, saver = saver) { DateRangePickerState(locale, from, to) }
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

/**
 * Resposta direta ("quantas séries de panturrilha fiz esta semana"): séries em destaque, depois treinos e volume.
 * Com grupo, o destaque são as séries equivalentes; as feitas de fato continuam à vista (UX-FB-23).
 */
@Composable
internal fun HistoryFilterSummary(filter: HistoryFilter, result: HistoryFilterResult) {
    OutlinedCard(Modifier.fillMaxWidth(), colors = LogGymCardDefaults.colors()) {
        Column(Modifier.fillMaxWidth().testTag("history-filter-summary").padding(LogGymSpacing.screen).semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
            verticalArrangement = Arrangement.spacedBy(LogGymSpacing.extraSmall)) {
            val sets = pluralStringResource(R.plurals.history_sets, result.setCount, result.setCount)
            val sessions = pluralStringResource(R.plurals.history_month_count, result.rows.size, result.rows.size)
            val volume = result.volumeKg?.let { SessionMetrics.formatVolumeKg(it.toDouble()) }
            if (filter.group != null) {
                Text(stringResource(R.string.history_equivalent_sets), style = MaterialTheme.typography.labelLarge)
                Text(SessionMetrics.formatSets(result.equivalentSets), style = MaterialTheme.typography.headlineMedium)
                if (volume != null) Text(stringResource(R.string.history_attributed_volume, volume), style = MaterialTheme.typography.bodyLarge)
                Text("$sets · $sessions", style = MaterialTheme.typography.bodyMedium)
            } else {
                Text(sets, style = MaterialTheme.typography.headlineMedium)
                Text(listOfNotNull(sessions, volume).joinToString(" · "), style = MaterialTheme.typography.bodyLarge)
            }
            val notes = listOfNotNull(
                if (filter.group != null) stringResource(R.string.history_filter_group_hint) else null,
                if (result.hiddenPartials > 0) pluralStringResource(R.plurals.history_filter_hidden_partials, result.hiddenPartials, result.hiddenPartials) else null)
            if (notes.isNotEmpty()) Text(notes.joinToString(" "), style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
