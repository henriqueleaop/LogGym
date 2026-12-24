package com.loggym

import com.loggym.domain.model.CustomMuscleGroup
import com.loggym.domain.model.CustomMuscleGroupId
import com.loggym.domain.model.MuscleGroupId
import com.loggym.domain.repository.MuscleGroupRepository
import kotlinx.coroutines.flow.MutableStateFlow

/** Só leitura, para telas que consultam os grupos sem gravá-los. */
class FakeMuscleGroups(groups: List<CustomMuscleGroup> = emptyList()) : MuscleGroupRepository {
    val custom = MutableStateFlow(groups)
    override fun observeCustom() = custom
    override suspend fun create(name: String, parent: MuscleGroupId?) = error("Escrita inesperada")
    override suspend fun update(id: CustomMuscleGroupId, name: String, parent: MuscleGroupId?) = error("Escrita inesperada")
    override suspend fun setArchived(id: CustomMuscleGroupId, archived: Boolean) = error("Escrita inesperada")
    override suspend fun previewDeletion(id: CustomMuscleGroupId) = error("Escrita inesperada")
    override suspend fun delete(confirmed: com.loggym.domain.repository.MuscleGroupDeletion) = error("Escrita inesperada")
}
