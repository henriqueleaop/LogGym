package com.loggym.ui.history

import com.loggym.ui.components.EmptyArt
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.loggym.R
import com.loggym.domain.model.ExerciseHistoryStats
import com.loggym.domain.model.TrackingType
import com.loggym.domain.model.summary
import com.loggym.ui.components.LogGymSheet
import com.loggym.ui.components.LogGymSheetHeader
import com.loggym.ui.components.EmptyState
import com.loggym.ui.components.LoadingState
import com.loggym.ui.theme.LogGymSpacing
import com.loggym.ui.util.formatDay

/** Histórico de um exercício por cima do treino, sem sair dele. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseHistorySheet(name: String, state: ExerciseHistoryUiState, onClose: () -> Unit, onMore: () -> Unit, onRetry: () -> Unit) {
    LogGymSheet(onClose) {
        LogGymSheetHeader(stringResource(R.string.exercise_history_title, name), stringResource(R.string.exercise_history_close), onClose)
        ExerciseHistoryContent(state, onMore, onRetry)
    }
}

/** O mesmo conteúdo em tela própria, aberta pelas Estatísticas e pela visão rápida da biblioteca. */
@Composable
fun ExerciseHistoryScreen(exerciseId: Long, name: String, type: TrackingType, onBack: () -> Unit,
    viewModel: ExerciseHistoryViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(exerciseId, type) { viewModel.open(exerciseId, type) }
    // Um nome longo ocupa duas linhas enquanto elas cabem na altura fixa da barra.
    val lines = if (androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.3f) 1 else 2
    Scaffold(topBar = { HistoryTopBar(name, onBack, titleStyle = MaterialTheme.typography.titleMedium, maxLines = lines) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(top = LogGymSpacing.small).testTag("exercise-screen")) {
            ExerciseHistoryContent(state, viewModel::more, viewModel::retry)
        }
    }
}

/** Resumo e as abas, na ordem de [ExerciseHistoryTab]; começa sempre pela evolução. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ColumnScope.ExerciseHistoryContent(state: ExerciseHistoryUiState, onMore: () -> Unit, onRetry: () -> Unit) {
    val type = state.type
    // Só no primeiro quadro, antes de saber qual exercício abrir.
    if (type == null) { LoadingState(Modifier.padding(horizontal = LogGymSpacing.screen)); return }
    ExerciseHistoryStatsLine(state.stats, Modifier.padding(horizontal = 16.dp))
    // UX-FB-46: um exercício nunca treinado não tem evolução, recordes nem treinos para separar em abas.
    if (state.entries.isEmpty() && !state.loading && !state.failed) {
        EmptyState(stringResource(R.string.exercise_history_empty), Modifier.padding(horizontal = LogGymSpacing.screen), EmptyArt.STATISTICS)
        return
    }
    var tab by rememberSaveable { mutableStateOf(ExerciseHistoryTab.PROGRESS) }
    val tabs: @Composable () -> Unit = {
        ExerciseHistoryTab.entries.forEach { item ->
            Tab(tab == item, { tab = item }, text = { Text(stringResource(item.label), maxLines = 1) }, modifier = Modifier.testTag("exercise-history-tab-${item.name}"))
        }
    }
    // Com fonte grande os três nomes não cabem em partes iguais: a linha passa a rolar.
    val transparent = androidx.compose.ui.graphics.Color.Transparent
    if (androidx.compose.ui.platform.LocalDensity.current.fontScale >= 1.3f) PrimaryScrollableTabRow(tab.ordinal, containerColor = transparent, edgePadding = 0.dp, minTabWidth = 72.dp, tabs = tabs)
    else PrimaryTabRow(tab.ordinal, containerColor = transparent, tabs = tabs)
    if (tab == ExerciseHistoryTab.PROGRESS) ExerciseProgressPane(state, type, onRetry)
    else if (tab == ExerciseHistoryTab.RECORDS) ExerciseRecordsPane(state, type, onRetry)
    else LazyColumn(Modifier.fillMaxWidth().weight(1f, fill = false).testTag("exercise-sessions"), contentPadding = PaddingValues(LogGymSpacing.screen),
        verticalArrangement = Arrangement.spacedBy(LogGymSpacing.medium)) {
        state.entries.forEachIndexed { sessionIndex, entry ->
            if (sessionIndex > 0) item(key = "divider-${entry.session.id}") {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
            item(key = "session-${entry.session.id}") {
                Text(entry.session.startedAt.formatDay(), style = MaterialTheme.typography.titleMedium)
                val context = listOf(entry.session.planName, entry.session.workoutName)
                    .map { it.trim() }.filter { it.isNotEmpty() }.joinToString(" | ")
                if (context.isNotEmpty()) Text(context, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            entry.occurrences.forEachIndexed { index, occurrence ->
                item(key = "occurrence-${occurrence.id}") {
                    com.loggym.ui.components.ExerciseTitle(occurrence)
                    if (entry.occurrences.size > 1) Text(stringResource(R.string.exercise_history_occurrence, index + 1))
                    Text(stringResource(R.string.session_prescription, occurrence.target.summary(occurrence.isPerSide), com.loggym.ui.util.formatRest(occurrence.target.rest.seconds)))
                }
                // S15: séries em linhas compactas, no mesmo formato do detalhe do histórico.
                item(key = "sets-${occurrence.id}") {
                    Column {
                        occurrence.sets.forEachIndexed { number, set -> HistorySetContent(number + 1, set, occurrence.trackingType, unilateral = occurrence.isUnilateral, loadMode = occurrence.loadMode) }
                        com.loggym.ui.components.ExerciseNoteText(occurrence.note)
                    }
                }
            }
        }
        if (state.loading) item { LoadingState() }
        if (state.failed) item { HistoryError(onRetry) }
        else if (!state.loading && state.nextCursor != null) item {
            TextButton(onClick = onMore) { Text(stringResource(R.string.exercise_history_more)) }
        }
    }
}

/** RF-170: linha de resumo do painel individual; omitida sem série concluída. */
@Composable
private fun ExerciseHistoryStatsLine(stats: ExerciseHistoryStats?, modifier: Modifier = Modifier) {
    val last = stats?.lastStartedAt ?: return
    if (stats.sessionCount <= 0) return
    Text(
        pluralStringResource(R.plurals.exercise_history_stats, stats.sessionCount, stats.sessionCount, last.formatDay()),
        modifier.testTag("exercise-history-stats"),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

internal enum class ExerciseHistoryTab(val label: Int) {
    PROGRESS(R.string.exercise_history_tab_progress),
    RECORDS(R.string.exercise_history_tab_records),
    SESSIONS(R.string.exercise_history_tab_sessions),
}

/** Visão rápida aberta na biblioteca: só a evolução. Recordes e treinos ficam em [onOpenFull], e Voltar de lá retorna a esta folha. */
@Composable
internal fun ExerciseHistoryHost(exerciseId: Long, name: String, type: TrackingType, onClose: () -> Unit, onOpenFull: () -> Unit,
    viewModel: ExerciseHistoryViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(exerciseId, type) { viewModel.open(exerciseId, type) }
    val close = { viewModel.close(); onClose() }
    LogGymSheet(close, Modifier.testTag("exercise-history-quick")) {
        LogGymSheetHeader(stringResource(R.string.exercise_history_title, name), stringResource(R.string.exercise_history_close), close)
        val opened = state.type
        if (opened == null) { LoadingState(Modifier.padding(horizontal = LogGymSpacing.screen)); return@LogGymSheet }
        ExerciseHistoryStatsLine(state.stats, Modifier.padding(horizontal = LogGymSpacing.screen))
        Box(Modifier.weight(1f, fill = false)) { ExerciseProgressPane(state, opened, viewModel::retry) }
        // Sem treino, a tela completa também estaria vazia. O botão fica fora da rolagem, sempre à vista.
        if ((state.stats?.sessionCount ?: 0) > 0) FilledTonalButton(onOpenFull,
            Modifier.fillMaxWidth().padding(horizontal = LogGymSpacing.screen, vertical = LogGymSpacing.small).testTag("exercise-history-full")) {
            Text(stringResource(R.string.exercise_history_full))
        }
    }
}
