package com.loggym.data.local

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.loggym.data.seed.NativeExercises
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NativeExerciseSeedCallbackTest {

    @Test
    fun `primeira criacao do banco carrega todos os nativos - RF-01`() = runTest {
        val database = inMemoryDatabase()

        val exercises = database.exerciseDao().observeAll().first()

        assertEquals(NativeExercises.available.map { it.key }.toSet(), exercises.map { it.nativeKey }.toSet())
        assertTrue(exercises.none { it.isCustom })
        database.close()
    }

    @Test
    fun `carga inicial grava grupos e descricao de cada nativo - RF-130 e RF-134`() = runTest {
        val database = inMemoryDatabase()

        val byKey = database.exerciseDao().observeAll().first().associateBy { it.nativeKey }

        NativeExercises.available.forEach { native ->
            val stored = byKey.getValue(native.key)
            assertEquals(native.muscles, stored.muscles)
            assertEquals(native.description, stored.description)
        }
        database.close()
    }

    @Test
    fun `reabrir o banco nao duplica os nativos - RF-02`() = runTest {
        val name = "seed-reopen.db"
        testContext.deleteDatabase(name)

        val first = fileDatabase(name)
        val countAfterCreate = first.exerciseDao().observeAll().first().size
        first.close()

        val reopened = fileDatabase(name)
        val countAfterReopen = reopened.exerciseDao().observeAll().first().size
        reopened.close()

        assertEquals(NativeExercises.available.size, countAfterCreate)
        assertEquals(countAfterCreate, countAfterReopen)
        testContext.deleteDatabase(name)
    }

    /** S16: bancos existentes recebem nativos novos e o "unilateral" do catálogo; o nome do usuário prevalece. */
    @Test
    fun `sincronizacao do catalogo e idempotente e respeita nomes personalizados - S16`() = runTest {
        val name = "seed-sync.db"
        testContext.deleteDatabase(name)
        val first = fileDatabase(name)
        first.openHelper.writableDatabase.apply {
            execSQL("DELETE FROM exercises WHERE native_key IN ('prancha', 'prancha_lateral')")
            execSQL("UPDATE exercises SET is_unilateral = 0")
            execSQL("INSERT INTO exercises (name, muscle_groups, is_custom, native_key) VALUES ('prancha', '', 1, NULL)")
        }
        first.close()

        repeat(2) {
            val reopened = fileDatabase(name)
            val all = reopened.exerciseDao().observeAll().first()
            val byKey = all.filter { !it.isCustom }.associateBy { it.nativeKey }
            assertTrue("prancha" !in byKey)
            assertEquals(com.loggym.domain.model.TrackingType.TIME, byKey.getValue("prancha_lateral").trackingType)
            NativeExercises.available.filter { it.key != "prancha" }.forEach { native ->
                assertEquals(native.key, native.isUnilateral, byKey.getValue(native.key).isUnilateral)
            }
            assertEquals(1, all.count { it.isCustom })
            reopened.close()
        }
        testContext.deleteDatabase(name)
    }
}
