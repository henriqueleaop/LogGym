package com.loggym.data.backup

import android.database.Cursor
import androidx.sqlite.db.SupportSQLiteDatabase
import com.loggym.data.local.Converters
import com.loggym.data.seed.NativeExercises
import com.loggym.domain.backup.BackupMode
import com.loggym.domain.backup.BackupSummary
import com.loggym.domain.logic.ExerciseNames
import com.loggym.domain.logic.MuscleGroupNames
import com.loggym.domain.logic.NativeMuscleGroupNames
import com.loggym.domain.logic.SetValues
import com.loggym.domain.model.*
import kotlinx.serialization.json.*
import java.time.Duration

internal object BackupData {
    fun rows(db: SupportSQLiteDatabase, mode: BackupMode): Sequence<BackupRow> = sequence {
        for (table in BackupFormat.tables.filter { mode == BackupMode.FULL || it in BackupFormat.catalogTables }) {
            val columns = BackupColumns.all.getValue(table)
            db.query("SELECT ${columns.joinToString { "`${it.name}`" }} FROM `$table` ORDER BY id").use { c ->
                while (c.moveToNext()) yield(BackupRow(table, buildJsonObject {
                    columns.forEachIndexed { i, column -> put(column.name, when {
                        // UX-FB-25: a v9 exige cor; uma nula (não migrada) sai com a cor que já era exibida.
                        c.isNull(i) && column.name in COLOR_COLUMNS -> JsonPrimitive(missingColor(db, table, c, columns))
                        c.isNull(i) -> JsonNull
                        column.type == "TEXT" -> JsonPrimitive(c.getString(i))
                        column.type == "REAL" -> JsonPrimitive(c.getDouble(i))
                        else -> JsonPrimitive(c.getLong(i))
                    }) }
                }))
            }
        }
    }
    private val COLOR_COLUMNS = setOf("color", "workout_color")
    private fun missingColor(db: SupportSQLiteDatabase, table: String, c: Cursor, columns: List<BackupColumns.Column>): Int {
        fun index(name: String) = columns.indexOfFirst { it.name == name }
        return if (table == "workouts") LegacyWorkoutColors.toRgb(null, c.getInt(index("position")), c.getString(index("name")))
        else {
            val source = index("source_workout_id").takeIf { !c.isNull(it) }?.let { c.getLong(it) }
            val position = source?.let { id -> db.query("SELECT position FROM workouts WHERE id = ?", arrayOf(id)).use { if (it.moveToFirst()) it.getInt(0) else null } }
            LegacyWorkoutColors.toRgb(null, position, c.getString(index("workout_name")))
        }
    }
    fun floors(db: SupportSQLiteDatabase): Map<String, Long> = BackupFormat.tables.associateWith { table ->
        db.query("SELECT seq FROM sqlite_sequence WHERE name = ?", arrayOf(table)).use { if (it.moveToFirst()) it.getLong(0) else 0L }
    }
    fun insert(db: SupportSQLiteDatabase, row: BackupRow) {
        val columns = BackupColumns.all.getValue(row.table)
        // Colunas da versão do arquivo são obrigatórias; colunas conhecidas posteriores são opcionais e,
        // ausentes, recebem o default declarado. Nomes fora da whitelist continuam rejeitados.
        val required = columns.filter { it.since <= maxOf(row.version, 2) }.map { it.name }.toSet()
        require(row.values.keys.containsAll(required) && columns.map { it.name }.containsAll(row.values.keys)) { "Campos inválidos em ${row.table}" }
        val values: List<Any?> = columns.map { column ->
            val value = row.values[column.name] ?: requireNotNull(column.default)
            if (value == JsonNull) { require(column.nullable); null }
            else {
                val primitive = value.jsonPrimitive
                when (column.type) {
                    "TEXT" -> { require(primitive.isString); primitive.content }
                    "REAL" -> { require(!primitive.isString); requireNotNull(primitive.doubleOrNull).also { require(it.isFinite() && it >= 0) } }
                    else -> { require(!primitive.isString); requireNotNull(primitive.longOrNull) }
                }
            }
        }
        fun long(name: String) = (row.values[name] ?: columns.firstOrNull { it.name == name }?.default)?.jsonPrimitive?.longOrNull
        require(long("id")!! > 0 && long("id")!! < Long.MAX_VALUE)
        listOf("position", "rep_min").forEach { key -> require(long(key) == null || long(key)!! in 0..Int.MAX_VALUE.toLong()) }
        listOf("target_sets", "rep_max", "target_duration_seconds", "duration_seconds").forEach { key ->
            require(long(key) == null || long(key)!! in 1..Int.MAX_VALUE.toLong())
        }
        listOf("is_active", "is_custom", "is_completed", "is_partial", "is_unilateral", "sides_split", "is_alternating", "prefill_override", "rest_between_sides", "is_archived", "is_baseline", "in_library").forEach { key -> require(long(key) == null || long(key)!! in 0L..1L) }
        require(long("reps_right") == null || long("reps_right")!! in 0..Int.MAX_VALUE.toLong())
        listOf("duration_seconds_right", "set_timer_target_seconds").forEach { key -> require(long(key) == null || long(key)!! in 1..Int.MAX_VALUE.toLong()) }
        require(long("is_unilateral") != 1L || long("is_alternating") != 1L)
        listOf("side_rest_seconds", "set_timer_switch_seconds").forEach { key -> require(long(key) == null || long(key)!! in 0L..InputRules.REST_MAX_SECONDS) }
        listOf("confirmed_side", "set_timer_side").forEach { key -> row.values[key]?.takeIf { it != JsonNull }?.let { SetSide.valueOf(it.jsonPrimitive.content) } }
        row.values["equipment"]?.takeIf { it != JsonNull }?.let { require(Equipment.fromKey(it.jsonPrimitive.content) != null) }
        row.values["load_mode"]?.takeIf { it != JsonNull }?.let { require(LoadMode.fromKey(it.jsonPrimitive.content) != null) { "Jeito de anotar a carga inválido" } }
        // UX-FB-25: até a v8 a cor era índice da paleta (nulo = automática); da v9 em diante, RGB obrigatório.
        for (key in listOf("color", "workout_color")) if (columns.any { it.name == key }) {
            val color = long(key)
            if (row.version >= BackupFormat.RGB_COLORS_SINCE) require(color != null && color in 0L..com.loggym.domain.model.WorkoutColors.MAX_RGB.toLong()) { "Cor inválida" }
            else require(color == null || color in 0L until com.loggym.domain.model.LegacyWorkoutColors.COUNT.toLong()) { "Cor inválida" }
        }
        listOf("plan_id", "workout_id", "exercise_id", "session_id", "session_exercise_id", "source_plan_id", "source_workout_id", "planned_id", "version_id").forEach { key ->
            require(long(key) == null || long(key)!! > 0)
        }
        require(long("completed_at") == null || long("completed_at")!! >= 0)
        listOf("started_at", "ended_at").forEach { key -> if (row.table == "plan_versions") require(long(key) == null || long(key)!! >= 0) }
        require(long("reps") == null || long("reps")!! in 0..Int.MAX_VALUE.toLong())
        require(long("rest_seconds") == null || long("rest_seconds")!! in 0L..600L)
        for (name in listOf("name", "exercise_name", "plan_name", "workout_name"))
            row.values[name]?.let { require(it.jsonPrimitive.content.isNotBlank()) }
        row.values["muscle_groups"]?.let { muscles(it.jsonPrimitive.content, row.values["primary_group"]?.jsonPrimitive?.contentOrNull, row.version) }
        row.values["overrides"]?.jsonPrimitive?.content?.let { text ->
            require(Converters.encodeOverrides(Converters.decodeOverrides(text)) == text) { "Campos alterados inválidos" }
            require(text.isEmpty() || long("is_custom") == 0L) { "Só exercício nativo tem campos alterados" }
        }
        if (row.table == "custom_muscle_groups") {
            require(CustomMuscleGroupId.parse(row.values.getValue("key").jsonPrimitive.content) != null) { "Identidade de grupo muscular inválida" }
            row.values["parent_key"]?.takeIf { it != JsonNull }?.let { require(MuscleGroupId.parse(it.jsonPrimitive.content) != null) { "Grupo principal inválido" } }
            val name = row.values.getValue("name").jsonPrimitive.content
            require(name == MuscleGroupNames.clean(name) && name.length <= MuscleGroupNames.MAX_LENGTH) { "Nome de grupo muscular inválido" }
        }
        if (row.table == "custom_exercise_bases") {
            require(CustomExerciseBaseKey.isValid(row.values.getValue("key").jsonPrimitive.content)) { "Identidade de exercício pai inválida" }
            require(row.values.getValue("name").jsonPrimitive.content.let { it == ExerciseNames.clean(it) }) { "Nome de exercício pai inválido" }
        }
        if (row.table == "exercise_base_notes") row.values.getValue("note").jsonPrimitive.content.let {
            require(it.isNotEmpty() && it == it.trim() && it.length <= InputRules.USER_NOTE_MAX_LENGTH) { "Observação de exercício pai inválida" }
        }
        row.values["traits"]?.jsonPrimitive?.content?.let { require(VariationTraits.parse(it) != null) { "Características de variação inválidas" } }
        row.values["variation_name"]?.takeIf { it != JsonNull }?.jsonPrimitive?.content?.let {
            require(it.isNotEmpty() && it == ExerciseNames.clean(it)) { "Nome de variação inválido" }
        }
        row.values["tracking_type"]?.let { TrackingType.valueOf(it.jsonPrimitive.content) }
        if (row.table == "session_exercises") row.values["note"]?.takeIf { it != JsonNull }?.let {
            require(it.jsonPrimitive.content.isNotBlank() && it.jsonPrimitive.content.length <= InputRules.SESSION_NOTE_MAX_LENGTH)
        }
        row.values["user_note"]?.takeIf { it != JsonNull }?.let { require(it.jsonPrimitive.content.length <= InputRules.USER_NOTE_MAX_LENGTH) }
        db.execSQL("INSERT INTO `${row.table}` (${columns.joinToString { "`${it.name}`" }}) VALUES (${columns.joinToString { "?" }})", values.toTypedArray())
    }
    /** Até a v9, só as chaves; da v10 em diante, `chave=fator` na forma exata de gravação e principal entre os grupos. */
    private fun muscles(text: String, primary: String?, version: Int) {
        if (version < BackupFormat.MUSCLE_FACTORS_SINCE) {
            require(text.isEmpty() || text.split(',').all { MuscleGroup.fromKey(it) != null }) { "Grupo muscular desconhecido" }
            require(primary == null || MuscleGroup.fromKey(primary) != null) { "Grupo muscular desconhecido" }
            return
        }
        val factors = Converters.decodeFactors(text)
        require(Converters.encodeFactors(factors) == text) { "Participação muscular inválida" }
        require(if (factors.isEmpty()) primary == null else factors.keys.any { it.key == primary }) { "Grupo principal fora dos grupos do exercício" }
    }
    /** Lê e grava as linhas do arquivo e converte o que as versões antigas guardavam de outro jeito, com as regras das migrações. */
    fun import(db: SupportSQLiteDatabase, input: java.io.InputStream, internal: Boolean = false): BackupHeader =
        BackupFormat.read(input, internal = internal, header = {}, row = { insert(db, it) }).also { header ->
            if (header.version < BackupFormat.RGB_COLORS_SINCE) com.loggym.data.local.LegacyWorkoutColorConversion.convert(db)
            if (header.version < BackupFormat.MUSCLE_FACTORS_SINCE) com.loggym.data.local.LegacyMuscleGroupConversion.convert(db)
            if (header.version < BackupFormat.BASES_SINCE) com.loggym.data.local.ExerciseBaseConversion.convert(db)
            if (header.version < BackupFormat.TRAITS_SINCE) com.loggym.data.local.ExerciseBaseConversion.separateTraits(db)
            if (header.version < BackupFormat.LOAD_MODE_SINCE) com.loggym.data.local.HistoryVariationAlignment.run(db)
        }
    /** UX-FB-40: um arquivo sem versões começa o registro com o plano ativo dele, na data em que foi gravado. */
    fun startPlanVersions(db: SupportSQLiteDatabase, header: BackupHeader) {
        if (header.version < BackupFormat.PLAN_VERSIONS_SINCE || header.mode == BackupMode.WITHOUT_HISTORY)
            com.loggym.data.local.PlanVersionBaseline.create(db, header.createdAt)
    }
    fun clearBusiness(db: SupportSQLiteDatabase) { BackupFormat.tables.asReversed().forEach { db.execSQL("DELETE FROM `$it`") } }
    fun restoreFloors(db: SupportSQLiteDatabase, imported: Map<String, Long>, previous: Map<String, Long>) {
        for (table in BackupFormat.tables) {
            val value = maxOf(imported[table] ?: 0L, previous[table] ?: 0L, floors(db).getValue(table))
            db.execSQL("UPDATE sqlite_sequence SET seq = ? WHERE name = ?", arrayOf<Any>(value, table))
            db.execSQL("INSERT INTO sqlite_sequence(name, seq) SELECT ?, ? WHERE NOT EXISTS (SELECT 1 FROM sqlite_sequence WHERE name = ?)", arrayOf<Any>(table, value, table))
        }
    }
    fun validate(db: SupportSQLiteDatabase, header: BackupHeader, token: String, nativeNames: NativeMuscleGroupNames): BackupSummary {
        fun count(sql: String) = db.query(sql).use { it.moveToFirst(); it.getLong(0) }
        require(count("SELECT COUNT(*) FROM pragma_foreign_key_check") == 0L) { "Relacionamentos inválidos" }
        require(count("SELECT COUNT(*) FROM plans WHERE is_active=1") <= 1)
        require(count("SELECT COUNT(*) FROM sessions WHERE status='DRAFT'") <= 1)
        require(count("SELECT COUNT(*) FROM sessions WHERE status NOT IN ('DRAFT','COMPLETED') OR (status='DRAFT' AND (finished_at IS NOT NULL OR is_partial<>0)) OR (status='COMPLETED' AND (finished_at IS NULL OR finished_at<started_at OR rest_started_at IS NOT NULL OR rest_ends_at IS NOT NULL)) OR (rest_started_at IS NULL)!=(rest_ends_at IS NULL) OR rest_ends_at<rest_started_at OR (rest_ends_at-rest_started_at)>600000") == 0L)
        require(count("SELECT COUNT(*) FROM sessions s WHERE s.status='COMPLETED' AND NOT EXISTS (SELECT 1 FROM session_exercises e JOIN session_sets ss ON ss.session_exercise_id=e.id WHERE e.session_id=s.id AND ss.is_completed=1)") == 0L)
        require(count("SELECT COUNT(*) FROM session_sets ss JOIN session_exercises e ON ss.session_exercise_id=e.id JOIN sessions s ON e.session_id=s.id WHERE s.status='COMPLETED' AND ss.is_completed=0") == 0L)
        for ((table, parent) in listOf("workouts" to "plan_id", "workout_exercises" to "workout_id", "session_planned_exercises" to "session_id", "session_exercises" to "session_id", "session_sets" to "session_exercise_id")) {
            require(count("SELECT COUNT(*) FROM (SELECT $parent, position FROM $table GROUP BY $parent, position HAVING COUNT(*)>1)") == 0L) { "Posições duplicadas" }
        }
        require(count("SELECT COUNT(*) FROM plan_versions WHERE ended_at IS NULL") <= 1) { "Mais de uma versão vigente do plano" }
        require(count("SELECT COUNT(*) FROM plan_versions WHERE ended_at < started_at") == 0L) { "Versão do plano com fim antes do início" }
        require(count("SELECT COUNT(*) FROM plan_versions a JOIN plan_versions b ON a.id < b.id WHERE a.started_at < COALESCE(b.ended_at, ${Long.MAX_VALUE}) AND b.started_at < COALESCE(a.ended_at, ${Long.MAX_VALUE})") == 0L) { "Versões do plano sobrepostas" }
        require(count("SELECT COUNT(*) FROM session_sets WHERE completed_at IS NOT NULL AND is_completed=0") == 0L) { "Horário em série não concluída" }
        require(count("SELECT COUNT(*) FROM session_exercises se WHERE se.planned_id IS NOT NULL AND NOT EXISTS (SELECT 1 FROM session_planned_exercises p WHERE p.id=se.planned_id AND p.session_id=se.session_id)") == 0L) { "Exercício ligado a um planejado de outro treino" }
        require(count("SELECT COUNT(*) FROM session_sets WHERE confirmed_side IS NOT NULL AND is_completed=1") == 0L) { "Confirmação por lado inválida" }
        require(count("SELECT COUNT(*) FROM sessions s WHERE s.rest_set_id IS NOT NULL AND (s.rest_started_at IS NULL OR NOT EXISTS (SELECT 1 FROM session_sets ss JOIN session_exercises e ON e.id=ss.session_exercise_id WHERE e.session_id=s.id AND ss.id=s.rest_set_id AND (CASE WHEN s.rest_between_sides=1 THEN ss.confirmed_side IS NOT NULL ELSE ss.is_completed=1 END)))") == 0L) { "Origem do descanso inválida" }
        db.execSQL("CREATE TEMP TABLE validation_names (name TEXT PRIMARY KEY NOT NULL)")
        val found = mutableSetOf<String>()
        // S16: o arquivo traz o catálogo da sua versão; nativos posteriores podem faltar (são inseridos pela sincronização
        // após a restauração) e um nativo novo pode não existir quando o usuário já usava o mesmo nome num personalizado.
        val catalogVersion = requireNotNull(BackupFormat.catalogVersionOf(header.catalog))
        val required = NativeExercises.all.filter { it.catalogVersion == 1 }.map { it.key }.toSet()
        val groupKeys = HashSet<String>()
        val groupParents = HashMap<String, String?>()
        // Um personalizado pode ter o nome de um grupo nativo que ainda não existia quando ele foi criado.
        val groupNames = MuscleGroup.original.mapTo(HashSet()) { MuscleGroupNames.key(nativeNames.nameOf(it)) }
        db.query("SELECT `key`, name, parent_key FROM custom_muscle_groups").use { c -> while(c.moveToNext()) {
            groupKeys += c.getString(0); groupParents[c.getString(0)] = c.optionalText("parent_key")
            require(groupNames.add(MuscleGroupNames.key(c.getString(1)))) { "Nome de grupo muscular repetido" }
        } }
        groupParents.values.filterNotNull().forEach { parent ->
            val native = MuscleGroup.fromKey(parent)
            require(native != null || parent in groupKeys) { "Grupo principal desconhecido" }
            require(if (native != null) native.parent == null else groupParents[parent] == null) { "Subgrupo dentro de outro subgrupo" }
        }
        db.query("SELECT muscle_groups FROM exercises UNION SELECT muscle_groups FROM session_exercises UNION SELECT muscle_groups FROM session_planned_exercises UNION SELECT muscle_groups FROM plan_version_exercises").use { c -> while(c.moveToNext())
            require(Converters.decodeFactors(c.getString(0)).keys.all { it is MuscleGroup || it.key in groupKeys }) { "Grupo muscular desconhecido" }
        }
        val customBases = db.query("SELECT `key` FROM custom_exercise_bases").use { c -> buildSet { while(c.moveToNext()) add(c.getString(0)) } }
        db.query("SELECT base_key FROM exercise_base_notes").use { c -> while(c.moveToNext())
            require(c.getString(0) in NativeExercises.basesByKey || c.getString(0) in customBases) { "Observação de exercício pai desconhecido" }
        }
        val combinations = HashSet<VariationKey>()
        val exerciseNames = db.query("SELECT name FROM exercises").use { c -> buildSet { while(c.moveToNext()) add(ExerciseNames.comparisonKey(c.getString(0))) } }
        db.query("SELECT * FROM exercises").use { c -> while(c.moveToNext()) {
            db.execSQL("INSERT INTO validation_names(name) VALUES (?)", arrayOf(ExerciseNames.comparisonKey(c.text("name"))))
            val base=c.text("base_key"); val typeKey=c.optionalText("variation_key"); val typeName=c.optionalText("variation_name")
            require(base in NativeExercises.basesByKey || base in customBases) { "Exercício pai desconhecido" }
            require(typeKey==null || typeName==null && NativeExercises.typeName(base,typeKey)!=null) { "Tipo de variação desconhecido" }
            val combination=VariationKey(base,VariationType(typeKey,typeName).id,Equipment.fromKey(c.optionalText("equipment")),c.number("is_unilateral")==1L,c.number("is_alternating")==1L,
                VariationTraits.decode(c.text("traits")))
            // Um arquivo antigo só deixa de repetir combinações depois de receber os equipamentos do catálogo vigente.
            require(combinations.add(combination) || header.version < BackupFormat.BASES_SINCE) { "Variação repetida" }
            if(c.number("is_custom") == 0L) {
                val key=c.optionalText("native_key"); val native=NativeExercises.byKey[key]?.takeIf { it.catalogVersion <= catalogVersion }?.asOf(catalogVersion)
                require(native != null && found.add(native.key)) { "Catálogo nativo incompatível" }
                // Sem pai no arquivo, a conversão já usou o do catálogo vigente.
                require(base==(if (header.version < BackupFormat.BASES_SINCE) NativeExercises.byKey.getValue(native.key) else native).catalog.parentKey) { "Exercício nativo em outro pai" }
                // UX-FB-21: só os campos alterados pelo usuário podem diferir do catálogo. Um nome original ocupado por
                // outro exercício também pode: a sincronização espera ele ficar livre.
                val edited=Converters.decodeOverrides(c.text("overrides"))
                val factors=Converters.decodeFactors(c.text("muscle_groups"))
                // Sem características no arquivo, a conversão já usou as do catálogo vigente.
                val traits=(if (header.version < BackupFormat.TRAITS_SINCE) NativeExercises.byKey.getValue(native.key) else native).traits
                require(c.text("tracking_type")==native.trackingType.key &&
                    (NativeField.NAME in edited || c.text("name")==native.name || ExerciseNames.comparisonKey(native.name) in exerciseNames) &&
                    (NativeField.DESCRIPTION in edited || c.optionalText("description")==native.description) &&
                    (NativeField.TRAITS in edited || c.text("traits")==traits.encode()) &&
                    (NativeField.MUSCLES in edited || if (header.version < BackupFormat.MUSCLE_FACTORS_SINCE) factors.keys==native.muscleGroups
                        else factors==native.muscles.factors && c.optionalText("primary_group")==native.primaryGroup.key)) { "Exercício nativo diferente do catálogo" }
            } else require(c.optionalText("native_key")==null)
        } }
        // Da v14 em diante, só os nativos em uso ou salvos são gravados.
        require(header.version >= BackupFormat.BASES_SINCE || found.containsAll(required)) { "Catálogo nativo incompatível" }
        db.query("SELECT we.*, e.tracking_type FROM workout_exercises we JOIN exercises e ON e.id=we.exercise_id").use { c -> while(c.moveToNext()) target(c) }
        db.query("SELECT * FROM session_exercises").use { c -> while(c.moveToNext()) target(c) }
        db.query("SELECT *, 0 AS rest_seconds FROM session_planned_exercises").use { c -> while(c.moveToNext()) target(c) }
        db.query("SELECT ss.*, e.tracking_type, e.is_unilateral FROM session_sets ss JOIN session_exercises e ON e.id=ss.session_exercise_id").use { c -> while(c.moveToNext()) {
            SetValues(c.optionalDouble("weight_kg"),c.optionalNumber("reps")?.toInt(),c.optionalNumber("duration_seconds")?.toInt(),
                c.number("sides_split")==1L,c.optionalDouble("weight_kg_right"),c.optionalNumber("reps_right")?.toInt(),c.optionalNumber("duration_seconds_right")?.toInt())
                .validate(TrackingType.valueOf(c.text("tracking_type")), c.number("is_unilateral")==1L || c.number("sides_split")==1L)
        } }
        val references = mapOf("exercises" to "SELECT MAX(id) FROM (SELECT MAX(exercise_id) AS id FROM session_exercises UNION ALL SELECT MAX(exercise_id) FROM session_planned_exercises UNION ALL SELECT MAX(exercise_id) FROM plan_version_exercises)", "plans" to "SELECT MAX(id) FROM (SELECT MAX(source_plan_id) AS id FROM sessions UNION ALL SELECT MAX(plan_id) FROM plan_versions)", "workouts" to "SELECT MAX(source_workout_id) FROM sessions")
        // As tabelas que o arquivo não tinha são preenchidas pela conversão e não têm piso para conferir.
        for(table in BackupFormat.tablesOf(header.version)) {
            val max=count("SELECT COALESCE(MAX(id),0) FROM $table")
            val weak=references[table]?.let { sql -> db.query(sql).use { it.moveToFirst(); if(it.isNull(0)) 0L else it.getLong(0) } } ?: 0L
            require((header.floors[table] ?: 0L) >= maxOf(max,weak)) { "Piso de identidade inválido" }
        }
        if(header.mode==BackupMode.WITHOUT_HISTORY) require(count("SELECT COUNT(*) FROM sessions")==0L)
        return BackupSummary(token,header.mode,header.createdAt,count("SELECT COUNT(*) FROM exercises WHERE is_custom=1"),
            count("SELECT COUNT(*) FROM plans"),count("SELECT COUNT(*) FROM workouts"),count("SELECT COUNT(*) FROM sessions WHERE status='COMPLETED'"),
            count("SELECT COUNT(*) FROM session_sets"),count("SELECT COUNT(*) FROM sessions WHERE status='DRAFT'")>0)
    }
    private fun target(c: Cursor) {
        val type=TrackingType.valueOf(c.text("tracking_type")); val sets=c.number("target_sets").toInt(); val rest=Duration.ofSeconds(c.number("rest_seconds"))
        if(type==TrackingType.TIME) {
            require(c.optionalNumber("rep_min")==null && c.optionalNumber("rep_max")==null)
            ExerciseTarget.Timed(sets,requireNotNull(c.optionalNumber("target_duration_seconds")).toInt(),rest)
        } else {
            require(c.optionalNumber("target_duration_seconds")==null)
            ExerciseTarget.Repetitions(sets,requireNotNull(c.optionalNumber("rep_min")).toInt(),requireNotNull(c.optionalNumber("rep_max")).toInt(),rest)
        }
    }
    private fun Cursor.text(key:String)=getString(getColumnIndexOrThrow(key))
    private fun Cursor.number(key:String)=getLong(getColumnIndexOrThrow(key))
    private fun Cursor.optionalText(key:String)=getColumnIndexOrThrow(key).let { if(isNull(it)) null else getString(it) }
    private fun Cursor.optionalNumber(key:String)=getColumnIndexOrThrow(key).let { if(isNull(it)) null else getLong(it) }
    private fun Cursor.optionalDouble(key:String)=getColumnIndexOrThrow(key).let { if(isNull(it)) null else getDouble(it) }
}
