package com.loggym.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** O `supportingText` do Material tem recuo e desalinha o texto da caixa: todo campo usa [SupportedField]. */
class FieldAlignmentTest {
    @Test fun `nenhum campo usa o texto de apoio com recuo`() {
        val root = listOf(File("src/main/java"), File("app/src/main/java")).first { it.isDirectory }
        val sources = root.walkTopDown().filter { it.extension == "kt" }.toList()
        assertTrue(sources.size > 50)
        assertEquals(emptyList<String>(), sources.filter { Regex("""supportingText\s*=""").containsMatchIn(it.readText()) }.map { it.name })
    }
}
