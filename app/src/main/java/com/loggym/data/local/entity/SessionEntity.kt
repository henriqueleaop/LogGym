package com.loggym.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.loggym.domain.model.SessionStatus
import java.time.Instant

/**
 * Rascunho e sessão concluída vivem na mesma tabela, diferenciados por [status].
 * Assim, finalizar é uma única atualização dentro de uma transação (RF-115).
 *
 * Não há chave estrangeira para planos/divisões: alterar ou excluir o plano
 * não pode afetar sessões (RF-62, RF-127). Os nomes são snapshots.
 */
@Entity(
    tableName = "sessions",
    indices = [Index(value = ["status"]), Index(value = ["finished_at"])],
)
data class SessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val status: SessionStatus,
    @ColumnInfo(name = "source_plan_id") val sourcePlanId: Long?,
    @ColumnInfo(name = "plan_name") val planName: String,
    @ColumnInfo(name = "source_workout_id") val sourceWorkoutId: Long?,
    @ColumnInfo(name = "workout_name") val workoutName: String,
    @ColumnInfo(name = "started_at") val startedAt: Instant,
    @ColumnInfo(name = "finished_at") val finishedAt: Instant? = null,
    @ColumnInfo(name = "rest_started_at") val restStartedAt: Instant? = null,
    @ColumnInfo(name = "rest_ends_at") val restEndsAt: Instant? = null,
    /** S15: registro parcial conta presença, mas fica fora das métricas. Só muda em sessões concluídas. */
    @ColumnInfo(name = "is_partial", defaultValue = "0") val isPartial: Boolean = false,
    /** S16: cronômetro da série de tempo, no mesmo modelo de instantes do descanso. Um por treino. */
    @ColumnInfo(name = "set_timer_set_id") val setTimerSetId: Long? = null,
    @ColumnInfo(name = "set_timer_started_at") val setTimerStartedAt: Instant? = null,
    @ColumnInfo(name = "set_timer_target_seconds") val setTimerTargetSeconds: Int? = null,
    /** S16: snapshot da cor da divisão (índice da paleta); nulo = cor automática. */
    /** UX-FB-25: cópia RGB da cor da divisão ao iniciar o treino. */
    @ColumnInfo(name = "workout_color") val workoutColor: Int? = null,
    /** UX-FB-15: troca de lado do cronômetro em andamento; nulo = 5 s. */
    @ColumnInfo(name = "set_timer_switch_seconds") val setTimerSwitchSeconds: Int? = null,
    /** UX-FB-15: o descanso em andamento é entre os lados de uma série, e não entre séries. */
    @ColumnInfo(name = "rest_between_sides", defaultValue = "0") val restBetweenSides: Boolean = false,
    /** S18: série que originou o descanso; se ela for desmarcada ou removida, o descanso deixa de valer. */
    @ColumnInfo(name = "rest_set_id") val restSetId: Long? = null,
    /** S18: o cronômetro conta só este lado; nulo = esquerda, troca e direita em sequência. */
    @ColumnInfo(name = "set_timer_side") val setTimerSide: com.loggym.domain.model.SetSide? = null,
)
