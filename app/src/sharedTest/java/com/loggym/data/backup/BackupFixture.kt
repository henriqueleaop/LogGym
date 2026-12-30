package com.loggym.data.backup

import kotlinx.serialization.json.*

/** Fixtures externas semanticamente alteradas precisam de checksum válido para testar a validação correta. */
internal fun rewriteBackupHeader(bytes: ByteArray, edit: (JsonObject) -> JsonObject): ByteArray {
    val lines = bytes.toString(Charsets.UTF_8).trimEnd('\n').split('\n').toMutableList()
    val first = BackupFormat.json.parseToJsonElement(lines.first()).jsonObject
    var header = dropNewerPreferences(edit(first.getValue("data").jsonObject))
    val legacyGroups = header["version"]?.jsonPrimitive?.intOrNull?.let { it < BackupFormat.MUSCLE_FACTORS_SINCE } == true
    var newerNatives = 0
    if (legacyGroups) (header["floors"] as? JsonObject)?.let { header = JsonObject(header + ("floors" to JsonObject(it - "custom_muscle_groups"))) }
    lines[0] = JsonObject(first + ("data" to header)).toString()
    val withoutPlanned = header["version"]?.jsonPrimitive?.intOrNull?.let { it < BackupFormat.PLANNED_SINCE } == true
    if (withoutPlanned) {
        (header["floors"] as? JsonObject)?.let { header = JsonObject(header + ("floors" to JsonObject(it - "session_planned_exercises"))); lines[0] = JsonObject(first + ("data" to header)).toString() }
        val kept = lines.subList(1, lines.size - 1).filterNot { it.contains("\"recordType\":\"session_planned_exercises\"") }.map(::withoutPlanned)
        val end = lines.last()
        lines.subList(1, lines.size).clear(); lines += kept; lines += end
    }
    val withoutVersions = header["version"]?.jsonPrimitive?.intOrNull?.let { it < BackupFormat.PLAN_VERSIONS_SINCE } == true
    if (withoutVersions) {
        (header["floors"] as? JsonObject)?.let { header = JsonObject(header + ("floors" to JsonObject(it - PLAN_VERSION_TABLES))); lines[0] = JsonObject(first + ("data" to header)).toString() }
        lines.removeAll { line -> PLAN_VERSION_TABLES.any { line.contains("\"recordType\":\"$it\"") } }
    }
    val withoutBases = header["version"]?.jsonPrimitive?.intOrNull?.let { it < BackupFormat.BASES_SINCE } == true
    if (withoutBases) {
        (header["floors"] as? JsonObject)?.let { header = JsonObject(header + ("floors" to JsonObject(it - "custom_exercise_bases"))); lines[0] = JsonObject(first + ("data" to header)).toString() }
        lines.removeAll { it.contains("\"recordType\":\"custom_exercise_bases\"") }
        for (i in 1 until lines.size - 1) lines[i] = withoutBases(lines[i])
    }
    val withoutBaseNotes = header["version"]?.jsonPrimitive?.intOrNull?.let { it < BackupFormat.BASE_NOTES_SINCE } == true
    if (withoutBaseNotes) {
        (header["floors"] as? JsonObject)?.let { header = JsonObject(header + ("floors" to JsonObject(it - "exercise_base_notes"))); lines[0] = JsonObject(first + ("data" to header)).toString() }
        lines.removeAll { it.contains("\"recordType\":\"exercise_base_notes\"") }
    }
    val withoutTraits = header["version"]?.jsonPrimitive?.intOrNull?.let { it < BackupFormat.TRAITS_SINCE } == true
    if (withoutTraits) for (i in 1 until lines.size - 1) lines[i] = withoutTraits(lines[i])
    if (header["version"]?.jsonPrimitive?.intOrNull?.let { it < BackupFormat.LOAD_MODE_SINCE } == true) for (i in 1 until lines.size - 1) lines[i] = withoutLoadMode(lines[i])
    header["version"]?.jsonPrimitive?.intOrNull?.takeIf { it < BackupFormat.RGB_COLORS_SINCE }?.let {
        for (i in 1 until lines.size - 1) lines[i] = legacyColors(lines[i])
    }
    header["catalog"]?.jsonPrimitive?.contentOrNull?.let(BackupFormat::catalogVersionOf)?.let { catalog ->
        val kept = lines.subList(1, lines.size - 1).mapNotNull { publishedNative(it, catalog) }
        newerNatives = lines.size - 2 - kept.size
        val end = lines.last()
        lines.subList(1, lines.size).clear(); lines += kept; lines += end
    }
    if (legacyGroups) for (i in 1 until lines.size - 1) lines[i] = groupsWithoutFactors(lines[i])
    val body = lines.dropLast(1).joinToString("\n", postfix = "\n").toByteArray(Charsets.UTF_8)
    val end = BackupFormat.json.parseToJsonElement(lines.last()).jsonObject
    val data = end.getValue("data").jsonObject.let { data ->
        val missing = setOfNotNull("custom_muscle_groups".takeIf { legacyGroups }, "session_planned_exercises".takeIf { withoutPlanned },
            "custom_exercise_bases".takeIf { withoutBases }, "exercise_base_notes".takeIf { withoutBaseNotes }) +
            (if (withoutVersions) PLAN_VERSION_TABLES else emptySet())
        if (missing.isEmpty()) data else JsonObject(data + ("counts" to JsonObject(data.getValue("counts").jsonObject - missing)))
    }
    val counted = if (newerNatives == 0) data else data.getValue("counts").jsonObject.let { counts ->
        JsonObject(data + ("counts" to JsonObject(counts + ("exercises" to JsonPrimitive(counts.getValue("exercises").jsonPrimitive.long - newerNatives)))))
    }
    val footer = JsonObject(end + ("data" to JsonObject(counted + ("sha256" to JsonPrimitive(BackupFormat.sha(body))))))
    return body + (footer.toString() + "\n").toByteArray(Charsets.UTF_8)
}

/** Antes da v13 não havia versões do plano. */
private val PLAN_VERSION_TABLES = setOf("plan_versions", "plan_version_exercises")

/** Antes da v14 não havia exercício pai, tipo nem a marca de salvo. */
private fun withoutBases(line: String): String {
    val row = BackupFormat.json.parseToJsonElement(line).jsonObject
    val data = row.getValue("data").jsonObject
    val old = data - setOf("base_key", "variation_key", "variation_name", "in_library", "traits")
    return if (old.size == data.size) line else JsonObject(row + ("data" to JsonObject(old))).toString()
}

/** Antes da v16 a pegada vinha dentro do tipo; o que não cabia em um tipo da época não existia. */
private fun withoutTraits(line: String): String {
    val row = BackupFormat.json.parseToJsonElement(line).jsonObject
    if (row["recordType"]?.jsonPrimitive?.content != "exercises") return line
    val data = row.getValue("data").jsonObject
    val traits = data["traits"]?.jsonPrimitive?.content ?: return line
    val base = data["base_key"]?.jsonPrimitive?.contentOrNull; val type = data["variation_key"]?.jsonPrimitive?.contentOrNull
    val old = com.loggym.data.seed.NativeExercises.traitsOfOldTypes.entries.firstOrNull { (place, now) -> place.baseKey == base && now.first == type && now.second.encode() == traits }?.key?.typeKey
    check(traits.isEmpty() || old != null || base == null || data["is_custom"]?.jsonPrimitive?.int == 0) { "Características não cabem em arquivo anterior à v16: $traits" }
    return JsonObject(row + ("data" to JsonObject(data - "traits" + (if (old == null) emptyMap() else mapOf("variation_key" to JsonPrimitive(old)))))).toString()
}

/** Antes da v17 não havia jeito de anotar a carga. */
private fun withoutLoadMode(line: String): String {
    val row = BackupFormat.json.parseToJsonElement(line).jsonObject
    val data = row.getValue("data").jsonObject
    return if ("load_mode" !in data) line else JsonObject(row + ("data" to JsonObject(data - "load_mode"))).toString()
}

/** Troca linhas do corpo e refaz o checksum. */
internal fun rewriteBackupRows(bytes: ByteArray, edit: (String) -> String): ByteArray {
    val lines = bytes.toString(Charsets.UTF_8).trimEnd('\n').split('\n')
    val body = (listOf(lines.first()) + lines.subList(1, lines.size - 1).map(edit)).joinToString("\n", postfix = "\n").toByteArray(Charsets.UTF_8)
    val end = BackupFormat.json.parseToJsonElement(lines.last()).jsonObject
    val footer = JsonObject(end + ("data" to JsonObject(end.getValue("data").jsonObject + ("sha256" to JsonPrimitive(BackupFormat.sha(body))))))
    return body + (footer.toString() + "\n").toByteArray(Charsets.UTF_8)
}

/** Antes da v12 não havia planejado, hora da série nem subgrupo personalizado. */
private fun withoutPlanned(line: String): String {
    val row = BackupFormat.json.parseToJsonElement(line).jsonObject
    val data = row.getValue("data").jsonObject
    val old = data - setOf("planned_id", "completed_at", "parent_key")
    return if (old.size == data.size) line else JsonObject(row + ("data" to JsonObject(old))).toString()
}

/** Um arquivo de catálogo anterior traz o nativo com o nome e os grupos daquela época, e nenhum que só entrou depois. */
private fun publishedNative(line: String, catalogVersion: Int): String? {
    val row = BackupFormat.json.parseToJsonElement(line).jsonObject
    if (row["recordType"]?.jsonPrimitive?.content != "exercises") return line
    val data = row.getValue("data").jsonObject
    val now = com.loggym.data.seed.NativeExercises.byKey[data["native_key"]?.jsonPrimitive?.contentOrNull] ?: return line
    if (now.catalogVersion > catalogVersion) return null
    val then = now.asOf(catalogVersion)
    fun factors(native: com.loggym.data.seed.NativeExercise) = com.loggym.data.local.Converters.encodeFactors(native.muscles.factors)
    val changed = data + listOfNotNull(
        ("name" to JsonPrimitive(then.name)).takeIf { data["name"]?.jsonPrimitive?.content == now.name },
        ("muscle_groups" to JsonPrimitive(factors(then))).takeIf { data["muscle_groups"]?.jsonPrimitive?.content == factors(now) },
        ("primary_group" to JsonPrimitive(then.primaryGroup.key)).takeIf { data["primary_group"]?.jsonPrimitive?.contentOrNull == now.primaryGroup.key },
        ("equipment" to (then.equipment?.key?.let(::JsonPrimitive) ?: JsonNull)).takeIf { "equipment" in data && data["equipment"]?.jsonPrimitive?.contentOrNull == now.equipment?.key },
        ("traits" to JsonPrimitive(then.traits.encode())).takeIf { data["traits"]?.jsonPrimitive?.content == now.traits.encode() },
        ("base_key" to JsonPrimitive(then.catalog.parentKey)).takeIf { data["base_key"]?.jsonPrimitive?.content == now.catalog.parentKey },
        ("variation_key" to JsonPrimitive(then.catalog.type.key)).takeIf { data["base_key"] != null && data["variation_key"]?.jsonPrimitive?.contentOrNull == now.catalog.type.key },
    )
    return if (changed == data) line else JsonObject(row + ("data" to JsonObject(changed))).toString()
}

/** Antes da v9 a cor era índice da paleta antiga ou nula (automática): RGB de outra paleta vira automática. */
private fun legacyColors(line: String): String {
    val row = BackupFormat.json.parseToJsonElement(line).jsonObject
    val data = row.getValue("data").jsonObject
    val changed = data.mapValues { (key, value) ->
        if (key !in setOf("color", "workout_color") || value == kotlinx.serialization.json.JsonNull) value
        else com.loggym.domain.model.LegacyWorkoutColors.light.indexOf(value.jsonPrimitive.int)
            .let { if (it >= 0) JsonPrimitive(it) else kotlinx.serialization.json.JsonNull }
    }
    return if (changed == data) line else JsonObject(row + ("data" to JsonObject(changed))).toString()
}

/** Antes da v10 não havia grupo personalizado, fator, campos alterados nem principal no treino. */
private fun groupsWithoutFactors(line: String): String {
    val row = BackupFormat.json.parseToJsonElement(line).jsonObject
    val type = row.getValue("recordType").jsonPrimitive.content
    check(type != "custom_muscle_groups") { "Grupo personalizado não cabe em arquivo anterior à v10" }
    val data = row.getValue("data").jsonObject
    val groups = data["muscle_groups"]?.jsonPrimitive?.content ?: return line
    val old = data - "overrides" + ("muscle_groups" to JsonPrimitive(groups.split(',').joinToString(",") { it.substringBefore('=') }))
    return JsonObject(row + ("data" to JsonObject(if (type == "session_exercises") old - "primary_group" else old))).toString()
}

/** O som do descanso só existe a partir da v8 e o início da semana, da v11; um cabeçalho reescrito não pode trazê-los antes. */
private fun dropNewerPreferences(header: JsonObject): JsonObject {
    val version = header["version"]?.jsonPrimitive?.intOrNull ?: return header
    val preferences = header["preferences"] as? JsonObject ?: return header
    val newer = listOfNotNull("restSoundEnabled".takeIf { version < 8 }, "weekStart".takeIf { version < BackupFormat.WEEK_START_SINCE },
        "workoutOrder".takeIf { version < BackupFormat.WORKOUT_ORDER_SINCE }, "muscleClassification".takeIf { version < BackupFormat.LOAD_MODE_SINCE },
        "mirrorSidesEnabled".takeIf { version < BackupFormat.LOAD_MODE_SINCE })
    return JsonObject(header + ("preferences" to JsonObject(preferences - newer.toSet())))
}

/** O treino como um arquivo anterior à v12 o traz: sem planejado nem hora das séries. */
internal fun com.loggym.domain.model.Session.withoutPlannedData() = copy(exercises = exercises.map { e ->
    e.copy(plannedId = null, sets = e.sets.map { it.copy(completedAt = null) })
})

internal fun s5Header(header: JsonObject): JsonObject = JsonObject(header + ("version" to JsonPrimitive(1)) +
    ("preferences" to JsonObject(header.getValue("preferences").jsonObject - "autoCompleteEnabled")))

/** Altera o texto bruto (permite chaves duplicadas e tipos errados) e refaz o checksum, para a falha vir da regra e não da integridade. */
internal fun editBackupText(bytes: ByteArray, old: String, new: String): ByteArray {
    val text = bytes.toString(Charsets.UTF_8)
    check(text.split(old).size == 2) { "'$old' deve ocorrer exatamente uma vez no arquivo" }
    val body = text.substringBeforeLast("{\"recordType\":\"end\"")
    val changed = body.replace(old, new)
    check(changed != body) { "'$old' precisa estar no corpo, não no rodapé" }
    val footer = text.removePrefix(body)
        .replace(BackupFormat.sha(body.toByteArray(Charsets.UTF_8)), BackupFormat.sha(changed.toByteArray(Charsets.UTF_8)))
    return (changed + footer).toByteArray(Charsets.UTF_8)
}
