package com.loggym.data.repository

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.loggym.FakeUserPreferences
import com.loggym.assertRejects
import com.loggym.data.local.LogGymDatabase
import com.loggym.data.local.NativeCatalogSync
import com.loggym.data.local.fixedClock
import com.loggym.data.local.inMemoryDatabase
import com.loggym.domain.backup.PersistenceCoordinator
import com.loggym.domain.model.*
import com.loggym.domain.repository.ExerciseDraft
import com.loggym.domain.repository.SaveExerciseResult
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Duration

/** UX-FB-30: uma combinação é uma variação, criada só quando usada ou salva, com participação e histórico próprios. */
@RunWith(AndroidJUnit4::class)
class VariationRepositoryTest {
    private val database: LogGymDatabase = inMemoryDatabase(full = false)
    private val dao = database.exerciseDao()
    private val coordinator = PersistenceCoordinator()
    private val exercises = ExerciseRepositoryImpl(database, dao, coordinator)
    private val plans = PlanRepositoryImpl(database, database.planDao(), dao, fixedClock, coordinator)
    private val sessions = SessionRepositoryImpl(database, database.sessionDao(), database.planDao(), fixedClock, FakeUserPreferences(), coordinator = coordinator)
    private val target = ExerciseTarget.Repetitions(3, 8, 12, Duration.ofSeconds(90))
    private val hammer = VariationType("martelo", "Martelo")
    private val custom = MuscleParticipations(mapOf(MuscleGroup.BICEPS to 100, MuscleGroup.FOREARMS to 80), MuscleGroup.BICEPS)

    @After fun close() = database.close()

    private fun curl(equipment: Equipment = Equipment.KETTLEBELL, type: VariationType = hammer, muscles: MuscleParticipations = custom) =
        VariationDraft("rosca_de_biceps", type, equipment, muscles = muscles)
    private suspend fun workout() = plans.createPlan("Plano").let { plans.setActivePlan(it); plans.addWorkout(it, "A") }
    private suspend fun rows() = dao.getAll().filter { it.nativeKey != "supino_reto" }

    /** Treino em andamento com um supino, que as verificações ignoram. */
    private suspend fun startSession(): Long {
        val workout = workout()
        val bench = com.loggym.data.seed.NativeExercises.byKey.getValue("supino_reto")
        plans.addExerciseToWorkout(workout, ExerciseChoice.New(VariationDraft("supino", bench.catalog.type, bench.equipment, muscles = bench.muscles)), target)
        sessions.startSession(workout)
        return sessions.observeDraft().first()!!.id
    }
    private fun Session.added() = exercises.filter { it.name != "Supino reto com barra" }

    @Test fun `variacao nova entra no plano sem ocupar a biblioteca e a mesma combinacao e reaproveitada`() = runTest {
        val workout = workout()
        plans.addExerciseToWorkout(workout, ExerciseChoice.New(curl()), target)
        val row = rows().single()
        assertEquals(listOf("Rosca martelo com kettlebell", "rosca_de_biceps", "martelo", null, false, true),
            listOf(row.name, row.baseKey, row.variationKey, row.variationName, row.inLibrary, row.isCustom))
        assertEquals(custom, row.muscles)
        // Escolher de novo, mesmo com outra participação, usa a que existe; salvar só liga a marca.
        plans.addExerciseToWorkout(workout, ExerciseChoice.New(curl(muscles = MuscleParticipations.NONE), saveToLibrary = true), target)
        assertEquals(row.copy(inLibrary = true), rows().single())
        plans.addExerciseToWorkout(workout, ExerciseChoice.Existing(row.id, saveToLibrary = false), target)
        assertTrue("escolher sem salvar não tira da biblioteca", rows().single().inLibrary)
    }

    @Test fun `combinacao do catalogo vira o nativo e a participacao diferente cria a do usuario`() = runTest {
        val native = com.loggym.data.seed.NativeExercises.byKey.getValue("rosca_martelo")
        val draft = VariationDraft(native.catalog.parentKey, native.catalog.type, native.equipment, native.isUnilateral, native.isAlternating, native.trackingType, native.muscles)
        val workout = workout()
        plans.addExerciseToWorkout(workout, ExerciseChoice.New(draft), target)
        assertEquals(listOf("rosca_martelo", native.name, native.description, false), rows().single().let { listOf(it.nativeKey, it.name, it.description, it.isCustom) })
        database.openHelper.writableDatabase.execSQL("DELETE FROM exercises")
        plans.addExerciseToWorkout(workout, ExerciseChoice.New(draft.copy(muscles = custom)), target)
        assertEquals(custom, rows().single().muscles)
        assertEquals(native.combination, rows().single().combination)
    }

    @Test fun `equipamento, execucao e tipo diferentes tem historicos separados`() = runTest {
        val session = startSession()
        val drafts = listOf(curl(), curl(Equipment.CABLE), curl().copy(isUnilateral = true), curl(type = VariationType(null, "Com pausa")))
        val added = drafts.map { sessions.addExerciseToSession(session, ExerciseChoice.New(it), target)!! }
        assertEquals(4, rows().map { it.id }.toSet().size)
        assertEquals(4, sessions.observeDraft().first()!!.added().map { it.exerciseId }.toSet().size)
        assertEquals(4, added.toSet().size)
        assertNull(rows().maxBy { it.id }.variationKey)
        assertEquals("Com pausa", rows().maxBy { it.id }.variationName)
        // Tipo livre não diferencia maiúsculas nem acento.
        sessions.addExerciseToSession(session, ExerciseChoice.New(curl(type = VariationType(null, "com PAUSA"))), target)
        assertEquals(4, rows().size)
    }

    @Test fun `falha ao adicionar nao deixa variacao solta`() = runTest {
        assertRejects<Exception> { plans.addExerciseToWorkout(999, ExerciseChoice.New(curl()), target) }
        val workout = workout()
        assertRejects<IllegalArgumentException>("Failed requirement.") {
            plans.addExerciseToWorkout(workout, ExerciseChoice.New(curl()), ExerciseTarget.Timed(3, 30, Duration.ZERO)) }
        assertRejects<IllegalArgumentException>("Exercício pai inexistente") {
            plans.addExerciseToWorkout(workout, ExerciseChoice.New(curl().copy(baseKey = "nenhum")), target) }
        assertRejects<IllegalArgumentException>("Tipo de variação inválido") {
            plans.addExerciseToWorkout(workout, ExerciseChoice.New(curl(type = VariationType("reto", "Reto"))), target) }
        assertNull(sessions.addExerciseToSession(999, ExerciseChoice.New(curl()), target))
        assertEquals(0, rows().size)
    }

    @Test fun `remover da biblioteca mantem plano e historico e a abertura seguinte so limpa o que nao tem uso`() = runTest {
        val workout = workout()
        plans.addExerciseToWorkout(workout, ExerciseChoice.New(curl(), saveToLibrary = true), target)
        val id = rows().single().id
        val loose = (exercises.createCustom(ExerciseDraft("Rosca com corda grossa", custom, baseKey = "rosca_de_biceps", type = VariationType(null, "Corda grossa"),
            equipment = Equipment.CABLE)) as SaveExerciseResult.Saved).exerciseId
        assertTrue(dao.getById(loose)!!.inLibrary)
        exercises.setInLibrary(id, false); exercises.setInLibrary(loose, false)
        NativeCatalogSync.sync(database.openHelper.writableDatabase)
        assertEquals(listOf(id), rows().map { it.id })
        assertFalse(rows().single().inLibrary)
    }

    @Test fun `cadastro cria pai com a primeira variacao e recusa nome de pai e combinacao repetidos`() = runTest {
        val first = (exercises.createCustom(ExerciseDraft("Remada da vó", custom, newBaseName = "Remada caseira", type = VariationType(null, "Quintal"))) as SaveExerciseResult.Saved).exerciseId
        val base = exercises.observeBases().first().single { it.isCustom }
        assertEquals("Remada caseira" to MuscleGroup.BICEPS, base.name to base.mainGroup)
        val row = dao.getById(first)!!
        assertEquals(base.key to "Quintal", row.baseKey to row.variationName)
        assertEquals(SaveExerciseResult.DuplicateBase, exercises.createCustom(ExerciseDraft("Outro", newBaseName = "remada CASEIRA")))
        assertEquals(SaveExerciseResult.DuplicateBase, exercises.createCustom(ExerciseDraft("Outro", newBaseName = "Supino")))
        assertEquals(SaveExerciseResult.DuplicateVariation(first, "Remada da vó"),
            exercises.createCustom(ExerciseDraft("Outro", baseKey = base.key, type = VariationType(null, "quintal"))))
        assertEquals(SaveExerciseResult.NotEditable, exercises.createCustom(ExerciseDraft("Outro", baseKey = "base:x")))
        assertEquals(1, rows().size)
        assertTrue(exercises.renameBase(base.key, " Remada  nova ")); assertFalse(exercises.renameBase(base.key, "Rosca"))
        assertEquals("Remada nova", exercises.observeBases().first().single { it.isCustom }.name)
    }

    @Test fun `renomear o unico exercicio de um pai proprio renomeia o pai e nao mexe em pai com nome ou variacoes proprias`() = runTest {
        suspend fun baseNames() = dao.getCustomBases().map { it.name }
        val id = (exercises.createCustom(ExerciseDraft("Rosca da academia", custom)) as SaveExerciseResult.Saved).exerciseId
        val key = dao.getById(id)!!.baseKey
        exercises.update(id, ExerciseDraft("Rosca nova", custom, baseKey = key)); assertEquals(listOf("Rosca nova"), baseNames())
        // O nome de outro pai não é tomado: só o exercício muda.
        exercises.update(id, ExerciseDraft("Rosca", custom, baseKey = key)); assertEquals(listOf("Rosca nova"), baseNames())
        exercises.update(id, ExerciseDraft("Rosca nova", custom, baseKey = key))
        exercises.createCustom(ExerciseDraft("Segunda", custom, baseKey = key, type = VariationType(null, "Pausa")))
        exercises.update(id, ExerciseDraft("Primeira", custom, baseKey = key)); assertEquals(listOf("Rosca nova"), baseNames())
    }

    @Test fun `mover personalizado leva o historico e apaga o pai vazio`() = runTest {
        val id = (exercises.createCustom(ExerciseDraft("Rosca da academia", custom)) as SaveExerciseResult.Saved).exerciseId
        val session = startSession()
        sessions.addExerciseToSession(session, id, target)
        val before = sessions.observeDraft().first()
        val draft = ExerciseDraft("Rosca da academia", custom, equipment = Equipment.MACHINE, baseKey = "rosca_de_biceps", type = VariationType("concentrada", "Concentrada"))
        assertEquals(SaveExerciseResult.Saved(id), exercises.update(id, draft))
        assertEquals("rosca_de_biceps" to "concentrada", dao.getById(id)!!.let { it.baseKey to it.variationKey })
        assertEquals(emptyList<Any>(), dao.getCustomBases())
        assertEquals(before!!.added().map { it.id to it.exerciseId }, sessions.observeDraft().first()!!.added().map { it.id to it.exerciseId })
        // Para uma combinação que já existe, a mudança é recusada em vez de juntar os históricos.
        val other = (exercises.createCustom(ExerciseDraft("Outra", custom, equipment = Equipment.MACHINE)) as SaveExerciseResult.Saved).exerciseId
        assertEquals(SaveExerciseResult.DuplicateVariation(id, "Rosca da academia"), exercises.update(other, draft.copy(name = "Outra")))
        assertNotEquals("rosca_de_biceps", dao.getById(other)!!.baseKey)
    }

    @Test fun `cadastro de combinacao do catalogo continua nativo com o que mudou marcado`() = runTest {
        val native = com.loggym.data.seed.NativeExercises.byKey.getValue("supino_reto")
        val draft = ExerciseDraft("Supino da casa", native.muscles, native.description, equipment = native.equipment, baseKey = "supino", type = native.catalog.type)
        val id = (exercises.createCustom(draft) as SaveExerciseResult.Saved).exerciseId
        assertEquals(listOf("supino_reto", false, setOf(NativeField.NAME), true), dao.getById(id)!!.let { listOf(it.nativeKey, it.isCustom, it.overrides, it.inLibrary) })
        // Num nativo, pai e tipo são sempre os do catálogo.
        exercises.update(id, draft.copy(baseKey = "remada", type = VariationType(null, "X")))
        assertEquals("supino" to "reto", dao.getById(id)!!.let { it.baseKey to it.variationKey })
    }

    @Test fun `historico corrigido aceita variacao nova e recusa outro tipo de registro sem criar nada`() = runTest {
        val session = startSession()
        sessions.addExerciseToSession(session, ExerciseChoice.New(curl()), target)
        val set = sessions.observeDraft().first()!!.added().single().sets.first()
        sessions.saveSetAndSetCompleted(set.id, com.loggym.domain.logic.SetValues(20.0, 10), true)
        sessions.finishSession(session)
        val item = sessions.observeSession(session).first()!!.added().single()
        assertFalse(sessions.replaceCompletedExercise(item.id, ExerciseChoice.New(curl(Equipment.BAND).copy(trackingType = TrackingType.TIME))))
        assertEquals(1, rows().size)
        assertTrue(sessions.replaceCompletedExercise(item.id, ExerciseChoice.New(curl(Equipment.BAND))))
        assertEquals("Rosca martelo com elástico", sessions.observeSession(session).first()!!.added().single().name)
        assertEquals(2, rows().size)
    }
}
