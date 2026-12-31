package com.loggym.domain.logic

import com.loggym.domain.model.MuscleParticipations
import com.loggym.domain.model.Equipment
import com.loggym.domain.model.InputRules
import com.loggym.domain.model.LoadMode
import com.loggym.domain.model.VariationTrait
import com.loggym.domain.model.VariationTraits
import com.loggym.domain.model.SessionExercise
import com.loggym.domain.model.SessionSet
import com.loggym.domain.model.TrackingType.TIME
import com.loggym.domain.model.TrackingType.WEIGHT_REPS
import org.junit.Assert.*
import org.junit.Test
import java.math.BigDecimal

class SetVolumeTest {
    private fun set(w: Double?, r: Int?, split: Boolean = false, wR: Double? = null, rR: Int? = null, done: Boolean = true) =
        SessionSet(id = 1, position = 0, weightKg = w, reps = r, durationSeconds = null, isCompleted = done,
            sidesSplit = split, weightKgRight = wR, repsRight = rR)
    private fun v(value: BigDecimal?) = value?.toDouble()

    @Test fun bilateralUnilateralAndSplitFollowTheTable() {
        assertEquals(600.0, v(SetVolume.of(set(60.0, 10), WEIGHT_REPS, false))!!, 0.0)
        assertEquals(400.0, v(SetVolume.of(set(20.0, 10), WEIGHT_REPS, true))!!, 0.0)
        assertEquals(360.0, v(SetVolume.of(set(20.0, 10, true, 20.0, 8), WEIGHT_REPS, true))!!, 0.0)
    }

    /** UX-FB-14: cada variação dobra uma vez só; barra, máquina, polia e um halter contam como anotado. */
    @Test fun variationsDoubleOnceAndNeverAccumulate() {
        fun volume(unilateral: Boolean, alternating: Boolean, equipment: Equipment?) = v(SetVolume.of(set(20.0, 10), exercise(unilateral, alternating, equipment)))
        for (single in listOf(null, Equipment.BARBELL, Equipment.DUMBBELL, Equipment.MACHINE, Equipment.MACHINE_STACK, Equipment.MACHINE_PLATES, Equipment.CABLE)) {
            assertEquals("$single", 200.0, volume(false, false, single)!!, 0.0)
            assertEquals("$single", 400.0, volume(true, false, single)!!, 0.0)
            assertEquals("$single", 400.0, volume(false, true, single)!!, 0.0)
        }
        for (paired in listOf(Equipment.DUMBBELLS, Equipment.CABLES, Equipment.MACHINE_INDEPENDENT, Equipment.MACHINE_STACK_INDEPENDENT, Equipment.MACHINE_PLATES_INDEPENDENT)) {
            assertEquals("$paired", 400.0, volume(false, false, paired)!!, 0.0)
            assertEquals("$paired", 400.0, volume(true, false, paired)!!, 0.0)
            assertEquals("$paired", 400.0, volume(false, true, paired)!!, 0.0)
        }
        // Crossover com 25 kg em cada polia × 10 repetições.
        assertEquals(500.0, v(SetVolume.of(set(25.0, 10), exercise(false, false, Equipment.CABLES)))!!, 0.0)
        // Dividida por lado já traz os dois lados.
        assertEquals(360.0, v(SetVolume.of(set(20.0, 10, true, 20.0, 8), exercise(true, false, Equipment.DUMBBELLS)))!!, 0.0)
    }

    private fun exercise(unilateral: Boolean, alternating: Boolean, equipment: Equipment?) = SessionExercise(id = 1, exerciseId = 1, name = "X",
        muscles = MuscleParticipations.NONE, position = 0, target = InputRules.DEFAULT_TARGET, sets = emptyList(), isUnilateral = unilateral,
        equipment = equipment, isAlternating = alternating)

    @Test fun nullIsNotZeroAndTimedOrPendingNeverCount() {
        assertEquals(0.0, v(SetVolume.of(set(0.0, 10), WEIGHT_REPS, true))!!, 0.0)
        assertNull(SetVolume.of(set(null, 10), WEIGHT_REPS, false))
        assertNull(SetVolume.of(set(20.0, 10, true, 20.0, null), WEIGHT_REPS, true))
        assertNull(SetVolume.of(set(20.0, 10, done = false), WEIGHT_REPS, false))
        assertNull(SetVolume.of(set(20.0, null), TIME, false))
    }

    /** UX-FB-60: a carga de um lado conta duas vezes; a total, só quando cada lado repete a série com ela; ajuda e placas não contam. */
    @Test fun loadModeSaysWhatTheNumberMeans() {
        fun volume(mode: LoadMode?, equipment: Equipment?, unilateral: Boolean = false, alternating: Boolean = false, values: SessionSet = set(20.0, 10)) =
            v(SetVolume.of(values, exercise(unilateral, alternating, equipment).copy(loadMode = mode)))
        assertEquals(listOf(200.0, 400.0, 200.0), listOf(null, LoadMode.PER_SIDE, LoadMode.TOTAL).map { volume(it, Equipment.MACHINE_PLATES) })
        assertEquals(listOf(400.0, 400.0, 200.0), listOf(null, LoadMode.PER_SIDE, LoadMode.TOTAL).map { volume(it, Equipment.DUMBBELLS) })
        assertEquals("Dois halteres somados, alternando", 200.0, volume(LoadMode.TOTAL, Equipment.DUMBBELLS, alternating = true)!!, 0.0)
        assertEquals("A barra inteira em cada perna", 400.0, volume(LoadMode.TOTAL, Equipment.BARBELL, alternating = true)!!, 0.0)
        assertEquals(400.0, volume(LoadMode.TOTAL, Equipment.DUMBBELL, unilateral = true)!!, 0.0)
        for (mode in listOf(LoadMode.ASSISTANCE, LoadMode.NOT_KG)) for (equipment in listOf(null, Equipment.MACHINE, Equipment.DUMBBELLS))
            for (values in listOf(set(20.0, 10), set(20.0, 10, true, 20.0, 8))) assertNull("$mode", volume(mode, equipment, unilateral = true, values = values))
        // Dividida por lado já traz cada um.
        assertEquals(360.0, volume(LoadMode.PER_SIDE, Equipment.DUMBBELL, unilateral = true, values = set(20.0, 10, true, 20.0, 8))!!, 0.0)
    }

    @Test fun choosingWhatAlreadyAppliesIsNotAnotherMode() {
        val none = VariationTraits.NONE
        assertNull(LoadMode.normalized(LoadMode.PER_SIDE, false, false, Equipment.DUMBBELLS, none)); assertNull(LoadMode.normalized(LoadMode.TOTAL, false, false, Equipment.BARBELL, none))
        assertEquals(LoadMode.TOTAL, LoadMode.normalized(LoadMode.TOTAL, false, false, Equipment.DUMBBELLS, none)); assertEquals(LoadMode.PER_SIDE, LoadMode.normalized(LoadMode.PER_SIDE, false, false, Equipment.MACHINE, none))
        assertEquals(LoadMode.NOT_KG, LoadMode.normalized(LoadMode.NOT_KG, false, false, Equipment.MACHINE, none))
        val assisted = VariationTraits.of(VariationTrait.ASSIST_MACHINE)
        assertEquals(LoadMode.ASSISTANCE, LoadMode.effective(null, assisted)); assertNull(LoadMode.normalized(LoadMode.ASSISTANCE, false, false, Equipment.MACHINE, assisted))
        assertNull(LoadMode.effective(null, none)); assertEquals(LoadMode.NOT_KG, LoadMode.effective(LoadMode.NOT_KG, assisted))
    }
}
