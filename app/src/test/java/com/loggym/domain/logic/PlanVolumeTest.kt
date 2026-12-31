package com.loggym.domain.logic

import com.loggym.domain.logic.StatisticsFixtures.done
import com.loggym.domain.logic.StatisticsFixtures.muscles
import com.loggym.domain.logic.StatisticsFixtures.sets
import com.loggym.domain.model.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.time.Duration
import java.time.ZoneOffset

class PlanVolumeTest {
    private var nextId = 1L
    private fun item(name: String, sets: Int, vararg factors: Pair<MuscleGroupId, Int>) = WorkoutExercise(nextId, Exercise(nextId++, name, muscles(*factors), null, null, true,
        TrackingType.WEIGHT_REPS), 0, ExerciseTarget.Repetitions(sets, 8, 12, Duration.ofSeconds(60)))
    private fun workout(name: String, vararg items: WorkoutExercise) = Workout(nextId++, 1, name, 0, items.toList())
    private fun volume(vararg workouts: Workout) = PlanVolume.of(workouts.toList(), MuscleHierarchy.NATIVE)
    private fun MuscleSets.plain() = direct.stripTrailingZeros().toPlainString() to indirect.stripTrailingZeros().toPlainString()
    private operator fun PlanVolume.get(group: MuscleGroupId) = groups.single { it.group == group }

    private val row = item("Remada", 3, MuscleGroup.UPPER_BACK to 100, MuscleGroup.LATS to 50, MuscleGroup.BICEPS to 50)
    private val pull = item("Puxada", 4, MuscleGroup.LATS to 100, MuscleGroup.UPPER_BACK to 50, MuscleGroup.BICEPS to 50)

    /** O grupo conta a maior participação de cada exercício; cada subgrupo conta a própria. */
    @Test fun aGroupCountsTheLargestPartOfEachExerciseAndPartsCountTheirOwn() {
        val volume = volume(workout("Pull", row, pull))
        assertEquals(7, volume.totalSets)
        assertEquals("7" to "0", volume[MuscleGroup.BACK].row.sets.plain())
        assertEquals(mapOf(MuscleGroup.UPPER_BACK to ("3" to "2"), MuscleGroup.LATS to ("4" to "1.5")),
            volume[MuscleGroup.BACK].parts.associate { it.group to it.row.sets.plain() })
        assertEquals("0" to "3.5", volume[MuscleGroup.BICEPS].row.sets.plain())
        assertTrue(volume[MuscleGroup.BICEPS].parts.isEmpty())
    }

    /** UX-FB-56: participação inteira é direta mesmo sem ser o músculo principal. */
    @Test fun fullParticipationIsDirect() {
        val volume = volume(workout("A", item("Terra", 2, MuscleGroup.HAMSTRINGS to 100, MuscleGroup.GLUTES to 100, MuscleGroup.QUADS to 25)))
        assertEquals("2" to "0", volume[MuscleGroup.GLUTES].row.sets.plain()); assertEquals("0" to "0.5", volume[MuscleGroup.QUADS].row.sets.plain())
    }

    @Test fun theItemsKeepThePlanOrderAndExplainTheirMath() {
        val volume = volume(workout("Pull", row), workout("Upper", pull, row.copy(id = 99)))
        assertEquals(listOf("Remada" to "Pull", "Puxada" to "Upper", "Remada" to "Upper"), volume[MuscleGroup.BICEPS].row.items.map { it.exercise.name to it.workout.name })
        volume[MuscleGroup.BICEPS].row.items.first().let {
            assertEquals(listOf(3, 50, false), listOf(it.sets, it.factor, it.isDirect)); assertEquals(0, BigDecimal("1.5").compareTo(it.equivalentSets)) }
        assertEquals(10, volume.totalSets)
    }

    /** UX-FB-75: por divisão, na ordem do plano, com o subtotal de cada uma. */
    @Test fun theItemsOfAMuscleSplitByWorkoutAndAddUpToIt() {
        val found = volume(workout("Pull", row, pull), workout("Push", item("Supino", 3, MuscleGroup.CHEST to 100)), workout("Upper", pull.copy(id = 98)))[MuscleGroup.BICEPS].row
        assertEquals(listOf(Triple("Pull", 2, "3.5"), Triple("Upper", 1, "2")),
            found.byWorkout.map { Triple(it.workout.name, it.items.size, it.total.stripTrailingZeros().toPlainString()) })
        assertEquals(0, found.sets.total.compareTo(found.byWorkout.sumOf { it.total }))
        // Duas divisões com o mesmo nome continuam separadas.
        assertEquals(2, volume(workout("Pull", pull), workout("Pull", pull.copy(id = 97)))[MuscleGroup.BICEPS].row.byWorkout.size)
    }

    /** UX-FB-74: nenhuma marcada é o plano inteiro, e marcar todas dá no mesmo. */
    @Test fun workoutsAreToggledOneByOne() {
        val all = listOf(1L, 2L, 3L)
        assertEquals(setOf(2L), PlanVolume.toggled(emptySet(), 2, all))
        assertEquals(setOf(2L, 3L), PlanVolume.toggled(setOf(2), 3, all))
        assertEquals(setOf(3L), PlanVolume.toggled(setOf(2, 3), 2, all))
        assertEquals(emptySet<Long>(), PlanVolume.toggled(setOf(3), 3, all))
        assertEquals(emptySet<Long>(), PlanVolume.toggled(setOf(2, 3), 1, all))
        assertEquals("uma divisão excluída sai da conta", setOf(1L), PlanVolume.toggled(setOf(9), 1, all))
    }

    /** Quem marcou só o grupo aparece à parte, e só quando há subgrupos com que comparar. */
    @Test fun setsMarkedOnlyInTheGroupStayApart() {
        val general = item("Costas livre", 2, MuscleGroup.BACK to 100)
        assertTrue(volume(workout("A", general))[MuscleGroup.BACK].parts.isEmpty())
        val parts = volume(workout("A", general, pull))[MuscleGroup.BACK].parts
        assertEquals(null, parts.last().group); assertEquals("2" to "0", parts.last().row.sets.plain())
    }

    @Test fun emptyWorkoutsExercisesWithoutMusclesAndZeroFactorsCountNoMuscle() {
        assertEquals(PlanVolume(0, emptyList()), volume(workout("A")))
        volume(workout("A", item("Livre", 3), item("Zero", 2, MuscleGroup.CHEST to 0))).let { assertEquals(5, it.totalSets); assertTrue(it.groups.isEmpty()) }
    }

    /** Cumprir o plano à risca dá, nas Estatísticas, os mesmos números. */
    @Test fun doingThePlanGivesTheSameNumbersInTheStatistics() {
        val items = listOf(row, pull, item("Supino", 3, MuscleGroup.CHEST_MID_LOWER to 100, MuscleGroup.TRICEPS to 50, MuscleGroup.FRONT_DELTS to 100))
        val done = items.mapIndexed { i, it -> done(i + 1L, "10-20", it.exercise.id, sets(it.target.targetSets), it.exercise.muscles) }
        val statistics = MuscleStatistics(done, PlanTargets(emptyList(), ZoneOffset.UTC), MuscleHierarchy.NATIVE, StatisticsFixtures.day("10-22"), ZoneOffset.UTC)
        val volume = volume(workout("A", *items.toTypedArray()))
        assertEquals(statistics.overview(StatisticsWindow.DAYS_7).associate { it.group to it.perWeek.plain() }, volume.groups.associate { it.group to it.row.sets.plain() })
    }
}
