package com.loggym.domain.model

import com.loggym.domain.model.MuscleGroup.*

/**
 * UX-FB-60: músculos que fazem o mesmo trabalho, mesmo em grupos diferentes. Cada série entra uma vez, com a maior participação entre
 * os [members]. É outra leitura das mesmas séries, por isso não soma com os grupos. Um grupo genérico, como Costas, fica de fora:
 * não dá para saber qual parte dele trabalhou.
 */
enum class MuscleView(val key: String, val members: Set<MuscleGroup>) {
    ELBOW_FLEXORS("elbow_flexors", setOf(BICEPS, BICEPS_LONG, BICEPS_SHORT, BRACHIALIS, BRACHIORADIALIS)),
    SCAPULAR_RETRACTORS("scapular_retractors", setOf(RHOMBOIDS, TRAPS_MID_LOWER, UPPER_BACK)),
    HIP_EXTENSORS("hip_extensors", setOf(GLUTE_MAX, HAMSTRINGS_BIARTICULAR, ADDUCTOR_MAGNUS)),
    HIP_ABDUCTORS("hip_abductors", setOf(GLUTE_MED_MIN, ABDUCTORS)),
    CORE("core", setOf(ABS, RECTUS_ABDOMINIS, OBLIQUES, DEEP_CORE, LOWER_BACK));

    fun contribution(muscles: MuscleParticipations): Int? = members.mapNotNull { muscles.factors[it] }.maxOrNull()?.takeIf { it > 0 }
}
