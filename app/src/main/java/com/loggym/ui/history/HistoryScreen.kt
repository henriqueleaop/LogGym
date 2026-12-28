package com.loggym.ui.history

import com.loggym.ui.components.EmptyScreen
import com.loggym.ui.components.EmptyArt
import com.loggym.ui.components.EmptyAction
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.loggym.ui.components.DialogAction
import com.loggym.ui.components.LogGymDialog
import com.loggym.R
import com.loggym.domain.logic.HistoryFilterRow
import com.loggym.domain.logic.SessionMetrics
import com.loggym.domain.logic.TrainingDays
import com.loggym.domain.model.SessionSummary
import com.loggym.ui.components.EmptyState
import com.loggym.ui.components.LoadingState
import com.loggym.ui.components.LogGymCardDefaults
import com.loggym.ui.components.OperationError
import com.loggym.ui.components.TrainingMonthCalendar
import com.loggym.ui.components.monthTitle
import com.loggym.ui.theme.LogGymSpacing
import com.loggym.ui.util.formatDayMonth
import com.loggym.ui.util.sessionDurationSeconds
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val PtBr: Locale = Locale.forLanguageTag("pt-BR")
private val SelectedDayFormat: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE, d MMM", PtBr)

/**
 * S15: histórico navegado pelo calendário do mês. Lista compacta (uma linha por treino) com data,
 * divisão e métricas; toque abre o detalhe, toque longo oferece marcar parcial ou excluir.
 */
@Composable
fun HistoryScreen(
    onOpenSession: (Long) -> Unit,
    feedback: Int? = null,
    onFeedbackConsumed: () -> Unit = {},
    /** Dia escolhido no mapa de frequência (ISO). */
    openDate: String? = null,
    onOpenDateConsumed: () -> Unit = {},
    /** Presente quando a tela foi aberta por outra, e não pela aba. */
    onBack: (() -> Unit)? = null,
    onGoHome: (() -> Unit)? = null,
    viewModel: HistoryViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val dialog by viewModel.dialog.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val failed by viewModel.operationFailed.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(feedback) { feedback?.let { viewModel.showMessage(it); onFeedbackConsumed() } }
    val messageText = message?.let { stringResource(it) }
    val messageCount by viewModel.messageCount.collectAsStateWithLifecycle()
    val undoLabel = stringResource(R.string.history_undo)
    LaunchedEffect(messageText, messageCount) {
        if (messageText == null) return@LaunchedEffect
        val undoable = message == R.string.history_deleted
        val result = snackbar.showSnackbar(messageText, actionLabel = if (undoable) undoLabel else null,
            duration = if (undoable) SnackbarDuration.Long else SnackbarDuration.Short)
        if (undoable && result == SnackbarResult.ActionPerformed) viewModel.undoDelete() else viewModel.messageShown()
    }
    // Girar a tela mantém o aviso; sair dela torna a exclusão definitiva.
    val activity = androidx.activity.compose.LocalActivity.current
    DisposableEffect(Unit) { onDispose { if (activity?.isChangingConfigurations != true) viewModel.messageShown() } }
    LaunchedEffect(openDate) { openDate?.let { viewModel.openDate(LocalDate.parse(it)); onOpenDateConsumed() } }
    val rows: @Composable (List<SessionSummary>) -> Unit = { sessions ->
        OutlinedCard(Modifier.fillMaxWidth(), colors = LogGymCardDefaults.colors()) {
            sessions.forEachIndexed { index, session ->
                if (index > 0) HorizontalDivider(Modifier.padding(start = 72.dp),
                    color = MaterialTheme.colorScheme.outlineVariant)
                HistoryRow(session, historyMeta(session), enabled = !busy, onOpen = { onOpenSession(session.id) },
                    onTogglePartial = { viewModel.togglePartial(session) },
                    onDelete = { viewModel.requestDelete(session) })
            }
        }
    }
    Scaffold(
        topBar = { HistoryTopBar(stringResource(R.string.history_title), onBack) },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        if (!state.isLoading && !state.failed && state.sessions.isEmpty()) EmptyScreen(EmptyArt.HISTORY, stringResource(R.string.history_empty_title), stringResource(R.string.history_empty),
            Modifier.padding(padding), onGoHome?.let { EmptyAction(stringResource(R.string.empty_go_home), onClick = it) })
        else LazyColumn(
            Modifier.fillMaxSize().padding(padding).testTag("history-list"),
            contentPadding = PaddingValues(horizontal = LogGymSpacing.screen, vertical = LogGymSpacing.small),
            verticalArrangement = Arrangement.spacedBy(LogGymSpacing.small),
        ) {
            when {
                state.isLoading -> item(key = "loading") { LoadingState() }
                state.failed -> item(key = "error") { HistoryError(viewModel::retry) }
                else -> {
                    item(key = "filters") { HistoryFilterBar(state, viewModel::setFilter, viewModel::clearFilter) }
                    val filtered = state.filtered
                    if (filtered != null) {
                        item(key = "filter-summary") { HistoryFilterSummary(state.filter, filtered) }
                        if (filtered.rows.isEmpty()) item(key = "filter-empty") {
                            EmptyState(stringResource(R.string.history_filter_empty), art = EmptyArt.SEARCH)
                        } else filtered.rows.groupBy { java.time.YearMonth.from(TrainingDays.dayOf(it.session.startedAt, ZoneId.systemDefault())) }.forEach { (month, rows) ->
                            // O resultado pode cruzar meses, e cada linha mostra só o dia.
                            item(key = "filtered-month-$month") {
                                Text(month.monthTitle(), Modifier.padding(top = LogGymSpacing.small).semantics { heading() },
                                    style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            items(rows, key = { "filtered-${it.session.id}" }) { row ->
                            val session = row.session
                            HistoryRow(session, historyMeta(session, row, equivalent = state.filter.group != null), enabled = !busy, onOpen = { onOpenSession(session.id) },
                                onTogglePartial = { viewModel.togglePartial(session) }, onDelete = { viewModel.requestDelete(session) })
                            }
                        }
                        return@LazyColumn
                    }
                    item(key = "calendar") {
                        TrainingMonthCalendar(
                            month = state.month, days = state.days, dayColors = state.dayColors, today = state.today, selected = state.selectedDate,
                            weekStart = state.weekStart,
                            monthRange = state.monthRange, onMonth = viewModel::showMonth, onToday = viewModel::goToToday, onSelect = viewModel::selectDate,
                        )
                    }
                    if (state.legend.isNotEmpty()) item(key = "legend") {
                        com.loggym.ui.components.WorkoutLegend(state.legend, Modifier.testTag("calendar-legend"),
                            partial = state.days.any { (day, status) -> status == com.loggym.domain.logic.TrainingDayStatus.PARTIAL && java.time.YearMonth.from(day) == state.month },
                            shape = androidx.compose.foundation.shape.CircleShape)
                    }
                    // Mês vazio: a mensagem abaixo já informa; a contagem "0 treinos" seria redundante.
                    if (state.visible.isNotEmpty() || state.selectedDate != null) item(key = "section") {
                        HistorySectionHeader(state, viewModel::clearDate)
                    }
                    if (state.visible.isEmpty()) item(key = "month-empty") {
                        Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(LogGymSpacing.extraSmall), Alignment.CenterHorizontally) {
                            EmptyState(stringResource(R.string.history_month_empty))
                            val latest = state.latestMonth
                            if (latest != null && latest != state.month) {
                                TextButton(onClick = { viewModel.showMonth(latest) }, modifier = Modifier.testTag("history-go-latest")) {
                                    Text(stringResource(R.string.history_go_latest))
                                }
                            }
                        }
                    } else item(key = "rows-${state.month}-${state.selectedDate}") {
                        rows(state.visible)
                    }
                }
            }
        }
    }
    (dialog as? HistorySessionDialog.ConfirmDelete)?.let { confirm ->
        DeleteSessionDialog(confirm.session.startedAt, busy, viewModel::confirmDelete, viewModel::dismissDialog)
    }
    if (failed) OperationError(viewModel::dismissError)
}

@Composable
private fun HistorySectionHeader(state: HistoryUiState, onClearDate: () -> Unit) {
    val selected = state.selectedDate
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        if (selected != null) {
            InputChip(
                selected = true,
                onClick = onClearDate,
                label = { Text(SelectedDayFormat.format(selected).replaceFirstChar { it.titlecase(PtBr) }) },
                trailingIcon = { Icon(Icons.Filled.Close, stringResource(R.string.history_clear_day), Modifier.size(18.dp)) },
                modifier = Modifier.testTag("history-day-filter"),
            )
        } else {
            val partial = state.visible.count { it.isPartial }
            val count = pluralStringResource(R.plurals.history_month_count, state.visible.size, state.visible.size)
            Text(
                if (partial > 0) stringResource(R.string.history_month_count_partial, count,
                    pluralStringResource(R.plurals.history_partial_count, partial, partial)) else count,
                Modifier.semantics { heading() }.testTag("history-month-count"),
                style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HistoryRow(session: SessionSummary, meta: String, enabled: Boolean, onOpen: () -> Unit, onTogglePartial: () -> Unit, onDelete: () -> Unit) {
    var menu by remember { mutableStateOf(false) }
    val date = TrainingDays.dayOf(session.startedAt, ZoneId.systemDefault())
    val partialLabel = stringResource(R.string.partial_badge)
    val togglePartialLabel = stringResource(if (session.isPartial) R.string.history_mark_complete else R.string.history_mark_partial)
    val deleteLabel = stringResource(R.string.history_delete)
    Box {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 68.dp)
                .combinedClickable(enabled = enabled, onClick = onOpen, onLongClick = { menu = true })
                .padding(horizontal = LogGymSpacing.medium, vertical = LogGymSpacing.small)
                .testTag("history-row-${session.id}")
                .semantics(mergeDescendants = true) {
                    customActions = listOf(
                        CustomAccessibilityAction(togglePartialLabel) { onTogglePartial(); true },
                        CustomAccessibilityAction(deleteLabel) { onDelete(); true },
                    )
                },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.medium),
        ) {
            DateBlock(date)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(session.workoutName, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(meta, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            if (session.isPartial) PartialBadge(partialLabel)
        }
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            DropdownMenuItem(text = { Text(togglePartialLabel) }, onClick = { menu = false; onTogglePartial() })
            DropdownMenuItem(text = { Text(deleteLabel, color = MaterialTheme.colorScheme.error) }, onClick = { menu = false; onDelete() })
        }
    }
}

@Composable
private fun DateBlock(date: LocalDate) {
    Column(Modifier.width(40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(date.dayOfWeek.getDisplayName(TextStyle.SHORT_STANDALONE, PtBr).take(3).uppercase(PtBr),
            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
        Text(date.dayOfMonth.toString(), style = MaterialTheme.typography.titleLarge)
    }
}

@Composable
internal fun PartialBadge(label: String = stringResource(R.string.partial_badge)) {
    Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.testTag("partial-badge")) {
        Text(label, Modifier.padding(horizontal = LogGymSpacing.small, vertical = 2.dp),
            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/**
 * "Plano · 52 min · 18 séries · 4.250 kg": ausentes são omitidos, nunca exibidos como zero. Com filtro, [row] traz só o
 * que corresponde a ele; [equivalent] indica séries e volume já multiplicados pelo fator do grupo.
 */
@Composable
internal fun historyMeta(session: SessionSummary, row: HistoryFilterRow? = null, equivalent: Boolean = false): String {
    val parts = mutableListOf<String>()
    if (session.planName.isNotBlank()) parts += session.planName.trim()
    sessionDurationSeconds(session.startedAt, session.finishedAt)?.let { parts += compactDuration(it) }
    val sets = row?.setCount ?: session.completedSetCount
    if (equivalent && row != null) parts += stringResource(R.string.history_equivalent_sets_short, SessionMetrics.formatSets(row.equivalentSets))
    else if (sets > 0) parts += pluralStringResource(R.plurals.history_sets, sets, sets)
    (if (row != null) row.volumeKg?.toDouble() else session.volumeKg)?.let { parts += SessionMetrics.formatVolumeKg(it) }
    return parts.joinToString(" · ")
}

@Composable
internal fun compactDuration(seconds: Long): String = when {
    seconds < 60 -> stringResource(R.string.history_summary_seconds, seconds.toInt())
    seconds < 3600 -> stringResource(R.string.history_summary_minutes, ((seconds + 30) / 60).toInt())
    else -> stringResource(R.string.duration_hours_minutes, (seconds / 3600).toInt(), ((seconds % 3600) / 60).toInt())
}

@Composable
internal fun DeleteSessionDialog(startedAt: java.time.Instant, busy: Boolean, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val day = startedAt.formatDayMonth()
    LogGymDialog(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.history_delete_title, day),
        modifier = Modifier.testTag("delete-session-dialog"),
        confirmButton = { DialogAction(stringResource(R.string.history_delete_confirm), onConfirm, modifier = Modifier.testTag("delete-session-confirm"), enabled = !busy, destructive = true) },
        dismissButton = { DialogAction(stringResource(R.string.ui_cancelar), onDismiss, enabled = !busy) },
    ) {
        Text(stringResource(R.string.history_delete_message))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HistoryTopBar(title: String, onBack: (() -> Unit)?, titleStyle: androidx.compose.ui.text.TextStyle? = null, maxLines: Int = Int.MAX_VALUE,
    actions: @Composable RowScope.() -> Unit = {}) {
    TopAppBar(title = {
        Text(title, Modifier.semantics { heading() }, style = titleStyle ?: LocalTextStyle.current, maxLines = maxLines, overflow = TextOverflow.Ellipsis)
    }, navigationIcon = {
        if (onBack != null) IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
        }
    }, actions = actions)
}

@Composable
internal fun HistoryError(onRetry: () -> Unit) {
    com.loggym.ui.components.LoadError(onRetry, stringResource(R.string.history_load_error))
}

@Composable
internal fun historyDuration(seconds: Long?): String = if (seconds == null) {
    stringResource(R.string.history_duration_unknown)
} else stringResource(R.string.history_duration, seconds / 60, seconds % 60)
