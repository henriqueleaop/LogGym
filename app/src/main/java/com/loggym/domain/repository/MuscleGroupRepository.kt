package com.loggym.domain.repository

import com.loggym.domain.model.CustomMuscleGroup
import com.loggym.domain.model.CustomMuscleGroupId
import com.loggym.domain.model.MuscleGroupId
import com.loggym.domain.model.MuscleParticipations
import kotlinx.coroutines.flow.Flow

sealed interface SaveMuscleGroupResult {
    data class Saved(val id: CustomMuscleGroupId) : SaveMuscleGroupResult
    data object BlankName : SaveMuscleGroupResult
    data object NameTooLong : SaveMuscleGroupResult

    /** Já existe grupo nativo ou personalizado com esse nome, inclusive arquivado. */
    data object DuplicateName : SaveMuscleGroupResult

    /** O principal não existe, está arquivado, é ele mesmo um subgrupo, ou este grupo já tem subgrupos. */
    data object InvalidParent : SaveMuscleGroupResult
    data object NotFound : SaveMuscleGroupResult
}

enum class DeleteMuscleGroupResult {
    DELETED,

    /** Os impactos não são mais os que a pessoa confirmou: nada foi alterado. */
    CHANGED,
    NOT_FOUND,
}

/** Tudo o que excluir [group] muda, para a pessoa ver antes de confirmar. */
data class MuscleGroupDeletion(val group: CustomMuscleGroup, val subgroups: List<CustomMuscleGroup> = emptyList(),
    val exercises: List<AffectedExercise> = emptyList())

/** Exercício classificado em um grupo que será excluído. */
data class AffectedExercise(
    /** Nulo só em registros de treino cujo exercício não foi identificado. */
    val exerciseId: Long?,
    val name: String,
    /** Já excluído do cadastro; a classificação está só nos treinos feitos. */
    val isDeleted: Boolean,
    val plans: List<String>,
    val completedSessions: Int,
    val inDraft: Boolean,
    /** Como fica depois da exclusão; sem grupos, fica sem classificação. */
    val after: MuscleParticipations,
)

/** UX-FB-22: grupos musculares criados pelo usuário. Os nativos são fixos e não passam por aqui. */
interface MuscleGroupRepository {
    /** Inclui os arquivados. */
    fun observeCustom(): Flow<List<CustomMuscleGroup>>

    /** Com [parent], cria um subgrupo de um grupo principal, nativo ou personalizado (UX-FB-34). */
    suspend fun create(name: String, parent: MuscleGroupId? = null): SaveMuscleGroupResult

    /** Muda o nome e o grupo principal; treinos e exercícios que já usam o grupo continuam com ele. */
    suspend fun update(id: CustomMuscleGroupId, name: String, parent: MuscleGroupId? = null): SaveMuscleGroupResult

    suspend fun setArchived(id: CustomMuscleGroupId, archived: Boolean): Boolean

    /** O que excluir o grupo muda agora; nulo se ele não existe. */
    suspend fun previewDeletion(id: CustomMuscleGroupId): MuscleGroupDeletion?

    /**
     * Exclui o grupo com os subgrupos e reclassifica quem os usa, no cadastro, no treino em andamento, no histórico e no
     * planejado ([com.loggym.domain.model.MuscleHierarchy.without]). É tudo ou nada, e só se [confirmed] ainda for o que
     * a exclusão muda.
     */
    suspend fun delete(confirmed: MuscleGroupDeletion): DeleteMuscleGroupResult
}
