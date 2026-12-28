package com.loggym.ui.components

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.loggym.R
import com.loggym.domain.model.Equipment
import com.loggym.domain.model.Exercise
import com.loggym.domain.model.VariationTraits
import com.loggym.ui.exercises.picker.detailRes

@StringRes
internal fun Equipment.labelRes(): Int = when (this) {
    Equipment.BARBELL -> R.string.equipment_barbell
    Equipment.DUMBBELLS -> R.string.equipment_dumbbells
    Equipment.DUMBBELL -> R.string.equipment_dumbbell
    Equipment.MACHINE -> R.string.equipment_machine
    Equipment.MACHINE_STACK -> R.string.equipment_machine_stack
    Equipment.MACHINE_PLATES -> R.string.equipment_machine_plates
    Equipment.MACHINE_INDEPENDENT -> R.string.equipment_machine_independent
    Equipment.MACHINE_STACK_INDEPENDENT -> R.string.equipment_machine_stack_independent
    Equipment.MACHINE_PLATES_INDEPENDENT -> R.string.equipment_machine_plates_independent
    Equipment.CABLE -> R.string.equipment_cable
    Equipment.CABLES -> R.string.equipment_cables
    Equipment.SMITH -> R.string.equipment_smith
    Equipment.EZ_BAR -> R.string.equipment_ez_bar
    Equipment.KETTLEBELL -> R.string.equipment_kettlebell
    Equipment.BAND -> R.string.equipment_band
    Equipment.PLATE -> R.string.equipment_plate
    Equipment.ANKLE_WEIGHT -> R.string.equipment_ankle_weight
    Equipment.BODYWEIGHT -> R.string.equipment_bodyweight
}

/** "Aberta · Semipronada · Dois halteres · Alternada"; vazio quando não há nada a destacar (bilateral sem equipamento informado). */
@Composable
internal fun Exercise.variationLabel(): String = variationLabel(traits, equipment, isUnilateral, isAlternating)

@Composable
internal fun variationLabel(traits: VariationTraits, equipment: Equipment?, isUnilateral: Boolean, isAlternating: Boolean): String = (traits.all.map { stringResource(it.detailRes()) } + listOfNotNull(
    equipment?.let { stringResource(it.labelRes()) },
    when {
        isUnilateral -> stringResource(R.string.exercise_unilateral_badge)
        isAlternating -> stringResource(R.string.exercise_alternating)
        else -> null
    },
)).joinToString(" · ")
