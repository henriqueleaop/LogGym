package com.loggym.domain.repository

import com.loggym.domain.model.Exercise
import com.loggym.domain.model.MuscleParticipations
import kotlinx.coroutines.flow.Flow

/** Dados editáveis de um exercício, nativo ou personalizado; o tipo de registro só é escolhido ao criar. */
data class ExerciseDraft(
    val name: String,
    val muscles: MuscleParticipations = MuscleParticipations.NONE,
    val description: String? = null,
    val trackingType: com.loggym.domain.model.TrackingType = com.loggym.domain.model.TrackingType.WEIGHT_REPS,
    /** S16: um lado por vez; vale para treinos iniciados depois (a sessão guarda o snapshot). */
    val isUnilateral: Boolean = false,
    val equipment: com.loggym.domain.model.Equipment? = null,
    val isAlternating: Boolean = false,
) {
    init { require(!(isUnilateral && isAlternating)) { "Unilateral e alternada são exclusivas." } }
}

sealed interface SaveExerciseResult {
    data class Saved(val exerciseId: Long) : SaveExerciseResult

    /** RF-14: todo exercício precisa de nome. */
    data object BlankName : SaveExerciseResult

    /** RF-132: já existe exercício com o mesmo nome, ignorando maiúsculas e espaços. */
    data object DuplicateName : SaveExerciseResult

    /** Grupo muscular que não existe mais, ou arquivado que este exercício ainda não usava. */
    data object InvalidGroup : SaveExerciseResult

    /** Exercício inexistente ou tentativa de trocar o tipo de registro. */
    data object NotEditable : SaveExerciseResult
}

interface ExerciseRepository {
    fun observeAll(): Flow<List<Exercise>>

    suspend fun createCustom(draft: ExerciseDraft): SaveExerciseResult

    /** UX-FB-21: vale para nativos e personalizados. Num nativo, só o que mudou deixa de acompanhar o catálogo. */
    suspend fun update(exerciseId: Long, draft: ExerciseDraft): SaveExerciseResult

    /**
     * UX-FB-21: devolve um nativo aos valores do catálogo vigente, com os fatores padrão; observação e pré-preenchimento
     * ficam. [SaveExerciseResult.DuplicateName] quando o nome original está em uso por outro exercício.
     */
    suspend fun restoreNative(exerciseId: Long): SaveExerciseResult

    /** RF-133: observação de até 80 caracteres; texto em branco remove a observação. */
    suspend fun updateUserNote(exerciseId: Long, note: String?)

    /** Pré-preenchimento deste exercício, inclusive nativo: nulo segue a preferência geral. */
    suspend fun updatePrefillOverride(exerciseId: Long, override: Boolean?)

    /** Quantidade de divisões que usam o exercício, para o aviso do RF-21. */
    suspend fun countPlanUsages(exerciseId: Long): Int

    /** Retorna false se o exercício não existir ou for nativo (RF-19). */
    suspend fun deleteCustom(exerciseId: Long): Boolean
}
