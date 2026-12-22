package com.loggym.ui.exercises

import androidx.lifecycle.SavedStateHandle
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.loggym.MainDispatcherRule
import com.loggym.awaitFirst
import com.loggym.data.local.LogGymDatabase
import com.loggym.data.local.inMemoryDatabase
import com.loggym.data.repository.*
import com.loggym.domain.backup.PersistenceCoordinator
import com.loggym.domain.model.*
import com.loggym.domain.repository.*
import com.loggym.nativeGroupNames
import kotlinx.coroutines.test.runTest
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MuscleGroupsViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    private lateinit var db: LogGymDatabase
    private val coordinator = PersistenceCoordinator()
    private lateinit var groups: MuscleGroupRepository
    @Before fun setup() { db = inMemoryDatabase(); groups = MuscleGroupRepositoryImpl(db, nativeGroupNames, coordinator) }
    @After fun close() { db.close() }
    private fun model(state: SavedStateHandle = SavedStateHandle(), repository: MuscleGroupRepository = groups) =
        MuscleGroupsViewModel(repository, nativeGroupNames, state, coordinator)

    @Test fun `nome e conferido ao digitar, sobrevive a recriacao e falha nao perde o texto`() = runTest {
        var fail = true
        val flaky = object : MuscleGroupRepository by groups {
            override suspend fun create(name: String) = if (fail) throw java.io.IOException() else groups.create(name)
        }
        val state = SavedStateHandle()
        val vm = model(state, flaky)
        vm.uiState.awaitFirst { !it.isLoading }
        vm.openCreate()
        assertNull(vm.form.awaitFirst { it != null }!!.error)
        mapOf(" " to GroupNameError.BLANK, "x".repeat(61) to GroupNameError.TOO_LONG, "biceps" to GroupNameError.TAKEN).forEach { (name, error) ->
            vm.onNameChange(name)
            assertEquals(error, vm.form.awaitFirst { it?.name == name && it.error != null }!!.error)
            vm.save(); assertFalse(vm.busy.value)
        }
        vm.onNameChange("Lombar")
        val restored = model(state, flaky)
        restored.form.awaitFirst { it?.name == "Lombar" && it.canSave }
        restored.save(); restored.operationFailed.awaitFirst { it }; restored.busy.awaitFirst { !it }
        assertEquals("Lombar", restored.form.value!!.name)
        fail = false
        restored.save(); restored.form.awaitFirst { it == null }
        assertEquals(listOf("Lombar"), restored.uiState.awaitFirst { it.custom.isNotEmpty() }.custom.map { it.name })
    }

    @Test fun `grupo em uso oferece arquivar, e quem passa a ser usado durante a confirmacao nao e excluido`() = runTest {
        val id = (groups.create("Lombar") as SaveMuscleGroupResult.Saved).id
        val vm = model()
        val group = vm.uiState.awaitFirst { it.custom.isNotEmpty() }.custom.single()
        vm.requestDelete(group)
        assertEquals(MuscleGroupDialog.Delete(group), vm.dialog.awaitFirst { it != null })
        vm.busy.awaitFirst { !it }
        ExerciseRepositoryImpl(db, db.exerciseDao(), coordinator).createCustom(ExerciseDraft("Extensão", MuscleParticipations.of(id)))
        vm.confirmDelete()
        assertEquals(MuscleGroupDialog.InUse(group), vm.dialog.awaitFirst { it is MuscleGroupDialog.InUse })
        vm.busy.awaitFirst { !it }
        vm.confirmArchive()
        assertTrue(vm.uiState.awaitFirst { it.custom.single().isArchived }.custom.single().isArchived)
        vm.dialog.awaitFirst { it == null }; vm.busy.awaitFirst { !it }
        vm.reactivate(vm.uiState.value.custom.single())
        vm.uiState.awaitFirst { !it.custom.single().isArchived }
    }
}
