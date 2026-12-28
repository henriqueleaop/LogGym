package com.loggym.ui.exercises

import androidx.lifecycle.SavedStateHandle
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.loggym.MainDispatcherRule
import com.loggym.awaitFirst
import com.loggym.data.local.LogGymDatabase
import com.loggym.data.local.inMemoryDatabase
import com.loggym.data.repository.ExerciseRepositoryImpl
import com.loggym.domain.model.InputRules
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** A observação do pai e a da variação usam a mesma janela; a da variação volta aos detalhes dela. */
@RunWith(AndroidJUnit4::class)
class ExerciseBaseViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    private lateinit var database: LogGymDatabase
    private lateinit var viewModel: ExerciseBaseViewModel

    @Before fun setUp() {
        database = inMemoryDatabase()
        viewModel = ExerciseBaseViewModel(SavedStateHandle(mapOf("baseKey" to "supino")), ExerciseRepositoryImpl(database, database.exerciseDao()))
    }

    @After fun tearDown() = database.close()

    @Test fun `observacao da variacao grava nela e volta aos detalhes`() = runTest {
        val exercise = viewModel.uiState.awaitFirst { !it.isLoading }.saved.first()
        viewModel.openDetails(exercise); viewModel.openNote(exercise); viewModel.onNoteChange("  furo 3 "); viewModel.saveNote()
        viewModel.dialog.awaitFirst { it == ExerciseDialog.Details(exercise.id) }
        val state = viewModel.uiState.awaitFirst { it.find(exercise.id)?.userNote != null }
        assertEquals("furo 3", state.find(exercise.id)!!.userNote); assertNull(state.base!!.note)
        // Cancelar não grava, e abrir de novo parte do que está gravado.
        viewModel.openNote(state.find(exercise.id)!!); viewModel.onNoteChange("outra"); viewModel.dismissDialog()
        assertEquals(ExerciseDialog.Details(exercise.id), viewModel.dialog.value)
        viewModel.openNote(state.find(exercise.id)!!)
        assertEquals(ExerciseDialog.Note(exercise.id, "furo 3", "furo 3"), viewModel.dialog.value)
        // Apagar vale mesmo com outro texto digitado e também volta aos detalhes.
        viewModel.onNoteChange("outra"); viewModel.deleteNote()
        viewModel.dialog.awaitFirst { it == ExerciseDialog.Details(exercise.id) }
        viewModel.uiState.awaitFirst { it.find(exercise.id)?.userNote == null }
        viewModel.dismissDialog(); assertNull(viewModel.dialog.value)
    }

    /** Pela lista por variação, a tela abre nos detalhes da tocada; depois de fechada, não reabre sozinha. */
    @Test fun `variacao tocada na lista ja abre nos detalhes`() {
        val state = SavedStateHandle(mapOf("baseKey" to "supino", "exerciseId" to 7L)); val repository = ExerciseRepositoryImpl(database, database.exerciseDao())
        assertEquals(ExerciseDialog.Details(7), ExerciseBaseViewModel(state, repository).dialog.value)
        assertNull(ExerciseBaseViewModel(state, repository).dialog.value)
    }

    /** UX-FB-49: salvar uma combinação comum guarda o nativo, igual ao catálogo, e ela sai das sugestões. */
    @Test fun `variacao comum salva vira a nativa e sai da lista`() = runTest {
        database.close(); database = inMemoryDatabase(full = false)
        viewModel = ExerciseBaseViewModel(SavedStateHandle(mapOf("baseKey" to "remada")), ExerciseRepositoryImpl(database, database.exerciseDao()))
        val before = viewModel.uiState.awaitFirst { !it.isLoading }
        val variation = before.common.first { it.nativeKey == "remada_baixa_supinada_na_polia" }
        viewModel.saveCommon(variation)
        val after = viewModel.uiState.awaitFirst { it.saved.isNotEmpty() }
        assertEquals(before.common - variation, after.common)
        val row = database.exerciseDao().getById(after.saved.single().id)!!
        assertEquals(listOf(variation.nativeKey, false, emptySet<Any>(), true), listOf(row.nativeKey, row.isCustom, row.overrides, row.inLibrary))
    }

    @Test fun `observacao do pai respeita o limite e fecha a janela`() = runTest {
        viewModel.uiState.awaitFirst { !it.isLoading }
        viewModel.openBaseNote(); viewModel.onNoteChange("x".repeat(InputRules.USER_NOTE_MAX_LENGTH + 5)); viewModel.saveNote()
        viewModel.dialog.awaitFirst { it == null }
        val state = viewModel.uiState.awaitFirst { it.base?.note != null }
        assertEquals("x".repeat(InputRules.USER_NOTE_MAX_LENGTH), state.base!!.note); assertEquals(true, state.saved.all { it.userNote == null })
    }
}
