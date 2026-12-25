package com.loggym.ui.history

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.loggym.R
import com.loggym.domain.logic.SessionMetrics
import com.loggym.domain.logic.WeightFormat
import com.loggym.domain.model.Session
import com.loggym.domain.model.SessionExercise
import com.loggym.domain.model.SessionSet
import com.loggym.domain.model.TrackingType
import com.loggym.domain.model.summary
import com.loggym.ui.components.CompactNumberField
import com.loggym.ui.components.LoadingState
import com.loggym.ui.components.LogGymCardDefaults
import com.loggym.ui.components.OperationError
import com.loggym.ui.theme.LogGymSpacing
import com.loggym.ui.util.sessionDurationSeconds
import com.loggym.ui.util.sessionWhen
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * S15: detalhe do treino com cabeçalho resumido e um cartão por exercício (séries em linhas compactas).
 * O menu permite editar (horários e séries), marcar parcial ou excluir. No modo de edição cada alteração
 * é gravada imediatamente, como na execução.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryDetailScreen(onBack: () -> Unit, onDeleted: () -> Unit = onBack, viewModel: HistoryDetailViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val failed by viewModel.operationFailed.collectAsStateWithLifecycle()
    val confirmDelete by viewModel.confirmDelete.collectAsStateWithLifecycle()
    val editing by viewModel.editing.collectAsStateWithLifecycle()
    val editDialog by viewModel.editDialog.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val messageText = message?.let { stringResource(it) }
    LaunchedEffect(messageText) { if (messageText != null) { viewModel.messageShown(); snackbar.showSnackbar(messageText) } }
    LaunchedEffect(state.deleted) { if (state.deleted) onDeleted() }
    androidx.activity.compose.BackHandler(enabled = editing) { viewModel.stopEditing() }
    var menu by remember { mutableStateOf(false) }
    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            if (editing) {
                TopAppBar(
                    title = { Text(stringResource(R.string.history_edit_title), Modifier.semantics { heading() }) },
                    actions = {
                        TextButton(onClick = viewModel::stopEditing, enabled = !busy, modifier = Modifier.testTag("history-edit-done")) {
                            Text(stringResource(R.string.history_edit_done))
                        }
                    },
                )
            } else HistoryTopBar(stringResource(R.string.history_detail_title), onBack, actions = {
                val session = state.session
                if (session != null) Box {
                    IconButton(onClick = { menu = true }, enabled = !busy, modifier = Modifier.testTag("history-detail-menu")) {
                        Icon(Icons.Filled.MoreVert, stringResource(R.string.more_actions))
                    }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.history_edit)) },
                            onClick = { menu = false; viewModel.startEditing() },
                            modifier = Modifier.testTag("history-detail-edit"),
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(if (session.isPartial) R.string.history_mark_complete else R.string.history_mark_partial)) },
                            onClick = { menu = false; viewModel.togglePartial() },
                            modifier = Modifier.testTag("history-detail-toggle-partial"),
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.history_delete), color = MaterialTheme.colorScheme.error) },
                            onClick = { menu = false; viewModel.requestDelete() },
                            modifier = Modifier.testTag("history-detail-delete"),
                        )
                    }
                }
            })
        },
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(LogGymSpacing.screen),
            verticalArrangement = Arrangement.spacedBy(LogGymSpacing.medium)) {
            when {
                state.isLoading -> item { LoadingState() }
                state.failed -> item { HistoryError(viewModel::retry) }
                state.session == null && !state.deleted -> item { Text(stringResource(R.string.history_not_found)) }
            }
            state.session?.let { session ->
                item(key = "header") { DetailHeader(session, state.adherence, editing, busy, viewModel::openTimes) }
                items(session.exercises, key = { "exercise-${it.id}" }) { exercise ->
                    ExerciseCard(exercise, editing, busy, onEditSet = { viewModel.openSet(it.id) }, onAddSet = { viewModel.addSet(exercise.id) },
                        onEditNote = { viewModel.openNote(exercise.id) }, onReplace = { viewModel.openPicker(exercise.id) },
                        onMoveUp = if (exercise.id != session.exercises.first().id) ({ viewModel.move(exercise.id, -1) }) else null,
                        onMoveDown = if (exercise.id != session.exercises.last().id) ({ viewModel.move(exercise.id, 1) }) else null,
                        modifier = Modifier.animateItem())
                }
                if (editing) item(key = "add-exercise") {
                    OutlinedButton(onClick = { viewModel.openPicker() }, enabled = !busy, modifier = Modifier.fillMaxWidth().testTag("history-add-exercise")) {
                        Icon(Icons.Filled.Add, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(LogGymSpacing.extraSmall))
                        Text(stringResource(R.string.ui_adicionar_exercicio))
                    }
                }
            }
        }
    }
    state.session?.let { session ->
        if (confirmDelete) DeleteSessionDialog(session.startedAt, busy, viewModel::confirmDelete, viewModel::dismissDelete)
        when (val dialog = editDialog) {
            HistoryEditDialog.Times -> EditTimesDialog(session, busy, viewModel::saveTimes, viewModel::dismissEditDialog)
            is HistoryEditDialog.Note -> session.exercises.firstOrNull { it.id == dialog.sessionExerciseId }?.let { exercise ->
                // UX-FB-24: só as anotações de treinos anteriores a este; editar exige o modo de edição.
                LaunchedEffect(exercise.id, exercise.exerciseId) {
                    viewModel.notebook.open(exercise.id, exercise.exerciseId,
                        before = com.loggym.domain.model.ExerciseNotesCursor(session.startedAt, session.id, 0))
                }
                val previous by viewModel.notebook.uiState.collectAsStateWithLifecycle()
                com.loggym.ui.components.ExerciseNotebookSheet(exercise.name, exercise.note, editable = editing, busy = busy,
                    previous = previous, showPrevious = exercise.exerciseId != null,
                    onSave = { viewModel.saveNote(exercise.id, it) }, onMore = viewModel.notebook::more,
                    onRetry = viewModel.notebook::retry, onDismiss = viewModel::dismissEditDialog)
            }
            is HistoryEditDialog.EditSet -> {
                val exercise = session.exercises.firstOrNull { e -> e.sets.any { it.id == dialog.setId } }
                val set = exercise?.sets?.firstOrNull { it.id == dialog.setId }
                if (exercise != null && set != null) EditSetSheet(exercise, set, exercise.sets.indexOf(set) + 1, dialog.error, busy,
                    onSave = { entry -> viewModel.saveSet(set.id, entry) }, onRemove = { viewModel.removeSet(set.id) },
                    onDismiss = viewModel::dismissEditDialog)
            }
            is HistoryEditDialog.Pick -> {
                val library by viewModel.library.collectAsStateWithLifecycle()
                val libraryFailed by viewModel.libraryFailed.collectAsStateWithLifecycle()
                val replaced = session.exercises.firstOrNull { it.id == dialog.replacingId }
                com.loggym.ui.components.PickExerciseDialog(
                    title = replaced?.let { stringResource(R.string.replace_exercise_title, it.name) } ?: stringResource(R.string.ui_adicionar_exercicio),
                    query = dialog.query,
                    // Trocar corrige a identidade e mantém as séries: só faz sentido com o mesmo tipo de registro.
                    exercises = com.loggym.ui.exercises.filterExercises(library, dialog.query, group = null)
                        .filter { replaced == null || (it.trackingType == replaced.trackingType && it.id != replaced.exerciseId) },
                    onQueryChange = viewModel::onPickQuery, onPick = viewModel::pick, onDismiss = viewModel::dismissEditDialog,
                    failed = libraryFailed, onRetry = viewModel::retryLibrary, initialIndex = 0, initialOffset = 0,
                    onPosition = { _, _ -> }, onCreate = null)
            }
            null -> Unit
        }
    }
    if (failed) OperationError(viewModel::dismissError)
}

@Composable
private fun DetailHeader(session: Session, adherence: com.loggym.domain.logic.SessionAdherence?, editing: Boolean, busy: Boolean, onEditTimes: () -> Unit) {
    Column(Modifier.fillMaxWidth().testTag("history-detail-header"), verticalArrangement = Arrangement.spacedBy(LogGymSpacing.extraSmall)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.small)) {
            Text(session.workoutName, Modifier.weight(1f, fill = false), style = MaterialTheme.typography.headlineSmall,
                maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (session.isPartial) PartialBadge()
        }
        if (session.planName.isNotBlank()) Text(session.planName.trim(), style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        val whenText = sessionWhen(session.startedAt, session.finishedAt)
        if (editing) {
            // No modo de edição, o horário vira um alvo tocável explícito.
            OutlinedCard(onClick = onEditTimes, enabled = !busy, modifier = Modifier.fillMaxWidth().testTag("history-edit-times"),
                colors = LogGymCardDefaults.colors()) {
                Row(Modifier.padding(LogGymSpacing.medium).heightIn(min = 24.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(whenText, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    Icon(Icons.Filled.Edit, stringResource(R.string.history_edit_times), Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.primary)
                }
            }
        } else Text(whenText, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        val parts = buildList {
            sessionDurationSeconds(session.startedAt, session.finishedAt)?.let { add(compactDuration(it)) }
            add(pluralStringResource(R.plurals.history_exercises, session.exercises.size, session.exercises.size))
            add(pluralStringResource(R.plurals.history_sets, session.completedSetCount, session.completedSetCount))
            SessionMetrics.totalVolumeKg(session)?.let { add(SessionMetrics.formatVolumeKg(it)) }
        }
        Text(parts.joinToString(" · "), Modifier.testTag("history-detail-metrics"), style = MaterialTheme.typography.bodyMedium)
        // UX-FB-35: sem o planejado (treino antigo) nada é mostrado, em vez de 0% ou 100%.
        if (adherence != null) {
            Text(stringResource(R.string.plan_session_sets, adherence.done, adherence.planned), Modifier.testTag("history-detail-plan"),
                style = MaterialTheme.typography.bodyMedium)
            if (adherence.missing.isNotEmpty()) Text(stringResource(R.string.plan_session_missing, adherence.missing.map {
                stringResource(R.string.plan_session_missing_item, it.planned.name, it.done, it.planned.targetSets) }.joinToString(", ")),
                Modifier.testTag("history-detail-plan-missing"), style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ExerciseCard(exercise: SessionExercise, editing: Boolean, busy: Boolean, onEditSet: (SessionSet) -> Unit, onAddSet: () -> Unit,
    onEditNote: () -> Unit, onReplace: () -> Unit, onMoveUp: (() -> Unit)?, onMoveDown: (() -> Unit)?, modifier: Modifier = Modifier) {
    var menu by remember { mutableStateOf(false) }
    OutlinedCard(modifier.fillMaxWidth(), colors = LogGymCardDefaults.colors()) {
        Column(Modifier.padding(LogGymSpacing.medium), verticalArrangement = Arrangement.spacedBy(LogGymSpacing.extraSmall)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(exercise.name, Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.titleMedium)
                com.loggym.ui.components.ExerciseNotebookButton(exercise.name, exercise.note, enabled = !busy, onClick = onEditNote,
                    modifier = Modifier.testTag("history-notebook-${exercise.id}"))
                if (editing) Box {
                    IconButton(onClick = { menu = true }, enabled = !busy, modifier = Modifier.testTag("history-exercise-menu-${exercise.id}")) {
                        Icon(Icons.Filled.MoreVert, stringResource(R.string.history_exercise_actions, exercise.name))
                    }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(text = { Text(stringResource(R.string.replace_exercise_menu)) }, onClick = { menu = false; onReplace() })
                        if (onMoveUp != null) DropdownMenuItem(text = { Text(stringResource(R.string.history_move_up)) }, onClick = { menu = false; onMoveUp() })
                        if (onMoveDown != null) DropdownMenuItem(text = { Text(stringResource(R.string.history_move_down)) }, onClick = { menu = false; onMoveDown() })
                    }
                }
            }
            Text(stringResource(R.string.session_prescription, exercise.target.summary(exercise.isPerSide), com.loggym.ui.util.formatRest(exercise.target.rest.seconds)),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(LogGymSpacing.extraSmall))
            exercise.sets.forEachIndexed { index, set ->
                HistorySetContent(index + 1, set, exercise.trackingType, unilateral = exercise.isUnilateral,
                    onClick = if (editing && !busy) ({ onEditSet(set) }) else null)
            }
            if (editing) Row {
                TextButton(onClick = onAddSet, enabled = !busy, modifier = Modifier.testTag("history-add-set-${exercise.id}")) {
                    Icon(Icons.Filled.Add, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(LogGymSpacing.extraSmall))
                    Text(stringResource(R.string.ui_adicionar_serie))
                }
            }
        }
    }
}

private val PtBr: Locale = Locale.forLanguageTag("pt-BR")
private val DateLabel: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE, d MMM yyyy", PtBr)
private val TimeLabel: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

/**
 * S15: data, início e término. Término antes do início é interpretado como no dia seguinte
 * (treino que atravessa a meia-noite); a duração resultante aparece antes de salvar.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditTimesDialog(session: Session, busy: Boolean, onSave: (Instant, Instant) -> Unit, onDismiss: () -> Unit) {
    val zone = ZoneId.systemDefault()
    val start = session.startedAt.atZone(zone)
    val end = (session.finishedAt ?: session.startedAt).atZone(zone)
    var date by remember { mutableStateOf(start.toLocalDate()) }
    var startTime by remember { mutableStateOf(start.toLocalTime().withSecond(0).withNano(0)) }
    var endTime by remember { mutableStateOf(end.toLocalTime().withSecond(0).withNano(0)) }
    var picker by remember { mutableStateOf<String?>(null) }
    val (newStart, newEnd) = resolveTimes(date, startTime, endTime, zone)
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("history-times-dialog"),
        title = { Text(stringResource(R.string.history_edit_times)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(LogGymSpacing.extraSmall)) {
                PickerRow(stringResource(R.string.history_edit_date), DateLabel.format(date).replace(".", "")
                    .replaceFirstChar { it.titlecase(PtBr) }, "history-times-date") { picker = "date" }
                PickerRow(stringResource(R.string.history_edit_start), TimeLabel.format(startTime), "history-times-start") { picker = "start" }
                PickerRow(stringResource(R.string.history_edit_end), TimeLabel.format(endTime) +
                    if (newEnd.atZone(zone).toLocalDate() != date) " " + stringResource(R.string.history_edit_next_day) else "",
                    "history-times-end") { picker = "end" }
                Text(stringResource(R.string.history_edit_duration, compactDuration(java.time.Duration.between(newStart, newEnd).seconds)),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(newStart, newEnd) }, enabled = !busy, modifier = Modifier.testTag("history-times-save")) {
                Text(stringResource(R.string.ui_salvar))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !busy) { Text(stringResource(R.string.ui_cancelar)) } },
    )
    when (picker) {
        "date" -> {
            val state = rememberDatePickerState(initialSelectedDateMillis = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())
            DatePickerDialog(
                onDismissRequest = { picker = null },
                confirmButton = {
                    TextButton(onClick = {
                        state.selectedDateMillis?.let { date = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate() }
                        picker = null
                    }) { Text(stringResource(R.string.ui_ok)) }
                },
                dismissButton = { TextButton(onClick = { picker = null }) { Text(stringResource(R.string.ui_cancelar)) } },
            ) { DatePicker(state) }
        }
        "start", "end" -> {
            val initial = if (picker == "start") startTime else endTime
            val state = rememberTimePickerState(initial.hour, initial.minute, is24Hour = true)
            AlertDialog(
                onDismissRequest = { picker = null },
                text = { TimePicker(state) },
                confirmButton = {
                    TextButton(onClick = {
                        val chosen = LocalTime.of(state.hour, state.minute)
                        if (picker == "start") startTime = chosen else endTime = chosen
                        picker = null
                    }) { Text(stringResource(R.string.ui_ok)) }
                },
                dismissButton = { TextButton(onClick = { picker = null }) { Text(stringResource(R.string.ui_cancelar)) } },
            )
        }
    }
}

/** Início e término absolutos; término anterior ao início vai para o dia seguinte. */
internal fun resolveTimes(date: LocalDate, start: LocalTime, end: LocalTime, zone: ZoneId): Pair<Instant, Instant> {
    val startAt = date.atTime(start).atZone(zone).toInstant()
    val endDate = if (end.isBefore(start)) date.plusDays(1) else date
    return startAt to endDate.atTime(end).atZone(zone).toInstant()
}

@Composable
private fun PickerRow(label: String, value: String, tag: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(onClick = onClick).testTag(tag),
        verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.primary)
    }
}

/** S15: edição dos valores de uma série concluída, com remoção. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditSetSheet(exercise: SessionExercise, set: SessionSet, number: Int, error: Int?, busy: Boolean,
    onSave: (com.loggym.ui.session.SetEntry) -> Unit, onRemove: () -> Unit, onDismiss: () -> Unit) {
    val timed = exercise.trackingType == TrackingType.TIME
    val initial = remember(set.id) { com.loggym.ui.session.SetEntry.from(set) }
    var weight by remember(set.id) { mutableStateOf(initial.weight) }
    var reps by remember(set.id) { mutableStateOf(initial.reps) }
    var duration by remember(set.id) { mutableStateOf(initial.duration) }
    var split by remember(set.id) { mutableStateOf(exercise.isUnilateral && initial.sidesSplit) }
    var weightRight by remember(set.id) { mutableStateOf(initial.weightRight) }
    var repsRight by remember(set.id) { mutableStateOf(initial.repsRight) }
    var durationRight by remember(set.id) { mutableStateOf(initial.durationRight) }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        modifier = Modifier.testTag("history-set-editor-${set.id}")) {
        Column(Modifier.fillMaxWidth().padding(horizontal = LogGymSpacing.screen).padding(bottom = LogGymSpacing.screen),
            verticalArrangement = Arrangement.spacedBy(LogGymSpacing.medium)) {
            Text(stringResource(R.string.history_edit_set_title, number, exercise.name), Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleMedium)
            if (exercise.isUnilateral) Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.set_sides_split), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                Switch(split, { value ->
                    if (value && !split) { weightRight = weight; repsRight = reps; durationRight = duration }
                    split = value
                }, modifier = Modifier.testTag("history-set-split"))
            }
            if (split) Text(stringResource(R.string.set_sheet_reps_left), style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.medium)) {
                if (timed) {
                    LabeledField(stringResource(R.string.history_edit_duration_label), duration, { duration = it }, KeyboardType.Number, error != null, Modifier.weight(1f))
                    LabeledField(stringResource(R.string.history_edit_weight_label), weight, { weight = it }, KeyboardType.Decimal, error != null, Modifier.weight(1f))
                } else {
                    LabeledField(stringResource(R.string.history_edit_weight_label), weight, { weight = it }, KeyboardType.Decimal, error != null, Modifier.weight(1f))
                    LabeledField(stringResource(R.string.history_edit_reps_label), reps, { reps = it }, KeyboardType.Number, error != null, Modifier.weight(1f))
                }
            }
            if (split) {
                Text(stringResource(R.string.set_sheet_reps_right), style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.medium)) {
                    if (timed) {
                        LabeledField(stringResource(R.string.history_edit_duration_label), durationRight, { durationRight = it }, KeyboardType.Number, error != null, Modifier.weight(1f))
                        LabeledField(stringResource(R.string.history_edit_weight_label), weightRight, { weightRight = it }, KeyboardType.Decimal, error != null, Modifier.weight(1f))
                    } else {
                        LabeledField(stringResource(R.string.history_edit_weight_label), weightRight, { weightRight = it }, KeyboardType.Decimal, error != null, Modifier.weight(1f))
                        LabeledField(stringResource(R.string.history_edit_reps_label), repsRight, { repsRight = it }, KeyboardType.Number, error != null, Modifier.weight(1f))
                    }
                }
            }
            error?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onRemove, enabled = !busy, modifier = Modifier.testTag("history-set-remove")) {
                    Text(stringResource(R.string.history_edit_remove_set), color = MaterialTheme.colorScheme.error)
                }
                Spacer(Modifier.weight(1f))
                Button(onClick = { onSave(com.loggym.ui.session.SetEntry(weight, reps, duration, split,
                    if (split) weightRight else "", if (split) repsRight else "", if (split) durationRight else "")) }, enabled = !busy, modifier = Modifier.testTag("history-set-save")) {
                    Text(stringResource(R.string.ui_salvar))
                }
            }
        }
    }
}

@Composable
private fun LabeledField(label: String, value: String, onChange: (String) -> Unit, keyboard: KeyboardType, isError: Boolean, modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(LogGymSpacing.extraSmall)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        CompactNumberField(value, onChange, label, Modifier.fillMaxWidth(), isError = isError, keyboardType = keyboard, imeAction = ImeAction.Done)
    }
}
