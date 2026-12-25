package com.loggym.ui.statistics

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import com.loggym.R
import com.loggym.domain.logic.MuscleOverview
import com.loggym.domain.logic.StatisticsWindow
import com.loggym.domain.model.MuscleGroupId
import com.loggym.ui.components.EmptyState
import com.loggym.ui.components.label
import com.loggym.ui.theme.LogGymSpacing
import java.time.LocalDate
import java.time.temporal.ChronoUnit

internal fun LazyListScope.muscleItems(state: StatisticsUiState, onWindow: (StatisticsWindow) -> Unit, onOpen: (MuscleGroupId) -> Unit) {
    val rows = state.muscles ?: return
    item(key = "window") { WindowChips(state.window, onWindow) }
    if (rows.isEmpty()) { item(key = "muscles-empty") { EmptyState(stringResource(R.string.muscles_empty)) }; return }
    item(key = "muscles") {
        val max = rows.maxOf { maxOf(it.perWeek.total, it.planned ?: java.math.BigDecimal.ZERO) }.toFloat()
        val withPlan = rows.any { it.planned != null }
        StatisticsCard(stringResource(R.string.muscles_per_week), Modifier.testTag("muscles-card")) {
            MuscleLegend(withPlan)
            rows.forEachIndexed { index, row ->
                if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                MuscleRow(row, max, state.today) { onOpen(row.group) }
            }
            Hint(stringResource(R.string.muscles_hint))
            if (withPlan) Hint(stringResource(R.string.muscles_plan_hint))
        }
    }
}

/** A partir de quantos dias sem série direta a linha avisa. */
private const val IDLE_DAYS = 7

@Composable
private fun MuscleRow(row: MuscleOverview, max: Float, today: LocalDate, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().heightIn(min = LogGymSpacing.touchTarget).testTag("muscle-${row.group.key}")
        .clickable(role = Role.Button, onClick = onClick).padding(vertical = LogGymSpacing.extraSmall).semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(LogGymSpacing.extraSmall)) {
        Row(horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.medium)) {
            Text(row.group.label(), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            Text(average(row.perWeek.total), style = MaterialTheme.typography.titleMedium)
        }
        StatisticsBar(row.perWeek.direct.toFloat(), row.perWeek.indirect.toFloat(), row.planned?.toFloat(), max)
        val idle = row.lastDirect?.takeIf { ChronoUnit.DAYS.between(it, today) >= IDLE_DAYS }
        Hint(listOfNotNull(
            stringResource(R.string.muscles_split, average(row.perWeek.direct), average(row.perWeek.indirect)),
            row.planned?.let { stringResource(R.string.muscles_plan_value, average(it)) },
            idle?.let { stringResource(R.string.muscles_last_direct, daysAgo(it, today)) },
        ).joinToString(" · "))
    }
}
