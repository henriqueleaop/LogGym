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
        assertEquals(setOf("library-query", "library-group", "library-filter"), restoredHandle.keys())
    }

    /** UX-FB-49: ordem e recortes se combinam, sobrevivem ao processo e saem juntos, menos a ordem. */
    @Test
    fun `ordem e filtros combinam uso e equipamento`() = runTest {
        database.close()
        database = inMemoryDatabase(full = false)
        repository = ExerciseRepositoryImpl(database, database.exerciseDao())
        val plans = PlanRepositoryImpl(database, database.planDao(), database.exerciseDao(), fixedClock)
        val now = java.time.Instant.parse("2026-01-01T12:00:00Z")
        suspend fun train(key: String, day: Long, times: Int) {
            val native = com.loggym.data.seed.NativeExercises.byKey.getValue(key)
            val id = (repository.createCustom(ExerciseDraft(native.name, native.muscles, equipment = native.equipment, baseKey = native.catalog.parentKey,
                type = native.catalog.type, traits = native.traits)) as SaveExerciseResult.Saved).exerciseId
            repeat(times) { i ->
                val clock = java.time.Clock.fixed(now.plus(java.time.Duration.ofDays(day - i)), java.time.ZoneOffset.UTC)
                val sessions = com.loggym.data.repository.SessionRepositoryImpl(database, database.sessionDao(), database.planDao(), clock, com.loggym.FakeUserPreferences())
                val plan = plans.createPlan("P$key$i"); plans.setActivePlan(plan); val workout = plans.addWorkout(plan, "A")
                plans.addExerciseToWorkout(workout, id, InputRules.DEFAULT_TARGET); sessions.startSession(workout)
                val draft = sessions.observeDraft().first()!!
                sessions.saveSetAndSetCompleted(draft.exercises[0].sets[0].id, com.loggym.domain.logic.SetValues(40.0 + i, 8), true)
                sessions.saveSetAndSetCompleted(draft.exercises[0].sets[1].id, com.loggym.domain.logic.SetValues(40.0 + i, 10), true)
                sessions.finishSession(draft.id)
            }
        }
        train("supino_reto", day = 10, times = 3); train("puxada_frontal", day = 20, times = 1)
        repository.createCustom(ExerciseDraft("Zancudo", equipment = com.loggym.domain.model.Equipment.BAND))
        // A última carga é a melhor série do treino mais recente, não o recorde.
        val training = repository.observeTraining().first().values.sortedBy { it.last }
        assertEquals(listOf(3, 1), training.map { it.workouts })
        assertEquals(com.loggym.domain.model.LastSet(40.0, 10), training[0].best)

        val handle = SavedStateHandle()
        val viewModel = ExerciseLibraryViewModel(repository, handle, com.loggym.FakeMuscleGroups())
        suspend fun names(filter: LibraryFilter): List<String> { viewModel.onFilterChange(filter); return viewModel.uiState.awaitFirst { !it.isLoading && it.filter == filter }.matches.map { it.base.name } }
        val all = names(LibraryFilter())
        assertEquals("Abdominal", all.first())
        assertEquals(listOf("Puxada", "Supino", "Abdominal"), names(LibraryFilter(LibrarySort.RECENT)).take(3))
        assertEquals(listOf("Supino", "Puxada", "Abdominal"), names(LibraryFilter(LibrarySort.MOST_TRAINED)).take(3))
        assertEquals(listOf("Puxada", "Supino"), names(LibraryFilter(uses = setOf(LibraryUse.TRAINED))))
        assertEquals(listOf("Puxada", "Supino", "Zancudo"), names(LibraryFilter(uses = setOf(LibraryUse.SAVED))))
        assertEquals(listOf("Zancudo"), names(LibraryFilter(uses = setOf(LibraryUse.MINE))))
        assertTrue(names(LibraryFilter(uses = setOf(LibraryUse.TRAINED, LibraryUse.MINE))).isEmpty())
        // UX-FB-60: cada pai do catálogo é composto ou isolado; o criado pela pessoa não entra em nenhum dos dois.
        val compound = names(LibraryFilter(uses = setOf(LibraryUse.COMPOUND))); val isolated = names(LibraryFilter(uses = setOf(LibraryUse.ISOLATED)))
        assertTrue("Supino" in compound && "Puxada" in compound && "Rosca" in isolated && "Cadeira extensora" in isolated)
        assertEquals(all.toSet() - "Zancudo", (compound + isolated).toSet()); assertTrue(compound.none { it in isolated })
        assertEquals(setOf(LibraryUse.SAVED, LibraryUse.ISOLATED), LibraryFilter(uses = setOf(LibraryUse.SAVED, LibraryUse.COMPOUND)).toggled(LibraryUse.ISOLATED).uses)
        assertEquals(listOf("Puxada", "Supino"), names(LibraryFilter(uses = setOf(LibraryUse.TRAINED, LibraryUse.COMPOUND))))
        val band = names(LibraryFilter(equipment = com.loggym.domain.model.Equipment.BAND))
        assertTrue("Zancudo" in band && band.size < all.size)
        // Agrupado, cada recorte vale para a própria variação, e um pai sem nenhuma que sirva some.
        suspend fun groups(filter: LibraryFilter, query: String = ""): List<Pair<String, List<String>>> {
            viewModel.onQueryChange(query); viewModel.onFilterChange(filter)
            return viewModel.uiState.awaitFirst { !it.isLoading && it.filter == filter && it.query == query }.groups.map { (base, own) -> base.name to own.map { it.name } }
        }
        val inclined = com.loggym.data.seed.NativeExercises.byKey.getValue("supino_inclinado_halteres")
        repository.createCustom(ExerciseDraft(inclined.name, inclined.muscles, equipment = inclined.equipment, baseKey = "supino", type = inclined.catalog.type, traits = inclined.traits))
        val grouped = LibraryFilter(byVariation = true)
        viewModel.uiState.awaitFirst { state -> state.library.exercises.size == 4 }
        assertEquals(listOf("Puxada" to listOf("Puxada frontal"), "Supino" to listOf("Supino reto com barra", inclined.name), "Zancudo" to listOf("Zancudo")), groups(grouped))
        assertEquals(listOf("Puxada" to listOf("Puxada frontal"), "Supino" to listOf("Supino reto com barra")), groups(grouped.copy(uses = setOf(LibraryUse.TRAINED))))
        assertEquals(listOf("Supino" to listOf(inclined.name)), groups(grouped.copy(equipment = inclined.equipment!!.family)))
        assertEquals(listOf("Supino" to listOf("Supino reto com barra", inclined.name)), groups(grouped, "supino"))
        assertEquals(listOf("Supino" to listOf(inclined.name)), groups(grouped, "supino inclinado"))
        assertTrue(groups(grouped, "stiff").isEmpty()); groups(LibraryFilter())
        val last = LibraryFilter(LibrarySort.RECENT, setOf(LibraryUse.TRAINED), byVariation = true); names(last)
        val restored = ExerciseLibraryViewModel(repository, SavedStateHandle(handle.keys().associateWith { handle.get<Any?>(it) }), com.loggym.FakeMuscleGroups())
        assertEquals(last, restored.uiState.awaitFirst { !it.isLoading }.filter)
        viewModel.onQueryChange("supino"); viewModel.uiState.awaitFirst { !it.isLoading && it.query == "supino" }
        viewModel.clearFilters()
        assertEquals(all.size, viewModel.uiState.awaitFirst { !it.isLoading && !it.isFiltered && it.query.isEmpty() }.matches.size)
        assertEquals(LibraryFilter(LibrarySort.RECENT, byVariation = true), viewModel.uiState.value.filter)
    }

    /** O filtro por subgrupo não depende de a pessoa já ter salvo alguma variação. */
    @Test
    fun `subgrupo acha os pais pelas variacoes comuns do catalogo`() = runTest {
        database.close()
        database = inMemoryDatabase(full = false)
        repository = ExerciseRepositoryImpl(database, database.exerciseDao())
        val viewModel = ExerciseLibraryViewModel(repository, SavedStateHandle(), com.loggym.FakeMuscleGroups())
        assertTrue(viewModel.uiState.awaitFirst { !it.isLoading }.usedGroups.containsAll(listOf(MuscleGroup.LATS, MuscleGroup.RHOMBOIDS)))
        viewModel.onGroupFilterChange(MuscleGroup.LATS)
        val found = viewModel.uiState.awaitFirst { !it.isLoading && it.groupFilter == MuscleGroup.LATS }.matches.map { it.base.name }
        assertTrue(found.toString(), "Puxada" in found && "Supino" !in found && "Encolhimento" !in found)
    }

    /** UX-FB-30: a biblioteca só tem pais; um personalizado aparece pelo pai dele e um retirado, só para quem o usa. */
    @Test
    fun `biblioteca lista os 38 pais e os do usuario`() = runTest {
        // A biblioteca de teste guarda exercícios de 21 pais retirados: continuam visíveis para quem os tem.
        val withRetired = ExerciseLibraryViewModel(repository, SavedStateHandle(), com.loggym.FakeMuscleGroups()).uiState.awaitFirst { !it.isLoading }.matches
        assertEquals(21, withRetired.count { it.base.isRetired })
        database.close()
        database = inMemoryDatabase(full = false)
        repository = ExerciseRepositoryImpl(database, database.exerciseDao())
        val viewModel = ExerciseLibraryViewModel(repository, SavedStateHandle(), com.loggym.FakeMuscleGroups())
        val before = viewModel.uiState.awaitFirst { !it.isLoading }.matches
        assertEquals(38, before.size)
        assertTrue(before.none { it.base.isRetired })
        repository.createCustom(ExerciseDraft("Remada da casa", com.loggym.domain.model.MuscleParticipations.of(MuscleGroup.BACK)))
        val after = viewModel.uiState.awaitFirst { it.matches.size == 39 }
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
