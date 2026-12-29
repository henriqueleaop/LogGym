package com.loggym.ui.exercises.picker

import com.loggym.R
import com.loggym.domain.model.TraitKind
import com.loggym.domain.model.VariationTrait

internal fun TraitKind.labelRes(): Int = when (this) {
    TraitKind.WIDTH -> R.string.trait_kind_width
    TraitKind.GRIP -> R.string.trait_kind_grip
    TraitKind.HANDLE -> R.string.trait_kind_handle
    TraitKind.POSITION -> R.string.trait_kind_position
    TraitKind.FEET -> R.string.trait_kind_feet
    TraitKind.STANCE -> R.string.trait_kind_stance
    TraitKind.PULLEY -> R.string.trait_kind_pulley
}

/** Embaixo do título da característica: "Altos". */
internal fun VariationTrait.labelRes(): Int = when (this) {
    VariationTrait.NARROW -> R.string.trait_narrow
    VariationTrait.MEDIUM -> R.string.trait_medium
    VariationTrait.WIDE -> R.string.trait_wide
    VariationTrait.PRONATED -> R.string.trait_pronated
    VariationTrait.SEMI_PRONATED -> R.string.trait_semi_pronated
    VariationTrait.NEUTRAL -> R.string.trait_neutral
    VariationTrait.SEMI_SUPINATED -> R.string.trait_semi_supinated
    VariationTrait.SUPINATED -> R.string.trait_supinated
    VariationTrait.STRAIGHT_BAR -> R.string.trait_straight_bar
    VariationTrait.V_BAR -> R.string.trait_v_bar
    VariationTrait.ROPE -> R.string.trait_rope
    VariationTrait.TRIANGLE -> R.string.trait_triangle
    VariationTrait.RING -> R.string.trait_ring
    VariationTrait.STANDING -> R.string.trait_standing
    VariationTrait.SEATED -> R.string.trait_seated
    VariationTrait.LYING -> R.string.trait_lying
    VariationTrait.INCLINED -> R.string.trait_inclined
    VariationTrait.CHEST_SUPPORTED -> R.string.trait_chest_supported
    VariationTrait.FEET_CENTERED -> R.string.trait_feet_centered
    VariationTrait.FEET_HIGH -> R.string.trait_feet_high
    VariationTrait.FEET_LOW -> R.string.trait_feet_low
    VariationTrait.FEET_CLOSE -> R.string.trait_feet_close
    VariationTrait.STANCE_HIP -> R.string.trait_stance_hip
    VariationTrait.STANCE_SHOULDER -> R.string.trait_stance_shoulder
    VariationTrait.FEET_APART -> R.string.trait_feet_apart
    VariationTrait.PULLEY_HIGH -> R.string.trait_pulley_high
    VariationTrait.PULLEY_MID -> R.string.trait_pulley_mid
    VariationTrait.PULLEY_LOW -> R.string.trait_pulley_low
}

/** Sozinha, numa linha de detalhes: "Pés altos". */
internal fun VariationTrait.detailRes(): Int = when (this) {
    VariationTrait.FEET_CENTERED -> R.string.trait_feet_centered_full
    VariationTrait.FEET_HIGH -> R.string.trait_feet_high_full
    VariationTrait.FEET_LOW -> R.string.trait_feet_low_full
    VariationTrait.FEET_CLOSE -> R.string.trait_feet_close_full
    VariationTrait.STANCE_HIP -> R.string.trait_stance_hip_full
    VariationTrait.STANCE_SHOULDER -> R.string.trait_stance_shoulder_full
    VariationTrait.FEET_APART -> R.string.trait_feet_apart_full
    VariationTrait.PULLEY_HIGH -> R.string.trait_pulley_high_full
    VariationTrait.PULLEY_MID -> R.string.trait_pulley_mid_full
    VariationTrait.PULLEY_LOW -> R.string.trait_pulley_low_full
    else -> labelRes()
}
