package com.loggym.data.local

import androidx.sqlite.db.SupportSQLiteDatabase
import com.loggym.domain.model.LegacyWorkoutColors

/**
 * UX-FB-25: troca os índices antigos (e as "automáticas") por RGB, nas divisões e nos treinos. Usada pela migração 9→10
 * e pela importação de backups v1 a v8, depois de inserir as linhas. Os treinos seguem a regra do histórico e do mapa:
 * posição atual da divisão de origem, senão o nome gravado.
 */
object LegacyWorkoutColorConversion {
    fun convert(db: SupportSQLiteDatabase) {
        val sessions = db.query(
            "SELECT s.id, s.workout_color, s.workout_name, w.position FROM sessions s LEFT JOIN workouts w ON w.id = s.source_workout_id",
        ).use { c ->
            buildList {
                while (c.moveToNext()) add(c.getLong(0) to LegacyWorkoutColors.toRgb(
                    if (c.isNull(1)) null else c.getLong(1), if (c.isNull(3)) null else c.getInt(3), c.getString(2)))
            }
        }
        val workouts = db.query("SELECT id, color, position, name FROM workouts").use { c ->
            buildList {
                while (c.moveToNext()) add(c.getLong(0) to LegacyWorkoutColors.toRgb(
                    if (c.isNull(1)) null else c.getLong(1), c.getInt(2), c.getString(3)))
            }
        }
        sessions.forEach { (id, rgb) -> db.execSQL("UPDATE sessions SET workout_color = ? WHERE id = ?", arrayOf<Any>(rgb, id)) }
        workouts.forEach { (id, rgb) -> db.execSQL("UPDATE workouts SET color = ? WHERE id = ?", arrayOf<Any>(rgb, id)) }
    }
}
