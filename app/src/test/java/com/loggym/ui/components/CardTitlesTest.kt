package com.loggym.ui.components

import com.loggym.R
import com.loggym.domain.model.*
import com.loggym.ui.exercises.picker.detailRes
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration

class CardTitlesTest {
    @Test fun `detalhes so entram quando o titulo se repete no cartao`() {
        assertEquals(listOf("Supino reto", "Remada cavalinho · Aberta", "Remada cavalinho · Semipronada", "Prancha", "Prancha"),
            withoutRepeats(listOf("Supino reto" to "Pronada · Barra", "Remada cavalinho" to "Aberta", "Remada cavalinho" to "Semipronada", "Prancha" to "", "Prancha" to "")))
    }

    @Test fun `resumo do treino mostra so a familia do equipamento e omite o unilateral`() {
        fun parts(equipment: Equipment?, unilateral: Boolean = false, alternating: Boolean = false) = SessionExercise(1, 2, "Remada", MuscleParticipations.NONE, 0,
            ExerciseTarget.Repetitions(3, 8, 12, Duration.ofSeconds(60)), emptyList(), isUnilateral = unilateral, equipment = equipment, isAlternating = alternating)
            .shortParts(VariationTraits.of(VariationTrait.PRONATED))
        val grip = VariationTrait.PRONATED.detailRes()
        assertEquals(listOf(grip, R.string.equipment_machine), parts(Equipment.MACHINE_PLATES_INDEPENDENT, unilateral = true))
        assertEquals(listOf(grip, R.string.equipment_dumbbell, R.string.exercise_alternating), parts(Equipment.DUMBBELL, alternating = true))
        assertEquals(listOf(grip), parts(null))
    }

    @Test fun `posicao e abertura juntas nao repetem a palavra pes`() {
        fun parts(vararg traits: VariationTrait) = variationParts(VariationTraits.of(*traits), null, isUnilateral = false, isAlternating = false)
        assertEquals(listOf(R.string.trait_feet_low_full, R.string.trait_feet_apart), parts(VariationTrait.FEET_APART, VariationTrait.FEET_LOW))
        assertEquals(listOf(R.string.trait_feet_apart_full), parts(VariationTrait.FEET_APART))
    }

    @Test fun `resumo do treino da lugar aos detalhes completos so quando dois exercicios ficariam iguais`() {
        val plates = SessionTitle("Remada sentada", "Aberta · Máquina", "Aberta · Máquina de anilhas")
        val stack = SessionTitle("Remada sentada", "Aberta · Máquina", "Aberta · Máquina de placas")
        val closed = SessionTitle("Remada sentada", "Fechada · Máquina", "Fechada · Máquina de placas")
        val other = SessionTitle("Supino", "Aberta · Máquina", "Aberta · Máquina de placas")
        assertEquals(listOf(plates.copy(details = plates.allDetails, showsAll = true), stack.copy(details = stack.allDetails, showsAll = true), closed, other),
            distinctDetails(listOf(plates, stack, closed, other)))
        val both = SessionTitle("Rosca", "Halter", "Halter"); val oneSide = SessionTitle("Rosca", "Halter", "Halter · Unilateral")
        assertEquals(listOf(both.copy(showsAll = true), oneSide.copy(details = oneSide.allDetails, showsAll = true)), distinctDetails(listOf(both, oneSide)))
        // Os detalhes completos também iguais não ajudariam a diferenciar.
        assertEquals(listOf(plates, plates), distinctDetails(listOf(plates, plates)))
    }
}
