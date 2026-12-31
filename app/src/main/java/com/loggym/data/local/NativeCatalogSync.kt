package com.loggym.data.local

import androidx.sqlite.db.SupportSQLiteDatabase
import com.loggym.data.seed.NativeExercise
import com.loggym.data.seed.NativeExercises
import com.loggym.domain.logic.ExerciseNames
import com.loggym.domain.model.NativeField

/**
 * S16: mantém os exercícios nativos alinhados ao catálogo vigente em bancos que já existiam (o seed antigo só rodava
 * no `onCreate`). Idempotente; não toca em personalizados nem em observações do usuário:
 * - UX-FB-30: só grava os nativos em uso ou salvos. O resto do catálogo é oferecido na escolha guiada e vira linha quando usado;
 *   variações que ninguém salvou nem usou saem;
 * - alinha os nativos ao catálogo (nome, descrição, variação, grupos, principal e fatores), menos os campos que o usuário
 *   alterou (UX-FB-21) e um nome já usado por outro exercício. O tipo de registro de um nativo existente nunca muda;
 * - nativos de catálogo não publicado (versões de teste) passam para a variação de mesmo nome; sem correspondente, viram
 *   personalizados se estiverem em uso ou saem;
 * - leva ao pai atual as variações de pais que foram reunidos (UX-FB-42), nativas ou criadas pela pessoa;
 * - dá pai e tipo a quem ainda não tem e desfaz combinações repetidas trocando só o tipo, nunca juntando históricos;
 * - o treino em andamento acompanha equipamento e execução do cadastro; os concluídos ficam como foram feitos (UX-FB-60).
 */
object NativeCatalogSync {
    private class Row(val id: Long, val name: String, val key: String?, val description: String?, val groups: String,
        val primary: String?, val equipment: String?, val unilateral: Boolean, val alternating: Boolean, val overrides: Set<NativeField>, val traits: String)

    fun sync(db: SupportSQLiteDatabase) {
        adoptUnknownNatives(db)
        val rows = db.query("SELECT id, name, native_key, description, muscle_groups, primary_group, equipment, is_unilateral, is_alternating, overrides, traits FROM exercises").use { c ->
            fun text(i: Int) = if (c.isNull(i)) null else c.getString(i)
            buildList { while (c.moveToNext()) add(Row(c.getLong(0), c.getString(1), text(2), text(3), c.getString(4), text(5), text(6),
                c.getInt(7) != 0, c.getInt(8) != 0, Converters.decodeOverrides(c.getString(9)), c.getString(10))) }
        }
        val owners = rows.associateTo(HashMap()) { ExerciseNames.comparisonKey(it.name) to it.id }
        ExerciseBaseConversion.convert(db)
        ExerciseBaseConversion.regroup(db)
        rows.forEach { row -> NativeExercises.byKey[row.key]?.let { align(db, it, row, owners) } }
        rows.forEach { row -> db.execSQL("DELETE FROM exercises WHERE id = ?1 AND in_library = 0 AND $UNUSED", arrayOf<Any?>(row.id)) }
        ExerciseBaseConversion.separateRepeated(db)
        db.execSQL("DELETE FROM custom_exercise_bases WHERE `key` NOT IN (SELECT base_key FROM exercises)")
        db.execSQL("DELETE FROM exercise_base_notes WHERE base_key LIKE 'base:%' AND base_key NOT IN (SELECT `key` FROM custom_exercise_bases)")
        db.execSQL(
            """
            UPDATE session_exercises SET (is_unilateral, is_alternating, equipment) =
                (SELECT e.is_unilateral, e.is_alternating, e.equipment FROM exercises e WHERE e.id = session_exercises.exercise_id)
            WHERE session_id IN (SELECT id FROM sessions WHERE status = 'DRAFT') AND EXISTS (SELECT 1 FROM exercises e WHERE e.id = session_exercises.exercise_id AND (
                e.is_unilateral <> session_exercises.is_unilateral OR e.is_alternating <> session_exercises.is_alternating
                OR e.equipment IS NOT session_exercises.equipment))
            """.trimIndent(),
        )
    }

    private const val UNUSED = """user_note IS NULL AND overrides = '' AND prefill_override IS NULL AND load_mode IS NULL
        AND NOT EXISTS (SELECT 1 FROM workout_exercises WHERE exercise_id = ?1)
        AND NOT EXISTS (SELECT 1 FROM session_exercises WHERE exercise_id = ?1)
        AND NOT EXISTS (SELECT 1 FROM session_planned_exercises WHERE exercise_id = ?1)
        AND NOT EXISTS (SELECT 1 FROM plan_version_exercises WHERE exercise_id = ?1)"""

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
        set(NativeField.TRAITS, "traits", row.traits, native.traits.encode())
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
