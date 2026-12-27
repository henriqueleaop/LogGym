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

    @Test fun `observacao do pai respeita o limite e fecha a janela`() = runTest {
        viewModel.uiState.awaitFirst { !it.isLoading }
        viewModel.openBaseNote(); viewModel.onNoteChange("x".repeat(InputRules.USER_NOTE_MAX_LENGTH + 5)); viewModel.saveNote()
        viewModel.dialog.awaitFirst { it == null }
        val state = viewModel.uiState.awaitFirst { it.base?.note != null }
        assertEquals("x".repeat(InputRules.USER_NOTE_MAX_LENGTH), state.base!!.note); assertEquals(true, state.saved.all { it.userNote == null })
    }
}
