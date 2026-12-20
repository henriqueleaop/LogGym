package com.loggym.data.backup

import kotlinx.serialization.json.*

/** Fixtures externas semanticamente alteradas precisam de checksum válido para testar a validação correta. */
internal fun rewriteBackupHeader(bytes: ByteArray, edit: (JsonObject) -> JsonObject): ByteArray {
    val lines = bytes.toString(Charsets.UTF_8).trimEnd('\n').split('\n').toMutableList()
    val first = BackupFormat.json.parseToJsonElement(lines.first()).jsonObject
    lines[0] = JsonObject(first + ("data" to dropNewerPreferences(edit(first.getValue("data").jsonObject)))).toString()
    val body = lines.dropLast(1).joinToString("\n", postfix = "\n").toByteArray(Charsets.UTF_8)
    val end = BackupFormat.json.parseToJsonElement(lines.last()).jsonObject
    val data = end.getValue("data").jsonObject
    val footer = JsonObject(end + ("data" to JsonObject(data + ("sha256" to JsonPrimitive(BackupFormat.sha(body))))))
    return body + (footer.toString() + "\n").toByteArray(Charsets.UTF_8)
}

/** O som do descanso só existe a partir da v8; um cabeçalho reescrito para versão anterior não pode trazê-lo. */
private fun dropNewerPreferences(header: JsonObject): JsonObject {
    val version = header["version"]?.jsonPrimitive?.intOrNull ?: return header
    val preferences = header["preferences"] as? JsonObject ?: return header
    return if (version >= 8) header else JsonObject(header + ("preferences" to JsonObject(preferences - "restSoundEnabled")))
}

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
