package com.loggym.ui.statistics

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.loggym.R
import com.loggym.domain.model.TrainingDurations
import com.loggym.ui.history.compactDuration
import com.loggym.ui.theme.LogGymSpacing

/** Os três números da semana; cada um leva à aba que o explica. */
@Composable
internal fun WeekCard(week: WeekSummary, onSelectTab: (StatisticsTab) -> Unit) {
    StatisticsCard(stringResource(R.string.history_filter_week), Modifier.testTag("week-card")) {
        Row(horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.medium)) {
            WeekValue(week.sets.toString(), pluralStringResource(R.plurals.week_sets, week.sets), "week-sets") { onSelectTab(StatisticsTab.MUSCLES) }
            WeekValue(week.records.toString(), pluralStringResource(R.plurals.week_records, week.records), "week-records") { onSelectTab(StatisticsTab.EXERCISES) }
            WeekValue(week.adherence?.let { stringResource(R.string.percent, it.percent) } ?: stringResource(R.string.history_summary_unavailable),
                stringResource(R.string.week_plan), "week-plan") { onSelectTab(StatisticsTab.PLAN) }
        }
    }
}

@Composable
private fun RowScope.WeekValue(value: String, label: String, tag: String, onClick: () -> Unit) {
    Column(Modifier.weight(1f).heightIn(min = LogGymSpacing.touchTarget).testTag(tag).clickable(role = Role.Button, onClick = onClick)
        .semantics(mergeDescendants = true) {}) {
        Text(value, style = MaterialTheme.typography.titleLarge)
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
internal fun DurationsCard(durations: TrainingDurations) {
    StatisticsCard(stringResource(R.string.durations_title), Modifier.testTag("durations-card")) {
        Column(Modifier.semantics(mergeDescendants = true) {}) {
            Text(compactDuration(durations.totalSeconds), Modifier.testTag("durations-total"), style = MaterialTheme.typography.titleLarge)
            Hint(stringResource(R.string.durations_total))
        }
        durations.workouts.forEach { workout ->
            Row(Modifier.fillMaxWidth().padding(top = 2.dp).semantics(mergeDescendants = true) {}, verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.medium)) {
                Column(Modifier.weight(1f)) {
                    Text(workout.workoutName, style = MaterialTheme.typography.bodyLarge)
                    Hint(pluralStringResource(R.plurals.history_month_count, workout.count, workout.count))
                }
                Text(stringResource(R.string.durations_average, compactDuration(workout.averageSeconds)), style = MaterialTheme.typography.bodyLarge)
            }
        }
        Hint(stringResource(R.string.durations_hint))
    }
}
