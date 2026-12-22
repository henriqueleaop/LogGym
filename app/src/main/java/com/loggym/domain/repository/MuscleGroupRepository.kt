package com.loggym.domain.repository

import com.loggym.domain.model.CustomMuscleGroup
import com.loggym.domain.model.CustomMuscleGroupId
import kotlinx.coroutines.flow.Flow

sealed interface SaveMuscleGroupResult {
    data class Saved(val id: CustomMuscleGroupId) : SaveMuscleGroupResult
    data object BlankName : SaveMuscleGroupResult
    data object NameTooLong : SaveMuscleGroupResult

    /** Já existe grupo nativo ou personalizado com esse nome, inclusive arquivado. */
    data object DuplicateName : SaveMuscleGroupResult
    data object NotFound : SaveMuscleGroupResult
}

enum class DeleteMuscleGroupResult { DELETED, IN_USE, NOT_FOUND }

/** UX-FB-22: grupos musculares criados pelo usuário. Os nativos são fixos e não passam por aqui. */
interface MuscleGroupRepository {
    /** Inclui os arquivados. */
    fun observeCustom(): Flow<List<CustomMuscleGroup>>

    suspend fun create(name: String): SaveMuscleGroupResult

    suspend fun rename(id: CustomMuscleGroupId, name: String): SaveMuscleGroupResult

    suspend fun setArchived(id: CustomMuscleGroupId, archived: Boolean): Boolean

    /** Há exercício ou treino (em andamento ou no histórico) que cita o grupo. */
    suspend fun isInUse(id: CustomMuscleGroupId): Boolean

    /** Só exclui sem nenhuma referência, conferida na mesma transação. */
    suspend fun delete(id: CustomMuscleGroupId): DeleteMuscleGroupResult
}
