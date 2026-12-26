package com.loggym.domain.repository

import com.loggym.domain.model.ExerciseChoice
import com.loggym.domain.model.ExerciseTarget
import com.loggym.domain.model.Plan
import com.loggym.domain.model.PlanSummary
import com.loggym.domain.model.PlanTemplate
import com.loggym.domain.model.PlanVersion
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

interface PlanRepository {
    fun templates(): List<PlanTemplate>

    fun observePlans(): Flow<List<PlanSummary>>

    fun observeActivePlan(): Flow<Plan?>

    fun observePlan(planId: Long): Flow<Plan?>

    /** UX-FB-40: versões do plano ativo, da vigente à mais antiga. */
    fun observePlanVersions(): Flow<List<PlanVersion>> = flowOf(emptyList())

    suspend fun createPlan(name: String): Long

    /** RF-37: cria uma instância local e editável a partir do template. */
    suspend fun createFromTemplate(templateKey: String, activate: Boolean): Long

    suspend fun renamePlan(planId: Long, name: String)

    suspend fun deletePlan(planId: Long)

    /** RF-28/RF-29: desativa qualquer outro plano ativo. */
    suspend fun setActivePlan(planId: Long)

    suspend fun addWorkout(planId: Long, name: String): Long

    suspend fun renameWorkout(workoutId: Long, name: String)

    /** S16: cor da divisão (índice da paleta) ou nulo para automática; vale para treinos iniciados depois. */
    /** UX-FB-25: cor RGB da divisão; vale também para os treinos já feitos dela. */
    suspend fun setWorkoutColor(workoutId: Long, color: Int) = Unit

    suspend fun deleteWorkout(workoutId: Long)

    suspend fun reorderWorkouts(orderedWorkoutIds: List<Long>)

    suspend fun addExerciseToWorkout(workoutId: Long, exerciseId: Long, target: ExerciseTarget): Long

    /** UX-FB-30: a variação nova é criada na mesma transação; se falhar, nenhuma das duas fica gravada. */
    suspend fun addExerciseToWorkout(workoutId: Long, choice: ExerciseChoice, target: ExerciseTarget): Long =
        addExerciseToWorkout(workoutId, (choice as ExerciseChoice.Existing).exerciseId, target)

    suspend fun updateWorkoutExercise(workoutExerciseId: Long, target: ExerciseTarget)

    /** UX-FB-17: troca o exercício mantendo a posição na divisão; [target] precisa ser do tipo do novo exercício. */
    suspend fun replaceExercise(workoutExerciseId: Long, exerciseId: Long, target: ExerciseTarget)

    suspend fun replaceExercise(workoutExerciseId: Long, choice: ExerciseChoice, target: ExerciseTarget) =
        replaceExercise(workoutExerciseId, (choice as ExerciseChoice.Existing).exerciseId, target)

    suspend fun removeExerciseFromWorkout(workoutExerciseId: Long)

    suspend fun reorderWorkoutExercises(orderedWorkoutExerciseIds: List<Long>)

    /**
     * UX-FB-32: leva o exercício, com a meta inteira, para outra divisão do mesmo plano. [position] além do fim vale como
     * o fim. Recusa, sem alterar nada, uma divisão que já tenha o exercício.
     */
    suspend fun moveExerciseToWorkout(workoutExerciseId: Long, workoutId: Long, position: Int): Unit = error("Mover exercício não implementado")
}
