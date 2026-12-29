package com.loggym.ui.statistics

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.loggym.R
import com.loggym.domain.logic.ExerciseStanding
import com.loggym.domain.logic.StatisticsPeriod
import com.loggym.domain.model.MuscleGroupId
import com.loggym.ui.components.EmptyAction
import com.loggym.ui.components.EmptyArt
import com.loggym.ui.components.EmptyScreen
import com.loggym.ui.components.LoadError
import com.loggym.ui.components.LoadingState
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
    onOpenMuscle: (MuscleGroupId, StatisticsPeriod, Long?) -> Unit = { _, _, _ -> },
    onOpenExercise: (ExerciseStanding) -> Unit = {},
    onOpenSession: (Long) -> Unit = {},
    onGoHome: () -> Unit = {},
    viewModel: StatisticsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    val muscleOrder by viewModel.muscleOrder.collectAsStateWithLifecycle()
    // Cada aba tem a própria rolagem, mantida ao trocar de aba e ao voltar de um detalhe.
    val lists = StatisticsTab.entries.associateWith { rememberLazyListState() }
    Scaffold(
        topBar = {
            TopAppBar(title = { Text(stringResource(R.string.statistics_title), Modifier.semantics { heading() }) })
        },
    ) { padding ->
        // UX-FB-46: sem nenhum treino, abas vazias só levariam a mais telas sem nada.
        if (!state.isLoading && !state.failed && state.overview == null) EmptyScreen(EmptyArt.STATISTICS, stringResource(R.string.statistics_empty_title),
            stringResource(R.string.statistics_empty), Modifier.padding(padding), EmptyAction(stringResource(R.string.empty_go_home), onClick = onGoHome))
        else Column(Modifier.fillMaxSize().padding(padding)) {
            // Rolável: com fonte grande os quatro nomes não cabem em telas estreitas.
            PrimaryScrollableTabRow(state.tab.ordinal, edgePadding = LogGymSpacing.small, minTabWidth = 72.dp,
                containerColor = androidx.compose.ui.graphics.Color.Transparent) {
                StatisticsTab.entries.forEach { tab ->
                    Tab(state.tab == tab, { viewModel.selectTab(tab) }, text = { Text(stringResource(tab.labelRes()), maxLines = 1) },
                        modifier = Modifier.testTag("statistics-tab-${tab.name}"))
                }
            }
            // Fora da lista: com um único item ela perderia a posição a que precisa voltar.
            if (state.isLoading) LoadingState(Modifier.padding(LogGymSpacing.screen))
            else key(state.tab) {
                LazyColumn(Modifier.fillMaxSize().testTag("statistics-list"), lists.getValue(state.tab), PaddingValues(LogGymSpacing.screen),
                    verticalArrangement = Arrangement.spacedBy(LogGymSpacing.medium)) {
                    when {
                        state.failed -> item(key = "error") { LoadError(viewModel::retry, stringResource(R.string.statistics_load_error)) }
                        else -> when (state.tab) {
                            StatisticsTab.GENERAL -> generalItems(state, onOpenDay, viewModel::selectTab)
                            StatisticsTab.MUSCLES -> muscleItems(state, muscleOrder, viewModel::selectMusclePeriod, viewModel::selectVersion,
                                viewModel::selectMuscleOrder, viewModel::selectClassification) { onOpenMuscle(it, state.musclePeriod, state.comparison.selected?.version?.id) }
                            StatisticsTab.EXERCISES -> exerciseItems(state, query, viewModel::onQueryChange, viewModel::selectGroup,
                                viewModel::selectPlan, viewModel::selectWorkout, viewModel::selectOrder,
                                viewModel::clearExerciseFilters, onOpenExercise)
                            StatisticsTab.PLAN -> planItems(state, viewModel::selectPeriod, onOpenSession)
                        }
                    }
                }
            }
        }
    }
}

private fun LazyListScope.generalItems(state: StatisticsUiState, onOpenDay: ((java.time.LocalDate) -> Unit)?, onSelectTab: (StatisticsTab) -> Unit) {
    state.week?.let { week -> item(key = "week") { WeekCard(week, onSelectTab) } }
    state.activity?.let { activity -> item(key = "activity") { ActivityCard(activity, onDayClick = onOpenDay) } }
    item(key = "summary") { HistorySummary(state.overview!!) }
    state.durations?.let { durations -> item(key = "durations") { DurationsCard(durations) } }
}
