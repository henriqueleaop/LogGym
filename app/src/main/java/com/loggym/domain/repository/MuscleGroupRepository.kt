package com.loggym.domain.repository

import com.loggym.domain.model.CustomMuscleGroup
import com.loggym.domain.model.CustomMuscleGroupId
import com.loggym.domain.model.MuscleGroupId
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
    DELETED, IN_USE,

    /** Os subgrupos não são os que a pessoa confirmou: nada foi excluído. */
    SUBGROUPS_CHANGED,
    NOT_FOUND,
}

/** UX-FB-22: grupos musculares criados pelo usuário. Os nativos são fixos e não passam por aqui. */
interface MuscleGroupRepository {
    /** Inclui os arquivados. */
    fun observeCustom(): Flow<List<CustomMuscleGroup>>

    /** Com [parent], cria um subgrupo de um grupo principal, nativo ou personalizado (UX-FB-34). */
    suspend fun create(name: String, parent: MuscleGroupId? = null): SaveMuscleGroupResult

    /** Muda o nome e o grupo principal; treinos e exercícios que já usam o grupo continuam com ele. */
    suspend fun update(id: CustomMuscleGroupId, name: String, parent: MuscleGroupId? = null): SaveMuscleGroupResult

    suspend fun setArchived(id: CustomMuscleGroupId, archived: Boolean): Boolean

    /** Quais de [ids] são citados por exercício ou treino, em andamento ou no histórico. */
    suspend fun inUse(ids: Set<CustomMuscleGroupId>): Set<CustomMuscleGroupId>

    /**
     * Exclui o grupo e os [subgroups] dele, que precisam ser exatamente os atuais. É tudo ou nada: uma referência a
     * qualquer um deles, conferida na mesma transação, impede a exclusão de todos.
     */
    suspend fun delete(id: CustomMuscleGroupId, subgroups: Set<CustomMuscleGroupId> = emptySet()): DeleteMuscleGroupResult
}
