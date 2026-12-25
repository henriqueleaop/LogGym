package com.loggym.data.local

import androidx.sqlite.db.SupportSQLiteDatabase
import com.loggym.data.seed.NativeExercise
import com.loggym.data.seed.NativeExercises
import com.loggym.domain.logic.ExerciseNames
import com.loggym.domain.model.NativeField

/**
 * S16: mantém os exercícios nativos alinhados ao catálogo vigente em bancos que já existiam (o seed antigo só rodava
 * no `onCreate`). Idempotente; não toca em personalizados nem em observações do usuário:
 * - insere nativos que faltam (inclusive após restaurar backup de catálogo anterior), exceto quando o nome já é usado
 *   por um exercício personalizado — o nome do usuário prevalece e o nativo novo fica de fora;
 * - alinha os nativos ao catálogo (nome, descrição, variação, grupos, principal e fatores), menos os campos que o usuário
 *   alterou (UX-FB-21) e um nome já usado por outro exercício. O tipo de registro de um nativo existente nunca muda;
 * - nativos de catálogo não publicado (versões de teste) passam para a variação de mesmo nome; sem correspondente, viram
 *   personalizados se estiverem em uso ou saem;
 * - UX-FB-33: variações retiradas da biblioteca não são inseridas e saem de quem não as usa;
 * - 0.6.1: treinos já feitos acompanham a variação do exercício de origem (volume e histórico).
 */
object NativeCatalogSync {
    private class Row(val id: Long, val name: String, val key: String?, val description: String?, val groups: String,
        val primary: String?, val equipment: String?, val unilateral: Boolean, val alternating: Boolean, val overrides: Set<NativeField>)

    fun sync(db: SupportSQLiteDatabase) {
        adoptUnknownNatives(db)
        val rows = db.query("SELECT id, name, native_key, description, muscle_groups, primary_group, equipment, is_unilateral, is_alternating, overrides FROM exercises").use { c ->
            fun text(i: Int) = if (c.isNull(i)) null else c.getString(i)
            buildList { while (c.moveToNext()) add(Row(c.getLong(0), c.getString(1), text(2), text(3), c.getString(4), text(5), text(6),
                c.getInt(7) != 0, c.getInt(8) != 0, Converters.decodeOverrides(c.getString(9)))) }
        }
        val owners = rows.associateTo(HashMap()) { ExerciseNames.comparisonKey(it.name) to it.id }
        val natives = rows.filter { it.key != null }.associateBy { it.key }
        NativeExercises.all.forEach { native ->
            val row = natives[native.key]
            if (row != null) align(db, native, row, owners)
            else if (!native.isRetired && ExerciseNames.comparisonKey(native.name) !in owners) insert(db, native)
        }
        removeUnusedRetired(db, rows)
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

    /** O que o usuário nunca usou nem personalizou sai; o resto continua até deixar de ser usado. */
    private fun removeUnusedRetired(db: SupportSQLiteDatabase, rows: List<Row>) =
        rows.filter { NativeExercises.byKey[it.key]?.isRetired == true }.forEach { row ->
            db.execSQL("DELETE FROM exercises WHERE id = ?1 AND $UNUSED", arrayOf<Any?>(row.id))
        }

    private const val UNUSED = """user_note IS NULL AND overrides = '' AND prefill_override IS NULL
        AND NOT EXISTS (SELECT 1 FROM workout_exercises WHERE exercise_id = ?1)
        AND NOT EXISTS (SELECT 1 FROM session_exercises WHERE exercise_id = ?1)
        AND NOT EXISTS (SELECT 1 FROM session_planned_exercises WHERE exercise_id = ?1)
        AND NOT EXISTS (SELECT 1 FROM plan_version_exercises WHERE exercise_id = ?1)"""

    private fun insert(db: SupportSQLiteDatabase, native: NativeExercise) = db.execSQL(
        """
        INSERT OR IGNORE INTO exercises (name, muscle_groups, description, is_custom, native_key, tracking_type, is_unilateral,
            is_alternating, equipment, primary_group)
        VALUES (?, ?, ?, 0, ?, ?, ?, ?, ?, ?)
        """.trimIndent(),
        arrayOf<Any?>(native.name, Converters.encodeFactors(native.muscles.factors), native.description, native.key,
            native.trackingType.key, if (native.isUnilateral) 1 else 0, if (native.isAlternating) 1 else 0,
            native.equipment?.key, native.primaryGroup.key),
    )

    /** Só escreve o que difere: abrir o app sem novidade no catálogo não conta como alteração para o backup. */
    private fun align(db: SupportSQLiteDatabase, native: NativeExercise, row: Row, owners: MutableMap<String, Long>) {
        val changes = LinkedHashMap<String, Any?>()
        fun set(field: NativeField, column: String, current: Any?, original: Any?) {
            if (field !in row.overrides && current != original) changes[column] = if (original is Boolean) (if (original) 1 else 0) else original
        }
        // Dois exercícios com o mesmo nome invalidariam o backup: o nome novo do catálogo espera ficar livre.
        val name = ExerciseNames.comparisonKey(native.name)
        if ((owners[name] ?: row.id) == row.id) {
            set(NativeField.NAME, "name", row.name, native.name)
            if ("name" in changes) { owners.remove(ExerciseNames.comparisonKey(row.name)); owners[name] = row.id }
        }
        set(NativeField.DESCRIPTION, "description", row.description, native.description)
        set(NativeField.EQUIPMENT, "equipment", row.equipment, native.equipment?.key)
        set(NativeField.EXECUTION, "is_unilateral", row.unilateral, native.isUnilateral)
        set(NativeField.EXECUTION, "is_alternating", row.alternating, native.isAlternating)
        set(NativeField.MUSCLES, "muscle_groups", row.groups, Converters.encodeFactors(native.muscles.factors))
        set(NativeField.MUSCLES, "primary_group", row.primary, native.primaryGroup.key)
        if (changes.isNotEmpty()) db.execSQL("UPDATE exercises SET ${changes.keys.joinToString { "$it = ?" }} WHERE id = ?",
            (changes.values + row.id).toTypedArray())
    }

    private fun adoptUnknownNatives(db: SupportSQLiteDatabase) {
        val rows = db.query("SELECT id, name, native_key FROM exercises WHERE is_custom = 0").use { c ->
            buildList { while (c.moveToNext()) add(Triple(c.getLong(0), c.getString(1), if (c.isNull(2)) null else c.getString(2))) }
        }
        val present = rows.mapNotNullTo(HashSet()) { it.third }
        val byName by lazy { NativeExercises.all.associateBy { ExerciseNames.comparisonKey(it.name) } }
        rows.filter { it.third !in NativeExercises.byKey }.forEach { (id, name, _) ->
            val native = byName[ExerciseNames.comparisonKey(name)]?.takeIf { present.add(it.key) }
            if (native != null) db.execSQL("UPDATE exercises SET native_key = ? WHERE id = ?", arrayOf<Any?>(native.key, id))
            else {
                db.execSQL("DELETE FROM exercises WHERE id = ?1 AND $UNUSED", arrayOf<Any?>(id))
                db.execSQL("UPDATE exercises SET is_custom = 1, native_key = NULL, overrides = '' WHERE id = ?", arrayOf<Any?>(id))
            }
        }
    }
}
