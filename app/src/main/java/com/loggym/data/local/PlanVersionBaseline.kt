package com.loggym.data.local

import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * UX-FB-40: primeira versão, para quem já tinha um plano ativo antes de o app registrar as mudanças. Usada pela migração e
 * ao restaurar um arquivo sem versões. O que valia antes de [create] é desconhecido e continua sem registro.
 */
internal object PlanVersionBaseline {
    fun create(db: SupportSQLiteDatabase, startedAt: Long) {
        db.execSQL("INSERT INTO plan_versions (plan_id, plan_name, started_at, ended_at, is_baseline) SELECT id, name, ?, NULL, 1 FROM plans WHERE is_active = 1 LIMIT 1",
            arrayOf<Any>(startedAt))
        db.execSQL("""
            INSERT INTO plan_version_exercises (version_id, exercise_id, exercise_name, muscle_groups, primary_group, target_sets)
            SELECT v.id, e.id, e.name, e.muscle_groups, e.primary_group, SUM(we.target_sets)
            FROM plan_versions v INNER JOIN workouts w ON w.plan_id = v.plan_id INNER JOIN workout_exercises we ON we.workout_id = w.id
            INNER JOIN exercises e ON e.id = we.exercise_id
            WHERE v.is_baseline = 1 AND v.ended_at IS NULL GROUP BY v.id, e.id ORDER BY MIN(w.position * 1000 + we.position), e.id
        """.trimIndent())
    }
}
