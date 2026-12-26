package com.loggym.data.local

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.loggym.data.repository.PlanRepositoryImpl
import com.loggym.data.seed.NativeExercises
import com.loggym.data.seed.PlanTemplates
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** UX-FB-30: o catálogo é oferecido na escolha; o banco só guarda o que a pessoa usa ou salva. */
@RunWith(AndroidJUnit4::class)
class NativeExerciseSeedCallbackTest {

    @Test
    fun `banco novo comeca sem variacoes gravadas e com todos os pais - RF-01`() = runTest {
        val database = inMemoryDatabase(full = false)
        assertEquals(0, database.exerciseDao().getAll().size)
        assertEquals(48, NativeExercises.bases.count { !it.isRetired })
        database.close()
    }

    @Test
    fun `plano pronto grava so o que usa, com grupos, descricao e pai do catalogo - RF-130, RF-134 e RF-145`() = runTest {
        val database = inMemoryDatabase(full = false)
        val plans = PlanRepositoryImpl(database, database.planDao(), database.exerciseDao(), fixedClock)
        for (template in PlanTemplates.all) plans.createFromTemplate(template.key, activate = false)
        plans.createFromTemplate(PlanTemplates.all.first().key, activate = false)
        val rows = database.exerciseDao().getAll()
        assertEquals(PlanTemplates.all.flatMap { it.workouts }.flatMap { it.exercises }.map { it.nativeKey }.toSet(), rows.map { it.nativeKey }.toSet())
        assertEquals("sem repetir o que já existe", rows.size, rows.map { it.nativeKey }.toSet().size)
        rows.forEach { row ->
            val native = NativeExercises.byKey.getValue(row.nativeKey!!)
            assertEquals(listOf(native.name, native.muscles, native.description, native.trackingType, native.combination, true),
                listOf(row.name, row.muscles, row.description, row.trackingType, row.combination, row.inLibrary))
        }
        database.close()
    }

    @Test
    fun `reabrir o banco nao muda nada e o nome do usuario prevalece - RF-02`() = runTest {
        val name = "seed-reopen.db"
        testContext.deleteDatabase(name)
        val first = fileDatabase(name)
        val db = first.openHelper.writableDatabase
        db.execSQL("INSERT INTO exercises (id, name, muscle_groups, is_custom) VALUES (1, 'prancha', '', 1)")
        FullLibrary.insert(db, NativeExercises.byKey.getValue("prancha_lateral"))
        NativeCatalogSync.sync(db)
        val before = first.exerciseDao().getAll()
        first.close()
        repeat(2) {
            val reopened = fileDatabase(name)
            assertEquals(before, reopened.exerciseDao().getAll())
            assertEquals(1, reopened.exerciseDao().getCustomBases().size)
            reopened.close()
        }
        assertTrue(before.any { it.isCustom && it.name == "prancha" } && before.any { it.nativeKey == "prancha_lateral" })
        testContext.deleteDatabase(name)
    }
}
