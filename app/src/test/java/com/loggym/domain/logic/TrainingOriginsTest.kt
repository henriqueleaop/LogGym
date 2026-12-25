package com.loggym.domain.logic

import com.loggym.domain.logic.StatisticsFixtures.done
import com.loggym.domain.logic.StatisticsFixtures.sets
import com.loggym.domain.model.PlanSummary
import com.loggym.domain.model.WorkoutOrigin
import org.junit.Assert.*
import org.junit.Test

class TrainingOriginsTest {
    private fun row(session: Long, day: String, plan: Long?, planName: String, workout: Long?, workoutName: String) =
        done(session, day, session, sets(1), origin = WorkoutOrigin(plan, planName, workout, workoutName))
    private val rows = listOf(
        row(1, "12-01", 1, "Antigo", 10, "Push"), row(2, "12-02", 1, "Antigo", 11, "Pull"),
        row(3, "12-03", 2, "Atual", 20, "Push"), row(4, "12-04", 2, "Atual novo", 20, "Empurrar"),
        row(5, "12-05", 3, "Apagado", 30, "Push"), row(6, "12-06", null, "Importado", null, "Push"))
    private val plans = listOf(PlanSummary(1, "Antigo", false), PlanSummary(2, "Ábaco", true), PlanSummary(9, "Nunca treinado", false))
    private fun ids(plan: String?, workout: String? = null) = TrainingOrigins.filter(rows, plan, workout).map { it.sessionId }

    @Test fun optionsIncludeInactiveAndDeletedPlansWithTheirOwnWorkouts() {
        val options = TrainingOrigins.options(rows, plans)
        assertEquals(listOf("Ábaco" to PlanStatus.ACTIVE, "Antigo" to PlanStatus.INACTIVE, "Apagado" to PlanStatus.DELETED, "Importado" to PlanStatus.DELETED),
            options.map { it.name to it.status })
        assertEquals("o nome mais recente da divisão, uma vez só", listOf("Empurrar"), options[0].workouts.map { it.name })
        assertEquals(listOf("Pull", "Push"), options[1].workouts.map { it.name })
        assertTrue(TrainingOrigins.options(emptyList(), plans).isEmpty())
    }

    @Test fun filterUsesTheIdentityAndNotTheName() {
        assertEquals(listOf(1L, 2L, 3L, 4L, 5L, 6L), ids(null))
        assertEquals("renomear o plano ou a divisão não separa os treinos", listOf(3L, 4L), ids("id:2", "id:20"))
        assertEquals("Push de outro plano não entra", listOf(1L), ids("id:1", "id:10"))
        assertEquals(listOf(5L), ids("id:3"))
        assertEquals(listOf(6L), ids("name:Importado", "name:Push"))
        assertTrue(ids("id:1", "id:20").isEmpty())
    }
}
