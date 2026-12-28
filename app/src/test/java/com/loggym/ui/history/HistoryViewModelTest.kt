package com.loggym.ui.history

import androidx.lifecycle.SavedStateHandle
import com.loggym.ui.exercises.picker.choose
import com.loggym.MainDispatcherRule
import com.loggym.TestViewModelStore
import com.loggym.awaitFirst
import com.loggym.domain.logic.SetValues
import com.loggym.domain.model.*
import com.loggym.domain.repository.SessionRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.test.runTest
import org.junit.*
import org.junit.Assert.*
import java.io.IOException
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZoneOffset
import com.loggym.domain.backup.PersistenceCoordinator
import com.loggym.domain.logic.TrainingDayStatus
import com.loggym.domain.model.WeekStart

class HistoryViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    private val models = TestViewModelStore()
    private val repository = FakeRepository()
    private val preferences = com.loggym.FakeUserPreferences()
    private val content = com.loggym.ui.exercises.picker.libraryOf(Exercise(50, "Novo", MuscleParticipations.NONE, null, null, false))
    private val library = object : com.loggym.domain.repository.ExerciseRepository by
        (java.lang.reflect.Proxy.newProxyInstance(javaClass.classLoader, arrayOf(com.loggym.domain.repository.ExerciseRepository::class.java)) { _, _, _ ->
            error("Não utilizado") } as com.loggym.domain.repository.ExerciseRepository) {
        override fun observeAll() = flowOf(content.exercises)
        override fun observeBases() = flowOf(content.bases)
        override fun observeTraining() = flowOf(emptyMap<Long, com.loggym.domain.model.ExerciseTraining>())
    }
    private val zone = ZoneId.of("America/Sao_Paulo")
    /** 18/12/2026 12:00 em São Paulo. */
    private val clock = Clock.fixed(Instant.parse("2026-12-18T15:00:00Z"), ZoneOffset.UTC)
    @After fun close() { models.clearAndJoin() }

    private fun list() = models.retain(HistoryViewModel(repository, SavedStateHandle(), clock, zone, PersistenceCoordinator(), preferences, com.loggym.FakeMuscleGroups()))
    private fun detail() = models.retain(HistoryDetailViewModel(SavedStateHandle(mapOf("sessionId" to 7L)), repository, library, PersistenceCoordinator(), preferences, clock, zone))
    private fun summary(id: Long, start: String, partial: Boolean = false) =
        SessionSummary(id, "Plano", "Divisão $id", Instant.parse(start), Instant.parse(start).plusSeconds(3_000), isPartial = partial)

    @Test fun emptyHistoryAndRetryAfterLoadFailure() = runTest {
        repository.fail = true
        val vm = list()
        assertTrue(vm.uiState.awaitFirst { it.failed }.sessions.isEmpty())
        repository.fail = false
        vm.retry()
        val state = vm.uiState.awaitFirst { !it.isLoading && !it.failed }
        assertTrue(state.sessions.isEmpty())
        repository.history.value = listOf(SessionSummary(1, "Plano", "A", Instant.EPOCH, Instant.EPOCH.plusSeconds(60)))
        assertEquals(1, vm.uiState.awaitFirst { it.sessions.isNotEmpty() }.sessions.single().id)
    }

    @Test fun monthViewUsesLocalDaysAndNavigatesOnlyBetweenFirstMonthAndToday() = runTest {
        // 01/12 01:30Z ainda é 30/11 em São Paulo: o dia local decide o mês.
        repository.history.value = listOf(summary(3, "2026-12-10T12:00:00Z"), summary(2, "2026-12-01T01:30:00Z"), summary(1, "2026-10-05T12:00:00Z"))
        val vm = list()
        var state = vm.uiState.awaitFirst { !it.isLoading }
        assertEquals(YearMonth.of(2026, 12), state.month)
        assertEquals(listOf(3L), state.visible.map { it.id })
        assertEquals(YearMonth.of(2026, 10)..YearMonth.of(2026, 12), state.monthRange)
        assertEquals(TrainingDayStatus.COMPLETE, state.days[LocalDate.of(2026, 11, 30)])
        vm.showMonth(vm.uiState.value.month.minusMonths(1))
        state = vm.uiState.awaitFirst { it.month == YearMonth.of(2026, 11) }
        assertEquals(listOf(2L), state.visible.map { it.id })
        vm.showMonth(YearMonth.of(2020, 1))
        state = vm.uiState.awaitFirst { it.month == YearMonth.of(2026, 10) }
        vm.goToToday()
        assertEquals(YearMonth.of(2026, 12), vm.uiState.awaitFirst { it.month == YearMonth.of(2026, 12) }.month)
    }

    /** UX-FB-09: o filtro substitui o mês, sobrevive à recriação e ao limpar devolve o calendário. */
    @Test fun filterSurvivesRecreationAndClearingRestoresTheMonth() = runTest {
        repository.history.value = listOf(summary(2, "2026-12-17T12:00:00Z"), summary(1, "2026-12-16T12:00:00Z"))
        repository.exercises.value = listOf(
            com.loggym.domain.logic.HistoryExerciseTotals(2, 7, "Nome novo", MuscleParticipations.of(MuscleGroup.CALVES), 3, 10.0),
            com.loggym.domain.logic.HistoryExerciseTotals(1, 7, "Nome antigo", MuscleParticipations.of(MuscleGroup.CALVES), 4, null))
        val saved = SavedStateHandle()
        fun model() = models.retain(HistoryViewModel(repository, saved, clock, zone, PersistenceCoordinator(), preferences, com.loggym.FakeMuscleGroups()))
        val vm = model()
        assertNull(vm.uiState.awaitFirst { !it.isLoading }.filtered)
        val filter = com.loggym.domain.logic.HistoryFilter(com.loggym.domain.logic.HistoryPeriod.CUSTOM, LocalDate.of(2026, 12, 16),
            LocalDate.of(2026, 12, 17), MuscleGroup.CALVES, 7, null, includePartials = true)
        vm.setFilter(filter)
        val restored = model().uiState.awaitFirst { it.filtered != null }
        assertEquals(filter, restored.filter)
        assertEquals(7, restored.filtered!!.setCount)
        assertEquals(listOf(7L to "Nome novo"), restored.exerciseOptions)
        vm.clearFilter()
        assertEquals(2, vm.uiState.awaitFirst { it.filtered == null }.visible.size)
    }

    /** UX-FB-36: só as divisões do mês visível, uma vez cada. */
    @Test fun legendFollowsTheVisibleMonth() = runTest {
        repository.history.value = listOf(summary(4, "2026-12-10T20:00:00Z").copy(workoutName = "Push", workoutColor = 0x112233),
            summary(3, "2026-12-08T20:00:00Z").copy(workoutName = "push ", workoutColor = 0x112233),
            summary(2, "2026-12-07T20:00:00Z").copy(workoutName = "Legs", workoutColor = 0x445566),
            summary(1, "2026-11-08T12:00:00Z").copy(workoutName = "Pull", workoutColor = 0x778899))
        val vm = list()
        assertEquals(setOf(0x112233, 0x445566), vm.uiState.awaitFirst { !it.isLoading }.legend.map { it.first }.toSet())
        assertEquals(2, vm.uiState.value.legend.size)
        vm.showMonth(vm.uiState.value.month.minusMonths(1))
        assertEquals(listOf(0x778899 to "Pull"), vm.uiState.awaitFirst { it.month == YearMonth.of(2026, 11) }.legend)
    }

    /** UX-FB-35: filtro escolhido nas Estatísticas, no lugar do dia que estava selecionado. */
    /** Rota aberta por um músculo das Estatísticas: já começa filtrada, e limpar vale também depois de recriar. */
    @Test fun openedFromAMuscleStartsWithItsGroupAndPeriod() = runTest {
        repository.history.value = listOf(summary(2, "2026-12-10T20:00:00Z", partial = true), summary(1, "2026-12-08T12:00:00Z"))
        repository.exercises.value = listOf(com.loggym.domain.logic.HistoryExerciseTotals(2, 7, "E", MuscleParticipations.of(MuscleGroup.CALVES), 3, null))
        val saved = SavedStateHandle(mapOf("groupKey" to "calves", "from" to "2026-12-04", "to" to "2026-12-10"))
        fun model() = models.retain(HistoryViewModel(repository, saved, clock, zone, PersistenceCoordinator(), preferences, com.loggym.FakeMuscleGroups()))
        val vm = model()
        val filter = com.loggym.domain.logic.HistoryFilter(com.loggym.domain.logic.HistoryPeriod.CUSTOM, LocalDate.of(2026, 12, 4),
            LocalDate.of(2026, 12, 10), MuscleGroup.CALVES, includePartials = true)
        val state = vm.uiState.awaitFirst { it.filtered != null }
        assertEquals(filter, state.filter); assertNull(state.selectedDate)
        assertEquals(listOf(2L), state.filtered!!.rows.map { it.session.id })
        vm.clearFilter()
        assertNull(model().uiState.awaitFirst { !it.isLoading }.filtered)
    }

    @Test fun detailShowsAdherenceOnlyWithThePlannedCopy() = runTest {
        val set = com.loggym.domain.model.SessionSet(1, 0, 10.0, 10, true)
        repository.session.value = Session(7, SessionStatus.COMPLETED, "P", "A", Instant.EPOCH, Instant.EPOCH.plusSeconds(60), null, listOf(
            com.loggym.domain.model.SessionExercise(3, 3, "Supino", MuscleParticipations.NONE, 0, InputRules.DEFAULT_TARGET, listOf(set), plannedId = 9)))
        assertNull(detail().uiState.awaitFirst { it.session != null }.adherence)
        repository.planned = listOf(com.loggym.domain.model.PlannedExercise(9, 3, "Supino", MuscleParticipations.NONE, 0,
            com.loggym.domain.model.TrackingType.WEIGHT_REPS, 3, 8, 12, null))
        val adherence = detail().uiState.awaitFirst { it.session != null }.adherence!!
        assertEquals(listOf(3, 1, 1), listOf(adherence.planned, adherence.done, adherence.missing.size))
    }

    @Test fun openingADayFromTheMapClearsFiltersAndUndoRestoresOnlyUntilTheNoticeIsGone() = runTest {
        repository.history.value = listOf(summary(2, "2026-12-10T20:00:00Z"), summary(1, "2026-11-08T12:00:00Z"))
        val vm = list()
        vm.uiState.awaitFirst { !it.isLoading }
        vm.setFilter(com.loggym.domain.logic.HistoryFilter(workoutName = "X"))
        vm.uiState.awaitFirst { it.filtered != null }
        vm.openDate(LocalDate.of(2026, 11, 8))
        val opened = vm.uiState.awaitFirst { it.selectedDate != null && it.filtered == null }
        assertEquals(listOf(1L), opened.visible.map { it.id })

        vm.requestDelete(opened.visible.single()); vm.confirmDelete()
        assertEquals(com.loggym.R.string.history_deleted, vm.message.value)
        vm.undoDelete()
        assertEquals(com.loggym.R.string.history_restored, vm.message.value)
        vm.messageShown()
        vm.undoDelete()
        assertEquals(com.loggym.R.string.history_restore_failed, vm.message.value)
    }

    @Test fun pickingAnExerciseReplacesOrAddsAndOpensTheEmptySet() = runTest {
        fun exercise(id: Long) = com.loggym.domain.model.SessionExercise(id, id, "E$id", MuscleParticipations.NONE, 0, InputRules.DEFAULT_TARGET, emptyList())
        repository.session.value = Session(7, SessionStatus.COMPLETED, "P", "A", Instant.EPOCH, Instant.EPOCH.plusSeconds(60), null, listOf(exercise(3), exercise(4)))
        val vm = detail()
        vm.uiState.awaitFirst { it.session != null }
        vm.library.awaitFirst { it.bases.isNotEmpty() }
        fun pick() { vm.picker.choose(content.exercises.single(), content); vm.confirmPick() }
        vm.openPicker(); assertNull(vm.picker.state.value)
        vm.startEditing()
        vm.openPicker(replacingId = 3); pick()
        assertEquals(listOf(3L to 50L), repository.replaced)
        assertNull(vm.editDialog.value); assertNull(vm.picker.state.value)
        vm.openPicker(); pick()
        assertEquals(HistoryEditDialog.EditSet(77), vm.editDialog.value)
        vm.dismissEditDialog()
        vm.move(3, -1); assertNull(repository.order)
        vm.move(3, 1); assertEquals(listOf(4L, 3L), repository.order)
    }

    @Test fun selectingTrainedDayFiltersAndSelectingAgainClears() = runTest {
        repository.history.value = listOf(summary(2, "2026-12-10T20:00:00Z"), summary(1, "2026-12-08T12:00:00Z", partial = true))
        val vm = list()
        vm.uiState.awaitFirst { !it.isLoading }
        vm.selectDate(LocalDate.of(2026, 12, 9))
        assertNull(vm.uiState.value.selectedDate)
        vm.selectDate(LocalDate.of(2026, 12, 8))
        val filtered = vm.uiState.awaitFirst { it.selectedDate != null }
        assertEquals(listOf(1L), filtered.visible.map { it.id })
        assertEquals(TrainingDayStatus.PARTIAL, filtered.days[LocalDate.of(2026, 12, 8)])
        vm.selectDate(LocalDate.of(2026, 12, 8))
        assertEquals(2, vm.uiState.awaitFirst { it.selectedDate == null }.visible.size)
    }

    @Test fun deleteRequiresConfirmationAndRemovesSelectedDay() = runTest {
        repository.history.value = listOf(summary(2, "2026-12-10T20:00:00Z"), summary(1, "2026-12-08T12:00:00Z"))
        val vm = list()
        vm.uiState.awaitFirst { !it.isLoading }
        vm.selectDate(LocalDate.of(2026, 12, 8))
        vm.uiState.awaitFirst { it.selectedDate != null }
        val target = repository.history.value.last()
        vm.requestDelete(target)
        assertEquals(HistorySessionDialog.ConfirmDelete(target), vm.dialog.value)
        assertEquals(2, repository.history.value.size)
        vm.confirmDelete()
        val state = vm.uiState.awaitFirst { it.sessions.size == 1 }
        assertNull(state.selectedDate)
        assertNull(vm.dialog.value)
        assertEquals(com.loggym.R.string.history_deleted, vm.message.value)
    }

    @Test fun clearingTheDayAndAdvancingTheMonthRestoreTheFullList() = runTest {
        repository.history.value = listOf(summary(2, "2026-12-10T20:00:00Z"), summary(1, "2026-11-08T12:00:00Z"))
        val vm = list()
        vm.uiState.awaitFirst { !it.isLoading }
        vm.selectDate(LocalDate.of(2026, 11, 8))
        assertEquals(listOf(1L), vm.uiState.awaitFirst { it.selectedDate != null }.visible.map { it.id })
        vm.clearDate()
        assertEquals(YearMonth.of(2026, 11), vm.uiState.awaitFirst { it.selectedDate == null }.month)
        vm.showMonth(vm.uiState.value.month.plusMonths(1))
        assertEquals(listOf(2L), vm.uiState.awaitFirst { it.month == YearMonth.of(2026, 12) }.visible.map { it.id })
        vm.showMonth(vm.uiState.value.month.plusMonths(1)) // não passa do mês atual
        assertEquals(YearMonth.of(2026, 12), vm.uiState.value.month)
    }

    @Test fun togglePartialFromList() = runTest {
        repository.history.value = listOf(summary(1, "2026-12-08T12:00:00Z"))
        val vm = list()
        val session = vm.uiState.awaitFirst { !it.isLoading }.visible.single()
        vm.togglePartial(session)
        assertTrue(vm.uiState.awaitFirst { it.visible.singleOrNull()?.isPartial == true }.days.values.single() == TrainingDayStatus.PARTIAL)
        assertEquals(com.loggym.R.string.history_marked_partial, vm.message.value)
    }

    @Test fun detailHidesMissingAndDraftSessionsAndExposesCompletedSnapshot() = runTest {
        val vm = detail()
        assertNull(vm.uiState.awaitFirst { !it.isLoading }.session)
        val draft = Session(7, SessionStatus.DRAFT, "Plano antigo", "A antiga", Instant.EPOCH, null, null, emptyList())
        repository.session.value = draft
        assertNull(vm.uiState.awaitFirst { !it.isLoading }.session)
        val completed = draft.copy(status = SessionStatus.COMPLETED, finishedAt = Instant.EPOCH.plusSeconds(90))
        repository.session.value = completed
        assertEquals(completed, vm.uiState.awaitFirst { it.session != null }.session)
        repository.session.value = null
        assertNull(vm.uiState.awaitFirst { !it.isLoading && it.session == null }.session)
    }

    @Test fun detailTogglesPartialAndDeletesAfterConfirmation() = runTest {
        repository.session.value = Session(7, SessionStatus.COMPLETED, "P", "A", Instant.EPOCH, Instant.EPOCH.plusSeconds(60), null, emptyList())
        val vm = detail()
        vm.uiState.awaitFirst { it.session != null }
        vm.togglePartial()
        assertTrue(vm.uiState.awaitFirst { it.session?.isPartial == true }.session!!.isPartial)
        vm.requestDelete()
        assertTrue(vm.confirmDelete.value)
        vm.dismissDelete()
        assertFalse(vm.confirmDelete.value)
        vm.requestDelete(); vm.confirmDelete()
        assertTrue(vm.uiState.awaitFirst { it.deleted }.deleted)
    }

    @Test fun detailEditsTimesAndSetValuesOnlyInEditMode() = runTest {
        val exercise = com.loggym.domain.model.SessionExercise(3, 3, "Supino", MuscleParticipations.NONE, 0,
            com.loggym.domain.model.ExerciseTarget.Repetitions(1, 8, 12, java.time.Duration.ofSeconds(60)),
            listOf(com.loggym.domain.model.SessionSet(11, 0, 60.0, 10, true)))
        repository.session.value = Session(7, SessionStatus.COMPLETED, "P", "A", Instant.EPOCH, Instant.EPOCH.plusSeconds(60), null, listOf(exercise))
        val vm = detail()
        vm.uiState.awaitFirst { it.session != null }
        vm.openTimes(); assertNull(vm.editDialog.value) // fora do modo de edição nada abre
        vm.startEditing(); assertTrue(vm.editing.value)
        vm.openTimes(); assertEquals(HistoryEditDialog.Times, vm.editDialog.value)
        vm.saveTimes(Instant.EPOCH.plusSeconds(100), Instant.EPOCH)
        assertEquals(com.loggym.R.string.history_edit_times_invalid, vm.message.value)
        assertNull(repository.lastTimes)
        val start = Instant.parse("2026-12-10T21:00:00Z"); val end = Instant.parse("2026-12-10T22:10:00Z")
        vm.saveTimes(start, end)
        assertEquals(start to end, vm.uiState.awaitFirst { it.session?.startedAt == start }.session!!.let { it.startedAt to it.finishedAt })
        assertNull(vm.editDialog.value)

        vm.openSet(11)
        vm.saveSet(11, "abc", "10", "")
        assertEquals(HistoryEditDialog.EditSet(11, com.loggym.R.string.invalid_weight), vm.editDialog.value)
        assertNull(repository.lastSetValues)
        vm.saveSet(11, "62,5", "8", "")
        assertEquals(11L to com.loggym.domain.logic.SetValues(62.5, 8), repository.lastSetValues)
        assertNull(vm.editDialog.value)

        repository.removable = false
        vm.openSet(11); vm.removeSet(11)
        assertEquals(com.loggym.R.string.history_edit_last_set, vm.message.value)
        vm.stopEditing(); assertFalse(vm.editing.value); assertNull(vm.editDialog.value)
    }

    @Test fun detailSavesNoteAndAddsSetsOnlyInEditMode() = runTest {
        repository.session.value = Session(7, SessionStatus.COMPLETED, "P", "A", Instant.EPOCH, Instant.EPOCH.plusSeconds(60), null, emptyList())
        val vm = detail()
        vm.uiState.awaitFirst { it.session != null }
        // UX-FB-24: o caderninho abre fora da edição, só para ler; salvar ali não grava.
        vm.openNote(3); assertEquals(HistoryEditDialog.Note(3), vm.editDialog.value)
        vm.saveNote(3, "Não grava"); assertTrue(repository.notes.isEmpty())
        vm.dismissEditDialog(); assertNull(vm.editDialog.value)
        vm.addSet(3); assertTrue(repository.addedSets.isEmpty())

        vm.startEditing()
        vm.addSet(3); vm.busy.awaitFirst { !it }
        assertEquals(listOf(3L), repository.addedSets)
        vm.openNote(3); assertEquals(HistoryEditDialog.Note(3), vm.editDialog.value)
        vm.saveNote(3, "  Falhei na última  "); vm.editDialog.awaitFirst { it == null }
        vm.openNote(3); vm.saveNote(3, "   "); vm.editDialog.awaitFirst { it == null }
        assertEquals(listOf(3L to "Falhei na última", 3L to null), repository.notes)

        // Falha ao gravar mantém o diálogo aberto para nova tentativa.
        repository.fail = true
        vm.openNote(3); vm.saveNote(3, "x"); vm.operationFailed.awaitFirst { it }
        assertEquals(HistoryEditDialog.Note(3), vm.editDialog.value)
    }

    @Test fun resolveTimesMovesEarlierEndToNextDay() {
        val zone = java.time.ZoneId.of("America/Sao_Paulo")
        val date = java.time.LocalDate.of(2026, 12, 10)
        val (s, e) = resolveTimes(date, java.time.LocalTime.of(23, 30), java.time.LocalTime.of(0, 40), zone)
        assertEquals(Instant.parse("2026-12-11T02:30:00Z"), s)
        assertEquals(Instant.parse("2026-12-11T03:40:00Z"), e)
        val (s2, e2) = resolveTimes(date, java.time.LocalTime.of(18, 0), java.time.LocalTime.of(19, 5), zone)
        assertEquals(65L * 60, java.time.Duration.between(s2, e2).seconds)
    }

    @Test fun detailCanRetryWithoutExposingAnErrorAsMissingData() = runTest {
        repository.fail = true
        val vm = detail()
        assertTrue(vm.uiState.awaitFirst { it.failed }.failed)
        repository.fail = false
        vm.retry()
        assertFalse(vm.uiState.awaitFirst { !it.isLoading && !it.failed }.failed)
    }

    private class FakeRepository : SessionRepository {
        override suspend fun getExerciseHistoryPage(exerciseId: Long, trackingType: com.loggym.domain.model.TrackingType,
            cursor: com.loggym.domain.model.ExerciseHistoryCursor?) = com.loggym.domain.model.ExerciseHistoryPage(emptyList(), null)
        override suspend fun getExerciseNotesPage(exerciseId: Long, cursor: com.loggym.domain.model.ExerciseNotesCursor?) =
            com.loggym.domain.model.ExerciseNotesPage(emptyList(), null)
        override suspend fun getExerciseHistoryStats(exerciseId: Long, trackingType: com.loggym.domain.model.TrackingType) =
            ExerciseHistoryStats(0, null)
        var fail = false
        var planned = emptyList<com.loggym.domain.model.PlannedExercise>()
        override suspend fun getPlannedExercises(sessionId: Long) = planned
        val history = MutableStateFlow<List<SessionSummary>>(emptyList())
        val session = MutableStateFlow<Session?>(null)
        val exercises = MutableStateFlow<List<com.loggym.domain.logic.HistoryExerciseTotals>>(emptyList())
        override fun observeHistoryExercises() = exercises
        override fun observeHistory() = flow { if (fail) throw IOException(); emitAll(history) }
        override fun observeSession(sessionId: Long) = flow { if (fail) throw IOException(); emitAll(session) }
        override fun observeDraft(): Flow<Session?> = session
        override suspend fun startSession(workoutId: Long): StartSessionResult = error("Não utilizado")
        override suspend fun updateSetValues(setId: Long, values: SetValues) = Unit
        override suspend fun saveSetAndSetCompleted(setId: Long, values: SetValues, completed: Boolean) = Unit
        override suspend fun addSet(sessionExerciseId: Long) = Unit
        override suspend fun clearExerciseSets(sessionExerciseId: Long) = false
        val notes = mutableListOf<Pair<Long, String?>>()
        val addedSets = mutableListOf<Long>()
        override suspend fun setExerciseNote(sessionExerciseId: Long, note: String?): Boolean { notes += sessionExerciseId to note; return !fail }
        override suspend fun reorderExercises(sessionId: Long, orderedSessionExerciseIds: List<Long>) = false
        override suspend fun addExerciseToSession(sessionId: Long, exerciseId: Long, target: ExerciseTarget): Long? = null
        override suspend fun updateExerciseTargetInDraft(sessionId: Long, exerciseId: Long, target: ExerciseTarget) = false
        override suspend fun removeExerciseFromDraft(sessionId: Long, exerciseId: Long) = false
        override suspend fun removeSessionExercise(sessionId: Long, sessionExerciseId: Long) = false
        override suspend fun reorderDraftExercisesByExerciseIds(sessionId: Long, orderedExerciseIds: List<Long>) = false
        override suspend fun renameDraftWorkout(sessionId: Long, workoutName: String) = false
        override suspend fun removeSet(setId: Long) = false
        override suspend fun skipRest(sessionId: Long) = Unit
        override suspend fun finishSession(sessionId: Long, partial: Boolean, durationSeconds: Long?): FinishSessionResult = error("Não utilizado")
        val replaced = mutableListOf<Pair<Long, Long>>()
        var order: List<Long>? = null
        private var canUndo = false
        override suspend fun undoDeleteCompletedSession() = canUndo.also { canUndo = false }
        override fun forgetDeletedSession() { canUndo = false }
        override suspend fun replaceCompletedExercise(sessionExerciseId: Long, exerciseId: Long) = replaced.add(sessionExerciseId to exerciseId)
        override suspend fun addCompletedExercise(sessionId: Long, exerciseId: Long): Long? = 77
        override suspend fun reorderCompletedExercises(sessionId: Long, orderedSessionExerciseIds: List<Long>): Boolean { order = orderedSessionExerciseIds; return true }
        override suspend fun deleteCompletedSession(sessionId: Long): Boolean {
            canUndo = true
            val before = history.value.size
            history.value = history.value.filterNot { it.id == sessionId }
            if (session.value?.id == sessionId) session.value = null
            return history.value.size < before || before == 0
        }
        var lastTimes: Pair<java.time.Instant, java.time.Instant>? = null
        var lastSetValues: Pair<Long, com.loggym.domain.logic.SetValues>? = null
        var removable = true
        override suspend fun updateCompletedSessionTimes(sessionId: Long, startedAt: java.time.Instant, finishedAt: java.time.Instant): Boolean {
            require(!finishedAt.isBefore(startedAt)); lastTimes = startedAt to finishedAt
            session.value = session.value?.copy(startedAt = startedAt, finishedAt = finishedAt); return true
        }
        override suspend fun updateCompletedSet(setId: Long, values: com.loggym.domain.logic.SetValues): Boolean { lastSetValues = setId to values; return true }
        override suspend fun addCompletedSet(sessionExerciseId: Long): Long? { addedSets += sessionExerciseId; return 99L }
        override suspend fun removeCompletedSet(setId: Long): Boolean = removable
        override suspend fun setSessionPartial(sessionId: Long, partial: Boolean): Boolean {
            history.value = history.value.map { if (it.id == sessionId) it.copy(isPartial = partial) else it }
            session.value = session.value?.takeIf { it.id == sessionId }?.copy(isPartial = partial) ?: session.value
            return true
        }
        override suspend fun discardSession(sessionId: Long) = false
    }

    /** UX-FB-31: trocar o dia refaz o filtro aberto sem recarregar a tela. */
    @Test fun weekStartReachesTheCalendarAndTheOpenFilter() = runTest {
        // Domingo, 13/12; hoje é sexta, 18/12.
        repository.history.value = listOf(summary(1, "2026-12-13T15:00:00Z"))
        val vm = list()
        assertEquals(WeekStart.MONDAY, vm.uiState.awaitFirst { !it.isLoading }.weekStart)
        vm.setFilter(com.loggym.domain.logic.HistoryFilter(period = com.loggym.domain.logic.HistoryPeriod.WEEK))
        assertTrue(vm.uiState.awaitFirst { it.filtered != null }.filtered!!.rows.isEmpty())
        preferences.setWeekStart(WeekStart.SUNDAY)
        val state = vm.uiState.awaitFirst { it.weekStart == WeekStart.SUNDAY }
        assertEquals(listOf(1L), state.filtered!!.rows.map { it.session.id })
    }
}
