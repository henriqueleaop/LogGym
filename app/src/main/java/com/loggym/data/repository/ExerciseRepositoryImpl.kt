package com.loggym.data.repository

import com.loggym.domain.backup.PersistenceCoordinator
import androidx.room.withTransaction
import com.loggym.data.local.LogGymDatabase
import com.loggym.data.local.dao.ExerciseDao
import com.loggym.data.local.entity.ExerciseEntity
import com.loggym.data.mapper.toDomain
import com.loggym.data.seed.NativeExercises
import com.loggym.domain.logic.ExerciseNames
import com.loggym.domain.model.Exercise
import com.loggym.domain.model.CustomMuscleGroupId
import com.loggym.domain.model.InputRules
import com.loggym.domain.model.MuscleParticipations
import com.loggym.domain.model.NativeField
import com.loggym.domain.repository.ExerciseDraft
import com.loggym.domain.repository.ExerciseRepository
import com.loggym.domain.repository.SaveExerciseResult
import com.loggym.domain.rest.NoOpRestTimerController
import com.loggym.domain.rest.RestTimerController
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Clock
import javax.inject.Inject

class ExerciseRepositoryImpl @Inject constructor(
    private val database: LogGymDatabase,
    private val exerciseDao: ExerciseDao,
    private val coordinator: PersistenceCoordinator = PersistenceCoordinator(),
    private val restTimerController: RestTimerController = NoOpRestTimerController,
    clock: Clock = Clock.systemUTC(),
) : ExerciseRepository {
    private val planVersions = PlanVersionRecorder(database, clock)

    override fun observeAll(): Flow<List<Exercise>> =
        exerciseDao.observeAll().map { exercises -> exercises.map { it.toDomain() } }

    override suspend fun createCustom(draft: ExerciseDraft): SaveExerciseResult = coordinator.write { database.withTransaction {
        val name = ExerciseNames.clean(draft.name)
        problemWith(name, draft.muscles, existing = null)?.let { return@withTransaction it }
        val base = ExerciseEntity(name = name, isCustom = true, nativeKey = null, trackingType = draft.trackingType)
        SaveExerciseResult.Saved(exerciseDao.insert(base.withDraft(draft, name)))
    }
    }

    override suspend fun update(exerciseId: Long, draft: ExerciseDraft): SaveExerciseResult = writing { cleared ->
        val name = ExerciseNames.clean(draft.name)
        val existing = exerciseDao.getById(exerciseId)
        if (name.isNotEmpty() && existing?.trackingType != draft.trackingType) return@writing SaveExerciseResult.NotEditable
        problemWith(name, draft.muscles, existing)?.let { return@writing it }
        val edited = checkNotNull(existing).withDraft(draft, name)
        save(existing, edited.copy(overrides = if (existing.isCustom) emptySet() else existing.overrides + changes(existing, edited)), cleared)
    }

    override suspend fun restoreNative(exerciseId: Long): SaveExerciseResult = writing { cleared ->
        val existing = exerciseDao.getById(exerciseId)
        val native = existing?.nativeKey?.let { NativeExercises.byKey[it] } ?: return@writing SaveExerciseResult.NotEditable
        if (isNameTaken(native.name, exceptId = exerciseId)) return@writing SaveExerciseResult.DuplicateName
        save(existing, existing.copy(name = native.name, description = native.description, muscleGroups = native.muscles.factors,
            primaryGroup = native.muscles.primary, equipment = native.equipment, isUnilateral = native.isUnilateral,
            isAlternating = native.isAlternating, overrides = emptySet()), cleared)
    }

    /** Grava o cadastro e leva a variação aos treinos (0.6.1 e UX-FB-14); cargas, lados e confirmações ficam. */
    private suspend fun save(before: ExerciseEntity, after: ExerciseEntity, cleared: (Long) -> Unit): SaveExerciseResult {
        if (after != before) check(exerciseDao.update(after) > 0)
        exerciseDao.setSessionsVariation(after.id, after.isUnilateral, after.isAlternating, after.equipment)
        if (before.isUnilateral != after.isUnilateral) stopSetTimerOf(after.id)?.let(cleared)
        return SaveExerciseResult.Saved(after.id)
    }

    /** O cronômetro em andamento conta um ou dois lados conforme o início: se isso mudou, só ele é encerrado. */
    private suspend fun stopSetTimerOf(exerciseId: Long): Long? {
        val sessions = database.sessionDao()
        val session = sessions.getDraftId()?.let { sessions.getSessionEntity(it) } ?: return null
        val timed = session.setTimerSetId?.let { sessions.getExerciseOfSet(it) }
        if (timed?.exerciseId != exerciseId) return null
        sessions.updateSetTimer(session.id, null, null, null)
        return session.id
    }

    /** Transação de escrita; o aviso do cronômetro encerrado só sai depois de confirmada. */
    private suspend fun writing(block: suspend ((Long) -> Unit) -> SaveExerciseResult): SaveExerciseResult {
        var clearedIn: Long? = null
        val result = coordinator.write { database.withTransaction { block { clearedIn = it } } }
        clearedIn?.let(restTimerController::onRestCleared)
        return result
    }

    private suspend fun problemWith(name: String, muscles: MuscleParticipations, existing: ExerciseEntity?): SaveExerciseResult? {
        if (name.isEmpty()) return SaveExerciseResult.BlankName
        if (isNameTaken(name, exceptId = existing?.id)) return SaveExerciseResult.DuplicateName
        val custom = muscles.groups.filterIsInstance<CustomMuscleGroupId>()
        if (custom.isEmpty()) return null
        val groups = database.muscleGroupDao().getAll().associateBy { it.key }
        // Um principal arquivado leva os subgrupos junto: saem das novas escolhas e continuam onde já são usados.
        val allowed = custom.all { id -> groups[id.key]?.let { group ->
            (!group.isArchived && groups[group.parentKey]?.isArchived != true) || id in existing?.muscleGroups.orEmpty()
        } == true }
        return SaveExerciseResult.InvalidGroup.takeUnless { allowed }
    }

    private fun ExerciseEntity.withDraft(draft: ExerciseDraft, name: String) = copy(name = name, description = draft.description.cleanOrNull(),
        muscleGroups = draft.muscles.factors, primaryGroup = draft.muscles.primary, isUnilateral = draft.isUnilateral,
        isAlternating = draft.isAlternating, equipment = draft.equipment)

    private fun changes(before: ExerciseEntity, after: ExerciseEntity): Set<NativeField> = buildSet {
        if (before.name != after.name) add(NativeField.NAME)
        if (before.description != after.description) add(NativeField.DESCRIPTION)
        if (before.equipment != after.equipment) add(NativeField.EQUIPMENT)
        if (before.isUnilateral != after.isUnilateral || before.isAlternating != after.isAlternating) add(NativeField.EXECUTION)
        if (before.muscles != after.muscles) add(NativeField.MUSCLES)
        // Mudar só um fator não tira a variação do filtro da família.
        if (before.muscles.groups != after.muscles.groups || before.muscles.primary != after.muscles.primary) add(NativeField.CLASSIFICATION)
    }

    override suspend fun updateUserNote(exerciseId: Long, note: String?) = coordinator.write {
        val cleaned = note.cleanOrNull()
        require(cleaned == null || cleaned.length <= InputRules.USER_NOTE_MAX_LENGTH) {
            "A observação tem no máximo ${InputRules.USER_NOTE_MAX_LENGTH} caracteres (RF-133)."
        }
        exerciseDao.updateUserNote(exerciseId, cleaned)
        Unit
    }

    override suspend fun updatePrefillOverride(exerciseId: Long, override: Boolean?) = coordinator.write {
        exerciseDao.updatePrefillOverride(exerciseId, override)
        Unit
    }

    override suspend fun countPlanUsages(exerciseId: Long): Int = coordinator.write { exerciseDao.countPlanUsages(exerciseId)
    }

    override suspend fun deleteCustom(exerciseId: Long): Boolean = coordinator.write {
        database.withTransaction {
            exerciseDao.freezeSessionsMuscles(exerciseId)
            exerciseDao.freezePlannedMuscles(exerciseId)
            exerciseDao.freezePlanVersionsMuscles(exerciseId)
            // A cascata tira o exercício do plano, o que muda as séries previstas.
            (exerciseDao.deleteCustom(exerciseId) > 0).also { if (it) planVersions.record() }
        }
    }

    /** RF-132: compara com nativos e personalizados, exceto o próprio exercício em edição. */
    private suspend fun isNameTaken(name: String, exceptId: Long?): Boolean {
        val key = ExerciseNames.comparisonKey(name)
        return exerciseDao.getAll().any { it.id != exceptId && ExerciseNames.comparisonKey(it.name) == key }
    }

    private fun String?.cleanOrNull(): String? = this?.trim()?.ifEmpty { null }
}
