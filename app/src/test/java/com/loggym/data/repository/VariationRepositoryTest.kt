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
import com.loggym.domain.logic.SetValues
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
        plans.addExerciseToWorkout(workout, ExerciseChoice.New(VariationDraft("supino", bench.catalog.type, bench.equipment, muscles = bench.muscles, traits = bench.traits)), target)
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
        // Continua o nativo, só com a participação da pessoa.
        assertEquals("rosca_martelo", rows().single().nativeKey)
        assertEquals(setOf(NativeField.MUSCLES, NativeField.CLASSIFICATION), rows().single().overrides)
    }

    /** UX-FB-51: a participação muda na troca, junto com ela, e o catálogo não a desfaz. */
    @Test fun `participacao de uma existente muda na escolha e continua depois de atualizar o catalogo`() = runTest {
        val session = startSession()
        val native = com.loggym.data.seed.NativeExercises.byKey.getValue("rosca_martelo")
        val draft = VariationDraft(native.catalog.parentKey, native.catalog.type, native.equipment, native.isUnilateral, native.isAlternating, native.trackingType, native.muscles)
        val item = sessions.addExerciseToSession(session, ExerciseChoice.New(draft), target)!!
        val before = sessions.observeDraft().first()!!.added().single()
        sessions.saveSetAndSetCompleted(before.sets.first().id, SetValues(14.0, 9), true)
        val row = rows().single()
        // Na própria variação, o treino em andamento não perde nada: mesmo item, mesmas séries.
        assertEquals(item, sessions.replaceSessionExercise(session, item, ExerciseChoice.Existing(row.id, muscles = custom), target))
        val after = sessions.observeDraft().first()!!.added().single()
        assertEquals(before.sets.map { it.id }, after.sets.map { it.id }); assertTrue(after.sets.first().isCompleted); assertEquals(14.0, after.sets.first().weightKg)
        NativeCatalogSync.sync(database.openHelper.writableDatabase)
        assertEquals(custom, rows().single().muscles); assertEquals(row.name to row.nativeKey, rows().single().let { it.name to it.nativeKey })
        // Um grupo que não existe não entra, e nada muda.
        val missing = MuscleParticipations.of(CustomMuscleGroupId.new())
        assertRejects<IllegalArgumentException>("Grupo muscular indisponível") {
            sessions.replaceSessionExercise(session, item, ExerciseChoice.Existing(row.id, muscles = missing), target) }
        assertEquals(custom, rows().single().muscles)
        // No histórico, corrigir só a participação também mantém o item.
        sessions.finishSession(session)
        assertTrue(sessions.replaceCompletedExercise(item, ExerciseChoice.Existing(row.id, muscles = native.muscles)))
        assertEquals(native.muscles, rows().single().muscles)
        assertEquals(1, sessions.observeSession(session).first()!!.added().size)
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
        val draft = ExerciseDraft("Supino da casa", native.muscles, native.description, equipment = native.equipment, baseKey = "supino", type = native.catalog.type, traits = native.traits)
        val id = (exercises.createCustom(draft) as SaveExerciseResult.Saved).exerciseId
        assertEquals(listOf("supino_reto", false, setOf(NativeField.NAME), true), dao.getById(id)!!.let { listOf(it.nativeKey, it.isCustom, it.overrides, it.inLibrary) })
        // Num nativo, pai e tipo são sempre os do catálogo.
        exercises.update(id, draft.copy(baseKey = "remada", type = VariationType(null, "X")))
        assertEquals("supino" to "reto", dao.getById(id)!!.let { it.baseKey to it.variationKey })
    }

    /** UX-FB-48: o cavalinho já treinado ganha a pegada e continua com o histórico; a outra pegada nasce separada. */
    @Test fun `completar a pegada mantem o historico e a outra pegada e outra variacao`() = runTest {
        val native = com.loggym.data.seed.NativeExercises.byKey.getValue("remada_cavalinho_com_apoio_de_peito")
        fun row(vararg traits: VariationTrait) = VariationDraft("remada", native.catalog.type, Equipment.MACHINE, muscles = native.muscles, traits = VariationTraits.of(*traits))
        fun edit(exercise: Exercise, vararg traits: VariationTrait) = ExerciseDraft(exercise.name, exercise.muscles, exercise.description, equipment = exercise.equipment,
            traits = VariationTraits.of(*traits))
        val session = startSession()
        sessions.addExerciseToSession(session, ExerciseChoice.New(row(), saveToLibrary = true), target)
        val trained = exercises.observeAll().first().single { it.nativeKey() == native.key }
        assertTrue("não informado não vira pronada", trained.traits.isEmpty)

        assertEquals(SaveExerciseResult.Saved(trained.id), exercises.update(trained.id, edit(trained, VariationTrait.WIDE, VariationTrait.PRONATED)))
        val completed = dao.getById(trained.id)!!
        assertEquals(setOf(NativeField.TRAITS) to native.name, completed.overrides to completed.name)
        assertEquals(trained.id, sessions.observeDraft().first()!!.added().single().exerciseId)
        // O catálogo não desfaz o que a pessoa informou.
        NativeCatalogSync.sync(database.openHelper.writableDatabase)
        assertEquals(completed, dao.getById(trained.id))

        sessions.addExerciseToSession(session, ExerciseChoice.New(row(VariationTrait.WIDE, VariationTrait.PRONATED)), target)
        sessions.addExerciseToSession(session, ExerciseChoice.New(row(VariationTrait.WIDE, VariationTrait.SEMI_PRONATED)), target)
        val ids = sessions.observeDraft().first()!!.added().map { it.exerciseId }
        assertEquals("a mesma combinação é a mesma variação", listOf(trained.id, trained.id), ids.take(2))
        assertNotEquals(trained.id, ids[2])
        val other = exercises.observeAll().first().single { it.id == ids[2] }
        assertEquals("Remada cavalinho com apoio com pegada aberta e semipronada na máquina", other.name)
        // Repetir a combinação de outra é avisado, e nada é unido.
        assertEquals(SaveExerciseResult.DuplicateVariation(trained.id, native.name), exercises.update(other.id, edit(other, VariationTrait.WIDE, VariationTrait.PRONATED)))
        assertEquals(other, exercises.observeAll().first().single { it.id == other.id })
        // Um cadastro que não fala de características não as apaga; "Restaurar" volta ao original.
        exercises.update(trained.id, edit(trained).copy(traits = null, description = "minha")); assertEquals(completed.traits, dao.getById(trained.id)!!.traits)
        assertEquals(SaveExerciseResult.Saved(trained.id), exercises.restoreNative(trained.id))
        assertEquals(VariationTraits.NONE to emptySet<NativeField>(), dao.getById(trained.id)!!.let { it.traits to it.overrides })
        // Com a original ocupada por outra, restaurar avisa.
        exercises.update(trained.id, edit(trained, VariationTrait.NARROW)); assertEquals(SaveExerciseResult.Saved(other.id), exercises.update(other.id, edit(other)))
        assertEquals(SaveExerciseResult.DuplicateVariation(other.id, other.name), exercises.restoreNative(trained.id))
    }
    /** UX-FB-47: o título curto vale para o que o catálogo ou o app escreveu, nunca para o que a pessoa digitou. */
    @Test fun `titulo curto so substitui nome do app`() = runTest {
        suspend fun create(draft: ExerciseDraft) = (exercises.createCustom(draft) as SaveExerciseResult.Saved).exerciseId.let { id -> exercises.observeAll().first().single { it.id == id } }
        val workout = workout()
        plans.addExerciseToWorkout(workout, ExerciseChoice.New(curl(), saveToLibrary = true), target)
        val suggested = exercises.observeAll().first().single { it.name == "Rosca martelo com kettlebell" }
        assertEquals("Rosca martelo", suggested.title)
        val native = com.loggym.data.seed.NativeExercises.byKey.getValue("supino_reto")
        val bench = create(ExerciseDraft(native.name, native.muscles, native.description, equipment = native.equipment, baseKey = "supino", type = native.catalog.type, traits = native.traits))
        assertEquals("Supino reto", bench.title)
        assertEquals(SaveExerciseResult.Saved(bench.id), exercises.update(bench.id, ExerciseDraft("Supino da academia nova", bench.muscles, bench.description, equipment = bench.equipment)))
        assertEquals("Supino da academia nova", exercises.observeAll().first().single { it.id == bench.id }.title)
        // Um pai próprio e o nome numerado por já existir outro igual aparecem inteiros.
        assertEquals("Rosca concentrada do João", create(ExerciseDraft("Rosca concentrada do João", custom)).title)
        assertNull(create(ExerciseDraft("Rosca martelo com elástico (2)", custom, equipment = Equipment.BAND, baseKey = "rosca_de_biceps", type = hammer)).shortTitle)
    }

    /** UX-FB-48: o atual não entra, o já treinado vem antes e um subgrupo do mesmo músculo também serve. */
    @Test fun `alternativas comecam pelo que ja foi treinado para o mesmo musculo`() = runTest {
        fun native(key: String) = com.loggym.data.seed.NativeExercises.byKey.getValue(key).let { ExerciseChoice.New(VariationDraft(it.catalog.parentKey, it.catalog.type, it.equipment, muscles = it.muscles, traits = it.traits), true) }
        val session = startSession()
        val fly = com.loggym.data.seed.NativeExercises.available.first { it.catalog.parentKey == "crucifixo" && !it.isUnilateral && !it.isAlternating }
        listOf(fly.key, "puxada_frontal", "supino_inclinado_halteres").forEach { sessions.addExerciseToSession(session, native(it), target) }
        sessions.observeDraft().first()!!.exercises.forEach { sessions.saveSetAndSetCompleted(it.sets.first().id, com.loggym.domain.logic.SetValues(20.0, 10), true) }
        sessions.finishSession(session)
        val library = com.loggym.ui.exercises.picker.ExerciseLibrary(exercises.observeBases().first(), exercises.observeAll().first(), exercises.observeTraining().first())
        val bench = library.exercises.single { it.name == "Supino reto com barra" }
        val found = library.alternativesTo(bench.id, MuscleHierarchy.NATIVE)!!
        assertEquals(listOf(fly.name), found.trained.map { it.name })
        assertTrue(found.sameMuscle.any { it.key == "crucifixo" } && found.others.any { it.key == "puxada_vertical" })
        assertTrue((found.sameMuscle + found.others).none { it.key == "supino" })
        assertTrue(library.alternativesTo(bench.id, MuscleHierarchy.NATIVE, excluded = setOf(found.trained.single().id))!!.trained.isEmpty())
        assertTrue(library.alternativesTo(bench.id, MuscleHierarchy.NATIVE, type = TrackingType.TIME)!!.trained.isEmpty())
    }
    /** UX-FB-56: com o braquial fora de Bíceps, a martelo e uma rosca da pessoa continuam uma no lugar da outra. */
    @Test fun `martelo aparece em braquial e continua entre as roscas`() = runTest {
        val session = startSession()
        val native = com.loggym.data.seed.NativeExercises.byKey.getValue("rosca_martelo")
        sessions.addExerciseToSession(session, ExerciseChoice.New(VariationDraft(native.catalog.parentKey, native.catalog.type, native.equipment, muscles = native.muscles, traits = native.traits)), target)
        val own = (exercises.createCustom(ExerciseDraft("Rosca da casa", MuscleParticipations.of(MuscleGroup.BICEPS), newBaseName = "Rosca da casa")) as SaveExerciseResult.Saved).exerciseId
        sessions.addExerciseToSession(session, ExerciseChoice.Existing(own), target)
        sessions.observeDraft().first()!!.exercises.forEach { sessions.saveSetAndSetCompleted(it.sets.first().id, com.loggym.domain.logic.SetValues(20.0, 10), true) }
        sessions.finishSession(session)
        suspend fun library(saved: Boolean = true) = com.loggym.ui.exercises.picker.ExerciseLibrary(exercises.observeBases().first(),
            if (saved) exercises.observeAll().first() else emptyList(), exercises.observeTraining().first())
        val hammer = library().exercises.single { it.name == native.name }.id
        val forHammer = library().alternativesTo(hammer, MuscleHierarchy.NATIVE)!!
        assertEquals(MuscleGroup.BICEPS to listOf("Rosca da casa"), forHammer.group to forHammer.trained.map { it.name })
        val forOwn = library().alternativesTo(own, MuscleHierarchy.NATIVE)!!
        assertEquals(MuscleGroup.BICEPS to listOf(native.name), forOwn.group to forOwn.trained.map { it.name })
        // O filtro acha a rosca pela martelo salva e também antes de a pessoa salvar alguma.
        for (saved in listOf(true, false)) {
            fun found(group: MuscleGroup, library: com.loggym.ui.exercises.picker.ExerciseLibrary) = library.search("", group, MuscleHierarchy.NATIVE).map { it.base.key }
            assertEquals(listOf("rosca_de_biceps"), found(MuscleGroup.BRACHIALIS, library(saved)))
            assertEquals(listOf("dorsiflexao_de_tornozelo"), found(MuscleGroup.TIBIALIS, library(saved)))
            assertTrue("rosca_de_biceps" in found(MuscleGroup.BICEPS, library(saved)))
        }
    }
    private suspend fun Exercise.nativeKey() = dao.getById(id)?.nativeKey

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
