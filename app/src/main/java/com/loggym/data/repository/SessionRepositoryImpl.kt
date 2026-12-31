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
import com.loggym.data.local.entity.SessionPlannedExerciseEntity
import com.loggym.data.local.entity.SessionSetEntity
import com.loggym.data.local.relation.WorkoutWithExercises
import com.loggym.data.mapper.target
import com.loggym.data.mapper.toDomain
import com.loggym.data.mapper.toPerformedExercises
import com.loggym.data.mapper.toSummary
import com.loggym.domain.logic.RestTimer
import com.loggym.domain.logic.SetPrefill
import com.loggym.domain.logic.SetValues
import com.loggym.domain.logic.SideValues
import com.loggym.domain.model.SetSide
import com.loggym.domain.rest.TimerKind
import com.loggym.domain.model.CustomMuscleGroupId
import com.loggym.domain.model.ExerciseChoice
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
import com.loggym.domain.backup.BackupMode
import com.loggym.domain.backup.auto.AutoBackupRules
import com.loggym.domain.backup.auto.AutoBackupStore
import com.loggym.domain.backup.auto.NoAutoBackupStore
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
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
    private val autoBackup: AutoBackupStore = NoAutoBackupStore,
) : SessionRepository {
    private val variations = VariationStore(database)

    override fun observeDraft(): Flow<Session?> = sessionDao.observeDraft().map { it?.toDomain() }

    override fun observeHistory(): Flow<List<SessionSummary>> =
        sessionDao.observeHistoryRows().map { rows -> rows.map { it.toSummary() } }

    override fun observeLastCompletedWorkouts(): Flow<Map<Long, java.time.Instant>> =
        sessionDao.observeLastCompletedWorkouts().map { rows -> rows.associate { it.workoutId to it.startedAt } }

    override fun observeHistoryExercises(): Flow<List<com.loggym.domain.logic.HistoryExerciseTotals>> =
        sessionDao.observeHistoryExerciseRows().map { rows -> rows.map { it.toDomain() } }

    override suspend fun getPlannedExercises(sessionId: Long): List<com.loggym.domain.model.PlannedExercise> =
        sessionDao.getPlannedExercises(sessionId).map { it.toDomain() }

    override suspend fun getExerciseProgress(exerciseId: Long, trackingType: TrackingType): List<com.loggym.domain.logic.ExerciseProgressPoint> {
        require(exerciseId > 0)
        val rows = sessionDao.getExerciseProgress(exerciseId, trackingType)
        // UX-FB-60: a maior carga só se compara com treinos anotados do mesmo jeito que o último.
        val mode = rows.lastOrNull()?.loadMode
        return rows.map {
            com.loggym.domain.logic.ExerciseProgressPoint(it.sessionId, it.startedAt, it.maxWeightKg.takeIf { _ -> it.loadMode == mode }, it.volumeKg, it.maxDurationSeconds)
        }
    }

    override fun observePerformedExercises(): Flow<List<com.loggym.domain.model.PerformedExercise>> =
        sessionDao.observePerformedSets().map { it.toPerformedExercises() }

    override suspend fun getPerformedExercise(exerciseId: Long, trackingType: TrackingType): List<com.loggym.domain.model.PerformedExercise> {
        require(exerciseId > 0)
        return sessionDao.getPerformedSets(exerciseId, trackingType).toPerformedExercises()
    }

    override fun observePlannedExercises(): Flow<List<com.loggym.domain.model.SessionPlannedExercise>> =
        sessionDao.observePlannedRows().map { rows -> rows.map { it.toDomain() } }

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

    override suspend fun getExerciseNotesPage(exerciseId: Long, cursor: com.loggym.domain.model.ExerciseNotesCursor?):
        com.loggym.domain.model.ExerciseNotesPage {
        require(exerciseId > 0)
        val found = sessionDao.getExerciseNotes(exerciseId, cursor?.startedAt, cursor?.sessionId, cursor?.sessionExerciseId,
            NOTES_PAGE_SIZE + 1)
        val page = found.take(NOTES_PAGE_SIZE)
        return com.loggym.domain.model.ExerciseNotesPage(page, if (found.size > NOTES_PAGE_SIZE) page.last().let {
            com.loggym.domain.model.ExerciseNotesCursor(it.startedAt, it.sessionId, it.sessionExerciseId) } else null)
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
                workoutColor = workout.workout.color
                    ?: com.loggym.domain.model.LegacyWorkoutColors.toRgb(null, workout.workout.position, workout.workout.name),
            ),
        )
        workout.exercises
            .sortedBy { it.workoutExercise.position }
            .forEachIndexed { position, item ->
                val target = item.workoutExercise.target()
                val planned = sessionDao.insertPlannedExercise(SessionPlannedExerciseEntity(sessionId = sessionId,
                    exerciseId = item.exercise.id, exerciseName = item.exercise.name, muscleGroups = item.exercise.muscleGroups,
                    primaryGroup = item.exercise.primaryGroup, position = position, trackingType = item.exercise.trackingType,
                    targetSets = target.targetSets, repMin = target.repMin, repMax = target.repMax,
                    targetDurationSeconds = target.durationSeconds))
                insertDraftExercise(sessionId, item.exercise, target, position, prefillEnabled, planned)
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
        // S18: digitação no lado pendente nunca altera o lado já confirmado.
        val confirmed = before.confirmedSide.takeIf { exercise.isUnilateral }
        saveValues(setId, if (confirmed == null) values else values.withSide(confirmed, before.values().side(confirmed)))
    }
    }

    private suspend fun saveValues(setId: Long, values: SetValues) {
        sessionDao.updateSetValues(setId, values.weightKg, values.reps, values.durationSeconds, values.sidesSplit,
            values.weightKgRight, values.repsRight, values.durationSecondsRight)
    }

    /** Aviso ao serviço de descanso, enviado só depois do commit; [timer] nulo encerra o que estiver ativo. */
    private class RestNotice(val sessionId: Long, val workoutName: String, val exerciseName: String, val timer: RestTimer?,
        val kind: TimerKind)

    private fun send(notice: RestNotice?) {
        when {
            notice == null -> Unit
            notice.timer == null -> restTimerController.onRestCleared(notice.sessionId)
            else -> restTimerController.onRestStarted(notice.sessionId, notice.workoutName, notice.exerciseName, notice.timer, notice.kind)
        }
    }

    /**
     * Descanso que segue uma confirmação: entre lados ou entre séries. Substitui o descanso anterior e encerra o
     * cronômetro da própria série; se outra série estiver sendo cronometrada, ela prevalece e nenhum descanso começa.
     * Deve ser chamada dentro de uma transação.
     */
    private suspend fun startRestAfter(exercise: SessionExerciseEntity, setId: Long, betweenSides: Boolean,
        from: java.time.Instant = clock.instant()): RestNotice? {
        val sessionId = exercise.sessionId
        val timedSet = sessionDao.getSessionEntity(sessionId)?.setTimerSetId?.takeIf { sessionDao.getSet(it)?.isCompleted == false }
        if (timedSet != null && timedSet != setId) {
            sessionDao.updateRest(sessionId, null, null)
            return null
        }
        if (timedSet != null) sessionDao.updateSetTimer(sessionId, null, null, null)
        val seconds = when {
            betweenSides -> exercise.sideRest()
            // S16: concluir a última série do treino não inicia descanso (o próximo passo é finalizar).
            sessionDao.countPendingSets(sessionId) == 0 -> 0
            else -> exercise.restSeconds
        }
        val timer = RestTimer.start(from, Duration.ofSeconds(seconds.toLong()))
        sessionDao.updateRest(sessionId, timer?.startedAt, timer?.endsAt, betweenSides && timer != null, setId.takeIf { timer != null })
        return RestNotice(sessionId, sessionDao.getWorkoutName(sessionId).orEmpty(), exercise.exerciseName, timer,
            if (betweenSides) TimerKind.SIDES else TimerKind.REST)
    }

    /** Sem valor: nenhum descanso entre lados na carga; nas séries de tempo, a troca de 5 s anterior à configuração. */
    private fun SessionExerciseEntity.sideRest(): Int =
        sideRestSeconds ?: if (trackingType == TrackingType.TIME) com.loggym.domain.logic.SetTimer.SWITCH_SECONDS else 0

    /**
     * Encerra o descanso ou o cronômetro cuja série de origem foi desmarcada, limpa ou removida, para não haver alarme
     * tardio. Deve ser chamada dentro de uma transação; retorna true se algo foi encerrado.
     */
    private suspend fun reconcileTimers(sessionId: Long): Boolean {
        val session = sessionDao.getSessionEntity(sessionId) ?: return false
        var cleared = false
        session.restSetId?.let { id ->
            val origin = sessionDao.getSet(id)
            val valid = if (session.restBetweenSides) origin?.confirmedSide != null else origin?.isCompleted == true
            if (!valid) { sessionDao.updateRest(sessionId, null, null); cleared = true }
        }
        session.setTimerSetId?.let { id ->
            if (sessionDao.getSet(id)?.isCompleted != false) { sessionDao.updateSetTimer(sessionId, null, null, null); cleared = true }
        }
        return cleared
    }

    override suspend fun saveSetAndSetCompleted(setId: Long, values: SetValues, completed: Boolean) {
        var notice: RestNotice? = null
        var clearedIn: Long? = null
        coordinator.write {
            database.withTransaction {
                val exercise = requireNotNull(sessionDao.getExerciseOfSet(setId))
                check(sessionDao.countDraftExercise(exercise.id) > 0) { "O treino não está em andamento." }
                val before = requireNotNull(sessionDao.getSet(setId))
                values.validate(exercise.trackingType, exercise.isUnilateral || before.sidesSplit)
                if (before.isCompleted == completed) return@withTransaction
                saveValues(setId, values)
                check(sessionDao.updateSetCompleted(setId, completed, clock.instant().takeIf { completed }) > 0)
                if (completed) notice = startRestAfter(exercise, setId, betweenSides = false)
                else if (reconcileTimers(exercise.sessionId)) clearedIn = exercise.sessionId
            }
        }
        send(notice)
        clearedIn?.let(restTimerController::onRestCleared)
    }

    override suspend fun confirmSide(setId: Long, side: SetSide, values: SideValues, propagateWeight: Boolean, mirror: Boolean): Boolean {
        var notice: RestNotice? = null
        val confirmed = coordinator.write {
            database.withTransaction {
                val exercise = sessionDao.getExerciseOfSet(setId) ?: return@withTransaction false
                if (sessionDao.countDraftExercise(exercise.id) == 0 || !exercise.isUnilateral) return@withTransaction false
                val before = requireNotNull(sessionDao.getSet(setId))
                if (before.isCompleted || before.confirmedSide == side) return@withTransaction false
                val completes = recordSide(exercise, before, side, values, mirror)
                if (propagateWeight && exercise.trackingType == TrackingType.WEIGHT_REPS) {
                    sessionDao.getSessionExercisesWithSets(exercise.sessionId).first { it.exercise.id == exercise.id }.sets
                        .filter { it.position > before.position && !it.isCompleted }
                        .forEach { saveValues(it.id, it.values().withSideWeight(side, values.weightKg, it.confirmedSide)) }
                }
                notice = startRestAfter(exercise, setId, betweenSides = !completes)
                true
            }
        }
        send(notice)
        return confirmed
    }

    /** Grava o lado executado e a confirmação; retorna true se a série ficou completa. Dentro de uma transação. */
    private suspend fun recordSide(exercise: SessionExerciseEntity, set: SessionSetEntity, side: SetSide, values: SideValues,
        mirror: Boolean = false): Boolean {
        val completes = set.confirmedSide == side.other
        val next = set.values().withSide(side, values)
            .let { if (exercise.trackingType == TrackingType.WEIGHT_REPS) it.suggestingWeight(side, set.confirmedSide) else it }
            .let { if (mirror) it.mirroring(side, set.confirmedSide) else it }
        next.validate(exercise.trackingType, unilateral = true)
        saveValues(set.id, next)
        check(sessionDao.updateSetCompleted(set.id, completes, clock.instant().takeIf { completes }, side.takeUnless { completes }) > 0)
        return completes
    }

    override suspend fun unconfirmSide(setId: Long, side: SetSide): Boolean {
        var clearedIn: Long? = null
        val undone = coordinator.write {
            database.withTransaction {
                val exercise = sessionDao.getExerciseOfSet(setId) ?: return@withTransaction false
                if (sessionDao.countDraftExercise(exercise.id) == 0) return@withTransaction false
                val before = requireNotNull(sessionDao.getSet(setId))
                if (!before.isCompleted && before.confirmedSide != side) return@withTransaction false
                check(sessionDao.updateSetCompleted(setId, false, null, side.other.takeIf { before.isCompleted }) > 0)
                if (reconcileTimers(exercise.sessionId)) clearedIn = exercise.sessionId
                true
            }
        }
        clearedIn?.let(restTimerController::onRestCleared)
        return undone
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

    override suspend fun removeSet(setId: Long): Boolean = reconcilingWrite {
        val sessionId = sessionDao.getExerciseOfSet(setId)?.sessionId
        (sessionDao.deleteUncompletedSet(setId) > 0) to sessionId
    }

    /** Executa [block] em uma transação e encerra descanso/cronômetro que perdeu a série de origem. */
    private suspend fun reconcilingWrite(block: suspend () -> Pair<Boolean, Long?>): Boolean {
        var clearedIn: Long? = null
        val result = coordinator.write {
            database.withTransaction {
                val (changed, sessionId) = block()
                if (changed && sessionId != null && reconcileTimers(sessionId)) clearedIn = sessionId
                changed
            }
        }
        clearedIn?.let(restTimerController::onRestCleared)
        return result
    }

    override suspend fun setExerciseNote(sessionExerciseId: Long, note: String?): Boolean = coordinator.write {
        val cleaned = note?.trim()?.takeIf { it.isNotEmpty() }
        require(cleaned == null || cleaned.length <= com.loggym.domain.model.InputRules.SESSION_NOTE_MAX_LENGTH)
        sessionDao.setExerciseNote(sessionExerciseId, cleaned) > 0
    }

    override suspend fun clearExerciseSets(sessionExerciseId: Long): Boolean = reconcilingWrite {
        if (sessionDao.countDraftExercise(sessionExerciseId) == 0) return@reconcilingWrite false to null
        sessionDao.clearExerciseSets(sessionExerciseId)
        true to sessionDao.getSessionExercise(sessionExerciseId)?.sessionId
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
    ): Long? = addExerciseToSession(sessionId, ExerciseChoice.Existing(exerciseId), target)

    override suspend fun addExerciseToSession(sessionId: Long, choice: ExerciseChoice, target: ExerciseTarget): Long? = coordinator.write {
        val prefillEnabled = preferences.settings.first().prefillEnabled
        database.withTransaction {
            if (sessionDao.countDraft(sessionId) == 0) return@withTransaction null
            val exercise = variations.resolve(choice) ?: return@withTransaction null
            require(exercise.trackingType == target.trackingType)
            insertDraftExercise(sessionId, exercise, target, sessionDao.nextSessionExercisePosition(sessionId), prefillEnabled,
                sessionDao.getMissingPlannedId(sessionId, exercise.id, exercise.trackingType))
        }
    }

    /** Séries do último treino, para preencher o novo. Se a carga passou a ser anotada de outro jeito, vêm só as repetições (UX-FB-60). */
    private suspend fun previousValues(exerciseId: Long, type: TrackingType, unilateral: Boolean, mode: com.loggym.domain.model.LoadMode?): List<SetValues> {
        val sets = sessionDao.getLastCompletedSets(exerciseId, type)
        val sameMode = sets.isEmpty() || sessionDao.getLoadMode(sets.first().sessionExerciseId) == mode
        return sets.map { set -> set.values().fitTo(unilateral).let { if (sameMode) it else it.copy(weightKg = null, weightKgRight = null) } }
    }

    /** Snapshot do exercício e séries pré-preenchidas no rascunho. Deve ser chamada dentro de uma transação. */
    private suspend fun insertDraftExercise(sessionId: Long, exercise: ExerciseEntity, target: ExerciseTarget, position: Int,
        prefillEnabled: Boolean, plannedId: Long?, note: String? = null, skipSets: Int = 0): Long {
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
                primaryGroup = exercise.primaryGroup,
                plannedId = plannedId,
                loadMode = exercise.effectiveLoadMode,
            ),
        )
        val previous = if (exercise.prefillOverride ?: prefillEnabled) {
            previousValues(exercise.id, exercise.trackingType, exercise.isUnilateral, exercise.effectiveLoadMode)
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
        target: ExerciseTarget): Long? = replaceSessionExercise(sessionId, sessionExerciseId, ExerciseChoice.Existing(exerciseId), target)

    override suspend fun replaceSessionExercise(sessionId: Long, sessionExerciseId: Long, choice: ExerciseChoice, target: ExerciseTarget): Long? {
        var stoppedTimer = false
        val newId = coordinator.write {
            val prefillEnabled = preferences.settings.first().prefillEnabled
            database.withTransaction {
                if (sessionDao.countDraft(sessionId) == 0) return@withTransaction null
                val current = sessionDao.getSessionExercisesWithSets(sessionId)
                val item = current.firstOrNull { it.exercise.id == sessionExerciseId } ?: return@withTransaction null
                val exercise = variations.resolve(choice) ?: return@withTransaction null
                require(exercise.trackingType == target.trackingType)
                // Só o cadastro da variação mudou: o que já foi preenchido continua como está.
                if (exercise.id == item.exercise.exerciseId) return@withTransaction sessionExerciseId
                // Série com um lado confirmado fica no original: nada executado se perde.
                val (completed, pending) = item.sets.partition { it.isCompleted || it.confirmedSide != null }
                // A anotação acompanha o lugar do exercício só quando o original sai do treino.
                val inserted = insertDraftExercise(sessionId, exercise, target, current.size, prefillEnabled, item.exercise.plannedId,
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
                stoppedTimer = reconcileTimers(sessionId)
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
    ): Boolean = writeTarget(target) {
        if (sessionDao.countDraft(sessionId) == 0) emptyList()
        else sessionDao.getSessionExercisesWithSets(sessionId).filter { it.exercise.exerciseId == exerciseId && it.exercise.trackingType == target.trackingType }
    }

    override suspend fun updateSessionExerciseTarget(sessionExerciseId: Long, target: ExerciseTarget): Boolean = writeTarget(target) {
        val sessionId = sessionDao.getDraftId() ?: return@writeTarget emptyList()
        sessionDao.getSessionExercisesWithSets(sessionId).filter { it.exercise.id == sessionExerciseId && it.exercise.trackingType == target.trackingType }
    }

    /** Aplica [target] às ocorrências encontradas, todas do mesmo exercício e do mesmo rascunho; false se não houver nenhuma. */
    private suspend fun writeTarget(target: ExerciseTarget, find: suspend () -> List<com.loggym.data.local.relation.SessionExerciseWithSets>): Boolean {
        val prefillEnabled = preferences.settings.first().prefillEnabled
        var notice: RestNotice? = null
        var clearedIn: Long? = null
        val updated = coordinator.write { database.withTransaction {
            val matching = find().ifEmpty { return@withTransaction false }
            val sessionId = matching.first().exercise.sessionId
            val exerciseId = matching.first().exercise.exerciseId
            val previous = if (exerciseId != null && database.exerciseDao().getById(exerciseId)?.prefillOverride ?: prefillEnabled) {
                matching.first().exercise.let { previousValues(exerciseId, target.trackingType, it.isUnilateral, it.loadMode) }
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
                        // Sem um treino anterior com tantas séries, a nova repete a última deste, como no botão de adicionar.
                        val template = SetPrefill.build(target.targetSets, previous).drop(sortedSets.size)
                            .map { if (it == SetValues.EMPTY) sortedSets.lastOrNull()?.values() ?: it else it }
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
                            .filter { !it.isCompleted && it.confirmedSide == null }
                            .take(toRemove)
                            .forEach { set -> sessionDao.deleteUncompletedSet(set.id) }
                    }
                }
            }
            if (reconcileTimers(sessionId)) clearedIn = sessionId
            else matching.forEach { item -> retimeRest(sessionId, item, target)?.let { notice = it } }
            true
        } }
        send(notice)
        clearedIn?.let(restTimerController::onRestCleared)
        return updated
    }

    /** Ajusta o descanso que está correndo por causa de [item]. Deve ser chamada dentro de uma transação, com a meta já gravada. */
    private suspend fun retimeRest(sessionId: Long, item: com.loggym.data.local.relation.SessionExerciseWithSets, target: ExerciseTarget): RestNotice? {
        val session = sessionDao.getSessionEntity(sessionId) ?: return null
        val startedAt = session.restStartedAt ?: return null
        val now = clock.instant()
        if (item.sets.none { it.id == session.restSetId } || session.restEndsAt?.isAfter(now) != true) return null
        val sides = session.restBetweenSides
        val before = if (sides) item.exercise.sideRest() else item.exercise.restSeconds
        val after = if (sides) item.exercise.copy(sideRestSeconds = target.sideRestSeconds).sideRest() else target.rest.seconds.toInt()
        if (before == after) return null
        val timer = RestTimer.start(startedAt, Duration.ofSeconds(after.toLong()))?.takeIf { it.endsAt.isAfter(now) }
        sessionDao.updateRest(sessionId, timer?.startedAt, timer?.endsAt, sides && timer != null, session.restSetId.takeIf { timer != null })
        return RestNotice(sessionId, session.workoutName, item.exercise.exerciseName, timer, if (sides) TimerKind.SIDES else TimerKind.REST)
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
            sessionDao.updateSetTimer(sessionId, null, null, null)
            return true
        }
        return reconcileTimers(sessionId)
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

    override suspend fun startSetTimer(setId: Long, side: SetSide?): Boolean {
        var notice: RestNotice? = null
        coordinator.write {
            database.withTransaction {
                val exercise = sessionDao.getExerciseOfSet(setId) ?: return@withTransaction
                if (sessionDao.countDraftExercise(exercise.id) == 0 || exercise.trackingType != TrackingType.TIME) return@withTransaction
                val set = sessionDao.getSet(setId) ?: return@withTransaction
                if (set.isCompleted || (exercise.isUnilateral && side != null && set.confirmedSide == side)) return@withTransaction
                val only = if (exercise.isUnilateral) set.confirmedSide?.other ?: side?.takeIf { it == SetSide.RIGHT } else null
                val target = set.values().side(only ?: SetSide.LEFT).durationSeconds ?: exercise.targetDurationSeconds ?: return@withTransaction
                val timer = com.loggym.domain.logic.SetTimer.start(setId, clock.instant(), target,
                    if (exercise.isUnilateral && only == null) 2 else 1, exercise.sideRest(), only)
                sessionDao.updateRest(exercise.sessionId, startedAt = null, endsAt = null)
                sessionDao.updateSetTimer(exercise.sessionId, setId, timer.startedAt, timer.targetSeconds, timer.switchSeconds, only)
                notice = RestNotice(exercise.sessionId, sessionDao.getWorkoutName(exercise.sessionId).orEmpty(), exercise.exerciseName,
                    RestTimer(timer.startedAt, timer.targetReachedAt), TimerKind.SET)
            }
        }
        val started = notice ?: return false
        restTimerController.onRestCleared(started.sessionId)
        send(started)
        return true
    }

    override suspend fun stopSetTimer(sessionId: Long) {
        var notice: RestNotice? = null
        val recorded = coordinator.write {
            database.withTransaction {
                val session = sessionDao.getSessionEntity(sessionId) ?: return@withTransaction true
                val setId = session.setTimerSetId ?: return@withTransaction true
                val startedAt = session.setTimerStartedAt ?: return@withTransaction false
                val target = session.setTimerTargetSeconds ?: return@withTransaction false
                val exercise = sessionDao.getExerciseOfSet(setId) ?: return@withTransaction false
                val set = sessionDao.getSet(setId)?.takeIf { !it.isCompleted } ?: return@withTransaction false
                val only = session.setTimerSide
                val timer = com.loggym.domain.logic.SetTimer(setId, startedAt, target, if (exercise.isUnilateral && only == null) 2 else 1,
                    session.setTimerSwitchSeconds ?: com.loggym.domain.logic.SetTimer.SWITCH_SECONDS, only)
                val now = clock.instant()
                val durations = timer.sideDurations(now)
                if (durations.first() <= 0) return@withTransaction false
                if (!exercise.isUnilateral) {
                    saveValues(setId, set.values().copy(durationSeconds = durations.first(), sidesSplit = false,
                        weightKgRight = null, durationSecondsRight = null))
                    check(sessionDao.updateSetCompleted(setId, true, now) > 0)
                    notice = startRestAfter(exercise, setId, betweenSides = false)
                    return@withTransaction true
                }
                val first = only ?: SetSide.LEFT
                var completes = recordSide(exercise, set, first, set.values().side(first).copy(durationSeconds = durations.first()))
                val second = durations.getOrNull(1)?.takeIf { it > 0 }
                if (!completes && second != null) {
                    val half = requireNotNull(sessionDao.getSet(setId))
                    completes = recordSide(exercise, half, first.other, half.values().side(first.other).copy(durationSeconds = second))
                }
                // Parado durante a troca: o descanso entre lados já corria desde o fim do primeiro lado.
                val from = if (!completes && timer.phase(now) is com.loggym.domain.logic.SetTimer.Phase.Switching)
                    startedAt.plusSeconds(target.toLong()) else now
                notice = startRestAfter(exercise, setId, betweenSides = !completes, from = from)
                true
            }
        }
        if (recorded) send(notice) else cancelSetTimer(sessionId)
    }

    override suspend fun cancelSetTimer(sessionId: Long) {
        coordinator.write { sessionDao.updateSetTimer(sessionId, null, null, null) }
        restTimerController.onRestCleared(sessionId)
    }

    override suspend fun skipRest(sessionId: Long) {
        coordinator.write { sessionDao.updateRest(sessionId, startedAt = null, endsAt = null) }
        restTimerController.onRestCleared(sessionId)
    }

    override suspend fun finishSession(sessionId: Long, partial: Boolean, durationSeconds: Long?): FinishSessionResult {
        val result = coordinator.write {
            database.withTransaction {
                when {
                    sessionDao.countDraft(sessionId) == 0 -> FinishSessionResult.NotADraft
                    sessionDao.countCompletedSets(sessionId) == 0 -> FinishSessionResult.NoCompletedSets
                    else -> {
                        sessionDao.deleteUncompletedSets(sessionId)
                        sessionDao.deleteExercisesWithoutSets(sessionId)
                        val now = clock.instant()
                        val startedAt = sessionDao.getSessionEntity(sessionId)!!.startedAt
                        // Nunca depois do horário atual, mesmo que o relógio do aparelho tenha mudado.
                        val finishedAt = durationSeconds?.let { minOf(startedAt.plusSeconds(it.coerceAtLeast(0)), now) } ?: now
                        sessionDao.markCompleted(sessionId, finishedAt, partial)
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
    @Volatile private var lastDeleted: DeletedSession? = null

    private class DeletedSession(val session: com.loggym.data.local.relation.SessionWithExercises, val planned: List<SessionPlannedExerciseEntity>)

    override suspend fun deleteCompletedSession(sessionId: Long): Boolean = coordinator.write {
        database.withTransaction {
            val copy = sessionDao.getCompletedWithExercises(sessionId)?.let { DeletedSession(it, sessionDao.getPlannedExercises(sessionId)) }
            (sessionDao.deleteCompleted(sessionId) > 0).also { if (it) lastDeleted = copy }
        }
    }

    override suspend fun undoDeleteCompletedSession(): Boolean = coordinator.write {
        val deleted = lastDeleted ?: return@write false
        val copy = deleted.session
        database.withTransaction {
            if (sessionDao.getSessionEntity(copy.session.id) != null) return@withTransaction false
            // Um grupo personalizado excluído depois do treino não pode voltar como referência sem cadastro.
            val known = database.muscleGroupDao().getAll().mapTo(HashSet()) { it.key }
            val cited = copy.exercises.flatMap { it.exercise.muscleGroups.keys } + deleted.planned.flatMap { it.muscleGroups.keys }
            if (cited.any { it is CustomMuscleGroupId && it.key !in known })
                return@withTransaction false
            sessionDao.insertSession(copy.session)
            deleted.planned.forEach { sessionDao.insertPlannedExercise(it) }
            copy.exercises.forEach { item ->
                sessionDao.insertSessionExercise(item.exercise)
                sessionDao.insertSets(item.sets)
            }
            true
        }.also { lastDeleted = null }
    }

    override fun forgetDeletedSession() { lastDeleted = null }

    override suspend fun clearHistory(): Int {
        var removed = 0
        // Durável antes de apagar, como na restauração: se o app fechar no meio, a cópia do destino continua protegida.
        autoBackup.update(AutoBackupRules::restoreStarted)
        try {
            coordinator.write { withContext(NonCancellable) { removed = sessionDao.deleteAllCompleted(); lastDeleted = null } }
        } finally {
            // "Sem histórico" não leva treinos, então o arquivo do destino não perde nada.
            withContext(NonCancellable) {
                autoBackup.update { AutoBackupRules.restoreFinished(it, removed > 0 && it.config.mode == BackupMode.FULL) }
            }
        }
        return removed
    }

    override suspend fun addCompletedExercise(sessionId: Long, exerciseId: Long): Long? = addCompletedExercise(sessionId, ExerciseChoice.Existing(exerciseId))

    override suspend fun addCompletedExercise(sessionId: Long, choice: ExerciseChoice): Long? = coordinator.write {
        database.withTransaction {
            if (sessionDao.getSessionEntity(sessionId)?.status != SessionStatus.COMPLETED) return@withTransaction null
            val exercise = variations.resolve(choice) ?: return@withTransaction null
            val target = if (exercise.trackingType == TrackingType.TIME) ExerciseTarget.Timed(1, 30, Duration.ofSeconds(90))
                else InputRules.DEFAULT_TARGET.copy(targetSets = 1)
            val id = sessionDao.insertSessionExercise(SessionExerciseEntity(sessionId = sessionId, exerciseId = exercise.id,
                exerciseName = exercise.name, muscleGroups = exercise.muscleGroups, position = sessionDao.nextSessionExercisePosition(sessionId),
                targetSets = target.targetSets, repMin = target.repMin, repMax = target.repMax, targetDurationSeconds = target.durationSeconds,
                restSeconds = target.rest.seconds.toInt(), trackingType = exercise.trackingType, isUnilateral = exercise.isUnilateral,
                equipment = exercise.equipment, isAlternating = exercise.isAlternating, primaryGroup = exercise.primaryGroup,
                plannedId = sessionDao.getMissingPlannedId(sessionId, exercise.id, exercise.trackingType), loadMode = exercise.effectiveLoadMode))
            // Valores ausentes (não zero) até a pessoa preencher; nada é inventado a partir de outro treino.
            sessionDao.insertSet(SessionSetEntity(sessionExerciseId = id, position = 0, weightKg = null, reps = null, isCompleted = true))
        }
    }

    override suspend fun replaceCompletedExercise(sessionExerciseId: Long, exerciseId: Long): Boolean =
        replaceCompletedExercise(sessionExerciseId, ExerciseChoice.Existing(exerciseId))

    override suspend fun replaceCompletedExercise(sessionExerciseId: Long, choice: ExerciseChoice): Boolean = coordinator.write {
        database.withTransaction {
            val current = sessionDao.getSessionExercise(sessionExerciseId) ?: return@withTransaction false
            if (choice is ExerciseChoice.New && choice.draft.trackingType != current.trackingType) return@withTransaction false
            val exercise = variations.resolve(choice) ?: return@withTransaction false
            // Só uma variação que já existia pode ter outro tipo aqui; nesse caso nada foi criado.
            if (exercise.trackingType != current.trackingType) return@withTransaction false
            if (exercise.id == current.exerciseId) return@withTransaction true
            sessionDao.updateCompletedExerciseIdentity(sessionExerciseId, exercise.id, exercise.name, exercise.muscleGroups,
                exercise.primaryGroup, exercise.isUnilateral, exercise.isAlternating, exercise.equipment, exercise.effectiveLoadMode) > 0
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

/** UX-FB-24: anotações anteriores carregadas por vez. */
internal const val NOTES_PAGE_SIZE = 20
