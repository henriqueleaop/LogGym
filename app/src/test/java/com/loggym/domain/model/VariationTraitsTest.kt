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
        // A ordem é a da tela; o que fica preso é o conjunto dos códigos que já saíram.
        val published = listOf(VariationTrait.NARROW, VariationTrait.MEDIUM, VariationTrait.WIDE, VariationTrait.PRONATED, VariationTrait.SEMI_PRONATED, VariationTrait.NEUTRAL,
            VariationTrait.SEMI_SUPINATED, VariationTrait.SUPINATED, VariationTrait.STRAIGHT_BAR, VariationTrait.V_BAR, VariationTrait.ROPE, VariationTrait.TRIANGLE, VariationTrait.RING,
            VariationTrait.SINGLE_HANDLE, VariationTrait.SWIVEL_HANDLE, VariationTrait.STRAP_HANDLE, VariationTrait.ELBOW_TUCKED, VariationTrait.ELBOW_MID, VariationTrait.ELBOW_FLARED,
            VariationTrait.STANDING, VariationTrait.SEATED, VariationTrait.LYING, VariationTrait.TRUNK_UPRIGHT, VariationTrait.INCLINED, VariationTrait.TRUNK_HORIZONTAL,
            VariationTrait.UNSUPPORTED, VariationTrait.CHEST_SUPPORTED, VariationTrait.BACK_SUPPORTED, VariationTrait.HAND_SUPPORTED, VariationTrait.FEET_CENTERED, VariationTrait.FEET_HIGH,
            VariationTrait.FEET_LOW, VariationTrait.FEET_CLOSE, VariationTrait.STANCE_HIP, VariationTrait.STANCE_SHOULDER, VariationTrait.FEET_APART, VariationTrait.PULLEY_HIGH,
            VariationTrait.PULLEY_MID, VariationTrait.PULLEY_LOW)
        assertEquals("width=narrow width=medium width=wide grip=pronated grip=semi_pronated grip=neutral grip=semi_supinated grip=supinated handle=straight_bar handle=v_bar " +
            "handle=rope handle=triangle handle=ring handle=single handle=swivel handle=strap elbow=tucked elbow=mid elbow=flared position=standing position=seated position=lying " +
            "trunk=upright position=inclined trunk=horizontal support=none position=chest_supported support=back support=hand feet=centered feet=high " +
            "feet=low feet=close stance=hip stance=shoulder feet=wide pulley=high pulley=mid pulley=low", published.joinToString(" ") { it.code })
        assertEquals("Cada código é único", VariationTrait.entries.size, VariationTrait.entries.map { it.code }.toSet().size)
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
        assertEquals(listOf("high", "centered", "low"), TraitKind.FEET.options.map { it.key })
        assertEquals(listOf("close", "hip", "shoulder", "wide"), TraitKind.STANCE.options.map { it.key })
    }

    /** UX-FB-59: sentado, inclinado e com o peito apoiado ao mesmo tempo; o que já estava gravado muda só de característica. */
    @Test fun `posicao, inclinacao e apoio sao independentes`() {
        val all = VariationTraits.of(VariationTrait.SEATED, VariationTrait.INCLINED, VariationTrait.CHEST_SUPPORTED)
        assertEquals("position=chest_supported,position=inclined,position=seated", all.encode()); assertEquals(all, VariationTraits.parse(all.encode()))
        assertEquals(listOf(VariationTrait.SEATED, VariationTrait.INCLINED, VariationTrait.CHEST_SUPPORTED), listOf(TraitKind.POSITION, TraitKind.TRUNK, TraitKind.SUPPORT).map { all[it] })
        val published = VariationTraits.decode("position=chest_supported")
        assertEquals(VariationTrait.CHEST_SUPPORTED, published[TraitKind.SUPPORT])
        assertNull("A posição não é suposta", published[TraitKind.POSITION]); assertNull(published[TraitKind.TRUNK])
        assertEquals(VariationTrait.INCLINED, VariationTraits.decode("position=inclined")[TraitKind.TRUNK])
        assertNotEquals("Sem apoio é uma resposta", VariationTraits.NONE, VariationTraits.of(VariationTrait.UNSUPPORTED))
        listOf("position=lying,position=seated", "position=chest_supported,support=back", "position=inclined,trunk=upright", "support=chest", "trunk=inclined").forEach { assertNull(it, VariationTraits.parse(it)) }
        assertEquals(listOf("standing", "seated", "lying", "kneeling", "half_kneeling", "all_fours", "prone", "side", "hanging"), TraitKind.POSITION.options.map { it.key })
        assertEquals(listOf("none", "chest", "back", "hand", "forearm", "arm", "knee", "hand_knee", "hip", "preacher"), TraitKind.SUPPORT.options.map { it.key })
    }

    /** UX-FB-59: a mão não diz por onde o cotovelo passa. */
    @Test fun `pegada e cotovelo sao independentes e um braco dispensa o que e das duas maos`() {
        val row = VariationTraits.of(VariationTrait.WIDE, VariationTrait.PRONATED, VariationTrait.ELBOW_TUCKED)
        assertEquals(VariationTrait.ELBOW_TUCKED, row[TraitKind.ELBOW]); assertEquals(row, VariationTraits.parse("elbow=tucked,grip=pronated,width=wide"))
        assertNull(VariationTraits.of(VariationTrait.NARROW, VariationTrait.NEUTRAL)[TraitKind.ELBOW])
        assertEquals("elbow=tucked,grip=pronated", row.forOneArm().encode())
        listOf(VariationTrait.TRIANGLE, VariationTrait.V_BAR, VariationTrait.STRAIGHT_BAR).forEach { assertTrue(it.name, VariationTraits.of(it).forOneArm().isEmpty) }
        listOf(VariationTrait.SINGLE_HANDLE, VariationTrait.ROPE, VariationTrait.RING).forEach { assertEquals(VariationTraits.of(it), VariationTraits.of(it).forOneArm()) }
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
        assertEquals("Remada baixa com pegada neutra com cotovelo rente ao corpo com manopla individual na polia",
            VariationNames.suggest("Remada", draft("Baixa", Equipment.CABLE, VariationTrait.NEUTRAL, VariationTrait.ELBOW_TUCKED, VariationTrait.SINGLE_HANDLE)))
        assertEquals("Remada alta sentada inclinada com peito apoiado", VariationNames.suggest("Remada", draft("Alta", null, VariationTrait.CHEST_SUPPORTED, VariationTrait.INCLINED, VariationTrait.SEATED)))
    }
}
