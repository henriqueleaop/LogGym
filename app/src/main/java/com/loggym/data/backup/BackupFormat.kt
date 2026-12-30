package com.loggym.data.backup

import android.util.JsonReader
import android.util.JsonToken
import com.loggym.data.seed.NativeExercises
import com.loggym.data.local.Converters
import com.loggym.domain.backup.BackupMode
import com.loggym.domain.model.Equipment
import com.loggym.domain.model.WeekStart
import com.loggym.domain.model.WorkoutOrder
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.*
import java.io.*
import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction
import java.security.MessageDigest

/**
 * [restSoundEnabled] nulo: arquivo anterior à v8, que não informa a preferência; o valor do aparelho é mantido.
 * [weekStart] ausente ou nulo (sempre, em arquivo anterior à v11): vale [WeekStart.DEFAULT].
 * [workoutOrder] segue a mesma regra e existe a partir da v13; [muscleClassification] e [mirrorSidesEnabled], a partir da v17.
 * [autoCompleteEnabled]: a conclusão automática foi removida; o campo continua no formato para que v2–v8 sigam
 * compatíveis, é gravado como falso e ignorado na importação.
 */
@Serializable
data class BackupPreferences(val theme: String, val prefillEnabled: Boolean, val autoCompleteEnabled: Boolean = false,
    val restSoundEnabled: Boolean? = null, val weekStart: String? = WeekStart.DEFAULT.key,
    val workoutOrder: String? = WorkoutOrder.DEFAULT.key,
    val muscleClassification: String? = com.loggym.domain.model.MuscleClassification.DEFAULT.key,
    val mirrorSidesEnabled: Boolean? = true)
class IncompatibleBackupVersion : IllegalArgumentException("Versão de backup incompatível")
@Serializable
data class BackupHeader(val magic: String = "LOGGYM_BACKUP", val version: Int = BackupFormat.VERSION,
    val mode: BackupMode, val createdAt: Long, val appVersion: String = "0.1.0",
    val catalog: String, val floors: Map<String, Long>, val preferences: BackupPreferences,
    val previousOnboarding: Boolean? = null)

/**
 * DTO lógico independente das entidades Room; nomes de tabelas/colunas são whitelist local.
 * [version] é a versão do arquivo de origem, usada para completar colunas introduzidas depois.
 */
data class BackupRow(val table: String, val values: JsonObject, val version: Int = BackupFormat.VERSION)
object BackupFormat {
    /**
     * S15: v3 acrescenta `sessions.is_partial`. S16: v4 acrescenta unilateral, cronômetro de série e cor da divisão.
     * 0.6.1: v5 acrescenta a anotação do exercício no treino (`session_exercises.note`).
     * UX-FB-13/14/15: v6 acrescenta variações, grupo principal, descanso entre lados e preenchimento por exercício.
     * S18: v7 acrescenta a confirmação por lado e a origem do descanso e do cronômetro em andamento.
     * S19: v8 acrescenta o som do descanso às preferências, antes perdido ao restaurar ou reverter.
     * S20: v9 grava a cor da divisão e do treino em RGB, sempre preenchida; até a v8 era índice da paleta ou nulo.
     * 0.8.1: a v9 também aceita o equipamento "cables" (duas polias), que nenhuma versão publicada antes gravava.
     * S21: v10 acrescenta os grupos personalizados, o fator de cada grupo (`back=100,biceps=50`), o principal também nos
     * treinos e os campos alterados dos nativos.
     * UX-FB-31: v11 acrescenta o dia de início da semana às preferências.
     * UX-FB-34/35: v12 acrescenta o planejado de cada treino, a hora de conclusão das séries e os subgrupos.
     * UX-FB-37/40: v13 acrescenta as versões do plano e aceita qualquer dia como início da semana.
     * UX-FB-30: v14 acrescenta os exercícios pai, o tipo de cada variação e o que está salvo na biblioteca; os nativos sem uso
     * deixam de ser gravados e exigidos.
     * UX-FB-42: v15 acrescenta a observação do exercício pai, os detalhes de máquina no equipamento e os subgrupos de braços,
     * pernas, trapézio e abdômen.
     * UX-FB-48: v16 acrescenta as características de cada variação; até a v15, parte delas vinha dentro do tipo.
     * Versões anteriores continuam importáveis com os defaults declarados em [BackupColumns].
     */
    const val VERSION = 17
    const val RGB_COLORS_SINCE = 9
    const val MUSCLE_FACTORS_SINCE = 10
    const val WEEK_START_SINCE = 11
    const val PLANNED_SINCE = 12
    const val PLAN_VERSIONS_SINCE = 13
    const val WORKOUT_ORDER_SINCE = 13
    const val BASES_SINCE = 14
    const val BASE_NOTES_SINCE = 15
    const val TRAITS_SINCE = 16
    /** UX-FB-60: jeito de anotar a carga, treinos concluídos com a variação do dia e a classificação das estatísticas. */
    const val LOAD_MODE_SINCE = 17
    val SUPPORTED_VERSIONS = 2..VERSION
    const val MAX_BYTES = 64L * 1024 * 1024
    const val MAX_LINE = 1024 * 1024
    const val MAX_ROWS = 500_000
    val json = Json { encodeDefaults = true; explicitNulls = true; ignoreUnknownKeys = false; isLenient = false }
    /** Na ordem de gravação: um grupo personalizado vem antes de quem o cita. */
    val tables = listOf("custom_muscle_groups", "custom_exercise_bases", "exercise_base_notes", "exercises", "plans", "workouts", "workout_exercises", "plan_versions", "plan_version_exercises",
        "sessions", "session_planned_exercises", "session_exercises", "session_sets")
    /** Cadastro, presente também no backup sem histórico. As demais são do histórico. */
    val catalogTables = setOf("custom_muscle_groups", "custom_exercise_bases", "exercise_base_notes", "exercises", "plans", "workouts", "workout_exercises")
    fun tablesOf(version: Int): List<String> = tables - setOfNotNull("custom_muscle_groups".takeIf { version < MUSCLE_FACTORS_SINCE },
        "session_planned_exercises".takeIf { version < PLANNED_SINCE },
        "custom_exercise_bases".takeIf { version < BASES_SINCE },
        "exercise_base_notes".takeIf { version < BASE_NOTES_SINCE }) -
        (if (version < PLAN_VERSIONS_SINCE) setOf("plan_versions", "plan_version_exercises") else emptySet())
    /** Até a v12 só havia três opções; um arquivo dessas versões com outro dia não foi gravado pelo app. */
    private fun weekStarts(version: Int): Set<String> = if (version >= PLAN_VERSIONS_SINCE) WeekStart.entries.mapTo(HashSet()) { it.key }
        else setOf("sunday", "monday", "saturday")
    fun sha(bytes: ByteArray) = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
    /**
     * S16: hash versionado do catálogo nativo. A v1 é o formato original (chave|nome|grupos|descrição dos nativos
     * originais) e precisa reproduzir exatamente o hash publicado; a v2 acrescenta tipo e unilateral; a v3, as variações e o grupo principal.
     * A v5 acrescenta os retirados e a v6, o exercício pai e o tipo, e a v7, os fatores; até a v4 valem o nome e os grupos publicados na época.
     * A v3 foi publicada antes de "duas polias" existir: nela, esses exercícios continuam como "polia".
     */
    fun catalogHash(version: Int): String = sha(NativeExercises.all.filter { it.catalogVersion <= version }.map { it.asOf(version) }.joinToString("\n") {
        val base = "${it.key}|${it.name}|${Converters.encodeMuscleGroups(it.muscleGroups)}|${it.description}"
        when (version) {
            1 -> base
            2 -> "$base|${it.trackingType.key}|${it.isUnilateral}"
            else -> {
                val equipment = if (version == 3 && it.equipment == Equipment.CABLES) Equipment.CABLE else it.equipment
                "$base|${it.trackingType.key}|${it.isUnilateral}|${it.isAlternating}|${equipment?.key}|${it.primaryGroup.key}" + (if (version >= 5) "|${it.isRetired}" else "") +
                    (if (version >= 6) "|${it.catalog.parentKey}|${it.catalog.type.key}" else "") +
                    (if (version >= 7) "|${Converters.encodeFactors(it.muscles.factors)}" else "") +
                    (if (version >= 9) "|${it.traits.encode()}" else "")
            }
        }
    }.toByteArray(Charsets.UTF_8))
    val catalog: String get() = catalogHash(NativeExercises.CATALOG_VERSION)
    /** Versão do catálogo de um arquivo; nula quando desconhecida (por exemplo, de um app mais novo). */
    fun catalogVersionOf(hash: String): Int? = (1..NativeExercises.CATALOG_VERSION).firstOrNull { catalogHash(it) == hash }

    fun write(output: OutputStream, header: BackupHeader, rows: Sequence<BackupRow>) {
        require(header.version == VERSION) { "Somente o formato vigente pode ser exportado" }
        requireNotNull(header.preferences.restSoundEnabled) { "Preferência de som ausente" }
        val digest = MessageDigest.getInstance("SHA-256")
        var size = 0L
        var count = 0
        val counts = tables.associateWith { 0L }.toMutableMap()
        fun line(type: String, data: JsonElement, hashed: Boolean = true) {
            val bytes = (json.encodeToString(buildJsonObject { put("recordType", type); put("data", data) }) + "\n").toByteArray(Charsets.UTF_8)
            require(bytes.size <= MAX_LINE && size + bytes.size <= MAX_BYTES) { "Limite de tamanho do backup excedido" }
            output.write(bytes); size += bytes.size
            if (hashed) digest.update(bytes)
        }
        line("header", json.encodeToJsonElement(header))
        var last = -1
        rows.forEach { row ->
            val index = tables.indexOf(row.table)
            require(index >= last && index >= 0 && ++count <= MAX_ROWS) { "Registros fora de ordem ou limite excedido" }
            last = index
            if (header.mode == BackupMode.WITHOUT_HISTORY) require(row.table in catalogTables)
            counts[row.table] = counts.getValue(row.table) + 1
            line(row.table, row.values)
        }
        line("end", buildJsonObject {
            put("counts", json.encodeToJsonElement(counts))
            put("sha256", digest.digest().joinToString("") { "%02x".format(it) })
        }, false)
        output.flush()
    }

    fun read(input: InputStream, internal: Boolean = false, header: (BackupHeader) -> Unit,
        row: (BackupRow) -> Unit): BackupHeader {
        val digest = MessageDigest.getInstance("SHA-256")
        var accepted = tables
        var counts = mutableMapOf<String, Long>()
        var size = 0L; var total = 0; var last = -1; var metadata: BackupHeader? = null; var ended = false
        val stream = BufferedInputStream(input)
        while (true) {
            val line = ByteArrayOutputStream()
            while (true) {
                val c = stream.read()
                if (c == -1) { require(line.size() == 0) { "Registro truncado" }; break }
                size++; require(size <= MAX_BYTES && line.size() < MAX_LINE) { "Limite de tamanho excedido" }
                line.write(c); if (c == 10) break
            }
            if (line.size() == 0) break
            require(!ended) { "Dados após o rodapé" }
            val bytes = line.toByteArray()
            val text = Charsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(bytes)).toString()
            checkKeys(text)
            val obj = json.parseToJsonElement(text).jsonObject
            require(obj.keys == setOf("recordType", "data"))
            val type = obj.getValue("recordType").jsonPrimitive.content
            require(obj.getValue("recordType").jsonPrimitive.isString)
            val data = obj.getValue("data")
            when {
                metadata == null -> {
                    require(type == "header")
                    val versionField = data.jsonObject.getValue("version").jsonPrimitive
                    require(!versionField.isString)
                    val version = requireNotNull(versionField.intOrNull)
                    val legacyUndo = internal && version == 1
                    if (version !in SUPPORTED_VERSIONS && !legacyUndo) throw IncompatibleBackupVersion()
                    require(data.jsonObject.keys == setOf("magic", "version", "mode", "createdAt", "appVersion", "catalog", "floors", "preferences", "previousOnboarding"))
                    require(data.jsonObject.getValue("preferences").jsonObject.keys -
                        setOfNotNull("weekStart".takeIf { version >= WEEK_START_SINCE }, "workoutOrder".takeIf { version >= WORKOUT_ORDER_SINCE },
                            "muscleClassification".takeIf { version >= LOAD_MODE_SINCE }, "mirrorSidesEnabled".takeIf { version >= LOAD_MODE_SINCE }) ==
                        setOfNotNull("theme", "prefillEnabled", "autoCompleteEnabled".takeUnless { legacyUndo }, "restSoundEnabled".takeIf { version >= 8 }))
                    val fields = data.jsonObject
                    for (key in listOf("magic", "mode", "appVersion", "catalog")) require(fields.getValue(key).jsonPrimitive.isString)
                    for (key in listOf("version", "createdAt")) require(fields.getValue(key).jsonPrimitive.let { !it.isString && it.longOrNull != null })
                    require(fields.getValue("floors").jsonObject.values.all { it.jsonPrimitive.let { value -> !value.isString && value.longOrNull != null } })
                    val prefs = fields.getValue("preferences").jsonObject
                    require(prefs.getValue("theme").jsonPrimitive.isString)
                    require(prefs.getValue("prefillEnabled").jsonPrimitive.let { !it.isString && it.booleanOrNull != null })
                    if (!legacyUndo) require(prefs.getValue("autoCompleteEnabled").jsonPrimitive.let { !it.isString && it.booleanOrNull != null })
                    if (version >= 8) require(prefs.getValue("restSoundEnabled").let { it != JsonNull && it.jsonPrimitive.let { p -> !p.isString && p.booleanOrNull != null } }) { "Preferência de som inválida" }
                    prefs["weekStart"]?.takeIf { it != JsonNull }?.let {
                        require(it.jsonPrimitive.isString && it.jsonPrimitive.content in weekStarts(version)) { "Início da semana inválido" }
                    }
                    prefs["workoutOrder"]?.takeIf { it != JsonNull }?.let {
                        require(it.jsonPrimitive.isString && WorkoutOrder.entries.any { order -> order.key == it.jsonPrimitive.content }) { "Ordem dos treinos inválida" }
                    }
                    prefs["muscleClassification"]?.takeIf { it != JsonNull }?.let {
                        require(it.jsonPrimitive.isString && com.loggym.domain.model.MuscleClassification.entries.any { mode -> mode.key == it.jsonPrimitive.content }) { "Classificação muscular inválida" }
                    }
                    prefs["mirrorSidesEnabled"]?.takeIf { it != JsonNull }?.let {
                        require(it.jsonPrimitive.let { p -> !p.isString && p.booleanOrNull != null }) { "Preenchimento do outro lado inválido" }
                    }
                    require(fields.getValue("previousOnboarding").let { it == JsonNull || it.jsonPrimitive.let { p -> !p.isString && p.booleanOrNull != null } })
                    metadata = json.decodeFromJsonElement<BackupHeader>(data)
                    require(catalogVersionOf(metadata.catalog) != null) { "Catálogo de exercícios mais novo que o deste app: atualize o LogGym" }
                    require(metadata.magic == if (internal) "LOGGYM_UNDO" else "LOGGYM_BACKUP") { "Arquivo não é um backup LogGym" }
                    require(internal || metadata.previousOnboarding == null)
                    accepted = tablesOf(version)
                    counts = accepted.associateWith { 0L }.toMutableMap()
                    require(metadata.floors.keys == accepted.toSet() && metadata.floors.values.all { it >= 0 && it < Long.MAX_VALUE })
                    require(metadata.preferences.theme in listOf("system", "light", "dark"))
                    require(metadata.createdAt >= 0)
                    header(metadata)
                }
                type == "end" -> {
                    val footer = data.jsonObject
                    require(footer.keys == setOf("counts", "sha256"))
                    require(footer.getValue("counts").jsonObject.values.all { it.jsonPrimitive.let { value -> !value.isString && value.longOrNull != null } })
                    require(footer.getValue("sha256").jsonPrimitive.isString)
                    require(json.decodeFromJsonElement<Map<String, Long>>(footer.getValue("counts")) == counts) { "Contagens inválidas" }
                    require(footer.getValue("sha256").jsonPrimitive.content == digest.digest().joinToString("") { "%02x".format(it) }) { "Integridade inválida" }
                    ended = true
                }
                else -> {
                    val index = accepted.indexOf(type)
                    require(index >= 0 && index >= last && ++total <= MAX_ROWS)
                    require(metadata.mode == BackupMode.FULL || type in catalogTables) { "Backup sem histórico contém sessões" }
                    last = index; counts[type] = counts.getValue(type) + 1
                    row(BackupRow(type, data.jsonObject, metadata.version))
                }
            }
            if (!ended) digest.update(bytes)
        }
        require(ended) { "Backup incompleto" }
        return requireNotNull(metadata)
    }

    /** Não confiar no comportamento permissivo de propriedades repetidas do decodificador. */
    private fun checkKeys(text: String) {
        JsonReader(StringReader(text)).use { reader ->
            reader.isLenient = false
            fun visit(depth: Int) {
                require(depth <= 16)
                when (reader.peek()) {
                    JsonToken.BEGIN_OBJECT -> {
                        val names = hashSetOf<String>(); reader.beginObject()
                        while (reader.hasNext()) { require(names.add(reader.nextName())) { "Propriedade duplicada" }; visit(depth + 1) }
                        reader.endObject()
                    }
                    JsonToken.BEGIN_ARRAY -> { reader.beginArray(); while (reader.hasNext()) visit(depth + 1); reader.endArray() }
                    JsonToken.NULL -> reader.nextNull()
                    JsonToken.BOOLEAN -> reader.nextBoolean()
                    JsonToken.STRING, JsonToken.NUMBER -> reader.nextString()
                    else -> error("JSON inválido")
                }
            }
            visit(0); require(reader.peek() == JsonToken.END_DOCUMENT)
        }
    }
}
