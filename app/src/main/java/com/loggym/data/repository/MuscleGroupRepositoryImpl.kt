package com.loggym.data.repository

import androidx.room.withTransaction
import com.loggym.data.local.LogGymDatabase
import com.loggym.data.local.entity.CustomMuscleGroupEntity
import com.loggym.domain.backup.PersistenceCoordinator
import com.loggym.domain.logic.MuscleGroupNames
import com.loggym.domain.logic.NativeMuscleGroupNames
import com.loggym.domain.model.CustomMuscleGroup
import com.loggym.domain.model.CustomMuscleGroupId
import com.loggym.domain.model.MuscleGroup
import com.loggym.domain.repository.DeleteMuscleGroupResult
import com.loggym.domain.repository.MuscleGroupRepository
import com.loggym.domain.repository.SaveMuscleGroupResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class MuscleGroupRepositoryImpl @Inject constructor(
    private val database: LogGymDatabase,
    private val nativeNames: NativeMuscleGroupNames,
    private val coordinator: PersistenceCoordinator,
) : MuscleGroupRepository {
    private val dao = database.muscleGroupDao()

    override fun observeCustom(): Flow<List<CustomMuscleGroup>> = dao.observeAll().map { rows ->
        rows.mapNotNull { row -> CustomMuscleGroupId.parse(row.key)?.let { CustomMuscleGroup(it, row.name, row.isArchived) } }
    }

    override suspend fun create(name: String): SaveMuscleGroupResult = write {
        val clean = MuscleGroupNames.clean(name)
        problemWith(clean, except = null) ?: CustomMuscleGroupId.new().let { id ->
            dao.insert(CustomMuscleGroupEntity(key = id.key, name = clean))
            SaveMuscleGroupResult.Saved(id)
        }
    }

    override suspend fun rename(id: CustomMuscleGroupId, name: String): SaveMuscleGroupResult = write {
        val clean = MuscleGroupNames.clean(name)
        problemWith(clean, except = id)
            ?: if (dao.rename(id.key, clean) > 0) SaveMuscleGroupResult.Saved(id) else SaveMuscleGroupResult.NotFound
    }

    override suspend fun setArchived(id: CustomMuscleGroupId, archived: Boolean): Boolean =
        write { dao.setArchived(id.key, archived) > 0 }

    override suspend fun isInUse(id: CustomMuscleGroupId): Boolean = write { dao.isReferenced(id.key) }

    override suspend fun delete(id: CustomMuscleGroupId): DeleteMuscleGroupResult = write {
        when {
            dao.isReferenced(id.key) -> DeleteMuscleGroupResult.IN_USE
            dao.delete(id.key) > 0 -> DeleteMuscleGroupResult.DELETED
            else -> DeleteMuscleGroupResult.NOT_FOUND
        }
    }

    private suspend fun problemWith(name: String, except: CustomMuscleGroupId?): SaveMuscleGroupResult? {
        if (name.isEmpty()) return SaveMuscleGroupResult.BlankName
        if (name.length > MuscleGroupNames.MAX_LENGTH) return SaveMuscleGroupResult.NameTooLong
        val key = MuscleGroupNames.key(name)
        val taken = MuscleGroup.entries.any { MuscleGroupNames.key(nativeNames.nameOf(it)) == key } ||
            dao.getAll().any { it.key != except?.key && MuscleGroupNames.key(it.name) == key }
        return SaveMuscleGroupResult.DuplicateName.takeIf { taken }
    }

    private suspend fun <T> write(block: suspend () -> T): T = coordinator.write { database.withTransaction { block() } }
}
