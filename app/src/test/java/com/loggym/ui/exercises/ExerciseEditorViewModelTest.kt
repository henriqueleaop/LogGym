package com.loggym.ui.exercises

import androidx.lifecycle.SavedStateHandle
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.loggym.MainDispatcherRule
import com.loggym.awaitFirst
import com.loggym.data.local.*
import com.loggym.data.repository.ExerciseRepositoryImpl
import com.loggym.domain.model.MuscleGroup
import com.loggym.domain.model.TrackingType
import com.loggym.domain.repository.*
import kotlinx.coroutines.test.runTest
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ExerciseEditorViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    private lateinit var db: LogGymDatabase
    @Before fun setup() { db = inMemoryDatabase() }
    @After fun close() { db.close() }
    @Test fun formSurvivesRecreationAndFailureThenCreatesOnlyOnce() = runTest {
        val state = SavedStateHandle()
        val repository = ExerciseRepositoryImpl(db, db.exerciseDao())
        var fail = true
        val flaky = object : ExerciseRepository by repository {
            override suspend fun createCustom(draft: ExerciseDraft): SaveExerciseResult {
                if (fail) throw java.io.IOException()
                return repository.createCustom(draft)
            }
        }
        val initial = ExerciseEditorViewModel(state, flaky)
        initial.update { it.copy(name = "Prancha S4", description = "Descrição", trackingType = TrackingType.TIME) }
        val vm = ExerciseEditorViewModel(state, flaky)
        assertEquals(initial.editor.value, vm.editor.value)
        vm.save()
        vm.failed.awaitFirst { it }
        vm.busy.awaitFirst { !it }
        assertEquals("Prancha S4", vm.editor.value.name)
        fail = false
        vm.save()
        val id = vm.savedId.awaitFirst { it != null }
        vm.busy.awaitFirst { !it }
        vm.save()
        assertEquals(id, ExerciseEditorViewModel(state, flaky).savedId.value)
        assertEquals(1, repository.observeAll().awaitFirst { list -> list.any { it.name == "Prancha S4" } }.count { it.name == "Prancha S4" })
    }

    @Test
    fun `criar exercicio valido persiste grupos musculares e retorna id - RF-13`() = runTest {
        val repository = ExerciseRepositoryImpl(db, db.exerciseDao())
        val vm = ExerciseEditorViewModel(SavedStateHandle(), repository)

        vm.update { it.copy(name = "Remada articulada", muscleGroups = setOf(MuscleGroup.BACK)) }
        vm.save()

        val id = vm.savedId.awaitFirst { it != null }
        val created = repository.observeAll()
            .awaitFirst { list -> list.any { it.id == id } }
            .single { it.id == id }
        assertTrue(created.isCustom)
        assertEquals("Remada articulada", created.name)
        assertEquals(setOf(MuscleGroup.BACK), created.muscleGroups)
    }

    @Test
    fun `nome em branco ou duplicado mantem erro no formulario de criacao - RF-14 e RF-132`() = runTest {
        val repository = ExerciseRepositoryImpl(db, db.exerciseDao())
        val vm = ExerciseEditorViewModel(SavedStateHandle(), repository)

        vm.update { it.copy(name = "   ") }
        vm.save()
        assertEquals(EditorError.BLANK_NAME, vm.editor.awaitFirst { it.error != null }.error)
        assertNull(vm.savedId.value)
        // O formulário ignora edições enquanto a operação anterior está em andamento: espera terminar.
        vm.busy.awaitFirst { !it }

        vm.update { it.copy(name = "stiff") }
        vm.save()
        assertEquals(EditorError.DUPLICATE_NAME, vm.editor.awaitFirst { it.error != null }.error)
        assertNull(vm.savedId.value)
    }

    private suspend fun custom(repository: ExerciseRepository, name: String, type: TrackingType = TrackingType.WEIGHT_REPS) =
        (repository.createCustom(ExerciseDraft(name, setOf(MuscleGroup.BACK), "Original", type)) as SaveExerciseResult.Saved).exerciseId

    @Test
    fun `editar usa o mesmo formulario e grava no exercicio existente - RF-15`() = runTest {
        val repository = ExerciseRepositoryImpl(db, db.exerciseDao())
        val id = custom(repository, "Remada articulada")
        val vm = ExerciseEditorViewModel(SavedStateHandle(mapOf("exerciseId" to id)), repository)
        vm.load.awaitFirst { it == EditorLoad.READY }
        assertEquals("Remada articulada", vm.editor.value.name)
        assertEquals(setOf(MuscleGroup.BACK), vm.editor.value.muscleGroups)
        assertFalse(vm.hasChanges)

        vm.update { it.copy(name = "Remada nova", description = "Pegada neutra") }
        assertTrue(vm.hasChanges)
        vm.save()
        assertEquals(id, vm.savedId.awaitFirst { it != null })
        val all = repository.observeAll().awaitFirst { list -> list.any { it.name == "Remada nova" } }
        assertEquals("Pegada neutra", all.single { it.id == id }.description)
        assertTrue(all.none { it.name == "Remada articulada" })
    }

    @Test
    fun `alteracoes nao salvas sobrevivem a recriacao e desfazer na mao deixa de contar como alteracao`() = runTest {
        val repository = ExerciseRepositoryImpl(db, db.exerciseDao())
        val id = custom(repository, "Remada articulada")
        val handle = SavedStateHandle(mapOf("exerciseId" to id))
        ExerciseEditorViewModel(handle, repository).also { vm ->
            vm.load.awaitFirst { it == EditorLoad.READY }
            vm.update { it.copy(name = "Rascunho") }
        }
        val restored = ExerciseEditorViewModel(handle, repository)
        restored.load.awaitFirst { it == EditorLoad.READY }
        assertEquals("Rascunho", restored.editor.value.name)
        assertTrue(restored.hasChanges)
        restored.update { it.copy(name = "Remada articulada") }
        assertFalse(restored.hasChanges)
    }

    @Test
    fun `nome duplicado na edicao mantem o formulario com erro - RF-132`() = runTest {
        val repository = ExerciseRepositoryImpl(db, db.exerciseDao())
        val vm = ExerciseEditorViewModel(SavedStateHandle(mapOf("exerciseId" to custom(repository, "Remada articulada"))), repository)
        vm.load.awaitFirst { it == EditorLoad.READY }
        vm.update { it.copy(name = "stiff") }
        vm.save()
        assertEquals(EditorError.DUPLICATE_NAME, vm.editor.awaitFirst { it.error != null }.error)
        assertNull(vm.savedId.value)
    }

    @Test
    fun `nativo ou inexistente nao abre para edicao - RF-18`() = runTest {
        val repository = ExerciseRepositoryImpl(db, db.exerciseDao())
        val native = repository.observeAll().awaitFirst { it.isNotEmpty() }.first { !it.isCustom }
        for (id in listOf(native.id, 999_999L)) {
            val vm = ExerciseEditorViewModel(SavedStateHandle(mapOf("exerciseId" to id)), repository)
            vm.load.awaitFirst { it == EditorLoad.NOT_FOUND }
            vm.update { it.copy(name = "Alterado") }
            vm.save()
            assertFalse(vm.busy.value)
        }
        assertEquals(native, repository.observeAll().awaitFirst { it.isNotEmpty() }.single { it.id == native.id })
    }
}
