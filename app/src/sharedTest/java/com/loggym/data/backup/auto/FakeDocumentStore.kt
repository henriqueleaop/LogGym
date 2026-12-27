package com.loggym.data.backup.auto

import com.loggym.data.backup.BackupFormat
import com.loggym.domain.backup.auto.AutoBackupFailure
import com.loggym.domain.backup.auto.DestinationKind
import java.io.File
import java.io.IOException

/**
 * Destino em memória. Como nos provedores por caminho, renomear muda o endereço; regravar trunca antes de escrever, de modo
 * que uma falha no meio deixa o arquivo estragado de verdade. [before] e [during] simulam falha, revogação ou queda do processo.
 */
class FakeDocumentStore : DocumentStore {
    data class Content(val name: String, val bytes: ByteArray)
    val files = linkedMapOf<String, Content>()
    val log = mutableListOf<String>()
    val mimeTypes = mutableListOf<String>()
    var granted = true
    var folderExists = true
    var before: suspend (String) -> Unit = {}
    /** Chamado depois de metade do conteúdo já ter substituído o anterior. */
    var during: suspend () -> Unit = {}
    /** Simula um destino que aceita a gravação e devolve outra coisa. */
    var corrupt = false

    fun named(name: String) = files.values.singleOrNull { it.name == name }?.bytes
    val names get() = files.values.map { it.name }.sorted()

    private suspend fun step(operation: String, target: String) { log += "$operation $target"; before(operation) }
    private fun uri(name: String) = "$FOLDER/$name"

    override fun hasPermission(uri: String) = granted
    override suspend fun requireAccess(kind: DestinationKind, uri: String) {
        step("access", uri)
        if (!granted) throw DestinationException(AutoBackupFailure.ACCESS_LOST)
        if (if (kind == DestinationKind.FOLDER) !folderExists else uri !in files) throw DestinationException(AutoBackupFailure.DESTINATION_MISSING)
    }
    override suspend fun children(folder: String): List<StoredDocument> {
        step("children", folder); return files.map { StoredDocument(it.key, it.value.name) }
    }
    override suspend fun create(folder: String, name: String, mimeType: String): StoredDocument {
        step("create", name); mimeTypes += mimeType; check(uri(name) !in files); files[uri(name)] = Content(name, ByteArray(0)); return StoredDocument(uri(name), name)
    }
    override suspend fun write(document: String, source: File) {
        step("write", document)
        val bytes = source.readBytes()
        val old = files[document] ?: throw IOException("ausente")
        files[document] = old.copy(bytes = bytes.copyOf(bytes.size / 2))
        during()
        files[document] = old.copy(bytes = if (corrupt) bytes.copyOf(bytes.size - 1) else bytes)
    }
    override suspend fun sha256(document: String): String? { step("sha", document); return files[document]?.let { BackupFormat.sha(it.bytes) } }
    override suspend fun rename(document: String, name: String): StoredDocument {
        step("rename", name)
        val old = files.remove(document) ?: throw IOException("ausente")
        check(uri(name) !in files) { "nome em uso" }
        files[uri(name)] = old.copy(name = name)
        return StoredDocument(uri(name), name)
    }
    override suspend fun delete(document: String) { step("delete", document); files.remove(document) ?: throw IOException("ausente") }

    companion object { const val FOLDER = "content://pasta" }
}

class InMemoryAutoBackupStore(initial: com.loggym.domain.backup.auto.AutoBackupState = com.loggym.domain.backup.auto.AutoBackupState()) :
    com.loggym.domain.backup.auto.AutoBackupStore {
    val value = kotlinx.coroutines.flow.MutableStateFlow(initial)
    override val state = value
    override suspend fun update(change: (com.loggym.domain.backup.auto.AutoBackupState) -> com.loggym.domain.backup.auto.AutoBackupState): com.loggym.domain.backup.auto.AutoBackupState {
        while (true) { val old = value.value; val next = change(old); if (value.compareAndSet(old, next)) return next }
    }
}
