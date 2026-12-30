package com.loggym.domain.repository

import com.loggym.domain.logic.SetValues
import com.loggym.domain.logic.SideValues
import com.loggym.domain.model.ExerciseChoice
import com.loggym.domain.model.ExerciseTarget
import com.loggym.domain.model.FinishSessionResult
import com.loggym.domain.model.Session
import com.loggym.domain.model.SetSide
import com.loggym.domain.model.SessionSummary
import com.loggym.domain.model.StartSessionResult
import kotlinx.coroutines.flow.Flow

interface SessionRepository {
    /** RF-101: rascunho em andamento, se existir. */
    fun observeDraft(): Flow<Session?>

    /** RF-116/RF-117: apenas sessões finalizadas. */
    fun observeHistory(): Flow<List<SessionSummary>>

    /** UX-FB-41: início do último treino completo de cada divisão, pelo id dela; parciais não contam. */
    fun observeLastCompletedWorkouts(): Flow<Map<Long, java.time.Instant>> = kotlinx.coroutines.flow.flowOf(emptyMap())

    /** UX-FB-09: séries e volume por exercício de cada treino concluído, para filtrar o histórico. */
    fun observeHistoryExercises(): Flow<List<com.loggym.domain.logic.HistoryExerciseTotals>> = kotlinx.coroutines.flow.flowOf(emptyList())

    /** UX-FB-08: evolução do exercício por identidade/tipo, do treino mais antigo ao mais recente, sem os parciais. */
    suspend fun getExerciseProgress(exerciseId: Long, trackingType: com.loggym.domain.model.TrackingType):
        List<com.loggym.domain.logic.ExerciseProgressPoint> = emptyList()

    /** UX-FB-35: exercícios feitos nos treinos concluídos, com as séries concluídas, do treino mais recente ao mais antigo. */
    fun observePerformedExercises(): Flow<List<com.loggym.domain.model.PerformedExercise>> = kotlinx.coroutines.flow.flowOf(emptyList())

    /** Os mesmos dados de [observePerformedExercises], só de um exercício e tipo. */
    suspend fun getPerformedExercise(exerciseId: Long, trackingType: com.loggym.domain.model.TrackingType):
        List<com.loggym.domain.model.PerformedExercise> = emptyList()

    /** UX-FB-35: o previsto em cada treino concluído que tem o dado, com a classificação atual dos exercícios. */
    fun observePlannedExercises(): Flow<List<com.loggym.domain.model.SessionPlannedExercise>> = kotlinx.coroutines.flow.flowOf(emptyList())

    fun observeSession(sessionId: Long): Flow<Session?>

    /**
     * UX-FB-35: o que estava previsto quando o treino começou, na ordem da divisão. Vazio quer dizer sem o dado (treino
     * anterior a esta gravação), nunca "nada previsto": uma divisão vazia não inicia treino.
     */
    suspend fun getPlannedExercises(sessionId: Long): List<com.loggym.domain.model.PlannedExercise> = emptyList()

    suspend fun getExerciseHistoryPage(exerciseId: Long, trackingType: com.loggym.domain.model.TrackingType,
        cursor: com.loggym.domain.model.ExerciseHistoryCursor?): com.loggym.domain.model.ExerciseHistoryPage

    /** UX-FB-24: anotações de treinos concluídos do exercício, da mais recente para a mais antiga. */
    suspend fun getExerciseNotesPage(exerciseId: Long, cursor: com.loggym.domain.model.ExerciseNotesCursor?):
        com.loggym.domain.model.ExerciseNotesPage

    /** RF-170: resumo somente leitura do exercício por identidade/tipo. */
    suspend fun getExerciseHistoryStats(exerciseId: Long, trackingType: com.loggym.domain.model.TrackingType):
        com.loggym.domain.model.ExerciseHistoryStats

    /** RF-58 a RF-72: cria o rascunho com snapshot e séries pré-preenchidas. */
    suspend fun startSession(workoutId: Long): StartSessionResult

    suspend fun updateSetValues(setId: Long, values: SetValues)

    /** RF-80/RF-82; ao concluir, reinicia o cronômetro de descanso (RF-87, RF-91). */
    suspend fun saveSetAndSetCompleted(setId: Long, values: SetValues, completed: Boolean)

    /** RF-83: adiciona uma série extra apenas nesta sessão. */
    suspend fun addSet(sessionExerciseId: Long)

    /** RF-84: remove uma série ainda não concluída. */
    suspend fun removeSet(setId: Long): Boolean

    /** 0.6.1: grava (ou apaga, com nulo/branco) a anotação do exercício no treino, em rascunho ou concluído. */
    suspend fun setExerciseNote(sessionExerciseId: Long, note: String?): Boolean

    /** Limpa as séries do exercício no rascunho; descanso ou cronômetro originado nelas é encerrado. */
    suspend fun clearExerciseSets(sessionExerciseId: Long): Boolean

    /** Reordena os exercícios apenas do rascunho atual, sem alterar a ordem original do plano. */
    suspend fun reorderExercises(sessionId: Long, orderedSessionExerciseIds: List<Long>): Boolean

    /** UX-FB-04: adiciona um exercício livre apenas ao rascunho em andamento, sem alterar o plano. */
    suspend fun addExerciseToSession(sessionId: Long, exerciseId: Long, target: ExerciseTarget): Long?

    /** UX-FB-30: a variação nova é criada na mesma transação do exercício no treino; vale para as três operações abaixo. */
    suspend fun addExerciseToSession(sessionId: Long, choice: ExerciseChoice, target: ExerciseTarget): Long? =
        addExerciseToSession(sessionId, (choice as ExerciseChoice.Existing).exerciseId, target)

    suspend fun replaceSessionExercise(sessionId: Long, sessionExerciseId: Long, choice: ExerciseChoice, target: ExerciseTarget): Long? =
        replaceSessionExercise(sessionId, sessionExerciseId, (choice as ExerciseChoice.Existing).exerciseId, target)

    suspend fun addCompletedExercise(sessionId: Long, choice: ExerciseChoice): Long? =
        addCompletedExercise(sessionId, (choice as ExerciseChoice.Existing).exerciseId)

    suspend fun replaceCompletedExercise(sessionExerciseId: Long, choice: ExerciseChoice): Boolean =
        replaceCompletedExercise(sessionExerciseId, (choice as ExerciseChoice.Existing).exerciseId)

    /** UX-FB-05: atualiza a prescrição do exercício no rascunho preservando séries já concluídas. */
    suspend fun updateExerciseTargetInDraft(sessionId: Long, exerciseId: Long, target: ExerciseTarget): Boolean

    /**
     * UX-FB-63: muda séries, faixa e descansos de uma ocorrência do treino em andamento, sem tocar no plano nem nas séries feitas.
     * Um descanso deste exercício que ainda esteja correndo passa a durar o novo tempo, contado do mesmo início.
     */
    suspend fun updateSessionExerciseTarget(sessionExerciseId: Long, target: ExerciseTarget): Boolean = false

    /** UX-FB-05: remove o exercício do rascunho em andamento. */
    suspend fun removeExerciseFromDraft(sessionId: Long, exerciseId: Long): Boolean

    /** Remove uma ocorrência de exercício apenas do rascunho em andamento, sem alterar o plano. */
    suspend fun removeSessionExercise(sessionId: Long, sessionExerciseId: Long): Boolean

    /**
     * UX-FB-17: troca um exercício do rascunho sem alterar o plano. Séries concluídas continuam no exercício original
     * e o novo entra logo abaixo com as séries restantes (mínimo 1); sem séries concluídas, ocupa o lugar dele.
     * Retorna o id da nova ocorrência ou nulo se a troca não for possível.
     */
    suspend fun replaceSessionExercise(sessionId: Long, sessionExerciseId: Long, exerciseId: Long, target: ExerciseTarget): Long? = null

    /**
     * S18: confirma um lado de uma série unilateral do rascunho, com os valores executados. O primeiro lado inicia o
     * descanso entre lados; o segundo conclui a série (uma única vez) e inicia o descanso normal. Tudo em uma transação.
     * Com [propagateWeight], a carga também vai para o mesmo lado das próximas séries pendentes do exercício.
     * Com [mirror] (UX-FB-62), a carga e as repetições também preenchem o outro lado desta série, que continua por confirmar.
     * Repetir a confirmação não tem efeito: retorna false, sem reiniciar o descanso.
     */
    suspend fun confirmSide(setId: Long, side: SetSide, values: SideValues, propagateWeight: Boolean = false,
        mirror: Boolean = false): Boolean = false

    /** S18: desfaz a confirmação de um lado, preservando os valores e o outro lado; a série volta a pendente. */
    suspend fun unconfirmSide(setId: Long, side: SetSide): Boolean = false

    /** UX-FB-05: reordena os exercícios do rascunho conforme a divisão, mantendo exercícios livres ao final. */
    suspend fun reorderDraftExercisesByExerciseIds(sessionId: Long, orderedExerciseIds: List<Long>): Boolean

    /** UX-FB-05: atualiza o nome da divisão no rascunho em andamento. */
    suspend fun renameDraftWorkout(sessionId: Long, workoutName: String): Boolean

    /** RF-92: encerra manualmente o descanso. */
    suspend fun skipRest(sessionId: Long)

    /**
     * S16: inicia o cronômetro de uma série de tempo pendente (encerra o descanso); false se não for possível.
     * S18 (unilateral): pela esquerda conta os dois lados em sequência; pela direita, ou com um lado já confirmado, só
     * o lado que falta.
     */
    suspend fun startSetTimer(setId: Long, side: SetSide? = null): Boolean = false

    /** S16: para o cronômetro e registra o tempo real; no unilateral confirma só os lados que chegaram a contar. */
    suspend fun stopSetTimer(sessionId: Long) = Unit

    /** S16: descarta o cronômetro sem registrar. */
    suspend fun cancelSetTimer(sessionId: Long) = Unit

    /** RF-107 a RF-115: converte o rascunho em registro definitivo de forma atômica; S15: [partial] marca registro parcial. */
    /** [durationSeconds]: tempo do cronômetro; define o término a partir do início. Nulo usa o horário atual. */
    suspend fun finishSession(sessionId: Long, partial: Boolean = false, durationSeconds: Long? = null): FinishSessionResult

    /** S15: exclui um treino concluído do histórico (séries e estatísticas saem junto). */
    suspend fun deleteCompletedSession(sessionId: Long): Boolean

    /** Devolve o último treino excluído, com os mesmos dados e identidades; false se não há mais o que desfazer. */
    suspend fun undoDeleteCompletedSession(): Boolean = false

    /** Encerra a possibilidade de desfazer a última exclusão. */
    fun forgetDeletedSession() = Unit

    /**
     * Apaga todos os treinos concluídos e devolve quantos eram. Planos, exercícios e o treino em andamento ficam. Não há como
     * desfazer; o backup automático fica pausado até a pessoa confirmar, para a cópia que existe não ser trocada por uma vazia.
     */
    suspend fun clearHistory(): Int = 0

    /** Acrescenta um exercício a um treino concluído, com uma série de valores ausentes; retorna o id dessa série. */
    suspend fun addCompletedExercise(sessionId: Long, exerciseId: Long): Long? = null

    /** Corrige qual exercício foi feito em um treino concluído, mantendo as séries; só entre exercícios do mesmo tipo. */
    suspend fun replaceCompletedExercise(sessionExerciseId: Long, exerciseId: Long): Boolean = false

    suspend fun reorderCompletedExercises(sessionId: Long, orderedSessionExerciseIds: List<Long>): Boolean = false

    /** S15: marca/desmarca registro parcial de um treino concluído, sem alterar séries. */
    suspend fun setSessionPartial(sessionId: Long, partial: Boolean): Boolean

    /** S15: corrige início/término de um treino concluído; o término não pode anteceder o início. */
    suspend fun updateCompletedSessionTimes(sessionId: Long, startedAt: java.time.Instant, finishedAt: java.time.Instant): Boolean

    /** S15: corrige os valores de uma série de treino concluído (continua concluída). */
    suspend fun updateCompletedSet(setId: Long, values: SetValues): Boolean

    /** S15: acrescenta uma série concluída copiando os valores da última; retorna o id ou nulo. */
    suspend fun addCompletedSet(sessionExerciseId: Long): Long?

    /**
     * S15: remove uma série de treino concluído. Sem séries, o exercício sai junto; o treino nunca fica vazio
     * (retorna false — para isso, exclua o treino).
     */
    suspend fun removeCompletedSet(setId: Long): Boolean

    /** RF-103/RF-105: o rascunho descartado não entra no histórico. */
    suspend fun discardSession(sessionId: Long): Boolean
}
