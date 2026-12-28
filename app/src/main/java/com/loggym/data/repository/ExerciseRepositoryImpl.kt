package com.loggym.data.repository

import com.loggym.domain.backup.PersistenceCoordinator
import androidx.room.withTransaction
import com.loggym.data.local.LogGymDatabase
import com.loggym.data.local.dao.ExerciseDao
import com.loggym.data.local.entity.CustomExerciseBaseEntity
import com.loggym.data.local.entity.ExerciseBaseNoteEntity
import com.loggym.data.local.entity.ExerciseEntity
import com.loggym.data.mapper.toDomain
import com.loggym.data.seed.NativeExercises
import com.loggym.domain.logic.ExerciseNames
import com.loggym.domain.model.CustomExerciseBaseKey
import com.loggym.domain.model.Exercise
import com.loggym.domain.model.ExerciseTraining
import com.loggym.domain.model.LastSet
import com.loggym.domain.model.ExerciseBase
import com.loggym.domain.model.CustomMuscleGroupId
import com.loggym.domain.model.InputRules
import com.loggym.domain.model.MuscleParticipations
import com.loggym.domain.model.NativeField
import com.loggym.domain.model.VariationType
import com.loggym.domain.repository.ExerciseDraft
import com.loggym.domain.repository.ExerciseRepository
import com.loggym.domain.repository.SaveExerciseResult
import com.loggym.domain.rest.NoOpRestTimerController
import com.loggym.domain.rest.RestTimerController
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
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
    private val variations = VariationStore(database)

    override fun observeAll(): Flow<List<Exercise>> =
        exerciseDao.observeAll().map { exercises -> exercises.map { it.toDomain() } }

    override fun observeBases(): Flow<List<ExerciseBase>> = combine(exerciseDao.observeCustomBases(), exerciseDao.observeAll(),
        exerciseDao.observeBaseNotes()) { custom, exercises, rows ->
        val notes = rows.associate { it.baseKey to it.note }
        val byBase = exercises.groupBy { it.baseKey }
        NativeExercises.bases.map { base -> notes[base.key]?.let { base.copy(note = it) } ?: base } + custom.map { base ->
            ExerciseBase(base.key, base.name, byBase[base.key].orEmpty().minByOrNull { it.id }?.muscles?.primary, isCustom = true, note = notes[base.key])
        }
    }.distinctUntilChanged()

    override fun observeTraining(): Flow<Map<Long, ExerciseTraining>> = exerciseDao.observeTraining().map { rows ->
        rows.groupBy { it.exerciseId }.mapValues { (_, sets) -> ExerciseTraining(sets.first().startedAt, sets.first().workouts, sets.flatMap { it.marks() }.maxWithOrNull(LastSet.HEAVIEST)) }
    }.distinctUntilChanged()

    override suspend fun renameBase(baseKey: String, name: String): Boolean = coordinator.write { database.withTransaction {
        val clean = ExerciseNames.clean(name)
        clean.isNotEmpty() && !isBaseNameTaken(clean, exceptKey = baseKey) && exerciseDao.renameBase(baseKey, clean) > 0
    } }

    override suspend fun updateBaseNote(baseKey: String, note: String?) = coordinator.write { database.withTransaction {
        val cleaned = note.userNote()
        when {
            cleaned == null -> exerciseDao.deleteBaseNote(baseKey)
            exerciseDao.getBaseNote(baseKey) != null -> exerciseDao.updateBaseNote(baseKey, cleaned)
            else -> {
                requireNotNull(variations.baseName(baseKey)) { "Exercício pai inexistente" }
                exerciseDao.insertBaseNote(ExerciseBaseNoteEntity(baseKey = baseKey, note = cleaned))
            }
        }
        Unit
    } }

    override suspend fun setInLibrary(exerciseId: Long, inLibrary: Boolean) = coordinator.write { exerciseDao.setInLibrary(exerciseId, inLibrary) }

    override suspend fun createCustom(draft: ExerciseDraft): SaveExerciseResult = writing { cleared ->
        val name = ExerciseNames.clean(draft.name)
        problemWith(name, draft.muscles, existing = null)?.let { return@writing it }
        val baseName = draft.newBaseName?.let(ExerciseNames::clean)?.ifEmpty { null } ?: name
        if (draft.baseKey == null && draft.newBaseName != null && isBaseNameTaken(baseName)) return@writing SaveExerciseResult.DuplicateBase
        if (draft.baseKey != null && variations.baseName(draft.baseKey) == null) return@writing SaveExerciseResult.NotEditable
        val baseKey = draft.baseKey ?: CustomExerciseBaseKey.new()
        val new = ExerciseEntity(name = name, isCustom = true, nativeKey = null, trackingType = draft.trackingType, inLibrary = true)
            .withDraft(draft, name).placed(draft.copy(baseKey = baseKey))
        duplicateOf(new)?.let { return@writing it }
        // A combinação do catálogo que ainda não era linha continua nativa, com os campos alterados marcados.
        val native = variations.availableNative(new.combination)?.takeIf { it.trackingType == draft.trackingType }
        if (native != null) {
            val row = variations.insertNative(native, inLibrary = true)
            val edited = row.withDraft(draft, name)
            return@writing save(row, edited.copy(overrides = changes(row, edited)), cleared)
        }
        if (draft.baseKey == null) exerciseDao.insertBase(CustomExerciseBaseEntity(key = baseKey, name = baseName))
        SaveExerciseResult.Saved(exerciseDao.insert(new))
    }

    override suspend fun update(exerciseId: Long, draft: ExerciseDraft): SaveExerciseResult = writing { cleared ->
        val name = ExerciseNames.clean(draft.name)
        val existing = exerciseDao.getById(exerciseId)
        if (name.isNotEmpty() && existing?.trackingType != draft.trackingType) return@writing SaveExerciseResult.NotEditable
        problemWith(name, draft.muscles, existing)?.let { return@writing it }
        if (draft.baseKey != null && variations.baseName(draft.baseKey) == null) return@writing SaveExerciseResult.NotEditable
        // Sem pai e com nome para um novo, o personalizado passa a ter o próprio pai.
        val newBase = draft.newBaseName?.takeIf { draft.baseKey == null && checkNotNull(existing).isCustom }?.let(ExerciseNames::clean)?.ifEmpty { null }
        if (newBase != null && isBaseNameTaken(newBase)) return@writing SaveExerciseResult.DuplicateBase
        val placed = if (newBase == null) draft else draft.copy(baseKey = CustomExerciseBaseKey.new(), type = draft.type ?: VariationType.SINGLE)
        val edited = checkNotNull(existing).withDraft(draft, name).let { if (existing.isCustom) it.placed(placed) else it }
        if (edited.combination != existing.combination) duplicateOf(edited)?.let { return@writing it }
        if (newBase != null) exerciseDao.insertBase(CustomExerciseBaseEntity(key = edited.baseKey, name = newBase))
        else if (edited.name != existing.name && edited.baseKey == existing.baseKey) renameOwnBase(existing, edited.name)
        save(existing, edited.copy(overrides = if (existing.isCustom) emptySet() else existing.overrides + changes(existing, edited)), cleared)
    }

    override suspend fun restoreNative(exerciseId: Long): SaveExerciseResult = writing { cleared ->
        val existing = exerciseDao.getById(exerciseId)
        val native = existing?.nativeKey?.let { NativeExercises.byKey[it] } ?: return@writing SaveExerciseResult.NotEditable
        if (isNameTaken(native.name, exceptId = exerciseId)) return@writing SaveExerciseResult.DuplicateName
        val restored = existing.copy(name = native.name, description = native.description, muscleGroups = native.muscles.factors,
            primaryGroup = native.muscles.primary, equipment = native.equipment, isUnilateral = native.isUnilateral,
            isAlternating = native.isAlternating, overrides = emptySet(), variationKey = native.catalog.type.key, variationName = null,
            traits = native.traits)
        duplicateOf(restored) ?: save(existing, restored, cleared)
    }

    private suspend fun duplicateOf(exercise: ExerciseEntity): SaveExerciseResult? =
        exerciseDao.getByBase(exercise.baseKey).firstOrNull { it.id != exercise.id && it.combination == exercise.combination }
            ?.let { SaveExerciseResult.DuplicateVariation(it.id, it.name) }

    /** Pai e tipo escolhidos para um personalizado; o que não foi informado fica como está. */
    private fun ExerciseEntity.placed(draft: ExerciseDraft): ExerciseEntity {
        val type = draft.type
        val moved = copy(baseKey = draft.baseKey ?: baseKey)
        if (type == null) return if (moved.baseKey == baseKey || variationKey == null) moved
            // O tipo do catálogo só existe no pai de origem: fora dele, continua pelo nome.
            else moved.copy(variationKey = null, variationName = NativeExercises.typeName(baseKey, variationKey))
        return moved.copy(variationKey = type.key, variationName = type.name.takeIf { type.key == null }?.let(ExerciseNames::clean)?.ifEmpty { null })
    }

    private suspend fun isBaseNameTaken(name: String, exceptKey: String? = null): Boolean {
        val key = ExerciseNames.searchKey(name)
        return NativeExercises.bases.any { !it.isRetired && ExerciseNames.searchKey(it.name) == key } ||
            exerciseDao.getCustomBases().any { it.key != exceptKey && ExerciseNames.searchKey(it.name) == key }
    }

    /** Grava o cadastro e leva a variação aos treinos (0.6.1 e UX-FB-14); cargas, lados e confirmações ficam. */
    /** Um pai com uma só variação e o mesmo nome dela é o próprio exercício para a pessoa: os dois mudam juntos. */
    private suspend fun renameOwnBase(existing: ExerciseEntity, name: String) {
        val base = exerciseDao.getCustomBase(existing.baseKey) ?: return
        if (ExerciseNames.searchKey(base.name) == ExerciseNames.searchKey(existing.name) && exerciseDao.getByBase(base.key).size == 1 &&
            !isBaseNameTaken(name, exceptKey = base.key)) exerciseDao.renameBase(base.key, name)
    }

    private suspend fun save(before: ExerciseEntity, after: ExerciseEntity, cleared: (Long) -> Unit): SaveExerciseResult {
        if (after != before) check(exerciseDao.update(after) > 0)
        if (after.baseKey != before.baseKey) exerciseDao.deleteEmptyBases()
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
        isAlternating = draft.isAlternating, equipment = draft.equipment, traits = draft.traits ?: traits,
        userNote = if (draft.note == null) userNote else draft.note.userNote())

    private fun changes(before: ExerciseEntity, after: ExerciseEntity): Set<NativeField> = buildSet {
        if (before.name != after.name) add(NativeField.NAME)
        if (before.description != after.description) add(NativeField.DESCRIPTION)
        if (before.equipment != after.equipment) add(NativeField.EQUIPMENT)
        if (before.isUnilateral != after.isUnilateral || before.isAlternating != after.isAlternating) add(NativeField.EXECUTION)
        if (before.traits != after.traits) add(NativeField.TRAITS)
        if (before.muscles != after.muscles) add(NativeField.MUSCLES)
        // Mudar só um fator não tira a variação do filtro da família.
        if (before.muscles.groups != after.muscles.groups || before.muscles.primary != after.muscles.primary) add(NativeField.CLASSIFICATION)
    }

    override suspend fun updateUserNote(exerciseId: Long, note: String?) = coordinator.write {
        exerciseDao.updateUserNote(exerciseId, note.userNote())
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
            (exerciseDao.deleteCustom(exerciseId) > 0).also { if (it) { exerciseDao.deleteEmptyBases(); planVersions.record() } }
        }
    }

    /** RF-132: compara com nativos e personalizados, exceto o próprio exercício em edição. */
    private suspend fun isNameTaken(name: String, exceptId: Long?): Boolean {
        val key = ExerciseNames.comparisonKey(name)
        return exerciseDao.getAll().any { it.id != exceptId && ExerciseNames.comparisonKey(it.name) == key }
    }

    private fun String?.cleanOrNull(): String? = this?.trim()?.ifEmpty { null }
}
