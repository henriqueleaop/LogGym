package com.loggym.domain.logic

import com.loggym.assertRejects
import com.loggym.domain.model.*
import org.junit.Assert.*
import org.junit.Test

/** UX-FB-22/23: entrada do fator, identidade dos grupos e invariantes da participação. */
class MuscleFactorsTest {
    @Test fun `fator aceita virgula ou ponto e ate duas casas entre 0 e 1`() {
        mapOf("0" to 0, "1" to 100, "0,5" to 50, "0.5" to 50, ",5" to 50, "0,05" to 5, "0,25" to 25, "1,00" to 100, "0,99" to 99, " 0,3 " to 30)
            .forEach { (text, value) -> assertEquals(text, value, MuscleFactors.parse(text)) }
        listOf("", " ", ",", "-0,5", "1,01", "1,5", "2", "0,555", "NaN", "Infinity", "1e0", "0,5,1", "abc", "0,", "00", "٠,٥")
            .forEach { assertNull(it, MuscleFactors.parse(it)) }
    }

    @Test fun `fator exibido volta ao mesmo valor`() {
        assertEquals(listOf("0", "0,05", "0,5", "0,25", "1"), listOf(0, 5, 50, 25, 100).map(MuscleFactors::format))
        (0..100).forEach { assertEquals(it, MuscleFactors.parse(MuscleFactors.format(it))) }
    }

    @Test fun `padrao e principal 1 e demais 0,5, sem inventar grupo`() {
        val back = MuscleGroup.BACK; val biceps = MuscleGroup.BICEPS
        assertEquals(MuscleParticipations(mapOf(back to 50, biceps to 100), biceps), MuscleParticipations.of(back, biceps, primary = biceps))
        // Sem principal válido, vale a ordem fixa que o app já usava.
        assertEquals(back, MuscleParticipations.of(biceps, back, primary = MuscleGroup.ABS).primary)
        assertEquals(MuscleParticipations.NONE, MuscleParticipations.of())
    }

    @Test fun `participacao invalida e recusada`() {
        val back = MuscleGroup.BACK
        MuscleParticipations(mapOf(back to 0), back)
        listOf(-1, 101).forEach { assertRejects<IllegalArgumentException>("O fator vai de 0 a 1") { MuscleParticipations(mapOf(back to it), back) } }
        listOf(null, MuscleGroup.ABS).forEach { assertRejects<IllegalArgumentException>("O principal precisa ser um dos grupos") { MuscleParticipations(mapOf(back to 50), it) } }
        assertRejects<IllegalArgumentException>("O principal precisa ser um dos grupos") { MuscleParticipations(emptyMap(), back) }
    }

    @Test fun `chave de grupo personalizado e opaca e so aceita a forma gerada`() {
        val id = CustomMuscleGroupId.new()
        assertEquals(id, MuscleGroupId.parse(id.key)); assertNotEquals(id, CustomMuscleGroupId.new())
        assertSame(MuscleGroup.BACK, MuscleGroupId.parse("back"))
        listOf("", "costas", "custom:", "custom:1-1-1-1-1", id.key.uppercase(), id.key + " ", id.key.removePrefix("custom:")).forEach { assertNull(it, MuscleGroupId.parse(it)) }
    }
}
