package com.loggym.ui.statistics

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.loggym.R
import com.loggym.domain.logic.MuscleSets
import com.loggym.ui.components.LegendMark
import com.loggym.ui.components.TapTooltip
import com.loggym.ui.theme.LogGymSpacing
import java.math.BigDecimal

/** O que as barras de músculos mostram, sempre com a mesma marca: cheia, clara com contorno e o traço do plano. */
internal enum class SetsSeries(val label: Int, val explanation: Int) {
    DIRECT(R.string.muscles_direct, R.string.muscles_direct_info),
    INDIRECT(R.string.muscles_indirect, R.string.muscles_indirect_info),
    PLAN(R.string.muscles_plan_mark, R.string.muscles_plan_info),
}

@Composable
internal fun SeriesMark(series: SetsSeries) {
    val color = MaterialTheme.colorScheme.primary
    when (series) {
        SetsSeries.DIRECT -> LegendMark(color)
        SetsSeries.INDIRECT -> LegendMark(color.copy(alpha = 0.25f), outline = color)
        SetsSeries.PLAN -> LegendMark(MaterialTheme.colorScheme.onSurface, DpSize(2.dp, 12.dp), RectangleShape)
    }
}

/** Nomes das séries; tocar em um deles explica o que ele conta. Com [values], cada nome leva o próprio número. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SetsLegend(withPlan: Boolean, values: ((SetsSeries) -> BigDecimal)? = null) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.small), verticalArrangement = Arrangement.spacedBy(LogGymSpacing.extraSmall)) {
        SetsSeries.entries.filter { withPlan || it != SetsSeries.PLAN }.forEach { series ->
            TapTooltip(stringResource(series.explanation)) { _, toggle ->
                Row(Modifier.clickable(onClickLabel = stringResource(R.string.info_action), role = Role.Button, onClick = toggle)
                    .testTag("legend-${series.name}").heightIn(min = 32.dp).padding(end = LogGymSpacing.extraSmall),
                    Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
                    SeriesMark(series)
                    Text(stringResource(series.label), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (values != null) Text(average(values(series)), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

/** "16,1 diretas · 1,8 indiretas · plano 14,4", para o leitor de tela. */
@Composable
internal fun setsDescription(sets: MuscleSets, planned: BigDecimal?): String =
    listOfNotNull(stringResource(R.string.muscles_split, average(sets.direct), average(sets.indirect)),
        planned?.let { stringResource(R.string.muscles_plan_value, average(it)) }).joinToString(" · ")

/** Marca e número de cada série, para uma linha que já tem a legenda acima. O leitor de tela ouve os nomes. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SetsValues(sets: MuscleSets, planned: BigDecimal?, modifier: Modifier = Modifier) {
    val spoken = setsDescription(sets, planned)
    FlowRow(modifier.clearAndSetSemantics { contentDescription = spoken }, Arrangement.spacedBy(LogGymSpacing.medium)) {
        listOfNotNull(SetsSeries.DIRECT to sets.direct, SetsSeries.INDIRECT to sets.indirect, planned?.let { SetsSeries.PLAN to it }).forEach { (series, value) ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                SeriesMark(series)
                Text(average(value), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
