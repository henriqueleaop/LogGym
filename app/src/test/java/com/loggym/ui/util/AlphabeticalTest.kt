package com.loggym.ui.util

import org.junit.Assert.assertEquals
import org.junit.Test

class AlphabeticalTest {
    @Test fun `acentos e maiusculas nao deslocam o nome`() =
        assertEquals(listOf("aberta", "Água", "Barra", "Barra W", "Máquina", "Triângulo", "Um halter"),
            listOf("Um halter", "Triângulo", "Barra W", "Água", "Barra", "Máquina", "aberta").sortedByLabel { it })
}
