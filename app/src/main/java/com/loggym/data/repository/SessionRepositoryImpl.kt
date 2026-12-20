package com.loggym.data.repository

import com.loggym.domain.model.TrackingType
import com.loggym.domain.backup.PersistenceCoordinator
import androidx.room.withTransaction
import com.loggym.data.local.LogGymDatabase
import com.loggym.data.local.dao.PlanDao
import com.loggym.data.local.dao.SessionDao
import com.loggym.data.local.entity.PlanEntity
import com.loggym.data.local.entity.ExerciseEntity
import com.loggym.data.local.entity.SessionEntity
import com.loggym.data.local.entity.SessionExerciseEntity
import com.loggym.data.local.entity.SessionSetEntity
import com.loggym.data.local.relation.WorkoutWithExercises
import com.loggym.data.mapper.target
import com.loggym.data.mapper.toDomain
import com.loggym.data.mapper.toSummary
import com.loggym.domain.logic.RestTimer
import com.loggym.domain.logic.SetPrefill
import com.loggym.domain.logic.SetValues
import com.loggym.domain.model.ExerciseTarget
import com.loggym.domain.model.FinishSessionResult
import com.loggym.domain.model.Session
import com.loggym.domain.model.InputRules
import com.loggym.domain.model.SessionStatus
import com.loggym.domain.model.SessionSummary
import com.loggym.domain.model.StartSessionResult
import com.loggym.domain.repository.DraftTimerStore
import com.loggym.domain.repository.NoOpDraftTimerStore
import com.loggym.domain.repository.SessionRepository
import com.loggym.domain.repository.UserPreferencesRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import com.loggym.domain.rest.NoOpRestTimerController
import com.loggym.domain.rest.RestTimerController
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.first
import java.time.Clock
import java.time.Duration
import javax.inject.Inject

class SessionRepositoryImpl @Inject constructor(
    private val database: LogGymDatabase,
    private val sessionDao: SessionDao,
    private val planDao: PlanDao,
    private val clock: Clock,
    private val preferences: UserPreferencesRepository,
    private val coordinator: PersistenceCoordinator = PersistenceCoordinator(),
    private val draftTimerStore: DraftTimerStore = NoOpDraftTimerStore,
    private val restTimerController: RestTimerController = NoOpRestTimerController,
) : SessionRepository {

    override fun observeDraft(): Flow<Session?> = sessionDao.observeDraft().map { it?.toDomain() }

    override fun observeHistory(): Flow<List<SessionSummary>> =
        sessionDao.observeHistoryRows().map { rows -> rows.map { it.toSummary() } }

    override fun observeHistoryExercises(): Flow<List<com.loggym.domain.logic.HistoryExerciseTotals>> =
        sessionDao.observeHistoryExerciseRows().map { rows -> rows.map { it.toDomain() } }

    override suspend fun getExerciseProgress(exerciseId: Long, trackingType: TrackingType): List<com.loggym.domain.logic.ExerciseProgressPoint> {
        require(exerciseId > 0)
        return sessionDao.getExerciseProgress(exerciseId, trackingType).map {
            com.loggym.domain.logic.ExerciseProgressPoint(it.sessionId, it.startedAt, it.maxWeightKg, it.volumeKg, it.maxDurationSeconds)
        }
    }

    override fun observeSession(sessionId: Long): Flow<Session?> =
        sessionDao.observeSession(sessionId).map { it?.toDomain() }

    override suspend fun getExerciseHistoryPage(exerciseId: Long, trackingType: com.loggym.domain.model.TrackingType,
        cursor: com.loggym.domain.model.ExerciseHistoryCursor?): com.loggym.domain.model.ExerciseHistoryPage = database.withTransaction {
        require(exerciseId > 0)
        val found = sessionDao.getExerciseHistorySessions(exerciseId, trackingType, cursor?.startedAt, cursor?.sessionId)
        val page = found.take(25)
        val occurrences = if (page.isEmpty()) emptyMap() else sessionDao.getExerciseHistoryOccurrences(page.map { it.id }, exerciseId, trackingType)
            .groupBy { it.exercise.sessionId }
        com.loggym.domain.model.ExerciseHistoryPage(page.map { row ->
            com.loggym.domain.model.ExerciseHistoryEntry(row.toSummary(), occurrences[row.id].orEmpty().map { it.toDomain() })
        }, if (found.size > 25) page.last().let { com.loggym.domain.model.ExerciseHistoryCursor(it.startedAt, it.id) } else null)
    }

    override suspend fun getExerciseHistoryStats(exerciseId: Long, trackingType: com.loggym.domain.model.TrackingType):
        com.loggym.domain.model.ExerciseHistoryStats {
        require(exerciseId > 0)
        val row = sessionDao.getExerciseHistoryStats(exerciseId, trackingType)
        return com.loggym.domain.model.ExerciseHistoryStats(row.sessionCount, row.lastStartedAt.takeIf { row.sessionCount > 0 })
    }

    override suspend fun startSession(workoutId: Long): StartSessionResult = coordinator.write {
        sessionDao.getDraftId()?.let { return@write StartSessionResult.DraftAlreadyExists(it) }
        // Uma única leitura, fora da transação, para todo o novo rascunho.
        val prefillEnabled = preferences.settings.first().prefillEnabled
        return@write database.withTransaction {
            val draftId = sessionDao.getDraftId()
            val activePlan = planDao.getActivePlan()
            val workout = planDao.getWorkoutWithExercises(workoutId)
            when {
                draftId != null -> StartSessionResult.DraftAlreadyExists(draftId)
                activePlan == null -> StartSessionResult.NoActivePlan
                workout == null || workout.workout.planId != activePlan.id -> StartSessionResult.WorkoutNotInActivePlan
                else -> StartSessionResult.Started(createDraft(activePlan, workout, prefillEnabled))
            }
        }
    }

    /** RF-59 a RF-61 e RF-65 a RF-72. Deve ser chamada dentro de uma transação. */
    private suspend fun createDraft(plan: PlanEntity, workout: WorkoutWithExercises, prefillEnabled: Boolean): Long {
        val sessionId = sessionDao.insertSession(
            SessionEntity(
                status = SessionStatus.DRAFT,
                sourcePlanId = plan.id,
                planName = plan.name,
                sourceWorkoutId = workout.workout.id,
                workoutName = workout.workout.name,
                startedAt = clock.instant(),
                workoutColor = workout.workout.color,
            ),
        )
        workout.exercises
            .sortedBy { it.workoutExercise.position }
            .forEachIndexed { position, item ->
                insertDraftExercise(sessionId, item.exercise, item.workoutExercise.target(), position, prefillEnabled)
            }
        return sessionId
    }

    override suspend fun updateSetValues(setId: Long, values: SetValues) = coordinator.write { database.withTransaction {
        val exercise = sessionDao.getExerciseOfSet(setId) ?: return@withTransaction
        check(sessionDao.countDraftExercise(exercise.id) > 0) { "O treino não está em andamento." }
        val before = sessionDao.getSet(setId)
        check(before?.isCompleted == false) { "Desmarque a série para editar." }
        // Uma série já dividida continua válida se o exercício deixou de ser unilateral.
        values.validate(exercise.trackingType, exercise.isUnilateral || before.sidesSplit)
        sessionDao.updateSetValues(setId, values.weightKg, values.reps, values.durationSeconds, values.sidesSplit, values.weightKgRight, values.repsRight, values.durationSecondsRight)
        Unit
    }
    }

    override suspend fun saveSetAndSetCompleted(setId: Long, values: SetValues, completed: Boolean) {
        var restUpdate: Triple<Long, Pair<String, String>, RestTimer?>? = null
        coordinator.write {
            database.withTransaction {
                val exercise = requireNotNull(sessionDao.getExerciseOfSet(setId))
                check(sessionDao.countDraftExercise(exercise.id) > 0) { "O treino não está em andamento." }
                val before = requireNotNull(sessionDao.getSet(setId))
                values.validate(exercise.trackingType, exercise.isUnilateral || before.sidesSplit)
                if (before.isCompleted == completed) return@withTransaction
                sessionDao.updateSetValues(setId, values.weightKg, values.reps, values.durationSeconds, values.sidesSplit, values.weightKgRight, values.repsRight, values.durationSecondsRight)
                check(sessionDao.updateSetCompleted(setId, completed) > 0)
                if (completed) {
                    // S16: concluir a última série do treino não inicia descanso (o próximo passo é finalizar).
                    val timer = if (sessionDao.countPendingSets(exercise.sessionId) == 0) null
                        else RestTimer.start(clock.instant(), Duration.ofSeconds(exercise.restSeconds.toLong()))
                    sessionDao.updateRest(exercise.sessionId, timer?.startedAt, timer?.endsAt)
                    val workoutName = sessionDao.getWorkoutName(exercise.sessionId).orEmpty()
                    restUpdate = Triple(exercise.sessionId, workoutName to exercise.exerciseName, timer)
                }
            }
        }
        restUpdate?.let { (sessionId, names, timer) ->
            if (timer != null) {
                restTimerController.onRestStarted(
                    sessionId = sessionId,
                    workoutName = names.first,
                    exerciseName = names.second,
                    restTimer = timer,
                )
            } else {
                restTimerController.onRestCleared(sessionId)
            }
        }
    }

    override suspend fun addSet(sessionExerciseId: Long) = coordinator.write { database.withTransaction {
        if (sessionDao.countDraftExercise(sessionExerciseId) == 0) return@withTransaction
        val lastSet = sessionDao.getLastSet(sessionExerciseId)
        sessionDao.insertSet(
            SessionSetEntity(
                sessionExerciseId = sessionExerciseId,
                position = (lastSet?.position ?: -1) + 1,
                weightKg = lastSet?.weightKg,
                reps = lastSet?.reps,
                durationSeconds = lastSet?.durationSeconds,
                sidesSplit = lastSet?.sidesSplit == true,
                weightKgRight = lastSet?.weightKgRight,
                repsRight = lastSet?.repsRight,
                durationSecondsRight = lastSet?.durationSecondsRight,
                isCompleted = false,
            ),
        )
        Unit
    }
    }

    override suspend fun removeSet(setId: Long): Boolean = coordinator.write { sessionDao.deleteUncompletedSet(setId) > 0
    }

    override suspend fun setExerciseNote(sessionExerciseId: Long, note: String?): Boolean = coordinator.write {
        val cleaned = note?.trim()?.takeIf { it.isNotEmpty() }
        require(cleaned == null || cleaned.length <= com.loggym.domain.model.InputRules.SESSION_NOTE_MAX_LENGTH)
        sessionDao.setExerciseNote(sessionExerciseId, cleaned) > 0
    }

    override suspend fun clearExerciseSets(sessionExerciseId: Long): Boolean = coordinator.write { database.withTransaction {
        if (sessionDao.countDraftExercise(sessionExerciseId) == 0) return@withTransaction false
        sessionDao.clearExerciseSets(sessionExerciseId)
        true
    }
    }

    override suspend fun reorderExercises(sessionId: Long, orderedSessionExerciseIds: List<Long>): Boolean = coordinator.write {
        database.withTransaction {
            if (sessionDao.countDraft(sessionId) == 0) return@withTransaction false
            val currentIds = sessionDao.getSessionExerciseIds(sessionId)
            if (orderedSessionExerciseIds.size != currentIds.size ||
                orderedSessionExerciseIds.toSet() != currentIds.toSet()
            ) return@withTransaction false
            orderedSessionExerciseIds.forEachIndexed { position, sessionExerciseId ->
                sessionDao.updateSessionExercisePosition(sessionId, sessionExerciseId, position)
            }
            true
        }
    }

    override suspend fun addExerciseToSession(
        sessionId: Long,
        exerciseId: Long,
        target: ExerciseTarget,
    ): Long? = coordinator.write {
        val prefillEnabled = preferences.settings.first().prefillEnabled
        database.withTransaction {
            if (sessionDao.countDraft(sessionId) == 0) return@withTransaction null
            val exercise = database.exerciseDao().getById(exerciseId) ?: return@withTransaction null
            require(exercise.trackingType == target.trackingType)
            insertDraftExercise(sessionId, exercise, target, sessionDao.nextSessionExercisePosition(sessionId), prefillEnabled)
        }
    }

    /** Snapshot do exercício e séries pré-preenchidas no rascunho. Deve ser chamada dentro de uma transação. */
    private suspend fun insertDraftExercise(sessionId: Long, exercise: ExerciseEntity, target: ExerciseTarget, position: Int,
        prefillEnabled: Boolean, note: String? = null, skipSets: Int = 0): Long {
        val setCount = (target.targetSets - skipSets).coerceAtLeast(1)
        val sessionExerciseId = sessionDao.insertSessionExercise(
            SessionExerciseEntity(
                sessionId = sessionId,
                exerciseId = exercise.id,
                exerciseName = exercise.name,
                muscleGroups = exercise.muscleGroups,
                position = position,
                targetSets = setCount,
                repMin = target.repMin,
                repMax = target.repMax,
                restSeconds = target.rest.seconds.toInt(),
                targetDurationSeconds = target.durationSeconds,
                trackingType = exercise.trackingType,
                isUnilateral = exercise.isUnilateral,
                note = note,
                equipment = exercise.equipment,
                isAlternating = exercise.isAlternating,
                sideRestSeconds = target.sideRestSeconds,
            ),
        )
        val previous = if (exercise.prefillOverride ?: prefillEnabled) {
            sessionDao.getLastCompletedSets(exercise.id, exercise.trackingType)
                .map { it.values().fitTo(exercise.isUnilateral) }
        } else {
            emptyList()
        }
        sessionDao.insertSets(SetPrefill.build(setCount, previous).mapIndexed { setPosition, values ->
            SessionSetEntity(
                sessionExerciseId = sessionExerciseId,
                position = setPosition,
                weightKg = values.weightKg,
                reps = values.reps,
                durationSeconds = values.durationSeconds,
                sidesSplit = values.sidesSplit,
                weightKgRight = values.weightKgRight,
                repsRight = values.repsRight,
                durationSecondsRight = values.durationSecondsRight,
                isCompleted = false,
            )
        })
        return sessionExerciseId
    }

    override suspend fun replaceSessionExercise(sessionId: Long, sessionExerciseId: Long, exerciseId: Long,
        target: ExerciseTarget): Long? {
        var stoppedTimer = false
        val newId = coordinator.write {
            val prefillEnabled = preferences.settings.first().prefillEnabled
            database.withTransaction {
                if (sessionDao.countDraft(sessionId) == 0) return@withTransaction null
                val current = sessionDao.getSessionExercisesWithSets(sessionId)
                val item = current.firstOrNull { it.exercise.id == sessionExerciseId } ?: return@withTransaction null
                val exercise = database.exerciseDao().getById(exerciseId) ?: return@withTransaction null
                require(exercise.trackingType == target.trackingType)
                val (completed, pending) = item.sets.partition { it.isCompleted }
                val timerSetId = sessionDao.getSessionEntity(sessionId)?.setTimerSetId
                if (timerSetId != null && pending.any { it.id == timerSetId }) {
                    sessionDao.updateSetTimer(sessionId, null, null, null)
                    stoppedTimer = true
                }
                // A anotação acompanha o lugar do exercício só quando o original sai do treino.
                val inserted = insertDraftExercise(sessionId, exercise, target, current.size, prefillEnabled,
                    note = item.exercise.note.takeIf { completed.isEmpty() }, skipSets = completed.size)
                val order = current.map { it.exercise.id }.toMutableList()
                val index = order.indexOf(sessionExerciseId)
                if (completed.isEmpty()) {
                    sessionDao.deleteSessionExerciseInDraft(sessionId, sessionExerciseId)
                    order[index] = inserted
                } else {
                    pending.forEach { sessionDao.deleteUncompletedSet(it.id) }
                    order.add(index + 1, inserted)
                }
                order.forEachIndexed { position, id -> sessionDao.updateSessionExercisePosition(sessionId, id, position) }
                inserted
            }
        }
        if (stoppedTimer) restTimerController.onRestCleared(sessionId)
        return newId
    }

    override suspend fun updateExerciseTargetInDraft(
        sessionId: Long,
        exerciseId: Long,
        target: ExerciseTarget,
    ): Boolean = coordinator.write {
        val prefillEnabled = preferences.settings.first().prefillEnabled
        database.withTransaction {
            if (sessionDao.countDraft(sessionId) == 0) return@withTransaction false
            val matching = sessionDao.getSessionExercisesWithSets(sessionId)
                .filter { it.exercise.exerciseId == exerciseId && it.exercise.trackingType == target.trackingType }
            if (matching.isEmpty()) return@withTransaction false
            val previous = if (database.exerciseDao().getById(exerciseId)?.prefillOverride ?: prefillEnabled) {
                sessionDao.getLastCompletedSets(exerciseId, target.trackingType)
                    .map { it.values().fitTo(matching.first().exercise.isUnilateral) }
            } else {
                emptyList()
            }
            matching.forEach { item ->
                sessionDao.updateSessionExerciseTarget(
                    sessionExerciseId = item.exercise.id,
                    targetSets = target.targetSets,
                    repMin = target.repMin,
                    repMax = target.repMax,
                    restSeconds = target.rest.seconds.toInt(),
                    targetDurationSeconds = target.durationSeconds,
                    sideRestSeconds = target.sideRestSeconds,
                )
                val sortedSets = item.sets.sortedBy { it.position }
                when {
                    target.targetSets > sortedSets.size -> {
                        val template = SetPrefill.build(target.targetSets, previous).drop(sortedSets.size)
                        val nextPosition = (sortedSets.lastOrNull()?.position ?: -1) + 1
                        sessionDao.insertSets(
                            template.mapIndexed { offset, values ->
                                SessionSetEntity(
                                    sessionExerciseId = item.exercise.id,
                                    position = nextPosition + offset,
                                    weightKg = values.weightKg,
                                    reps = values.reps,
                                    durationSeconds = values.durationSeconds,
                                    sidesSplit = values.sidesSplit,
                                    weightKgRight = values.weightKgRight,
                                    repsRight = values.repsRight,
                                    durationSecondsRight = values.durationSecondsRight,
                                    isCompleted = false,
                                )
                            },
                        )
                    }
                    target.targetSets < sortedSets.size -> {
                        val toRemove = sortedSets.size - target.targetSets
                        // Nunca remove séries já concluídas (preserva histórico registrado no treino atual).
                        sortedSets.asReversed()
                            .filter { !it.isCompleted }
                            .take(toRemove)
                            .forEach { set -> sessionDao.deleteUncompletedSet(set.id) }
                    }
                }
            }
            true
        }
    }

    override suspend fun removeExerciseFromDraft(sessionId: Long, exerciseId: Long): Boolean {
        var clearedRest = false
        val removed = coordinator.write {
            database.withTransaction {
                if (sessionDao.countDraft(sessionId) == 0) return@withTransaction false
                val matching = sessionDao.getSessionExercisesWithSets(sessionId)
                    .filter { it.exercise.exerciseId == exerciseId }
                if (matching.isEmpty()) return@withTransaction false
                var deleted = 0
                matching.forEach { item ->
                    deleted += sessionDao.deleteSessionExerciseInDraft(sessionId, item.exercise.id)
                }
                if (deleted > 0) {
                    clearedRest = normalizeDraftAfterExerciseRemoval(sessionId)
                }
                deleted > 0
            }
        }
        if (clearedRest) restTimerController.onRestCleared(sessionId)
        return removed
    }

    override suspend fun removeSessionExercise(sessionId: Long, sessionExerciseId: Long): Boolean {
        var clearedRest = false
        val removed = coordinator.write {
            database.withTransaction {
                if (sessionDao.countDraft(sessionId) == 0) return@withTransaction false
                val deleted = sessionDao.deleteSessionExerciseInDraft(sessionId, sessionExerciseId) > 0
                if (deleted) {
                    clearedRest = normalizeDraftAfterExerciseRemoval(sessionId)
                }
                deleted
            }
        }
        if (clearedRest) restTimerController.onRestCleared(sessionId)
        return removed
    }

    private suspend fun normalizeDraftAfterExerciseRemoval(sessionId: Long): Boolean {
        val remainingIds = sessionDao.getSessionExerciseIds(sessionId)
        remainingIds.forEachIndexed { position, id ->
            sessionDao.updateSessionExercisePosition(sessionId, id, position)
        }
        if (remainingIds.isEmpty()) {
            sessionDao.updateRest(sessionId, startedAt = null, endsAt = null)
            return true
        }
        return false
    }

    override suspend fun reorderDraftExercisesByExerciseIds(
        sessionId: Long,
        orderedExerciseIds: List<Long>,
    ): Boolean = coordinator.write {
        database.withTransaction {
            if (sessionDao.countDraft(sessionId) == 0) return@withTransaction false
            val current = sessionDao.getSessionExercisesWithSets(sessionId)
            if (current.size < 2) return@withTransaction false
            val remaining = current.toMutableList()
            val reordered = buildList {
                orderedExerciseIds.forEach { exerciseId ->
                    val matches = remaining.filter { it.exercise.exerciseId == exerciseId }
                    addAll(matches)
                    remaining.removeAll(matches)
                }
                addAll(remaining)
            }
            if (reordered.map { it.exercise.id } == current.map { it.exercise.id }) return@withTransaction false
            reordered.forEachIndexed { position, item ->
                sessionDao.updateSessionExercisePosition(sessionId, item.exercise.id, position)
            }
            true
        }
    }

    override suspend fun renameDraftWorkout(sessionId: Long, workoutName: String): Boolean {
        val trimmed = workoutName.trim()
        require(trimmed.isNotEmpty())
        return coordinator.write { sessionDao.updateDraftWorkoutName(sessionId, trimmed) > 0 }
    }

    override suspend fun startSetTimer(setId: Long): Boolean {
        var started: Pair<SessionExerciseEntity, com.loggym.domain.logic.SetTimer>? = null
        coordinator.write {
            database.withTransaction {
                val exercise = sessionDao.getExerciseOfSet(setId) ?: return@withTransaction
                if (sessionDao.countDraftExercise(exercise.id) == 0 || exercise.trackingType != TrackingType.TIME) return@withTransaction
                val set = sessionDao.getSet(setId) ?: return@withTransaction
                if (set.isCompleted) return@withTransaction
                val target = set.durationSeconds ?: exercise.targetDurationSeconds ?: return@withTransaction
                val timer = com.loggym.domain.logic.SetTimer.start(setId, clock.instant(), target, if (exercise.isUnilateral) 2 else 1,
                    exercise.sideRestSeconds ?: com.loggym.domain.logic.SetTimer.SWITCH_SECONDS)
                sessionDao.updateRest(exercise.sessionId, startedAt = null, endsAt = null)
                sessionDao.updateSetTimer(exercise.sessionId, setId, timer.startedAt, timer.targetSeconds, timer.switchSeconds)
                started = exercise to timer
            }
        }
        val (exercise, timer) = started ?: return false
        restTimerController.onRestCleared(exercise.sessionId)
        restTimerController.onRestStarted(
            sessionId = exercise.sessionId,
            workoutName = sessionDao.getWorkoutName(exercise.sessionId).orEmpty(),
            exerciseName = exercise.exerciseName,
            restTimer = RestTimer(timer.startedAt, timer.targetReachedAt),
            kind = com.loggym.domain.rest.TimerKind.SET,
        )
        return true
    }

    override suspend fun stopSetTimer(sessionId: Long) {
        val session = sessionDao.getSessionEntity(sessionId) ?: return
        val setId = session.setTimerSetId ?: return
        val startedAt = session.setTimerStartedAt
        val target = session.setTimerTargetSeconds
        val exercise = sessionDao.getExerciseOfSet(setId)
        val set = sessionDao.getSet(setId)
        if (startedAt == null || target == null || exercise == null || set == null || set.isCompleted) {
            cancelSetTimer(sessionId); return
        }
        val timer = com.loggym.domain.logic.SetTimer(setId, startedAt, target, if (exercise.isUnilateral) 2 else 1,
            session.setTimerSwitchSeconds ?: com.loggym.domain.logic.SetTimer.SWITCH_SECONDS)
        val sides = timer.sideDurations(clock.instant())
        val first = sides[0]
        if (first <= 0) { cancelSetTimer(sessionId); return }
        val right = sides.getOrNull(1)?.takeIf { it > 0 }
        // Parado antes do lado direito começar: registra um valor único (editável depois).
        val values = set.values().copy(durationSeconds = first, sidesSplit = right != null,
            durationSecondsRight = right, weightKgRight = null)
        // Primeiro registra (e inicia o descanso); só então limpa o cronômetro — uma interrupção entre os dois deixa
        // um cronômetro de série já concluída, que o mapeamento ignora e o próximo início substitui.
        saveSetAndSetCompleted(setId, values, true)
        coordinator.write { sessionDao.updateSetTimer(sessionId, null, null, null) }
    }

    override suspend fun cancelSetTimer(sessionId: Long) {
        coordinator.write { sessionDao.updateSetTimer(sessionId, null, null, null) }
        restTimerController.onRestCleared(sessionId)
    }

    override suspend fun startSideRest(setId: Long): Boolean {
        var started: Pair<SessionExerciseEntity, RestTimer>? = null
        coordinator.write {
            database.withTransaction {
                val exercise = sessionDao.getExerciseOfSet(setId) ?: return@withTransaction
                if (sessionDao.countDraftExercise(exercise.id) == 0 || !exercise.isUnilateral ||
                    exercise.trackingType != TrackingType.WEIGHT_REPS || sessionDao.getSet(setId)?.isCompleted != false) return@withTransaction
                if (sessionDao.getSessionEntity(exercise.sessionId)?.setTimerSetId != null) return@withTransaction
                val timer = RestTimer.start(clock.instant(), Duration.ofSeconds((exercise.sideRestSeconds ?: 0).toLong())) ?: return@withTransaction
                sessionDao.updateRest(exercise.sessionId, timer.startedAt, timer.endsAt, betweenSides = true)
                started = exercise to timer
            }
        }
        val (exercise, timer) = started ?: return false
        restTimerController.onRestStarted(exercise.sessionId, sessionDao.getWorkoutName(exercise.sessionId).orEmpty(),
            exercise.exerciseName, timer, com.loggym.domain.rest.TimerKind.SIDES)
        return true
    }

    override suspend fun skipRest(sessionId: Long) {
        coordinator.write { sessionDao.updateRest(sessionId, startedAt = null, endsAt = null) }
        restTimerController.onRestCleared(sessionId)
    }

    override suspend fun finishSession(sessionId: Long, partial: Boolean): FinishSessionResult {
        val result = coordinator.write {
            database.withTransaction {
                when {
                    sessionDao.countDraft(sessionId) == 0 -> FinishSessionResult.NotADraft
                    sessionDao.countCompletedSets(sessionId) == 0 -> FinishSessionResult.NoCompletedSets
                    else -> {
                        sessionDao.deleteUncompletedSets(sessionId)
                        sessionDao.deleteExercisesWithoutSets(sessionId)
                        sessionDao.markCompleted(sessionId, clock.instant(), partial)
                        FinishSessionResult.Finished
                    }
                }
            }
        }
        if (result == FinishSessionResult.Finished) {
            restTimerController.onRestCleared(sessionId)
            runCatching { draftTimerStore.clearForSession(sessionId) }
                .onFailure { if (it is CancellationException) throw it }
        }
        return result
    }

    /** Cópia do último treino excluído, só em memória: some ao descartar ou ao encerrar o app. */
    @Volatile private var lastDeleted: com.loggym.data.local.relation.SessionWithExercises? = null

    override suspend fun deleteCompletedSession(sessionId: Long): Boolean = coordinator.write {
        database.withTransaction {
            val copy = sessionDao.getCompletedWithExercises(sessionId)
            (sessionDao.deleteCompleted(sessionId) > 0).also { if (it) lastDeleted = copy }
        }
    }

    override suspend fun undoDeleteCompletedSession(): Boolean = coordinator.write {
        val copy = lastDeleted ?: return@write false
        database.withTransaction {
            if (sessionDao.getSessionEntity(copy.session.id) != null) return@withTransaction false
            sessionDao.insertSession(copy.session)
            copy.exercises.forEach { item ->
                sessionDao.insertSessionExercise(item.exercise)
                sessionDao.insertSets(item.sets)
            }
            true
        }.also { lastDeleted = null }
    }

    override fun forgetDeletedSession() { lastDeleted = null }

    override suspend fun addCompletedExercise(sessionId: Long, exerciseId: Long): Long? = coordinator.write {
        database.withTransaction {
            if (sessionDao.getSessionEntity(sessionId)?.status != SessionStatus.COMPLETED) return@withTransaction null
            val exercise = database.exerciseDao().getById(exerciseId) ?: return@withTransaction null
            val target = if (exercise.trackingType == TrackingType.TIME) ExerciseTarget.Timed(1, 30, Duration.ofSeconds(90))
                else InputRules.DEFAULT_TARGET.copy(targetSets = 1)
            val id = sessionDao.insertSessionExercise(SessionExerciseEntity(sessionId = sessionId, exerciseId = exercise.id,
                exerciseName = exercise.name, muscleGroups = exercise.muscleGroups, position = sessionDao.nextSessionExercisePosition(sessionId),
                targetSets = target.targetSets, repMin = target.repMin, repMax = target.repMax, targetDurationSeconds = target.durationSeconds,
                restSeconds = target.rest.seconds.toInt(), trackingType = exercise.trackingType, isUnilateral = exercise.isUnilateral,
                equipment = exercise.equipment, isAlternating = exercise.isAlternating))
            // Valores ausentes (não zero) até a pessoa preencher; nada é inventado a partir de outro treino.
            sessionDao.insertSet(SessionSetEntity(sessionExerciseId = id, position = 0, weightKg = null, reps = null, isCompleted = true))
        }
    }

    override suspend fun replaceCompletedExercise(sessionExerciseId: Long, exerciseId: Long): Boolean = coordinator.write {
        database.withTransaction {
            val current = sessionDao.getSessionExercise(sessionExerciseId) ?: return@withTransaction false
            val exercise = database.exerciseDao().getById(exerciseId) ?: return@withTransaction false
            if (exercise.trackingType != current.trackingType) return@withTransaction false
            sessionDao.updateCompletedExerciseIdentity(sessionExerciseId, exercise.id, exercise.name, exercise.muscleGroups,
                exercise.isUnilateral, exercise.isAlternating, exercise.equipment) > 0
        }
    }

    override suspend fun reorderCompletedExercises(sessionId: Long, orderedSessionExerciseIds: List<Long>): Boolean = coordinator.write {
        database.withTransaction {
            if (sessionDao.getSessionEntity(sessionId)?.status != SessionStatus.COMPLETED) return@withTransaction false
            if (orderedSessionExerciseIds.sorted() != sessionDao.getSessionExerciseIds(sessionId).sorted()) return@withTransaction false
            orderedSessionExerciseIds.forEachIndexed { position, id -> sessionDao.updateCompletedExercisePosition(id, position) }
            true
        }
    }

    override suspend fun setSessionPartial(sessionId: Long, partial: Boolean): Boolean =
        coordinator.write { sessionDao.updatePartial(sessionId, partial) > 0 }

    override suspend fun updateCompletedSessionTimes(sessionId: Long, startedAt: java.time.Instant, finishedAt: java.time.Instant): Boolean {
        require(!finishedAt.isBefore(startedAt)) { "O término não pode anteceder o início." }
        return coordinator.write { sessionDao.updateCompletedTimes(sessionId, startedAt, finishedAt) > 0 }
    }

    override suspend fun updateCompletedSet(setId: Long, values: SetValues): Boolean = coordinator.write {
        database.withTransaction {
            val exercise = sessionDao.getExerciseOfSet(setId) ?: return@withTransaction false
            if (sessionDao.countCompletedExercise(exercise.id) == 0) return@withTransaction false
            values.validate(exercise.trackingType, exercise.isUnilateral)
            sessionDao.updateCompletedSetValues(setId, values.weightKg, values.reps, values.durationSeconds, values.sidesSplit, values.weightKgRight, values.repsRight, values.durationSecondsRight) > 0
        }
    }

    override suspend fun addCompletedSet(sessionExerciseId: Long): Long? = coordinator.write {
        database.withTransaction {
            if (sessionDao.countCompletedExercise(sessionExerciseId) == 0) return@withTransaction null
            val last = sessionDao.getLastSet(sessionExerciseId)
            sessionDao.insertSet(SessionSetEntity(sessionExerciseId = sessionExerciseId,
                position = sessionDao.nextSetPosition(sessionExerciseId), weightKg = last?.weightKg, reps = last?.reps,
                durationSeconds = last?.durationSeconds, isCompleted = true, sidesSplit = last?.sidesSplit == true,
                weightKgRight = last?.weightKgRight, repsRight = last?.repsRight, durationSecondsRight = last?.durationSecondsRight))
        }
    }

    override suspend fun removeCompletedSet(setId: Long): Boolean = coordinator.write {
        database.withTransaction {
            val exercise = sessionDao.getExerciseOfSet(setId) ?: return@withTransaction false
            if (sessionDao.countCompletedExercise(exercise.id) == 0) return@withTransaction false
            // Um treino concluído sempre mantém ao menos uma série (para esvaziá-lo, exclua o treino).
            if (sessionDao.countCompletedSets(exercise.sessionId) <= 1) return@withTransaction false
            sessionDao.deleteSet(setId)
            if (sessionDao.countSets(exercise.id) == 0) sessionDao.deleteSessionExercise(exercise.id)
            true
        }
    }

    override suspend fun discardSession(sessionId: Long): Boolean {
        val deleted = coordinator.write { sessionDao.deleteDraft(sessionId) > 0 }
        if (deleted) {
            restTimerController.onRestCleared(sessionId)
            runCatching { draftTimerStore.clearForSession(sessionId) }
                .onFailure { if (it is CancellationException) throw it }
        }
        return deleted
    }

}

/** S16: valores completos de uma série gravada (inclui lados). */
internal fun SessionSetEntity.values() = SetValues(weightKg, reps, durationSeconds, sidesSplit, weightKgRight, repsRight, durationSecondsRight)
