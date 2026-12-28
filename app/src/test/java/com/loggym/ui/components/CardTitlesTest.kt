package com.loggym.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class CardTitlesTest {
    @Test fun `detalhes so entram quando o titulo se repete no cartao`() {
        assertEquals(listOf("Supino reto", "Remada cavalinho · Aberta", "Remada cavalinho · Semipronada", "Prancha", "Prancha"),
            withoutRepeats(listOf("Supino reto" to "Pronada · Barra", "Remada cavalinho" to "Aberta", "Remada cavalinho" to "Semipronada", "Prancha" to "", "Prancha" to "")))
    }
}
