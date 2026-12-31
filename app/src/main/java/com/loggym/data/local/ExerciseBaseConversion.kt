package com.loggym.data.local

import androidx.sqlite.db.SupportSQLiteDatabase
import com.loggym.data.seed.NativeExercise
import com.loggym.data.seed.NativeExercises
import com.loggym.domain.logic.ExerciseNames
import com.loggym.domain.model.CustomExerciseBaseKey
import com.loggym.domain.model.Equipment
import com.loggym.domain.model.InputRules
import com.loggym.domain.model.VariationKey
import com.loggym.domain.model.VariationTraits
import com.loggym.domain.model.VariationType

/**
 * UX-FB-30: dá exercício pai e tipo a quem ainda não tem. Usada pela migração 13→14, pela importação de backups até a v13
 * e pela sincronização do catálogo. Nada é unido nem deduzido pelo nome:
 * - um nativo vai para o pai do catálogo e fica salvo se estiver em um plano, editado, com observação ou com
 *   preenchimento próprio; só com histórico, continua disponível sem ocupar a biblioteca;
 * - um personalizado vira um pai próprio, com uma variação salva.
 */
object ExerciseBaseConversion {
    private class Row(val id: Long, val name: String, val nativeKey: String?, val isCustom: Boolean)

    fun convert(db: SupportSQLiteDatabase) {
        val rows = db.query("SELECT id, name, native_key, is_custom FROM exercises WHERE base_key = ''").use { c ->
            buildList { while (c.moveToNext()) add(Row(c.getLong(0), c.getString(1), if (c.isNull(2)) null else c.getString(2), c.getInt(3) != 0)) }
        }
        rows.forEach { row ->
            val native = row.nativeKey?.takeUnless { row.isCustom }?.let { NativeExercises.byKey[it] }
            if (native != null) db.execSQL("""
                UPDATE exercises SET base_key = ?2, variation_key = ?3, in_library = (user_note IS NOT NULL OR overrides <> ''
                    OR prefill_override IS NOT NULL OR EXISTS (SELECT 1 FROM workout_exercises w WHERE w.exercise_id = ?1)) WHERE id = ?1
                """.trimIndent(), arrayOf<Any?>(row.id, native.catalog.parentKey, native.catalog.type.key))
            // Um nativo desconhecido (versão de teste) vira personalizado na sincronização e passa por aqui de novo.
            else if (row.isCustom) {
                val key = CustomExerciseBaseKey.ofExercise(row.id)
                db.execSQL("INSERT OR IGNORE INTO custom_exercise_bases (`key`, name) VALUES (?, ?)", arrayOf<Any?>(key, ExerciseNames.clean(row.name)))
                db.execSQL("UPDATE exercises SET base_key = ?, in_library = 1 WHERE id = ?", arrayOf<Any?>(key, row.id))
            }
        }
    }

    /**
     * UX-FB-42: os abdominais, antes em oito pais, ficam em um só, e o pai antigo vira o tipo. Vale para as variações nativas e
     * para as criadas pela pessoa; um tipo de nome livre continua com o nome. Nenhuma linha é unida, então cada histórico segue separado.
     * A observação do pai antigo passa para cada variação dele, para não valer para os outros abdominais.
     */
    fun regroup(db: SupportSQLiteDatabase) {
        val merged = NativeExercises.regrouped.entries.groupBy({ it.key.baseKey }, { it.key.typeKey to it.value })
        val present = db.query("SELECT DISTINCT base_key FROM exercises").use { c -> buildSet { while (c.moveToNext()) add(c.getString(0)) } }
        merged.filterKeys { it in present }.forEach { (old, types) ->
            val base = types.first().second.baseKey
            if (base != old) moveNote(db, old)
            types.forEach { (type, now) ->
                db.execSQL("UPDATE exercises SET base_key = ?, variation_key = ? WHERE base_key = ? AND variation_key = ?", arrayOf<Any?>(now.baseKey, now.typeKey, old, type))
            }
            if (base != old) db.execSQL("UPDATE exercises SET base_key = ? WHERE base_key = ?", arrayOf<Any?>(base, old))
        }
    }

    /** Sai do pai antigo só quando coube em todas as variações dele: nada do que a pessoa escreveu é cortado. */
    private fun moveNote(db: SupportSQLiteDatabase, base: String) {
        val note = db.query("SELECT note FROM exercise_base_notes WHERE base_key = ?", arrayOf(base)).use { if (it.moveToFirst()) it.getString(0) else null } ?: return
        val rows = db.query("SELECT id, user_note FROM exercises WHERE base_key = ?", arrayOf(base)).use { c ->
            buildList { while (c.moveToNext()) add(c.getLong(0) to if (c.isNull(1)) null else c.getString(1)) } }
        val joined = rows.map { (id, own) -> id to if (own == null || own == note) note else "$own · $note" }
        val (fits, left) = joined.partition { it.second.length <= InputRules.USER_NOTE_MAX_LENGTH }
        fits.forEach { (id, text) -> db.execSQL("UPDATE exercises SET user_note = ? WHERE id = ?", arrayOf<Any?>(text, id)) }
        if (left.isEmpty()) db.execSQL("DELETE FROM exercise_base_notes WHERE base_key = ?", arrayOf<Any?>(base))
    }

    /**
     * UX-FB-48: "Remada baixa supinada" era um tipo; agora é o tipo Baixa com a pegada Supinada. Só vale para dados anteriores às
     * características, por isso não faz parte da sincronização: depois dela, "Baixa" sem pegada quer dizer não informada.
     * Um nativo recebe o que o catálogo diz dele; uma variação criada pela pessoa, o que o tipo antigo dizia. Nada é unido.
     */
    fun separateTraits(db: SupportSQLiteDatabase) {
        val custom = db.query("SELECT id, base_key, variation_key, is_unilateral FROM exercises WHERE is_custom = 1 AND variation_key IS NOT NULL").use { c ->
            buildList { while (c.moveToNext()) NativeExercises.traitsOfOldTypes[NativeExercise.Placement(c.getString(1), c.getString(2))]
                // UX-FB-59: o triângulo de "Baixa" é do exercício de dois braços; o tipo não diz o pegador.
                ?.takeUnless { c.getInt(3) != 0 && it.first == c.getString(2) }?.let { add(c.getLong(0) to it) } }
        }
        custom.forEach { (id, now) -> db.execSQL("UPDATE exercises SET variation_key = ?, traits = ? WHERE id = ?", arrayOf<Any?>(now.first, now.second.encode(), id)) }
        val native = db.query("SELECT id, native_key FROM exercises WHERE is_custom = 0").use { c ->
            buildList { while (c.moveToNext()) NativeExercises.byKey[if (c.isNull(1)) null else c.getString(1)]?.takeIf { !it.traits.isEmpty }?.let { add(c.getLong(0) to it) } }
        }
        native.forEach { (id, now) ->
            db.execSQL("UPDATE exercises SET traits = ? WHERE id = ?", arrayOf<Any?>(now.traits.encode(), id))
            // Os demais podem ainda estar no pai antigo, à espera de [regroup]: o tipo novo não existe nele.
            if (now.typeBeforeTraits != null) db.execSQL("UPDATE exercises SET variation_key = ? WHERE id = ?", arrayOf<Any?>(now.catalog.type.key, id))
        }
    }

    private class Combined(val id: Long, val name: String, val key: VariationKey, val isOriginal: Boolean)

    /**
     * Um nativo editado pode ter ficado igual a outro (mesmo equipamento e execução). Quem segue o catálogo mantém o tipo e o
     * outro passa a ter o próprio nome como tipo: os dois históricos continuam separados e a combinação deixa de repetir.
     */
    fun separateRepeated(db: SupportSQLiteDatabase) {
        val rows = db.query("SELECT id, name, base_key, variation_key, variation_name, equipment, is_unilateral, is_alternating, is_custom, overrides, traits FROM exercises ORDER BY id").use { c ->
            fun text(i: Int) = if (c.isNull(i)) null else c.getString(i)
            buildList { while (c.moveToNext()) add(Combined(c.getLong(0), c.getString(1), VariationKey(c.getString(2),
                VariationType(text(3), text(4)).id, Equipment.fromKey(text(5)), c.getInt(6) != 0, c.getInt(7) != 0, VariationTraits.decode(c.getString(10))),
                isOriginal = c.getInt(8) == 0 && c.getString(9).isEmpty())) }
        }
        val taken = rows.mapTo(HashSet()) { it.key }
        rows.groupBy { it.key }.values.filter { it.size > 1 }.forEach { repeated ->
            repeated.sortedByDescending { it.isOriginal }.drop(1).forEach { row ->
                val base = ExerciseNames.clean(row.name)
                val type = generateSequence(1) { it + 1 }.map { VariationType(null, if (it == 1) base else "$base ($it)") }
                    .first { taken.add(row.key.copy(typeId = it.id)) }
                db.execSQL("UPDATE exercises SET variation_key = NULL, variation_name = ? WHERE id = ?", arrayOf<Any?>(type.name, row.id))
            }
        }
    }
}
