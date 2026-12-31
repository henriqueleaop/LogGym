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
        vm.onNameChange("Oblíquos da casa"); vm.onParentChange(core)
        val restored = model(state)
        assertEquals(core, restored.form.awaitFirst { it?.name == "Oblíquos da casa" && it.canSave }!!.parent)
        // O principal escolhido deixa de valer: não salva até a pessoa escolher outro.
        groups.setArchived(core, true)
        assertFalse(restored.form.awaitFirst { it?.hasInvalidParent == true }!!.canSave)
        groups.setArchived(core, false)
        restored.form.awaitFirst { it?.canSave == true }
        restored.save(); restored.form.awaitFirst { it == null }; restored.busy.awaitFirst { !it }
        val listed = restored.uiState.awaitFirst { it.custom.size == 2 }
        assertEquals(core, listed.custom.single { it.name == "Oblíquos da casa" }.parent)
        restored.openEdit(listed.custom.single { it.id == core })
        assertTrue(restored.form.awaitFirst { it?.id == core }!!.parents.isEmpty())
        restored.closeForm()
        restored.requestDelete(listed.custom.single { it.id == core })
        assertEquals(MuscleGroupDialog.Delete(MuscleGroupDeletion(listed.custom.single { it.id == core }, listOf(listed.custom.single { it.name == "Oblíquos da casa" }))),
            restored.dialog.awaitFirst { it != null })
        assertEquals("Um grupo já dividido não aparece", listOf("Lombar", "Romboides"), listed.native.single { it.name == "Costas" }.subgroups.drop(1))
    }

    /** UX-FB-56: Abdutores não é mais oferecido, mas quem já criou um subgrupo dele pode editá-lo sem trocar de grupo. */
    @Test fun `subgrupo de abdutores continua valido e novos nao podem entrar nele`() = runTest {
        val id = (groups.create("Tensor da fáscia lata", MuscleGroup.ABDUCTORS) as SaveMuscleGroupResult.Saved).id
        val vm = model()
        val state = vm.uiState.awaitFirst { it.custom.isNotEmpty() }
        assertTrue(state.native.none { it.name == "Abdutores" }); assertTrue(state.native.any { it.name == "Braquial" })
        vm.openEdit(state.custom.single())
        // Nome, grupo e id chegam um de cada vez: espera o formulário completo.
        val form = vm.form.awaitFirst { it?.id == id && it.canSave }!!
        assertEquals(MuscleGroup.ABDUCTORS, form.parent)
        vm.closeForm(); vm.form.awaitFirst { it == null }
        vm.openCreate()
        assertFalse(MuscleGroup.ABDUCTORS in vm.form.awaitFirst { it?.id == null && it != null }!!.parents)
    }

    @Test fun `aviso com impactos permite excluir em uso e e refeito quando algo muda`() = runTest {
        val core = (groups.create("Core") as SaveMuscleGroupResult.Saved).id
        val exercises = ExerciseRepositoryImpl(db, db.exerciseDao(), coordinator)
        val used = (exercises.createCustom(ExerciseDraft("Vácuo", MuscleParticipations.of(core))) as SaveExerciseResult.Saved).exerciseId
        val vm = model()
        suspend fun shown(updated: Boolean) = (vm.dialog.awaitFirst { (it as? MuscleGroupDialog.Delete)?.isUpdated == updated } as MuscleGroupDialog.Delete)
            .deletion.also { vm.busy.awaitFirst { !it } }
        vm.requestDelete(vm.uiState.awaitFirst { it.custom.isNotEmpty() }.custom.single())
        assertEquals(listOf("Vácuo"), shown(updated = false).exercises.map { it.name })
        val deep = (groups.create("Abdômen profundo", core) as SaveMuscleGroupResult.Saved).id
        exercises.createCustom(ExerciseDraft("Giro", MuscleParticipations.of(deep)))
        vm.confirmDelete()
        val updated = shown(updated = true)
        assertEquals(listOf(deep) to listOf("Giro", "Vácuo"), updated.subgroups.map { it.id } to updated.exercises.map { it.name })
        assertEquals(2, groups.observeCustom().awaitFirst { true }.size)
        vm.confirmDelete()
        assertTrue(vm.uiState.awaitFirst { it.custom.isEmpty() }.custom.isEmpty())
        assertNull(vm.dialog.awaitFirst { it == null })
        assertEquals(MuscleParticipations.NONE, db.exerciseDao().getById(used)!!.muscles)
    }

    @Test fun `arquivar e reativar continuam disponiveis`() = runTest {
        groups.create("Core")
        val vm = model()
        vm.requestArchive(vm.uiState.awaitFirst { it.custom.isNotEmpty() }.custom.single())
        vm.confirmArchive()
        vm.uiState.awaitFirst { it.custom.single().isArchived }
        vm.dialog.awaitFirst { it == null }; vm.busy.awaitFirst { !it }
        vm.reactivate(vm.uiState.value.custom.single())
        vm.uiState.awaitFirst { !it.custom.single().isArchived }
    }
}
