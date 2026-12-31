package com.loggym.ui.util

import com.loggym.domain.logic.sortedByLabel
import com.loggym.domain.model.Equipment.*
import org.junit.Assert.assertEquals
import org.junit.Test

class AlphabeticalTest {
    @Test fun `acentos e maiusculas nao deslocam o nome`() =
        assertEquals(listOf("aberta", "Água", "Barra", "Barra W", "Máquina", "Triângulo", "Um halter"),
            listOf("Um halter", "Triângulo", "Barra W", "Água", "Barra", "Máquina", "aberta").sortedByLabel { it })

    @Test fun `um halter vem antes de dois halteres e os dois ficam juntos`() {
        val names = mapOf(PLATE to "Anilha ou peso extra", BARBELL to "Barra", EZ_BAR to "Barra W", DUMBBELLS to "Dois halteres", KETTLEBELL to "Kettlebell",
            DUMBBELL to "Um halter", CABLES to "Duas polias", CABLE to "Polia", SMITH to "Smith")
        assertEquals(listOf(PLATE, BARBELL, EZ_BAR, DUMBBELL, DUMBBELLS, KETTLEBELL, CABLE, CABLES, SMITH), names.keys.shuffled().sortedByEquipment(names::getValue))
    }
}
