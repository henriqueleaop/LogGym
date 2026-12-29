package com.loggym.ui.components

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.loggym.domain.model.MuscleGroup
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MuscleGroupLabelsTest {
    @Test fun groupsAreAlphabeticalInPortugueseWithoutChangingTheEnum() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val labels = sortedMuscleGroups { context.getString((it as MuscleGroup).labelRes()) }.map { context.getString((it as MuscleGroup).labelRes()) }
        assertEquals(listOf("Abdômen", "Adutores", "Antebraços", "Bíceps", "Braquial", "Costas", "Flexores do quadril", "Glúteos", "Ombros",
            "Panturrilhas", "Peito", "Posteriores de coxa", "Quadríceps", "Serrátil anterior", "Tibial anterior", "Trapézio", "Tríceps"), labels)
        assertEquals(MuscleGroup.CHEST, MuscleGroup.entries.first())
    }
}
