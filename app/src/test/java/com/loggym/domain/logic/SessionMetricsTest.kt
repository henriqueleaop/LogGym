package com.loggym.domain.logic

import com.loggym.domain.model.MuscleParticipations
import com.loggym.domain.model.ExerciseTarget
import com.loggym.domain.model.Session
import com.loggym.domain.model.SessionExercise
import com.loggym.domain.model.SessionSet
import com.loggym.domain.model.SessionStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Duration
import java.time.Instant

class SessionMetricsTest {

    private fun sessionWith(vararg exercises: SessionExercise): Session = Session(
        id = 1L,
        status = SessionStatus.DRAFT,
        planName = "Plano Teste",
        workoutName = "Upper A",
        startedAt = Instant.parse("2026-10-22T12:00:00Z"),
        finishedAt = null,
        restTimer = null,
        exercises = exercises.toList(),
    )

    private fun weightExercise(id: Long, vararg sets: SessionSet): SessionExercise = SessionExercise(
        id = id,
        exerciseId = id,
        name = "Exercicio $id",
        muscles = MuscleParticipations.NONE,
        position = id.toInt(),
        target = ExerciseTarget.Repetitions(sets.size.coerceAtLeast(1), 8, 12, Duration.ofSeconds(60)),
        sets = sets.toList(),
    )

    private fun timeExercise(id: Long, vararg sets: SessionSet): SessionExercise = SessionExercise(
        id = id,
        exerciseId = id,
        name = "Tempo $id",
        muscles = MuscleParticipations.NONE,
        position = id.toInt(),
        target = ExerciseTarget.Timed(sets.size.coerceAtLeast(1), 45, Duration.ofSeconds(30)),
        sets = sets.toList(),
    )

    @Test
    fun `retorna nulo quando nenhuma serie esta concluida`() {
        val session = sessionWith(
            weightExercise(
                1L,
                SessionSet(10L, 0, weightKg = 60.0, reps = 10, isCompleted = false),
                SessionSet(11L, 1, weightKg = 60.0, reps = 10, isCompleted = false),
            ),
        )
        val summary = SessionMetrics.summarize(session)
        assertEquals(0, summary.completedSets)
        assertEquals(2, summary.totalSets)
        assertNull(summary.totalVolumeKg)
        assertEquals("—", SessionMetrics.formatVolumeKg(summary.totalVolumeKg))
    }

    @Test
    fun `ignora exercicios por tempo e series incompletas ao calcular volume`() {
        val session = sessionWith(
            timeExercise(
                1L,
                SessionSet(10L, 0, weightKg = null, reps = null, isCompleted = true, durationSeconds = 60),
            ),
            weightExercise(
                2L,
                SessionSet(20L, 0, weightKg = null, reps = 10, isCompleted = true),
                SessionSet(21L, 1, weightKg = 40.0, reps = null, isCompleted = true),
                SessionSet(22L, 2, weightKg = 50.0, reps = 10, isCompleted = false),
            ),
        )
        val summary = SessionMetrics.summarize(session)
        assertEquals(3, summary.completedSets)
        assertEquals(4, summary.totalSets)
        assertNull(summary.totalVolumeKg)
        assertEquals("—", SessionMetrics.formatVolumeKg(summary.totalVolumeKg))
    }

    @Test
    fun `distingue zero real de nulo quando carga ou repeticoes concluidas sao zero`() {
        val zeroWeight = sessionWith(
            weightExercise(
                1L,
                SessionSet(10L, 0, weightKg = 0.0, reps = 12, isCompleted = true),
            ),
        )
        assertEquals(0.0, SessionMetrics.totalVolumeKg(zeroWeight)!!, 0.0)
        assertEquals("0 kg", SessionMetrics.formatVolumeKg(SessionMetrics.totalVolumeKg(zeroWeight)))

        val zeroReps = sessionWith(
            weightExercise(
                2L,
                SessionSet(20L, 0, weightKg = 20.0, reps = 0, isCompleted = true),
            ),
        )
        assertEquals(0.0, SessionMetrics.totalVolumeKg(zeroReps)!!, 0.0)
        assertEquals("0 kg", SessionMetrics.formatVolumeKg(SessionMetrics.totalVolumeKg(zeroReps)))
    }

    @Test
    fun `soma carga vezes repeticoes apenas de series concluidas validas sem erro de ponto flutuante`() {
        val session = sessionWith(
            weightExercise(
                1L,
                SessionSet(10L, 0, weightKg = 22.5, reps = 8, isCompleted = true),   // 180
                SessionSet(11L, 1, weightKg = 12.25, reps = 4, isCompleted = true),  // 49
                SessionSet(12L, 2, weightKg = 100.0, reps = 10, isCompleted = false), // ignorada
            ),
            weightExercise(
                2L,
                SessionSet(20L, 0, weightKg = 50.5, reps = 3, isCompleted = true),   // 151.5
                SessionSet(21L, 1, weightKg = 100.0, reps = 10, isCompleted = true), // 1000
            ),
            timeExercise(
                3L,
                SessionSet(30L, 0, weightKg = null, reps = null, isCompleted = true, durationSeconds = 45),        // ignorada no volume
            ),
        )
        val summary = SessionMetrics.summarize(session)
        assertEquals(5, summary.completedSets)
        assertEquals(6, summary.totalSets)
        assertEquals(1380.5, summary.totalVolumeKg!!, 0.0)
        assertEquals("1.380,5 kg", SessionMetrics.formatVolumeKg(summary.totalVolumeKg))
    }

    @Test
    fun `formata volume em pt-BR sem zeros a direita e com separador de milhar`() {
        assertEquals("—", SessionMetrics.formatVolumeKg(null))
        assertEquals("0 kg", SessionMetrics.formatVolumeKg(0.0))
        assertEquals("0 kg", SessionMetrics.formatVolumeKg(-0.0))
        assertEquals("67,5 kg", SessionMetrics.formatVolumeKg(67.5))
        assertEquals("229 kg", SessionMetrics.formatVolumeKg(229.0))
        assertEquals("1.250 kg", SessionMetrics.formatVolumeKg(1250.0))
        assertEquals("1.250,25 kg", SessionMetrics.formatVolumeKg(1250.25))
    }

    @Test
    fun `formata tempo decorrido como mm_ss abaixo de uma hora e H_mm_ss a partir de uma hora`() {
        assertEquals("00:00", SessionMetrics.formatElapsedDuration(-15L))
        assertEquals("00:00", SessionMetrics.formatElapsedDuration(0L))
        assertEquals("00:05", SessionMetrics.formatElapsedDuration(5L))
        assertEquals("05:42", SessionMetrics.formatElapsedDuration(342L))
        assertEquals("59:59", SessionMetrics.formatElapsedDuration(3599L))
        assertEquals("1:00:00", SessionMetrics.formatElapsedDuration(3600L))
        assertEquals("1:12:05", SessionMetrics.formatElapsedDuration(4325L))
        assertEquals("10:10:10", SessionMetrics.formatElapsedDuration(36610L))
    }
}
