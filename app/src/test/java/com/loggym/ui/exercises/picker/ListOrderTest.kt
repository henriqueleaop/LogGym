package com.loggym.ui.exercises.picker

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.loggym.data.seed.PlanTemplates
import com.loggym.domain.logic.sortedByLabel
import com.loggym.domain.model.MuscleGroup
import com.loggym.domain.model.MuscleParticipations
import com.loggym.domain.model.TraitKind
import com.loggym.ui.components.labelRes
import com.loggym.ui.components.ordered
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** UX-FB-61: alfabética, menos onde as opções são uma medida ou a ordem já diz algo. */
@RunWith(AndroidJUnit4::class)
class ListOrderTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private fun labels(kind: TraitKind) = kind.options.shuffledIfNamed(kind).ordered(kind) { context.getString(it.labelRes()) }.map { context.getString(it.labelRes()) }

    /** Embaralhadas, para o resultado não depender de como o código as declara. */
    private fun <T> List<T>.shuffledIfNamed(kind: TraitKind) = if (kind.isScale) this else shuffled()

    @Test fun namedOptionsAreAlphabetical() {
        assertEquals(listOf("Alça de nylon", "Apoio almofadado", "Argola", "Barra longa angulada", "Barra longa reta", "Barra multipegadas", "Barra neutra aberta", "Barra reta",
            "Barra V", "Barra W", "Braçadeira", "Corda", "Corda simples", "Manopla giratória", "Manopla individual", "Par de manoplas", "Pegador fixo da máquina", "Tornozeleira", "Triângulo"), labels(TraitKind.HANDLE))
        assertEquals(listOf("Antebraço apoiado", "Banco Scott", "Braço apoiado", "Costas apoiadas", "Joelho apoiado", "Mão apoiada", "Mão e joelho apoiados", "Peito apoiado", "Quadril apoiado", "Sem apoio"), labels(TraitKind.SUPPORT))
        TraitKind.entries.filterNot { it.isScale }.forEach { kind -> assertEquals(kind.key, labels(kind).sortedByLabel { it }, labels(kind)) }
    }

    @Test fun measuresKeepTheirOwnOrder() {
        assertEquals(listOf("Fechada", "Média", "Aberta"), labels(TraitKind.WIDTH))
        assertEquals(listOf("Rente ao corpo", "Intermediário", "Aberto"), labels(TraitKind.ELBOW))
        assertEquals(listOf("Pronada", "Semipronada", "Neutra", "Semissupinada", "Supinada", "Gira durante o movimento", "Mista"), labels(TraitKind.GRIP))
        assertEquals(listOf("Altos", "Centralizados", "Baixos"), labels(TraitKind.FEET))
        assertEquals(listOf("Próximos", "Largura do quadril", "Largura dos ombros", "Afastados"), labels(TraitKind.STANCE))
        assertEquals(listOf("Declinado", "0°", "15°", "30°", "45°", "60°", "75°", "90°"), labels(TraitKind.BENCH))
        assertEquals(listOf("Baixa", "Na altura da mão", "Média", "Na altura do peito", "Na altura do rosto", "Alta"), labels(TraitKind.PULLEY))
        assertEquals(listOf("Acima da paralela", "Até a paralela", "Abaixo da paralela"), labels(TraitKind.DEPTH))
    }

    /** O principal, os demais do maior para o menor e, no empate, o nome: Antebraços antes de Trapézio. */
    @Test fun musclesGoFromTheMainToTheSmallestAndThenByName() {
        val muscles = MuscleParticipations(mapOf(MuscleGroup.TRAPS to 50, MuscleGroup.BICEPS to 75, MuscleGroup.LATS to 100, MuscleGroup.FOREARMS to 50, MuscleGroup.UPPER_BACK to 100), MuscleGroup.UPPER_BACK)
        assertEquals(listOf(MuscleGroup.UPPER_BACK, MuscleGroup.LATS, MuscleGroup.BICEPS, MuscleGroup.FOREARMS, MuscleGroup.TRAPS),
            muscles.ordered { context.getString((it as MuscleGroup).labelRes()) })
    }

    @Test fun theRecommendedPlanComesFirstAndTheOthersByName() {
        val names = PlanTemplates.all.map { it.name }
        assertEquals("Full Body 3x", names.first()); assertTrue("$names", names.drop(1) == names.drop(1).sortedByLabel { it })
    }
}
