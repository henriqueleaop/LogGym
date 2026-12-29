package com.loggym.ui.components

import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.loggym.ui.theme.LogGymSpacing
import com.loggym.ui.util.formatDay
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import com.loggym.R
import com.loggym.domain.model.InputRules

/** 0.6.1: anotação do exercício no treino, exibida discreta abaixo da prescrição. */
@Composable
internal fun ExerciseNoteText(note: String?, modifier: Modifier = Modifier) {
    if (note.isNullOrBlank()) return
    val description = stringResource(R.string.exercise_note_a11y, note)
    Row(modifier.fillMaxWidth().padding(top = 2.dp).clearAndSetSemantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Top) {
        Icon(Icons.Filled.Edit, null, Modifier.padding(top = 2.dp).size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(note, style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Observação do exercício e da variação, que vale para todos os treinos. */
@Composable
internal fun StandingNote(note: String, modifier: Modifier = Modifier) =
    Surface(modifier.fillMaxWidth().testTag("standing-note").semantics(mergeDescendants = true) {}, MaterialTheme.shapes.medium, MaterialTheme.colorScheme.surfaceContainerHigh) {
        Row(Modifier.padding(LogGymSpacing.medium), horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.medium), verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(R.drawable.ic_notebook), stringResource(R.string.ui_minha_observacao), Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
            Text(note, style = MaterialTheme.typography.bodyMedium)
        }
    }

/** UX-FB-24: botão do caderninho no cabeçalho do exercício; preenchido quando há anotação. O ponto avisa da observação ([StandingNote]). */
@Composable
internal fun ExerciseNotebookButton(exerciseName: String, note: String?, enabled: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier,
    hasStandingNote: Boolean = false) {
    val standing = stringResource(R.string.exercise_notebook_standing)
    val hasNote = !note.isNullOrBlank()
    IconButton(onClick = onClick, enabled = enabled, modifier = modifier.semantics { if (hasStandingNote) stateDescription = standing }) {
        BadgedBox(badge = { if (hasStandingNote) Badge(containerColor = MaterialTheme.colorScheme.primary) }) { Icon(painterResource(if (hasNote) R.drawable.ic_notebook_filled else R.drawable.ic_notebook),
            stringResource(if (hasNote) R.string.exercise_notebook_open_with_note else R.string.exercise_notebook_open, exerciseName),
            tint = if (hasNote) MaterialTheme.colorScheme.primary else LocalContentColor.current) }
    }
}

/**
 * UX-FB-24: caderninho do exercício. A anotação deste treino fica no topo (editável quando [editable]);
 * abaixo, as anotações de treinos anteriores, só leitura. Texto em branco apaga.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ExerciseNotebookSheet(
    exerciseName: String,
    note: String?,
    editable: Boolean,
    busy: Boolean,
    previous: ExerciseNotesUiState,
    showPrevious: Boolean,
    onSave: (String) -> Unit,
    onMore: () -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
    standingNote: String? = null,
) {
    var text by rememberSaveable(exerciseName, note) { mutableStateOf(note.orEmpty()) }
    LogGymSheet({ if (!busy) onDismiss() }, Modifier.testTag("exercise-notebook")) {
        LogGymSheetHeader(stringResource(R.string.exercise_note_title, exerciseName), stringResource(R.string.exercise_notebook_close), onDismiss, enabled = !busy)
        LazyColumn(Modifier.fillMaxWidth().weight(1f, fill = false), contentPadding = PaddingValues(LogGymSpacing.screen),
            verticalArrangement = Arrangement.spacedBy(LogGymSpacing.small)) {
            if (standingNote != null) item(key = "standing") { StandingNote(standingNote) }
            item(key = "current") {
                Column(verticalArrangement = Arrangement.spacedBy(LogGymSpacing.small)) {
                    Text(stringResource(R.string.exercise_notebook_current), Modifier.semantics { heading() },
                        style = MaterialTheme.typography.titleMedium)
                    if (editable) {
                        SupportedField("${text.length}/${InputRules.SESSION_NOTE_MAX_LENGTH}", supportModifier = Modifier.testTag("exercise-note-counter")) {
                            OutlinedTextField(
                                value = text,
                                onValueChange = { text = it.take(InputRules.SESSION_NOTE_MAX_LENGTH) },
                                label = { Text(stringResource(R.string.exercise_note_label)) },
                                placeholder = { Text(stringResource(R.string.exercise_note_placeholder)) },
                                minLines = 3,
                                enabled = !busy,
                                modifier = Modifier.fillMaxWidth().testTag("exercise-note-field"),
                            )
                        }
                        // FlowRow: com fonte grande, Salvar desce para a linha de baixo em vez de ser espremido.
                        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                            verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (!note.isNullOrBlank()) TextButton(onClick = { onSave("") }, enabled = !busy,
                                modifier = Modifier.testTag("exercise-note-remove")) { Text(stringResource(R.string.exercise_note_remove)) }
                            Button(onClick = { onSave(text) }, enabled = !busy && text.trim() != note.orEmpty(),
                                modifier = Modifier.testTag("exercise-note-save")) { Text(stringResource(R.string.exercise_note_save)) }
                        }
                    } else Text(note?.takeIf { it.isNotBlank() } ?: stringResource(R.string.exercise_notebook_current_empty),
                        Modifier.testTag("exercise-note-current"), style = MaterialTheme.typography.bodyMedium,
                        color = if (note.isNullOrBlank()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface)
                }
            }
            if (showPrevious) {
                item(key = "previous-title") {
                    Column {
                        HorizontalDivider(Modifier.padding(vertical = LogGymSpacing.small), color = MaterialTheme.colorScheme.outlineVariant)
                        Text(stringResource(R.string.exercise_notebook_previous), Modifier.semantics { heading() },
                            style = MaterialTheme.typography.titleMedium)
                    }
                }
                if (previous.loaded && previous.notes.isEmpty() && !previous.loading && !previous.failed) item(key = "previous-empty") {
                    Text(stringResource(R.string.exercise_notebook_previous_empty), style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                items(previous.notes, key = { "note-${it.sessionExerciseId}" }) { entry ->
                    val context = listOf(entry.startedAt.formatDay(), entry.workoutName.trim()).filter { it.isNotEmpty() }.joinToString(" · ")
                    Column(Modifier.fillMaxWidth().padding(vertical = LogGymSpacing.extraSmall).semantics(mergeDescendants = true) {}
                        .testTag("exercise-note-previous-${entry.sessionExerciseId}")) {
                        Text(context, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(entry.note, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                if (previous.loading) item(key = "previous-loading") { LoadingState() }
                if (previous.failed) item(key = "previous-error") { LoadError(onRetry, stringResource(R.string.exercise_notebook_previous_error)) }
                else if (!previous.loading && previous.nextCursor != null) item(key = "previous-more") {
                    TextButton(onClick = onMore, modifier = Modifier.testTag("exercise-note-more")) { Text(stringResource(R.string.exercise_history_more)) }
                }
            }
        }
    }
}
