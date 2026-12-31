package com.loggym.data.repository

import com.loggym.domain.logic.sortedByLabel
import com.loggym.domain.logic.alphabetical
import androidx.room.withTransaction
import com.loggym.data.local.LogGymDatabase
import com.loggym.data.local.dao.MusclesRow
import com.loggym.data.local.dao.SessionUsageRow
import com.loggym.data.local.entity.CustomMuscleGroupEntity
import com.loggym.domain.backup.PersistenceCoordinator
import com.loggym.domain.logic.MuscleGroupNames
import com.loggym.domain.logic.NativeMuscleGroupNames
import com.loggym.domain.model.CustomMuscleGroup
import com.loggym.domain.model.CustomMuscleGroupId
import com.loggym.domain.model.MuscleGroup
import com.loggym.domain.model.MuscleGroupId
import com.loggym.domain.model.MuscleHierarchy
import com.loggym.domain.model.MuscleParticipations
import com.loggym.domain.model.SessionStatus
import com.loggym.domain.repository.AffectedExercise
import com.loggym.domain.repository.DeleteMuscleGroupResult
import com.loggym.domain.repository.MuscleGroupDeletion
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
        rows.mapNotNull(::toDomain)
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

    override suspend fun previewDeletion(id: CustomMuscleGroupId): MuscleGroupDeletion? = write { deletionOf(id) }

    override suspend fun delete(confirmed: MuscleGroupDeletion): DeleteMuscleGroupResult = write {
        val current = deletionOf(confirmed.group.id) ?: return@write DeleteMuscleGroupResult.NOT_FOUND
        if (current != confirmed) return@write DeleteMuscleGroupResult.CHANGED
        val hierarchy = MuscleHierarchy(customGroups())
        val removed = current.removed()
        fun changed(rows: List<MusclesRow>) = rows.filter { row -> row.groups.keys.any { it in removed } }
            .map { it to hierarchy.without(it.muscles, removed) }
        changed(dao.exerciseMuscles()).forEach { (old, new) -> dao.setExerciseMuscles(old.groups, old.primary, new.factors, new.primary) }
        changed(dao.sessionMuscles()).forEach { (old, new) -> dao.setSessionMuscles(old.groups, old.primary, new.factors, new.primary) }
        changed(dao.plannedMuscles()).forEach { (old, new) -> dao.setPlannedMuscles(old.groups, old.primary, new.factors, new.primary) }
        changed(dao.planVersionMuscles()).forEach { (old, new) -> dao.setPlanVersionMuscles(old.groups, old.primary, new.factors, new.primary) }
        // Uma referência que sobrasse invalidaria os backups: desfaz a transação inteira.
        removed.keys.forEach { check(!dao.isReferenced(it.key) && dao.delete(it.key) > 0) { "Grupo ainda citado: ${it.key}" } }
        DeleteMuscleGroupResult.DELETED
    }

    private fun MuscleGroupDeletion.removed(): Map<CustomMuscleGroupId, MuscleGroupId?> =
        (subgroups + group).associate { it.id to it.parent }

    private suspend fun deletionOf(id: CustomMuscleGroupId): MuscleGroupDeletion? {
        val groups = customGroups()
        val group = groups.firstOrNull { it.id == id } ?: return null
        val base = MuscleGroupDeletion(group, groups.filter { it.parent == id }.sortedByLabel { it.name })
        val removed = base.removed()
        val hierarchy = MuscleHierarchy(groups)
        val exercises = database.exerciseDao().getAll()
        val registered = exercises.mapTo(HashSet()) { it.id }
        val plans = dao.planUsages().groupBy({ it.exerciseId }, { it.planName })
        val sessions = dao.sessionUsages()
        fun affected(exerciseId: Long?, name: String, muscles: MuscleParticipations, usages: List<SessionUsageRow>, isDeleted: Boolean) =
            AffectedExercise(exerciseId, name, isDeleted, plans[exerciseId].orEmpty().sortedWith(alphabetical()),
                usages.filter { it.status == SessionStatus.COMPLETED }.distinctBy { it.sessionId }.size,
                usages.any { it.status == SessionStatus.DRAFT }, hierarchy.without(muscles, removed))
        val current = exercises.filter { exercise -> exercise.muscleGroups.keys.any { it in removed } }
            .map { exercise -> affected(exercise.id, exercise.name, exercise.muscles, sessions.filter { it.exerciseId == exercise.id }, isDeleted = false) }
        // Quem ainda existe vale pelo cadastro; dos excluídos, a classificação que conta é a do treino.
        val deleted = sessions.filter { row -> row.exerciseId !in registered && row.muscles.groups.keys.any { it in removed } }
            .groupBy { it.exerciseId to it.name }
            .map { (key, rows) -> affected(key.first, key.second, rows.first().muscles.muscles, rows, isDeleted = true) }
        return base.copy(exercises = (current + deleted).sortedByLabel { it.name })
    }

    private suspend fun customGroups() = dao.getAll().mapNotNull(::toDomain)

    private fun toDomain(row: CustomMuscleGroupEntity) = CustomMuscleGroupId.parse(row.key)
        ?.let { CustomMuscleGroup(it, row.name, row.isArchived, row.parentKey?.let(MuscleGroupId::parse)) }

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
