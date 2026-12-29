package com.loggym.ui.statistics

import com.loggym.domain.logic.sortedByLabel
import java.math.BigDecimal
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.loggym.R
import com.loggym.domain.logic.MuscleOverview
import com.loggym.domain.logic.PlanVersionSpan
import com.loggym.domain.logic.StatisticsPeriod
import com.loggym.domain.model.MuscleGroupId
import com.loggym.ui.components.EmptyState
import com.loggym.ui.components.LocalMuscleGroups
import com.loggym.ui.components.SortMenu
import com.loggym.ui.components.label
import com.loggym.ui.components.name
import com.loggym.ui.components.sortedMuscleGroups
import com.loggym.ui.theme.LogGymSpacing
import java.time.LocalDate
import java.time.temporal.ChronoUnit

private fun MuscleOrder.labelRes() = when (this) {
    MuscleOrder.TOTAL -> R.string.muscles_order_total
    MuscleOrder.DIRECT -> R.string.muscles_direct
    MuscleOrder.INDIRECT -> R.string.muscles_indirect
    MuscleOrder.NAME -> R.string.sort_alphabetical
}

/** O volume total e a meta decidem os empates das séries diretas e indiretas; o nome, os que ainda sobrarem. */
internal fun sortMuscles(rows: List<MuscleOverview>, order: MuscleOrder, name: (MuscleGroupId) -> String): List<MuscleOverview> {
    val byName = rows.sortedByLabel { name(it.group) }
    val byTotal = byName.sortedWith(compareByDescending<MuscleOverview> { it.perWeek.total }.thenByDescending { it.planned ?: BigDecimal.ZERO })
    return when (order) {
        MuscleOrder.TOTAL -> byTotal
        MuscleOrder.DIRECT -> byTotal.sortedByDescending { it.perWeek.direct }
        MuscleOrder.INDIRECT -> byTotal.sortedByDescending { it.perWeek.indirect }
        MuscleOrder.NAME -> byName
    }
}

internal fun LazyListScope.muscleItems(state: StatisticsUiState, order: MuscleOrder, onPeriod: (StatisticsPeriod) -> Unit, onVersion: (PlanVersionSpan?) -> Unit, onOrder: (MuscleOrder) -> Unit,
    onOpen: (MuscleGroupId) -> Unit) {
    val rows = state.muscles ?: return
    item(key = "window") {
        PeriodAndPlan(state.musclePeriod, state.comparison, state.today, state.weekStart, onPeriod, onVersion)
    }
    if (rows.isEmpty()) { item(key = "muscles-empty") { EmptyState(stringResource(R.string.muscles_empty)) }; return }
    item(key = "muscles") {
        val max = rows.maxOf { maxOf(it.perWeek.total, it.planned ?: BigDecimal.ZERO) }.toFloat()
        val withPlan = rows.any { it.planned != null }
        val resources = LocalResources.current
        val catalog = LocalMuscleGroups.current
        val sorted = remember(rows, order, resources, catalog) { sortMuscles(rows, order) { it.name(resources, catalog) } }
        StatisticsCard(stringResource(R.string.muscles_per_week), Modifier.testTag("muscles-card"), info = stringResource(R.string.muscles_info), action = {
            SortMenu(MuscleOrder.entries.map { it to stringResource(it.labelRes()) }, order, "muscles-order", onSelect = onOrder)
        }) {
            SetsLegend(withPlan)
            TargetsSinceHint(state.comparison)
            sorted.forEachIndexed { index, row ->
                if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                MuscleRow(row, max, state.today) { onOpen(row.group) }
            }
        }
    }
}

/** A partir de quantos dias sem série direta a linha avisa. */
private const val IDLE_DAYS = 7

/** Total e, quando há plano, a meta, sobre a barra. As partes de cada número ficam no detalhe; o leitor de tela já as ouve aqui. */
@Composable
private fun MuscleRow(row: MuscleOverview, max: Float, today: LocalDate, onClick: () -> Unit) {
    val total = average(row.perWeek.total)
    val spoken = "$total, " + setsDescription(row.perWeek, row.planned)
    Column(Modifier.fillMaxWidth().heightIn(min = LogGymSpacing.touchTarget).testTag("muscle-${row.group.key}")
        .clickable(role = Role.Button, onClick = onClick).padding(vertical = LogGymSpacing.extraSmall).semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(LogGymSpacing.extraSmall)) {
        Row(horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.medium)) {
            Text(row.group.label(), Modifier.weight(1f).alignByBaseline(), style = MaterialTheme.typography.titleMedium)
            Row(Modifier.alignByBaseline().clearAndSetSemantics { contentDescription = spoken }) {
                Text(total, Modifier.alignByBaseline(), style = MaterialTheme.typography.titleMedium)
                row.planned?.let { Text(stringResource(R.string.muscles_row_target, average(it)), Modifier.alignByBaseline(), style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
        }
        StatisticsBar(row.perWeek.direct.toFloat(), row.perWeek.indirect.toFloat(), row.planned?.toFloat(), max)
        val idle = row.lastDirect?.takeIf { ChronoUnit.DAYS.between(it, today) >= IDLE_DAYS }
        if (idle != null) Hint(stringResource(R.string.muscles_last_direct, daysAgo(idle, today)))
    }
}
