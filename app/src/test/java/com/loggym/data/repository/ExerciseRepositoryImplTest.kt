package com.loggym.data.repository

import com.loggym.domain.model.MuscleParticipations
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.loggym.data.local.LogGymDatabase
import com.loggym.data.local.inMemoryDatabase
import com.loggym.domain.model.MuscleGroup
import com.loggym.domain.model.NativeField
import com.loggym.domain.repository.ExerciseDraft
import com.loggym.domain.repository.SaveExerciseResult
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ExerciseRepositoryImplTest {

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
    fun `cria personalizado com nome limpo, grupos e descricao - RF-13 e RF-130`() = runTest {
        val result = repository.createCustom(
            ExerciseDraft("  Remada   articulada ", MuscleParticipations.of(MuscleGroup.BACK, MuscleGroup.BICEPS), "  Peito apoiado  "),
        )

        val id = (result as SaveExerciseResult.Saved).exerciseId
        val saved = repository.observeAll().first().single { it.id == id }
        assertEquals("Remada articulada", saved.name)
        assertEquals(setOf(MuscleGroup.BACK, MuscleGroup.BICEPS), saved.muscleGroups)
        assertEquals("Peito apoiado", saved.description)
        assertTrue(saved.isCustom)
    }

    @Test
    fun `a lista vem em ordem alfabetica sem deslocar acentos nem maiusculas - UX-FB-61`() = runTest {
        val names = listOf("Zzz remada", "Água na boca", "agachamento da casa", "Épico", "Elevação da casa")
        names.forEach { repository.createCustom(ExerciseDraft(it)) }
        assertEquals(listOf("agachamento da casa", "Água na boca", "Elevação da casa", "Épico", "Zzz remada"), repository.observeAll().first().map { it.name }.filter { it in names })
    }

    @Test
    fun `nome em branco e recusado - RF-14`() = runTest {
        assertEquals(SaveExerciseResult.BlankName, repository.createCustom(ExerciseDraft("   ")))
    }

    @Test
    fun `nome igual a um nativo e recusado ignorando maiusculas e espacos - RF-132`() = runTest {
        val result = repository.createCustom(ExerciseDraft("  SUPINO reto   com barra"))

        assertEquals(SaveExerciseResult.DuplicateName, result)
    }

    @Test
    fun `nome igual a outro personalizado e recusado - RF-132`() = runTest {
        repository.createCustom(ExerciseDraft("Remada articulada"))
        val other = repository.createCustom(ExerciseDraft("Outro exercício")) as SaveExerciseResult.Saved

        assertEquals(SaveExerciseResult.DuplicateName, repository.createCustom(ExerciseDraft("remada articulada")))
        assertEquals(
            SaveExerciseResult.DuplicateName,
            repository.update(other.exerciseId, ExerciseDraft("Remada Articulada")),
        )
    }

    @Test
    fun `editar mantendo o proprio nome e permitido`() = runTest {
        val id = (repository.createCustom(ExerciseDraft("Remada articulada")) as SaveExerciseResult.Saved).exerciseId

        val result = repository.update(id, ExerciseDraft("remada articulada", MuscleParticipations.of(MuscleGroup.BACK)))

        assertEquals(SaveExerciseResult.Saved(id), result)
    }

    private suspend fun native(key: String) = database.exerciseDao().getByNativeKeys(listOf(key)).single()
    private fun draftOf(e: com.loggym.data.local.entity.ExerciseEntity) =
        ExerciseDraft(e.name, e.muscles, e.description, e.trackingType, e.isUnilateral, e.equipment, e.isAlternating)

    /** UX-FB-21: marca exatamente o que mudou, acumula entre edições e não troca identidade nem tipo. */
    @Test
    fun `editar nativo marca so os campos alterados`() = runTest {
        val before = native("puxada_frontal"); val draft = draftOf(before)
        suspend fun overridesAfter(edited: ExerciseDraft): Set<NativeField> {
            assertEquals(SaveExerciseResult.Saved(before.id), repository.update(before.id, edited))
            return native("puxada_frontal").also { assertEquals(before.id, it.id); assertEquals(false, it.isCustom) }.overrides.also {
                database.exerciseDao().update(before)
            }
        }
        val back = MuscleGroup.LATS; val biceps = MuscleGroup.BICEPS
        val factors = before.muscles.factors
        assertEquals(emptySet<NativeField>(), overridesAfter(draft))
        assertEquals(setOf(NativeField.NAME), overridesAfter(draft.copy(name = "Outra puxada")))
        assertEquals(setOf(NativeField.DESCRIPTION), overridesAfter(draft.copy(description = " ")))
        assertEquals(setOf(NativeField.EQUIPMENT), overridesAfter(draft.copy(equipment = null)))
        assertEquals(setOf(NativeField.EXECUTION), overridesAfter(draft.copy(isAlternating = true)))
        assertEquals(setOf(NativeField.MUSCLES), overridesAfter(draft.copy(muscles = MuscleParticipations(factors + (biceps to 30), back))))
        assertEquals(setOf(NativeField.MUSCLES, NativeField.CLASSIFICATION), overridesAfter(draft.copy(muscles = MuscleParticipations(factors, biceps))))
        assertEquals(setOf(NativeField.MUSCLES, NativeField.CLASSIFICATION), overridesAfter(draft.copy(muscles = MuscleParticipations(factors + (MuscleGroup.ABS to 0), back))))

        repository.update(before.id, draft.copy(name = "Outra puxada"))
        repository.update(before.id, draftOf(native("puxada_frontal")).copy(equipment = null))
        // Voltar ao valor original à mão não desmarca: só "Restaurar padrão original".
        repository.update(before.id, draftOf(native("puxada_frontal")).copy(name = before.name))
        assertEquals(before.copy(equipment = null, overrides = setOf(NativeField.NAME, NativeField.EQUIPMENT)), native("puxada_frontal"))
        assertEquals(SaveExerciseResult.NotEditable, repository.update(before.id, draft.copy(trackingType = com.loggym.domain.model.TrackingType.TIME)))
        assertEquals(SaveExerciseResult.DuplicateName, repository.update(before.id, draft.copy(name = "STIFF COM BARRA")))
        assertEquals(false, repository.deleteCustom(before.id))
    }

    @Test
    fun `restaurar nativo volta ao catalogo e preserva observacao e preenchimento`() = runTest {
        val before = native("puxada_frontal")
        repository.updateUserNote(before.id, "Banco 3"); repository.updatePrefillOverride(before.id, false)
        repository.update(before.id, ExerciseDraft("Minha puxada", MuscleParticipations.of(MuscleGroup.ABS), null, isUnilateral = true))
        val taken = (repository.createCustom(ExerciseDraft(before.name.lowercase())) as SaveExerciseResult.Saved).exerciseId
        assertEquals(SaveExerciseResult.DuplicateName, repository.restoreNative(before.id))
        assertEquals("Minha puxada", native("puxada_frontal").name)
        assertEquals(SaveExerciseResult.NotEditable, repository.restoreNative(taken))
        repository.deleteCustom(taken)
        assertEquals(SaveExerciseResult.Saved(before.id), repository.restoreNative(before.id))
        assertEquals(before.copy(userNote = "Banco 3", prefillOverride = false), native("puxada_frontal"))
    }

    /** RF da navegação: só mudar grupos ou principal tira a variação do filtro da família. */
    @Test
    fun `classificacao de navegacao segue o principal so quando ele ou os grupos mudam`() = runTest {
        val before = native("puxada_frontal"); val draft = draftOf(before)
        suspend fun browse() = repository.observeAll().first().single { it.id == before.id }.browseGroup
        val family = browse()
        repository.update(before.id, draft.copy(muscles = MuscleParticipations(before.muscles.factors.mapValues { 10 }, before.muscles.primary)))
        assertEquals(family, browse())
        repository.update(before.id, draft.copy(muscles = MuscleParticipations.of(MuscleGroup.BICEPS)))
        assertEquals(MuscleGroup.BICEPS, browse())
        repository.restoreNative(before.id)
        assertEquals(family, browse())
    }

    @Test
    fun `observacao vale para nativos e branco remove - RF-133`() = runTest {
        val native = database.exerciseDao().getByNativeKeys(listOf("stiff")).single()

        repository.updateUserNote(native.id, " Banco 3, pegada pronada ")
        assertEquals("Banco 3, pegada pronada", database.exerciseDao().getById(native.id)?.userNote)

        repository.updateUserNote(native.id, "   ")
        assertNull(database.exerciseDao().getById(native.id)?.userNote)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `observacao acima de 80 caracteres e recusada - RF-133`() = runTest {
        val native = database.exerciseDao().getByNativeKeys(listOf("stiff")).single()

        repository.updateUserNote(native.id, "x".repeat(81))
    }

    /** UX-FB-42: a observação do pai vale para nativo e personalizado, some com texto em branco e sai junto com o pai. */
    @Test
    fun `observacao do exercicio pai e gravada trocada e apagada`() = runTest {
        suspend fun note(key: String) = repository.observeBases().first().single { it.key == key }.note
        repository.updateBaseNote("supino", "  banco no furo 4 "); assertEquals("banco no furo 4", note("supino"))
        repository.updateBaseNote("supino", "furo 5"); assertEquals("furo 5", note("supino")); assertNull(note("leg_press"))
        repository.updateBaseNote("supino", "   "); assertNull(note("supino"))
        assertEquals(80, "x".repeat(80).also { repository.updateBaseNote("supino", it) }.let { note("supino")!!.length })
        com.loggym.assertRejects<IllegalArgumentException>("A observação tem no máximo") { kotlinx.coroutines.runBlocking { repository.updateBaseNote("supino", "x".repeat(81)) } }
        com.loggym.assertRejects<IllegalArgumentException>("Exercício pai inexistente") { kotlinx.coroutines.runBlocking { repository.updateBaseNote("base:nada", "n") } }

        val id = (repository.createCustom(ExerciseDraft("Meu pai", newBaseName = "Meu pai")) as SaveExerciseResult.Saved).exerciseId
        val key = database.exerciseDao().getById(id)!!.baseKey
        repository.updateBaseNote(key, "minha"); assertEquals("minha", note(key))
        repository.deleteCustom(id)
        assertNull(database.exerciseDao().getBaseNote(key)); assertEquals(80, note("supino")!!.length)
    }

    @Test
    fun `observacao da variacao vem do cadastro e nulo mantem a atual`() = runTest {
        val id = (repository.createCustom(ExerciseDraft("Com nota", note = " pegada larga ")) as SaveExerciseResult.Saved).exerciseId
        suspend fun note() = database.exerciseDao().getById(id)!!.userNote
        assertEquals("pegada larga", note())
        repository.update(id, ExerciseDraft("Com nota 2")); assertEquals("pegada larga", note())
        repository.update(id, ExerciseDraft("Com nota 2", note = "")); assertNull(note())
        // Observação não é uma alteração do cadastro de um nativo.
        val native = database.exerciseDao().getAll().first { !it.isCustom }
        repository.update(native.id, draftOf(native).copy(note = "n"))
        assertEquals("n" to emptySet<NativeField>(), database.exerciseDao().getById(native.id)!!.let { it.userNote to it.overrides })
    }

    /** Detalhes da máquina são identidade: outra carga é outro exercício, com outro histórico. */
    @Test
    fun `maquina de placas e de anilhas sao variacoes diferentes`() = runTest {
        val draft = com.loggym.domain.model.VariationDraft("leg_press", com.loggym.domain.model.VariationType(null, "Do canto"), com.loggym.domain.model.Equipment.MACHINE_PLATES, note = "n")
        val store = VariationStore(database)
        val plates = store.resolve(com.loggym.domain.model.ExerciseChoice.New(draft))!!
        val stack = store.resolve(com.loggym.domain.model.ExerciseChoice.New(draft.copy(equipment = com.loggym.domain.model.Equipment.MACHINE_STACK)))!!
        assertTrue(plates.id != stack.id && plates.name != stack.name)
        assertEquals("n", plates.userNote)
        assertEquals(plates.id, store.resolve(com.loggym.domain.model.ExerciseChoice.New(draft.copy(note = "outra")))!!.id)
        assertEquals("a existente mantém a observação", "n", database.exerciseDao().getById(plates.id)!!.userNote)
    }
}
