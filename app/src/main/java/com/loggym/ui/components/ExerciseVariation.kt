package com.loggym.ui.components

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.loggym.R
import com.loggym.domain.model.Equipment
import com.loggym.domain.model.Exercise

@StringRes
internal fun Equipment?.labelRes(): Int = when (this) {
    null -> R.string.equipment_none
    Equipment.BARBELL -> R.string.equipment_barbell
    Equipment.DUMBBELLS -> R.string.equipment_dumbbells
    Equipment.DUMBBELL -> R.string.equipment_dumbbell
    Equipment.MACHINE -> R.string.equipment_machine
    Equipment.CABLE -> R.string.equipment_cable
    Equipment.CABLES -> R.string.equipment_cables
}

/** "Dois halteres · Alternada"; vazio quando não há nada a destacar (bilateral sem equipamento informado). */
@Composable
internal fun Exercise.variationLabel(): String = listOfNotNull(
    equipment?.let { stringResource(it.labelRes()) },
    when {
        isUnilateral -> stringResource(R.string.exercise_unilateral_badge)
        isAlternating -> stringResource(R.string.exercise_alternating)
        else -> null
    },
).joinToString(" · ")
