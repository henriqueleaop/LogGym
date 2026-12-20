package com.loggym.data.local

import androidx.sqlite.db.SupportSQLiteDatabase
import com.loggym.data.seed.NativeExercises
import com.loggym.domain.logic.ExerciseNames

/**
 * S16: mantém os exercícios nativos alinhados ao catálogo vigente em bancos que já existiam (o seed antigo só rodava
 * no `onCreate`). Idempotente; não toca em personalizados nem em observações do usuário:
 * - insere nativos que faltam (inclusive após restaurar backup de catálogo anterior), exceto quando o nome já é usado
 *   por um exercício personalizado — o nome do usuário prevalece e o nativo novo fica de fora;
 * - alinha a variação (unilateral, alternada, equipamento) e o grupo principal dos nativos ao catálogo. O tipo de registro de um nativo existente nunca muda;
 * - nativos de catálogo não publicado (versões de teste) passam para a variação de mesmo nome; sem correspondente, viram
 *   personalizados se estiverem em uso ou saem;
 * - 0.6.1: treinos já feitos acompanham a variação do exercício de origem (volume e histórico).
 */
object NativeCatalogSync {
    fun sync(db: SupportSQLiteDatabase) {
        adoptUnknownNatives(db)
        val takenNames = HashSet<String>()
        val presentKeys = HashSet<String>()
        db.query("SELECT name, native_key FROM exercises").use { c ->
            while (c.moveToNext()) {
                takenNames += ExerciseNames.comparisonKey(c.getString(0))
                if (!c.isNull(1)) presentKeys += c.getString(1)
            }
        }
        NativeExercises.all.forEach { native ->
            if (native.key !in presentKeys && ExerciseNames.comparisonKey(native.name) !in takenNames) {
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO exercises (name, muscle_groups, description, is_custom, native_key, tracking_type, is_unilateral,
                        is_alternating, equipment, primary_group)
                    VALUES (?, ?, ?, 0, ?, ?, ?, ?, ?, ?)
                    """.trimIndent(),
                    arrayOf<Any?>(native.name, Converters.encodeMuscleGroups(native.muscleGroups), native.description,
                        native.key, native.trackingType.key, if (native.isUnilateral) 1 else 0,
                        if (native.isAlternating) 1 else 0, native.equipment?.key, native.primaryGroup.key),
                )
            }
            db.execSQL(
                """
                UPDATE exercises SET is_unilateral = ?1, is_alternating = ?2, equipment = ?3, primary_group = ?4
                WHERE native_key = ?5 AND is_custom = 0
                    AND (is_unilateral <> ?1 OR is_alternating <> ?2 OR equipment IS NOT ?3 OR primary_group IS NOT ?4)
                """.trimIndent(),
                arrayOf<Any?>(if (native.isUnilateral) 1 else 0, if (native.isAlternating) 1 else 0, native.equipment?.key,
                    native.primaryGroup.key, native.key),
            )
        }
        db.execSQL(
            """
            UPDATE session_exercises SET (is_unilateral, is_alternating, equipment) =
                (SELECT e.is_unilateral, e.is_alternating, e.equipment FROM exercises e WHERE e.id = session_exercises.exercise_id)
            WHERE EXISTS (SELECT 1 FROM exercises e WHERE e.id = session_exercises.exercise_id AND (
                e.is_unilateral <> session_exercises.is_unilateral OR e.is_alternating <> session_exercises.is_alternating
                OR e.equipment IS NOT session_exercises.equipment))
            """.trimIndent(),
        )
    }

    private fun adoptUnknownNatives(db: SupportSQLiteDatabase) {
        val rows = db.query("SELECT id, name, native_key, muscle_groups, description FROM exercises WHERE is_custom = 0").use { c ->
            buildList { while (c.moveToNext()) add(List(5) { if (c.isNull(it)) null else c.getString(it) }) }
        }
        val present = rows.mapNotNullTo(HashSet()) { it[2] }
        val byName = NativeExercises.all.associateBy { ExerciseNames.comparisonKey(it.name) }
        // Primeiro os de chave desconhecida, para liberar os nomes.
        rows.sortedBy { it[2] in NativeExercises.byKey }.forEach { (id, name, key, groups, description) ->
            val native = NativeExercises.byKey[key] ?: byName[ExerciseNames.comparisonKey(name!!)]?.takeIf { present.add(it.key) }
            when {
                native != null -> if (native.key != key || native.name != name || native.description != description ||
                    Converters.encodeMuscleGroups(native.muscleGroups) != groups) db.execSQL(
                    "UPDATE OR IGNORE exercises SET native_key = ?, name = ?, description = ?, muscle_groups = ? WHERE id = ?",
                    arrayOf<Any?>(native.key, native.name, native.description, Converters.encodeMuscleGroups(native.muscleGroups), id))
                else -> {
                    db.execSQL("""DELETE FROM exercises WHERE id = ?1 AND user_note IS NULL
                        AND NOT EXISTS (SELECT 1 FROM workout_exercises WHERE exercise_id = ?1)
                        AND NOT EXISTS (SELECT 1 FROM session_exercises WHERE exercise_id = ?1)""", arrayOf<Any?>(id))
                    db.execSQL("UPDATE exercises SET is_custom = 1, native_key = NULL WHERE id = ?", arrayOf<Any?>(id))
                }
            }
        }
    }
}
