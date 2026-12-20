package com.loggym.ui.statistics

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.loggym.R
import com.loggym.ui.components.EmptyState
import com.loggym.ui.components.LoadError
import com.loggym.ui.components.LoadingState
import com.loggym.ui.theme.LogGymSpacing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatisticsScreen(
    onOpenDay: ((java.time.LocalDate) -> Unit)? = null,
    viewModel: StatisticsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.statistics_title), Modifier.semantics { heading() }) },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(LogGymSpacing.screen),
            verticalArrangement = Arrangement.spacedBy(LogGymSpacing.medium),
        ) {
            when {
                state.isLoading -> item(key = "loading") { LoadingState() }
                state.failed -> item(key = "error") {
                    LoadError(viewModel::retry, stringResource(R.string.statistics_load_error))
                }
                state.overview == null -> item(key = "empty") {
                    EmptyState(stringResource(R.string.statistics_empty))
                }
                else -> {
                    state.activity?.let { activity -> item(key = "activity") { ActivityCard(activity, onDayClick = onOpenDay) } }
                    item(key = "summary") { HistorySummary(state.overview!!) }
                }
            }
        }
    }
}
