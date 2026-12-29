package com.loggym.ui.exercises.picker

import com.loggym.R
import com.loggym.domain.model.TraitKind
import com.loggym.domain.model.VariationTrait

internal fun TraitKind.labelRes(): Int = when (this) {
    TraitKind.WIDTH -> R.string.trait_kind_width
    TraitKind.GRIP -> R.string.trait_kind_grip
    TraitKind.HANDLE -> R.string.trait_kind_handle
    TraitKind.ELBOW -> R.string.trait_kind_elbow
    TraitKind.POSITION -> R.string.trait_kind_position
    TraitKind.TRUNK -> R.string.trait_kind_trunk
    TraitKind.SUPPORT -> R.string.trait_kind_support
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
    VariationTrait.SINGLE_HANDLE -> R.string.trait_single_handle
    VariationTrait.SWIVEL_HANDLE -> R.string.trait_swivel_handle
    VariationTrait.STRAP_HANDLE -> R.string.trait_strap_handle
    VariationTrait.ELBOW_TUCKED -> R.string.trait_elbow_tucked
    VariationTrait.ELBOW_MID -> R.string.trait_elbow_mid
    VariationTrait.ELBOW_FLARED -> R.string.trait_elbow_flared
    VariationTrait.TRUNK_UPRIGHT -> R.string.trait_trunk_upright
    VariationTrait.TRUNK_HORIZONTAL -> R.string.trait_trunk_horizontal
    VariationTrait.UNSUPPORTED -> R.string.trait_unsupported
    VariationTrait.BACK_SUPPORTED -> R.string.trait_back_supported
    VariationTrait.HAND_SUPPORTED -> R.string.trait_hand_supported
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
    VariationTrait.ELBOW_TUCKED -> R.string.trait_elbow_tucked_full
    VariationTrait.ELBOW_MID -> R.string.trait_elbow_mid_full
    VariationTrait.ELBOW_FLARED -> R.string.trait_elbow_flared_full
    VariationTrait.TRUNK_UPRIGHT -> R.string.trait_trunk_upright_full
    VariationTrait.TRUNK_HORIZONTAL -> R.string.trait_trunk_horizontal_full
    VariationTrait.INCLINED -> R.string.trait_inclined_full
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
