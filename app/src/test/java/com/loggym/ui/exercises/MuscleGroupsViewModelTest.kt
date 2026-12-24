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
            override suspend fun create(name: String, parent: MuscleGroupId?) = if (fail) throw java.io.IOException() else groups.create(name, parent)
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
        vm.onNameChange("Core")
        val restored = model(state, flaky)
        restored.form.awaitFirst { it?.name == "Core" && it.canSave }
        restored.save(); restored.operationFailed.awaitFirst { it }; restored.busy.awaitFirst { !it }
        assertEquals("Core", restored.form.value!!.name)
        fail = false
        restored.save(); restored.form.awaitFirst { it == null }
        assertEquals(listOf("Core"), restored.uiState.awaitFirst { it.custom.isNotEmpty() }.custom.map { it.name })
    }

    @Test fun `faz parte de oferece so grupos principais, sobrevive a recriacao e trava quem tem subgrupos`() = runTest {
        val core = (groups.create("Core") as SaveMuscleGroupResult.Saved).id
        val state = SavedStateHandle()
        val vm = model(state)
        vm.uiState.awaitFirst { it.custom.size == 1 }
        vm.openCreate()
        assertEquals(MuscleGroup.roots + core, vm.form.awaitFirst { it != null }!!.parents)
        vm.onNameChange("Oblíquos"); vm.onParentChange(core)
        val restored = model(state)
        assertEquals(core, restored.form.awaitFirst { it?.name == "Oblíquos" && it.canSave }!!.parent)
        // O principal escolhido deixa de valer: não salva até a pessoa escolher outro.
        groups.setArchived(core, true)
        assertFalse(restored.form.awaitFirst { it?.hasInvalidParent == true }!!.canSave)
        groups.setArchived(core, false)
        restored.form.awaitFirst { it?.canSave == true }
        restored.save(); restored.form.awaitFirst { it == null }; restored.busy.awaitFirst { !it }
        val listed = restored.uiState.awaitFirst { it.custom.size == 2 }
        assertEquals(core, listed.custom.single { it.name == "Oblíquos" }.parent)
        restored.openEdit(listed.custom.single { it.id == core })
        assertTrue(restored.form.awaitFirst { it?.id == core }!!.parents.isEmpty())
        restored.closeForm()
        restored.requestDelete(listed.custom.single { it.id == core })
        assertEquals(MuscleGroupDialog.Delete(listed.custom.single { it.id == core }, listOf(listed.custom.single { it.name == "Oblíquos" })),
            restored.dialog.awaitFirst { it != null })
        assertEquals(listOf("Lombar", "Parte superior das costas"), listed.native.single { it.name == "Costas" }.subgroups.drop(1))
    }

    @Test fun `exclusao com subgrupos refaz o aviso quando a lista ou o uso muda`() = runTest {
        val core = (groups.create("Core") as SaveMuscleGroupResult.Saved).id
        groups.create("Oblíquos", core)
        val vm = model()
        suspend fun names() = (vm.dialog.value as? MuscleGroupDialog.Delete)?.subgroups?.map { it.name }
        vm.requestDelete(vm.uiState.awaitFirst { it.custom.size == 2 }.custom.single { it.id == core })
        vm.dialog.awaitFirst { it != null }; vm.busy.awaitFirst { !it }
        assertEquals(listOf("Oblíquos"), names())
        val deep = (groups.create("Abdômen profundo", core) as SaveMuscleGroupResult.Saved).id
        vm.confirmDelete()
        vm.dialog.awaitFirst { (it as? MuscleGroupDialog.Delete)?.subgroups?.size == 2 }; vm.busy.awaitFirst { !it }
        assertEquals(listOf("Abdômen profundo", "Oblíquos"), names())
        val exercises = ExerciseRepositoryImpl(db, db.exerciseDao(), coordinator)
        val used = (exercises.createCustom(ExerciseDraft("Vácuo", MuscleParticipations.of(deep))) as SaveExerciseResult.Saved).exerciseId
        vm.confirmDelete()
        assertEquals(listOf(deep), (vm.dialog.awaitFirst { it is MuscleGroupDialog.InUse } as MuscleGroupDialog.InUse).used.map { it.id })
        vm.busy.awaitFirst { !it }
        vm.dismissDialog(); exercises.deleteCustom(used)
        vm.requestDelete(vm.uiState.value.custom.single { it.id == core })
        vm.dialog.awaitFirst { it is MuscleGroupDialog.Delete }; vm.busy.awaitFirst { !it }
        vm.confirmDelete()
        assertTrue(vm.uiState.awaitFirst { it.custom.isEmpty() }.custom.isEmpty())
        assertNull(vm.dialog.awaitFirst { it == null })
    }

    @Test fun `grupo em uso oferece arquivar, e quem passa a ser usado durante a confirmacao nao e excluido`() = runTest {
        val id = (groups.create("Core") as SaveMuscleGroupResult.Saved).id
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
