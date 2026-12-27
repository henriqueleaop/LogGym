package com.loggym.ui.plans

import androidx.lifecycle.SavedStateHandle
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.loggym.domain.model.Equipment
import com.loggym.ui.exercises.picker.choose
import com.loggym.ui.exercises.picker.target
import com.loggym.MainDispatcherRule
import com.loggym.awaitFirst
import com.loggym.data.local.LogGymDatabase
import com.loggym.data.local.fixedClock
import com.loggym.data.local.inMemoryDatabase
import com.loggym.data.repository.ExerciseRepositoryImpl
import com.loggym.data.repository.PlanRepositoryImpl
import com.loggym.domain.model.InputRules
import com.loggym.domain.model.Plan
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PlanEditorViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var database: LogGymDatabase
    private lateinit var plans: PlanRepositoryImpl
    private lateinit var viewModel: PlanEditorViewModel
    private var planId = 0L

    @Before
    fun setUp() = runTest {
        database = inMemoryDatabase()
        plans = PlanRepositoryImpl(database, database.planDao(), database.exerciseDao(), fixedClock)
        planId = plans.createPlan("Meu plano")
        viewModel = PlanEditorViewModel(
            SavedStateHandle(mapOf("planId" to planId)),
            plans,
            ExerciseRepositoryImpl(database, database.exerciseDao()),
        )
    }

    @After
    fun tearDown() = database.close()

    @Test
    fun `divisao sem nome e recusada e com nome e adicionada - RF-40 e RF-41`() = runTest {
        viewModel.openAddWorkout()
        viewModel.saveWorkoutName()
        assertTrue((viewModel.dialog.value as PlanEditorDialog.WorkoutName).showBlankError)

        viewModel.onWorkoutNameChange("Push")
        viewModel.saveWorkoutName()

        assertEquals(listOf("Push"), awaitPlan { it.workouts.isNotEmpty() }.workouts.map { it.name })
        viewModel.dialog.awaitFirst { it == null }
    }

    /** S18: nome e cor só são gravados ao salvar; cancelar não muda nada. */
    @Test
    fun `lapis edita nome e cor da divisao juntos`() = runTest {
        plans.addWorkout(planId, "A")
        val workout = awaitPlan { it.workouts.isNotEmpty() }.workouts.single()
        val first = com.loggym.domain.model.WorkoutColors.palette[0]
        assertEquals(first, workout.color) // UX-FB-25: já nasce com a primeira cor livre

        viewModel.openRenameWorkout(workout)
        viewModel.onWorkoutColorChange(0x0781B3)
        viewModel.onWorkoutNameChange("Outro")
        viewModel.dismissDialog()
        assertEquals("A" to first, awaitPlan { true }.workouts.single().let { it.name to it.color })

        viewModel.openRenameWorkout(workout)
        viewModel.onWorkoutColorChange(0x0781B3)
        viewModel.onWorkoutNameChange("Treino A")
        viewModel.saveWorkoutName()
        val saved = awaitPlan { it.workouts.single().name == "Treino A" }.workouts.single()
        assertEquals(0x0781B3, saved.color)
        viewModel.dialog.awaitFirst { it == null }

        // Cor personalizada; valor fora do RGB é ignorado.
        viewModel.openRenameWorkout(saved)
        assertEquals(0x0781B3, (viewModel.dialog.value as PlanEditorDialog.WorkoutName).color)
        viewModel.onWorkoutColorChange(0x1000000)
        viewModel.onWorkoutColorChange(-1)
        assertEquals(0x0781B3, (viewModel.dialog.value as PlanEditorDialog.WorkoutName).color)
        viewModel.onWorkoutColorChange(0x123456)
        viewModel.saveWorkoutName()
        assertEquals(0x123456, awaitPlan { it.workouts.single().color == 0x123456 }.workouts.single().color)
        viewModel.dialog.awaitFirst { it == null }

        // A segunda divisão recebe a próxima cor livre, e a grade oferece as cores do plano.
        plans.addWorkout(planId, "B")
        val both = awaitPlan { it.workouts.size == 2 }.workouts
        assertEquals(first, both[1].color)
        viewModel.openRenameWorkout(both[1])
        assertEquals(listOf(0x123456, first), (viewModel.dialog.value as PlanEditorDialog.WorkoutName).planColors)
    }

    @Test
    fun `renomear plano e divisao - RF-25 e RF-42`() = runTest {
        plans.addWorkout(planId, "A")
        val workout = awaitPlan { it.workouts.isNotEmpty() }.workouts.single()

        viewModel.openRenamePlan()
        viewModel.onPlanNameChange("ABC")
        viewModel.saveRenamePlan()
        awaitPlan { it.name == "ABC" }
        viewModel.openRenameWorkout(workout)
        viewModel.onWorkoutNameChange("Treino A")
        viewModel.saveWorkoutName()

        val plan = awaitPlan { it.name == "ABC" && it.workouts.single().name == "Treino A" }
        assertEquals("ABC", plan.name)
    }

    @Test
    fun `configuracao comeca no padrao e exige valores validos - RF-49 e RF-143`() = runTest {
        val workout = workoutWithLibraryLoaded("Push")
        val supino = viewModel.library.value.exercises.first { it.name == "Supino reto com barra" }

        viewModel.openPickExercise(workout)
        viewModel.picker.choose(supino, viewModel.library.value)
        fun selection() = viewModel.picker.state.value!!.selection!!
        assertEquals(InputRules.DEFAULT_TARGET, (selection().target.validate() as TargetFormResult.Valid).target)

        viewModel.picker.target { it.copy(sets = "") }
        viewModel.confirmPick()
        assertEquals(TargetFormError.MISSING_SETS, selection().targetError)
    }

    @Test
    fun `adicionar exercicio com o padrao escolhido pelo usuario - RF-46 e RF-143`() = runTest {
        val workout = workoutWithLibraryLoaded("Push")
        val supino = viewModel.library.value.exercises.first { it.name == "Supino reto com barra" }

        viewModel.openPickExercise(workout)
        viewModel.picker.choose(supino, viewModel.library.value)
        viewModel.picker.target { it.withDefault() }
        viewModel.confirmPick()

        val added = awaitPlan { plan -> plan.workouts.single().exercises.isNotEmpty() }.workouts.single().exercises.single()
        assertEquals(supino.id, added.exercise.id)
        assertEquals(InputRules.DEFAULT_TARGET, added.target)
    }

    @Test
    fun `editar a configuracao de um exercicio da divisao - RF-49 a RF-57`() = runTest {
        val workout = workoutWithLibraryLoaded("Push")
        plans.addExerciseToWorkout(workout.id, viewModel.library.value.exercises.first().id, InputRules.DEFAULT_TARGET)
        val item = awaitPlan { it.workouts.single().exercises.isNotEmpty() }.workouts.single().exercises.single()

        viewModel.openEditTarget(workout, item)
        viewModel.updateTargetForm { it.copy(sets = "4", repMin = "6", repMax = "10").adjustRest(+6) }
        viewModel.saveTarget()

        val updated = awaitPlan { it.workouts.single().exercises.single().target.targetSets == 4 }
        val target = updated.workouts.single().exercises.single().target
        assertEquals(4, target.targetSets)
        assertEquals(6..10, (target as com.loggym.domain.model.ExerciseTarget.Repetitions).repMin..target.repMax)
        assertEquals(180L, target.rest.seconds)
    }

    @Test
    fun `reordenar divisoes e exercicios - RF-44 e RF-48`() = runTest {
        plans.addWorkout(planId, "A")
        plans.addWorkout(planId, "B")
        val (first, second) = viewModel.library.awaitFirst { it.exercises.size >= 2 }.exercises
        val loaded = awaitPlan { it.workouts.size == 2 }
        plans.addExerciseToWorkout(loaded.workouts[0].id, first.id, InputRules.DEFAULT_TARGET)
        plans.addExerciseToWorkout(loaded.workouts[0].id, second.id, InputRules.DEFAULT_TARGET)
        val withExercises = awaitPlan { it.workouts[0].exercises.size == 2 }

        viewModel.moveWorkout(withExercises.workouts[1], -1)
        val reordered = awaitPlan { it.workouts.map { w -> w.name } == listOf("B", "A") }
        val workoutA = reordered.workouts[1]
        viewModel.moveExercise(workoutA, workoutA.exercises[0], +1)

        val final = awaitPlan { it.workouts[1].exercises.map { e -> e.exercise.id } == listOf(second.id, first.id) }
        assertEquals(listOf("B", "A"), final.workouts.map { it.name })
    }

    /** UX-FB-26: o destaque da divisão movida só existe depois de gravar a nova ordem. */
    @Test
    fun `mover divisao avisa a nova posicao so depois de gravar - UX-FB-26`() = runTest {
        listOf("A", "B", "C").forEach { plans.addWorkout(planId, it) }
        val loaded = awaitPlan { it.workouts.size == 3 }
        assertNull(viewModel.movedWorkout.value)

        viewModel.moveWorkout(loaded.workouts[0], +1)
        val moved = viewModel.movedWorkout.awaitFirst { it != null }!!
        assertEquals(loaded.workouts[0].id to 2, moved.id to moved.position)
        assertEquals(listOf("B", "A", "C"), awaitPlan { it.workouts[1].name == "A" }.workouts.map { it.name })
        viewModel.movedWorkoutShown(moved.serial - 1)
        assertEquals(moved, viewModel.movedWorkout.value)
        viewModel.movedWorkoutShown(moved.serial)
        assertNull(viewModel.movedWorkout.value)

        // Primeira divisão para cima não muda nada nem avisa.
        viewModel.moveWorkout(awaitPlan { true }.workouts[0], -1)
        viewModel.busy.awaitFirst { !it }
        assertNull(viewModel.movedWorkout.value)

        val failing = object : com.loggym.domain.repository.PlanRepository by plans {
            override suspend fun reorderWorkouts(orderedWorkoutIds: List<Long>) = error("falha simulada")
        }
        val vm = PlanEditorViewModel(SavedStateHandle(mapOf("planId" to planId)), failing,
            ExerciseRepositoryImpl(database, database.exerciseDao()))
        val plan = (vm.uiState.awaitFirst { it is PlanEditorUiState.Loaded } as PlanEditorUiState.Loaded).plan
        vm.moveWorkout(plan.workouts[0], +1)
        vm.operationFailed.awaitFirst { it }
        assertNull(vm.movedWorkout.value)
    }

    @Test
    fun `arrastar aplica a ordem final dos exercicios e ignora listas incoerentes`() = runTest {
        plans.addWorkout(planId, "A")
        val exercises = viewModel.library.awaitFirst { it.exercises.size >= 3 }.exercises.take(3)
        val workoutId = awaitPlan { it.workouts.size == 1 }.workouts[0].id
        exercises.forEach { plans.addExerciseToWorkout(workoutId, it.id, InputRules.DEFAULT_TARGET) }
        val items = awaitPlan { it.workouts[0].exercises.size == 3 }.workouts[0].exercises

        viewModel.reorderExercises(workoutId, listOf(items[0].id, 999L, items[1].id))
        viewModel.reorderExercises(workoutId, listOf(items[2].id, items[0].id, items[1].id))

        val final = awaitPlan { it.workouts[0].exercises.first().id == items[2].id }
        assertEquals(listOf(items[2].id, items[0].id, items[1].id), final.workouts[0].exercises.map { it.id })
    }

    @Test
    fun `remover exercicio e excluir divisao com confirmacao - RF-43 e RF-47`() = runTest {
        val workout = workoutWithLibraryLoaded("Push")
        plans.addExerciseToWorkout(workout.id, viewModel.library.value.exercises.first().id, InputRules.DEFAULT_TARGET)
        val item = awaitPlan { it.workouts.single().exercises.isNotEmpty() }.workouts.single().exercises.single()

        viewModel.removeExercise(item)
        awaitPlan { it.workouts.single().exercises.isEmpty() }

        viewModel.requestDeleteWorkout(workout)
        viewModel.confirmDeleteWorkout()
        awaitPlan { it.workouts.isEmpty() }
        assertNull(viewModel.dialog.awaitFirst { it == null })
    }

    @Test
    fun `plano excluido fora do editor vira NotFound`() = runTest {
        viewModel.uiState.awaitFirst { it is PlanEditorUiState.Loaded }

        plans.deletePlan(planId)

        viewModel.uiState.awaitFirst { it == PlanEditorUiState.NotFound }
    }

    @Test
    fun `mover respeita os limites da lista`() {
        assertEquals(listOf("b", "a", "c"), listOf("a", "b", "c").moved(0, +1))
        assertNull(listOf("a", "b").moved(0, -1))
        assertNull(listOf("a", "b").moved(1, +1))
    }

    private suspend fun awaitPlan(predicate: (Plan) -> Boolean): Plan {
        // Uma emissão Room pode chegar antes do término da operação de escrita.
        // A próxima ação deve aguardar a liberação da proteção contra duplicidade.
        viewModel.busy.awaitFirst { !it }
        return (viewModel.uiState.awaitFirst { (it as? PlanEditorUiState.Loaded)?.plan?.let(predicate) == true }
            as PlanEditorUiState.Loaded).plan
    }

    @Test fun `cadastro cancelado preserva busca e posicao e salvar nao adiciona ao plano`() = runTest {
        val workout = workoutWithLibraryLoaded("A")
        val picker = viewModel.picker
        viewModel.openPickExercise(workout)
        picker.onQuery("busca anterior")
        picker.rememberPosition(4, 20)
        viewModel.suspendPicker()
        assertTrue(picker.state.value!!.suspended)
        viewModel.resumePicker(null)
        assertEquals("busca anterior" to false, picker.state.value!!.let { it.query to it.suspended })
        assertEquals(4 to 20, picker.index to picker.offset)
        viewModel.suspendPicker()
        val id = (ExerciseRepositoryImpl(database, database.exerciseDao()).createCustom(
            com.loggym.domain.repository.ExerciseDraft("Novo exercício S4")) as com.loggym.domain.repository.SaveExerciseResult.Saved).exerciseId
        viewModel.resumePicker(id)
        val library = viewModel.library.awaitFirst { list -> list.exercises.any { it.id == id } }
        val pick = picker.state.awaitFirst { it?.selection != null }!!
        val options = library.options(pick.selection!!.baseKey)!!
        assertEquals(id, options.resolve(pick.selection!!.form(options)).existing!!.id)
        assertEquals(workout.id, pick.contextId)
        assertTrue(awaitPlan { it.workouts.isNotEmpty() }.workouts.single().exercises.isEmpty())
    }

    /** UX-FB-30: a variação nova nasce junto com o exercício do plano; cancelar não deixa nada gravado. */
    @Test fun `variacao nova entra na divisao e trocar variacao mantem posicao e meta`() = runTest {
        val workout = workoutWithLibraryLoaded("A")
        val before = database.exerciseDao().getAll().size
        fun pick(query: String) = viewModel.library.value.let { viewModel.picker.pick(it.search(query, null, com.loggym.domain.model.MuscleHierarchy.NATIVE).first(), it) }
        viewModel.openPickExercise(workout); pick("rosca martelo")
        val options = viewModel.library.value.options("rosca_de_biceps")!!
        viewModel.picker.change { it.copy(equipment = Equipment.KETTLEBELL.key, execution = com.loggym.domain.logic.Execution.ALTERNATING).aligned(options) }
        viewModel.picker.close()
        assertEquals(before, database.exerciseDao().getAll().size)
        viewModel.openPickExercise(workout); pick("rosca martelo")
        viewModel.picker.change { it.copy(equipment = Equipment.KETTLEBELL.key, execution = com.loggym.domain.logic.Execution.ALTERNATING).aligned(options) }
        viewModel.picker.target { it.withDefault() }
        viewModel.confirmPick()
        val first = awaitPlan { it.workouts.single().exercises.size == 1 }.workouts.single()
        val item = first.exercises.single()
        assertEquals("Rosca martelo alternada com kettlebell" to false, item.exercise.let { it.name to it.inLibrary })
        assertNull(viewModel.picker.state.value)

        viewModel.library.awaitFirst { list -> list.exercises.any { it.id == item.exercise.id } }
        viewModel.openReplaceVariation(first, item)
        viewModel.picker.change { it.copy(execution = com.loggym.domain.logic.Execution.BILATERAL, save = true).aligned(options) }
        viewModel.confirmPick()
        val swapped = awaitPlan { it.workouts.single().exercises.single().exercise.id != item.exercise.id }.workouts.single().exercises.single()
        assertEquals(listOf(item.id, item.target, true), listOf(swapped.id, swapped.target, swapped.exercise.inLibrary))
    }

    @Test
    fun `focusWorkoutId e nulo por padrao e preservado quando informado na rota`() {
        assertNull(viewModel.focusWorkoutId)
        val focused = PlanEditorViewModel(
            SavedStateHandle(mapOf("planId" to planId, "focusWorkoutId" to 42L)),
            plans,
            ExerciseRepositoryImpl(database, database.exerciseDao()),
        )
        assertEquals(42L, focused.focusWorkoutId)
    }

    @Test
    fun `alterar mesma divisao com rascunho ativo pergunta e aplica somente com confirmacao - UX-FB-05`() = runTest {
        val prefs = com.loggym.FakeUserPreferences()
        val sessions = com.loggym.data.repository.SessionRepositoryImpl(
            database = database,
            sessionDao = database.sessionDao(),
            planDao = database.planDao(),
            clock = fixedClock,
            preferences = prefs,
        )
        val exercisesRepo = ExerciseRepositoryImpl(database, database.exerciseDao())
        val syncedVm = PlanEditorViewModel(
            savedStateHandle = SavedStateHandle(mapOf("planId" to planId)),
            planRepository = plans,
            exerciseRepository = exercisesRepo,
            sessionRepository = sessions,
        )
        plans.setActivePlan(planId)
        val workoutAId = plans.addWorkout(planId, "Push")
        val workoutBId = plans.addWorkout(planId, "Pull")
        val lib = syncedVm.library.awaitFirst { it.exercises.size >= 3 }.exercises
        val ex1 = lib[0]
        val ex2 = lib[1]
        val ex3 = lib[2]
        plans.addExerciseToWorkout(workoutAId, ex1.id, InputRules.DEFAULT_TARGET)
        plans.addExerciseToWorkout(workoutAId, ex2.id, InputRules.DEFAULT_TARGET)

        // Inicia rascunho da divisão Push (workoutAId).
        val started = sessions.startSession(workoutAId) as com.loggym.domain.model.StartSessionResult.Started
        val initialDraft = sessions.observeDraft().awaitFirst { it != null }!!
        // Conclui 1 série de ex1 no rascunho para validar preservação.
        sessions.saveSetAndSetCompleted(
            initialDraft.exercises[0].sets[0].id,
            com.loggym.domain.logic.SetValues(40.0, 10),
            true,
        )

        val loaded = (syncedVm.uiState.awaitFirst {
            (it as? PlanEditorUiState.Loaded)?.plan?.workouts?.size == 2
        } as PlanEditorUiState.Loaded).plan
        val workoutA = loaded.workouts.first { it.id == workoutAId }
        val workoutB = loaded.workouts.first { it.id == workoutBId }

        suspend fun awaitApplyPrompt(): PlanEditorDialog.ApplyToDraft {
            val prompt = syncedVm.dialog.awaitFirst { it is PlanEditorDialog.ApplyToDraft } as PlanEditorDialog.ApplyToDraft
            syncedVm.busy.awaitFirst { !it }
            return prompt
        }

        suspend fun awaitDialogClosed() {
            syncedVm.dialog.awaitFirst { it == null }
            syncedVm.busy.awaitFirst { !it }
        }

        // 1) Alteração em OUTRA divisão (Pull) NÃO exibe prompt de sincronização.
        syncedVm.openRenameWorkout(workoutB)
        syncedVm.onWorkoutNameChange("Costas")
        syncedVm.saveWorkoutName()
        syncedVm.busy.awaitFirst { !it }
        assertNull(syncedVm.dialog.value)
        assertEquals("Push", sessions.observeDraft().awaitFirst { it != null }!!.workoutName)

        // 2) Adicionar exercício em Push pergunta -> "Só no plano" mantém rascunho inalterado.
        syncedVm.openPickExercise(workoutA)
        syncedVm.picker.choose(ex3, syncedVm.library.value)
        syncedVm.picker.target { it.withDefault() }
        syncedVm.confirmPick()
        val addPrompt = awaitApplyPrompt()
        assertTrue(addPrompt.change is DraftSyncChange.AddExercise)
        assertEquals(started.sessionId, addPrompt.sessionId)
        syncedVm.dismissDialog() // "Só no plano"
        assertEquals(2, sessions.observeDraft().awaitFirst { it != null }!!.exercises.size)

        // 3) Editar meta de ex1 em Push pergunta -> "Aplicar ao treino" atualiza mantendo série concluída.
        val updatedPlan = (syncedVm.uiState.awaitFirst {
            (it as? PlanEditorUiState.Loaded)?.plan?.workouts?.first { w -> w.id == workoutAId }?.exercises?.size == 3
        } as PlanEditorUiState.Loaded).plan
        val updatedWorkoutA = updatedPlan.workouts.first { it.id == workoutAId }
        val itemEx1 = updatedWorkoutA.exercises.first { it.exercise.id == ex1.id }
        syncedVm.openEditTarget(updatedWorkoutA, itemEx1)
        syncedVm.updateTargetForm { it.copy(sets = "4", repMin = "6", repMax = "10") }
        syncedVm.saveTarget()
        val updatePrompt = awaitApplyPrompt()
        assertTrue(updatePrompt.change is DraftSyncChange.UpdateExerciseTarget)
        syncedVm.confirmApplyToDraft()
        awaitDialogClosed()
        val draftAfterUpdate = sessions.observeDraft().awaitFirst { it != null && it.exercises[0].target.targetSets == 4 }!!
        assertEquals(4, draftAfterUpdate.exercises[0].sets.size)
        assertTrue(draftAfterUpdate.exercises[0].sets[0].isCompleted)

        // 4) Reordenar exercícios em Push pergunta -> "Aplicar ao treino" reordena rascunho.
        val planForReorder = (syncedVm.uiState.awaitFirst {
            (it as? PlanEditorUiState.Loaded)?.plan?.workouts?.first { w -> w.id == workoutAId }?.exercises?.size == 3
        } as PlanEditorUiState.Loaded).plan
        val itemsForReorder = planForReorder.workouts.first { it.id == workoutAId }.exercises
        assertTrue(syncedVm.reorderExercises(workoutAId, listOf(itemsForReorder[1].id, itemsForReorder[0].id, itemsForReorder[2].id)))
        val reorderPrompt = awaitApplyPrompt()
        assertTrue(reorderPrompt.change is DraftSyncChange.ReorderExercises)
        syncedVm.confirmApplyToDraft()
        awaitDialogClosed()
        val draftAfterReorder = sessions.observeDraft().awaitFirst { it != null && it.exercises[0].exerciseId == ex2.id }!!
        assertEquals(listOf(ex2.id, ex1.id), draftAfterReorder.exercises.map { it.exerciseId })

        // 5) Renomear Push pergunta -> "Aplicar ao treino" renomeia rascunho.
        syncedVm.openRenameWorkout(planForReorder.workouts.first { it.id == workoutAId })
        syncedVm.onWorkoutNameChange("Empurrar")
        syncedVm.saveWorkoutName()
        val renamePrompt = awaitApplyPrompt()
        assertEquals(DraftSyncChange.RenameWorkout("Empurrar"), renamePrompt.change)
        syncedVm.confirmApplyToDraft()
        awaitDialogClosed()
        assertEquals("Empurrar", sessions.observeDraft().awaitFirst { it != null && it.workoutName == "Empurrar" }!!.workoutName)

        // 6) Remover ex1 pergunta informando séries concluídas -> "Aplicar ao treino" remove do rascunho.
        val planForRemove = (syncedVm.uiState.awaitFirst {
            (it as? PlanEditorUiState.Loaded)?.plan?.workouts?.first { w -> w.id == workoutAId }?.name == "Empurrar"
        } as PlanEditorUiState.Loaded).plan
        val ex1ToRemove = planForRemove.workouts.first { it.id == workoutAId }.exercises.first { it.exercise.id == ex1.id }
        syncedVm.removeExercise(ex1ToRemove)
        val removePrompt = awaitApplyPrompt()
        val removeChange = removePrompt.change as DraftSyncChange.RemoveExercise
        assertEquals(ex1.id, removeChange.exerciseId)
        assertEquals(1, removeChange.completedSetsCount)
        syncedVm.confirmApplyToDraft()
        awaitDialogClosed()
        val draftAfterRemove = sessions.observeDraft().awaitFirst { it != null && it.exercises.size == 1 }!!
        assertEquals(listOf(ex2.id), draftAfterRemove.exercises.map { it.exerciseId })
    }

    @Test
    fun `trocar exercicio mantem posicao e meta e oferece a troca no rascunho - UX-FB-17`() = runTest {
        val sessions = com.loggym.data.repository.SessionRepositoryImpl(database, database.sessionDao(), database.planDao(),
            fixedClock, com.loggym.FakeUserPreferences())
        val vm = PlanEditorViewModel(SavedStateHandle(mapOf("planId" to planId)), plans,
            ExerciseRepositoryImpl(database, database.exerciseDao()), sessionRepository = sessions)
        plans.setActivePlan(planId)
        val workoutId = plans.addWorkout(planId, "Push")
        val library = vm.library.awaitFirst { it.exercises.size > 10 }.exercises
        val (first, second, third) = library.filter { it.trackingType == com.loggym.domain.model.TrackingType.WEIGHT_REPS }
        val timed = library.first { it.trackingType == com.loggym.domain.model.TrackingType.TIME }
        plans.addExerciseToWorkout(workoutId, first.id, InputRules.DEFAULT_TARGET)
        plans.addExerciseToWorkout(workoutId, second.id, InputRules.DEFAULT_TARGET)
        sessions.startSession(workoutId)
        suspend fun workout(done: (List<Long>) -> Boolean) = (vm.uiState.awaitFirst { state ->
            (state as? PlanEditorUiState.Loaded)?.plan?.workouts?.singleOrNull()?.exercises?.map { it.exercise.id }?.let(done) == true
        } as PlanEditorUiState.Loaded).plan.workouts.single()

        val before = workout { it.size == 2 }
        vm.openReplaceExercise(before, before.exercises[0])
        vm.picker.choose(third, vm.library.value)
        vm.confirmPick()
        val prompt = vm.dialog.awaitFirst { it is PlanEditorDialog.ApplyToDraft } as PlanEditorDialog.ApplyToDraft
        vm.busy.awaitFirst { !it }
        assertEquals(first.name, (prompt.change as DraftSyncChange.ReplaceExercise).previousName)
        val swapped = workout { it.first() == third.id }
        assertEquals(listOf(third.id, second.id), swapped.exercises.map { it.exercise.id })
        assertEquals(InputRules.DEFAULT_TARGET, swapped.exercises[0].target)
        // Só o plano mudou até confirmar.
        assertEquals(listOf(first.id, second.id), sessions.observeDraft().awaitFirst { it != null }!!.exercises.map { it.exerciseId })
        vm.confirmApplyToDraft()
        vm.dialog.awaitFirst { it == null }
        vm.busy.awaitFirst { !it }
        assertEquals(listOf(third.id, second.id), sessions.observeDraft().awaitFirst { it != null }!!.exercises.map { it.exerciseId })

        // Tipo diferente: pede nova meta antes de trocar; cancelar não altera o plano.
        vm.openReplaceExercise(swapped, swapped.exercises[1])
        vm.picker.choose(timed, vm.library.value)
        vm.picker.target { it.copy(sets = "") }
        vm.confirmPick()
        assertEquals(TargetFormError.MISSING_SETS, vm.picker.state.value!!.selection!!.targetError)
        vm.picker.close()
        assertEquals(second.id, workout { it.size == 2 }.exercises[1].exercise.id)
        vm.openReplaceExercise(swapped, swapped.exercises[1])
        vm.picker.choose(timed, vm.library.value)
        vm.picker.target { it.copy(sets = "2", durationSeconds = "40") }
        vm.confirmPick()
        val timedItem = workout { it[1] == timed.id }.exercises[1]
        assertEquals(40, timedItem.target.durationSeconds)
    }

    private suspend fun workoutWithLibraryLoaded(name: String) = run {
        plans.addWorkout(planId, name)
        viewModel.library.awaitFirst { it.exercises.isNotEmpty() }
        awaitPlan { it.workouts.isNotEmpty() }.workouts.single()
    }

    /** UX-FB-32. */
    @Test
    fun `mover entre divisoes recusa repetido com aviso e pergunta sobre o treino em andamento`() = runTest {
        val sessions = com.loggym.data.repository.SessionRepositoryImpl(database, database.sessionDao(), database.planDao(),
            fixedClock, com.loggym.FakeUserPreferences())
        val vm = PlanEditorViewModel(SavedStateHandle(mapOf("planId" to planId)), plans,
            ExerciseRepositoryImpl(database, database.exerciseDao()), sessionRepository = sessions)
        // Como a tela aberta: sem observador, o estado pode recarregar entre duas ações.
        backgroundScope.launch(kotlinx.coroutines.Dispatchers.Unconfined) { vm.uiState.collect {} }
        plans.setActivePlan(planId)
        val push = plans.addWorkout(planId, "Push")
        val pull = plans.addWorkout(planId, "Pull")
        val (first, second, third) = vm.library.awaitFirst { it.exercises.size > 10 }.exercises.filter { it.trackingType == com.loggym.domain.model.TrackingType.WEIGHT_REPS }
        listOf(first, second).forEach { plans.addExerciseToWorkout(push, it.id, InputRules.DEFAULT_TARGET) }
        listOf(second, third).forEach { plans.addExerciseToWorkout(pull, it.id, InputRules.DEFAULT_TARGET) }
        sessions.startSession(push)
        val draft = sessions.observeDraft().awaitFirst { it != null }!!
        sessions.saveSetAndSetCompleted(draft.exercises[0].sets[0].id, com.loggym.domain.logic.SetValues(40.0, 10), true)
        suspend fun await(pushIds: List<Long>, pullIds: List<Long>) = (vm.uiState.awaitFirst { state ->
            (state as? PlanEditorUiState.Loaded)?.plan?.workouts?.map { w -> w.exercises.map { it.exercise.id } } == listOf(pushIds, pullIds)
        } as PlanEditorUiState.Loaded).plan.workouts

        val before = await(listOf(first.id, second.id), listOf(second.id, third.id))
        assertFalse(vm.moveExerciseToWorkout(before[0].exercises[1].id, pull, 0))
        val refused = vm.moveNotice.value!!
        assertEquals(listOf(second.name, "Pull", false), listOf(refused.exerciseName, refused.workoutName, refused.moved))
        vm.moveNoticeShown(refused.serial); assertNull(vm.moveNotice.value)
        assertFalse(vm.moveExerciseToWorkout(before[0].exercises[0].id, push, 1))
        assertFalse(vm.moveExerciseToWorkout(99_999, pull, 0))
        await(listOf(first.id, second.id), listOf(second.id, third.id))

        // Sai da divisão do treino: oferece tirar de lá, informando a série concluída. Recusar muda só o plano.
        assertTrue(vm.moveExerciseToWorkout(before[0].exercises[0].id, pull, 1))
        val removal = vm.dialog.awaitFirst { it is PlanEditorDialog.ApplyToDraft } as PlanEditorDialog.ApplyToDraft
        vm.busy.awaitFirst { !it }
        assertEquals("Push" to DraftSyncChange.RemoveExercise(first.id, first.name, 1), removal.workoutName to removal.change)
        assertNull("o arraste já mostra o resultado", vm.moveNotice.value)
        val moved = await(listOf(second.id), listOf(second.id, first.id, third.id))
        vm.dismissDialog()
        assertEquals(2, sessions.observeDraft().awaitFirst { it != null }!!.exercises.size)

        // Entra na divisão do treino pelo menu: oferece incluir e avisa onde ficou.
        val entering = moved[1].exercises[2]
        vm.openMoveExercise(moved[1], entering)
        assertEquals(PlanEditorDialog.MoveExercise(entering, pull), vm.dialog.value)
        vm.confirmMoveExercise(push)
        val addition = vm.dialog.awaitFirst { it is PlanEditorDialog.ApplyToDraft } as PlanEditorDialog.ApplyToDraft
        vm.busy.awaitFirst { !it }
        assertEquals(DraftSyncChange.AddExercise(third.id, third.name, InputRules.DEFAULT_TARGET), addition.change)
        assertEquals(listOf(third.name, "Push", true), vm.moveNotice.value!!.let { listOf(it.exerciseName, it.workoutName, it.moved) })
        vm.confirmApplyToDraft()
        assertEquals(listOf(first.id, second.id, third.id),
            sessions.observeDraft().awaitFirst { it?.exercises?.size == 3 }!!.exercises.map { it.exerciseId })
        val back = await(listOf(second.id, third.id), listOf(second.id, first.id))

        // Já está no treino com a mesma meta: não há o que perguntar.
        vm.busy.awaitFirst { !it }
        assertTrue(vm.moveExerciseToWorkout(back[1].exercises[1].id, push, 0))
        await(listOf(first.id, second.id, third.id), listOf(second.id))
        vm.busy.awaitFirst { !it }
        assertNull(vm.dialog.value)
    }

    @Test
    fun `falha ao mover mostra o erro e mantem o plano`() = runTest {
        val broken = object : com.loggym.domain.repository.PlanRepository by plans {
            override suspend fun moveExerciseToWorkout(workoutExerciseId: Long, workoutId: Long, position: Int): Unit = throw java.io.IOException("disco")
        }
        val vm = PlanEditorViewModel(SavedStateHandle(mapOf("planId" to planId)), broken, ExerciseRepositoryImpl(database, database.exerciseDao()))
        val push = plans.addWorkout(planId, "Push"); val pull = plans.addWorkout(planId, "Pull")
        val exercise = vm.library.awaitFirst { it.exercises.isNotEmpty() }.exercises.first()
        plans.addExerciseToWorkout(push, exercise.id, InputRules.DEFAULT_TARGET)
        val state = vm.uiState.awaitFirst { (it as? PlanEditorUiState.Loaded)?.plan?.workouts?.firstOrNull()?.exercises?.size == 1 } as PlanEditorUiState.Loaded
        vm.openMoveExercise(state.plan.workouts[0], state.plan.workouts[0].exercises[0])
        vm.confirmMoveExercise(pull)
        vm.operationFailed.awaitFirst { it }
        assertNull(vm.moveNotice.value)
        assertEquals(state, vm.uiState.value)
    }
}
