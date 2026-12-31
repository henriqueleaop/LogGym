package com.loggym.domain.logic

import com.loggym.domain.model.LoadMode
import com.loggym.domain.model.PerformedExercise
import com.loggym.domain.model.SessionSummary
import com.loggym.domain.model.TrackingType
import java.time.Instant

/** Volume de um treino da mesma divisão, para o gráfico. */
data class WorkoutVolume(val sessionId: Long, val startedAt: Instant, val volumeKg: Double)

enum class Trend { UP, SAME, DOWN }

/**
 * Melhor série de um exercício neste treino e no treino completo anterior com ele. Sem anterior, [trend] é nulo.
 * [previousMark] e [previousSeconds] só existem quando há com o que comparar.
 */
data class ExerciseEvolution(
    val name: String,
    val mark: SetMark? = null,
    val seconds: Int? = null,
    val previousMark: SetMark? = null,
    val previousSeconds: Int? = null,
    /** Nulo quando o exercício de origem não existe mais. */
    val exerciseId: Long? = null,
    val loadMode: LoadMode? = null,
) {
    /** A carga decide; com a mesma carga, as repetições. Com ajuda da máquina, menos carga é melhor (UX-FB-73). */
    val trend: Trend? = when {
        mark != null && previousMark != null -> ExerciseRecords.order(loadMode).compare(mark, previousMark)
        seconds != null && previousSeconds != null -> seconds.compareTo(previousSeconds)
        else -> null
    }?.let { if (it > 0) Trend.UP else if (it < 0) Trend.DOWN else Trend.SAME }
}

/** UX-FB-42: o que a tela de fim de treino mostra, comparado com os treinos completos anteriores. */
data class FinishedSummary(
    val session: SessionSummary,
    /** Variação percentual de volume (arredondada) vs. o último treino completo da mesma divisão; nulo sem base. */
    val volumeDeltaPercent: Int?,
    /** UX-FB-35: recordes deste treino, um por exercício. Vazio em treino parcial. */
    val records: List<ExerciseRecord> = emptyList(),
    /** Do mais antigo a este; vazio se não há outro treino para comparar. */
    val volumes: List<WorkoutVolume> = emptyList(),
    /** Na ordem do treino. Em treino parcial, sem comparação. */
    val exercises: List<ExerciseEvolution> = emptyList(),
)

object FinishedSummaries {
    const val MAX_VOLUMES = 6

    fun of(history: List<SessionSummary>, sessionId: Long, performed: List<PerformedExercise> = emptyList()): FinishedSummary? {
        val session = history.firstOrNull { it.id == sessionId } ?: return null
        val earlier = if (session.isPartial) emptyList() else history
            .filter { it.id != session.id && !it.isPartial && it.workoutName.trim().equals(session.workoutName.trim(), ignoreCase = true) }
            .filter { it.startedAt.isBefore(session.startedAt) }
            .sortedBy { it.startedAt }
        val now = session.volumeKg
        val before = earlier.lastOrNull()?.volumeKg
        val delta = if (now != null && before != null && before > 0.0) Math.round((now - before) / before * 100).toInt() else null
        val volumes = if (now == null) emptyList() else (earlier.filter { it.volumeKg != null }.takeLast(MAX_VOLUMES - 1) + session)
            .mapNotNull { row -> row.volumeKg?.let { WorkoutVolume(row.id, row.startedAt, it) } }
        return FinishedSummary(session, delta, ExerciseRecords.ofSession(performed, sessionId), volumes.takeIf { it.size > 1 }.orEmpty(),
            evolutions(session, performed))
    }

    private fun evolutions(session: SessionSummary, performed: List<PerformedExercise>): List<ExerciseEvolution> {
        // Sem identidade, cada ocorrência fica sozinha: nome igual não significa o mesmo exercício.
        fun key(row: PerformedExercise): Any = row.exerciseId?.let { it to row.trackingType } ?: row
        val here = performed.filter { it.sessionId == session.id }.groupBy(::key)
        val before = if (session.isPartial) emptyMap() else performed
            .filter { it.exerciseId != null && !it.isPartial && it.startedAt.isBefore(session.startedAt) }.groupBy(::key)
        return here.map { (key, rows) ->
            val previous = before[key].orEmpty().let { all -> all.maxByOrNull { it.startedAt }?.let { last -> all.filter { it.sessionId == last.sessionId } } }.orEmpty()
            if (rows.first().trackingType == TrackingType.TIME) ExerciseEvolution(rows.first().name, exerciseId = rows.first().exerciseId, seconds = ExerciseRecords.longest(rows),
                previousSeconds = ExerciseRecords.longest(previous))
            else ExerciseEvolution(rows.first().name, exerciseId = rows.first().exerciseId, loadMode = rows.first().loadMode, mark = ExerciseRecords.best(rows),
                // UX-FB-60: 20 kg de cada lado não é menos que 30 kg no total.
                previousMark = ExerciseRecords.best(previous.filter { it.loadMode == rows.first().loadMode }))
        }
    }
}
