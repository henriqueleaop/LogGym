package com.loggym.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.loggym.R
import com.loggym.domain.model.PlanTemplate
import com.loggym.domain.model.WorkoutColors
import com.loggym.ui.theme.LogGymSpacing

/** Planos prontos, nas boas-vindas e em Planos: tocar marca o plano e mostra as divisões dele, sem criar nada. */
@Composable
internal fun PlanTemplateChoice(templates: List<PlanTemplate>, selected: String, enabled: Boolean, onSelect: (String) -> Unit) =
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(LogGymSpacing.small)) {
        templates.forEach { template -> PlanOption(template, template.key == selected, enabled) { onSelect(template.key) } }
    }

@Composable
private fun PlanOption(template: PlanTemplate, selected: Boolean, enabled: Boolean, onSelect: () -> Unit) = OutlinedCard(
    modifier = Modifier.fillMaxWidth().testTag("plan-template-${template.key}")
        .selectable(selected, enabled = enabled, role = Role.RadioButton, onClick = onSelect),
    colors = LogGymCardDefaults.colors(),
    border = if (selected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
) {
    Row(Modifier.fillMaxWidth().padding(LogGymSpacing.medium), horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.medium)) {
        RadioButton(selected, onClick = null, Modifier.padding(top = 2.dp), enabled = enabled)
        Column(Modifier.weight(1f)) {
            Text(template.name, style = MaterialTheme.typography.titleMedium)
            Text(template.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            AnimatedVisibility(selected) { PlanContents(template) }
        }
    }
}

/** As divisões, com as cores que terão no app. */
@Composable
private fun PlanContents(template: PlanTemplate) = Column(Modifier.padding(top = LogGymSpacing.small), verticalArrangement = Arrangement.spacedBy(LogGymSpacing.extraSmall)) {
    val used = mutableListOf<Int>()
    template.workouts.forEach { workout ->
        val color = WorkoutColors.firstFree(used).also(used::add)
        // Com fonte grande, a quantidade desce em vez de espremer o nome.
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, itemVerticalAlignment = Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(LogGymSpacing.small)) {
                Box(Modifier.size(10.dp).background(Color(color or 0xFF000000.toInt()), CircleShape))
                Text(workout.name, Modifier.padding(end = LogGymSpacing.small), style = MaterialTheme.typography.bodyMedium)
            }
            Text(pluralStringResource(R.plurals.exercise_count, workout.exercises.size, workout.exercises.size),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
