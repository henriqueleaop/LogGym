package com.loggym.ui.statistics

import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.loggym.R
import com.loggym.domain.logic.PlanVersionSpan
import com.loggym.ui.components.ChoiceDialog
import com.loggym.ui.components.ClearableFilterChip
import com.loggym.ui.components.rangeLabel
import java.time.LocalDate

/** UX-FB-40: "Push Pull Legs · 02/12/26 a 18/12/26 · 62 séries"; a vigente diz desde quando vale. */
@Composable
private fun PlanVersionSpan.label(): String {
    val dates = to?.let { rangeLabel(from, it) } ?: stringResource(R.string.muscles_compare_since, rangeLabel(from, from))
    return stringResource(R.string.muscles_compare_version, version.planName, dates,
        pluralStringResource(R.plurals.history_sets, version.totalSets, version.totalSets))
}

/** Com que meta comparar: a de cada época ou uma versão do plano. Sem nenhuma versão registrada, não aparece. */
@Composable
internal fun PlanComparisonChip(comparison: PlanComparison, today: LocalDate, onSelect: (PlanVersionSpan?) -> Unit) {
    if (comparison.spans.isEmpty()) return
    var choosing by rememberSaveable { mutableStateOf(false) }
    val title = stringResource(R.string.muscles_compare)
    ClearableFilterChip("muscles-compare", title, comparison.selected?.let { it.period(today).let { p -> rangeLabel(p.from, p.to) } + " · " + it.version.planName },
        stringResource(R.string.muscles_compare_clear), onClick = { choosing = true }, onClear = { onSelect(null) })
    if (choosing) ChoiceDialog(title, comparison.spans.map { it.version.id to it.label() }, comparison.selected?.version?.id,
        onDismiss = { choosing = false }, anyLabel = stringResource(R.string.muscles_compare_each)) { id ->
        choosing = false
        onSelect(comparison.spans.firstOrNull { it.version.id == id })
    }
}

/** Falta de registro não é meta zero: diz desde quando há comparação. */
@Composable
internal fun TargetsSinceHint(comparison: PlanComparison) {
    comparison.since?.let { Hint(stringResource(R.string.muscles_targets_since, rangeLabel(it, it)), Modifier.testTag("muscles-targets-since")) }
}
