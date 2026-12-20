package com.loggym.ui.session

import com.loggym.assertRejects
import com.loggym.domain.backup.PreparationException
import com.loggym.domain.backup.PreparationFailure
import com.loggym.TestViewModelStore
import com.loggym.domain.logic.RestTimer
import com.loggym.domain.logic.SetValues
import com.loggym.domain.logic.SideValues
import com.loggym.domain.model.*
import com.loggym.domain.repository.SessionRepository
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.test.*
import org.junit.*
import org.junit.Assert.*
import java.time.*

@OptIn(ExperimentalCoroutinesApi::class)
class SessionViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val repository = FakeRepository()
    private val clock = MutableClock()
    private val store = TestViewModelStore()
    private lateinit var vm: SessionViewModel
    private val persistence = com.loggym.domain.backup.PersistenceCoordinator()
    private val preferences = com.loggym.FakeUserPreferences()
    private val draftTimerStore = com.loggym.FakeDraftTimerStore()
    private var failPreferenceRead = false
    private val preferenceSource = object : com.loggym.domain.repository.UserPreferencesRepository by preferences {
        override val settings: Flow<UserSettings> get() = flow {
            if (failPreferenceRead) throw java.io.IOException()
            emitAll(preferences.settings)
        }
    }

    @Before fun setup() {
        Dispatchers.setMain(dispatcher)
        recreateModel()
    }
    private fun recreateModel() {
        store.clear()
        vm = store.retain(SessionViewModel(repository, clock, persistence, preferenceSource, draftTimerStore))
    }
    @After fun close() { store.clear(); Dispatchers.resetMain() }

    @Test fun defaultOffAndPrefillOrIdenticalCallbackNeverMakesASetEligible() = runTest(dispatcher) {
        repository.changeSet(10) { it.copy(weightKg = 0.0, reps = 8) }; recreateModel(); runCurrent()
        assertFalse(vm.uiState.value.autoCompleteEnabled)
        vm.edit(10) { it.copy(weight = "25") }; vm.finishEditing(10); runCurrent()
        assertEquals(0, repository.completionCalls)
        preferences.setAutoCompleteEnabled(true); runCurrent()
        vm.finishEditing(10); runCurrent(); assertEquals(0, repository.completionCalls)
        val revision = vm.uiState.value.entries[10L]!!.revision
        vm.edit(10) { it.copy(weight = it.weight) }; vm.finishEditing(10); runCurrent()
        assertEquals(revision, vm.uiState.value.entries[10L]!!.revision)
        assertEquals(0, repository.completionCalls)
    }
    @Test fun oneEditedFieldAfterDebounceCompletesOnceAndManualUncheckRequiresNewEdit() = runTest(dispatcher) {
        repository.changeSet(10) { it.copy(weightKg = 0.0, reps = 0) }; recreateModel(); runCurrent()
        preferences.setAutoCompleteEnabled(true); runCurrent()
        vm.edit(10) { it.copy(weight = "22,5") }; advanceTimeBy(500); runCurrent()
        assertFalse(vm.uiState.value.dirty)
        vm.finishEditing(10); vm.finishEditing(10); runCurrent(); vm.finishEditing(10); runCurrent()
        assertEquals(1, repository.completionCalls)
        assertEquals(SetValues(22.5, 0), repository.checkedValues)
        vm.toggle(10); runCurrent()
        vm.finishEditing(10); runCurrent()
        assertEquals(2, repository.completionCalls)
        assertFalse(repository.draft.value!!.exercises[0].sets[0].isCompleted)
        vm.edit(10) { it.copy(weight = "25") }; vm.finishEditing(10); runCurrent()
        assertEquals(3, repository.completionCalls)
    }
    @Test fun replacingFlushesTypedValuesKeepsTargetAndAsksForOneWhenTypeChanges() = runTest(dispatcher) {
        runCurrent()
        val first = vm.uiState.value.session!!.exercises[0]
        fun exercise(id: Long, type: TrackingType) = Exercise(id, "Novo $id", emptySet(), null, null, true, type)
        vm.edit(10) { it.copy(weight = "31") }
        vm.openReplaceExercise(first.id)
        assertEquals(SessionAddExerciseDialog.PickExercise(replacingId = first.id), vm.addExerciseDialog.value)
        vm.pickExerciseToAdd(exercise(77, first.trackingType)); runCurrent()
        assertEquals(listOf(listOf(first.id, 77L, first.target)), repository.replaced)
        assertEquals(31.0, repository.updates[10L]!!.weightKg!!, 0.0)
        assertNull(vm.addExerciseDialog.value)
        assertTrue(repository.addedExercises.isEmpty())

        val otherType = TrackingType.entries.first { it != first.trackingType }
        vm.openReplaceExercise(first.id)
        vm.pickExerciseToAdd(exercise(78, otherType)); runCurrent()
        assertEquals(first.id, (vm.addExerciseDialog.value as SessionAddExerciseDialog.Target).replacingId)
        assertEquals(1, repository.replaced.size)
        vm.updateAddExerciseForm { it.copy(sets = "2", durationSeconds = "30", repMax = "10") }
        vm.saveAddedExercise(); runCurrent()
        assertEquals(78L, repository.replaced[1][1])
        // Depois da troca, "adicionar" volta a adicionar.
        vm.openAddExercise()
        assertNull((vm.addExerciseDialog.value as SessionAddExerciseDialog.PickExercise).replacingId)
    }
    @Test fun editingOnlyTheRightSideOrTheSplitIsSaved() = runTest(dispatcher) {
        repository.changeSet(10) { it.copy(weightKg = 20.0, reps = 10) }; recreateModel(); runCurrent()
        vm.edit(10) { it.copy(sidesSplit = true, weightRight = "20", repsRight = "10") }
        assertTrue(vm.uiState.value.dirty)
        vm.edit(10) { it.copy(repsRight = "8") }
        advanceTimeBy(501); runCurrent()
        assertEquals(SetValues(20.0, 10, sidesSplit = true, weightKgRight = 20.0, repsRight = 8), repository.updates[10L])
        val revision = vm.uiState.value.entries[10L]!!.revision
        vm.edit(10) { it.copy(repsRight = "1234567") }
        assertEquals(revision, vm.uiState.value.entries[10L]!!.revision)
    }
    /** Treino com um exercício unilateral de duas séries (10 e 12). */
    private fun TestScope.unilateral(vararg sets: SessionSet = arrayOf(SessionSet(10, 0, 15.0, 10, false), SessionSet(12, 1, null, null, false))) {
        repository.draft.value = repository.draft.value!!.let { session ->
            session.copy(exercises = session.exercises.map { if (it.id == 1L) it.copy(isUnilateral = true, sets = sets.toList()) else it })
        }
        recreateModel(); runCurrent()
    }
    @Test fun confirmingASideSendsOnlyThatSideAndKeepsWhatIsTypedInTheOther() = runTest(dispatcher) {
        unilateral()
        vm.editSide(10, SetSide.RIGHT, SideEntry("12", "8"))
        vm.confirmSide(10, SetSide.LEFT); runCurrent()
        assertEquals(listOf(SideCall(10, SetSide.LEFT, SideValues(15.0, 10), false)), repository.sides)
        assertEquals(SideEntry("12", "8"), vm.uiState.value.entries[10L]!!.side(SetSide.RIGHT))
        assertFalse(vm.uiState.value.dirty)
        // Lado confirmado não aceita digitação nem nova confirmação.
        vm.editSide(10, SetSide.LEFT, SideEntry("99", "99")); vm.confirmSide(10, SetSide.LEFT); runCurrent()
        assertEquals(1, repository.sides.size)
        vm.confirmSide(10, SetSide.RIGHT, SideEntry("12", "9"), propagateWeight = true); runCurrent()
        assertEquals(SideCall(10, SetSide.RIGHT, SideValues(12.0, 9), true), repository.sides.last())
        vm.unconfirmSide(10, SetSide.LEFT); runCurrent()
        assertEquals(SetSide.RIGHT, repository.draft.value!!.exercises[0].sets[0].confirmedSide)
    }
    @Test fun failedOrInvalidSideConfirmationKeepsTheTypedText() = runTest(dispatcher) {
        unilateral()
        vm.confirmSide(10, SetSide.LEFT, SideEntry("abc", "10")); runCurrent()
        assertTrue(repository.sides.isEmpty())
        assertNotNull(vm.uiState.value.entries[10L]!!.error)
        repository.failWrites = true
        vm.confirmSide(10, SetSide.LEFT, SideEntry("17,5", "9")); runCurrent()
        assertEquals(SideEntry("17,5", "9"), vm.uiState.value.entries[10L]!!.side(SetSide.LEFT))
        assertNull(repository.draft.value!!.exercises[0].sets[0].confirmedSide)
        assertNotNull(vm.uiState.value.error)
        assertFalse(vm.uiState.value.busy)
    }
    @Test fun automaticCompletionConfirmsOnlyTheEditedSide() = runTest(dispatcher) {
        unilateral(); preferences.setAutoCompleteEnabled(true); runCurrent()
        vm.editSide(10, SetSide.LEFT, SideEntry("16", "10"))
        vm.finishEditing(10, SetSide.RIGHT); runCurrent()
        assertTrue(repository.sides.isEmpty())
        vm.finishEditing(10, SetSide.LEFT); vm.finishEditing(10, SetSide.LEFT); runCurrent()
        assertEquals(listOf(SideCall(10, SetSide.LEFT, SideValues(16.0, 10), false)), repository.sides)
        assertEquals(0, repository.completionCalls)
        assertTrue(vm.uiState.value.autoCompleting.isEmpty())
    }
    @Test fun typedWeightSuggestsTheOtherSideAndPropagatesOnlyToPendingOnes() = runTest(dispatcher) {
        unilateral(SessionSet(10, 0, null, null, false), SessionSet(12, 1, 7.0, 5, false, confirmedSide = SetSide.LEFT), SessionSet(13, 2, 9.0, 6, false))
        vm.editSide(10, SetSide.LEFT, SideEntry("15", "10"), propagateWeight = true)
        val entries = vm.uiState.value.entries
        assertEquals(SideEntry("15", ""), entries[10L]!!.side(SetSide.RIGHT))
        assertEquals(SideEntry("7", "5"), entries[12L]!!.side(SetSide.LEFT))
        assertEquals(SideEntry("15", "6") to SideEntry("9", "6"), entries[13L]!!.let { it.side(SetSide.LEFT) to it.side(SetSide.RIGHT) })
    }
    @Test fun rejectedReorderWarnsInsteadOfPretendingSuccess() = runTest(dispatcher) {
        runCurrent()
        vm.reorderExercises(listOf(2L, 1L)); runCurrent()
        assertNull(vm.uiState.value.error)
        repository.rejectReorder = true
        vm.reorderExercises(listOf(1L, 2L)); runCurrent()
        assertEquals(listOf(2L, 1L), vm.uiState.value.session!!.exercises.map { it.id })
        assertNotNull(vm.uiState.value.error)
    }
    @Test fun completedSetWithMissingRightSideCountsAsIncomplete() = runTest(dispatcher) {
        repository.changeSet(10) { it.copy(weightKg = 20.0, reps = 10, isCompleted = true, sidesSplit = true, weightKgRight = 20.0, repsRight = 8) }
        recreateModel(); runCurrent()
        val complete = vm.uiState.value.incompleteCount
        repository.changeSet(10) { it.copy(repsRight = null) }; runCurrent()
        assertEquals(complete + 1, vm.uiState.value.incompleteCount)
    }
    @Test fun automaticCompletionLocksOnlySourceSetWhileOtherSetRemainsEditable() = runTest(dispatcher) {
        runCurrent(); preferences.setAutoCompleteEnabled(true); runCurrent()
        vm.edit(10) { it.copy(weight = "0", reps = "0") }
        runCurrent(); assertEquals(0, repository.completionCalls)
        val gate = CompletableDeferred<Unit>(); repository.checkGate = gate
        vm.finishEditing(10); runCurrent()
        assertEquals(setOf(10L), vm.uiState.value.autoCompleting); assertFalse(vm.uiState.value.busy)
        vm.edit(10) { it.copy(weight = "99") }; vm.remove(10)
        assertEquals("0", vm.uiState.value.entries[10L]!!.weight); assertFalse(vm.uiState.value.busy)
        vm.edit(11) { it.copy(duration = "45") }
        assertEquals("45", vm.uiState.value.entries[11L]!!.duration)
        gate.complete(Unit); runCurrent(); vm.finishEditing(11); runCurrent()
        assertTrue(repository.draft.value!!.exercises.all { it.sets.single().isCompleted })
        assertEquals(2, repository.completionCalls)
    }
    @Test fun missingFieldsAndInvalidDurationDoNotCompleteButManualIncompleteCheckStillWorks() = runTest(dispatcher) {
        runCurrent(); preferences.setAutoCompleteEnabled(true); runCurrent()
        vm.edit(10) { it.copy(weight = "0") }; vm.finishEditing(10)
        vm.edit(11) { it.copy(duration = "0") }; vm.finishEditing(11); runCurrent()
        assertEquals(0, repository.completionCalls); assertNotNull(vm.uiState.value.entries[11L]!!.error)
        vm.edit(11) { it.copy(duration = "45") }; vm.finishEditing(11); runCurrent()
        assertEquals(1, repository.completionCalls)
        vm.toggle(10); runCurrent(); assertTrue(repository.draft.value!!.exercises[0].sets[0].isCompleted)
        assertNotNull(vm.uiState.value.message)
    }
    @Test fun historyAndLifecycleAndBackupOnlySaveValuesWithoutCompleting() = runTest(dispatcher) {
        runCurrent(); preferences.setAutoCompleteEnabled(true); runCurrent()
        vm.edit(10) { it.copy(weight = "25", reps = "8") }
        vm.setHistoryOpen(true); vm.finishEditing(10); runCurrent()
        assertEquals(0, repository.completionCalls)
        vm.setHistoryOpen(false); runCurrent(); assertEquals(0, repository.completionCalls)
        vm.setActive(false); runCurrent()
        persistence.capture { assertEquals(SetValues(25.0, 8), repository.updates[10L]) }
        assertEquals(0, repository.completionCalls)
        vm.finishEditing(10); runCurrent(); assertEquals(1, repository.completionCalls)
    }
    @Test fun clearInvalidatesAutomaticEventWaitingBehindOlderSave() = runTest(dispatcher) {
        runCurrent(); preferences.setAutoCompleteEnabled(true); runCurrent()
        val gate = CompletableDeferred<Unit>(); repository.saveGate = gate
        vm.edit(10) { it.copy(weight = "20", reps = "8") }; advanceTimeBy(500); runCurrent()
        vm.edit(10) { it.copy(weight = "25") }; vm.finishEditing(10); runCurrent()
        vm.requestClearExercise(1); vm.confirmClearExercise(); runCurrent()
        gate.complete(Unit); runCurrent(); advanceTimeBy(1000); runCurrent()
        assertEquals(0, repository.completionCalls)
        assertNull(repository.draft.value!!.exercises[0].sets[0].weightKg)
        assertEquals("", vm.uiState.value.entries[10L]!!.weight)
    }
    @Test fun changingPreferenceInvalidatesQueuedIntentAndDoesNotCheckExistingValues() = runTest(dispatcher) {
        runCurrent(); preferences.setAutoCompleteEnabled(true); runCurrent()
        val gate = CompletableDeferred<Unit>(); repository.saveGate = gate
        vm.edit(10) { it.copy(weight = "20", reps = "8") }; advanceTimeBy(500); runCurrent()
        vm.edit(10) { it.copy(weight = "25") }; vm.finishEditing(10); runCurrent()
        preferences.setAutoCompleteEnabled(false); runCurrent(); gate.complete(Unit); runCurrent()
        assertEquals(0, repository.completionCalls)
        preferences.setAutoCompleteEnabled(true); runCurrent(); vm.finishEditing(10); runCurrent()
        assertEquals(0, repository.completionCalls)
    }
    @Test fun failedAutomaticWriteKeepsBuffersAndCanBeCheckedManually() = runTest(dispatcher) {
        runCurrent(); preferences.setAutoCompleteEnabled(true); runCurrent()
        vm.edit(10) { it.copy(weight = "25", reps = "8") }; repository.failWrites = true
        vm.finishEditing(10); runCurrent(); vm.finishEditing(10); runCurrent()
        assertEquals(1, repository.completionCalls); assertEquals("25", vm.uiState.value.entries[10L]!!.weight)
        assertFalse(repository.draft.value!!.exercises[0].sets[0].isCompleted)
        assertNotNull(vm.uiState.value.error); assertTrue(vm.uiState.value.autoCompleting.isEmpty())
        repository.failWrites = false; vm.toggle(10); runCurrent()
        assertTrue(repository.draft.value!!.exercises[0].sets[0].isCompleted)
    }
    @Test fun preferenceReadFailureDisablesAutomationAndCanRetryWithoutLosingManualControls() = runTest(dispatcher) {
        failPreferenceRead = true; recreateModel(); runCurrent()
        assertNotNull(vm.uiState.value.preferenceError); assertFalse(vm.uiState.value.autoCompleteEnabled)
        vm.edit(10) { it.copy(weight = "0", reps = "0") }; vm.finishEditing(10); runCurrent()
        assertEquals(0, repository.completionCalls)
        failPreferenceRead = false; preferences.setAutoCompleteEnabled(true); vm.retryPreference(); runCurrent()
        vm.finishEditing(10); runCurrent(); assertEquals(0, repository.completionCalls)
        vm.toggle(10); runCurrent(); assertEquals(1, repository.completionCalls)
    }
    @Test fun staleViewModelCannotSubmitAutomaticWriteAfterGenerationChange() = runTest(dispatcher) {
        runCurrent(); preferences.setAutoCompleteEnabled(true); runCurrent()
        vm.edit(10) { it.copy(weight = "25", reps = "8") }
        persistence.restore {}
        vm.finishEditing(10); runCurrent()
        assertEquals(0, repository.completionCalls); assertTrue(vm.uiState.value.autoCompleting.isEmpty())
    }

    @Test fun exportBeforeDebounceFlushesZeroTimeAndNullWithoutCheckingOrChangingRest() = runTest(dispatcher) {
        runCurrent()
        val timer = RestTimer(clock.instant(), clock.instant().plusSeconds(37))
        repository.draft.value = repository.draft.value!!.copy(restTimer = timer); runCurrent()
        vm.edit(10) { it.copy(weight = "0", reps = "0") }
        vm.edit(11) { it.copy(duration = "45") }
        persistence.capture {
            assertEquals(SetValues(0.0, 0), repository.updates[10L])
            assertEquals(SetValues(durationSeconds = 45), repository.updates[11L])
            vm.edit(10) { it.copy(weight = "99") }
            assertEquals("0", vm.uiState.value.entries[10L]!!.weight)
        }
        assertEquals(0L, testScheduler.currentTime)
        assertEquals(timer, repository.draft.value!!.restTimer)
        assertNull(repository.checkedValues); assertFalse(vm.uiState.value.busy)
        vm.edit(10) { it.copy(weight = "", reps = "") }
        persistence.capture { assertEquals(SetValues(), repository.updates[10L]) }
    }
    @Test fun exportWaitsForOldWriteThenFlushesLatestRevision() = runTest(dispatcher) {
        runCurrent(); val gate = CompletableDeferred<Unit>(); repository.saveGate = gate
        vm.edit(10) { it.copy(weight = "20", reps = "8") }; advanceTimeBy(500); runCurrent()
        vm.edit(10) { it.copy(weight = "25") }
        var captured = false
        val exporting = launch { persistence.capture { assertEquals(25.0, repository.updates[10L]!!.weightKg!!, 0.0); captured = true } }
        runCurrent(); assertFalse(captured); gate.complete(Unit); exporting.join()
        assertTrue(captured); assertFalse(vm.uiState.value.dirty)
    }
    @Test fun invalidOrFailedFlushBlocksSnapshotAndPreservesBuffersForRetry() = runTest(dispatcher) {
        runCurrent(); vm.edit(10) { it.copy(weight = "invalid") }
        var captured = false
        assertEquals(PreparationFailure.INVALID_INPUT, assertRejects<PreparationException> { persistence.capture { captured = true } }.reason)
        assertFalse(captured); assertEquals("invalid", vm.uiState.value.entries[10L]!!.weight)
        assertFalse(vm.uiState.value.busy)
        vm.edit(10) { it.copy(weight = "12,5") }; repository.failWrites = true
        assertEquals(PreparationFailure.STORAGE, assertRejects<PreparationException> { persistence.capture { captured = true } }.reason)
        assertFalse(captured); assertTrue(vm.uiState.value.dirty)
        repository.failWrites = false; persistence.capture { captured = true }; assertTrue(captured)
    }
    @Test fun exportDrainsAlreadyAcceptedClearWithoutRestoringOldValues() = runTest(dispatcher) {
        runCurrent(); vm.edit(10) { it.copy(weight = "invalid") }
        vm.requestClearExercise(1); vm.confirmClearExercise()
        persistence.capture {
            assertNull(repository.draft.value!!.exercises[0].sets[0].weightKg)
            assertEquals("", vm.uiState.value.entries[10L]!!.weight)
        }
        advanceTimeBy(1000); runCurrent(); assertFalse(vm.uiState.value.dirty)
    }

    @Test fun debounceIsPerSetAndCheckFlushesLatestValue() = runTest(dispatcher) {
        runCurrent()
        vm.edit(10) { it.copy(weight = "22,5", reps = "8") }
        advanceTimeBy(300)
        vm.edit(11) { it.copy(duration = "45") }
        advanceTimeBy(200); runCurrent()
        assertEquals(SetValues(22.5, 8), repository.updates[10L])
        assertFalse(repository.updates.containsKey(11L))
        vm.toggle(11); runCurrent()
        assertEquals(SetValues(durationSeconds = 45), repository.checkedValues)
        assertTrue(vm.uiState.value.session!!.exercises[1].sets[0].isCompleted)
        advanceTimeBy(1_000); runCurrent()
        assertFalse(repository.updates.containsKey(11L))
    }
    @Test fun staleRoomEmissionDoesNotReplaceDirtyText() = runTest(dispatcher) {
        runCurrent()
        vm.edit(10) { it.copy(weight = "23,") }
        repository.draft.value = repository.draft.value!!.copy(planName = "Atualizado")
        runCurrent()
        assertEquals("23,", vm.uiState.value.entries[10L]!!.weight)
        advanceTimeBy(500); runCurrent()
        assertNotNull(vm.uiState.value.entries[10L]!!.error)
        assertTrue(repository.updates.isEmpty())
        vm.back(); runCurrent()
        assertFalse(vm.uiState.value.exitReady)
    }
    @Test fun blankCheckWarnsAndPreservesNullWhileZeroIsValid() = runTest(dispatcher) {
        runCurrent()
        vm.toggle(11); runCurrent()
        assertEquals(SetValues(), repository.checkedValues)
        assertEquals(com.loggym.R.string.incomplete_set_warning, vm.uiState.value.message)
        assertEquals(1, vm.uiState.value.incompleteCount)
        vm.edit(10) { it.copy(weight = "0", reps = "0") }
        vm.toggle(10); runCurrent()
        assertEquals(SetValues(0.0, 0), repository.checkedValues)
    }
    @Test fun invalidDurationBlocksCheck() = runTest(dispatcher) {
        runCurrent()
        vm.edit(11) { it.copy(duration = "0") }
        vm.toggle(11); runCurrent()
        assertNull(repository.checkedValues)
        assertNotNull(vm.uiState.value.entries[11L]!!.error)
    }
    @Test fun failedWriteKeepsBufferAndRetryPersistsIt() = runTest(dispatcher) {
        runCurrent()
        repository.failWrites = true
        vm.edit(10) { it.copy(weight = "25", reps = "10") }
        advanceTimeBy(500); runCurrent()
        assertTrue(vm.uiState.value.dirty)
        assertNotNull(vm.uiState.value.error)
        repository.failWrites = false
        vm.retry(); runCurrent()
        assertFalse(vm.uiState.value.dirty)
        assertEquals(SetValues(25.0, 10), repository.updates[10L])
    }
    @Test fun removeAndDiscardCancelPendingDebounces() = runTest(dispatcher) {
        runCurrent()
        vm.edit(10) { it.copy(weight = "50") }
        vm.remove(10); runCurrent()
        advanceTimeBy(600); runCurrent()
        assertTrue(repository.updates.isEmpty())
        vm.edit(11) { it.copy(duration = "30") }
        vm.requestDiscard(); vm.confirmDiscard(); runCurrent()
        advanceTimeBy(600); runCurrent()
        assertTrue(repository.updates.isEmpty())
        assertTrue(vm.uiState.value.exitReady)
        assertNull(repository.draft.value)
    }
    @Test fun finishConfirmsIncompleteSetsAndOnlyExitsAfterCommit() = runTest(dispatcher) {
        runCurrent()
        vm.requestFinish(); runCurrent()
        assertFalse(vm.uiState.value.exitReady)
        assertNull(vm.uiState.value.dialog)
        vm.toggle(10); runCurrent()
        vm.requestFinish(); runCurrent()
        assertEquals(SessionDialog.FINISH, vm.uiState.value.dialog)
        repository.failFinish = true
        vm.confirmFinish(); runCurrent()
        assertFalse(vm.uiState.value.exitReady)
        assertNotNull(repository.draft.value)
        repository.failFinish = false
        vm.confirmFinish(); runCurrent()
        assertTrue(vm.uiState.value.exitReady)
    }
    /** S15: a escolha "Registro parcial" do diálogo chega ao repositório e é reiniciada a cada abertura. */
    @Test fun finishDialogCanRecordPartialSession() = runTest(dispatcher) {
        runCurrent()
        vm.toggle(10); runCurrent()
        vm.requestFinish(); runCurrent()
        assertFalse(vm.uiState.value.finishAsPartial)
        vm.setFinishAsPartial(true)
        vm.dismissDialog()
        vm.requestFinish(); runCurrent()
        assertFalse(vm.uiState.value.finishAsPartial)
        vm.setFinishAsPartial(true)
        vm.confirmFinish(); runCurrent()
        assertTrue(vm.uiState.value.exitReady)
        assertEquals(true, repository.lastFinishPartial)
    }
    /** S16: concluir tudo comemora e pergunta; "Continuar treinando" fecha; reconcluir comemora de novo; finalizar sem diálogo. */
    @Test fun allDonePromptFollowsSessionStateAndFinishesInOneTap() = runTest(dispatcher) {
        runCurrent()
        val draft = repository.draft.value!!
        fun completed(done: Boolean) = draft.copy(exercises = draft.exercises.map { e ->
            e.copy(sets = e.sets.map { set ->
                if (e.trackingType == com.loggym.domain.model.TrackingType.TIME)
                    set.copy(isCompleted = done, durationSeconds = 30, weightKg = null, reps = null)
                else set.copy(isCompleted = done, weightKg = 20.0, reps = 8)
            })
        })
        assertFalse(vm.uiState.value.allDone)
        repository.draft.value = completed(true); runCurrent()
        assertTrue(vm.uiState.value.allDone)
        assertTrue(vm.uiState.value.celebrate)
        vm.dismissCelebration()
        assertFalse(vm.uiState.value.celebrate)
        repository.draft.value = completed(false); runCurrent()
        assertFalse(vm.uiState.value.allDone)
        repository.draft.value = completed(true); runCurrent()
        assertTrue(vm.uiState.value.celebrate)
        vm.requestFinish(); runCurrent()
        assertNull(vm.uiState.value.dialog)
        assertTrue(vm.uiState.value.exitReady)
        assertEquals(draft.id, vm.uiState.value.finishedSessionId)
    }
    /** S18: com o treino completo o tempo para; continuar retoma de onde parou e finalizar salva o tempo mostrado. */
    @Test fun completedWorkoutFreezesTheTimerAndSavesTheShownTime() = runTest(dispatcher) {
        repository.draft.value = repository.draft.value!!.let { it.copy(startedAt = clock.instant()) }
        recreateModel(); vm.setActive(true); runCurrent()
        val draft = repository.draft.value!!
        val done = draft.copy(exercises = draft.exercises.map { e -> e.copy(sets = e.sets.map {
            it.copy(isCompleted = true, weightKg = 20.0, reps = 8, durationSeconds = 30) }) })
        fun pass(seconds: Long) { clock.now = clock.now.plusSeconds(seconds); advanceTimeBy(1_001); runCurrent() }
        try {
        pass(100); assertEquals(100L, vm.uiState.value.elapsedSeconds)

        repository.draft.value = done; runCurrent()
        assertTrue(vm.uiState.value.celebrate)
        pass(3_600); assertEquals(100L, vm.uiState.value.elapsedSeconds)
        // Uma nova emissão do treino com a pergunta aberta não retoma a contagem.
        repository.draft.value = done.copy(workoutName = "Outro nome"); runCurrent()
        pass(10); assertEquals(100L, vm.uiState.value.elapsedSeconds)

        vm.dismissCelebration(); runCurrent()
        pass(20); assertEquals(120L, vm.uiState.value.elapsedSeconds)
        vm.requestFinish(); runCurrent()
        assertTrue(vm.uiState.value.exitReady)
        assertEquals(120L, repository.lastFinishDuration)
        } finally { vm.setActive(false) } // senão o ticker mantém o teste rodando para sempre
    }
    @Test fun finishingFromTheFrozenPromptSavesItsTimeAndPendingSetsKeepTheClock() = runTest(dispatcher) {
        repository.draft.value = repository.draft.value!!.let { it.copy(startedAt = clock.instant()) }
        recreateModel(); runCurrent()
        val draft = repository.draft.value!!
        vm.toggle(10); runCurrent(); vm.requestFinish(); runCurrent(); vm.confirmFinish(); runCurrent()
        assertTrue(vm.uiState.value.exitReady)
        assertNull(repository.lastFinishDuration)

        repository.draft.value = draft; recreateModel(); runCurrent()
        clock.now = clock.now.plusSeconds(45)
        repository.draft.value = draft.copy(exercises = draft.exercises.map { e -> e.copy(sets = e.sets.map {
            it.copy(isCompleted = true, weightKg = 20.0, reps = 8, durationSeconds = 30) }) }); runCurrent()
        val shown = vm.uiState.value.elapsedSeconds
        clock.now = clock.now.plusSeconds(9_000)
        vm.requestFinish(); runCurrent()
        assertEquals(shown, repository.lastFinishDuration)
    }
    @Test fun backgroundFlushesImmediatelyAndTimerUsesTimestamp() = runTest(dispatcher) {
        runCurrent()
        repository.draft.value = repository.draft.value!!.copy(restTimer = RestTimer(
            clock.instant(), clock.instant().plusMillis(1_500)))
        runCurrent()
        assertEquals(2L, vm.uiState.value.remainingSeconds)
        vm.edit(11) { it.copy(duration = "60") }
        vm.setActive(false); runCurrent()
        assertEquals(SetValues(durationSeconds = 60), repository.updates[11L])
        repository.draft.value = repository.draft.value!!.copy(restTimer = RestTimer(
            clock.instant().minusSeconds(10), clock.instant().minusSeconds(1)))
        runCurrent()
        assertEquals(0L, vm.uiState.value.remainingSeconds)
    }
    @Test fun editsDuringAnInFlightSaveRemainDirtyUntilLatestRevisionCommits() = runTest(dispatcher) {
        runCurrent()
        val gate = CompletableDeferred<Unit>()
        repository.saveGate = gate
        vm.edit(10) { it.copy(weight = "20") }
        advanceTimeBy(500); runCurrent()
        vm.edit(10) { it.copy(weight = "25") }
        gate.complete(Unit); runCurrent()
        assertEquals("25", vm.uiState.value.entries[10L]!!.weight)
        assertTrue(vm.uiState.value.entries[10L]!!.dirty)
        advanceTimeBy(500); runCurrent()
        assertEquals(25.0, repository.updates[10L]!!.weightKg!!, 0.0)
        assertFalse(vm.uiState.value.dirty)
    }

    @Test fun restNoticeHidesFiveSecondsAfterEndAndOldNoticeDoesNotReappear() = runTest(dispatcher) {
        runCurrent()
        val now = clock.instant()
        repository.draft.value = repository.draft.value!!.copy(restTimer = RestTimer(now.minusSeconds(60), now.minusMillis(4999)))
        runCurrent()
        assertEquals(0L, vm.uiState.value.remainingSeconds)
        val expired = RestTimer(now.minusSeconds(60), now.minusSeconds(5))
        repository.draft.value = repository.draft.value!!.copy(restTimer = expired)
        runCurrent()
        assertNull(vm.uiState.value.remainingSeconds)
        vm.setActive(true); runCurrent()
        assertNull(vm.uiState.value.remainingSeconds)
        assertEquals(expired, repository.draft.value!!.restTimer)
        repository.draft.value = repository.draft.value!!.copy(restTimer = RestTimer(now, now.plusSeconds(30)))
        runCurrent()
        assertEquals(30L, vm.uiState.value.remainingSeconds)
        vm.setActive(false); runCurrent()
    }

    @Test fun tickerHidesNoticeWithoutWritingOrReceivingAnotherDatabaseEmission() = runTest(dispatcher) {
        runCurrent()
        val timer = RestTimer(clock.instant(), clock.instant().plusSeconds(1))
        repository.draft.value = repository.draft.value!!.copy(restTimer = timer)
        vm.setActive(true); runCurrent()
        assertEquals(1L, vm.uiState.value.remainingSeconds)
        clock.now = clock.now.plusSeconds(1)
        advanceTimeBy(1_000); runCurrent()
        assertEquals(0L, vm.uiState.value.remainingSeconds)
        clock.now = clock.now.plusSeconds(4)
        advanceTimeBy(4_000); runCurrent()
        assertEquals(0L, vm.uiState.value.remainingSeconds)
        clock.now = clock.now.plusSeconds(1)
        advanceTimeBy(1_000); runCurrent()
        assertNull(vm.uiState.value.remainingSeconds)
        assertEquals(timer, repository.draft.value!!.restTimer)
        vm.setActive(false); runCurrent()
    }

    @Test fun clearCancelsDebounceAndInvalidInputWithoutTouchingOtherExercise() = runTest(dispatcher) {
        runCurrent()
        vm.edit(10) { it.copy(weight = "invalid") }
        vm.edit(11) { it.copy(duration = "45") }
        vm.requestClearExercise(1)
        vm.confirmClearExercise(); runCurrent()
        advanceTimeBy(1_000); runCurrent()
        assertEquals("", vm.uiState.value.entries[10L]!!.weight)
        assertFalse(vm.uiState.value.entries[10L]!!.dirty)
        assertFalse(repository.updates.containsKey(10))
        assertEquals(45, repository.updates[11L]!!.durationSeconds)
        assertNull(vm.uiState.value.dialog)
    }

    @Test fun clearWaitsForInFlightSaveAndDropsOldObservation() = runTest(dispatcher) {
        runCurrent()
        val gate = CompletableDeferred<Unit>()
        val observation = CompletableDeferred<Unit>()
        repository.saveGate = gate
        repository.observationGate = observation
        vm.edit(10) { it.copy(weight = "25", reps = "8") }
        advanceTimeBy(500); runCurrent()
        vm.requestClearExercise(1)
        vm.confirmClearExercise(); runCurrent()
        assertTrue(vm.uiState.value.busy)
        gate.complete(Unit); runCurrent()
        observation.complete(Unit); runCurrent()
        assertNull(repository.draft.value!!.exercises[0].sets[0].weightKg)
        assertNull(vm.uiState.value.session!!.exercises[0].sets[0].weightKg)
        assertEquals("", vm.uiState.value.entries[10L]!!.weight)
        assertFalse(vm.uiState.value.dirty)
    }

    @Test fun failedClearPreservesBuffersAndConfirmationThenCanRetry() = runTest(dispatcher) {
        runCurrent()
        vm.edit(10) { it.copy(weight = "12,5", reps = "0") }
        repository.failClear = true
        vm.requestClearExercise(1)
        vm.confirmClearExercise(); runCurrent()
        assertEquals("12,5", vm.uiState.value.entries[10L]!!.weight)
        assertEquals(SessionDialog.CLEAR_EXERCISE, vm.uiState.value.dialog)
        assertNotNull(vm.uiState.value.error)
        repository.failClear = false
        vm.confirmClearExercise(); runCurrent()
        assertEquals("", vm.uiState.value.entries[10L]!!.weight)
        assertNull(vm.uiState.value.dialog)
    }

    @Test fun reorderAndMoveExercisePreserveBuffersRestAndDoNotTriggerAutoComplete() = runTest(dispatcher) {
        runCurrent()
        preferences.setAutoCompleteEnabled(true); runCurrent()
        val timer = RestTimer(clock.instant(), clock.instant().plusSeconds(45))
        repository.draft.value = repository.draft.value!!.copy(restTimer = timer); runCurrent()

        vm.edit(10) { it.copy(weight = "25", reps = "8") }
        vm.moveExercise(1, 1); runCurrent()

        assertEquals(listOf(2L, 1L), vm.uiState.value.session!!.exercises.map { it.id })
        assertEquals(listOf(2L, 1L), repository.draft.value!!.exercises.map { it.id })
        assertEquals("25", vm.uiState.value.entries[10L]!!.weight)
        assertEquals("8", vm.uiState.value.entries[10L]!!.reps)
        assertEquals(0, repository.completionCalls)
        assertEquals(timer, repository.draft.value!!.restTimer)
        assertEquals(45L, vm.uiState.value.remainingSeconds)

        // Mover fora dos limites é ignorado com segurança
        vm.moveExercise(2, -1); runCurrent()
        assertEquals(listOf(2L, 1L), vm.uiState.value.session!!.exercises.map { it.id })

        // Falha de persistência mantém ordem atual e sinaliza erro
        repository.failWrites = true
        vm.reorderExercises(listOf(1L, 2L)); runCurrent()
        assertNotNull(vm.uiState.value.error)
        assertEquals(listOf(2L, 1L), vm.uiState.value.session!!.exercises.map { it.id })

        // Recupera após nova tentativa bem-sucedida
        repository.failWrites = false
        vm.reorderExercises(listOf(1L, 2L)); runCurrent()
        assertNull(vm.uiState.value.error)
        assertEquals(listOf(1L, 2L), vm.uiState.value.session!!.exercises.map { it.id })
    }

    @Test fun draftTimerPausesOnlyOnInAppExitExcludesDraftIntervalAndResumesAccumulated() = runTest(dispatcher) {
        runCurrent()
        assertEquals(0L, vm.uiState.value.elapsedSeconds)

        // Conta normalmente na tela de execução
        vm.setActive(true); runCurrent()
        clock.now = clock.now.plusSeconds(125)
        advanceTimeBy(1_000); runCurrent()
        assertEquals(125L, vm.uiState.value.elapsedSeconds)

        // Sair da tela de execução (back) pausa e persiste ANTES de exitReady = true
        vm.back(); runCurrent()
        assertTrue(vm.uiState.value.exitReady)
        val persisted = draftTimerStore.read()!!
        assertEquals(125_000L, persisted.accumulatedMillis)
        assertNull(persisted.activeSinceMillis)

        // Tempo em rascunho fora da tela de execução (20 min) NÃO é contabilizado
        clock.now = clock.now.plusSeconds(20 * 60)
        recreateModel(); runCurrent()
        assertEquals(125L, vm.uiState.value.elapsedSeconds)

        // Retomando na tela de execução, continua a partir dos 125s acumulados
        vm.setActive(true); runCurrent()
        clock.now = clock.now.plusSeconds(15)
        advanceTimeBy(1_000); runCurrent()
        assertEquals(140L, vm.uiState.value.elapsedSeconds)
        vm.setActive(false); runCurrent()
    }

    @Test fun backgroundOnStopScreenLockAndOtherAppKeepCountingWithoutPausingOrResetting() = runTest(dispatcher) {
        runCurrent()
        val initialActiveSince = draftTimerStore.read()!!.activeSinceMillis
        assertNotNull(initialActiveSince)

        vm.setActive(true); runCurrent()
        clock.now = clock.now.plusSeconds(30)
        advanceTimeBy(1_000); runCurrent()
        assertEquals(30L, vm.uiState.value.elapsedSeconds)

        // Simula ON_STOP (trocar para Spotify/WhatsApp, bloquear tela, app em segundo plano)
        vm.setActive(false); runCurrent()
        assertEquals("ON_STOP nunca deve chamar pause()", 0, draftTimerStore.pauseCalls)
        assertEquals(initialActiveSince, draftTimerStore.read()!!.activeSinceMillis)

        // 3 minutos fora do LogGym (em outro app ou com tela bloqueada)
        clock.now = clock.now.plusSeconds(180)
        advanceTimeBy(10_000); runCurrent()

        // Ao retornar ao LogGym (ON_START), o tempo exibido inclui todo o período em segundo plano
        vm.setActive(true); runCurrent()
        assertEquals(210L, vm.uiState.value.elapsedSeconds)
        assertEquals(initialActiveSince, draftTimerStore.read()!!.activeSinceMillis)
        vm.setActive(false); runCurrent()
    }

    @Test fun editsTogglesDialogsHistorySheetAndReorderingNeverPauseTimer() = runTest(dispatcher) {
        runCurrent()
        val activeSince = draftTimerStore.read()!!.activeSinceMillis
        vm.setActive(true); runCurrent()

        clock.now = clock.now.plusSeconds(10)
        vm.edit(10) { it.copy(weight = "50", reps = "8") }
        vm.toggle(10); runCurrent()
        clock.now = clock.now.plusSeconds(10)
        vm.setHistoryOpen(true); vm.setHistoryOpen(false)
        vm.requestClearExercise(1); vm.dismissDialog()
        vm.requestDiscard(); vm.dismissDialog()
        vm.moveExercise(1, 1); runCurrent()
        clock.now = clock.now.plusSeconds(10)
        advanceTimeBy(1_000); runCurrent()

        assertEquals(0, draftTimerStore.pauseCalls)
        assertEquals(activeSince, draftTimerStore.read()!!.activeSinceMillis)
        assertEquals(30L, vm.uiState.value.elapsedSeconds)
        vm.setActive(false); runCurrent()
    }

    @Test fun activityRecreationAndProcessDeathWhileActiveIncludeElapsedInterval() = runTest(dispatcher) {
        runCurrent()
        val initialActiveSince = draftTimerStore.read()!!.activeSinceMillis
        clock.now = clock.now.plusSeconds(40)

        // Recriação de Activity (mantendo o mesmo ViewModel): onStop -> onStart preserva activeSinceMillis
        vm.setActive(false); runCurrent()
        clock.now = clock.now.plusSeconds(5)
        vm.setActive(true); runCurrent()
        assertEquals(45L, vm.uiState.value.elapsedSeconds)
        assertEquals(initialActiveSince, draftTimerStore.read()!!.activeSinceMillis)

        // Morte do processo enquanto ativo (sem onCleared/back): novo ViewModel lê activeSinceMillis intacto
        val survivingStore = draftTimerStore
        clock.now = clock.now.plusSeconds(75) // 75s enquanto processo estava morto
        val freshStore = TestViewModelStore()
        val restoredVm = freshStore.retain(
            SessionViewModel(repository, clock, persistence, preferenceSource, survivingStore),
        )
        runCurrent()
        assertEquals(120L, restoredVm.uiState.value.elapsedSeconds)
        assertEquals(initialActiveSince, survivingStore.read()!!.activeSinceMillis)
        vm.setActive(false); runCurrent()
        // Finaliza limpo para o After
        restoredVm.back(); runCurrent()
        freshStore.clear()
    }

    @Test fun processDeathWhilePausedExcludesDeadIntervalUntilResumed() = runTest(dispatcher) {
        runCurrent()
        clock.now = clock.now.plusSeconds(90)
        vm.back(); runCurrent()
        assertTrue(vm.uiState.value.exitReady)
        assertNull(draftTimerStore.read()!!.activeSinceMillis)
        assertEquals(90_000L, draftTimerStore.read()!!.accumulatedMillis)

        // Processo morre e 45 minutos passam enquanto o treino estava pausado em rascunho
        clock.now = clock.now.plusSeconds(45 * 60)
        recreateModel(); runCurrent()
        assertEquals(90L, vm.uiState.value.elapsedSeconds)

        clock.now = clock.now.plusSeconds(12)
        vm.setActive(true); runCurrent()
        assertEquals(102L, vm.uiState.value.elapsedSeconds)
        vm.setActive(false); runCurrent()
    }

    @Test fun finishDiscardInvalidBackAndOnClearedFallbackRespectTimerContract() = runTest(dispatcher) {
        runCurrent()
        clock.now = clock.now.plusSeconds(20)

        // back() bloqueado por entrada inválida NÃO pausa o cronômetro
        vm.edit(10) { it.copy(weight = "23,") }
        vm.back(); runCurrent()
        assertFalse(vm.uiState.value.exitReady)
        assertNotNull(draftTimerStore.read()!!.activeSinceMillis)

        // Finalizar limpa o registro da sessão
        vm.edit(10) { it.copy(weight = "20", reps = "8") }
        vm.toggle(10); runCurrent()
        vm.confirmFinish(); runCurrent()
        assertTrue(vm.uiState.value.exitReady)
        assertNull(draftTimerStore.read())
        assertTrue(1L in draftTimerStore.clearForSessionCalls)

        // Descarte em nova sessão também limpa o registro
        val secondSession = Session(
            2, SessionStatus.DRAFT, "Plano", "B", clock.instant(), null, null,
            listOf(SessionExercise(3, 1, "Supino", emptySet(), 0,
                ExerciseTarget.Repetitions(1, 8, 12, Duration.ofSeconds(30)),
                listOf(SessionSet(20, 0, null, null, false)))),
        )
        repository.draft.value = secondSession
        recreateModel(); runCurrent()
        assertEquals(2L, draftTimerStore.read()!!.sessionId)
        vm.requestDiscard(); vm.confirmDiscard(); runCurrent()
        assertNull(draftTimerStore.read())
        assertTrue(2L in draftTimerStore.clearForSessionCalls)

        // Fallback em onCleared() pausa se a rota for removida sem passar por back()
        repository.draft.value = secondSession
        recreateModel(); runCurrent()
        clock.now = clock.now.plusSeconds(35)
        store.clear() // aciona onCleared() sem back()
        val pausedByClear = draftTimerStore.read()!!
        assertNull(pausedByClear.activeSinceMillis)
        assertEquals(35_000L, pausedByClear.accumulatedMillis)
    }

    @Test fun addingFreeExerciseValidatesTargetSavesIntoDraftAndResumesPickerAfterCreate() = runTest(dispatcher) {
        val libraryFlow = MutableStateFlow(
            listOf(
                Exercise(10L, "Elevação lateral", setOf(MuscleGroup.SHOULDERS), "", "", false, TrackingType.WEIGHT_REPS),
                Exercise(11L, "Prancha lateral", setOf(MuscleGroup.ABS), "", "", false, TrackingType.TIME),
            ),
        )
        val fakeExercises = object : com.loggym.domain.repository.ExerciseRepository {
            override fun observeAll() = libraryFlow
            override suspend fun createCustom(draft: com.loggym.domain.repository.ExerciseDraft) =
                error("Não utilizado")
            override suspend fun updateCustom(exerciseId: Long, draft: com.loggym.domain.repository.ExerciseDraft) =
                error("Não utilizado")
            override suspend fun updateUserNote(exerciseId: Long, note: String?) = Unit
            override suspend fun updatePrefillOverride(exerciseId: Long, override: Boolean?) = Unit
            override suspend fun countPlanUsages(exerciseId: Long) = 0
            override suspend fun deleteCustom(exerciseId: Long) = false
        }
        val handle = androidx.lifecycle.SavedStateHandle()
        val sessionVm = SessionViewModel(
            repository = repository,
            clock = clock,
            persistence = persistence,
            preferences = preferences,
            draftTimerStore = draftTimerStore,
            exerciseRepository = fakeExercises,
            savedStateHandle = handle,
        )
        val collectJob = backgroundScope.launch(dispatcher) { sessionVm.library.collect {} }
        runCurrent()

        // Abre seletor, busca e suspende/retoma após criar exercício personalizado
        sessionVm.openAddExercise()
        assertEquals(SessionAddExerciseDialog.PickExercise(""), sessionVm.addExerciseDialog.value)
        sessionVm.onAddExerciseQueryChange("lateral")
        sessionVm.rememberPickerPosition(2, 15)
        sessionVm.suspendPicker()
        assertNull(sessionVm.addExerciseDialog.value)

        // Cancelar criação preserva busca e posição
        sessionVm.resumePicker(null)
        assertEquals(SessionAddExerciseDialog.PickExercise("lateral"), sessionVm.addExerciseDialog.value)
        assertEquals(2, sessionVm.pickerIndex)
        assertEquals(15, sessionVm.pickerOffset)

        // Criar exercício novo preenche busca com o nome dele ao retornar
        sessionVm.suspendPicker()
        val created = Exercise(12L, "Crucifixo invertido", setOf(MuscleGroup.SHOULDERS), "", "", true, TrackingType.WEIGHT_REPS)
        libraryFlow.value = libraryFlow.value + created
        sessionVm.resumePicker(created.id)
        runCurrent()
        assertEquals(SessionAddExerciseDialog.PickExercise("Crucifixo invertido"), sessionVm.addExerciseDialog.value)

        // Seleciona exercício, valida formulário vazio e salva com padrão
        sessionVm.pickExerciseToAdd(created)
        val targetDialog = sessionVm.addExerciseDialog.value as SessionAddExerciseDialog.Target
        assertEquals(created.id, targetDialog.exerciseId)
        sessionVm.saveAddedExercise()
        assertEquals(
            com.loggym.ui.plans.TargetFormError.MISSING_SETS,
            (sessionVm.addExerciseDialog.value as SessionAddExerciseDialog.Target).error,
        )

        sessionVm.updateAddExerciseForm { it.withDefault() }
        sessionVm.saveAddedExercise()
        runCurrent()

        assertNull(sessionVm.addExerciseDialog.value)
        assertEquals(com.loggym.R.string.session_exercise_added, sessionVm.uiState.value.message)
        assertEquals(1, repository.addedExercises.size)
        assertEquals(created.id, repository.addedExercises.single().second)
        assertEquals(3, sessionVm.uiState.value.session!!.exercises.size)
        collectJob.cancel()
    }

    private class MutableClock(var now: Instant = Instant.parse("2026-10-22T12:00:00Z")) : Clock() {
        override fun instant() = now
        override fun getZone(): ZoneId = ZoneOffset.UTC
        override fun withZone(zone: ZoneId): Clock = Clock.fixed(now, zone)
    }

    @Test
    fun removeSessionExerciseCancelsDebouncesClearsRestWhenEmptyAndKeepsRemainingExercises() = runTest(dispatcher) {
        val repository = FakeRepository()
        repository.draft.value = repository.draft.value!!.copy(
            restTimer = RestTimer(Instant.EPOCH, Instant.EPOCH.plusSeconds(60)),
        )
        val vm = SessionViewModel(repository, Clock.fixed(Instant.EPOCH, ZoneOffset.UTC))
        runCurrent()

        vm.edit(10) { it.copy(weight = "55") }
        vm.requestRemoveExercise(1)
        assertEquals(SessionDialog.REMOVE_EXERCISE, vm.uiState.value.dialog)
        assertEquals(1L, vm.uiState.value.removeExerciseId)

        vm.confirmRemoveExercise()
        runCurrent()
        assertNull(vm.uiState.value.dialog)
        assertNull(vm.uiState.value.removeExerciseId)
        assertEquals(com.loggym.R.string.session_exercise_removed, vm.uiState.value.message)
        assertEquals(listOf(2L), vm.uiState.value.session!!.exercises.map { it.id })
        assertEquals(0, vm.uiState.value.session!!.exercises.single().position)
        assertFalse(10L in vm.uiState.value.entries)
        assertNull(repository.updates[10L])
        // Ainda resta um exercício: descanso permanece até remover o último.
        assertNotNull(vm.uiState.value.session!!.restTimer)

        // Remover o último exercício limpa o descanso ativo e deixa a lista vazia.
        vm.requestRemoveExercise(2)
        vm.confirmRemoveExercise()
        runCurrent()
        assertTrue(vm.uiState.value.session!!.exercises.isEmpty())
        assertNull(vm.uiState.value.session!!.restTimer)
        assertNull(vm.uiState.value.remainingSeconds)
        assertTrue(vm.uiState.value.entries.isEmpty())
    }

    private data class SideCall(val setId: Long, val side: SetSide, val values: SideValues, val propagate: Boolean)

    private class FakeRepository : SessionRepository {
        override suspend fun getExerciseHistoryPage(exerciseId: Long, trackingType: TrackingType, cursor: ExerciseHistoryCursor?) = ExerciseHistoryPage(emptyList(), null)
        override suspend fun getExerciseHistoryStats(exerciseId: Long, trackingType: TrackingType) = ExerciseHistoryStats(0, null)
        val draft = MutableStateFlow<Session?>(Session(1, SessionStatus.DRAFT, "Plano", "A", Instant.EPOCH,
            null, null, listOf(
                SessionExercise(1, 1, "Halter", emptySet(), 0, ExerciseTarget.Repetitions(1, 8, 12, Duration.ofSeconds(30)),
                    listOf(SessionSet(10, 0, null, null, false))),
                SessionExercise(2, 2, "Prancha", emptySet(), 1, ExerciseTarget.Timed(1, 30, Duration.ofSeconds(30)),
                    listOf(SessionSet(11, 0, null, null, false))),
            )))
        val updates = mutableMapOf<Long, SetValues>()
        var checkedValues: SetValues? = null
        var failWrites = false
        var rejectReorder = false
        var failFinish = false
        var saveGate: CompletableDeferred<Unit>? = null
        var observationGate: CompletableDeferred<Unit>? = null
        var failClear = false
        var completionCalls = 0
        var checkGate: CompletableDeferred<Unit>? = null
        override fun observeDraft(): Flow<Session?> = draft.map { session ->
            if (session?.exercises?.firstOrNull()?.sets?.firstOrNull()?.weightKg != null) observationGate?.await()
            session
        }
        override suspend fun setExerciseNote(sessionExerciseId: Long, note: String?): Boolean {
            val session = draft.value ?: return false
            draft.value = session.copy(exercises = session.exercises.map { if (it.id == sessionExerciseId) it.copy(note = note) else it })
            return true
        }
        override suspend fun clearExerciseSets(sessionExerciseId: Long): Boolean {
            check(!failClear)
            val session = draft.value ?: return false
            draft.value = session.copy(exercises = session.exercises.map { ex ->
                if (ex.id != sessionExerciseId) ex else ex.copy(sets = ex.sets.map {
                    it.copy(weightKg = null, reps = null, durationSeconds = null, isCompleted = false)
                })
            })
            return true
        }
        override suspend fun reorderExercises(sessionId: Long, orderedSessionExerciseIds: List<Long>): Boolean {
            check(!failWrites)
            if (rejectReorder) return false
            val session = draft.value ?: return false
            if (session.id != sessionId) return false
            val byId = session.exercises.associateBy { it.id }
            if (orderedSessionExerciseIds.size != session.exercises.size || orderedSessionExerciseIds.toSet() != byId.keys) return false
            draft.value = session.copy(exercises = orderedSessionExerciseIds.mapIndexed { idx, id -> byId.getValue(id).copy(position = idx) })
            return true
        }
        val addedExercises = mutableListOf<Triple<Long, Long, ExerciseTarget>>()
        private var nextSessionExerciseId = 100L
        private var nextSetId = 1000L
        override suspend fun addExerciseToSession(sessionId: Long, exerciseId: Long, target: ExerciseTarget): Long? {
            check(!failWrites)
            val session = draft.value ?: return null
            if (session.id != sessionId) return null
            val id = nextSessionExerciseId++
            addedExercises += Triple(sessionId, exerciseId, target)
            val newSets = (0 until target.targetSets).map { pos ->
                SessionSet(nextSetId++, pos, null, null, false)
            }
            val newExercise = SessionExercise(
                id = id,
                exerciseId = exerciseId,
                name = "Exercício #$exerciseId",
                muscleGroups = emptySet(),
                position = session.exercises.size,
                target = target,
                sets = newSets,
            )
            draft.value = session.copy(exercises = session.exercises + newExercise)
            return id
        }
        val replaced = mutableListOf<List<Any>>()
        override suspend fun replaceSessionExercise(sessionId: Long, sessionExerciseId: Long, exerciseId: Long, target: ExerciseTarget): Long? {
            check(!failWrites)
            replaced += listOf(sessionExerciseId, exerciseId, target)
            return nextSessionExerciseId++
        }
        override suspend fun updateExerciseTargetInDraft(sessionId: Long, exerciseId: Long, target: ExerciseTarget) = false
        override suspend fun removeExerciseFromDraft(sessionId: Long, exerciseId: Long) = false
        override suspend fun removeSessionExercise(sessionId: Long, sessionExerciseId: Long): Boolean {
            check(!failWrites)
            val session = draft.value ?: return false
            if (session.id != sessionId) return false
            val remaining = session.exercises
                .filterNot { it.id == sessionExerciseId }
                .mapIndexed { idx, ex -> ex.copy(position = idx) }
            if (remaining.size == session.exercises.size) return false
            draft.value = session.copy(
                exercises = remaining,
                restTimer = if (remaining.isEmpty()) null else session.restTimer,
            )
            return true
        }
        override suspend fun reorderDraftExercisesByExerciseIds(sessionId: Long, orderedExerciseIds: List<Long>) = false
        override suspend fun renameDraftWorkout(sessionId: Long, workoutName: String) = false
        override fun observeHistory(): Flow<List<SessionSummary>> = flowOf(emptyList())
        override fun observeSession(sessionId: Long): Flow<Session?> = draft
        override suspend fun startSession(workoutId: Long): StartSessionResult = StartSessionResult.DraftAlreadyExists(1)
        override suspend fun updateSetValues(setId: Long, values: SetValues) {
            saveGate?.await()
            check(!failWrites) { "Falha de gravação" }
            updates[setId] = values
            changeSet(setId) { it.copy(weightKg = values.weightKg, reps = values.reps, durationSeconds = values.durationSeconds,
                sidesSplit = values.sidesSplit, weightKgRight = values.weightKgRight, repsRight = values.repsRight,
                durationSecondsRight = values.durationSecondsRight) }
        }
        val sides = mutableListOf<SideCall>()
        override suspend fun confirmSide(setId: Long, side: SetSide, values: SideValues, propagateWeight: Boolean): Boolean {
            check(!failWrites)
            sides += SideCall(setId, side, values, propagateWeight)
            changeSet(setId) { set ->
                val next = SetValues(set.weightKg, set.reps, set.durationSeconds, set.sidesSplit, set.weightKgRight, set.repsRight,
                    set.durationSecondsRight).withSide(side, values)
                val done = set.confirmedSide == side.other
                set.copy(weightKg = next.weightKg, reps = next.reps, durationSeconds = next.durationSeconds, sidesSplit = next.sidesSplit,
                    weightKgRight = next.weightKgRight, repsRight = next.repsRight, durationSecondsRight = next.durationSecondsRight,
                    isCompleted = done, confirmedSide = side.takeUnless { done })
            }
            return true
        }
        override suspend fun unconfirmSide(setId: Long, side: SetSide): Boolean {
            changeSet(setId) { it.copy(isCompleted = false, confirmedSide = side.other.takeIf { _ -> it.isCompleted }) }
            return true
        }
        override suspend fun saveSetAndSetCompleted(setId: Long, values: SetValues, completed: Boolean) {
            completionCalls++
            checkGate?.await()
            check(!failWrites)
            checkedValues = values
            changeSet(setId) { it.copy(weightKg = values.weightKg, reps = values.reps,
                durationSeconds = values.durationSeconds, isCompleted = completed) }
        }
        fun changeSet(id: Long, transform: (SessionSet) -> SessionSet) {
            draft.value = draft.value?.let { session -> session.copy(exercises = session.exercises.map { ex ->
                ex.copy(sets = ex.sets.map { if (it.id == id) transform(it) else it })
            }) }
        }
        override suspend fun addSet(sessionExerciseId: Long) = Unit
        override suspend fun removeSet(setId: Long): Boolean {
            draft.value = draft.value!!.copy(exercises = draft.value!!.exercises.map { ex -> ex.copy(sets = ex.sets.filterNot { it.id == setId }) })
            return true
        }
        override suspend fun skipRest(sessionId: Long) { draft.value = draft.value?.copy(restTimer = null) }
        var lastFinishPartial: Boolean? = null
        var lastFinishDuration: Long? = null
        override suspend fun deleteCompletedSession(sessionId: Long): Boolean = error("Não utilizado")
        override suspend fun setSessionPartial(sessionId: Long, partial: Boolean): Boolean = error("Não utilizado")
        override suspend fun updateCompletedSessionTimes(sessionId: Long, startedAt: java.time.Instant, finishedAt: java.time.Instant): Boolean = error("Não utilizado")
        override suspend fun updateCompletedSet(setId: Long, values: com.loggym.domain.logic.SetValues): Boolean = error("Não utilizado")
        override suspend fun addCompletedSet(sessionExerciseId: Long): Long? = error("Não utilizado")
        override suspend fun removeCompletedSet(setId: Long): Boolean = error("Não utilizado")
        override suspend fun finishSession(sessionId: Long, partial: Boolean, durationSeconds: Long?): FinishSessionResult {
            check(!failFinish) { "Falha de finalização" }
            lastFinishPartial = partial; lastFinishDuration = durationSeconds
            draft.value = null
            return FinishSessionResult.Finished
        }
        override suspend fun discardSession(sessionId: Long): Boolean { draft.value = null; return true }
    }
}
