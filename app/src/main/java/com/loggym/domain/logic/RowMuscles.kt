package com.loggym.domain.logic

import com.loggym.domain.model.MuscleGroup
import com.loggym.domain.model.MuscleGroupId
import com.loggym.domain.model.MuscleParticipations
import com.loggym.domain.model.VariationTrait

/**
 * UX-FB-59: nas remadas, a participação sugerida segue o caminho do cotovelo, e não a mão. São os três perfis do catálogo; a lombar
 * continua a do tipo, porque depende do apoio.
 */
object RowMuscles {
    const val BASE_KEY = "remada"

    private val helpers = mapOf<MuscleGroupId, Int>(MuscleGroup.REAR_DELTS to HALF, MuscleGroup.BICEPS to HALF)

    private fun profile(elbow: VariationTrait): MuscleParticipations = when (elbow) {
        VariationTrait.ELBOW_TUCKED -> of(MuscleGroup.LATS, lats = FULL, upperBack = HALF, traps = HALF)
        VariationTrait.ELBOW_MID -> of(MuscleGroup.UPPER_BACK, lats = FULL, upperBack = FULL, traps = HALF)
        VariationTrait.ELBOW_FLARED -> of(MuscleGroup.UPPER_BACK, lats = HALF, upperBack = FULL, traps = FULL)
        else -> error("Não é um caminho do cotovelo: $elbow")
    }

    /** [like] é a participação da variação mais parecida: o que ela tem além das costas, dos ombros e do bíceps continua. */
    fun suggested(like: MuscleParticipations, elbow: VariationTrait): MuscleParticipations = profile(elbow).let { profile ->
        val replaced = profile.factors.keys.mapTo(HashSet()) { rootOf(it) }
        profile.copy(factors = profile.factors + like.factors.filterKeys { it == MuscleGroup.LOWER_BACK || rootOf(it) !in replaced })
    }

    private fun rootOf(group: MuscleGroupId): MuscleGroupId = (group as? MuscleGroup)?.parent ?: group

    private fun of(primary: MuscleGroup, lats: Int, upperBack: Int, traps: Int) = MuscleParticipations(
        mapOf<MuscleGroupId, Int>(MuscleGroup.LATS to lats, MuscleGroup.UPPER_BACK to upperBack, MuscleGroup.TRAPS_MID_LOWER to traps) + helpers, primary)

    private const val FULL = MuscleParticipations.FULL
    private const val HALF = MuscleParticipations.FULL / 2
}
