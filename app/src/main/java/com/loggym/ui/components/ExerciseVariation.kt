package com.loggym.ui.components

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.loggym.R
import com.loggym.domain.model.Equipment
import com.loggym.domain.model.Exercise
import com.loggym.domain.model.SessionExercise
import com.loggym.domain.model.TraitKind
import com.loggym.domain.model.VariationTraits
import com.loggym.ui.exercises.picker.detailRes
import com.loggym.ui.exercises.picker.labelRes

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
    Equipment.TRAP_BAR -> R.string.equipment_trap_bar
    Equipment.MULTI_GRIP_BAR -> R.string.equipment_multi_grip_bar
    Equipment.SAFETY_BAR -> R.string.equipment_safety_bar
    Equipment.LANDMINE -> R.string.equipment_landmine
    Equipment.SUSPENSION -> R.string.equipment_suspension
}

/** "Aberta · Semipronada · Dois halteres · Alternada"; vazio quando não há nada a destacar (bilateral sem equipamento informado). */
@Composable
internal fun Exercise.variationLabel(): String = variationLabel(traits, equipment, isUnilateral, isAlternating)

@Composable
internal fun variationLabel(traits: VariationTraits, equipment: Equipment?, isUnilateral: Boolean, isAlternating: Boolean): String =
    variationParts(traits, equipment, isUnilateral, isAlternating).map { stringResource(it) }.joinToString(" · ")

internal fun variationParts(traits: VariationTraits, equipment: Equipment?, isUnilateral: Boolean, isAlternating: Boolean): List<Int> =
    // "Pés baixos · Afastados": a palavra "pés" não se repete.
    traits.all.map { if (it.kind == TraitKind.STANCE && traits[TraitKind.FEET] != null) it.labelRes() else it.detailRes() } + listOfNotNull(
        equipment?.labelRes(),
        when { isUnilateral -> R.string.exercise_unilateral_badge; isAlternating -> R.string.exercise_alternating; else -> null },
    )

/**
 * UX-FB-52: o que cabe em uma linha durante o treino. Da máquina fica só a família, e "Unilateral" não entra porque os blocos E e D
 * já mostram; "Alternada" não aparece em nenhum outro lugar da tela.
 */
internal fun SessionExercise.shortParts(traits: VariationTraits): List<Int> =
    variationParts(traits, equipment?.family, isUnilateral = false, isAlternating = isAlternating && !isUnilateral)
