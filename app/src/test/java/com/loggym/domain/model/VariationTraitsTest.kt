package com.loggym.domain.model

import com.loggym.domain.logic.VariationNames
import org.junit.Assert.*
import org.junit.Test

/** UX-FB-48. */
class VariationTraitsTest {
    @Test fun `forma gravada e unica e so ela e aceita`() {
        val traits = VariationTraits.of(VariationTrait.WIDE, VariationTrait.SEMI_PRONATED)
        assertEquals("grip=semi_pronated,width=wide", traits.encode())
        assertEquals(traits, VariationTraits.parse(traits.encode()))
        assertEquals(VariationTraits.NONE, VariationTraits.parse(""))
        listOf("width=wide,grip=semi_pronated", "grip=pronated,grip=neutral", "grip=torta", "grip", "grip=pronated,", " grip=pronated", "feet=pronated")
            .forEach { assertNull(it, VariationTraits.parse(it)) }
        VariationTrait.entries.forEach { assertEquals(VariationTraits.of(it), VariationTraits.parse(it.code)) }
    }

    /** Estão no banco e nos backups: mudar uma delas perderia a característica de quem já informou. */
    @Test fun `chaves publicadas nao mudam`() {
        assertEquals("width=narrow width=medium width=wide grip=pronated grip=semi_pronated grip=neutral grip=semi_supinated grip=supinated handle=straight_bar handle=v_bar " +
            "handle=rope handle=triangle handle=ring position=standing position=seated position=lying position=inclined position=chest_supported feet=centered feet=high " +
            "feet=low feet=close stance=hip stance=shoulder feet=wide pulley=high pulley=mid pulley=low", VariationTrait.entries.joinToString(" ") { it.code })
    }

    /** UX-FB-58: o que foi gravado quando os dois eram um só continua valendo, agora como abertura. */
    @Test fun `posicao e abertura dos pes sao independentes`() {
        val both = VariationTraits.of(VariationTrait.FEET_LOW, VariationTrait.FEET_APART)
        assertEquals("feet=low,feet=wide", both.encode()); assertEquals(both, VariationTraits.parse("feet=low,feet=wide"))
        assertEquals(listOf(VariationTrait.FEET_LOW, VariationTrait.FEET_APART), listOf(both[TraitKind.FEET], both[TraitKind.STANCE]))
        assertEquals(both.with(TraitKind.FEET, VariationTrait.FEET_HIGH), VariationTraits.of(VariationTrait.FEET_HIGH, VariationTrait.FEET_APART))
        val published = VariationTraits.decode("feet=wide")
        assertEquals(VariationTrait.FEET_APART, published[TraitKind.STANCE]); assertNull("A posição não é suposta", published[TraitKind.FEET])
        listOf("feet=low,feet=high", "feet=close,feet=wide", "feet=wide,feet=low", "stance=wide", "stance=close").forEach { assertNull(it, VariationTraits.parse(it)) }
        assertEquals(listOf("centered", "high", "low"), TraitKind.FEET.options.map { it.key })
        assertEquals(listOf("close", "hip", "shoulder", "wide"), TraitKind.STANCE.options.map { it.key })
    }

    @Test fun `uma por tipo, nulo volta a nao informado e o equipamento limita`() {
        val traits = VariationTraits.of(VariationTrait.PRONATED, VariationTrait.ROPE, VariationTrait.PULLEY_LOW)
        assertEquals(VariationTrait.NEUTRAL, traits.with(TraitKind.GRIP, VariationTrait.NEUTRAL)[TraitKind.GRIP])
        assertNull(traits.with(TraitKind.GRIP, null)[TraitKind.GRIP])
        assertNotEquals("Não informado é diferente de pronada", traits, traits.with(TraitKind.GRIP, null))
        assertEquals(traits, traits.fitting(Equipment.CABLES))
        assertEquals(VariationTraits.of(VariationTrait.PRONATED, VariationTrait.ROPE), traits.fitting(Equipment.MACHINE_PLATES))
        assertEquals(VariationTraits.of(VariationTrait.PRONATED), traits.fitting(null))
    }

    @Test fun `nome sugerido diz as caracteristicas e o app reconhece o que ele mesmo escreveu`() {
        fun draft(type: String?, equipment: Equipment?, vararg traits: VariationTrait, alternating: Boolean = false) =
            VariationDraft("remada", VariationType(null, type), equipment, isAlternating = alternating, traits = VariationTraits.of(*traits))
        val row = draft("Cavalinho com apoio", Equipment.MACHINE_PLATES, VariationTrait.WIDE, VariationTrait.SEMI_PRONATED)
        val name = VariationNames.suggest("Remada", row)
        assertEquals("Remada cavalinho com apoio com pegada aberta e semipronada na máquina de anilhas", name)
        assertTrue(VariationNames.isSuggested(name, "Remada", row)); assertTrue(VariationNames.isSuggested("$name (2)", "Remada", row))
        listOf("$name (x)", "$name (2) leve", "Remada do João", name.lowercase()).forEach { assertFalse(it, VariationNames.isSuggested(it, "Remada", row)) }
        assertFalse(VariationNames.isSuggested(name, "Remada", row.copy(traits = VariationTraits.NONE)))
        assertEquals("Rosca direta sentada com corda na polia baixa", VariationNames.suggest("Rosca", draft("Direta", Equipment.CABLE, VariationTrait.SEATED, VariationTrait.ROPE, VariationTrait.PULLEY_LOW)))
        assertEquals("Crucifixo em duas polias médias", VariationNames.suggest("Crucifixo", draft("Tradicional", Equipment.CABLES, VariationTrait.PULLEY_MID)))
        assertEquals("Leg press 45° com pés altos na máquina", VariationNames.suggest("Leg press", draft("45°", Equipment.MACHINE, VariationTrait.FEET_HIGH)))
        assertEquals("Leg press 45° com pés baixos e afastados na máquina", VariationNames.suggest("Leg press", draft("45°", Equipment.MACHINE, VariationTrait.FEET_APART, VariationTrait.FEET_LOW)))
        assertEquals("Leg press 45° com pés na largura dos ombros na máquina", VariationNames.suggest("Leg press", draft("45°", Equipment.MACHINE, VariationTrait.STANCE_SHOULDER)))
    }
}
