package com.loggym.domain.logic

import com.loggym.domain.model.*
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/** Dados curtos para as regras de músculos, recordes e plano. */
internal object StatisticsFixtures {
    fun day(text: String): LocalDate = LocalDate.parse("2026-$text")
    fun at(day: String): Instant = day(day).atTime(12, 0).toInstant(ZoneOffset.UTC)
    fun muscles(vararg factors: Pair<MuscleGroupId, Int>) = MuscleParticipations(factors.toMap(), factors.firstOrNull()?.first)
    fun set(weight: Double?, reps: Int?) = SessionSet(0, 0, weight, reps, true)
    fun split(left: Pair<Double?, Int?>, right: Pair<Double?, Int?>) =
        SessionSet(0, 0, left.first, left.second, true, sidesSplit = true, weightKgRight = right.first, repsRight = right.second)
    fun timed(seconds: Int?) = SessionSet(0, 0, null, null, true, durationSeconds = seconds)
    fun sets(count: Int) = List(count) { set(50.0, 10) }

    fun done(session: Long, day: String, exercise: Long?, sets: List<SessionSet>, muscles: MuscleParticipations = MuscleParticipations.NONE, partial: Boolean = false,
        target: Int = 3, repMax: Int? = 12, planned: Long? = null, type: TrackingType = TrackingType.WEIGHT_REPS, name: String = "E$exercise",
        origin: WorkoutOrigin = WorkoutOrigin()) =
        PerformedExercise(session, at(day), partial, exercise, name, muscles, type, target, repMax, planned, sets, origin)

    fun planned(id: Long, exercise: Long, sets: Int, muscles: MuscleParticipations = MuscleParticipations.NONE, name: String = "E$exercise") =
        PlannedExercise(id, exercise, name, muscles, id.toInt(), TrackingType.WEIGHT_REPS, sets, 8, 12, null)

    fun session(id: Long, day: String, partial: Boolean = false, name: String = "A", minutes: Long = 60) =
        SessionSummary(id, "Plano", name, at(day), at(day).plus(Duration.ofMinutes(minutes)), isPartial = partial)

    fun plan(vararg workouts: List<Pair<MuscleParticipations, Int>>) = Plan(1, "Plano", true, workouts.mapIndexed { index, items ->
        Workout(index + 1L, 1, "D$index", index, items.mapIndexed { position, (muscles, sets) ->
            WorkoutExercise(position + 1L, Exercise(position + 1L, "P$position", muscles, null, null, false), position,
                ExerciseTarget.Repetitions(sets, 8, 12, Duration.ofSeconds(60)))
        })
    })
}
