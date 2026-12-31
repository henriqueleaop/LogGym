package com.loggym.ui.history

import com.loggym.ui.components.EmptyArt
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import com.loggym.R
import com.loggym.domain.logic.ExerciseRecords
import com.loggym.domain.logic.SessionMetrics
import com.loggym.domain.logic.WeightFormat
import com.loggym.domain.model.TrackingType
import com.loggym.ui.components.EmptyState
import com.loggym.ui.components.InfoTip
import com.loggym.ui.components.LoadingState
import com.loggym.ui.components.SectionHeading
import com.loggym.ui.theme.LogGymSpacing
import com.loggym.ui.util.formatDay
import com.loggym.ui.util.recordValue

/** UX-FB-35: melhores marcas do exercício. Só treinos completos, como na evolução. */
@Composable
internal fun ExerciseRecordsPane(state: ExerciseHistoryUiState, type: TrackingType, onRetry: () -> Unit) {
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(LogGymSpacing.screen).testTag("exercise-records"),
        verticalArrangement = Arrangement.spacedBy(LogGymSpacing.small)) {
        when {
            state.stats == null && state.loading -> { LoadingState(); return@Column }
            state.stats == null && state.failed -> { HistoryError(onRetry); return@Column }
        }
        val standing = remember(state.performed) { ExerciseRecords.standings(state.performed).firstOrNull()?.takeIf { it.sessionCount > 0 } }
        if (standing == null) { EmptyState(stringResource(R.string.records_empty), art = EmptyArt.STATISTICS); return@Column }
        val records = remember(state.performed) { ExerciseRecords.all(state.performed).asReversed() }
        val loads = remember(state.performed) { ExerciseRecords.bestByLoad(state.performed) }
        val volume = state.progress.filter { it.volumeKg != null }.maxByOrNull { it.volumeKg!! }
        Column {
            Text(recordValue(standing.bestMark, standing.bestDurationSeconds), Modifier.testTag("records-best"), style = MaterialTheme.typography.headlineMedium)
            val timed = type == TrackingType.TIME
            val label = stringResource(if (timed) R.string.progress_max_duration else R.string.records_best_set)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                InfoTip(label, stringResource(when {
                    timed -> R.string.records_best_time_info
                    standing.loadMode?.lessIsHarder == true -> R.string.records_best_assisted_info
                    else -> R.string.records_best_set_info
                }))
            }
        }
        if (standing.reachedTopOfTarget) Text(stringResource(R.string.records_top_of_target_long), Modifier.testTag("records-top"),
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
        if (volume != null) RecordRow(stringResource(R.string.records_best_volume), SessionMetrics.formatVolumeKg(volume.volumeKg), volume.startedAt.formatDay())
        if (loads.isNotEmpty()) {
            SectionHeading(stringResource(if (standing.loadMode?.lessIsHarder == true) R.string.records_by_assistance else R.string.records_by_load))
            loads.forEachIndexed { index, best ->
                if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                RecordRow("${WeightFormat.format(best.weightKg)} kg", pluralStringResource(R.plurals.repetitions, best.reps, best.reps), best.startedAt.formatDay())
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            SectionHeading(stringResource(R.string.records_latest))
            InfoTip(stringResource(R.string.records_latest), stringResource(R.string.records_info))
        }
        if (records.isEmpty()) Text(stringResource(R.string.records_none), style = MaterialTheme.typography.bodyMedium)
        records.take(MAX_RECORDS).forEachIndexed { index, record ->
            if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            RecordRow(stringResource(record.labelRes()), recordValue(record.mark, record.durationSeconds), record.startedAt.formatDay())
        }
    }
}

private const val MAX_RECORDS = 10

private fun com.loggym.domain.logic.ExerciseRecord.labelRes() = when (kind) {
    com.loggym.domain.logic.RecordKind.LOAD -> if (loadMode?.lessIsHarder == true) R.string.records_kind_assistance else R.string.records_kind_load
    com.loggym.domain.logic.RecordKind.REPS -> R.string.records_kind_reps
    com.loggym.domain.logic.RecordKind.DURATION -> R.string.records_kind_duration
}

@Composable
private fun RecordRow(label: String, value: String, date: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = LogGymSpacing.extraSmall).semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.medium)) {
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyLarge)
            Text(date, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(value, style = MaterialTheme.typography.titleMedium)
    }
}
