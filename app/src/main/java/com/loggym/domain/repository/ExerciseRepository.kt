package com.loggym.domain.repository

import com.loggym.domain.model.Exercise
import com.loggym.domain.model.ExerciseTraining
import com.loggym.domain.model.ExerciseBase
import com.loggym.domain.model.VariationType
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
    /** UX-FB-30: pai da variação. Nulo ao criar abre um pai novo com o nome do exercício; ao editar, mantém o atual, a não ser que haja [newBaseName]. */
    val baseKey: String? = null,
    /** Nulo mantém o tipo atual. Num nativo, pai e tipo são sempre os do catálogo. */
    val type: VariationType? = null,
    /** Nome do pai novo, quando [baseKey] é nulo. */
    val newBaseName: String? = null,
    /** RF-133: nulo mantém a observação atual; em branco apaga. */
    val note: String? = null,
    /** UX-FB-48: nulo mantém as atuais. Mudar as de uma variação existente mantém o histórico nela. */
    val traits: com.loggym.domain.model.VariationTraits? = null,
    /** UX-FB-60: como a carga é anotada; nulo segue equipamento e execução. */
    val loadMode: com.loggym.domain.model.LoadMode? = null,
) {
    init { require(!(isUnilateral && isAlternating)) { "Unilateral e alternada são exclusivas." } }
}

sealed interface SaveExerciseResult {
    data class Saved(val exerciseId: Long) : SaveExerciseResult

    /** RF-14: todo exercício precisa de nome. */
    data object BlankName : SaveExerciseResult

    /** RF-132: já existe exercício com o mesmo nome, ignorando maiúsculas e espaços. */
    data object DuplicateName : SaveExerciseResult

    /** UX-FB-30: o pai já tem uma variação com o mesmo tipo, características, equipamento e execução. */
    data class DuplicateVariation(val exerciseId: Long, val name: String) : SaveExerciseResult

    /** Já existe um exercício pai com este nome. */
    data object DuplicateBase : SaveExerciseResult

    /** Grupo muscular que não existe mais, ou arquivado que este exercício ainda não usava. */
    data object InvalidGroup : SaveExerciseResult

    /** Exercício inexistente ou tentativa de trocar o tipo de registro. */
    data object NotEditable : SaveExerciseResult
}

interface ExerciseRepository {
    /** Variações gravadas: salvas, em planos ou já treinadas. */
    fun observeAll(): Flow<List<Exercise>>

    /** UX-FB-30: todos os exercícios pai, nativos e criados pelo usuário, com as combinações comuns do catálogo. */
    fun observeBases(): Flow<List<ExerciseBase>> = kotlinx.coroutines.flow.flowOf(emptyList())

    /** Variações com ao menos uma série feita em treino concluído. */
    fun observeTraining(): Flow<Map<Long, ExerciseTraining>> = kotlinx.coroutines.flow.flowOf(emptyMap())

    /** Falso se o nome estiver vazio ou em uso por outro pai. */
    suspend fun renameBase(baseKey: String, name: String): Boolean = false

    /** UX-FB-42: observação do exercício pai, com o mesmo limite da observação da variação; em branco apaga. */
    suspend fun updateBaseNote(baseKey: String, note: String?) = Unit

    /** Tirar da biblioteca não apaga histórico nem tira do plano. */
    suspend fun setInLibrary(exerciseId: Long, inLibrary: Boolean) = Unit

    /** A variação criada já fica salva na biblioteca. */
    suspend fun createCustom(draft: ExerciseDraft): SaveExerciseResult

    /**
     * UX-FB-21: vale para nativos e personalizados. Num nativo, só o que mudou deixa de acompanhar o catálogo. Os treinos concluídos
     * ficam como foram feitos, a não ser com [recalculateHistory] (UX-FB-60).
     */
    suspend fun update(exerciseId: Long, draft: ExerciseDraft, recalculateHistory: Boolean = false): SaveExerciseResult

    /** Treinos concluídos que uma mudança de equipamento, execução ou carga poderia recalcular. */
    suspend fun countCompletedSessions(exerciseId: Long): Int = 0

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
