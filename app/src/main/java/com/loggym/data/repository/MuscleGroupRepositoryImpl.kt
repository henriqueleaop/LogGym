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
import com.loggym.domain.model.MuscleGroupId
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
        rows.mapNotNull { row -> CustomMuscleGroupId.parse(row.key)?.let { CustomMuscleGroup(it, row.name, row.isArchived, row.parentKey?.let(MuscleGroupId::parse)) } }
    }

    override suspend fun create(name: String, parent: MuscleGroupId?): SaveMuscleGroupResult = write {
        val clean = MuscleGroupNames.clean(name)
        problemWith(clean, parent, existing = null) ?: CustomMuscleGroupId.new().let { id ->
            dao.insert(CustomMuscleGroupEntity(key = id.key, name = clean, parentKey = parent?.key))
            SaveMuscleGroupResult.Saved(id)
        }
    }

    override suspend fun update(id: CustomMuscleGroupId, name: String, parent: MuscleGroupId?): SaveMuscleGroupResult = write {
        val clean = MuscleGroupNames.clean(name)
        val existing = dao.getAll().firstOrNull { it.key == id.key } ?: return@write SaveMuscleGroupResult.NotFound
        problemWith(clean, parent, existing) ?: SaveMuscleGroupResult.Saved(id).also { check(dao.update(id.key, clean, parent?.key) > 0) }
    }

    override suspend fun setArchived(id: CustomMuscleGroupId, archived: Boolean): Boolean =
        write { dao.setArchived(id.key, archived) > 0 }

    override suspend fun inUse(ids: Set<CustomMuscleGroupId>): Set<CustomMuscleGroupId> =
        write { ids.filterTo(LinkedHashSet()) { dao.isReferenced(it.key) } }

    override suspend fun delete(id: CustomMuscleGroupId, subgroups: Set<CustomMuscleGroupId>): DeleteMuscleGroupResult = write {
        val rows = dao.getAll()
        val children = rows.filter { it.parentKey == id.key }.map { it.key }
        when {
            rows.none { it.key == id.key } -> DeleteMuscleGroupResult.NOT_FOUND
            children.toSet() != subgroups.mapTo(HashSet()) { it.key } -> DeleteMuscleGroupResult.SUBGROUPS_CHANGED
            (children + id.key).any { dao.isReferenced(it) } -> DeleteMuscleGroupResult.IN_USE
            else -> {
                (children + id.key).forEach { check(dao.delete(it) > 0) }
                DeleteMuscleGroupResult.DELETED
            }
        }
    }

    private suspend fun problemWith(name: String, parent: MuscleGroupId?, existing: CustomMuscleGroupEntity?): SaveMuscleGroupResult? {
        if (name.isEmpty()) return SaveMuscleGroupResult.BlankName
        if (name.length > MuscleGroupNames.MAX_LENGTH) return SaveMuscleGroupResult.NameTooLong
        val key = MuscleGroupNames.key(name)
        val groups = dao.getAll()
        // Um grupo "Lombar" criado antes de existir o subgrupo nativo mantém o nome ao ser editado.
        val keepsName = existing != null && MuscleGroupNames.key(existing.name) == key
        val taken = MuscleGroup.entries.any { MuscleGroupNames.key(nativeNames.nameOf(it)) == key } ||
            groups.any { it.key != existing?.key && MuscleGroupNames.key(it.name) == key }
        if (taken && !keepsName) return SaveMuscleGroupResult.DuplicateName
        if (parent == null) return null
        val validParent = when (parent) {
            is MuscleGroup -> parent.parent == null
            else -> groups.any { it.key == parent.key && it.key != existing?.key && it.parentKey == null && (!it.isArchived || it.key == existing?.parentKey) }
        }
        return SaveMuscleGroupResult.InvalidParent.takeUnless { validParent && (existing == null || !dao.hasSubgroups(existing.key)) }
    }

    private suspend fun <T> write(block: suspend () -> T): T = coordinator.write { database.withTransaction { block() } }
}
