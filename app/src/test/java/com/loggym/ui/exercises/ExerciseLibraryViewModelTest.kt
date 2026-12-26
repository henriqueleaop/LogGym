package com.loggym.ui.exercises

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.flow.first
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.loggym.MainDispatcherRule
import com.loggym.awaitFirst
import com.loggym.data.local.LogGymDatabase
import com.loggym.data.local.fixedClock
import com.loggym.data.local.inMemoryDatabase
import com.loggym.data.repository.ExerciseRepositoryImpl
import com.loggym.data.repository.PlanRepositoryImpl
import com.loggym.domain.model.InputRules
import com.loggym.domain.model.MuscleGroup
import com.loggym.domain.repository.ExerciseDraft
import com.loggym.domain.repository.SaveExerciseResult
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ExerciseLibraryViewModelTest {

    @Test
    fun `busca e filtro sobrevivem a um novo ViewModel sem serializar exercicios`() = runTest {
        val handle = SavedStateHandle()
        val first = ExerciseLibraryViewModel(repository, handle, com.loggym.FakeMuscleGroups())
        first.onQueryChange("supino")
        first.onGroupFilterChange(MuscleGroup.CHEST)
        val expected = first.uiState.awaitFirst { !it.isLoading && it.query == "supino" && it.groupFilter == MuscleGroup.CHEST }
        assertEquals("Supino", expected.matches.first().base.name)
        val restoredHandle = SavedStateHandle(handle.keys().associateWith { handle.get<Any?>(it) })
        val restored = ExerciseLibraryViewModel(repository, restoredHandle, com.loggym.FakeMuscleGroups())
            .uiState.awaitFirst { !it.isLoading && it.query == "supino" && it.groupFilter == MuscleGroup.CHEST }
        assertEquals(expected.matches, restored.matches)
        assertEquals(setOf("library-query", "library-group"), restoredHandle.keys())
    }

    /** O filtro por subgrupo não depende de a pessoa já ter salvo alguma variação. */
    @Test
    fun `subgrupo acha os pais pelas variacoes comuns do catalogo`() = runTest {
        database.close()
        database = inMemoryDatabase(full = false)
        repository = ExerciseRepositoryImpl(database, database.exerciseDao())
        val viewModel = ExerciseLibraryViewModel(repository, SavedStateHandle(), com.loggym.FakeMuscleGroups())
        assertTrue(viewModel.uiState.awaitFirst { !it.isLoading }.usedGroups.containsAll(listOf(MuscleGroup.LATS, MuscleGroup.UPPER_BACK)))
        viewModel.onGroupFilterChange(MuscleGroup.LATS)
        val found = viewModel.uiState.awaitFirst { !it.isLoading && it.groupFilter == MuscleGroup.LATS }.matches.map { it.base.name }
        assertTrue(found.toString(), "Puxada" in found && "Supino" !in found && "Encolhimento" !in found)
    }

    /** UX-FB-30: a biblioteca só tem pais; um personalizado aparece pelo pai dele e um retirado, só para quem o usa. */
    @Test
    fun `biblioteca lista os 48 pais e os do usuario`() = runTest {
        // A biblioteca de teste guarda exercícios de 17 pais retirados: continuam visíveis para quem os tem.
        val withRetired = ExerciseLibraryViewModel(repository, SavedStateHandle(), com.loggym.FakeMuscleGroups()).uiState.awaitFirst { !it.isLoading }.matches
        assertEquals(17, withRetired.count { it.base.isRetired })
        database.close()
        database = inMemoryDatabase(full = false)
        repository = ExerciseRepositoryImpl(database, database.exerciseDao())
        val viewModel = ExerciseLibraryViewModel(repository, SavedStateHandle(), com.loggym.FakeMuscleGroups())
        val before = viewModel.uiState.awaitFirst { !it.isLoading }.matches
        assertEquals(48, before.size)
        assertTrue(before.none { it.base.isRetired })
        repository.createCustom(ExerciseDraft("Remada da casa", com.loggym.domain.model.MuscleParticipations.of(MuscleGroup.BACK)))
        val after = viewModel.uiState.awaitFirst { it.matches.size == 49 }
        assertEquals("Remada da casa", after.matches.single { it.base.isCustom }.base.name)
        val names = after.matches.map { it.base.name }
        assertEquals(names.sortedWith(java.text.Collator.getInstance(java.util.Locale.forLanguageTag("pt-BR"))), names)
    }

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var database: LogGymDatabase
    private lateinit var repository: ExerciseRepositoryImpl

    @Before
    fun setUp() {
        database = inMemoryDatabase()
        repository = ExerciseRepositoryImpl(database, database.exerciseDao())
    }

    @After
    fun tearDown() = database.close()

    @Test
    fun `nativos nao abrem exclusao - RF-19`() = runTest {
        val viewModel = base("supino")
        val native = viewModel.uiState.awaitFirst { it.saved.isNotEmpty() }.saved.first { !it.isCustom }

        viewModel.requestDelete(native)

        assertNull(viewModel.dialog.value)
    }

    @Test
    fun `exclusao avisa quantas divisoes usam o exercicio - RF-21`() = runTest {
        val plans = PlanRepositoryImpl(database, database.planDao(), database.exerciseDao(), fixedClock)
        val id = (repository.createCustom(ExerciseDraft("Remada articulada")) as SaveExerciseResult.Saved).exerciseId
        val planId = plans.createPlan("Plano")
        plans.addExerciseToWorkout(plans.addWorkout(planId, "A"), id, InputRules.DEFAULT_TARGET)
        plans.addExerciseToWorkout(plans.addWorkout(planId, "B"), id, InputRules.DEFAULT_TARGET)
        val key = repository.observeAll().first().single { it.id == id }.baseKey
        val viewModel = base(key)
        val custom = viewModel.uiState.awaitFirst { it.saved.isNotEmpty() }.saved.single()

        viewModel.requestDelete(custom)
        val confirm = viewModel.dialog.awaitFirst { it is ExerciseDialog.ConfirmDelete }
        assertEquals(2, (confirm as ExerciseDialog.ConfirmDelete).planUsages)

        viewModel.confirmDelete()
        viewModel.dialog.awaitFirst { it == null }
        // Sem variações, o pai criado pelo usuário some junto.
        assertNull(viewModel.uiState.awaitFirst { !it.isLoading && it.base == null }.find(id))
    }

    @Test
    fun `tirar da biblioteca muda de lista e nao tira do plano nem apaga`() = runTest {
        val plans = PlanRepositoryImpl(database, database.planDao(), database.exerciseDao(), fixedClock)
        val viewModel = base("supino")
        val exercise = viewModel.uiState.awaitFirst { it.saved.isNotEmpty() }.saved.first()
        val planId = plans.createPlan("Plano")
        plans.addExerciseToWorkout(plans.addWorkout(planId, "A"), exercise.id, InputRules.DEFAULT_TARGET)
        viewModel.setInLibrary(exercise.id, false)
        val state = viewModel.uiState.awaitFirst { it.others.isNotEmpty() }
        assertEquals(exercise.copy(inLibrary = false), state.others.single())
        assertEquals(exercise.id, plans.observePlan(planId).first()!!.workouts.single().exercises.single().exercise.id)
        viewModel.busy.awaitFirst { !it }
        viewModel.setInLibrary(exercise.id, true)
        assertTrue(viewModel.uiState.awaitFirst { it.others.isEmpty() && it.saved.isNotEmpty() }.saved.any { it.id == exercise.id })
    }

    @Test
    fun `renomear pai recusa vazio e nome em uso`() = runTest {
        repository.createCustom(ExerciseDraft("Meu pai"))
        val viewModel = base(repository.observeBases().first().single { it.isCustom }.key)
        viewModel.uiState.awaitFirst { it.base != null }
        fun error() = (viewModel.dialog.value as ExerciseDialog.RenameBase).error
        viewModel.openRename()
        viewModel.onBaseNameChange("  "); viewModel.saveBaseName()
        assertEquals(ExerciseDialog.RenameBase.Error.BLANK, error())
        viewModel.onBaseNameChange("ROSCA"); viewModel.saveBaseName()
        viewModel.dialog.awaitFirst { (it as? ExerciseDialog.RenameBase)?.error == ExerciseDialog.RenameBase.Error.TAKEN }
        viewModel.busy.awaitFirst { !it }
        viewModel.onBaseNameChange("Pai novo"); viewModel.saveBaseName()
        viewModel.uiState.awaitFirst { it.base?.name == "Pai novo" }
        viewModel.dialog.awaitFirst { it == null }
    }

    private fun base(key: String) = ExerciseBaseViewModel(SavedStateHandle(mapOf("baseKey" to key)), repository)
}
