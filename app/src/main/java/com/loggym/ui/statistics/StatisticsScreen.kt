package com.loggym.ui.statistics

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.loggym.R
import com.loggym.domain.model.MuscleGroupId
import com.loggym.domain.model.TrackingType
import com.loggym.ui.components.EmptyState
import com.loggym.ui.components.LoadError
import com.loggym.ui.components.LoadingState
import com.loggym.ui.history.EXERCISE_HISTORY_RECORDS
import com.loggym.ui.history.ExerciseHistoryHost
import com.loggym.ui.theme.LogGymSpacing

private fun StatisticsTab.labelRes() = when (this) {
    StatisticsTab.GENERAL -> R.string.statistics_tab_general
    StatisticsTab.MUSCLES -> R.string.statistics_tab_muscles
    StatisticsTab.EXERCISES -> R.string.statistics_tab_exercises
    StatisticsTab.PLAN -> R.string.statistics_tab_plan
}

/** UX-FB-35: uma aba por pergunta. Geral reúne o que já existia e resume a semana. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatisticsScreen(
    onOpenDay: ((java.time.LocalDate) -> Unit)? = null,
    onOpenMuscle: (MuscleGroupId, com.loggym.domain.logic.StatisticsWindow) -> Unit = { _, _ -> },
    onOpenSession: (Long) -> Unit = {},
    viewModel: StatisticsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    var exercise by rememberSaveable(saver = ExerciseTargetSaver) { mutableStateOf(null) }
    Scaffold(
        topBar = {
            TopAppBar(title = { Text(stringResource(R.string.statistics_title), Modifier.semantics { heading() }) })
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            // Rolável: com fonte grande os quatro nomes não cabem em telas estreitas.
            PrimaryScrollableTabRow(state.tab.ordinal, edgePadding = LogGymSpacing.small, minTabWidth = 72.dp,
                containerColor = androidx.compose.ui.graphics.Color.Transparent) {
                StatisticsTab.entries.forEach { tab ->
                    Tab(state.tab == tab, { viewModel.selectTab(tab) }, text = { Text(stringResource(tab.labelRes()), maxLines = 1) },
                        modifier = Modifier.testTag("statistics-tab-${tab.name}"))
                }
            }
            // Cada aba tem a própria rolagem.
            key(state.tab) {
                val list = rememberLazyListState()
                LazyColumn(Modifier.fillMaxSize().testTag("statistics-list"), list, PaddingValues(LogGymSpacing.screen),
                    verticalArrangement = Arrangement.spacedBy(LogGymSpacing.medium)) {
                    when {
                        state.isLoading -> item(key = "loading") { LoadingState() }
                        state.failed -> item(key = "error") { LoadError(viewModel::retry, stringResource(R.string.statistics_load_error)) }
                        state.overview == null -> item(key = "empty") { EmptyState(stringResource(R.string.statistics_empty)) }
                        else -> when (state.tab) {
                            StatisticsTab.GENERAL -> generalItems(state, onOpenDay, viewModel::selectTab)
                            StatisticsTab.MUSCLES -> muscleItems(state, viewModel::selectWindow) { onOpenMuscle(it, state.window) }
                            StatisticsTab.EXERCISES -> exerciseItems(state, query, viewModel::onQueryChange, viewModel::selectOrder) {
                                exercise = ExerciseTargetRef(it.exerciseId, it.name, it.trackingType)
                            }
                            StatisticsTab.PLAN -> planItems(state, viewModel::selectPeriod, onOpenSession)
                        }
                    }
                }
            }
        }
    }
    exercise?.let { target ->
        ExerciseHistoryHost(target.id, target.name, target.type, onClose = { exercise = null }, initialTab = EXERCISE_HISTORY_RECORDS)
    }
}

/** Exercício com a folha aberta; sobrevive à rotação mesmo que ele não exista mais no cadastro. */
internal data class ExerciseTargetRef(val id: Long, val name: String, val type: TrackingType)

internal val ExerciseTargetSaver = androidx.compose.runtime.saveable.Saver<MutableState<ExerciseTargetRef?>, ArrayList<String>>(
    save = { state -> state.value?.let { arrayListOf(it.id.toString(), it.name, it.type.name) } ?: arrayListOf() },
    restore = { saved -> mutableStateOf(saved.takeIf { it.size == 3 }?.let { ExerciseTargetRef(it[0].toLong(), it[1], TrackingType.valueOf(it[2])) }) })

private fun LazyListScope.generalItems(state: StatisticsUiState, onOpenDay: ((java.time.LocalDate) -> Unit)?, onSelectTab: (StatisticsTab) -> Unit) {
    state.week?.let { week -> item(key = "week") { WeekCard(week, onSelectTab) } }
    state.activity?.let { activity -> item(key = "activity") { ActivityCard(activity, onDayClick = onOpenDay) } }
    item(key = "summary") { HistorySummary(state.overview!!) }
    state.durations?.let { durations -> item(key = "durations") { DurationsCard(durations) } }
}
